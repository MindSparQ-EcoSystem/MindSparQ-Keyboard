package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.core.data.LocalAppStrings
import com.example.core.data.resolveAppStrings
import com.example.core.security.configureAppCheck
import com.example.ui.MindSparQViewModel
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.launch
import com.example.ui.screens.AccessibilityEmojiScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiProvidersScreen
import com.example.ui.screens.AiVoiceHubScreen
import com.example.ui.screens.AppRoutes
import com.example.ui.screens.BackupAboutScreen
import com.example.ui.screens.ClipboardManagerScreen
import com.example.ui.screens.CustomizationHubScreen
import com.example.ui.screens.CustomizationStudioScreen
import com.example.ui.screens.DictionaryScreen
import com.example.ui.screens.FontManagerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LanguageNepaliSettingsScreen
import com.example.ui.screens.PrivacyDashboardScreen
import com.example.ui.screens.ThemeManagerScreen
import com.example.ui.screens.VaultPrivacyHubScreen
import com.example.ui.screens.VoiceSettingsScreen
import com.example.ui.screens.WelcomeOnboardingScreen
import com.example.ui.theme.MindSparQTheme
import com.example.ui.theme.resolveIsDarkTheme

private data class TopLevelNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    private var pendingRouteState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure Firebase App Check first before any ViewModel or UI initialization
        configureAppCheck(this, intent)
        pendingRouteState = intent?.getStringExtra("open_route")
        enableEdgeToEdge()
        setContent {
            val viewModel: MindSparQViewModel = viewModel()
            val config by viewModel.config.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val appStrings = remember(config.appLanguage) { resolveAppStrings(config.appLanguage) }
            MindSparQTheme(darkTheme = resolveIsDarkTheme(config, systemDark)) {
                CompositionLocalProvider(LocalAppStrings provides appStrings) {
                    MindSparQAppRoot(
                        viewModel = viewModel,
                        pendingRoute = pendingRouteState,
                        onConsumePendingRoute = { pendingRouteState = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("open_route")?.takeIf { it.isNotBlank() }?.let { route ->
            pendingRouteState = route
        }
    }
}

@Composable
fun MindSparQAppRoot(
    viewModel: MindSparQViewModel = viewModel(),
    pendingRoute: String? = null,
    onConsumePendingRoute: () -> Unit = {}
) {
    val navController = rememberNavController()
    val config by viewModel.config.collectAsState()
    val imeStatus by viewModel.imeStatus.collectAsState()
    val clips by viewModel.clips.collectAsState()
    val snippets by viewModel.snippets.collectAsState()
    val strings = LocalAppStrings.current
    val topLevelItems = remember(strings) {
        listOf(
            TopLevelNavItem(AppRoutes.HOME, strings.navHome, Icons.Default.Home, "nav_home"),
            TopLevelNavItem(AppRoutes.CUSTOMIZE_HUB, strings.navCustomize, Icons.Default.Tune, "nav_customize"),
            TopLevelNavItem(AppRoutes.AI_HUB, strings.navAiVoice, Icons.Default.AutoAwesome, "nav_ai"),
            TopLevelNavItem(AppRoutes.VAULT_HUB, strings.navVault, Icons.Default.Security, "nav_vault")
        )
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val inAppUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val updateManager = viewModel.container.updateCoordinator.appUpdateManager
        val installListener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                viewModel.setUpdateDownloadedReady(true)
            }
        }
        runCatching { updateManager.registerListener(installListener) }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
                updateManager.appUpdateInfo.addOnSuccessListener { info ->
                    if (info.installStatus() == InstallStatus.DOWNLOADED) {
                        viewModel.setUpdateDownloadedReady(true)
                    } else if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                        scope.launch {
                            viewModel.container.updateCoordinator.tryLaunchPlayInAppUpdate(
                                launcher = inAppUpdateLauncher,
                                preferImmediateIfHighPriority = true
                            )
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { updateManager.unregisterListener(installListener) }
        }
    }

    val handleTriggerUpdate: () -> Unit = {
        val updateCoordinator = viewModel.container.updateCoordinator
        if (viewModel.updateDownloadedReady.value) {
            runCatching { updateCoordinator.appUpdateManager.completeUpdate() }
        } else {
            scope.launch {
                val launchedPlayFlow = updateCoordinator.tryLaunchPlayInAppUpdate(inAppUpdateLauncher)
                if (!launchedPlayFlow) {
                    updateCoordinator.openStoreListing(context, config.updateStoreUrl)
                }
            }
        }
    }

    var userRequestedWelcome by remember { mutableStateOf(false) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.WELCOME

    LaunchedEffect(config.onboardingCompleted, pendingRoute) {
        if (pendingRoute == null && config.onboardingCompleted && currentRoute == AppRoutes.WELCOME && !userRequestedWelcome) {
            navController.navigate(AppRoutes.HOME) {
                popUpTo(AppRoutes.WELCOME) { inclusive = true }
            }
        }
    }

    LaunchedEffect(pendingRoute) {
        val target = pendingRoute?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        navController.navigate(target) {
            launchSingleTop = true
        }
        onConsumePendingRoute()
    }

    val navigateTo: (String) -> Unit = { route ->
        if (route == AppRoutes.WELCOME) {
            userRequestedWelcome = true
        }
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val navigateTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showTopLevelChrome = currentRoute in setOf(
        AppRoutes.HOME,
        AppRoutes.CUSTOMIZE_HUB,
        AppRoutes.AI_HUB,
        AppRoutes.VAULT_HUB
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = if (showTopLevelChrome) WindowInsets.safeDrawing else WindowInsets(0),
            bottomBar = {
                if (showTopLevelChrome && !useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        topLevelItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentRoute == item.route,
                                onClick = { navigateTopTab(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelChrome && useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        topLevelItems.forEach { item ->
                            NavigationRailItem(
                                selected = currentRoute == item.route,
                                onClick = { navigateTopTab(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.WELCOME
                    ) {
                        composable(AppRoutes.WELCOME) {
                            WelcomeOnboardingScreen(
                                selectedAppLanguage = config.appLanguage,
                                imeStatus = imeStatus,
                                onSelectAppLanguage = { lang ->
                                    viewModel.updateConfig {
                                        it.copy(
                                            appLanguage = lang,
                                            activeLanguage = lang.defaultInputMode
                                        )
                                    }
                                },
                                onRefreshStatus = { viewModel.refreshImeStatus() },
                                onFinishOnboarding = {
                                    userRequestedWelcome = false
                                    viewModel.updateConfig { it.copy(onboardingCompleted = true) }
                                    navController.navigate(AppRoutes.HOME) {
                                        popUpTo(AppRoutes.WELCOME) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(AppRoutes.HOME) {
                            HomeDashboardScreen(
                                viewModel = viewModel,
                                config = config,
                                imeStatus = imeStatus,
                                onNavigate = navigateTo,
                                onTriggerUpdate = handleTriggerUpdate
                            )
                        }
                        composable(AppRoutes.CUSTOMIZE_HUB) {
                            CustomizationHubScreen(
                                config = config,
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.CUSTOMIZATION_STUDIO) {
                            CustomizationStudioScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() },
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.THEME_MANAGER) {
                            ThemeManagerScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() },
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.FONT_MANAGER) {
                            FontManagerScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() },
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.LANGUAGE_NEPALI) {
                            LanguageNepaliSettingsScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoutes.ACCESSIBILITY_EMOJI) {
                            AccessibilityEmojiScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoutes.AI_HUB) {
                            AiVoiceHubScreen(
                                config = config,
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.AI_ASSISTANT) {
                            AiAssistantScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() },
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.AI_PROVIDERS) {
                            AiProvidersScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoutes.VOICE_SETTINGS) {
                            VoiceSettingsScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoutes.DICTIONARY) {
                            DictionaryScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() },
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.VAULT_HUB) {
                            VaultPrivacyHubScreen(
                                config = config,
                                clipsCount = clips.size,
                                snippetsCount = snippets.size,
                                onNavigate = navigateTo
                            )
                        }
                        composable(AppRoutes.CLIPBOARD_MANAGER) {
                            ClipboardManagerScreen(
                                viewModel = viewModel,
                                config = config,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoutes.PRIVACY_DASHBOARD) {
                            PrivacyDashboardScreen(
                                viewModel = viewModel,
                                config = config,
                                imeStatus = imeStatus,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoutes.BACKUP_ABOUT) {
                            BackupAboutScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onTriggerUpdate = handleTriggerUpdate
                            )
                        }
                    }
                }
            }
        }
    }
}
