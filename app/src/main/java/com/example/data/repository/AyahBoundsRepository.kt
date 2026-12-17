package com.example.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.data.metadata.QuranMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Normalized bounding box (0f..1f relative to the Mushaf page image dimensions)
 * representing one line-segment of an Ayah on a Madinah Mushaf page.
 */
data class AyahHighlightBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class PageVerseSegment(
    val surah: Int,
    val ayah: Int,
    val boxes: List<AyahHighlightBox>
)

class AyahBoundsRepository(private val context: Context) {

    private val dbDir: File by lazy {
        File(context.filesDir, "databases").apply { mkdirs() }
    }
    private val layoutCacheDir: File by lazy {
        File(context.filesDir, "page_layouts").apply { mkdirs() }
    }

    private val ayahInfoDbFile: File
        get() = File(dbDir, "ayahinfo_1260.db")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val dbMutex = Mutex()
    private val memoryCache = ConcurrentHashMap<String, List<AyahHighlightBox>>()
    private val pageSegmentsCache = ConcurrentHashMap<String, List<PageVerseSegment>>()
    private val pageLayoutCache = ConcurrentHashMap<Int, Map<String, List<AyahHighlightBox>>>()

    @Volatile
    private var lastDbAttemptMs = 0L

    suspend fun getHighlightBoxes(
        pageNumber: Int,
        surahNumber: Int,
        ayahNumber: Int,
        imageWidthPx: Int = 1260,
        imageHeightPx: Int = 2040
    ): List<AyahHighlightBox> = withContext(Dispatchers.IO) {
        val page = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        val cacheKey = "${page}_${surahNumber}_${ayahNumber}_${imageWidthPx}x${imageHeightPx}"
        memoryCache[cacheKey]?.let { if (it.isNotEmpty()) return@withContext it }

        // Tier 1: Pixel-exact coordinates from QuranAndroid ayahinfo_1260.db
        ensureAyahInfoDbIfNeeded()
        val fromDb = queryAyahInfoDb(page, surahNumber, ayahNumber, imageWidthPx, imageHeightPx)
        if (fromDb.isNotEmpty()) {
            memoryCache[cacheKey] = fromDb
            return@withContext fromDb
        }

        // Tier 2: Line-and-word layout from Quran.com API v4 (cached locally per page)
        val fromLayout = getBoxesFromPageLayout(page, surahNumber, ayahNumber)
        if (fromLayout.isNotEmpty()) {
            memoryCache[cacheKey] = fromLayout
            return@withContext fromLayout
        }

        emptyList()
    }

