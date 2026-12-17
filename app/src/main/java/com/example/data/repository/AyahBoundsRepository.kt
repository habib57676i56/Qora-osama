package com.example.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import kotlin.math.abs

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
    private val pagesDir: File by lazy {
        File(context.filesDir, "mushaf_pages").apply { mkdirs() }
    }

    private val ayahInfoDbFile: File
        get() = File(dbDir, "ayahinfo_1260.db")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val dbMutex = Mutex()
    private val memoryCache = ConcurrentHashMap<String, List<AyahHighlightBox>>()
    private val pageSegmentsCache = ConcurrentHashMap<String, List<PageVerseSegment>>()
    private val pageLayoutCache = ConcurrentHashMap<Int, Map<String, List<AyahHighlightBox>>>()

    @Volatile
    private var lastDbAttemptMs = 0L

    @Volatile
    private var cachedDbBaseWidth: Float = 0f

    suspend fun preloadDatabase() = withContext(Dispatchers.IO) {
        ensureAyahInfoDbIfNeeded()
    }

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

        // Tier 2: Quran.com v4 word-line layout calibrated directly against actual page ink pixels
        val fromLayout = getBoxesFromPageLayout(page, surahNumber, ayahNumber)
        if (fromLayout.isNotEmpty()) {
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
                "https://android.quran.com/data/width_1260/ayahinfo_1260.zip",
                "https://android.quran.com/data/databases/ayahinfo_1260.zip",
                "https://android.quran.com/data/zips/ayahinfo_1260.zip",
                "https://android.quran.com/data/width_1024/ayahinfo_1024.zip",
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
                                        cachedDbBaseWidth = 0f
                                        memoryCache.clear()
                                        pageSegmentsCache.clear()
                                        pageLayoutCache.clear()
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

    /**
     * Determines the coordinate space width (1260 or 1024) globally from full-width pages (3..5),
     * NEVER from pages 1..2 whose ornamental frame narrows MAX(max_x) to ~930px even in 1260 DB!
     */
    private fun resolveDbScale(sqlite: SQLiteDatabase, imageWidthPx: Int, imageHeightPx: Int): Pair<Float, Float> {
        var baseW = cachedDbBaseWidth
        if (baseW <= 0f) {
            baseW = runCatching {
                sqlite.rawQuery(
                    "SELECT MAX(max_x) FROM glyphs WHERE page_number IN (3, 4, 5)",
                    null
                ).use { c ->
                    val maxX = if (c.moveToFirst()) c.getInt(0) else 0
                    when {
                        maxX > 1100 -> 1260f
                        maxX in 850..1100 -> 1024f
                        else -> imageWidthPx.toFloat().coerceAtLeast(1024f)
                    }
                }
            }.getOrDefault(1260f)
            cachedDbBaseWidth = baseW
        }
        val aspectRatio = imageHeightPx.toFloat().coerceAtLeast(1f) / imageWidthPx.toFloat().coerceAtLeast(1f)
        val scaleY = baseW * aspectRatio
        return baseW to scaleY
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
                val (dbScaleX, dbScaleY) = resolveDbScale(sqlite, imageWidthPx, imageHeightPx)
                val padX = 4f
                val padY = 2f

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
                        val minX = (cursor.getInt(0).toFloat() - padX)
                        val minY = (cursor.getInt(1).toFloat() - padY)
                        val maxX = (cursor.getInt(2).toFloat() + padX)
                        val maxY = (cursor.getInt(3).toFloat() + padY)

                        val left = (minX / dbScaleX).coerceIn(0.01f, 0.98f)
                        val top = (minY / dbScaleY).coerceIn(0.01f, 0.98f)
                        val right = (maxX / dbScaleX).coerceIn(left + 0.008f, 0.99f)
                        val bottom = (maxY / dbScaleY).coerceIn(top + 0.008f, 0.99f)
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
                val (dbScaleX, dbScaleY) = resolveDbScale(sqlite, imageWidthPx, imageHeightPx)
                val padX = 4f
                val padY = 2f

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
                        val minX = cursor.getInt(2).toFloat() - padX
                        val minY = cursor.getInt(3).toFloat() - padY
                        val maxX = cursor.getInt(4).toFloat() + padX
                        val maxY = cursor.getInt(5).toFloat() + padY

                        val left = (minX / dbScaleX).coerceIn(0.01f, 0.98f)
                        val top = (minY / dbScaleY).coerceIn(0.01f, 0.98f)
                        val right = (maxX / dbScaleX).coerceIn(left + 0.008f, 0.99f)
                        val bottom = (maxY / dbScaleY).coerceIn(top + 0.008f, 0.99f)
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
        val pageFile = getCachedPageImageFile(pageNumber)
        val hasImage = pageFile.exists() && pageFile.length() > 4096L
        pageLayoutCache[pageNumber]?.let { cached ->
            // Re-calibrate once the page image PNG is on disk so ink bands match the exact pixels
            if (!hasImage) return cached
        }

        val cacheFile = File(layoutCacheDir, "layout_v2_$pageNumber.json")
        val jsonString = if (cacheFile.exists() && cacheFile.length() > 100L) {
            cacheFile.readText()
        } else {
            val url = "https://api.quran.com/api/v4/verses/by_page/$pageNumber?words=true&word_fields=line_number,text_uthmani,char_type_name"
            val fetched = runCatching {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull() ?: return emptyMap()
            runCatching { cacheFile.writeText(fetched) }
            fetched
        }

        val parsed = parseQuranComPageLayout(pageNumber, jsonString, if (hasImage) pageFile else null)
        if (parsed.isNotEmpty() && hasImage) {
            pageLayoutCache[pageNumber] = parsed
        }
        return parsed
    }

    private fun getCachedPageImageFile(pageNumber: Int): File {
        val padded = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES).toString().padStart(3, '0')
        return File(pagesDir, "page_$padded.png")
    }

    private data class InkBand(val top: Float, val bottom: Float, val left: Float, val right: Float)

    /**
     * Scans a downsampled Mushaf page image for dark charcoal/black Arabic text ink bands
     * (filtering out gold/green ornamental frames) so line boundaries and left/right ink edges
     * snap directly from the first letter to the end-of-verse circle.
     */
    private fun detectInkBands(pageFile: File, isOpeningPage: Boolean): List<InkBand> {
        var bmp: Bitmap? = null
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            bmp = BitmapFactory.decodeFile(pageFile.absolutePath, opts) ?: return emptyList()
            val w = bmp.width
            val h = bmp.height
            if (w < 60 || h < 80) return emptyList()

            val xMin = ((if (isOpeningPage) 0.19f else 0.068f) * w).toInt().coerceIn(0, w - 1)
            val xMax = ((if (isOpeningPage) 0.81f else 0.932f) * w).toInt().coerceIn(xMin + 1, w - 1)
            val yMin = ((if (isOpeningPage) 0.27f else 0.062f) * h).toInt().coerceIn(0, h - 1)
            val yMax = ((if (isOpeningPage) 0.77f else 0.938f) * h).toInt().coerceIn(yMin + 1, h - 1)

            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)

            val rowCounts = IntArray(h)
            val rowMinX = IntArray(h) { w }
            val rowMaxX = IntArray(h) { 0 }

            for (y in yMin..yMax) {
                var count = 0
                val rowOffset = y * w
                for (x in xMin..xMax) {
                    val c = pixels[rowOffset + x]
                    val a = (c ushr 24) and 0xFF
                    if (a < 110) continue
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    val lum = (r * 30 + g * 59 + b * 11) / 100
                    // Dark neutral ink (ignores gold/green decorative borders and light paper)
                    if (lum < 125 && (maxC - minC) < 58) {
                        count++
                        if (x < rowMinX[y]) rowMinX[y] = x
                        if (x > rowMaxX[y]) rowMaxX[y] = x
                    }
                }
                rowCounts[y] = count
            }

            // Group rows with dark ink into horizontal text line bands
            val bands = mutableListOf<InkBand>()
            val minInkPerRow = if (isOpeningPage) 5 else 3
            var inBand = false
            var bandStart = 0
            var gapTolerance = 0

            for (y in yMin..yMax) {
                if (rowCounts[y] >= minInkPerRow) {
                    if (!inBand) {
                        inBand = true
                        bandStart = y
                    }
                    gapTolerance = 0
                } else if (inBand) {
                    gapTolerance++
                    if (gapTolerance > 2) {
                        val bandEnd = y - gapTolerance
                        if ((bandEnd - bandStart) >= 5) {
                            var bMinX = w
                            var bMaxX = 0
                            for (ry in bandStart..bandEnd) {
                                if (rowCounts[ry] >= 1) {
                                    if (rowMinX[ry] < bMinX) bMinX = rowMinX[ry]
                                    if (rowMaxX[ry] > bMaxX) bMaxX = rowMaxX[ry]
                                }
                            }
                            if (bMaxX > bMinX + 8) {
                                bands.add(
                                    InkBand(
                                        top = ((bandStart - 1).toFloat() / h).coerceIn(0.01f, 0.98f),
                                        bottom = ((bandEnd + 2).toFloat() / h).coerceIn(0.02f, 0.99f),
                                        left = ((bMinX - 2).toFloat() / w).coerceIn(0.02f, 0.98f),
                                        right = ((bMaxX + 2).toFloat() / w).coerceIn(0.03f, 0.99f)
                                    )
                                )
                            }
                        }
                        inBand = false
                    }
                }
            }
            if (inBand && (yMax - bandStart) >= 5) {
                var bMinX = w
                var bMaxX = 0
                for (ry in bandStart..yMax) {
                    if (rowCounts[ry] >= 1) {
                        if (rowMinX[ry] < bMinX) bMinX = rowMinX[ry]
                        if (rowMaxX[ry] > bMaxX) bMaxX = rowMaxX[ry]
                    }
                }
                if (bMaxX > bMinX + 8) {
                    bands.add(
                        InkBand(
                            top = ((bandStart - 1).toFloat() / h).coerceIn(0.01f, 0.98f),
                            bottom = ((yMax + 2).toFloat() / h).coerceIn(0.02f, 0.99f),
                            left = ((bMinX - 2).toFloat() / w).coerceIn(0.02f, 0.98f),
                            right = ((bMaxX + 2).toFloat() / w).coerceIn(0.03f, 0.99f)
                        )
                    )
                }
            }

            // Filter out tiny stray noise bands (< 1.2% page height) if we found multiple real lines
            bands.filter { (it.bottom - it.top) >= 0.013f }
        } catch (t: Throwable) {
            Log.w("AyahBoundsRepo", "detectInkBands fallback: ${t.message}")
            emptyList()
        } finally {
            bmp?.recycle()
        }
    }

    private data class WordSlot(val verseKey: String, val line: Int, val weight: Int)

    private fun parseQuranComPageLayout(
        pageNumber: Int,
        jsonString: String,
        pageImageFile: File?
    ): Map<String, List<AyahHighlightBox>> {
        return try {
            val root = JSONObject(jsonString)
            val verses = root.optJSONArray("verses") ?: return emptyMap()

            val slotsByLine = HashMap<Int, MutableList<WordSlot>>()

            for (i in 0 until verses.length()) {
                val v = verses.getJSONObject(i)
                val key = v.getString("verse_key")
                val words = v.optJSONArray("words") ?: continue
                for (wIdx in 0 until words.length()) {
                    val w = words.getJSONObject(wIdx)
                    val line = w.optInt("line_number", 1).coerceIn(1, 15)
                    val charType = w.optString("char_type_name", "word")
                    val text = w.optString("text_uthmani", "")
                    // Measure base Arabic letter count (strip harakat) so diacritics never skew horizontal splits;
                    // End-of-verse circle ("end") gets weight 5 so the highlight always reaches the end of the circle.
                    val baseLen = QuranMetadata.stripArabicDiacritics(text).trim().length
                    val weight = if (charType == "end") 5 else (baseLen.coerceAtLeast(2) + 2)
                    slotsByLine.getOrPut(line) { mutableListOf() }.add(WordSlot(key, line, weight))
                }
            }

            val isOpeningPage = pageNumber <= 2
            val detectedBands = if (pageImageFile != null && pageImageFile.exists()) {
                detectInkBands(pageImageFile, isOpeningPage)
            } else {
                emptyList()
            }

            val sortedLineEntries = slotsByLine.entries.sortedBy { it.key }
            val boxesByVerse = HashMap<String, MutableList<AyahHighlightBox>>()

            if (isOpeningPage) {
                val defaultTop = 0.312f
                val defaultBottom = 0.728f
                val defaultLeft = 0.205f
                val defaultRight = 0.795f

                // On Page 2, line 2 is Bismillah (not inside verse words array), so ink bands may include Bismillah at index 0
                val expectedLineNumbers = sortedLineEntries.map { it.key }
                val bandList = if (pageNumber == 2 && detectedBands.size == expectedLineNumbers.size + 1) {
                    detectedBands.drop(1)
                } else {
                    detectedBands
                }

                val lineCount = sortedLineEntries.size.coerceAtLeast(1)
                val fallbackLineH = (defaultBottom - defaultTop) / lineCount

                sortedLineEntries.forEachIndexed { idx, (_, slots) ->
                    val band = if (bandList.size == sortedLineEntries.size) bandList[idx] else null
                    val top = band?.top ?: (defaultTop + idx * fallbackLineH)
                    val bottom = band?.bottom ?: (top + fallbackLineH * 0.88f)
                    val rightEdge = band?.right ?: defaultRight
                    val leftEdge = band?.left ?: defaultLeft

                    appendSlotsOnLine(boxesByVerse, slots, top, bottom, leftEdge, rightEdge)
                }
            } else {
                val topMargin = 0.070f
                val bottomMargin = 0.928f
                val lineHeight = (bottomMargin - topMargin) / 15f
                val defaultLeft = 0.075f
                val defaultRight = 0.925f

                sortedLineEntries.forEach { (lineNum, slots) ->
                    val idx = (lineNum - 1).coerceIn(0, 14)
                    val nominalCenterY = topMargin + (idx + 0.5f) * lineHeight
                    val matchedBand = detectedBands.minByOrNull { band ->
                        val bandCenter = (band.top + band.bottom) / 2f
                        abs(bandCenter - nominalCenterY)
                    }?.takeIf { band ->
                        val bandCenter = (band.top + band.bottom) / 2f
                        abs(bandCenter - nominalCenterY) <= lineHeight * 0.65f
                    }

                    val top = matchedBand?.top ?: (topMargin + idx * lineHeight + lineHeight * 0.06f)
                    val bottom = matchedBand?.bottom ?: (top + lineHeight * 0.86f)

                    val totalWeight = slots.sumOf { it.weight }.coerceAtLeast(1).toFloat()
                    val leftEdge: Float
                    val rightEdge: Float
                    if (matchedBand != null) {
                        leftEdge = matchedBand.left
                        rightEdge = matchedBand.right
                    } else if (totalWeight < 48f) {
                        val frac = (totalWeight / 68f).coerceIn(0.28f, 0.95f)
                        val span = (defaultRight - defaultLeft) * frac
                        leftEdge = 0.5f - span / 2f
                        rightEdge = 0.5f + span / 2f
                    } else {
                        leftEdge = defaultLeft
                        rightEdge = defaultRight
                    }

                    appendSlotsOnLine(boxesByVerse, slots, top, bottom, leftEdge, rightEdge)
                }
            }

            boxesByVerse
        } catch (t: Throwable) {
            Log.w("AyahBoundsRepo", "parse page layout error: ${t.message}")
            emptyMap()
        }
    }

    private fun appendSlotsOnLine(
        boxesByVerse: HashMap<String, MutableList<AyahHighlightBox>>,
        slots: List<WordSlot>,
        top: Float,
        bottom: Float,
        leftEdge: Float,
        rightEdge: Float
    ) {
        val lineSpan = (rightEdge - leftEdge).coerceAtLeast(0.02f)
        val totalWeight = slots.sumOf { it.weight }.coerceAtLeast(1).toFloat()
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
}
