package com.example.ui.memorization

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.RecitationRecordingEntity
import com.example.data.metadata.QuranMetadata
import com.example.data.model.MemorizationStatus
import com.example.ui.components.LiquidGlassCard
import com.example.ui.reader.PageLoadState
import com.example.ui.theme.MushafPaperCream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MushafTasmeeTab(
    viewModel: MemorizationViewModel,
    isRecordingAudio: Boolean,
    recordings: List<RecitationRecordingEntity>,
    playingPath: String?,
    onToggleSelfRecord: () -> Unit,
    onTogglePlayRecording: (RecitationRecordingEntity) -> Unit,
    onOpenFullMushafPage: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val examPage by viewModel.examPage.collectAsStateWithLifecycle()
    val examVerses by viewModel.examVerses.collectAsStateWithLifecycle()
    val pageImageState by viewModel.pageImageState.collectAsStateWithLifecycle()
    val pageSegments by viewModel.pageSegments.collectAsStateWithLifecycle()
    val revealedKeys by viewModel.revealedVerseKeys.collectAsStateWithLifecycle()
    val targetVerseKey by viewModel.targetVerseKey.collectAsStateWithLifecycle()
    val justMatchedKey by viewModel.justMatchedKey.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val lastMatchScore by viewModel.lastMatchScore.collectAsStateWithLifecycle()
    val tickerBanner by viewModel.tickerBanner.collectAsStateWithLifecycle()

    var hideAllMode by remember { mutableStateOf(true) }
    var useMushafShape by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopVoiceTasmee()
        }
    }

    val voicePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceTasmee()
        }
    }

    val pageSurah = remember(examPage) { QuranMetadata.getSurahForPage(examPage) }
    val totalVersesOnPage = pageSegments.size.coerceAtLeast(examVerses.size)
    val revealedCount = if (!hideAllMode) totalVersesOnPage else revealedKeys.size.coerceAtMost(totalVersesOnPage)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Page & Tasmee Controls Header
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.setExamPage(examPage - 1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الصفحة السابقة")
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenFullMushafPage(examPage) }
                        ) {
                            Text(
                                text = "تسميع ص $examPage — سورة ${pageSurah.arabicName}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (totalVersesOnPage > 0) {
                                    "تم كشف $revealedCount من $totalVersesOnPage آية • اضغط على أي سطر مغطى للكشف"
                                } else {
                                    "صفحة مصحف المدينة للتسميع والمراجعة"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { viewModel.setExamPage(examPage + 1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "الصفحة التالية")
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Button(
                                onClick = {
                                    if (speechState.isListening) {
                                        viewModel.stopVoiceTasmee()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.startVoiceTasmee()
                                        } else {
                                            voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (speechState.isListening) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("tasmee_voice_button")
                            ) {
                                Icon(
                                    imageVector = if (speechState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (speechState.isListening) "إيقاف التسميع" else "تسميع بالصوت")
                            }
                        }

                        item {
                            FilterChip(
                                selected = hideAllMode,
                                onClick = {
                                    hideAllMode = !hideAllMode
                                    if (hideAllMode) viewModel.hideAllVersesOnPage()
                                    else viewModel.revealAllVersesOnPage()
                                },
                                leadingIcon = {
                                    Icon(
                                        if (hideAllMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(if (hideAllMode) "الآيات مخفية" else "مكشوفة") }
                            )
                        }

                        item {
                            FilterChip(
                                selected = useMushafShape,
                                onClick = { useMushafShape = !useMushafShape },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(if (useMushafShape) "شكل المصحف" else "قائمة الآيات") }
                            )
                        }

                        item {
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.revealHintForTargetVerse() },
                                leadingIcon = {
                                    Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("تلميح") }
                            )
                        }

                        item {
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.playTargetOrPageStart() },
                                leadingIcon = {
                                    Icon(Icons.Default.Hearing, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("استمع") }
                            )
                        }

                        item {
                            FilterChip(
                                selected = isRecordingAudio,
                                onClick = onToggleSelfRecord,
                                leadingIcon = {
                                    Icon(if (isRecordingAudio) Icons.Default.Stop else Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(if (isRecordingAudio) "إيقاف التسجيل" else "تسجيل صوتي") }
                            )
                        }

                        item {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    viewModel.updatePageStatus(examPage, MemorizationStatus.MEMORIZED)
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("تم الحفظ") }
                            )
                        }
                    }
                }
            }

            if (useMushafShape) {
                // Authentic Madinah Mushaf Page Canvas with Interactive Verse Veils
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MushafPaperCream)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (val st = pageImageState) {
                        is PageLoadState.Loading -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(10.dp))
                                Text("جاري تحميل صفحة $examPage من مصحف المدينة...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        is PageLoadState.Error -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = "تعذر عرض صورة صفحة $examPage حالياً",
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { viewModel.setExamPage(examPage) }) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("إعادة المحاولة")
                                }
                            }
                        }

                        is PageLoadState.Ready -> {
                            val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = st.file.absolutePath) {
                                value = withContext(Dispatchers.IO) {
                                    BitmapFactory.decodeFile(st.file.absolutePath)?.asImageBitmap()
                                }
                            }
                            if (bitmap != null) {
                                val bmp = bitmap!!
                                var boxSize by remember { mutableStateOf(IntSize.Zero) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onSizeChanged { boxSize = it }
                                        .pointerInput(examPage, pageSegments, bmp.width, bmp.height, boxSize) {
                                            detectTapGestures { offset ->
                                                if (boxSize.width <= 0 || boxSize.height <= 0) return@detectTapGestures
                                                val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                                                val boxAspect = boxSize.width.toFloat() / boxSize.height.toFloat().coerceAtLeast(1f)
                                                val drawnW: Float
                                                val drawnH: Float
                                                if (imgAspect > boxAspect) {
                                                    drawnW = boxSize.width.toFloat()
                                                    drawnH = drawnW / imgAspect
                                                } else {
                                                    drawnH = boxSize.height.toFloat()
                                                    drawnW = drawnH * imgAspect
                                                }
                                                val originX = (boxSize.width - drawnW) / 2f
                                                val originY = (boxSize.height - drawnH) / 2f
                                                val normX = ((offset.x - originX) / drawnW).coerceIn(0f, 1f)
                                                val normY = ((offset.y - originY) / drawnH).coerceIn(0f, 1f)

                                                scope.launch {
                                                    val hit = viewModel.findVerseAtPoint(examPage, normX, normY, bmp.width, bmp.height)
                                                    if (hit != null) {
                                                        viewModel.toggleVerseReveal("${hit.first}:${hit.second}")
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "صفحة التسميع $examPage",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )

                                    // Interactive Mushaf Verse Veils + Target / Matched Highlights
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

                                        pageSegments.forEach { seg ->
                                            val vKey = "${seg.surah}:${seg.ayah}"
                                            val isRevealed = !hideAllMode || revealedKeys.contains(vKey)
                                            val isTarget = vKey == targetVerseKey
                                            val isJustMatched = vKey == justMatchedKey

                                            seg.boxes.forEach { box ->
                                                val rx = originX + box.left * drawnW
                                                val ry = originY + box.top * drawnH
                                                val rw = ((box.right - box.left) * drawnW).coerceAtLeast(10f)
                                                val rh = ((box.bottom - box.top) * drawnH).coerceAtLeast(12f)
                                                val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())

                                                if (!isRevealed) {
                                                    // Clean parchment veil covering the unrecited verse on the Mushaf page
                                                    drawRoundRect(
                                                        color = if (isTarget) Color(0xFFEDE0BE) else Color(0xFFF3E8CC),
                                                        topLeft = Offset(rx, ry),
                                                        size = Size(rw, rh),
                                                        cornerRadius = corner
                                                    )
                                                    drawRoundRect(
                                                        color = if (isTarget) Color(0xFF0B4635) else Color(0xFFC8A14D).copy(alpha = 0.55f),
                                                        topLeft = Offset(rx, ry),
                                                        size = Size(rw, rh),
                                                        cornerRadius = corner,
                                                        style = Stroke(width = if (isTarget) 2.2.dp.toPx() else 1.dp.toPx())
                                                    )
                                                } else if (isJustMatched) {
                                                    drawRoundRect(
                                                        color = Color(0xFF1B8A5A).copy(alpha = 0.28f),
                                                        topLeft = Offset(rx, ry),
                                                        size = Size(rw, rh),
                                                        cornerRadius = corner
                                                    )
                                                    drawRoundRect(
                                                        color = Color(0xFF0B4635).copy(alpha = 0.70f),
                                                        topLeft = Offset(rx, ry),
                                                        size = Size(rw, rh),
                                                        cornerRadius = corner,
                                                        style = Stroke(width = 1.6.dp.toPx())
                                                    )
                                                } else if (isTarget) {
                                                    drawRoundRect(
                                                        color = Color(0xFFC8A14D).copy(alpha = 0.20f),
                                                        topLeft = Offset(rx, ry),
                                                        size = Size(rw, rh),
                                                        cornerRadius = corner
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            } else {
                // Verse List View + Self-Recordings History
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(examVerses, key = { it.id }) { ayah ->
                        val vKey = "${ayah.surahNumber}:${ayah.ayahNumber}"
                        val isRevealed = !hideAllMode || revealedKeys.contains(vKey)
                        val firstWord = ayah.uthmaniText.split(" ").firstOrNull() ?: ""
                        LiquidGlassCard(
                            onClick = { viewModel.toggleVerseReveal(vKey) },
                            accentBorder = vKey == targetVerseKey,
                            modifier = Modifier.fillMaxWidth()
                        ) {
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
                                        Icon(Icons.Default.PlayArrow, contentDescription = "استمع")
                                    }
                                    IconButton(onClick = { viewModel.toggleVerseReveal(vKey) }) {
                                        Icon(if (isRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "كشف أو إخفاء")
                                    }
                                }
                            }
                            Text(
                                text = if (isRevealed) "${ayah.uthmaniText} ﴿${ayah.ayahNumber}﴾" else "$firstWord ••••••••••• (اضغط للكشف)",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    if (recordings.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("تسجيلاتي للمراجعة الذاتية", style = MaterialTheme.typography.titleMedium)
                        }
                        items(recordings, key = { it.id }) { rec ->
                            val sName = QuranMetadata.getSurah(rec.surahNumber).arabicName
                            val isPlayingThis = playingPath == rec.filePath
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("تلاوة صفحة ${rec.pageNumber} — $sName", style = MaterialTheme.typography.titleMedium)
                                        Text("المدة: ${(rec.durationMs / 1000).coerceAtLeast(1)} ثانية", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row {
                                        IconButton(onClick = { onTogglePlayRecording(rec) }) {
                                            Icon(if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "تشغيل")
                                        }
                                        IconButton(onClick = { viewModel.deleteRecording(rec) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Floating Animated Bottom Ticker: Appears dynamically while reciting/hinting and fades cleanly
        val showBottomTicker = speechState.isListening || tickerBanner != null || speechState.statusNotice != null
        AnimatedVisibility(
            visible = showBottomTicker,
            enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(420)) + slideOutVertically(tween(340)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val activeBanner = tickerBanner
            val targetAyahNum = targetVerseKey?.split(":")?.getOrNull(1)?.toIntOrNull()
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = when {
                    activeBanner?.isSuccess == true -> Color(0xFF0B4635).copy(alpha = 0.95f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f)
                },
                tonalElevation = 10.dp,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (speechState.isListening) {
                                VoiceEqualizerBars(
                                    rms = speechState.rmsLevel,
                                    tint = if (activeBanner?.isSuccess == true) Color(0xFFE7D39C) else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                text = activeBanner?.title ?: speechState.statusNotice ?: "تسميع الآية ${targetAyahNum ?: ""} — اقرأ الآن...",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (activeBanner?.isSuccess == true) Color(0xFFE7D39C) else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (speechState.isListening) {
                            Surface(
                                onClick = { viewModel.stopVoiceTasmee() },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "إيقاف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    val displayLine = when {
                        activeBanner != null && activeBanner.subtitle.isNotBlank() -> activeBanner.subtitle
                        speechState.liveRecognizedText.isNotBlank() -> speechState.liveRecognizedText
                        else -> "ما تقرأه سيظهر هنا تلقائياً وتتفتح الآية على المصحف عند إتمامها..."
                    }
                    Text(
                        text = displayLine,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp),
                        color = if (activeBanner?.isSuccess == true) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (speechState.isListening && lastMatchScore > 0.05f && activeBanner?.isSuccess != true) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { lastMatchScore.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceEqualizerBars(rms: Float, tint: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_eq")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_pulse"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(18.dp)
    ) {
        val multipliers = listOf(0.55f, 0.95f, 0.7f, 1.0f)
        multipliers.forEachIndexed { idx, mult ->
            val level = ((rms * 0.8f + 0.25f * pulse) * mult).coerceIn(0.25f, 1f)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16.dp * level))
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint)
            )
        }
    }
}
