package com.example.ui.reader

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AyahEntity
import com.example.data.metadata.QuranMetadata
import com.example.data.model.PageOrientationMode
import com.example.data.model.PageTransitionStyle
import com.example.data.model.ReadingColorMode
import com.example.data.repository.AyahHighlightBox
import com.example.ui.theme.MushafPaperAmoled
import com.example.ui.theme.MushafPaperCream
import com.example.ui.theme.MushafPaperNight
import com.example.ui.theme.MushafPaperSepia
import com.example.ui.theme.MushafPaperWarm
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafReaderScreen(
    initialPage: Int,
    viewModel: MushafReaderViewModel,
    onBack: () -> Unit,
    onOpenDownloadManager: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentPage by viewModel.currentPage.collectAsStateWithLifecycle()
    val isFullScreen by viewModel.isFullScreen.collectAsStateWithLifecycle()
    val pageStates by viewModel.pageStates.collectAsStateWithLifecycle()
    val pageAyahs by viewModel.currentPageAyahs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val audioState by viewModel.audioController.state.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val showBottomTicker by viewModel.showBottomVerseTicker.collectAsStateWithLifecycle()

    var showJumpSheet by remember { mutableStateOf(false) }
    var showTafsirSheet by remember { mutableStateOf(false) }
    var showDisplayOptionsSheet by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var editingNoteAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var selectedVerseForAction by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(initialPage) {
        viewModel.openPage(initialPage, recordHistory = true)
    }

    // Keep screen awake & brightness control while reader is visible
    DisposableEffect(settings.keepScreenAwake, settings.readingBrightness) {
        val window = activity?.window
        if (window != null) {
            if (settings.keepScreenAwake) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            val lp = window.attributes
            lp.screenBrightness = if (settings.readingBrightness in 0.05f..1.0f) {
                settings.readingBrightness
            } else {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            window.attributes = lp
        }
        onDispose {
            activity?.window?.let { w ->
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = w.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = lp
            }
        }
    }

    // Sync reader page when audio playback progresses across pages
    LaunchedEffect(audioState.isPlaying, audioState.currentPage) {
        if (audioState.isPlaying && audioState.currentPage in 1..604 && audioState.currentPage != currentPage) {
            viewModel.openPage(audioState.currentPage, recordHistory = true)
        }
    }

    val paperBg = when (settings.readingColorMode) {
        ReadingColorMode.MUSHAF_CLASSIC -> MushafPaperCream
        ReadingColorMode.SEPIA -> MushafPaperSepia
        ReadingColorMode.WARM_COMFORT -> MushafPaperWarm
        ReadingColorMode.NIGHT -> MushafPaperNight
        ReadingColorMode.AMOLED -> MushafPaperAmoled
    }
    val isDarkPaper = settings.readingColorMode == ReadingColorMode.NIGHT ||
        settings.readingColorMode == ReadingColorMode.AMOLED
    val headerTextColor = if (isDarkPaper) Color(0xFFD9D2C5) else Color(0xFF5A5245)

    val pageMeta = remember(currentPage) { QuranMetadata.getPageMetadata(currentPage) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBg)
    ) {
        // Authentic Madinah Mushaf Pager (always RTL page order: page 1 on right -> page 604 on left)
        if (settings.pageOrientation == PageOrientationMode.HORIZONTAL) {
            val pagerState = rememberPagerState(
                initialPage = (initialPage - 1).coerceIn(0, QuranMetadata.TOTAL_PAGES - 1),
                pageCount = { QuranMetadata.TOTAL_PAGES }
            )

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.currentPage }.collect { idx ->
                    val targetPage = idx + 1
                    if (targetPage != currentPage) {
                        viewModel.openPage(targetPage, recordHistory = true)
                    } else {
                        viewModel.loadPageImage(targetPage)
                    }
                }
            }

            LaunchedEffect(currentPage) {
                val targetIndex = (currentPage - 1).coerceIn(0, QuranMetadata.TOTAL_PAGES - 1)
                if (pagerState.currentPage != targetIndex) {
                    pagerState.animateScrollToPage(targetIndex)
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1
                ) { pageIndex ->
                    val pageNumber = pageIndex + 1
                    val pageState = pageStates[pageNumber] ?: PageLoadState.Loading
                    LaunchedEffect(pageNumber) {
                        viewModel.loadPageImage(pageNumber)
                    }

                    val transitionMod = Modifier.graphicsLayer {
                        val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                        when (settings.pageTransitionStyle) {
                            PageTransitionStyle.SLIDE -> Unit
                            PageTransitionStyle.FADE -> {
                                alpha = (1f - pageOffset.absoluteValue.coerceIn(0f, 1f))
                            }
                            PageTransitionStyle.CURL -> {
                                cameraDistance = 16f * density
                                rotationY = pageOffset.coerceIn(-1f, 1f) * -22f
                                alpha = 1f - (pageOffset.absoluteValue * 0.25f)
                            }
                        }
                    }

                    val highlightSurah = when {
                        audioState.currentSurah > 0 && audioState.currentPage == pageNumber -> audioState.currentSurah
                        selectedVerseForAction != null && pageNumber == currentPage -> selectedVerseForAction!!.first
                        else -> 0
                    }
                    val highlightAyah = when {
                        audioState.currentSurah > 0 && audioState.currentPage == pageNumber -> audioState.currentAyah
                        selectedVerseForAction != null && pageNumber == currentPage -> selectedVerseForAction!!.second
                        else -> 0
                    }

                    AuthenticMushafPageView(
                        pageNumber = pageNumber,
                        pageState = pageState,
                        colorMode = settings.readingColorMode,
                        headerTextColor = headerTextColor,
                        paperBg = paperBg,
                        isBookmarked = bookmarks.any { it.pageNumber == pageNumber },
                        activeRecitingSurah = highlightSurah,
                        activeRecitingAyah = highlightAyah,
                        isAudioPlaying = audioState.isPlaying,
                        loadHighlightBoxes = { p, s, a, w, h -> viewModel.getHighlightBoxes(p, s, a, w, h) },
                        onLongPressPoint = { normX, normY, w, h ->
                            scope.launch {
                                val hit = viewModel.findVerseAtPoint(pageNumber, normX, normY, w, h)
                                if (hit != null) {
                                    selectedVerseForAction = hit
                                }
                            }
                        },
                        modifier = transitionMod,
                        onSingleTap = { viewModel.toggleFullScreen() },
                        onRetry = { viewModel.loadPageImage(pageNumber) },
                        onOpenDownloadManager = onOpenDownloadManager
                    )
                }
            }
        } else {
            // Vertical scrolling mode with optional auto-scroll
            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = (initialPage - 1).coerceIn(0, QuranMetadata.TOTAL_PAGES - 1)
            )

            LaunchedEffect(listState) {
                snapshotFlow { listState.firstVisibleItemIndex }.collect { idx ->
                    val targetPage = idx + 1
                    if (targetPage != currentPage) {
                        viewModel.openPage(targetPage, recordHistory = true)
                    }
                }
            }

            LaunchedEffect(currentPage) {
                val targetIndex = (currentPage - 1).coerceIn(0, QuranMetadata.TOTAL_PAGES - 1)
                if ((listState.firstVisibleItemIndex - targetIndex).absoluteValue > 1) {
                    listState.scrollToItem(targetIndex)
                }
            }

            LaunchedEffect(settings.autoScrollEnabled, settings.autoScrollSpeed) {
                while (settings.autoScrollEnabled) {
                    listState.scrollBy(1.6f * settings.autoScrollSpeed)
                    delay(16L)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(QuranMetadata.TOTAL_PAGES, key = { it + 1 }) { index ->
                    val pageNumber = index + 1
                    LaunchedEffect(pageNumber) {
                        viewModel.loadPageImage(pageNumber)
                    }
                    val pageState = pageStates[pageNumber] ?: PageLoadState.Loading
                    Box(modifier = Modifier.fillParentMaxHeight(0.92f)) {
                        val highlightSurah = when {
                            audioState.currentSurah > 0 && audioState.currentPage == pageNumber -> audioState.currentSurah
                            selectedVerseForAction != null && pageNumber == currentPage -> selectedVerseForAction!!.first
                            else -> 0
                        }
                        val highlightAyah = when {
                            audioState.currentSurah > 0 && audioState.currentPage == pageNumber -> audioState.currentAyah
                            selectedVerseForAction != null && pageNumber == currentPage -> selectedVerseForAction!!.second
                            else -> 0
                        }
                        AuthenticMushafPageView(
                            pageNumber = pageNumber,
                            pageState = pageState,
                            colorMode = settings.readingColorMode,
                            headerTextColor = headerTextColor,
                            paperBg = paperBg,
                            isBookmarked = bookmarks.any { it.pageNumber == pageNumber },
                            activeRecitingSurah = highlightSurah,
                            activeRecitingAyah = highlightAyah,
                            isAudioPlaying = audioState.isPlaying,
                            loadHighlightBoxes = { p, s, a, w, h -> viewModel.getHighlightBoxes(p, s, a, w, h) },
                            onLongPressPoint = { normX, normY, w, h ->
                                scope.launch {
                                    val hit = viewModel.findVerseAtPoint(pageNumber, normX, normY, w, h)
                                    if (hit != null) {
                                        selectedVerseForAction = hit
                                    }
                                }
                            },
                            onSingleTap = { viewModel.toggleFullScreen() },
                            onRetry = { viewModel.loadPageImage(pageNumber) },
                            onOpenDownloadManager = onOpenDownloadManager
                        )
                    }
                }
            }
        }

        // Top Floating Liquid Glass Bar (hidden in full-screen reading mode)
        AnimatedVisibility(
            visible = !isFullScreen,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val statusPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusPad + 6.dp, start = 12.dp, end = 12.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showJumpSheet = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "سورة ${pageMeta.primarySurah.arabicName}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "ص $currentPage • الجزء ${pageMeta.juzNumber} • ${pageMeta.hizbQuarterLabelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { showBookmarkDialog = true },
                        modifier = Modifier.testTag("reader_bookmark_button")
                    ) {
                        val hasBookmark = bookmarks.any { it.pageNumber == currentPage }
                        Icon(
                            imageVector = if (hasBookmark) Icons.Default.Bookmark else Icons.Default.BookmarkAdd,
                            contentDescription = "حفظ علامة مرجعية",
                            tint = if (hasBookmark) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { showDisplayOptionsSheet = true },
                        modifier = Modifier.testTag("reader_display_options_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "خيارات العرض والسطوع")
                    }

                    IconButton(
                        onClick = { viewModel.setFullScreen(true) },
                        modifier = Modifier.testTag("reader_fullscreen_button")
                    ) {
                        Icon(Icons.Default.Fullscreen, contentDescription = "ملء الشاشة")
                    }
                }
            }
        }

        // Exit Fullscreen subtle pill when hidden
        AnimatedVisibility(
            visible = isFullScreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp,
                    end = 12.dp
                )
        ) {
            Surface(
                onClick = { viewModel.setFullScreen(false) },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.35f)
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.FullscreenExit,
                        contentDescription = "إظهار عناصر التحكم",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom Floating Bar: Quick Jump, Audio Player, Tafsir/Translation & Reading Progress
        AnimatedVisibility(
            visible = !isFullScreen,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val navPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = navPad + 8.dp, start = 12.dp, end = 12.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
                tonalElevation = 8.dp,
                shadowElevation = 10.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    // Active audio verse bar if playing or ready
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    if (audioState.isPlaying || audioState.currentSurah > 0) {
                                        viewModel.audioController.togglePlayPause()
                                    } else {
                                        viewModel.playPageFromStart(currentPage)
                                    }
                                },
                                modifier = Modifier.testTag("reader_audio_play_button")
                            ) {
                                Icon(
                                    imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل التلاوة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (audioState.isPlaying || audioState.currentSurah > 0) {
                                IconButton(onClick = { viewModel.audioController.previousVerse() }) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة")
                                }
                                IconButton(onClick = { viewModel.audioController.nextVerse() }) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية")
                                }
                            }

                            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = if (audioState.isPlaying || audioState.currentSurah > 0) {
                                        val sName = QuranMetadata.getSurah(audioState.currentSurah).arabicName
                                        "سورة $sName : آية ${audioState.currentAyah}"
                                    } else {
                                        "استماع لصفحة $currentPage"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = audioState.activeReciter.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showTafsirSheet = true },
                                modifier = Modifier.testTag("reader_tafsir_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = "التفسير والترجمة والآيات",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Surface(
                                onClick = { showJumpSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.testTag("reader_jump_chip")
                            ) {
                                Text(
                                    text = "$currentPage / 604",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    // Smooth slider across 604 pages
                    Slider(
                        value = currentPage.toFloat(),
                        onValueChange = { val target = it.toInt().coerceIn(1, 604); viewModel.openPage(target, recordHistory = false) },
                        onValueChangeFinished = { viewModel.openPage(currentPage, recordHistory = true) },
                        valueRange = 1f..604f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )
                }
            }
        }

        // Live Floating Animated Bottom Verse Ticker (appears & transitions smoothly with each recited verse)
        val activeRecitedAyah = remember(pageAyahs, audioState.currentSurah, audioState.currentAyah) {
            if (audioState.currentSurah > 0 && audioState.currentAyah > 0) {
                pageAyahs.firstOrNull {
                    it.surahNumber == audioState.currentSurah && it.ayahNumber == audioState.currentAyah
                }
            } else null
        }
        val navPadTicker = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        AnimatedVisibility(
            visible = showBottomTicker && audioState.isPlaying && activeRecitedAyah != null,
            enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(340)) + slideOutVertically(tween(280)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    bottom = if (isFullScreen) navPadTicker + 14.dp else navPadTicker + 116.dp
                )
        ) {
            activeRecitedAyah?.let { ayah ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDarkPaper) {
                        Color(0xFF1A2220).copy(alpha = 0.94f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    },
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = ayah,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                                (fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 3 })
                        },
                        label = "bottom_verse_ticker"
                    ) { cur ->
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سورة ${QuranMetadata.getSurah(cur.surahNumber).arabicName} • الآية ${cur.ayahNumber}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = audioState.activeReciter.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${cur.uthmaniText} ﴿${cur.ayahNumber}﴾",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // Jump to Page / Surah / Juz / Hizb Bottom Sheet
    if (showJumpSheet) {
        JumpNavigationBottomSheet(
            currentPage = currentPage,
            onDismiss = { showJumpSheet = false },
            onSelectPage = { page ->
                showJumpSheet = false
                viewModel.openPage(page, recordHistory = true)
            }
        )
    }

    // Tafsir, Translation, Audio Verse Sync, Notes & Favorites Sheet
    if (showTafsirSheet) {
        ModalBottomSheet(onDismissRequest = { showTafsirSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "آيات الصفحة $currentPage وتفسيرها",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "التفسير الميسر والترجمة الإنجليزية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (pageAyahs.isEmpty() && !syncState.isSyncing) {
                        OutlinedButton(onClick = { viewModel.triggerFullQuranTextSync() }) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تحميل التفسير")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (syncState.isSyncing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(syncState.progressLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (pageAyahs.isEmpty()) {
                    Text(
                        text = "اضغط «تحميل التفسير» لحفظ النص العثماني والتفسير الميسر والترجمة لجميع صفحات المصحف (6,236 آية) للاستخدام دون إنترنت.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(pageAyahs, key = { it.id }) { ayah ->
                            val isPlayingThis = audioState.isPlaying &&
                                audioState.currentSurah == ayah.surahNumber &&
                                audioState.currentAyah == ayah.ayahNumber
                            val isFav = favorites.any { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }
                            val noteObj = notes.firstOrNull { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isPlayingThis) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سورة ${QuranMetadata.getSurah(ayah.surahNumber).arabicName} • الآية ${ayah.ayahNumber}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row {
                                            IconButton(onClick = {
                                                viewModel.audioController.playVerse(ayah.surahNumber, ayah.ayahNumber, ayah.pageNumber)
                                            }) {
                                                Icon(
                                                    if (isPlayingThis) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                                                    contentDescription = "تلاوة الآية"
                                                )
                                            }
                                            IconButton(onClick = { viewModel.toggleFavoriteVerse(ayah) }) {
                                                Icon(
                                                    if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                    contentDescription = "تفضيل الآية",
                                                    tint = if (isFav) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { editingNoteAyah = ayah }) {
                                                Icon(Icons.Default.EditNote, contentDescription = "ملاحظة شخصية")
                                            }
                                            IconButton(onClick = {
                                                val refText = "﴿${ayah.uthmaniText}﴾\n[سورة ${QuranMetadata.getSurah(ayah.surahNumber).arabicName}: ${ayah.ayahNumber}]"
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cb.setPrimaryClip(ClipData.newPlainText("Quran Verse", refText))
                                                Toast.makeText(context, "تم نسخ الآية الكريمة", Toast.LENGTH_SHORT).show()
                                            }) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الآية")
                                            }
                                            IconButton(onClick = {
                                                val refText = "﴿${ayah.uthmaniText}﴾\n[سورة ${QuranMetadata.getSurah(ayah.surahNumber).arabicName}: ${ayah.ayahNumber}]"
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, refText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "مشاركة الآية"))
                                            }) {
                                                Icon(Icons.Default.Share, contentDescription = "مشاركة الآية")
                                            }
                                        }
                                    }

                                    Text(
                                        text = "${ayah.uthmaniText} ﴿${ayah.ayahNumber}﴾",
                                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 32.sp)
                                    )
                                    if (ayah.tafsirMuyassar.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "التفسير الميسر: ${ayah.tafsirMuyassar}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (ayah.englishTranslation.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = ayah.englishTranslation,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!noteObj?.noteText.isNullOrBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "ملاحظتي: ${noteObj?.noteText}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Display Options Sheet (Color Mode, Brightness, Keep Awake, Scroll Mode & Auto-Scroll)
    if (showDisplayOptionsSheet) {
        ModalBottomSheet(onDismissRequest = { showDisplayOptionsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("إعدادات القراءة الفورية", style = MaterialTheme.typography.titleLarge)

                Text("لون صفحة المصحف", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReadingColorMode.entries.take(3).forEach { mode ->
                        FilterChip(
                            selected = settings.readingColorMode == mode,
                            onClick = { viewModel.setReadingColorMode(mode) },
                            label = { Text(mode.labelAr, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReadingColorMode.entries.drop(3).forEach { mode ->
                        FilterChip(
                            selected = settings.readingColorMode == mode,
                            onClick = { viewModel.setReadingColorMode(mode) },
                            label = { Text(mode.labelAr, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("اتجاه التصفح وتأثير التقليب", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageOrientationMode.entries.forEach { orient ->
                        FilterChip(
                            selected = settings.pageOrientation == orient,
                            onClick = { viewModel.setPageOrientation(orient) },
                            label = { Text(orient.labelAr) }
                        )
                    }
                }
                if (settings.pageOrientation == PageOrientationMode.HORIZONTAL) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PageTransitionStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.pageTransitionStyle == style,
                                onClick = { viewModel.setPageTransitionStyle(style) },
                                label = { Text(style.labelAr) }
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("التمرير التلقائي", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.autoScrollEnabled,
                            onCheckedChange = { viewModel.setAutoScroll(it) }
                        )
                    }
                    if (settings.autoScrollEnabled) {
                        Text("سرعة التمرير: ${String.format("%.1fx", settings.autoScrollSpeed)}", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = settings.autoScrollSpeed,
                            onValueChange = { viewModel.setAutoScrollSpeed(it) },
                            valueRange = 0.5f..3.0f
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Brightness6, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("سطوع الشاشة داخل القارئ", style = MaterialTheme.typography.labelLarge)
                }
                Slider(
                    value = if (settings.readingBrightness < 0f) 0.7f else settings.readingBrightness,
                    onValueChange = { viewModel.setBrightness(it) },
                    valueRange = 0.1f..1.0f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إبقاء الشاشة مضاءة أثناء القراءة", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = settings.keepScreenAwake,
                        onCheckedChange = { viewModel.setKeepAwake(it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الشريط العائم للآية أسفل الشاشة", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = showBottomTicker,
                        onCheckedChange = { viewModel.toggleBottomVerseTicker() }
                    )
                }
            }
        }
    }

    // Add Bookmark Dialog
    if (showBookmarkDialog) {
        val defaultLabel = "صفحة $currentPage — ${pageMeta.primarySurah.arabicName}"
        var labelText by remember { mutableStateOf(defaultLabel) }
        var selectedColor by remember { mutableStateOf(0xFF0B4635L) }
        var isPrivate by remember { mutableStateOf(false) }
        val colors = listOf(0xFF0B4635L, 0xFFC8A14DL, 0xFF9B2C2CL, 0xFF1E4E79L, 0xFF5B3A70L)

        AlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            title = { Text("إضافة علامة مرجعية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("اسم العلامة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        colors.forEach { hex ->
                            Surface(
                                onClick = { selectedColor = hex },
                                shape = CircleShape,
                                color = Color(hex),
                                border = if (selectedColor == hex) androidx.compose.foundation.BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
                                modifier = Modifier.size(48.dp)
                            ) {}
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("علامة خاصة (مخفية عند تفعيل الخصوصية)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addBookmark(currentPage, labelText, selectedColor, isPrivate)
                    showBookmarkDialog = false
                    Toast.makeText(context, "تم حفظ العلامة المرجعية", Toast.LENGTH_SHORT).show()
                }) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarkDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Personal Note Dialog
    editingNoteAyah?.let { ayah ->
        val existingNote = notes.firstOrNull { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }?.noteText ?: ""
        var noteText by remember(ayah) { mutableStateOf(existingNote) }
        AlertDialog(
            onDismissRequest = { editingNoteAyah = null },
            title = { Text("ملاحظة على الآية ${ayah.ayahNumber}") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("اكتب خاطرتك أو فائدة التدبر") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveVerseNote(ayah, noteText)
                    editingNoteAyah = null
                }) {
                    Text("حفظ الملاحظة")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteAyah = null }) { Text("إلغاء") }
            }
        )
    }
    // Long-Pressed Verse Quick Action Sheet
    selectedVerseForAction?.let { (selSurah, selAyah) ->
        val ayahObj = pageAyahs.firstOrNull { it.surahNumber == selSurah && it.ayahNumber == selAyah }
        val surahName = QuranMetadata.getSurah(selSurah).arabicName
        ModalBottomSheet(onDismissRequest = { selectedVerseForAction = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "سورة $surahName — الآية $selAyah",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (ayahObj != null) {
                    Text(
                        text = "${ayahObj.uthmaniText} ﴿$selAyah﴾",
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 30.sp)
                    )
                    if (ayahObj.tafsirMuyassar.isNotBlank()) {
                        Text(
                            text = "التفسير الميسر: ${ayahObj.tafsirMuyassar}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.audioController.playVerse(selSurah, selAyah, currentPage)
                            selectedVerseForAction = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تلاوة من هنا")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.audioController.setRepeatMode(com.example.data.model.RepeatModeOption.VERSE)
                            viewModel.audioController.playVerse(selSurah, selAyah, currentPage)
                            selectedVerseForAction = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تكرار للحفظ")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedVerseForAction = null
                            showTafsirSheet = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("التفسير الكامل")
                    }
                    if (ayahObj != null) {
                        OutlinedButton(
                            onClick = {
                                val refText = "﴿${ayahObj.uthmaniText}﴾\n[سورة $surahName: $selAyah]"
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Quran Verse", refText))
                                Toast.makeText(context, "تم نسخ الآية", Toast.LENGTH_SHORT).show()
                                selectedVerseForAction = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("نسخ الآية")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticMushafPageView(
    pageNumber: Int,
    pageState: PageLoadState,
    colorMode: ReadingColorMode,
    headerTextColor: Color,
    paperBg: Color,
    isBookmarked: Boolean,
    activeRecitingSurah: Int,
    activeRecitingAyah: Int,
    isAudioPlaying: Boolean,
    loadHighlightBoxes: suspend (page: Int, surah: Int, ayah: Int, w: Int, h: Int) -> List<AyahHighlightBox>,
    onLongPressPoint: (normX: Float, normY: Float, imgW: Int, imgH: Int) -> Unit,
    modifier: Modifier = Modifier,
    onSingleTap: () -> Unit,
    onRetry: () -> Unit,
    onOpenDownloadManager: () -> Unit
) {
    val meta = remember(pageNumber) { QuranMetadata.getPageMetadata(pageNumber) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val colorFilter = remember(colorMode) {
        when (colorMode) {
            ReadingColorMode.MUSHAF_CLASSIC -> null
            ReadingColorMode.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.95f, 0f, 0f, 0f, 0f,
                        0f, 0.89f, 0f, 0f, 0f,
                        0f, 0f, 0.78f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ReadingColorMode.WARM_COMFORT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, 0f,
                        0f, 0.94f, 0f, 0f, 0f,
                        0f, 0f, 0.84f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ReadingColorMode.NIGHT, ReadingColorMode.AMOLED -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.92f, 0f, 0f, 0f, 240f,
                        0f, -0.92f, 0f, 0f, 234f,
                        0f, 0f, -0.92f, 0f, 222f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(paperBg)
            .pointerInput(pageNumber) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            scale = 2.1f
                        }
                    }
                )
            }
            .pointerInput(pageNumber) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                    scale = newScale
                    if (newScale > 1.05f) {
                        offsetX = (offsetX + pan.x).coerceIn(-600f, 600f)
                        offsetY = (offsetY + pan.y).coerceIn(-800f, 800f)
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
    ) {
        // Subtle Madinah Mushaf spine shadow on binding side
        val isLeftPage = pageNumber % 2 == 0
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(12.dp)
                .align(if (isLeftPage) Alignment.CenterStart else Alignment.CenterEnd)
                .background(
                    Brush.horizontalGradient(
                        colors = if (isLeftPage) {
                            listOf(Color.Black.copy(alpha = 0.14f), Color.Transparent)
                        } else {
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f))
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Mushaf Header matching reference screenshot (Juz/Hizb & Surah Name)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الجزء ${meta.juzNumber}، ${meta.hizbQuarterLabelAr}",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = headerTextColor
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isBookmarked) {
                        Icon(
                            Icons.Default.Bookmark,
                            contentDescription = "صفحة محفوظة",
                            tint = Color(0xFFC8A14D),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = "سُورَةُ ${meta.primarySurah.arabicName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        color = headerTextColor
                    )
                }
            }

            // Authentic Madinah Mushaf Page Image
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (pageState) {
                    is PageLoadState.Loading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "جاري تحميل صفحة $pageNumber من مصحف المدينة...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = headerTextColor
                            )
                        }
                    }

                    is PageLoadState.Ready -> {
                        val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = pageState.file.absolutePath) {
                            value = withContext(Dispatchers.IO) {
                                BitmapFactory.decodeFile(pageState.file.absolutePath)?.asImageBitmap()
                            }
                        }
                        if (bitmap != null) {
                            val bmp = bitmap!!
                            val highlightBoxes by produceState<List<AyahHighlightBox>>(
                                initialValue = emptyList(),
                                key1 = pageNumber,
                                key2 = activeRecitingSurah,
                                key3 = activeRecitingAyah
                            ) {
                                value = if (activeRecitingSurah > 0 && activeRecitingAyah > 0) {
                                    loadHighlightBoxes(pageNumber, activeRecitingSurah, activeRecitingAyah, bmp.width, bmp.height)
                                } else {
                                    emptyList()
                                }
                            }
                            val highlightAlpha by animateFloatAsState(
                                targetValue = if (highlightBoxes.isNotEmpty()) 1f else 0f,
                                animationSpec = tween(durationMillis = 220),
                                label = "ayah_highlight_alpha"
                            )
                            val isDarkPage = colorMode == ReadingColorMode.NIGHT || colorMode == ReadingColorMode.AMOLED
                            val fillColor = if (isDarkPage) {
                                Color(0xFFE7D39C).copy(alpha = (if (isAudioPlaying) 0.24f else 0.16f) * highlightAlpha)
                            } else {
                                Color(0xFFC8A14D).copy(alpha = (if (isAudioPlaying) 0.28f else 0.18f) * highlightAlpha)
                            }
                            val strokeColor = if (isDarkPage) {
                                Color(0xFFE7D39C).copy(alpha = 0.48f * highlightAlpha)
                            } else {
                                Color(0xFF0B4635).copy(alpha = 0.30f * highlightAlpha)
                            }

                            var imgBoxSize by remember { mutableStateOf(IntSize.Zero) }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { imgBoxSize = it }
                                    .pointerInput(pageNumber, bmp.width, bmp.height, imgBoxSize) {
                                        detectTapGestures(
                                            onTap = { onSingleTap() },
                                            onDoubleTap = {
                                                if (scale > 1.2f) {
                                                    scale = 1f
                                                    offsetX = 0f
                                                    offsetY = 0f
                                                } else {
                                                    scale = 2.1f
                                                }
                                            },
                                            onLongPress = { offset ->
                                                if (imgBoxSize.width > 0 && imgBoxSize.height > 0) {
                                                    val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                                                    val boxAspect = imgBoxSize.width.toFloat() / imgBoxSize.height.toFloat().coerceAtLeast(1f)
                                                    val drawnW: Float
                                                    val drawnH: Float
                                                    if (imgAspect > boxAspect) {
                                                        drawnW = imgBoxSize.width.toFloat()
                                                        drawnH = drawnW / imgAspect
                                                    } else {
                                                        drawnH = imgBoxSize.height.toFloat()
                                                        drawnW = drawnH * imgAspect
                                                    }
                                                    val originX = (imgBoxSize.width - drawnW) / 2f
                                                    val originY = (imgBoxSize.height - drawnH) / 2f
                                                    val normX = ((offset.x - originX) / drawnW).coerceIn(0f, 1f)
                                                    val normY = ((offset.y - originY) / drawnH).coerceIn(0f, 1f)
                                                    onLongPressPoint(normX, normY, bmp.width, bmp.height)
                                                }
                                            }
                                        )
                                    }
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "صفحة $pageNumber من مصحف المدينة المنورة - سورة ${meta.primarySurah.arabicName}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                    colorFilter = colorFilter
                                )
                                if (highlightBoxes.isNotEmpty() && highlightAlpha > 0.01f) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                                        val boxAspect = size.width / size.height.coerceAtLeast(1f)
                                        val drawnW: Float
                                        val drawnH: Float
                                        if (imgAspect > boxAspect) {
                                            drawnW = size.width
                                            drawnH = size.width / imgAspect
                                        } else {
                                            drawnH = size.height
                                            drawnW = size.height * imgAspect
                                        }
                                        val originX = (size.width - drawnW) / 2f
                                        val originY = (size.height - drawnH) / 2f

                                        highlightBoxes.forEach { box ->
                                            val rx = originX + box.left * drawnW
                                            val ry = originY + box.top * drawnH
                                            val rw = ((box.right - box.left) * drawnW).coerceAtLeast(8f)
                                            val rh = ((box.bottom - box.top) * drawnH).coerceAtLeast(10f)
                                            val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                            drawRoundRect(
                                                color = fillColor,
                                                topLeft = Offset(rx, ry),
                                                size = Size(rw, rh),
                                                cornerRadius = corner
                                            )
                                            drawRoundRect(
                                                color = strokeColor,
                                                topLeft = Offset(rx, ry),
                                                size = Size(rw, rh),
                                                cornerRadius = corner,
                                                style = Stroke(width = 1.2.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    is PageLoadState.Error -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "صفحة $pageNumber غير محمّلة بعد",
                                style = MaterialTheme.typography.titleMedium,
                                color = headerTextColor,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "للمحافظة على أصالة رسم مصحف المدينة، يتم عرض الصفحات المعتمدة من مجمع الملك فهد. يرجى الاتصال بالإنترنت أو تحميل المصحف للعمل دون إنترنت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = headerTextColor.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onRetry) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("إعادة المحاولة")
                                }
                                OutlinedButton(onClick = onOpenDownloadManager) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("مدير التحميل")
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Centered Page Number matching Madinah Mushaf layout
            Text(
                text = "$pageNumber",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
                color = headerTextColor,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JumpNavigationBottomSheet(
    currentPage: Int,
    onDismiss: () -> Unit,
    onSelectPage: (Int) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pageInput by remember { mutableStateOf(currentPage.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("الانتقال المباشر في المصحف", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))

            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("السور (114)") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الأجزاء (30)") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الأحزاب (60)") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("رقم الصفحة") })
            }
            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(QuranMetadata.surahs, key = { it.number }) { surah ->
                            Surface(
                                onClick = { onSelectPage(surah.startPage) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("${surah.number}", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text("سورة ${surah.arabicName}", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${if (surah.isMakki) "مكية" else "مدنية"} • ${surah.ayahCount} آية",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text("ص ${surah.startPage}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(QuranMetadata.juzList, key = { it.number }) { juz ->
                            Surface(
                                onClick = { onSelectPage(juz.startPage) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(juz.arabicName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "يبدأ من سورة ${QuranMetadata.getSurah(juz.startSurah).arabicName}: ${juz.startAyah}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("ص ${juz.startPage}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        modifier = Modifier.height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(QuranMetadata.hizbList, key = { it.number }) { hizb ->
                            Surface(
                                onClick = { onSelectPage(hizb.startPage) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("الحزب ${hizb.number} (الجزء ${hizb.juzNumber})", style = MaterialTheme.typography.titleMedium)
                                    Text("ص ${hizb.startPage}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() } && input.length <= 3) pageInput = input
                            },
                            label = { Text("أدخل رقم الصفحة (1 - 604)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val target = pageInput.toIntOrNull()?.coerceIn(1, 604) ?: currentPage
                                onSelectPage(target)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("انتقال إلى الصفحة")
                        }
                    }
                }
            }
        }
    }
}
