package com.example.ui.knowledge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.metadata.IslamicKnowledgeData
import com.example.data.metadata.QuranMetadata
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.LiquidGlassCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicKnowledgeScreen(
    onBack: () -> Unit,
    onOpenMushafPage: (Int) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("مقدمات السور", "الأدعية القرآنية", "غريب القرآن", "أسباب النزول", "المواضيع")

    IslamicGeometricBackground {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("المعرفة الإسلامية والتفسير") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title) }
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            items(QuranMetadata.surahs, key = { "intro_${it.number}" }) { surah ->
                                val intro = remember(surah.number) { IslamicKnowledgeData.getSurahIntroduction(surah.number) }
                                LiquidGlassCard(
                                    onClick = { onOpenMushafPage(surah.startPage) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("سورة ${surah.arabicName} (${surah.englishName})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                        Text("ص ${surah.startPage}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(intro.themeSummaryAr, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text("المصدر: ${intro.virtueSourceAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        1 -> {
                            items(IslamicKnowledgeData.quranicDuas, key = { it.id }) { dua ->
                                LiquidGlassCard(
                                    onClick = { onOpenMushafPage(dua.pageNumber) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(dua.titleAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                                        Text("سورة ${QuranMetadata.getSurah(dua.surahNumber).arabicName}: ${dua.ayahNumber}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text("﴿${dua.arabicText}﴾", style = MaterialTheme.typography.bodyLarge)
                                    Spacer(Modifier.height(6.dp))
                                    Text(dua.translationEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        2 -> {
                            items(IslamicKnowledgeData.vocabularyList, key = { "${it.surahNumber}_${it.ayahNumber}_${it.word}" }) { vocab ->
                                LiquidGlassCard(
                                    onClick = { onOpenMushafPage(vocab.pageNumber) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(vocab.word, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                        Text("ص ${vocab.pageNumber}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(vocab.meaningAr, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "الموضع: سورة ${QuranMetadata.getSurah(vocab.surahNumber).arabicName} (${vocab.ayahNumber}) • المصدر: ${vocab.source}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        3 -> {
                            items(IslamicKnowledgeData.asbabAlNuzulList, key = { it.titleAr }) { item ->
                                LiquidGlassCard(
                                    onClick = { onOpenMushafPage(item.pageNumber) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(item.titleAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                        Text("ص ${item.pageNumber}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(item.narrationAr, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Text("المصدر الموثق: ${item.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        else -> {
                            items(IslamicKnowledgeData.themesList, key = { it.id }) { theme ->
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(theme.titleAr, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(4.dp))
                                    Text(theme.descriptionAr, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        theme.references.forEach { (s, a, p) ->
                                            TextButton(onClick = { onOpenMushafPage(p) }) {
                                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("${QuranMetadata.getSurah(s).arabicName}: $a")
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
}
