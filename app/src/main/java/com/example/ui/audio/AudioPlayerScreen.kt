package com.example.ui.audio

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.QuranAudioController
import com.example.data.metadata.QuranMetadata
import com.example.data.model.RepeatModeOption
import com.example.data.repository.QuranDataSyncRepository
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.LiquidGlassCard
import kotlinx.coroutines.launch

@Composable
fun AudioPlayerScreen(
    audioController: QuranAudioController,
    syncRepo: QuranDataSyncRepository,
    onOpenMushafPage: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioState by audioController.state.collectAsStateWithLifecycle()
    val syncState by syncRepo.syncState.collectAsStateWithLifecycle()

    var selectedSurahNum by remember(audioState.currentSurah) {
        mutableIntStateOf(if (audioState.currentSurah > 0) audioState.currentSurah else 1)
    }
    var rangeStartText by remember { mutableStateOf(audioState.rangeStartAyah.toString()) }
    var rangeEndText by remember { mutableStateOf(audioState.rangeEndAyah.toString()) }
    var reciterQuery by remember { mutableStateOf("") }
    var reciterStyleFilter by remember { mutableStateOf("الكل") }

    val selectedSurah = QuranMetadata.getSurah(selectedSurahNum)
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val reciterStyles = listOf("الكل", "مرتل", "مجود", "معلم")
    val filteredReciters = remember(reciterQuery, reciterStyleFilter) {
        QuranMetadata.reciters.filter { r ->
            val matchesQuery = reciterQuery.isBlank() ||
                r.arabicName.contains(reciterQuery, ignoreCase = true) ||
                r.englishName.contains(reciterQuery, ignoreCase = true)
            val matchesStyle = reciterStyleFilter == "الكل" || r.styleAr.contains(reciterStyleFilter)
            matchesQuery && matchesStyle
        }
    }

    IslamicGeometricBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("مركز التلاوة الصوتية", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "تلاوة خاشعة بالخلفية مع شاشة القفل والتحميل للاستماع دون إنترنت",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Active Player Card
            item {
                val activeSurah = if (audioState.currentSurah > 0) QuranMetadata.getSurah(audioState.currentSurah) else selectedSurah
                val activeAyah = if (audioState.currentAyah > 0) audioState.currentAyah else 1
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سورة ${activeSurah.arabicName} — الآية $activeAyah",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "القارئ: ${audioState.activeReciter.arabicName}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "صفحة المصحف: ${audioState.currentPage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { onOpenMushafPage(audioState.currentPage) }) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("عرض الصفحة")
                        }
                    }

                    audioState.errorMessage?.let { err ->
                        Spacer(Modifier.height(8.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { audioController.previousVerse() }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة", modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Surface(
                            onClick = {
                                if (audioState.currentSurah > 0) audioController.togglePlayPause()
                                else audioController.playVerse(selectedSurahNum, 1, selectedSurah.startPage)
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("audio_hub_play_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (audioState.isBuffering) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                } else {
                                    Icon(
                                        imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "تشغيل أو إيقاف",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        IconButton(onClick = { audioController.nextVerse() }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية", modifier = Modifier.size(30.dp))
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("التكرار والسرعة", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RepeatModeOption.entries) { mode ->
                            FilterChip(
                                selected = audioState.repeatMode == mode,
                                onClick = { audioController.setRepeatMode(mode) },
                                leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(mode.labelAr) }
                            )
                        }
                    }

                    if (audioState.repeatMode == RepeatModeOption.RANGE) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = rangeStartText,
                                onValueChange = { if (it.all(Char::isDigit)) rangeStartText = it },
                                label = { Text("من آية") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rangeEndText,
                                onValueChange = { if (it.all(Char::isDigit)) rangeEndText = it },
                                label = { Text("إلى آية") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                val s = rangeStartText.toIntOrNull() ?: 1
                                val e = rangeEndText.toIntOrNull() ?: s
                                audioController.setVerseRange(s, e)
                                audioController.playVerse(selectedSurahNum, s)
                            }) {
                                Text("تطبيق")
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(speeds) { sp ->
                            FilterChip(
                                selected = audioState.playbackSpeed == sp,
                                onClick = { audioController.setSpeed(sp) },
                                label = { Text("${sp}x") }
                            )
                        }
                    }
                }
            }

            // Verified Reciters List with Search & Style Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختيار القارئ (${filteredReciters.size} شيخاً)", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = reciterQuery,
                        onValueChange = { reciterQuery = it },
                        placeholder = { Text("ابحث عن اسم الشيخ...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reciterStyles) { style ->
                            FilterChip(
                                selected = reciterStyleFilter == style,
                                onClick = { reciterStyleFilter = style },
                                label = { Text(style) }
                            )
                        }
                    }
                }
            }
            items(filteredReciters, key = { it.id }) { reciter ->
                val isSelected = audioState.activeReciter.id == reciter.id
                LiquidGlassCard(
                    onClick = { audioController.setReciter(reciter) },
                    accentBorder = isSelected,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reciter.arabicName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${reciter.englishName} • ${reciter.styleAr} (${reciter.bitrateKbps} kbps)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.GraphicEq, contentDescription = "القارئ المختار", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Surah Audio List + Offline Download
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تشغيل أو تحميل السور", style = MaterialTheme.typography.titleLarge)
                    if (syncState.isSyncing) {
                        Text(syncState.progressLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            items(QuranMetadata.surahs, key = { "aud_${it.number}" }) { surah ->
                LiquidGlassCard(
                    onClick = {
                        selectedSurahNum = surah.number
                        audioController.playVerse(surah.number, 1, surah.startPage)
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${surah.number}", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("سورة ${surah.arabicName}", style = MaterialTheme.typography.titleMedium)
                                Text("${surah.ayahCount} آية • ص ${surah.startPage}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row {
                            IconButton(onClick = {
                                scope.launch {
                                    val res = syncRepo.downloadSurahAudio(audioState.activeReciter.id, surah.number)
                                    val msg = if (res.isSuccess) "تم تحميل سورة ${surah.arabicName}" else "تعذر تحميل السورة"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Default.CloudDownload, contentDescription = "تحميل السورة للاستماع دون إنترنت")
                            }
                            IconButton(onClick = {
                                selectedSurahNum = surah.number
                                audioController.playVerse(surah.number, 1, surah.startPage)
                            }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل السورة", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
