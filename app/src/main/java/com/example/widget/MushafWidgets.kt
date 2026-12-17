package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.MushafDatabase
import com.example.data.metadata.QuranMetadata
import com.example.data.metadata.SeededVerses
import com.example.data.model.MemorizationStatus
import com.example.data.prefs.AppPreferences
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LastReadWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = AppPreferences(context)
        val settings = prefs.settingsFlow.first()
        val lastPage = if (settings.rememberLastPosition) settings.lastReadPage else settings.defaultOpeningPage
        val surah = QuranMetadata.getSurahForPage(lastPage)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_PAGE, lastPage)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            GlanceTheme {
                WidgetCard(openIntent) {
                    Text(
                        text = "مصحف المدينة • آخر قراءة",
                        style = TextStyle(color = ColorProvider(Color(0xFFC8A14D)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        text = "سورة ${surah.arabicName}",
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "الصفحة $lastPage من 604 • الجزء ${QuranMetadata.getJuzForPage(lastPage).number}",
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp)
                    )
                    Spacer(GlanceModifier.height(10.dp))
                    Button(
                        text = "متابعة القراءة",
                        onClick = actionStartActivity(openIntent)
                    )
                }
            }
        }
    }
}

class LastReadWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LastReadWidget()
}

class DailyGoalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = AppPreferences(context)
        val settings = prefs.settingsFlow.first()
        val db = MushafDatabase.getInstance(context)
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val todayLog = db.dailyGoalDao().getForDate(todayKey)
        val memorizedCount = db.memorizationDao().getAllOnce().count { it.status == MemorizationStatus.MEMORIZED.name }

        val refs = SeededVerses.dailyFeaturedRefs
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val (s, a) = refs[day % refs.size]
        val verse = db.ayahDao().getAyah(s, a) ?: SeededVerses.initialVerses.first()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_PAGE, verse.pageNumber)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            GlanceTheme {
                WidgetCard(openIntent) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "آية اليوم • وردك: ${todayLog?.pagesRead ?: 0}/${settings.dailyReadingGoalPages} ص • حفظ: $memorizedCount",
                            style = TextStyle(color = ColorProvider(Color(0xFFC8A14D)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        text = "﴿${verse.uthmaniText}﴾",
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp),
                        maxLines = 2
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = "سورة ${QuranMetadata.getSurah(verse.surahNumber).arabicName} (${verse.ayahNumber})",
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp)
                    )
                }
            }
        }
    }
}

class DailyGoalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyGoalWidget()
}

class QuickAudioWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = AppPreferences(context)
        val settings = prefs.settingsFlow.first()
        val reciter = QuranMetadata.reciters.firstOrNull { it.id == settings.selectedReciterId }
            ?: QuranMetadata.reciters.first()

        val openAudioIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_TAB, "audio")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            GlanceTheme {
                WidgetCard(openAudioIntent) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = "تلاوة القرآن الكريم",
                                style = TextStyle(color = ColorProvider(Color(0xFFC8A14D)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = reciter.arabicName,
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        Button(
                            text = "تشغيل التلاوة",
                            onClick = actionStartActivity(openAudioIntent)
                        )
                    }
                }
            }
        }
    }
}

class QuickAudioWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAudioWidget()
}

@Composable
private fun WidgetCard(
    launchIntent: Intent,
    content: @Composable () -> Unit
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(20.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(launchIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.Start
    ) {
        content()
    }
}
