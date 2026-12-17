package com.example.ui.memorization

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.QuranAudioController
import com.example.audio.QuranSpeechTasmeeEngine
import com.example.audio.SpeechTasmeeState
import com.example.data.local.AyahEntity
import com.example.data.local.DailyGoalLogEntity
import com.example.data.local.MemorizationProgressEntity
import com.example.data.local.MushafDatabase
import com.example.data.local.RecitationRecordingEntity
import com.example.data.metadata.QuranMetadata
import com.example.data.model.MemorizationStatus
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserSettings
import com.example.data.repository.AyahBoundsRepository
import com.example.data.repository.MushafPageRepository
import com.example.data.repository.PageVerseSegment
import com.example.data.repository.QuranDataSyncRepository
import com.example.ui.reader.PageLoadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FloatingTickerBanner(
    val title: String,
    val subtitle: String,
    val isSuccess: Boolean = false
)

class MemorizationViewModel(
    private val context: Context,
    private val db: MushafDatabase,
    private val prefs: AppPreferences,
    private val pageRepo: MushafPageRepository,
    private val ayahBoundsRepo: AyahBoundsRepository,
    private val syncRepo: QuranDataSyncRepository,
    val audioController: QuranAudioController
) : ViewModel() {

    private val speechEngine = QuranSpeechTasmeeEngine(context)

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val allProgress: StateFlow<List<MemorizationProgressEntity>> = db.memorizationDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dueRevisions: StateFlow<List<MemorizationProgressEntity>> =
        db.memorizationDao().observeDueRevisions(System.currentTimeMillis())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recordings: StateFlow<List<RecitationRecordingEntity>> = db.recordingDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speechState: StateFlow<SpeechTasmeeState> = speechEngine.state

    private val _examPage = MutableStateFlow(1)
    val examPage: StateFlow<Int> = _examPage.asStateFlow()

    private val _examVerses = MutableStateFlow<List<AyahEntity>>(emptyList())
    val examVerses: StateFlow<List<AyahEntity>> = _examVerses.asStateFlow()

    private val _pageImageState = MutableStateFlow<PageLoadState>(PageLoadState.Loading)
    val pageImageState: StateFlow<PageLoadState> = _pageImageState.asStateFlow()

    private val _pageSegments = MutableStateFlow<List<PageVerseSegment>>(emptyList())
    val pageSegments: StateFlow<List<PageVerseSegment>> = _pageSegments.asStateFlow()

    private val _revealedVerseKeys = MutableStateFlow<Set<String>>(emptySet())
    val revealedVerseKeys: StateFlow<Set<String>> = _revealedVerseKeys.asStateFlow()

    private val _targetVerseKey = MutableStateFlow<String?>(null)
    val targetVerseKey: StateFlow<String?> = _targetVerseKey.asStateFlow()

    private val _justMatchedKey = MutableStateFlow<String?>(null)
    val justMatchedKey: StateFlow<String?> = _justMatchedKey.asStateFlow()

    private val _lastMatchScore = MutableStateFlow(0f)
    val lastMatchScore: StateFlow<Float> = _lastMatchScore.asStateFlow()

    private val _tickerBanner = MutableStateFlow<FloatingTickerBanner?>(null)
    val tickerBanner: StateFlow<FloatingTickerBanner?> = _tickerBanner.asStateFlow()

    private var bannerClearJob: Job? = null
    private var matchFlashJob: Job? = null
    private var speechBufferAccumulated = StringBuilder()

    init {
        setExamPage(1)
    }

    fun setExamPage(page: Int) {
        val clamped = page.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        _examPage.value = clamped
        _revealedVerseKeys.value = emptySet()
        _justMatchedKey.value = null
        _lastMatchScore.value = 0f
        speechBufferAccumulated.clear()
        speechEngine.clearLiveText()

        loadExamPageAssets(clamped)
    }

    private fun loadExamPageAssets(page: Int) {
        viewModelScope.launch {
            if (pageRepo.isPageCached(page)) {
                _pageImageState.value = PageLoadState.Ready(pageRepo.getLocalPageFile(page))
            } else {
                _pageImageState.value = PageLoadState.Loading
                val result = pageRepo.getOrFetchPageFile(page)
                _pageImageState.value = result.fold(
                    onSuccess = { PageLoadState.Ready(it) },
                    onFailure = { PageLoadState.Error(it.message ?: "تعذر تحميل الصفحة") }
                )
            }
            pageRepo.prefetchAdjacentPages(page)
        }

        viewModelScope.launch(Dispatchers.IO) {
            val verses = syncRepo.getOrFetchPageVerses(page)
            _examVerses.value = verses
            val segments = ayahBoundsRepo.getAllVerseBoxesOnPage(page)
            _pageSegments.value = segments
            val firstKey = segments.firstOrNull()?.let { "${it.surah}:${it.ayah}" }
                ?: verses.firstOrNull()?.let { "${it.surahNumber}:${it.ayahNumber}" }
            _targetVerseKey.value = firstKey
        }
    }

    fun toggleVerseReveal(verseKey: String) {
        val current = _revealedVerseKeys.value
        _revealedVerseKeys.value = if (current.contains(verseKey)) {
            current - verseKey
        } else {
            current + verseKey
        }
        _targetVerseKey.value = verseKey
    }

    fun hideAllVersesOnPage() {
        _revealedVerseKeys.value = emptySet()
        _justMatchedKey.value = null
        _lastMatchScore.value = 0f
        val first = _pageSegments.value.firstOrNull()?.let { "${it.surah}:${it.ayah}" }
            ?: _examVerses.value.firstOrNull()?.let { "${it.surahNumber}:${it.ayahNumber}" }
        _targetVerseKey.value = first
        showTimedBanner("تم إخفاء آيات الصفحة", "ابدأ بالتسميع الصوتي أو اضغط على أي سطر لكشفه", isSuccess = false, durationMs = 2600L)
    }

    fun revealAllVersesOnPage() {
        val all = (_pageSegments.value.map { "${it.surah}:${it.ayah}" } +
            _examVerses.value.map { "${it.surahNumber}:${it.ayahNumber}" }).toSet()
        _revealedVerseKeys.value = all
    }

    fun revealHintForTargetVerse() {
        val key = _targetVerseKey.value ?: return
        val parts = key.split(":")
        val s = parts.getOrNull(0)?.toIntOrNull() ?: return
        val a = parts.getOrNull(1)?.toIntOrNull() ?: return
        val verse = _examVerses.value.firstOrNull { it.surahNumber == s && it.ayahNumber == a } ?: return
        val previewWords = verse.uthmaniText.split(" ").take(3).joinToString(" ")
        showTimedBanner(
            title = "تلميح الآية $a",
            subtitle = "$previewWords ...",
            isSuccess = false,
            durationMs = 3400L
        )
    }

    fun playTargetOrPageStart() {
        val key = _targetVerseKey.value
        val parts = key?.split(":")
        val s = parts?.getOrNull(0)?.toIntOrNull()
        val a = parts?.getOrNull(1)?.toIntOrNull()
        if (s != null && a != null) {
            audioController.playVerse(s, a, _examPage.value)
        } else {
            val first = _examVerses.value.firstOrNull()
            if (first != null) {
                audioController.playVerse(first.surahNumber, first.ayahNumber, _examPage.value)
            } else {
                val surah = QuranMetadata.getSurahForPage(_examPage.value)
                audioController.playVerse(surah.number, 1, _examPage.value)
            }
        }
    }

    fun startVoiceTasmee() {
        speechBufferAccumulated.clear()
        speechEngine.startListening { recognizedPhrase ->
            handleSpokenPhrase(recognizedPhrase)
        }
    }

    fun stopVoiceTasmee() {
        speechEngine.stopListening()
        speechBufferAccumulated.clear()
    }

    private fun handleSpokenPhrase(phrase: String) {
        val verses = _examVerses.value
        if (verses.isEmpty()) return

        val orderedKeys = if (_pageSegments.value.isNotEmpty()) {
            _pageSegments.value.map { "${it.surah}:${it.ayah}" }
        } else {
            verses.map { "${it.surahNumber}:${it.ayahNumber}" }
        }

        val currentTarget = _targetVerseKey.value ?: orderedKeys.firstOrNull() ?: return
        val parts = currentTarget.split(":")
        val s = parts.getOrNull(0)?.toIntOrNull() ?: return
        val a = parts.getOrNull(1)?.toIntOrNull() ?: return

        val targetAyah = verses.firstOrNull { it.surahNumber == s && it.ayahNumber == a } ?: return
        val combinedText = if (speechBufferAccumulated.isNotEmpty()) {
            "${speechBufferAccumulated} $phrase"
        } else {
            phrase
        }

        val directScore = QuranSpeechTasmeeEngine.scoreVerseMatch(phrase, targetAyah.uthmaniText)
        val combinedScore = QuranSpeechTasmeeEngine.scoreVerseMatch(combinedText, targetAyah.uthmaniText)
        val bestScore = maxOf(directScore, combinedScore)
        _lastMatchScore.value = bestScore

        // Also check if user recited the very next verse directly
        val currentIdx = orderedKeys.indexOf(currentTarget)
        val nextKey = if (currentIdx >= 0 && currentIdx + 1 < orderedKeys.size) orderedKeys[currentIdx + 1] else null

        val wordCount = QuranSpeechTasmeeEngine.normalizeArabicForMatch(targetAyah.uthmaniText).split(" ").size
        val threshold = when {
            wordCount <= 4 -> 0.50f
            wordCount <= 10 -> 0.48f
            else -> 0.42f
        }

        if (bestScore >= threshold) {
            onVerseMatched(currentTarget, targetAyah, nextKey)
        } else if (phrase.length >= 6) {
            // Keep brief rolling buffer for multi-phrase verses
            if (speechBufferAccumulated.length > 260) {
                speechBufferAccumulated.clear()
            }
            if (!speechBufferAccumulated.toString().endsWith(phrase)) {
                speechBufferAccumulated.append(" ").append(phrase)
            }
        }
    }

    private fun onVerseMatched(matchedKey: String, ayah: AyahEntity, nextKey: String?) {
        _revealedVerseKeys.value = _revealedVerseKeys.value + matchedKey
        _lastMatchScore.value = 1f
        speechBufferAccumulated.clear()
        speechEngine.clearLiveText()

        matchFlashJob?.cancel()
        matchFlashJob = viewModelScope.launch {
            _justMatchedKey.value = matchedKey
            delay(1800L)
            _justMatchedKey.value = null
        }

        val sName = QuranMetadata.getSurah(ayah.surahNumber).arabicName
        showTimedBanner(
            title = "أحسنت! تمت قراءة الآية ${ayah.ayahNumber} ($sName)",
            subtitle = ayah.uthmaniText,
            isSuccess = true,
            durationMs = 2800L
        )

        if (nextKey != null) {
            _targetVerseKey.value = nextKey
        } else {
            // Completed the whole page!
            updatePageStatus(_examPage.value, MemorizationStatus.MEMORIZED)
            showTimedBanner(
                title = "ما شاء الله! أتممت تسميع صفحة ${_examPage.value}",
                subtitle = "تم تسجيل الصفحة في سجل الحفظ بنجاح",
                isSuccess = true,
                durationMs = 3800L
            )
        }
    }

    private fun showTimedBanner(
        title: String,
        subtitle: String,
        isSuccess: Boolean,
        durationMs: Long
    ) {
        bannerClearJob?.cancel()
        _tickerBanner.value = FloatingTickerBanner(title, subtitle, isSuccess)
        bannerClearJob = viewModelScope.launch {
            delay(durationMs)
            _tickerBanner.value = null
        }
    }

    suspend fun findVerseAtPoint(page: Int, normX: Float, normY: Float, w: Int, h: Int): Pair<Int, Int>? {
        return ayahBoundsRepo.findVerseAtPoint(page, normX, normY, w, h)
    }

    fun updatePageStatus(pageNumber: Int, status: MemorizationStatus, notes: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.memorizationDao().getByPage(pageNumber)
            val now = System.currentTimeMillis()
            val strength = when (status) {
                MemorizationStatus.MEMORIZED -> ((existing?.strengthScore ?: 60) + 20).coerceAtMost(100)
                MemorizationStatus.IN_PROGRESS -> 40
                MemorizationStatus.REVISION_DUE -> 50
                MemorizationStatus.NOT_STARTED -> 0
            }
            val nextRevisionDays = when {
                strength >= 90 -> 14L
                strength >= 70 -> 7L
                else -> 2L
            }
            db.memorizationDao().upsert(
                MemorizationProgressEntity(
                    pageNumber = pageNumber,
                    status = status.name,
                    strengthScore = strength,
                    lastReviewedAt = now,
                    nextRevisionAt = now + nextRevisionDays * 86_400_000L,
                    notes = notes.ifEmpty { existing?.notes ?: "" }
                )
            )
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val goal = db.dailyGoalDao().getForDate(todayKey)
            db.dailyGoalDao().upsert(
                DailyGoalLogEntity(
                    dateKey = todayKey,
                    pagesRead = goal?.pagesRead ?: 0,
                    ayahsMemorized = (goal?.ayahsMemorized ?: 0) + if (status == MemorizationStatus.MEMORIZED) 1 else 0,
                    pagesRevised = (goal?.pagesRevised ?: 0) + 1
                )
            )
        }
    }

    fun saveRecording(pageNumber: Int, file: File, durationMs: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = QuranMetadata.getSurahForPage(pageNumber)
            db.recordingDao().insert(
                RecitationRecordingEntity(
                    surahNumber = surah.number,
                    ayahStart = 1,
                    ayahEnd = surah.ayahCount,
                    pageNumber = pageNumber,
                    filePath = file.absolutePath,
                    durationMs = durationMs
                )
            )
        }
    }

    fun deleteRecording(rec: RecitationRecordingEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(rec.filePath).delete() }
            db.recordingDao().deleteById(rec.id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechEngine.stopListening()
    }

    class Factory(
        private val context: Context,
        private val db: MushafDatabase,
        private val prefs: AppPreferences,
        private val pageRepo: MushafPageRepository,
        private val ayahBoundsRepo: AyahBoundsRepository,
        private val syncRepo: QuranDataSyncRepository,
        private val audioController: QuranAudioController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MemorizationViewModel(
                context, db, prefs, pageRepo, ayahBoundsRepo, syncRepo, audioController
            ) as T
        }
    }
}
