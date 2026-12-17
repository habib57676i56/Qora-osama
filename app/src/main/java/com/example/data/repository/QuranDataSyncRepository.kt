package com.example.data.repository

import android.content.Context
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.MemorizationProgressEntity
import com.example.data.local.MushafDatabase
import com.example.data.local.VerseNoteEntity
import com.example.data.metadata.QuranMetadata
import com.example.data.metadata.SeededVerses
import com.example.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class QuranSyncState(
    val isSyncing: Boolean = false,
    val progressLabel: String = "",
    val totalVersesInDb: Int = 0,
    val audioStorageBytes: Long = 0L,
    val downloadedAudioFiles: Int = 0,
    val errorMessage: String? = null
)

class QuranDataSyncRepository(
    private val context: Context,
    private val db: MushafDatabase,
    private val prefs: AppPreferences
) {
    private val audioDir: File by lazy {
        File(context.filesDir, "quran_audio").apply { mkdirs() }
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    private val _syncState = MutableStateFlow(QuranSyncState())
    val syncState: StateFlow<QuranSyncState> = _syncState.asStateFlow()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val count = db.ayahDao().getCount()
        if (count == 0) {
            db.ayahDao().insertAll(SeededVerses.initialVerses)
        }
        refreshStats()
    }

    suspend fun refreshStats() = withContext(Dispatchers.IO) {
        val count = db.ayahDao().getCount()
        var audioBytes = 0L
        var audioFiles = 0
        audioDir.walkTopDown().filter { it.isFile && it.length() > 1024L }.forEach {
            audioBytes += it.length()
            audioFiles++
        }
        _syncState.value = _syncState.value.copy(
            totalVersesInDb = count,
            audioStorageBytes = audioBytes,
            downloadedAudioFiles = audioFiles
        )
    }

    suspend fun getOrFetchPageVerses(pageNumber: Int): List<AyahEntity> = withContext(Dispatchers.IO) {
        val page = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        val existing = db.ayahDao().getAyahsByPage(page)
        if (existing.isNotEmpty() && existing.any { it.uthmaniText.isNotBlank() }) {
            return@withContext existing
        }

        val fetched = runCatching {
            val uthmaniJson = fetchJson("https://api.alquran.cloud/v1/page/$page/quran-uthmani")
            val tafsirJson = runCatching { fetchJson("https://api.alquran.cloud/v1/page/$page/ar.muyassar") }.getOrNull()
            val enJson = runCatching { fetchJson("https://api.alquran.cloud/v1/page/$page/en.sahih") }.getOrNull()

            val tafsirMap = HashMap<Int, String>()
            tafsirJson?.optJSONObject("data")?.optJSONArray("ayahs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    tafsirMap[o.getInt("number")] = o.optString("text", "")
                }
            }
            val enMap = HashMap<Int, String>()
            enJson?.optJSONObject("data")?.optJSONArray("ayahs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    enMap[o.getInt("number")] = o.optString("text", "")
                }
            }

            val ayahsArray = uthmaniJson.getJSONObject("data").getJSONArray("ayahs")
            val list = ArrayList<AyahEntity>(ayahsArray.length())
            for (i in 0 until ayahsArray.length()) {
                val o = ayahsArray.getJSONObject(i)
                val id = o.getInt("number")
                val surahNumber = o.getJSONObject("surah").getInt("number")
                val ayahNum = o.getInt("numberInSurah")
                val text = o.getString("text")
                val juz = o.optInt("juz", 1).coerceIn(1, 30)
                val hizbQuarter = o.optInt("hizbQuarter", 1).coerceIn(1, 240)
                val sajdaRaw = o.opt("sajda")
                val hasSajda = sajdaRaw is Boolean && sajdaRaw || sajdaRaw is JSONObject

                list.add(
                    AyahEntity(
                        id = id,
                        surahNumber = surahNumber,
                        ayahNumber = ayahNum,
                        pageNumber = page,
                        juzNumber = juz,
                        hizbQuarter = hizbQuarter,
                        sajda = hasSajda,
                        uthmaniText = text,
                        normalizedText = QuranMetadata.stripArabicDiacritics(text),
                        englishTranslation = enMap[id] ?: "",
                        tafsirMuyassar = tafsirMap[id] ?: ""
                    )
                )
            }
            if (list.isNotEmpty()) {
                db.ayahDao().insertAll(list)
                refreshStats()
            }
            list
        }.getOrDefault(existing)

        fetched
    }

    suspend fun syncCompleteQuranData(): Result<Int> = withContext(Dispatchers.IO) {
        if (_syncState.value.isSyncing) return@withContext Result.success(db.ayahDao().getCount())
        _syncState.value = _syncState.value.copy(
            isSyncing = true,
            progressLabel = "جاري تحميل النص العثماني الموثق (6,236 آية)...",
            errorMessage = null
        )

        try {
            val uthmaniJson = fetchJson("https://api.alquran.cloud/v1/quran/quran-uthmani")
            _syncState.value = _syncState.value.copy(progressLabel = "جاري تحميل التفسير الميسر...")
            val tafsirJson = runCatching { fetchJson("https://api.alquran.cloud/v1/quran/ar.muyassar") }.getOrNull()
            _syncState.value = _syncState.value.copy(progressLabel = "جاري تحميل الترجمة الإنجليزية...")
            val enJson = runCatching { fetchJson("https://api.alquran.cloud/v1/quran/en.sahih") }.getOrNull()

            val tafsirMap = parseSurahAyahTextMap(tafsirJson)
            val enMap = parseSurahAyahTextMap(enJson)

            val surahsArray = uthmaniJson.getJSONObject("data").getJSONArray("surahs")
            val entities = ArrayList<AyahEntity>(6236)

            for (sIdx in 0 until surahsArray.length()) {
                val surahObj = surahsArray.getJSONObject(sIdx)
                val surahNumber = surahObj.getInt("number")
                val ayahsArray = surahObj.getJSONArray("ayahs")
                for (aIdx in 0 until ayahsArray.length()) {
                    val ayahObj = ayahsArray.getJSONObject(aIdx)
                    val id = ayahObj.getInt("number")
                    val ayahNum = ayahObj.getInt("numberInSurah")
                    val text = ayahObj.getString("text")
                    val page = ayahObj.optInt("page", 1).coerceIn(1, 604)
                    val juz = ayahObj.optInt("juz", 1).coerceIn(1, 30)
                    val hizbQuarter = ayahObj.optInt("hizbQuarter", 1).coerceIn(1, 240)
                    val sajdaRaw = ayahObj.opt("sajda")
                    val hasSajda = when (sajdaRaw) {
                        is Boolean -> sajdaRaw
                        is JSONObject -> true
                        else -> false
                    }
                    val key = surahNumber * 1000 + ayahNum
                    entities.add(
                        AyahEntity(
                            id = id,
                            surahNumber = surahNumber,
                            ayahNumber = ayahNum,
                            pageNumber = page,
                            juzNumber = juz,
                            hizbQuarter = hizbQuarter,
                            sajda = hasSajda,
                            uthmaniText = text,
                            normalizedText = QuranMetadata.stripArabicDiacritics(text),
                            englishTranslation = enMap[key] ?: "",
                            tafsirMuyassar = tafsirMap[key] ?: ""
                        )
                    )
                }
            }

            if (entities.size >= 6200) {
                db.ayahDao().insertAll(entities)
                prefs.setQuranTextSynced(true)
            }
            refreshStats()
            _syncState.value = _syncState.value.copy(
                isSyncing = false,
                progressLabel = "تم التحديث بنجاح (${entities.size} آية)"
            )
            Result.success(entities.size)
        } catch (t: Throwable) {
            _syncState.value = _syncState.value.copy(
                isSyncing = false,
                progressLabel = "",
                errorMessage = "تعذر تحميل قاعدة الآيات والتفسير: ${t.localizedMessage ?: "خطأ في الاتصال"}"
            )
            Result.failure(t)
        }
    }

    fun getLocalAudioFile(reciterId: String, surah: Int, ayah: Int): File {
        val dir = File(audioDir, reciterId).apply { mkdirs() }
        val s = surah.toString().padStart(3, '0')
        val a = ayah.toString().padStart(3, '0')
        return File(dir, "$s$a.mp3")
    }

    suspend fun downloadSurahAudio(reciterId: String, surahNumber: Int): Result<Int> = withContext(Dispatchers.IO) {
        val reciter = QuranMetadata.reciters.firstOrNull { it.id == reciterId } ?: QuranMetadata.reciters.first()
        val surah = QuranMetadata.getSurah(surahNumber)
        var downloaded = 0
        _syncState.value = _syncState.value.copy(
            isSyncing = true,
            progressLabel = "جاري تحميل تلاوة سورة ${surah.arabicName} (${reciter.arabicName})..."
        )
        try {
            for (ayah in 1..surah.ayahCount) {
                val target = getLocalAudioFile(reciter.id, surahNumber, ayah)
                if (!target.exists() || target.length() < 1024L) {
                    val url = QuranMetadata.getAyahAudioUrl(reciter, surahNumber, ayah)
                    val request = Request.Builder().url(url).build()
                    client.newCall(request).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val bytes = resp.body?.bytes()
                            if (bytes != null && bytes.size > 512) {
                                target.writeBytes(bytes)
                                downloaded++
                            }
                        }
                    }
                }
                _syncState.value = _syncState.value.copy(
                    progressLabel = "سورة ${surah.arabicName}: آية $ayah / ${surah.ayahCount}"
                )
            }
            refreshStats()
            _syncState.value = _syncState.value.copy(isSyncing = false, progressLabel = "")
            Result.success(downloaded)
        } catch (t: Throwable) {
            _syncState.value = _syncState.value.copy(
                isSyncing = false,
                progressLabel = "",
                errorMessage = "تعذر تحميل التلاوة: ${t.localizedMessage}"
            )
            Result.failure(t)
        }
    }

    suspend fun clearDownloadedAudio() = withContext(Dispatchers.IO) {
        audioDir.deleteRecursively()
        audioDir.mkdirs()
        refreshStats()
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val bookmarksArr = JSONArray()
        db.bookmarkDao().getAllOnce().forEach { b ->
            bookmarksArr.put(JSONObject().apply {
                put("pageNumber", b.pageNumber)
                put("surahNumber", b.surahNumber)
                put("ayahNumber", b.ayahNumber)
                put("label", b.label)
                put("colorHex", b.colorHex)
                put("isPrivate", b.isPrivate)
                put("createdAt", b.createdAt)
            })
        }
        root.put("bookmarks", bookmarksArr)

        val notesArr = JSONArray()
        db.verseNoteDao().getAllOnce().forEach { n ->
            notesArr.put(JSONObject().apply {
                put("surahNumber", n.surahNumber)
                put("ayahNumber", n.ayahNumber)
                put("pageNumber", n.pageNumber)
                put("noteText", n.noteText)
                put("isFavorite", n.isFavorite)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("verseNotes", notesArr)

        val memArr = JSONArray()
        db.memorizationDao().getAllOnce().forEach { m ->
            memArr.put(JSONObject().apply {
                put("pageNumber", m.pageNumber)
                put("status", m.status)
                put("strengthScore", m.strengthScore)
                put("lastReviewedAt", m.lastReviewedAt)
                put("nextRevisionAt", m.nextRevisionAt)
                put("notes", m.notes)
            })
        }
        root.put("memorization", memArr)

        root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonText)
            var restored = 0
            root.optJSONArray("bookmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.bookmarkDao().insert(
                        BookmarkEntity(
                            pageNumber = o.getInt("pageNumber"),
                            surahNumber = o.getInt("surahNumber"),
                            ayahNumber = o.optInt("ayahNumber", 1),
                            label = o.getString("label"),
                            colorHex = o.getLong("colorHex"),
                            isPrivate = o.optBoolean("isPrivate", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restored++
                }
            }
            root.optJSONArray("verseNotes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.verseNoteDao().upsert(
                        VerseNoteEntity(
                            surahNumber = o.getInt("surahNumber"),
                            ayahNumber = o.getInt("ayahNumber"),
                            pageNumber = o.getInt("pageNumber"),
                            noteText = o.optString("noteText", ""),
                            isFavorite = o.optBoolean("isFavorite", false),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                    restored++
                }
            }
            root.optJSONArray("memorization")?.let { arr ->
                val list = mutableListOf<MemorizationProgressEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        MemorizationProgressEntity(
                            pageNumber = o.getInt("pageNumber"),
                            status = o.getString("status"),
                            strengthScore = o.optInt("strengthScore", 0),
                            lastReviewedAt = o.optLong("lastReviewedAt", System.currentTimeMillis()),
                            nextRevisionAt = o.optLong("nextRevisionAt", System.currentTimeMillis()),
                            notes = o.optString("notes", "")
                        )
                    )
                    restored++
                }
                db.memorizationDao().insertAll(list)
            }
            Result.success(restored)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun fetchJson(url: String): JSONObject {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body?.string() ?: throw IllegalStateException("Empty response")
            return JSONObject(body)
        }
    }

    private fun parseSurahAyahTextMap(json: JSONObject?): Map<Int, String> {
        if (json == null) return emptyMap()
        val result = HashMap<Int, String>(6236)
        val surahs = json.optJSONObject("data")?.optJSONArray("surahs") ?: return emptyMap()
        for (i in 0 until surahs.length()) {
            val surahObj = surahs.getJSONObject(i)
            val sNum = surahObj.getInt("number")
            val ayahs = surahObj.getJSONArray("ayahs")
            for (j in 0 until ayahs.length()) {
                val aObj = ayahs.getJSONObject(j)
                val aNum = aObj.getInt("numberInSurah")
                result[sNum * 1000 + aNum] = aObj.optString("text", "")
            }
        }
        return result
    }
}
