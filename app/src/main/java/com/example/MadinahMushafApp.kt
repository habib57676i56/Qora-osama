package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.audio.QuranAudioController
import com.example.data.local.MushafDatabase
import com.example.data.prefs.AppPreferences
import com.example.data.repository.AyahBoundsRepository
import com.example.data.repository.MushafPageRepository
import com.example.data.repository.QuranDataSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MadinahMushafApp : Application() {

    lateinit var database: MushafDatabase
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var pageRepository: MushafPageRepository
        private set
    lateinit var ayahBoundsRepository: AyahBoundsRepository
        private set
    lateinit var syncRepository: QuranDataSyncRepository
        private set
    lateinit var audioController: QuranAudioController
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = MushafDatabase.getInstance(this)
        preferences = AppPreferences(this)
        pageRepository = MushafPageRepository(this)
        ayahBoundsRepository = AyahBoundsRepository(this)
        syncRepository = QuranDataSyncRepository(this, database, preferences)
        audioController = QuranAudioController(this, syncRepository, ayahBoundsRepository, preferences)

        createNotificationChannels()

        appScope.launch {
            syncRepository.ensureSeeded()
        }
        appScope.launch {
            ayahBoundsRepository.preloadDatabase()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val audioChannel = NotificationChannel(
                CHANNEL_AUDIO,
                getString(R.string.notification_channel_audio),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "عناصر التحكم بتلاوة القرآن الكريم في الخلفية"
            }
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                getString(R.string.notification_channel_reminders),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تنبيهات الورد اليومي والحفظ والمراجعة"
            }
            nm.createNotificationChannel(audioChannel)
            nm.createNotificationChannel(reminderChannel)
        }
    }

    companion object {
        const val CHANNEL_AUDIO = "quran_audio_playback"
        const val CHANNEL_REMINDERS = "quran_daily_reminders"
    }
}
