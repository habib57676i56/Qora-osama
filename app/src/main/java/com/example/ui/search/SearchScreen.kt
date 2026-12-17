package com.example.ui.search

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Topic
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.data.local.AyahEntity
import com.example.data.local.MushafDatabase
import com.example.data.metadata.IslamicKnowledgeData
import com.example.data.metadata.QuranMetadata
import com.example.data.metadata.QuranicThemeItem
import com.example.data.model.JuzInfo
import com.example.data.model.SurahInfo
import com.example.data.repository.QuranDataSyncRepository
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.LiquidGlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchResultsState(
    val query: String = "",
    val matchedPage: Int? = null,
    val matchedSurahs: List<SurahInfo> = emptyList(),
    val matchedJuz: List<JuzInfo> = emptyList(),
    val matchedThemes: List<QuranicThemeItem> = emptyList(),
    val matchedVerses: List<AyahEntity> = emptyList(),
    val isSearching: Boolean = false
)

class SearchViewModel(
    private val db: MushafDatabase,
    private val syncRepo: QuranDataSyncRepository
) : ViewModel() {

    val verseCount: StateFlow<Int> = db.ayahDao().observeCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val syncState = syncRepo.syncState

    private val _results = MutableStateFlow(SearchResultsState())
    val results: StateFlow<SearchResultsState> = _results.asStateFlow()

    fun search(rawQuery: String) {
        val q = rawQuery.trim()
        if (q.isEmpty()) {
            _results.value = SearchResultsState()
            return
        }

        _results.value = _results.value.copy(query = rawQuery, isSearching = true)

        viewModelScope.launch(Dispatchers.IO) {
            // Check direct page number (1..604)
            val pageNum = q.toIntOrNull()?.takeIf { it in 1..604 }

            // Check Surah:Ayah pattern like "2:255"
            val refParts = q.split(":", "-").mapNotNull { it.trim().toIntOrNull() }
            val exactRefAyah = if (refParts.size == 2 && refParts[0] in 1..114) {
                db.ayahDao().findExactReference(refParts[0], refParts[1])
            } else null

            val normalized = QuranMetadata.stripArabicDiacritics(q)

            val surahs = QuranMetadata.surahs.filter {
                QuranMetadata.stripArabicDiacritics(it.arabicName).contains(normalized) ||
                    it.englishName.contains(q, ignoreCase = true) ||
                    it.number.toString() == q
            }

            val juzs = QuranMetadata.juzList.filter {
                QuranMetadata.stripArabicDiacritics(it.arabicName).contains(normalized) ||
                    q == "جزء ${it.number}" ||
                    q == "${it.number}"
            }.take(5)

            val themes = IslamicKnowledgeData.themesList.filter {
                QuranMetadata.stripArabicDiacritics(it.titleAr).contains(normalized) ||
                    it.titleEn.contains(q, ignoreCase = true) ||
                    QuranMetadata.stripArabicDiacritics(it.descriptionAr).contains(normalized)
            }

            val dbVerses = if (normalized.length >= 2) {
                db.ayahDao().searchVerses(normalized, q)
            } else emptyList()

            val combinedVerses = listOfNotNull(exactRefAyah) + dbVerses.filter { it.id != exactRefAyah?.id }

            _results.value = SearchResultsState(
                query = rawQuery,
                matchedPage = pageNum,
                matchedSurahs = surahs,
                matchedJuz = juzs,
                matchedThemes = themes,
                matchedVerses = combinedVerses,
                isSearching = false
            )
        }
    }

    fun syncAllVerses() {
        viewModelScope.launch {
            syncRepo.syncCompleteQuranData()
        }
    }

    class Factory(
        private val db: MushafDatabase,
        private val syncRepo: QuranDataSyncRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(db, syncRepo) as T
        }
    }
}

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpenMushafPage: (Int) -> Unit
) {
    val results by viewModel.results.collectAsStateWithLifecycle()
    val verseCount by viewModel.verseCount.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val quickQueries = listOf("الله", "الرحمن", "الصبر", "2:255", "560", "الإخلاص")

    IslamicGeometricBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("البحث الشامل في القرآن الكريم", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ابحث بالآية (مع التشكيل أو بدونه)، السورة، الجزء، رقم الصفحة، أو رقم الآية (مثال 2:255)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        viewModel.search(it)
                    },
                    placeholder = { Text("اكتب كلمة، عبارة، سورة، أو 2:255...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_query_input")
                )
            }

            if (verseCount < 6000) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "فهرس البحث الشامل (${verseCount} / 6,236 آية)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "حمّل نص المصحف العثماني والتفسير للبحث الفوري في جميع الآيات دون إنترنت.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (syncState.isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Button(onClick = { viewModel.syncAllVerses() }) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تحميل")
                                }
                            }
                        }
                    }
                }
            }

            if (query.isBlank()) {
                item {
                    Text("اقتراحات البحث السريع", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickQueries) { q ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    query = q
                                    viewModel.search(q)
                                },
                                label = { Text(q) }
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text("البحث حسب المواضيع القرآنية", style = MaterialTheme.typography.titleMedium)
                }
                items(IslamicKnowledgeData.themesList, key = { it.id }) { theme ->
                    LiquidGlassCard(
                        onClick = {
                            theme.references.firstOrNull()?.third?.let(onOpenMushafPage)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Topic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(theme.titleAr, style = MaterialTheme.typography.titleMedium)
                                Text(theme.descriptionAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            results.matchedPage?.let { p ->
                item {
                    val surah = QuranMetadata.getSurahForPage(p)
                    LiquidGlassCard(
                        onClick = { onOpenMushafPage(p) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("انتقال مباشر إلى الصفحة $p", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("سورة ${surah.arabicName} • الجزء ${QuranMetadata.getJuzForPage(p).number}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (results.matchedSurahs.isNotEmpty()) {
                item { Text("السور المطابقة", style = MaterialTheme.typography.titleMedium) }
                items(results.matchedSurahs, key = { "s_${it.number}" }) { surah ->
                    LiquidGlassCard(
                        onClick = { onOpenMushafPage(surah.startPage) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("سورة ${surah.arabicName} (${surah.englishName})", style = MaterialTheme.typography.titleMedium)
                            Text("ص ${surah.startPage}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (results.matchedJuz.isNotEmpty()) {
                item { Text("الأجزاء المطابقة", style = MaterialTheme.typography.titleMedium) }
                items(results.matchedJuz, key = { "j_${it.number}" }) { juz ->
                    LiquidGlassCard(
                        onClick = { onOpenMushafPage(juz.startPage) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(juz.arabicName, style = MaterialTheme.typography.titleMedium)
                            Text("ص ${juz.startPage}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (results.matchedVerses.isNotEmpty()) {
                item { Text("الآيات الكريمة (${results.matchedVerses.size})", style = MaterialTheme.typography.titleMedium) }
                items(results.matchedVerses, key = { "v_${it.id}" }) { ayah ->
                    val sName = QuranMetadata.getSurah(ayah.surahNumber).arabicName
                    LiquidGlassCard(
                        onClick = { onOpenMushafPage(ayah.pageNumber) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("سورة $sName • آية ${ayah.ayahNumber}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("صفحة ${ayah.pageNumber}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("﴿${ayah.uthmaniText}﴾", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
