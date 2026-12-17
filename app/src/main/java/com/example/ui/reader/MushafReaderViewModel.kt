package com.example.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.QuranAudioController
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DailyGoalLogEntity
import com.example.data.local.MushafDatabase
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.VerseNoteEntity
import com.example.data.metadata.QuranMetadata
import com.example.data.model.PageOrientationMode
import com.example.data.model.PageTransitionStyle
import com.example.data.model.ReadingColorMode
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserSettings
import com.example.data.repository.AyahBoundsRepository
import com.example.data.repository.AyahHighlightBox
import com.example.data.repository.MushafPageRepository
import com.example.data.repository.QuranDataSyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface PageLoadState {
    data object Loading : PageLoadState
    data class Ready(val file: File) : PageLoadState
    data class Error(val message: String) : PageLoadState
}

class MushafReaderViewModel(
    private val db: MushafDatabase,
    private val prefs: AppPreferences,
    private val pageRepo: MushafPageRepository,
    private val ayahBoundsRepo: AyahBoundsRepository,
    private val syncRepo: QuranDataSyncRepository,
    val audioController: QuranAudioController
) : ViewModel() {

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _currentPage = MutableStateFlow(1)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _isFullScreen = MutableStateFlow(false)
    val isFullScreen: StateFlow<Boolean> = _isFullScreen.asStateFlow()

    private val _showBottomVerseTicker = MutableStateFlow(true)
    val showBottomVerseTicker: StateFlow<Boolean> = _showBottomVerseTicker.asStateFlow()

    private val _pageStates = MutableStateFlow<Map<Int, PageLoadState>>(emptyMap())
    val pageStates: StateFlow<Map<Int, PageLoadState>> = _pageStates.asStateFlow()

    private val sessionVisitedPages = mutableSetOf<Int>()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentPageAyahs: StateFlow<List<AyahEntity>> = _currentPage
        .flatMapLatest { page -> db.ayahDao().observeAyahsByPage(page) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val bookmarks: StateFlow<List<BookmarkEntity>> = settings
        .flatMapLatest { db.bookmarkDao().observeBookmarks(it.showPrivateBookmarks) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<VerseNoteEntity>> = db.verseNoteDao().observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<VerseNoteEntity>> = db.verseNoteDao().observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncState = syncRepo.syncState

    fun openPage(pageNumber: Int, recordHistory: Boolean = true) {
        val clamped = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        _currentPage.value = clamped
        loadPageImage(clamped)
        pageRepo.prefetchAdjacentPages(clamped)
        viewModelScope.launch(Dispatchers.IO) {
            ayahBoundsRepo.prefetchPageBounds(clamped)
            if (clamped < QuranMetadata.TOTAL_PAGES) {
                ayahBoundsRepo.prefetchPageBounds(clamped + 1)
            }
            syncRepo.getOrFetchPageVerses(clamped)
        }

        if (recordHistory) {
            viewModelScope.launch(Dispatchers.IO) {
                val surah = QuranMetadata.getSurahForPage(clamped)
                prefs.updateLastRead(clamped, surah.number, 1)
                db.readingHistoryDao().insert(
                    ReadingHistoryEntity(
                        pageNumber = clamped,
                        surahNumber = surah.number,
                        timestamp = System.currentTimeMillis()
                    )
                )
                if (sessionVisitedPages.add(clamped)) {
                    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val existing = db.dailyGoalDao().getForDate(todayKey)
                    db.dailyGoalDao().upsert(
                        DailyGoalLogEntity(
                            dateKey = todayKey,
                            pagesRead = (existing?.pagesRead ?: 0) + 1,
                            ayahsMemorized = existing?.ayahsMemorized ?: 0,
                            pagesRevised = existing?.pagesRevised ?: 0
                        )
                    )
                }
            }
        }
    }

    fun loadPageImage(pageNumber: Int) {
        val clamped = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        val existing = _pageStates.value[clamped]
        if (existing is PageLoadState.Ready && existing.file.exists()) return
        if (pageRepo.isPageCached(clamped)) {
            _pageStates.value = _pageStates.value + (clamped to PageLoadState.Ready(pageRepo.getLocalPageFile(clamped)))
            return
        }

        _pageStates.value = _pageStates.value + (clamped to PageLoadState.Loading)
        viewModelScope.launch {
            val result = pageRepo.getOrFetchPageFile(clamped)
            _pageStates.value = _pageStates.value + (
                clamped to result.fold(
                    onSuccess = { PageLoadState.Ready(it) },
                    onFailure = { PageLoadState.Error(it.message ?: "تعذر تحميل الصفحة") }
                )
            )
        }
    }

    fun toggleFullScreen() {
        _isFullScreen.value = !_isFullScreen.value
    }

    fun setFullScreen(fullScreen: Boolean) {
        _isFullScreen.value = fullScreen
    }

    fun toggleBottomVerseTicker() {
        _showBottomVerseTicker.value = !_showBottomVerseTicker.value
    }

    fun addBookmark(page: Int, label: String, colorHex: Long, isPrivate: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = QuranMetadata.getSurahForPage(page)
            db.bookmarkDao().insert(
                BookmarkEntity(
                    pageNumber = page,
                    surahNumber = surah.number,
                    ayahNumber = 1,
                    label = label.ifBlank { "صفحة $page — ${surah.arabicName}" },
                    colorHex = colorHex,
                    isPrivate = isPrivate
                )
            )
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().deleteById(id)
        }
    }

    fun toggleFavoriteVerse(ayah: AyahEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.verseNoteDao().getNote(ayah.surahNumber, ayah.ayahNumber)
            val updated = if (existing != null) {
                existing.copy(isFavorite = !existing.isFavorite, updatedAt = System.currentTimeMillis())
            } else {
                VerseNoteEntity(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    pageNumber = ayah.pageNumber,
                    isFavorite = true
                )
            }
            db.verseNoteDao().upsert(updated)
        }
    }

    fun saveVerseNote(ayah: AyahEntity, noteText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.verseNoteDao().getNote(ayah.surahNumber, ayah.ayahNumber)
            val updated = if (existing != null) {
                existing.copy(noteText = noteText, updatedAt = System.currentTimeMillis())
            } else {
                VerseNoteEntity(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    pageNumber = ayah.pageNumber,
                    noteText = noteText
                )
            }
            db.verseNoteDao().upsert(updated)
        }
    }

    fun setReadingColorMode(mode: ReadingColorMode) {
        viewModelScope.launch { prefs.setReadingColorMode(mode) }
    }

    fun setPageOrientation(mode: PageOrientationMode) {
        viewModelScope.launch { prefs.setPageOrientation(mode) }
    }

    fun setPageTransitionStyle(style: PageTransitionStyle) {
        viewModelScope.launch { prefs.setPageTransitionStyle(style) }
    }

    fun setBrightness(value: Float) {
        viewModelScope.launch { prefs.setReadingBrightness(value) }
    }

    fun setKeepAwake(enabled: Boolean) {
        viewModelScope.launch { prefs.setKeepScreenAwake(enabled) }
    }

    fun setAutoScroll(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoScrollEnabled(enabled) }
    }

    fun setAutoScrollSpeed(speed: Float) {
        viewModelScope.launch { prefs.setAutoScrollSpeed(speed) }
    }

    fun triggerFullQuranTextSync() {
        viewModelScope.launch {
            syncRepo.syncCompleteQuranData()
        }
    }

    fun playPageFromStart(pageNumber: Int) {
        viewModelScope.launch {
            val ayahs = db.ayahDao().getAyahsByPage(pageNumber)
            if (ayahs.isNotEmpty()) {
                val first = ayahs.first()
                audioController.playVerse(first.surahNumber, first.ayahNumber, pageNumber)
            } else {
                val resolved = ayahBoundsRepo.getFirstAyahOnPage(pageNumber)
                if (resolved != null) {
                    audioController.playVerse(resolved.first, resolved.second, pageNumber)
                } else {
                    val surah = QuranMetadata.getSurahForPage(pageNumber)
                    audioController.playVerse(surah.number, 1, pageNumber)
                }
            }
        }
    }

    suspend fun getHighlightBoxes(
        pageNumber: Int,
        surahNumber: Int,
        ayahNumber: Int,
        imageWidthPx: Int,
        imageHeightPx: Int
    ): List<AyahHighlightBox> {
        return ayahBoundsRepo.getHighlightBoxes(pageNumber, surahNumber, ayahNumber, imageWidthPx, imageHeightPx)
    }

    suspend fun findVerseAtPoint(
        pageNumber: Int,
        normX: Float,
        normY: Float,
        imageWidthPx: Int,
        imageHeightPx: Int
    ): Pair<Int, Int>? {
        return ayahBoundsRepo.findVerseAtPoint(pageNumber, normX, normY, imageWidthPx, imageHeightPx)
    }

    class Factory(
        private val db: MushafDatabase,
        private val prefs: AppPreferences,
        private val pageRepo: MushafPageRepository,
        private val ayahBoundsRepo: AyahBoundsRepository,
        private val syncRepo: QuranDataSyncRepository,
        private val audioController: QuranAudioController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MushafReaderViewModel(db, prefs, pageRepo, ayahBoundsRepo, syncRepo, audioController) as T
        }
    }
}
