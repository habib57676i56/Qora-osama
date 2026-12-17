package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.prefs.UserSettings
import com.example.ui.audio.AudioPlayerScreen
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.knowledge.IslamicKnowledgeScreen
import com.example.ui.memorization.MemorizationScreen
import com.example.ui.memorization.MemorizationViewModel
import com.example.ui.reader.MushafReaderScreen
import com.example.ui.reader.MushafReaderViewModel
import com.example.ui.search.SearchScreen
import com.example.ui.search.SearchViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.MadinahMushafTheme
import kotlinx.serialization.Serializable

@Serializable data object NavHome
@Serializable data class NavReader(val page: Int)
@Serializable data object NavSearch
@Serializable data object NavMemorize
@Serializable data object NavAudio
@Serializable data object NavKnowledge
@Serializable data object NavSettings

class MainActivity : FragmentActivity() {

    private var deepLinkPage by mutableStateOf<Int?>(null)
    private var deepLinkTab by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeIntent(intent)

        val app = application as MadinahMushafApp

        setContent {
            val settings by app.preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
            var unlocked by rememberSaveable { mutableStateOf(false) }

            MadinahMushafTheme(settings = settings) {
                if (settings.appLockEnabled && settings.appLockPin.isNotEmpty() && !unlocked) {
                    AppLockGate(
                        settings = settings,
                        onTriggerBiometric = { promptBiometric { unlocked = true } },
                        onUnlocked = { unlocked = true }
                    )
                } else {
                    MadinahMushafRoot(
                        app = app,
                        settings = settings,
                        deepLinkPage = deepLinkPage,
                        deepLinkTab = deepLinkTab,
                        onConsumeDeepLink = {
                            deepLinkPage = null
                            deepLinkTab = null
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        val page = intent.getIntExtra(EXTRA_OPEN_PAGE, -1)
        if (page in 1..604) {
            deepLinkPage = page
        }
        intent.getStringExtra(EXTRA_OPEN_TAB)?.let {
            deepLinkTab = it
        }
    }

    private fun promptBiometric(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val canAuth = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) return

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("فتح مصحف المدينة")
            .setSubtitle("استخدم البصمة أو التعرف الحيوي للمتابعة")
            .setNegativeButtonText("استخدام رمز PIN")
            .build()
        prompt.authenticate(info)
    }

    companion object {
        const val EXTRA_OPEN_PAGE = "extra_open_page"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun AppLockGate(
    settings: UserSettings,
    onTriggerBiometric: () -> Unit,
    onUnlocked: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(settings.biometricEnabled) {
        if (settings.biometricEnabled) onTriggerBiometric()
    }

    IslamicGeometricBackground {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                    Text("مصحف المدينة مقفل", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.all(Char::isDigit)) pinInput = it; errorMsg = null },
                        label = { Text("أدخل رمز PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Button(
                        onClick = {
                            if (pinInput == settings.appLockPin) onUnlocked()
                            else errorMsg = "رمز PIN غير صحيح"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("فتح التطبيق") }
                    if (settings.biometricEnabled) {
                        OutlinedButton(onClick = onTriggerBiometric, modifier = Modifier.fillMaxWidth()) {
                            Text("استخدام البصمة")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MadinahMushafRoot(
    app: MadinahMushafApp,
    settings: UserSettings,
    deepLinkPage: Int?,
    deepLinkTab: String?,
    onConsumeDeepLink: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isReader = currentDest?.hasRoute<NavReader>() == true
    val isFullScreenModal = isReader ||
        currentDest?.hasRoute<NavKnowledge>() == true ||
        currentDest?.hasRoute<NavSettings>() == true

    LaunchedEffect(deepLinkPage, deepLinkTab) {
        if (deepLinkPage != null) {
            navController.navigate(NavReader(deepLinkPage))
            onConsumeDeepLink()
        } else if (deepLinkTab == "audio") {
            navController.navigate(NavAudio)
            onConsumeDeepLink()
        }
    }

    val openMushafPage: (Int) -> Unit = { page ->
        navController.navigate(NavReader(page.coerceIn(1, 604)))
    }

    val targetReadPage = if (settings.rememberLastPosition) settings.lastReadPage else settings.defaultOpeningPage

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && !isFullScreenModal) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<NavHome>() == true,
                            onClick = {
                                navController.navigate(NavHome) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                            label = { Text("الرئيسية") },
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = isReader,
                            onClick = { openMushafPage(targetReadPage) },
                            icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "المصحف") },
                            label = { Text("المصحف") },
                            modifier = Modifier.testTag("nav_mushaf")
                        )
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<NavSearch>() == true,
                            onClick = {
                                navController.navigate(NavSearch) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(Icons.Default.Search, contentDescription = "البحث") },
                            label = { Text("البحث") },
                            modifier = Modifier.testTag("nav_search")
                        )
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<NavMemorize>() == true,
                            onClick = {
                                navController.navigate(NavMemorize) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(Icons.Default.Psychology, contentDescription = "الحفظ") },
                            label = { Text("الحفظ") },
                            modifier = Modifier.testTag("nav_memorize")
                        )
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<NavAudio>() == true,
                            onClick = {
                                navController.navigate(NavAudio) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(Icons.Default.Headphones, contentDescription = "التلاوة") },
                            label = { Text("التلاوة") },
                            modifier = Modifier.testTag("nav_audio")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isReader) androidx.compose.foundation.layout.PaddingValues(0.dp) else innerPadding)
            ) {
                if (useRail && !isFullScreenModal) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<NavHome>() == true,
                            onClick = { navController.navigate(NavHome) },
                            icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                            label = { Text("الرئيسية") }
                        )
                        NavigationRailItem(
                            selected = isReader,
                            onClick = { openMushafPage(targetReadPage) },
                            icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "المصحف") },
                            label = { Text("المصحف") }
                        )
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<NavSearch>() == true,
                            onClick = { navController.navigate(NavSearch) },
                            icon = { Icon(Icons.Default.Search, contentDescription = "البحث") },
                            label = { Text("البحث") }
                        )
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<NavMemorize>() == true,
                            onClick = { navController.navigate(NavMemorize) },
                            icon = { Icon(Icons.Default.Psychology, contentDescription = "الحفظ") },
                            label = { Text("الحفظ") }
                        )
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<NavAudio>() == true,
                            onClick = { navController.navigate(NavAudio) },
                            icon = { Icon(Icons.Default.Headphones, contentDescription = "التلاوة") },
                            label = { Text("التلاوة") }
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavHome,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<NavHome> {
                        val homeVm: HomeViewModel = viewModel(
                            factory = HomeViewModel.Factory(app.database, app.preferences, app.pageRepository, app.syncRepository)
                        )
                        HomeScreen(
                            viewModel = homeVm,
                            audioController = app.audioController,
                            onOpenMushafPage = openMushafPage,
                            onOpenKnowledge = { navController.navigate(NavKnowledge) },
                            onOpenAudioHub = { navController.navigate(NavAudio) },
                            onOpenSettings = { navController.navigate(NavSettings) }
                        )
                    }

                    composable<NavReader> { entry ->
                        val args = entry.toRoute<NavReader>()
                        val readerVm: MushafReaderViewModel = viewModel(
                            factory = MushafReaderViewModel.Factory(
                                app.database,
                                app.preferences,
                                app.pageRepository,
                                app.ayahBoundsRepository,
                                app.syncRepository,
                                app.audioController
                            )
                        )
                        MushafReaderScreen(
                            initialPage = args.page,
                            viewModel = readerVm,
                            onBack = { navController.popBackStack() },
                            onOpenDownloadManager = { navController.navigate(NavSettings) }
                        )
                    }

                    composable<NavSearch> {
                        val searchVm: SearchViewModel = viewModel(
                            factory = SearchViewModel.Factory(app.database, app.syncRepository)
                        )
                        SearchScreen(
                            viewModel = searchVm,
                            onOpenMushafPage = openMushafPage
                        )
                    }

                    composable<NavMemorize> {
                        val memVm: MemorizationViewModel = viewModel(
                            factory = MemorizationViewModel.Factory(
                                app,
                                app.database,
                                app.preferences,
                                app.pageRepository,
                                app.ayahBoundsRepository,
                                app.syncRepository,
                                app.audioController
                            )
                        )
                        MemorizationScreen(
                            viewModel = memVm,
                            onOpenMushafPage = openMushafPage
                        )
                    }

                    composable<NavAudio> {
                        AudioPlayerScreen(
                            audioController = app.audioController,
                            syncRepo = app.syncRepository,
                            onOpenMushafPage = openMushafPage
                        )
                    }

                    composable<NavKnowledge> {
                        IslamicKnowledgeScreen(
                            onBack = { navController.popBackStack() },
                            onOpenMushafPage = openMushafPage
                        )
                    }

                    composable<NavSettings> {
                        val settingsVm: SettingsViewModel = viewModel(
                            factory = SettingsViewModel.Factory(
                                app,
                                app.database,
                                app.preferences,
                                app.pageRepository,
                                app.syncRepository
                            )
                        )
                        SettingsScreen(
                            viewModel = settingsVm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