    suspend fun getPageMapForSurah(surahNumber: Int): Map<Int, Int> = withContext(Dispatchers.IO) {
        ensureAyahInfoDbIfNeeded()
        val file = ayahInfoDbFile
        if (!file.exists() || file.length() < 50_000L) return@withContext emptyMap()
        runCatching {
            val map = HashMap<Int, Int>()
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { sqlite ->
                sqlite.rawQuery(
                    "SELECT ayah_number, MIN(page_number) FROM glyphs WHERE sura_number = ? GROUP BY ayah_number",
                    arrayOf(surahNumber.toString())
                ).use { c ->
                    while (c.moveToNext()) {
                        map[c.getInt(0)] = c.getInt(1)
                    }
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun getPageForAyah(surahNumber: Int, ayahNumber: Int): Int? = withContext(Dispatchers.IO) {
        ensureAyahInfoDbIfNeeded()
        val file = ayahInfoDbFile
        if (file.exists() && file.length() > 50_000L) {
            val fromDb = runCatching {
                SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { sqlite ->
                    sqlite.rawQuery(
                        "SELECT page_number FROM glyphs WHERE sura_number = ? AND ayah_number = ? LIMIT 1",
                        arrayOf(surahNumber.toString(), ayahNumber.toString())
                    ).use { c ->
                        if (c.moveToFirst()) c.getInt(0) else null
                    }
                }
            }.getOrNull()
            if (fromDb != null && fromDb in 1..QuranMetadata.TOTAL_PAGES) return@withContext fromDb
        }

        runCatching {
            val url = "https://api.quran.com/api/v4/verses/by_key/$surahNumber:$ayahNumber"
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: return@use null
                    val page = JSONObject(body).optJSONObject("verse")?.optInt("page_number", 0) ?: 0
                    if (page in 1..QuranMetadata.TOTAL_PAGES) page else null
                } else null
            }
        }.getOrNull()
    }

    suspend fun getFirstAyahOnPage(pageNumber: Int): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        val page = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        ensureAyahInfoDbIfNeeded()
        val file = ayahInfoDbFile
        if (file.exists() && file.length() > 50_000L) {
            val fromDb = runCatching {
                SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { sqlite ->
                    sqlite.rawQuery(
                        "SELECT sura_number, ayah_number FROM glyphs WHERE page_number = ? ORDER BY line_number ASC, sura_number ASC, ayah_number ASC LIMIT 1",
                        arrayOf(page.toString())
                    ).use { c ->
                        if (c.moveToFirst()) c.getInt(0) to c.getInt(1) else null
                    }
                }
            }.getOrNull()
            if (fromDb != null) return@withContext fromDb
        }

        // Fallback via cached or fetched Quran.com page layout keys
        val layout = loadOrFetchPageLayout(page)
        val firstKey = layout.keys.minByOrNull { key ->
            val parts = key.split(":")
            val s = parts.getOrNull(0)?.toIntOrNull() ?: 999
            val a = parts.getOrNull(1)?.toIntOrNull() ?: 999
            s * 1000 + a
        }
        if (firstKey != null) {
            val parts = firstKey.split(":")
            val s = parts.getOrNull(0)?.toIntOrNull()
            val a = parts.getOrNull(1)?.toIntOrNull()
            if (s != null && a != null) return@withContext s to a
        }
        null
    }

    suspend fun getAllVerseBoxesOnPage(
        pageNumber: Int,
        imageWidthPx: Int = 1260,
        imageHeightPx: Int = 2040
    ): List<PageVerseSegment> = withContext(Dispatchers.IO) {
        val page = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        val key = "${page}_${imageWidthPx}x${imageHeightPx}"
        pageSegmentsCache[key]?.let { if (it.isNotEmpty()) return@withContext it }

        ensureAyahInfoDbIfNeeded()
        val fromDb = queryAllPageBoxesFromDb(page, imageWidthPx, imageHeightPx)
        if (fromDb.isNotEmpty()) {
            pageSegmentsCache[key] = fromDb
            return@withContext fromDb
        }

        val layoutMap = loadOrFetchPageLayout(page)
        if (layoutMap.isNotEmpty()) {
            val segments = layoutMap.entries.mapNotNull { (verseKey, boxes) ->
                val parts = verseKey.split(":")
                val s = parts.getOrNull(0)?.toIntOrNull()
                val a = parts.getOrNull(1)?.toIntOrNull()
                if (s != null && a != null && boxes.isNotEmpty()) {
                    PageVerseSegment(s, a, boxes)
                } else null
            }.sortedWith(compareBy<PageVerseSegment> { it.surah }.thenBy { it.ayah })
            if (segments.isNotEmpty()) {
                pageSegmentsCache[key] = segments
                return@withContext segments
            }
        }
        emptyList()
    }

    suspend fun findVerseAtPoint(
        pageNumber: Int,
        normX: Float,
        normY: Float,
        imageWidthPx: Int = 1260,
        imageHeightPx: Int = 2040
    ): Pair<Int, Int>? {
        val segments = getAllVerseBoxesOnPage(pageNumber, imageWidthPx, imageHeightPx)
        val hit = segments.firstOrNull { seg ->
            seg.boxes.any { box ->
                normX in (box.left - 0.02f)..(box.right + 0.02f) &&
                    normY in (box.top - 0.015f)..(box.bottom + 0.015f)
            }
        }
        return hit?.let { it.surah to it.ayah }
    }

    suspend fun prefetchPageBounds(pageNumber: Int) = withContext(Dispatchers.IO) {
        ensureAyahInfoDbIfNeeded()
        if (!ayahInfoDbFile.exists()) {
            loadOrFetchPageLayout(pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES))
        }
    }

