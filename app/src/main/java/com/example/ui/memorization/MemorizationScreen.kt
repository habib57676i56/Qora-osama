package com.example.ui.memorization

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.RecitationRecordingEntity
import com.example.data.metadata.QuranMetadata
import com.example.data.model.MemorizationStatus
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.LiquidGlassCard
import java.io.File

@Composable
fun MemorizationScreen(
    viewModel: MemorizationViewModel,
    onOpenMushafPage: (Int) -> Unit
) {
    val context = LocalContext.current
    val allProgress by viewModel.allProgress.collectAsStateWithLifecycle()
    val dueRevisions by viewModel.dueRevisions.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val examPage by viewModel.examPage.collectAsStateWithLifecycle()

    // Default to Tab 1 ("التسميع على المصحف") or Tab 0 ("الإحصاءات")
    var selectedTab by remember { mutableIntStateOf(1) }
    var editingNotePage by remember { mutableStateOf<Int?>(null) }

    // Audio self-recording state
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeRecordFile by remember { mutableStateOf<File?>(null) }
    var recordStartMs by remember { mutableStateOf(0L) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop(); recorder?.release() }
            runCatching { mediaPlayer?.release() }
        }
    }

    val startRecording = {
        val dir = File(context.filesDir, "user_recitations").apply { mkdirs() }
        val file = File(dir, "rec_${examPage}_${System.currentTimeMillis()}.m4a")
        try {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            activeRecordFile = file
            recordStartMs = System.currentTimeMillis()
            isRecording = true
        } catch (_: Throwable) {
            Toast.makeText(context, "تعذر بدء التسجيل الصوتي", Toast.LENGTH_SHORT).show()
        }
    }

    val stopRecording = {
        try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            isRecording = false
            val f = activeRecordFile
            if (f != null && f.exists()) {
                val dur = (System.currentTimeMillis() - recordStartMs).coerceAtLeast(500L)
                viewModel.saveRecording(examPage, f, dur)
                Toast.makeText(context, "تم حفظ تسجيلك للمراجعة الذاتية", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Throwable) {
            isRecording = false
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            Toast.makeText(context, "يرجى السماح بصلاحية الميكروفون لتسجيل التلاوة", Toast.LENGTH_SHORT).show()
        }
    }

    val toggleSelfRecord = {
        if (isRecording) {
            stopRecording()
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) startRecording()
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val togglePlayRecording: (RecitationRecordingEntity) -> Unit = { rec ->
        if (playingPath == rec.filePath) {
            runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
            mediaPlayer = null
            playingPath = null
        } else {
            runCatching { mediaPlayer?.release() }
            val mp = MediaPlayer().apply {
                setDataSource(rec.filePath)
                prepare()
                start()
                setOnCompletionListener { playingPath = null }
            }
            mediaPlayer = mp
            playingPath = rec.filePath
        }
    }

    val memorizedCount = allProgress.count { it.status == MemorizationStatus.MEMORIZED.name }
    val inProgressCount = allProgress.count { it.status == MemorizationStatus.IN_PROGRESS.name }

    IslamicGeometricBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("نظام الحفظ والتسميع بالمصحف", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الإحصاءات والسور") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("التسميع على المصحف") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("جدول المراجعة (${dueRevisions.size})") })
                }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("إحصاءات حفظ القرآن الكريم", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "الصفحات المحفوظة: $memorizedCount / 604 (${(memorizedCount * 100) / 604}%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { memorizedCount / 604f },
                                    modifier = Modifier.fillMaxWidth().height(8.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("قيد الحفظ: $inProgressCount صفحة", style = MaterialTheme.typography.bodyMedium)
                                    Text("مراجعة مستحقة: ${dueRevisions.size}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }

                        item {
                            Text("اختر سورة لفتح صفحة التسميع أو متابعة الحفظ", style = MaterialTheme.typography.titleMedium)
                        }

                        items(QuranMetadata.surahs, key = { "mem_s_${it.number}" }) { surah ->
                            val pageRecord = allProgress.firstOrNull { it.pageNumber == surah.startPage }
                            val status = pageRecord?.status?.let { runCatching { MemorizationStatus.valueOf(it) }.getOrNull() }
                                ?: MemorizationStatus.NOT_STARTED

                            LiquidGlassCard(
                                onClick = {
                                    viewModel.setExamPage(surah.startPage)
                                    selectedTab = 1
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("سورة ${surah.arabicName}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "ص ${surah.startPage} • الحالة: ${status.labelAr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!pageRecord?.notes.isNullOrBlank()) {
                                            Text("ملاحظة: ${pageRecord?.notes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        FilterChip(
                                            selected = status == MemorizationStatus.MEMORIZED,
                                            onClick = {
                                                val next = if (status == MemorizationStatus.MEMORIZED) MemorizationStatus.REVISION_DUE else MemorizationStatus.MEMORIZED
                                                viewModel.updatePageStatus(surah.startPage, next)
                                            },
                                            label = { Text(if (status == MemorizationStatus.MEMORIZED) "محفوظة" else "تحديد كمحفوظ") }
                                        )
                                        IconButton(onClick = { editingNotePage = surah.startPage }) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "تعديل الملاحظة")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    MushafTasmeeTab(
                        viewModel = viewModel,
                        isRecordingAudio = isRecording,
                        recordings = recordings,
                        playingPath = playingPath,
                        onToggleSelfRecord = toggleSelfRecord,
                        onTogglePlayRecording = togglePlayRecording,
                        onOpenFullMushafPage = onOpenMushafPage
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (dueRevisions.isEmpty()) {
                            item {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("لا توجد صفحات مستحقة للمراجعة حالياً", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "حدد الصفحات التي تحفظها أو أتم تسميعها من المصحف وسيقوم النظام بجدولة مراجعتها تلقائياً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(dueRevisions, key = { "rev_${it.pageNumber}" }) { item ->
                                val sName = QuranMetadata.getSurahForPage(item.pageNumber).arabicName
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("مراجعة صفحة ${item.pageNumber} — سورة $sName", style = MaterialTheme.typography.titleMedium)
                                            Text("قوة التثبيت: ${item.strengthScore}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        Row {
                                            IconButton(onClick = { onOpenMushafPage(item.pageNumber) }) {
                                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "فتح الصفحة")
                                            }
                                            Button(onClick = { viewModel.updatePageStatus(item.pageNumber, MemorizationStatus.MEMORIZED) }) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تمت المراجعة")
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
    }

    editingNotePage?.let { page ->
        val existing = allProgress.firstOrNull { it.pageNumber == page }?.notes ?: ""
        var noteText by remember(page) { mutableStateOf(existing) }
        AlertDialog(
            onDismissRequest = { editingNotePage = null },
            title = { Text("ملاحظة حفظ صفحة $page") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("المتشابهات أو مواضع الربط") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val curStatus = allProgress.firstOrNull { it.pageNumber == page }?.status?.let {
                        runCatching { MemorizationStatus.valueOf(it) }.getOrNull()
                    } ?: MemorizationStatus.IN_PROGRESS
                    viewModel.updatePageStatus(page, curStatus, noteText)
                    editingNotePage = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingNotePage = null }) { Text("إلغاء") }
            }
        )
    }
}
