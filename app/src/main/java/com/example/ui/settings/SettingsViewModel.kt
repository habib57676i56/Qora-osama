package com.example.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MushafDatabase
import com.example.data.model.AccentPalette
import com.example.data.model.AppThemeMode
import com.example.data.model.ArabicFontChoice
import com.example.data.model.InterfaceDensity
import com.example.data.model.PageOrientationMode
import com.example.data.model.PageTransitionStyle
import com.example.data.model.ReadingColorMode
import com.example.data.model.Reciter
import com.example.data.model.RepeatModeOption
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserSettings
import com.example.data.repository.MushafPageRepository
import com.example.data.repository.QuranDataSyncRepository
import com.example.workers.ReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val context: Context,
    private val db: MushafDatabase,
    private val prefs: AppPreferences,
    private val pageRepo: MushafPageRepository,
    private val syncRepo: QuranDataSyncRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val downloadState = pageRepo.downloadState
    val syncState = syncRepo.syncState

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setAccentPalette(palette: AccentPalette) = viewModelScope.launch { prefs.setAccentPalette(palette) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { prefs.setUseDynamicColor(enabled) }
    fun setGlassTransparency(value: Float) = viewModelScope.launch { prefs.setGlassTransparency(value) }
    fun setShowPatterns(enabled: Boolean) = viewModelScope.launch { prefs.setShowPatterns(enabled) }
    fun setArabicFont(font: ArabicFontChoice) = viewModelScope.launch { prefs.setArabicFont(font) }
    fun setDensity(density: InterfaceDensity) = viewModelScope.launch { prefs.setDensity(density) }
    fun setAnimations(enabled: Boolean) = viewModelScope.launch { prefs.setAnimationsEnabled(enabled) }
    fun setEnglishPrimary(enabled: Boolean) = viewModelScope.launch { prefs.setEnglishPrimary(enabled) }

    fun setReadingColorMode(mode: ReadingColorMode) = viewModelScope.launch { prefs.setReadingColorMode(mode) }
    fun setPageTransition(style: PageTransitionStyle) = viewModelScope.launch { prefs.setPageTransitionStyle(style) }
    fun setPageOrientation(mode: PageOrientationMode) = viewModelScope.launch { prefs.setPageOrientation(mode) }
    fun setReadingBrightness(value: Float) = viewModelScope.launch { prefs.setReadingBrightness(value) }
    fun setKeepAwake(enabled: Boolean) = viewModelScope.launch { prefs.setKeepScreenAwake(enabled) }
    fun setAutoScroll(enabled: Boolean) = viewModelScope.launch { prefs.setAutoScrollEnabled(enabled) }
    fun setDefaultOpeningPage(page: Int) = viewModelScope.launch { prefs.setDefaultOpeningPage(page) }
    fun setRememberLast(enabled: Boolean) = viewModelScope.launch { prefs.setRememberLastPosition(enabled) }

    fun setReciter(reciter: Reciter) = viewModelScope.launch { prefs.setSelectedReciter(reciter.id) }
    fun setPlaybackSpeed(speed: Float) = viewModelScope.launch { prefs.setPlaybackSpeed(speed) }
    fun setRepeatMode(mode: RepeatModeOption) = viewModelScope.launch { prefs.setRepeatMode(mode) }
    fun setBackgroundPlayback(enabled: Boolean) = viewModelScope.launch { prefs.setBackgroundPlayback(enabled) }
    fun setAutoNextVerse(enabled: Boolean) = viewModelScope.launch { prefs.setAutoNextVerse(enabled) }
    fun setAudioNotification(enabled: Boolean) = viewModelScope.launch { prefs.setAudioNotification(enabled) }

    fun setDailyGoals(readPages: Int, memPages: Int) = viewModelScope.launch {
        prefs.setDailyGoals(readPages, memPages)
    }

    fun updateReminders(reading: Boolean, mem: Boolean, rev: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefs.setReminders(reading, mem, rev, hour, minute)
            ReminderWorker.scheduleDaily(context, reading || mem || rev, hour, minute)
        }
    }

    fun setAppLock(enabled: Boolean, pin: String, biometric: Boolean) = viewModelScope.launch {
        prefs.setAppLock(enabled, pin, biometric)
    }

    fun setShowPrivateBookmarks(show: Boolean) = viewModelScope.launch {
        prefs.setShowPrivateBookmarks(show)
    }

    fun downloadAllMushafPages() {
        pageRepo.startDownloadRange(1, 604)
    }

    fun cancelMushafDownload() {
        pageRepo.cancelBulkDownload()
    }

    fun clearMushafCache() = viewModelScope.launch {
        pageRepo.clearDownloadedPages()
    }

    fun syncQuranDatabase() = viewModelScope.launch {
        syncRepo.syncCompleteQuranData()
    }

    fun clearAudioDownloads() = viewModelScope.launch {
        syncRepo.clearDownloadedAudio()
    }

    fun clearReadingHistory() = viewModelScope.launch(Dispatchers.IO) {
        db.readingHistoryDao().clearAll()
    }

    suspend fun exportBackupJson(): String = syncRepo.exportBackupJson()

    suspend fun importBackupJson(json: String): Result<Int> = syncRepo.importBackupJson(json)

    class Factory(
        private val context: Context,
        private val db: MushafDatabase,
        private val prefs: AppPreferences,
        private val pageRepo: MushafPageRepository,
        private val syncRepo: QuranDataSyncRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(context, db, prefs, pageRepo, syncRepo) as T
        }
    }
}