    private suspend fun ensureAyahInfoDbIfNeeded() {
        if (ayahInfoDbFile.exists() && ayahInfoDbFile.length() > 50_000L) return
        val now = System.currentTimeMillis()
        if (now - lastDbAttemptMs < 30_000L) return

        dbMutex.withLock {
            if (ayahInfoDbFile.exists() && ayahInfoDbFile.length() > 50_000L) return
            val lockedNow = System.currentTimeMillis()
            if (lockedNow - lastDbAttemptMs < 30_000L) return
            lastDbAttemptMs = lockedNow

            val urls = listOf(
                "https://android.quran.com/data/databases/ayahinfo_1260.zip",
                "https://android.quran.com/data/databases/ayahinfo_1024.zip"
            )
            for (url in urls) {
                try {
                    val req = Request.Builder().url(url).build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use
                        val stream = resp.body?.byteStream() ?: return@use
                        ZipInputStream(stream).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                if (!entry.isDirectory && entry.name.endsWith(".db")) {
                                    val tmp = File(dbDir, "ayahinfo_tmp.db")
                                    FileOutputStream(tmp).use { out -> zis.copyTo(out) }
                                    if (tmp.length() > 50_000L) {
                                        if (ayahInfoDbFile.exists()) ayahInfoDbFile.delete()
                                        tmp.renameTo(ayahInfoDbFile)
                                        return
                                    } else {
                                        tmp.delete()
                                    }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                    }
                } catch (t: Throwable) {
                    Log.w("AyahBoundsRepo", "ayahinfo zip fetch fallback: ${t.message}")
                }
            }
        }
    }

