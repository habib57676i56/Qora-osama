package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.MushafDatabase
import com.example.data.metadata.QuranMetadata
import com.example.data.model.Reciter
import com.example.data.model.RepeatModeOption
import com.example.data.prefs.AppPreferences
import com.example.data.repository.AyahBoundsRepository
import com.example.data.repository.QuranDataSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurah: Int = 0,
    val currentAyah: Int = 0,
    val currentPage: Int = 1,
    val activeReciter: Reciter = QuranMetadata.reciters.first(),
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.NONE,
    val rangeStartAyah: Int = 1,
    val rangeEndAyah: Int = 5,
    val errorMessage: String? = null
)

class QuranAudioController(
    private val context: Context,
    private val syncRepo: QuranDataSyncRepository,
    private val ayahBoundsRepo: AyahBoundsRepository,
    private val prefs: AppPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaController: MediaController? = null
    private var pendingPlayAction: (() -> Unit)? = null
    private var prefetchJob: Job? = null
    private var queuedLastSurah: Int = 0

    private val prefetchClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    var backgroundPlaybackEnabled: Boolean = true
        private set

    private var autoNextVerseEnabled: Boolean = true

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    init {
        scope.launch {
            prefs.settingsFlow.collect { s ->
                val reciter = QuranMetadata.reciters.firstOrNull { it.id == s.selectedReciterId }
                    ?: QuranMetadata.reciters.first()
                backgroundPlaybackEnabled = s.backgroundPlayback
                autoNextVerseEnabled = s.autoNextVerse
                _state.value = _state.value.copy(
                    activeReciter = reciter,
                    playbackSpeed = s.playbackSpeed,
                    repeatMode = s.repeatMode
                )
                mediaController?.setPlaybackSpeed(s.playbackSpeed)
            }
        }
        connectToService()
    }

    private fun connectToService() {
        val token = SessionToken(context, ComponentName(context, QuranAudioService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                controller.setPlaybackSpeed(_state.value.playbackSpeed)
                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _state.value = _state.value.copy(isPlaying = isPlaying)
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        mediaItem?.let { item ->
                            updateStateFromMediaItem(item)
                            maybeAppendNextSurah(controller)
                            prefetchUpcomingVerses()
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        _state.value = _state.value.copy(
                            isBuffering = playbackState == Player.STATE_BUFFERING
                        )
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "تعذر تشغيل التلاوة — تحقق من الاتصال بالإنترنت أو حمل السورة أولاً"
                        )
                    }
                })
                pendingPlayAction?.invoke()
                pendingPlayAction = null
            } catch (_: Throwable) {
                // Service connection deferred until user initiates playback
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playVerse(surahNumber: Int, ayahNumber: Int, pageHint: Int? = null) {
        val clampedSurah = surahNumber.coerceIn(1, 114)
        val surahInfo = QuranMetadata.getSurah(clampedSurah)
        val clampedAyah = ayahNumber.coerceIn(1, surahInfo.ayahCount)

        scope.launch {
            val reciter = _state.value.activeReciter
            val repeatMode = _state.value.repeatMode
            val db = MushafDatabase.getInstance(context)

            val pageLookup = buildPageLookupForSurah(db, clampedSurah, pageHint ?: surahInfo.startPage)
            val resolvedPage = pageLookup[clampedAyah] ?: pageHint ?: surahInfo.startPage

            val (items, startIndex, playerRepeatMode) = withContext(Dispatchers.IO) {
                when (repeatMode) {
                    RepeatModeOption.VERSE -> {
                        val single = buildMediaItem(reciter, clampedSurah, clampedAyah, resolvedPage)
                        Triple(listOf(single), 0, Player.REPEAT_MODE_ONE)
                    }
                    RepeatModeOption.RANGE -> {
                        val s = _state.value.rangeStartAyah.coerceIn(1, surahInfo.ayahCount)
                        val e = _state.value.rangeEndAyah.coerceIn(s, surahInfo.ayahCount)
                        val rangeItems = (s..e).map { a ->
                            buildMediaItem(reciter, clampedSurah, a, pageLookup[a] ?: resolvedPage)
                        }
                        val idx = (clampedAyah - s).coerceIn(0, (rangeItems.size - 1).coerceAtLeast(0))
                        Triple(rangeItems, idx, Player.REPEAT_MODE_ALL)
                    }
                    RepeatModeOption.SURAH -> {
                        val allItems = (1..surahInfo.ayahCount).map { a ->
                            buildMediaItem(reciter, clampedSurah, a, pageLookup[a] ?: surahInfo.startPage)
                        }
                        Triple(allItems, clampedAyah - 1, Player.REPEAT_MODE_ALL)
                    }
                    RepeatModeOption.NONE -> {
                        if (!autoNextVerseEnabled) {
                            val single = buildMediaItem(reciter, clampedSurah, clampedAyah, resolvedPage)
                            Triple(listOf(single), 0, Player.REPEAT_MODE_OFF)
                        } else {
                            // Queue full remaining Surah + seamlessly preload next Surah for gapless continuity
                            val list = mutableListOf<MediaItem>()
                            for (a in clampedAyah..surahInfo.ayahCount) {
                                list.add(buildMediaItem(reciter, clampedSurah, a, pageLookup[a] ?: surahInfo.startPage))
                            }
                            queuedLastSurah = clampedSurah
                            if (clampedSurah < 114) {
                                val nextSurah = QuranMetadata.getSurah(clampedSurah + 1)
                                val nextLookup = buildPageLookupForSurah(db, nextSurah.number, nextSurah.startPage)
                                for (a in 1..nextSurah.ayahCount) {
                                    list.add(buildMediaItem(reciter, nextSurah.number, a, nextLookup[a] ?: nextSurah.startPage))
                                }
                                queuedLastSurah = nextSurah.number
                            }
                            Triple(list, 0, Player.REPEAT_MODE_OFF)
                        }
                    }
                }
            }

            _state.value = _state.value.copy(
                currentSurah = clampedSurah,
                currentAyah = clampedAyah,
                currentPage = resolvedPage,
                errorMessage = null
            )

            val runPlay: () -> Unit = {
                mediaController?.let { mc ->
                    mc.repeatMode = playerRepeatMode
                    mc.setMediaItems(items, startIndex, 0L)
                    mc.setPlaybackSpeed(_state.value.playbackSpeed)
                    mc.prepare()
                    mc.play()
                    prefetchUpcomingVerses()
                }
            }

            if (mediaController != null) {
                runPlay()
            } else {
                pendingPlayAction = runPlay
                connectToService()
            }
        }
    }

    private fun updateStateFromMediaItem(item: MediaItem) {
        val extras = item.mediaMetadata.extras
        val s = extras?.getInt(EXTRA_SURAH) ?: 0
        val a = extras?.getInt(EXTRA_AYAH) ?: 0
        val p = extras?.getInt(EXTRA_PAGE) ?: 0
        if (s > 0 && a > 0) {
            scope.launch {
                val resolvedPage = withContext(Dispatchers.IO) {
                    MushafDatabase.getInstance(context).ayahDao().getAyah(s, a)?.pageNumber
                        ?: p.takeIf { it > 0 }
                        ?: ayahBoundsRepo.getPageForAyah(s, a)
                }
                _state.value = _state.value.copy(
                    currentSurah = s,
                    currentAyah = a,
                    currentPage = resolvedPage ?: QuranMetadata.getSurah(s).startPage,
                    errorMessage = null
                )
            }
        }
    }

    private fun maybeAppendNextSurah(controller: MediaController) {
        if (_state.value.repeatMode != RepeatModeOption.NONE || !autoNextVerseEnabled) return
        val remaining = controller.mediaItemCount - controller.currentMediaItemIndex - 1
        if (remaining <= 6 && queuedLastSurah in 1..113) {
            val nextSurahNum = queuedLastSurah + 1
            queuedLastSurah = nextSurahNum
            val reciter = _state.value.activeReciter
            scope.launch {
                val newItems = withContext(Dispatchers.IO) {
                    val db = MushafDatabase.getInstance(context)
                    val sInfo = QuranMetadata.getSurah(nextSurahNum)
                    val lookup = buildPageLookupForSurah(db, nextSurahNum, sInfo.startPage)
                    (1..sInfo.ayahCount).map { a ->
                        buildMediaItem(reciter, nextSurahNum, a, lookup[a] ?: sInfo.startPage)
                    }
                }
                mediaController?.addMediaItems(newItems)
            }
        }
    }

    private fun prefetchUpcomingVerses() {
        val st = _state.value
        if (st.currentSurah <= 0) return
        prefetchJob?.cancel()
        prefetchJob = scope.launch(Dispatchers.IO) {
            val reciter = st.activeReciter
            var s = st.currentSurah
            var a = st.currentAyah
            repeat(3) {
                val info = QuranMetadata.getSurah(s)
                if (a < info.ayahCount) {
                    a++
                } else if (s < 114) {
                    s++
                    a = 1
                } else {
                    return@launch
                }
                val target = syncRepo.getLocalAudioFile(reciter.id, s, a)
                if (!target.exists() || target.length() < 1024L) {
                    runCatching {
                        val url = QuranMetadata.getAyahAudioUrl(reciter, s, a)
                        prefetchClient.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val bytes = resp.body?.bytes()
                                if (bytes != null && bytes.size > 512) {
                                    target.writeBytes(bytes)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun buildPageLookupForSurah(
        db: MushafDatabase,
        surahNumber: Int,
        fallbackPage: Int
    ): Map<Int, Int> = withContext(Dispatchers.IO) {
        val boundsMap = ayahBoundsRepo.getPageMapForSurah(surahNumber)
        if (boundsMap.isNotEmpty()) return@withContext boundsMap

        val map = HashMap<Int, Int>()
        val surahInfo = QuranMetadata.getSurah(surahNumber)
        for (a in 1..surahInfo.ayahCount) {
            db.ayahDao().getAyah(surahNumber, a)?.let { map[a] = it.pageNumber }
        }
        if (map.isEmpty()) map[1] = fallbackPage
        map
    }

    private fun buildMediaItem(
        reciter: Reciter,
        surahNumber: Int,
        ayahNumber: Int,
        pageNumber: Int
    ): MediaItem {
        val surahInfo = QuranMetadata.getSurah(surahNumber)
        val localFile = syncRepo.getLocalAudioFile(reciter.id, surahNumber, ayahNumber)
        val uri = if (localFile.exists() && localFile.length() > 1024L) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(QuranMetadata.getAyahAudioUrl(reciter, surahNumber, ayahNumber))
        }
        val extras = Bundle().apply {
            putInt(EXTRA_SURAH, surahNumber)
            putInt(EXTRA_AYAH, ayahNumber)
            putInt(EXTRA_PAGE, pageNumber)
        }
        return MediaItem.Builder()
            .setUri(uri)
            .setMediaId("${surahNumber}:${ayahNumber}:$pageNumber")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("سورة ${surahInfo.arabicName} — آية $ayahNumber")
                    .setArtist(reciter.arabicName)
                    .setAlbumTitle("مصحف المدينة المنورة")
                    .setExtras(extras)
                    .build()
            )
            .build()
    }

    fun togglePlayPause() {
        val mc = mediaController
        if (mc != null && _state.value.currentSurah > 0 && mc.mediaItemCount > 0) {
            if (mc.isPlaying) mc.pause() else mc.play()
        } else {
            val s = _state.value
            val surah = if (s.currentSurah > 0) s.currentSurah else 1
            val ayah = if (s.currentAyah > 0) s.currentAyah else 1
            playVerse(surah, ayah)
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun nextVerse() {
        val mc = mediaController
        if (mc != null && mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
            return
        }
        val curS = _state.value.currentSurah.takeIf { it > 0 } ?: 1
        val curA = _state.value.currentAyah.takeIf { it > 0 } ?: 1
        val surahInfo = QuranMetadata.getSurah(curS)
        if (curA < surahInfo.ayahCount) {
            playVerse(curS, curA + 1)
        } else if (curS < 114) {
            playVerse(curS + 1, 1)
        }
    }

    fun previousVerse() {
        val mc = mediaController
        if (mc != null && mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
            return
        }
        val curS = _state.value.currentSurah.takeIf { it > 0 } ?: 1
        val curA = _state.value.currentAyah.takeIf { it > 0 } ?: 1
        if (curA > 1) {
            playVerse(curS, curA - 1)
        } else if (curS > 1) {
            val prevSurah = QuranMetadata.getSurah(curS - 1)
            playVerse(prevSurah.number, prevSurah.ayahCount)
        }
    }

    fun setReciter(reciter: Reciter) {
        scope.launch {
            prefs.setSelectedReciter(reciter.id)
            _state.value = _state.value.copy(activeReciter = reciter)
            if (_state.value.isPlaying && _state.value.currentSurah > 0) {
                playVerse(_state.value.currentSurah, _state.value.currentAyah)
            }
        }
    }

    fun setSpeed(speed: Float) {
        scope.launch {
            prefs.setPlaybackSpeed(speed)
            mediaController?.setPlaybackSpeed(speed)
            _state.value = _state.value.copy(playbackSpeed = speed)
        }
    }

    fun setRepeatMode(mode: RepeatModeOption) {
        scope.launch {
            prefs.setRepeatMode(mode)
            _state.value = _state.value.copy(repeatMode = mode)
            if (_state.value.isPlaying && _state.value.currentSurah > 0) {
                playVerse(_state.value.currentSurah, _state.value.currentAyah)
            }
        }
    }

    fun setVerseRange(startAyah: Int, endAyah: Int) {
        val s = startAyah.coerceAtLeast(1)
        val e = endAyah.coerceAtLeast(s)
        _state.value = _state.value.copy(
            rangeStartAyah = s,
            rangeEndAyah = e,
            repeatMode = RepeatModeOption.RANGE
        )
        if (_state.value.currentSurah > 0) {
            playVerse(_state.value.currentSurah, s)
        }
    }

    companion object {
        private const val EXTRA_SURAH = "quran_surah"
        private const val EXTRA_AYAH = "quran_ayah"
        private const val EXTRA_PAGE = "quran_page"
    }
}
