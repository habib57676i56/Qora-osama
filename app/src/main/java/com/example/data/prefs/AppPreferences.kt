package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentPalette
import com.example.data.model.AppThemeMode
import com.example.data.model.ArabicFontChoice
import com.example.data.model.InterfaceDensity
import com.example.data.model.PageOrientationMode
import com.example.data.model.PageTransitionStyle
import com.example.data.model.ReadingColorMode
import com.example.data.model.RepeatModeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "madinah_mushaf_prefs")

data class UserSettings(
    // Appearance
    val themeMode: AppThemeMode = AppThemeMode.AUTO,
    val accentPalette: AccentPalette = AccentPalette.EMERALD_GOLD,
    val useDynamicColor: Boolean = false,
    val glassTransparency: Float = 0.85f,
    val showIslamicPatterns: Boolean = true,
    val arabicFont: ArabicFontChoice = ArabicFontChoice.AMIRI,
    val density: InterfaceDensity = InterfaceDensity.COMFORTABLE,
    val animationsEnabled: Boolean = true,
    val isEnglishPrimary: Boolean = false,

    // Reading
    val readingColorMode: ReadingColorMode = ReadingColorMode.MUSHAF_CLASSIC,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SLIDE,
    val pageOrientation: PageOrientationMode = PageOrientationMode.HORIZONTAL,
    val readingBrightness: Float = -1f, // -1 = system default, else 0.1f..1.0f
    val keepScreenAwake: Boolean = true,
    val autoScrollEnabled: Boolean = false,
    val autoScrollSpeed: Float = 1.0f, // 0.5x .. 3.0x
    val defaultOpeningPage: Int = 1,
    val rememberLastPosition: Boolean = true,
    val lastReadPage: Int = 1,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val lastReadTimestamp: Long = 0L,

    // Audio
    val selectedReciterId: String = "maher",
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.NONE,
    val backgroundPlayback: Boolean = true,
    val autoNextVerse: Boolean = true,
    val audioQualityLabel: String = "128 kbps",
    val showAudioNotification: Boolean = true,

    // Goals & Notifications
    val dailyReadingGoalPages: Int = 4,
    val dailyMemorizationGoalPages: Int = 1,
    val readingRemindersEnabled: Boolean = false,
    val memorizationRemindersEnabled: Boolean = false,
    val revisionRemindersEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,

    // Privacy & Security
    val appLockEnabled: Boolean = false,
    val appLockPin: String = "",
    val biometricEnabled: Boolean = false,
    val showPrivateBookmarks: Boolean = true,
    val quranTextSynced: Boolean = false
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
        val SHOW_PATTERNS = booleanPreferencesKey("show_patterns")
        val ARABIC_FONT = stringPreferencesKey("arabic_font")
        val DENSITY = stringPreferencesKey("density")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val ENGLISH_PRIMARY = booleanPreferencesKey("english_primary")

        val READING_COLOR_MODE = stringPreferencesKey("reading_color_mode")
        val PAGE_TRANSITION = stringPreferencesKey("page_transition")
        val PAGE_ORIENTATION = stringPreferencesKey("page_orientation")
        val READING_BRIGHTNESS = floatPreferencesKey("reading_brightness")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val AUTO_SCROLL = booleanPreferencesKey("auto_scroll")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val DEFAULT_OPENING_PAGE = intPreferencesKey("default_opening_page")
        val REMEMBER_LAST = booleanPreferencesKey("remember_last")
        val LAST_READ_PAGE = intPreferencesKey("last_read_page")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val LAST_READ_TS = longPreferencesKey("last_read_ts")

        val RECITER_ID = stringPreferencesKey("reciter_id")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback")
        val AUTO_NEXT_VERSE = booleanPreferencesKey("auto_next_verse")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val AUDIO_NOTIF = booleanPreferencesKey("audio_notif")

        val GOAL_PAGES = intPreferencesKey("goal_pages")
        val GOAL_MEM_PAGES = intPreferencesKey("goal_mem_pages")
        val REMINDER_READING = booleanPreferencesKey("reminder_reading")
        val REMINDER_MEMORIZATION = booleanPreferencesKey("reminder_memorization")
        val REMINDER_REVISION = booleanPreferencesKey("reminder_revision")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")

        val APP_LOCK = booleanPreferencesKey("app_lock")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SHOW_PRIVATE_BOOKMARKS = booleanPreferencesKey("show_private_bookmarks")
        val QURAN_TEXT_SYNCED = booleanPreferencesKey("quran_text_synced")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() } ?: AppThemeMode.AUTO,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() } ?: AccentPalette.EMERALD_GOLD,
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            glassTransparency = prefs[Keys.GLASS_TRANSPARENCY] ?: 0.85f,
            showIslamicPatterns = prefs[Keys.SHOW_PATTERNS] ?: true,
            arabicFont = prefs[Keys.ARABIC_FONT]?.let { runCatching { ArabicFontChoice.valueOf(it) }.getOrNull() } ?: ArabicFontChoice.AMIRI,
            density = prefs[Keys.DENSITY]?.let { runCatching { InterfaceDensity.valueOf(it) }.getOrNull() } ?: InterfaceDensity.COMFORTABLE,
            animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
            isEnglishPrimary = prefs[Keys.ENGLISH_PRIMARY] ?: false,

            readingColorMode = prefs[Keys.READING_COLOR_MODE]?.let { runCatching { ReadingColorMode.valueOf(it) }.getOrNull() } ?: ReadingColorMode.MUSHAF_CLASSIC,
            pageTransitionStyle = prefs[Keys.PAGE_TRANSITION]?.let { runCatching { PageTransitionStyle.valueOf(it) }.getOrNull() } ?: PageTransitionStyle.SLIDE,
            pageOrientation = prefs[Keys.PAGE_ORIENTATION]?.let { runCatching { PageOrientationMode.valueOf(it) }.getOrNull() } ?: PageOrientationMode.HORIZONTAL,
            readingBrightness = prefs[Keys.READING_BRIGHTNESS] ?: -1f,
            keepScreenAwake = prefs[Keys.KEEP_AWAKE] ?: true,
            autoScrollEnabled = prefs[Keys.AUTO_SCROLL] ?: false,
            autoScrollSpeed = prefs[Keys.AUTO_SCROLL_SPEED] ?: 1.0f,
            defaultOpeningPage = prefs[Keys.DEFAULT_OPENING_PAGE] ?: 1,
            rememberLastPosition = prefs[Keys.REMEMBER_LAST] ?: true,
            lastReadPage = prefs[Keys.LAST_READ_PAGE] ?: 1,
            lastReadSurah = prefs[Keys.LAST_READ_SURAH] ?: 1,
            lastReadAyah = prefs[Keys.LAST_READ_AYAH] ?: 1,
            lastReadTimestamp = prefs[Keys.LAST_READ_TS] ?: 0L,

            selectedReciterId = prefs[Keys.RECITER_ID] ?: "maher",
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            repeatMode = prefs[Keys.REPEAT_MODE]?.let { runCatching { RepeatModeOption.valueOf(it) }.getOrNull() } ?: RepeatModeOption.NONE,
            backgroundPlayback = prefs[Keys.BACKGROUND_PLAYBACK] ?: true,
            autoNextVerse = prefs[Keys.AUTO_NEXT_VERSE] ?: true,
            audioQualityLabel = prefs[Keys.AUDIO_QUALITY] ?: "128 kbps",
            showAudioNotification = prefs[Keys.AUDIO_NOTIF] ?: true,

            dailyReadingGoalPages = prefs[Keys.GOAL_PAGES] ?: 4,
            dailyMemorizationGoalPages = prefs[Keys.GOAL_MEM_PAGES] ?: 1,
            readingRemindersEnabled = prefs[Keys.REMINDER_READING] ?: false,
            memorizationRemindersEnabled = prefs[Keys.REMINDER_MEMORIZATION] ?: false,
            revisionRemindersEnabled = prefs[Keys.REMINDER_REVISION] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 8,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,

            appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
            appLockPin = prefs[Keys.APP_LOCK_PIN] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            showPrivateBookmarks = prefs[Keys.SHOW_PRIVATE_BOOKMARKS] ?: true,
            quranTextSynced = prefs[Keys.QURAN_TEXT_SYNCED] ?: false
        )
    }

    suspend fun updateLastRead(page: Int, surah: Int, ayah: Int = 1) {
        context.dataStore.edit {
            it[Keys.LAST_READ_PAGE] = page.coerceIn(1, 604)
            it[Keys.LAST_READ_SURAH] = surah.coerceIn(1, 114)
            it[Keys.LAST_READ_AYAH] = ayah.coerceAtLeast(1)
            it[Keys.LAST_READ_TS] = System.currentTimeMillis()
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentPalette(palette: AccentPalette) = context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    suspend fun setUseDynamicColor(enabled: Boolean) = context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setGlassTransparency(value: Float) = context.dataStore.edit { it[Keys.GLASS_TRANSPARENCY] = value.coerceIn(0.4f, 1.0f) }
    suspend fun setShowPatterns(enabled: Boolean) = context.dataStore.edit { it[Keys.SHOW_PATTERNS] = enabled }
    suspend fun setArabicFont(font: ArabicFontChoice) = context.dataStore.edit { it[Keys.ARABIC_FONT] = font.name }
    suspend fun setDensity(density: InterfaceDensity) = context.dataStore.edit { it[Keys.DENSITY] = density.name }
    suspend fun setAnimationsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.ANIMATIONS] = enabled }
    suspend fun setEnglishPrimary(enabled: Boolean) = context.dataStore.edit { it[Keys.ENGLISH_PRIMARY] = enabled }

    suspend fun setReadingColorMode(mode: ReadingColorMode) = context.dataStore.edit { it[Keys.READING_COLOR_MODE] = mode.name }
    suspend fun setPageTransitionStyle(style: PageTransitionStyle) = context.dataStore.edit { it[Keys.PAGE_TRANSITION] = style.name }
    suspend fun setPageOrientation(mode: PageOrientationMode) = context.dataStore.edit { it[Keys.PAGE_ORIENTATION] = mode.name }
    suspend fun setReadingBrightness(value: Float) = context.dataStore.edit { it[Keys.READING_BRIGHTNESS] = value }
    suspend fun setKeepScreenAwake(enabled: Boolean) = context.dataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    suspend fun setAutoScrollEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_SCROLL] = enabled }
    suspend fun setAutoScrollSpeed(speed: Float) = context.dataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = speed }
    suspend fun setDefaultOpeningPage(page: Int) = context.dataStore.edit { it[Keys.DEFAULT_OPENING_PAGE] = page.coerceIn(1, 604) }
    suspend fun setRememberLastPosition(enabled: Boolean) = context.dataStore.edit { it[Keys.REMEMBER_LAST] = enabled }

    suspend fun setSelectedReciter(id: String) = context.dataStore.edit { it[Keys.RECITER_ID] = id }
    suspend fun setPlaybackSpeed(speed: Float) = context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    suspend fun setRepeatMode(mode: RepeatModeOption) = context.dataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    suspend fun setBackgroundPlayback(enabled: Boolean) = context.dataStore.edit { it[Keys.BACKGROUND_PLAYBACK] = enabled }
    suspend fun setAutoNextVerse(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_NEXT_VERSE] = enabled }
    suspend fun setAudioQuality(quality: String) = context.dataStore.edit { it[Keys.AUDIO_QUALITY] = quality }
    suspend fun setAudioNotification(enabled: Boolean) = context.dataStore.edit { it[Keys.AUDIO_NOTIF] = enabled }

    suspend fun setDailyGoals(readPages: Int, memPages: Int) = context.dataStore.edit {
        it[Keys.GOAL_PAGES] = readPages.coerceIn(1, 30)
        it[Keys.GOAL_MEM_PAGES] = memPages.coerceIn(1, 10)
    }

    suspend fun setReminders(reading: Boolean, mem: Boolean, rev: Boolean, hour: Int, minute: Int) = context.dataStore.edit {
        it[Keys.REMINDER_READING] = reading
        it[Keys.REMINDER_MEMORIZATION] = mem
        it[Keys.REMINDER_REVISION] = rev
        it[Keys.REMINDER_HOUR] = hour
        it[Keys.REMINDER_MINUTE] = minute
    }

    suspend fun setAppLock(enabled: Boolean, pin: String, biometric: Boolean) = context.dataStore.edit {
        it[Keys.APP_LOCK] = enabled
        it[Keys.APP_LOCK_PIN] = pin
        it[Keys.BIOMETRIC_ENABLED] = biometric
    }

    suspend fun setShowPrivateBookmarks(show: Boolean) = context.dataStore.edit { it[Keys.SHOW_PRIVATE_BOOKMARKS] = show }
    suspend fun setQuranTextSynced(synced: Boolean) = context.dataStore.edit { it[Keys.QURAN_TEXT_SYNCED] = synced }
}