    private fun queryAyahInfoDb(
        pageNumber: Int,
        surahNumber: Int,
        ayahNumber: Int,
        imageWidthPx: Int,
        imageHeightPx: Int
    ): List<AyahHighlightBox> {
        val file = ayahInfoDbFile
        if (!file.exists() || file.length() < 50_000L) return emptyList()

        return try {
            val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { sqlite ->
                val refWidth = imageWidthPx.coerceAtLeast(1000).toFloat()
                val refHeight = imageHeightPx.coerceAtLeast(1400).toFloat()

                // Check max_x on page to gracefully handle 1024 vs 1260 coordinate space
                var dbScaleX = refWidth
                var dbScaleY = refHeight
                sqlite.rawQuery(
                    "SELECT MAX(max_x), MAX(max_y) FROM glyphs WHERE page_number = ?",
                    arrayOf(pageNumber.toString())
                ).use { maxCursor ->
                    if (maxCursor.moveToFirst()) {
                        val maxX = maxCursor.getInt(0)
                        val maxY = maxCursor.getInt(1)
                        if (maxX in 700..1100 && refWidth > 1150f) {
                            dbScaleX = 1024f
                            dbScaleY = 1656f
                        } else if (maxX > 1100 && refWidth < 1100f) {
                            dbScaleX = 1260f
                            dbScaleY = 2040f
                        } else if (maxY > refHeight.toInt()) {
                            dbScaleY = (maxY + 120).toFloat()
                        }
                    }
                }

                val boxes = mutableListOf<AyahHighlightBox>()
                sqlite.rawQuery(
                    """
                    SELECT MIN(min_x), MIN(min_y), MAX(max_x), MAX(max_y)
                    FROM glyphs
                    WHERE page_number = ? AND sura_number = ? AND ayah_number = ?
                    GROUP BY line_number
                    ORDER BY line_number ASC
                    """.trimIndent(),
                    arrayOf(pageNumber.toString(), surahNumber.toString(), ayahNumber.toString())
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val minX = cursor.getInt(0).toFloat()
                        val minY = cursor.getInt(1).toFloat()
                        val maxX = cursor.getInt(2).toFloat()
                        val maxY = cursor.getInt(3).toFloat()

                        val left = (minX / dbScaleX).coerceIn(0.02f, 0.98f)
                        val top = (minY / dbScaleY).coerceIn(0.01f, 0.98f)
                        val right = (maxX / dbScaleX).coerceIn(left + 0.01f, 0.98f)
                        val bottom = (maxY / dbScaleY).coerceIn(top + 0.01f, 0.99f)
                        boxes.add(AyahHighlightBox(left, top, right, bottom))
                    }
                }
                boxes
            }
        } catch (t: Throwable) {
            Log.w("AyahBoundsRepo", "ayahinfo query error: ${t.message}")
            emptyList()
        }
    }

    private fun queryAllPageBoxesFromDb(
        pageNumber: Int,
        imageWidthPx: Int,
        imageHeightPx: Int
    ): List<PageVerseSegment> {
        val file = ayahInfoDbFile
        if (!file.exists() || file.length() < 50_000L) return emptyList()

        return try {
            val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { sqlite ->
                val refWidth = imageWidthPx.coerceAtLeast(1000).toFloat()
                val refHeight = imageHeightPx.coerceAtLeast(1400).toFloat()
                var dbScaleX = refWidth
                var dbScaleY = refHeight
                sqlite.rawQuery(
                    "SELECT MAX(max_x), MAX(max_y) FROM glyphs WHERE page_number = ?",
                    arrayOf(pageNumber.toString())
                ).use { maxCursor ->
                    if (maxCursor.moveToFirst()) {
                        val maxX = maxCursor.getInt(0)
                        val maxY = maxCursor.getInt(1)
                        if (maxX in 700..1100 && refWidth > 1150f) {
                            dbScaleX = 1024f
                            dbScaleY = 1656f
                        } else if (maxX > 1100 && refWidth < 1100f) {
                            dbScaleX = 1260f
                            dbScaleY = 2040f
                        } else if (maxY > refHeight.toInt()) {
                            dbScaleY = (maxY + 120).toFloat()
                        }
                    }
                }

                val grouped = LinkedHashMap<Pair<Int, Int>, MutableList<AyahHighlightBox>>()
                sqlite.rawQuery(
                    """
                    SELECT sura_number, ayah_number, MIN(min_x), MIN(min_y), MAX(max_x), MAX(max_y)
                    FROM glyphs
                    WHERE page_number = ?
                    GROUP BY sura_number, ayah_number, line_number
                    ORDER BY line_number ASC, sura_number ASC, ayah_number ASC
                    """.trimIndent(),
                    arrayOf(pageNumber.toString())
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val s = cursor.getInt(0)
                        val a = cursor.getInt(1)
                        val minX = cursor.getInt(2).toFloat()
                        val minY = cursor.getInt(3).toFloat()
                        val maxX = cursor.getInt(4).toFloat()
                        val maxY = cursor.getInt(5).toFloat()

                        val left = (minX / dbScaleX).coerceIn(0.02f, 0.98f)
                        val top = (minY / dbScaleY).coerceIn(0.01f, 0.98f)
                        val right = (maxX / dbScaleX).coerceIn(left + 0.01f, 0.98f)
                        val bottom = (maxY / dbScaleY).coerceIn(top + 0.01f, 0.99f)
                        grouped.getOrPut(s to a) { mutableListOf() }.add(
                            AyahHighlightBox(left, top, right, bottom)
                        )
                    }
                }

                grouped.entries
                    .map { (key, boxes) -> PageVerseSegment(key.first, key.second, boxes) }
                    .sortedWith(compareBy<PageVerseSegment> { it.surah }.thenBy { it.ayah })
            }
        } catch (t: Throwable) {
            Log.w("AyahBoundsRepo", "queryAllPageBoxes error: ${t.message}")
            emptyList()
        }
    }

    private fun getBoxesFromPageLayout(
        pageNumber: Int,
        surahNumber: Int,
        ayahNumber: Int
    ): List<AyahHighlightBox> {
        val map = loadOrFetchPageLayout(pageNumber)
        return map["$surahNumber:$ayahNumber"] ?: emptyList()
    }

    private fun loadOrFetchPageLayout(pageNumber: Int): Map<String, List<AyahHighlightBox>> {
        pageLayoutCache[pageNumber]?.let { return it }

        val cacheFile = File(layoutCacheDir, "layout_$pageNumber.json")
        val jsonString = if (cacheFile.exists() && cacheFile.length() > 100L) {
            cacheFile.readText()
        } else {
            val url = "https://api.quran.com/api/v4/verses/by_page/$pageNumber?words=true&word_fields=line_number,text_uthmani"
            val fetched = runCatching {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull() ?: return emptyMap()
            runCatching { cacheFile.writeText(fetched) }
            fetched
        }

        val parsed = parseQuranComPageLayout(pageNumber, jsonString)
        if (parsed.isNotEmpty()) {
            pageLayoutCache[pageNumber] = parsed
        }
        return parsed
    }

    private fun parseQuranComPageLayout(
        pageNumber: Int,
        jsonString: String
    ): Map<String, List<AyahHighlightBox>> {
        return try {
            val root = JSONObject(jsonString)
            val verses = root.optJSONArray("verses") ?: return emptyMap()

            data class WordSlot(val verseKey: String, val line: Int, val weight: Int)
            val slotsByLine = HashMap<Int, MutableList<WordSlot>>()

            for (i in 0 until verses.length()) {
                val v = verses.getJSONObject(i)
                val key = v.getString("verse_key")
                val words = v.optJSONArray("words") ?: continue
                for (wIdx in 0 until words.length()) {
                    val w = words.getJSONObject(wIdx)
                    val line = w.optInt("line_number", 1).coerceIn(1, 15)
                    val text = w.optString("text_uthmani", "")
                    val weight = (text.length.coerceAtLeast(2) + 2)
                    slotsByLine.getOrPut(line) { mutableListOf() }.add(WordSlot(key, line, weight))
                }
            }

            // Madinah Mushaf vertical geometry
            val isOpeningPage = pageNumber <= 2
            val topMargin = if (isOpeningPage) 0.27f else 0.055f
            val bottomMargin = if (isOpeningPage) 0.78f else 0.945f
            val totalLines = if (isOpeningPage) 8 else 15
            val lineHeight = (bottomMargin - topMargin) / totalLines
            val leftEdge = if (isOpeningPage) 0.16f else 0.075f
            val rightEdge = if (isOpeningPage) 0.84f else 0.925f
            val lineSpan = rightEdge - leftEdge

            val boxesByVerse = HashMap<String, MutableList<AyahHighlightBox>>()

            slotsByLine.entries.sortedBy { it.key }.forEach { (lineNum, slots) ->
                val normalizedLineIndex = if (isOpeningPage) {
                    (lineNum - 2).coerceIn(0, totalLines - 1)
                } else {
                    (lineNum - 1).coerceIn(0, 14)
                }
                val top = topMargin + normalizedLineIndex * lineHeight
                val bottom = top + lineHeight * 0.92f

                val totalWeight = slots.sumOf { it.weight }.coerceAtLeast(1).toFloat()
                // RTL layout: first word on the line sits at rightEdge and progresses leftward
                var cursorRight = rightEdge
                var currentKey: String? = null
                var spanRight = rightEdge
                var spanLeft = rightEdge

                for (slot in slots) {
                    val wFrac = (slot.weight / totalWeight) * lineSpan
                    val nextLeft = (cursorRight - wFrac).coerceAtLeast(leftEdge)
                    if (slot.verseKey != currentKey) {
                        if (currentKey != null) {
                            boxesByVerse.getOrPut(currentKey) { mutableListOf() }
                                .add(AyahHighlightBox(spanLeft, top, spanRight, bottom))
                        }
                        currentKey = slot.verseKey
                        spanRight = cursorRight
                        spanLeft = nextLeft
                    } else {
                        spanLeft = nextLeft
                    }
                    cursorRight = nextLeft
                }
                if (currentKey != null) {
                    boxesByVerse.getOrPut(currentKey) { mutableListOf() }
                        .add(AyahHighlightBox(spanLeft, top, spanRight, bottom))
                }
            }

            boxesByVerse
        } catch (t: Throwable) {
            Log.w("AyahBoundsRepo", "parse page layout error: ${t.message}")
            emptyMap()
        }
    }
}
