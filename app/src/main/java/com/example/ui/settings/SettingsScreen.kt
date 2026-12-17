package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.metadata.QuranMetadata
import com.example.data.model.AccentPalette
import com.example.data.model.AppThemeMode
import com.example.data.model.ArabicFontChoice
import com.example.data.model.InterfaceDensity
import com.example.data.model.PageOrientationMode
import com.example.data.model.PageTransitionStyle
import com.example.data.model.ReadingColorMode
import com.example.data.model.RepeatModeOption
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.LiquidGlassCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    var showPinDialog by remember { mutableStateOf(false) }
    var defaultPageText by remember(settings.defaultOpeningPage) {
        mutableStateOf(settings.defaultOpeningPage.toString())
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateReminders(true, settings.memorizationRemindersEnabled, settings.revisionRemindersEnabled, settings.reminderHour, settings.reminderMinute)
        } else {
            Toast.makeText(context, "يرجى تفعيل إذن الإشعارات لاستقبال التذكيرات", Toast.LENGTH_SHORT).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "تم تصدير النسخة الاحتياطية بنجاح", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (json != null) {
                    val res = viewModel.importBackupJson(json)
                    val msg = if (res.isSuccess) "تمت استعادة ${res.getOrNull()} سجل بنجاح" else "ملف غير صالح"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    IslamicGeometricBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("مركز الإعدادات المتقدم") },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // E. Storage & Offline Resources (Prominent for Offline Madinah Mushaf)
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle(Icons.Default.Storage, "التخزين والموارد دون إنترنت")
                        Spacer(Modifier.height(10.dp))

                        val mbPages = String.format("%.1f", downloadState.storageBytes / (1024f * 1024f))
                        Text(
                            text = "صفحات مصحف المدينة المحفوظة: ${downloadState.downloadedPagesCount} / 604 ($mbPages MB)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { downloadState.downloadedPagesCount / 604f },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        if (downloadState.isDownloading) {
                            Spacer(Modifier.height(4.dp))
                            Text("جاري التحميل: صفحة ${downloadState.currentPage} / 604", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        downloadState.errorMessage?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (downloadState.isDownloading) {
                                OutlinedButton(onClick = { viewModel.cancelMushafDownload() }) {
                                    Text("إيقاف التحميل")
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.downloadAllMushafPages() },
                                    modifier = Modifier.testTag("settings_download_all_pages")
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تحميل الـ 604 صفحات")
                                }
                            }
                            OutlinedButton(onClick = {
                                viewModel.clearMushafCache()
                                Toast.makeText(context, "تم مسح صفحات المصحف المؤقتة", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("مسح الصفحات")
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "قاعدة الآيات والتفسير والبحث: ${syncState.totalVersesInDb} / 6,236 آية",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (syncState.isSyncing) {
                            Text(syncState.progressLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.syncQuranDatabase() }, enabled = !syncState.isSyncing) {
                                Text("تحديث النص والتفسير")
                            }
                            OutlinedButton(onClick = {
                                viewModel.clearAudioDownloads()
                                Toast.makeText(context, "تم حذف التلاوات المحملة (${syncState.downloadedAudioFiles} ملف)", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("مسح الصوتيات (${String.format("%.1f", syncState.audioStorageBytes / (1024f * 1024f))} MB)")
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { exportLauncher.launch("madinah_mushaf_backup.json") }) {
                                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("نسخ احتياطي")
                            }
                            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("استعادة")
                            }
                        }
                    }
                }

                // A. Appearance
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle(Icons.Default.Palette, "المظهر والخطوط والألوان")
                        Spacer(Modifier.height(10.dp))

                        Text("سمة التطبيق", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppThemeMode.entries) { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(mode.labelAr) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("لوحة الألوان الإسلامية", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AccentPalette.entries) { pal ->
                                FilterChip(
                                    selected = settings.accentPalette == pal,
                                    onClick = { viewModel.setAccentPalette(pal) },
                                    label = { Text(pal.labelAr) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("الخط العربي للواجهة والتفسير", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ArabicFontChoice.entries) { f ->
                                FilterChip(
                                    selected = settings.arabicFont == f,
                                    onClick = { viewModel.setArabicFont(f) },
                                    label = { Text(f.labelAr) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("كثافة الواجهة", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InterfaceDensity.entries.forEach { d ->
                                FilterChip(
                                    selected = settings.density == d,
                                    onClick = { viewModel.setDensity(d) },
                                    label = { Text(d.labelAr) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("شفافية الزجاج السائل: ${(settings.glassTransparency * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = settings.glassTransparency,
                            onValueChange = { viewModel.setGlassTransparency(it) },
                            valueRange = 0.5f..0.98f
                        )

                        ToggleRow("الألوان الديناميكية للنظام (Material You)", settings.useDynamicColor) { viewModel.setDynamicColor(it) }
                        ToggleRow("الزخارف الهندسية الإسلامية", settings.showIslamicPatterns) { viewModel.setShowPatterns(it) }
                        ToggleRow("تفعيل الحركات الانتقالية", settings.animationsEnabled) { viewModel.setAnimations(it) }
                        ToggleRow("واجهة باللغة الإنجليزية (English UI)", settings.isEnglishPrimary) { viewModel.setEnglishPrimary(it) }
                    }
                }

                // B. Reading
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle(Icons.Default.CloudDownload, "تفضيلات قراءة المصحف")
                        Spacer(Modifier.height(10.dp))

                        Text("النمط اللوني الافتراضي للصفحة", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ReadingColorMode.entries) { m ->
                                FilterChip(
                                    selected = settings.readingColorMode == m,
                                    onClick = { viewModel.setReadingColorMode(m) },
                                    label = { Text(m.labelAr) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("اتجاه التصفح وحركة التقليب", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PageOrientationMode.entries) { o ->
                                FilterChip(
                                    selected = settings.pageOrientation == o,
                                    onClick = { viewModel.setPageOrientation(o) },
                                    label = { Text(o.labelAr) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PageTransitionStyle.entries) { t ->
                                FilterChip(
                                    selected = settings.pageTransitionStyle == t,
                                    onClick = { viewModel.setPageTransition(t) },
                                    label = { Text(t.labelAr) }
                                )
                            }
                        }

                        ToggleRow("تذكر آخر موضع قراءة", settings.rememberLastPosition) { viewModel.setRememberLast(it) }
                        ToggleRow("إبقاء الشاشة مضاءة", settings.keepScreenAwake) { viewModel.setKeepAwake(it) }
                        ToggleRow("التمرير التلقائي في الوضع العمودي", settings.autoScrollEnabled) { viewModel.setAutoScroll(it) }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = defaultPageText,
                                onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) defaultPageText = it },
                                label = { Text("صفحة البداية الافتراضية") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                val p = defaultPageText.toIntOrNull()?.coerceIn(1, 604) ?: 1
                                viewModel.setDefaultOpeningPage(p)
                                Toast.makeText(context, "تم الحفظ", Toast.LENGTH_SHORT).show()
                            }) { Text("حفظ") }
                        }
                    }
                }

                // C. Audio
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle(Icons.Default.VolumeUp, "إعدادات الصوت والتلاوة")
                        Spacer(Modifier.height(8.dp))
                        Text("القارئ الافتراضي", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QuranMetadata.reciters, key = { it.id }) { reciter ->
                                FilterChip(
                                    selected = settings.selectedReciterId == reciter.id,
                                    onClick = { viewModel.setReciter(reciter) },
                                    label = { Text(reciter.arabicName) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("وضع التكرار الافتراضي", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(RepeatModeOption.entries) { rm ->
                                FilterChip(
                                    selected = settings.repeatMode == rm,
                                    onClick = { viewModel.setRepeatMode(rm) },
                                    label = { Text(rm.labelAr) }
                                )
                            }
                        }
                        ToggleRow("استمرار التلاوة في الخلفية", settings.backgroundPlayback) { viewModel.setBackgroundPlayback(it) }
                        ToggleRow("الانتقال التلقائي للآية التالية", settings.autoNextVerse) { viewModel.setAutoNextVerse(it) }
                        ToggleRow("إظهار إشعار التحكم بالصوت", settings.showAudioNotification) { viewModel.setAudioNotification(it) }
                    }
                }

                // D. Notifications & Goals
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle(Icons.Default.NotificationsActive, "الأهداف والتذكيرات اليومية")
                        Spacer(Modifier.height(8.dp))
                        Text("هدف القراءة اليومي: ${settings.dailyReadingGoalPages} صفحات", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = settings.dailyReadingGoalPages.toFloat(),
                            onValueChange = { viewModel.setDailyGoals(it.toInt(), settings.dailyMemorizationGoalPages) },
                            valueRange = 1f..20f,
                            steps = 18
                        )
                        Text("هدف الحفظ اليومي: ${settings.dailyMemorizationGoalPages} صفحة", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = settings.dailyMemorizationGoalPages.toFloat(),
                            onValueChange = { viewModel.setDailyGoals(settings.dailyReadingGoalPages, it.toInt()) },
                            valueRange = 1f..5f,
                            steps = 3
                        )
                        ToggleRow("تذكير الورد اليومي", settings.readingRemindersEnabled) { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.updateReminders(enabled, settings.memorizationRemindersEnabled, settings.revisionRemindersEnabled, settings.reminderHour, settings.reminderMinute)
                            }
                        }
                        ToggleRow("تذكير الحفظ", settings.memorizationRemindersEnabled) {
                            viewModel.updateReminders(settings.readingRemindersEnabled, it, settings.revisionRemindersEnabled, settings.reminderHour, settings.reminderMinute)
                        }
                        ToggleRow("تذكير المراجعة", settings.revisionRemindersEnabled) {
                            viewModel.updateReminders(settings.readingRemindersEnabled, settings.memorizationRemindersEnabled, it, settings.reminderHour, settings.reminderMinute)
                        }
                    }
                }

                // F. Privacy & Security
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle(Icons.Default.Lock, "الخصوصية والأمان المحلي")
                        Spacer(Modifier.height(8.dp))
                        ToggleRow("قفل التطبيق برمز سري / البصمة", settings.appLockEnabled) { enabled ->
                            if (enabled) showPinDialog = true
                            else viewModel.setAppLock(false, "", false)
                        }
                        ToggleRow("إظهار العلامات المرجعية الخاصة", settings.showPrivateBookmarks) {
                            viewModel.setShowPrivateBookmarks(it)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.clearReadingHistory()
                                Toast.makeText(context, "تم مسح سجل القراءة الشخصي", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مسح سجل القراءة الشخصي")
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var useBio by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تعيين رمز قفل التطبيق") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) pinInput = it },
                        label = { Text("رمز PIN (4 أرقام على الأقل)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    ToggleRow("السماح بفتح القفل بالبصمة", useBio) { useBio = it }
                }
            },
            confirmButton = {
                Button(
                    enabled = pinInput.length >= 4,
                    onClick = {
                        viewModel.setAppLock(true, pinInput, useBio)
                        showPinDialog = false
                        Toast.makeText(context, "تم تفعيل قفل التطبيق", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("تفعيل") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SectionTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
