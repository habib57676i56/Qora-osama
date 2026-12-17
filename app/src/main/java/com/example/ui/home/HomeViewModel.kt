package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DailyGoalLogEntity
import com.example.data.local.MemorizationProgressEntity
import com.example.data.local.MushafDatabase
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.VerseNoteEntity
import com.example.data.metadata.SeededVerses
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserSettings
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HomeViewModel(
    private val db: MushafDatabase,
    private val prefs: AppPreferences,
    private val pageRepo: MushafPageRepository,
    private val syncRepo: QuranDataSyncRepository
) : ViewModel() {

    private val todayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val recentHistory: StateFlow<List<ReadingHistoryEntity>> = db.readingHistoryDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val distinctPagesRead: StateFlow<Int> = db.readingHistoryDao().observeDistinctPagesReadCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val bookmarks: StateFlow<List<BookmarkEntity>> = settings
        .flatMapLatest { db.bookmarkDao().observeBookmarks(it.showPrivateBookmarks) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<VerseNoteEntity>> = db.verseNoteDao().observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memorizationList: StateFlow<List<MemorizationProgressEntity>> = db.memorizationDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayGoalLog: StateFlow<DailyGoalLogEntity?> = db.dailyGoalDao().observeForDate(todayKey)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val downloadState = pageRepo.downloadState
    val syncState = syncRepo.syncState

    private val _dailyVerse = MutableStateFlow(SeededVerses.initialVerses.first())
    val dailyVerse: StateFlow<AyahEntity> = _dailyVerse.asStateFlow()

    init {
        loadDailyVerse()
    }

    private fun loadDailyVerse() {
        viewModelScope.launch(Dispatchers.IO) {
            syncRepo.ensureSeeded()
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val refs = SeededVerses.dailyFeaturedRefs
            val (surah, ayah) = refs[dayOfYear % refs.size]
            val found = db.ayahDao().getAyah(surah, ayah) ?: SeededVerses.initialVerses.first()
            _dailyVerse.value = found
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().deleteById(id)
        }
    }

    class Factory(
        private val db: MushafDatabase,
        private val prefs: AppPreferences,
        private val pageRepo: MushafPageRepository,
        private val syncRepo: QuranDataSyncRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(db, prefs, pageRepo, syncRepo) as T
        }
    }
}
