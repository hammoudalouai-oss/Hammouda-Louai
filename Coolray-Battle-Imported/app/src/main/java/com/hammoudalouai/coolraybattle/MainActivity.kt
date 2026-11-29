package com.hammoudalouai.coolraybattle

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hammoudalouai.coolraybattle.core.ai.configureAppCheck
import com.hammoudalouai.coolraybattle.core.registry.SafeModuleHost
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.VehicleRenderer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveBottomDock
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveNavigationRail
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveTopStatusBar
import com.hammoudalouai.coolraybattle.ui.components.FlymeAutoHeadUnitViewport
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassBackdrop
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.StartupBrandReveal
import com.hammoudalouai.coolraybattle.ui.components.liquidBackdropBlur
import com.hammoudalouai.coolraybattle.ui.screens.AppsDrawerScreen
import com.hammoudalouai.coolraybattle.ui.screens.AutomationsScreen
import com.hammoudalouai.coolraybattle.ui.screens.BattleAiScreen
import com.hammoudalouai.coolraybattle.ui.screens.BattleVisionScreen
import com.hammoudalouai.coolraybattle.ui.screens.CapabilitiesScreen
import com.hammoudalouai.coolraybattle.ui.screens.CustomizationStudioScreen
import com.hammoudalouai.coolraybattle.ui.screens.DriveScreen
import com.hammoudalouai.coolraybattle.ui.screens.HomeScreen
import com.hammoudalouai.coolraybattle.ui.screens.HubScreen
import com.hammoudalouai.coolraybattle.ui.screens.QuickPanelSheet
import com.hammoudalouai.coolraybattle.ui.screens.ShowroomScreen
import com.hammoudalouai.coolraybattle.ui.screens.SystemSettingsScreen
import com.hammoudalouai.coolraybattle.ui.theme.AppTheme
import com.hammoudalouai.coolraybattle.ui.theme.NavigationChromeStyle
import com.hammoudalouai.coolraybattle.ui.theme.liquidGlass
import com.hammoudalouai.coolraybattle.ui.viewmodel.CoolrayBattleViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_SHOWROOM = "showroom"
private const val ROUTE_DRIVE = "drive"
private const val ROUTE_HUB = "hub"
private const val ROUTE_AI = "ai"
private const val ROUTE_CAPABILITIES = "capabilities"
private const val ROUTE_SYSTEM = "system"
private const val ROUTE_APPS = "apps"
private const val ROUTE_VISION = "vision"
private const val ROUTE_AUTOMATIONS = "automations"
private const val ROUTE_STUDIO = "studio"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // MUST initialize Firebase App Check before any Firebase / ViewModel calls
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        window.decorView.post {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        setContent {
            CoolrayBattleApp()
        }
    }
}

@Composable
fun CoolrayBattleApp(
    viewModel: CoolrayBattleViewModel = viewModel()
) {
    val isStartupReady by viewModel.isStartupReady.collectAsStateWithLifecycle()
    val accentPreset by viewModel.activeAccentPreset.collectAsStateWithLifecycle()
    val uiCustomization by viewModel.uiCustomization.collectAsStateWithLifecycle()
    val operatingMode by viewModel.operatingMode.collectAsStateWithLifecycle()
    val demoScenario by viewModel.demoScenario.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val deviceTelemetry by viewModel.deviceTelemetry.collectAsStateWithLifecycle()
    val vehicleTelemetry by viewModel.activeVehicleTelemetry.collectAsStateWithLifecycle()
    val visualPreviewPose by viewModel.visualPreviewPose.collectAsStateWithLifecycle()
    val selectedCamera by viewModel.selectedCamera.collectAsStateWithLifecycle()
    val showroomAutoOrbit by viewModel.showroomAutoOrbit.collectAsStateWithLifecycle()
    val customPaintHex by viewModel.customPaintHex.collectAsStateWithLifecycle()
    val customPaintName by viewModel.customPaintName.collectAsStateWithLifecycle()
    val isLauncherAliasEnabled by viewModel.isLauncherAliasEnabled.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val verifiedRecordsCount by viewModel.verifiedRecordsCount.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val importedGlbPayload by viewModel.importedGlbPayload.collectAsStateWithLifecycle()
    val assetPackState by viewModel.assetPackState.collectAsStateWithLifecycle()
    val mediaBridgeState by viewModel.mediaBridgeState.collectAsStateWithLifecycle()
    val aiActionRouteRequest by viewModel.aiActionRouteRequest.collectAsStateWithLifecycle()
    val isPinConfigured by viewModel.isSecurityPinConfigured.collectAsStateWithLifecycle()
    val isCloudAllowed by viewModel.cloudPrivacyAllowed.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val activeTripState by viewModel.activeTripState.collectAsStateWithLifecycle()
    val activeAutomationAlert by viewModel.activeAutomationAlert.collectAsStateWithLifecycle()
    val pendingAiConfirmation by viewModel.pendingAiConfirmation.collectAsStateWithLifecycle()

    var showStartupReveal by rememberSaveable { mutableStateOf(true) }
    var showQuickPanel by remember { mutableStateOf(false) }
    val simulateFlymeHu = preferences.simulateFlymeHu

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val sharedVehicleRenderer = remember { VehicleRenderer() }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            sharedVehicleRenderer.destroy()
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissStatusBanner()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateSecondary(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    LaunchedEffect(aiActionRouteRequest) {
        val target = aiActionRouteRequest
        if (!target.isNullOrBlank()) {
            viewModel.consumeAiRouteRequest()
            when (target) {
                ROUTE_HOME, ROUTE_SHOWROOM, ROUTE_DRIVE, ROUTE_HUB, ROUTE_AI, ROUTE_CAPABILITIES, ROUTE_SYSTEM ->
                    navigateTopLevel(target)
                else -> navigateSecondary(target)
            }
        }
    }

    androidx.activity.compose.BackHandler(enabled = showQuickPanel) {
        showQuickPanel = false
    }

    val customAccentOverride = remember(preferences.customAccentHex, preferences.colorOverrideLocked) {
        if (preferences.colorOverrideLocked) {
            preferences.customAccentHex?.let { androidx.compose.ui.graphics.Color(it) }
        } else {
            null
        }
    }

    val hostView = LocalView.current
    val useLightSystemBars = uiCustomization.visualTheme.isLightTheme && currentRoute != ROUTE_HOME
    SideEffect {
        val window = (hostView.context as? android.app.Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, hostView).apply {
                isAppearanceLightStatusBars = useLightSystemBars
                isAppearanceLightNavigationBars = useLightSystemBars
            }
        }
    }

    AppTheme(
        accentPreset = accentPreset,
        customAccentOverride = customAccentOverride,
        hapticsEnabled = preferences.hapticsEnabled,
        customization = uiCustomization
    ) {
        FlymeAutoHeadUnitViewport(
            simulateFlymeHu = simulateFlymeHu,
            onToggleSimulateHu = { viewModel.setSimulateFlymeHu(!simulateFlymeHu) }
        ) {
            LiquidGlassBackdrop(
                modifier = Modifier.fillMaxSize()
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useSideRail = maxWidth >= 780.dp &&
                        uiCustomization.navigationStyle == NavigationChromeStyle.ADAPTIVE_RAIL
                    val isFullBleedHome = currentRoute == ROUTE_HOME

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useSideRail) {
                            AutomotiveNavigationRail(
                                currentRoute = currentRoute,
                                onNavigate = { route -> navigateTopLevel(route) },
                                onOpenStudio = { navigateSecondary(ROUTE_STUDIO) },
                                onOpenQuickPanel = { showQuickPanel = true }
                            )
                        }

                        Scaffold(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .liquidBackdropBlur(
                                    blurred = showQuickPanel || showStartupReveal,
                                    radius = MaterialTheme.liquidGlass.modalBackdropBlurRadius
                                ),
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            contentWindowInsets = if (simulateFlymeHu) WindowInsets(0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            topBar = {
                                if (!isFullBleedHome) {
                                    AutomotiveTopStatusBar(
                                        operatingMode = operatingMode,
                                        deviceTelemetry = deviceTelemetry,
                                        vehicleTelemetry = vehicleTelemetry,
                                        onOpenCapabilities = { navigateTopLevel(ROUTE_CAPABILITIES) },
                                        onOpenQuickPanel = { showQuickPanel = true },
                                        onSearchApps = { navigateSecondary(ROUTE_APPS) },
                                        onOpenStudio = { navigateSecondary(ROUTE_STUDIO) },
                                        applySystemInsets = !simulateFlymeHu,
                                        transparentOverlay = false
                                    )
                                }
                            },
                            bottomBar = {
                                if (!isFullBleedHome && !useSideRail) {
                                    AutomotiveBottomDock(
                                        currentRoute = currentRoute,
                                        operatingMode = operatingMode,
                                        onNavigate = { route -> navigateTopLevel(route) },
                                        onOpenQuickPanel = { showQuickPanel = true },
                                        onVolumeAdjust = { raise -> viewModel.mediaAdjustVolume(raise) },
                                        applySystemInsets = !simulateFlymeHu,
                                        transparentOverlay = false
                                    )
                                }
                            }
                        ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize()) {
                // Wait for DataStore + persisted GLB hydration before mounting the 3D Home stage
                // so cold start never creates and destroys a throwaway WebView before Filament.
                if (isStartupReady) {
                // Persistent Home 3D Launcher Layer: kept resident for the entire Activity lifetime
                // so navigating to App Drawer, Battle AI, Settings, etc. never destroys or reloads the 3D scene.
                SafeModuleHost(
                    moduleId = "home_launcher",
                    moduleTitle = "Home Command Center",
                    faultMessage = viewModel.getFaultMessage("home_launcher"),
                    fallbackDescription = "Fallback cockpit recovery active.",
                    onResetFault = { viewModel.recoverModuleFault("home_launcher") },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (isFullBleedHome) 1f else 0f }
                        .focusProperties { canFocus = isFullBleedHome }
                        .then(
                            if (isFullBleedHome) Modifier
                            else Modifier.clearAndSetSemantics {}
                        )
                ) {
                    HomeScreen(
                        operatingMode = operatingMode,
                        preferences = preferences,
                        accentPreset = accentPreset,
                        deviceTelemetry = deviceTelemetry,
                        vehicleTelemetry = vehicleTelemetry,
                        visualPreviewPose = visualPreviewPose,
                        selectedCamera = selectedCamera,
                        mediaState = mediaState,
                        weatherState = weatherState,
                        verifiedRecordsCount = verifiedRecordsCount,
                        assetPackManager = viewModel.assetPackManager,
                        assetPackState = assetPackState,
                        onSelectCamera = viewModel::selectCameraPreset,
                        onImportSingleGlb = viewModel::inspectAndImportGlb,
                        onImportAssetPackUris = viewModel::importAssetPackUris,
                        onOpenQuickPanel = { showQuickPanel = true },
                        onNavigateShowroom = { navigateTopLevel(ROUTE_SHOWROOM) },
                        onNavigateDrive = { navigateTopLevel(ROUTE_DRIVE) },
                        onNavigateHub = { navigateTopLevel(ROUTE_HUB) },
                        onNavigateCapabilities = { navigateTopLevel(ROUTE_CAPABILITIES) },
                        onNavigateCare = { navigateTopLevel(ROUTE_SYSTEM) },
                        onNavigateAi = { navigateTopLevel(ROUTE_AI) },
                        onNavigateApps = { navigateSecondary(ROUTE_APPS) },
                        onNavigateVision = { navigateSecondary(ROUTE_VISION) },
                        onNavigateStudio = { navigateSecondary(ROUTE_STUDIO) },
                        onResetCamera = { viewModel.selectCameraPreset(CameraPreset.THREE_QUARTER) },
                        onToggleDemoMode = viewModel::setDemoMode,
                        onToggleHotspotTarget = viewModel::toggleDoorOrLight,
                        onDoubleTapHotspotTarget = viewModel::doubleTapControl,
                        onMediaPrev = viewModel::mediaPrevious,
                        onMediaPlayPause = viewModel::mediaPlayPause,
                        onMediaNext = viewModel::mediaNext,
                        onRefreshWeather = viewModel::refreshWeather,
                        onNavigateMaps = viewModel::navigateToDestination,
                        onSearchPoi = viewModel::searchMapPoi,
                        onSetHomeLayoutStyle = viewModel::setHomeLayoutStyle,
                        onSetCockpitPersonality = viewModel::setCockpitPersonality,
                        installedApps = installedApps,
                        onLaunchApp = viewModel::launchInstalledApp,
                        onSetControlTargetValue = viewModel::setControlTargetValue,
                        onSetHomeWidgetOrder = viewModel::setHomeWidgetOrder,
                        onSetHomeWidgetHidden = viewModel::setHomeWidgetHidden,
                        isHomeVisible = isFullBleedHome,
                        importedGlbPayload = importedGlbPayload,
                        customPaintHex = customPaintHex,
                        sharedRenderer = sharedVehicleRenderer
                    )
                }

                }

                val enterDur = uiCustomization.motionDuration(150)
                val exitDur = uiCustomization.motionDuration(90)
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    enterTransition = { fadeIn(animationSpec = tween(enterDur)) },
                    exitTransition = { fadeOut(animationSpec = tween(exitDur)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(enterDur)) },
                    popExitTransition = { fadeOut(animationSpec = tween(exitDur)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isFullBleedHome) {
                                Modifier
                            } else {
                                Modifier
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.86f))
                                    .padding(innerPadding)
                            }
                        )
                ) {
                    composable(ROUTE_HOME) {
                        // Base layer HomeScreen remains permanently composed and visible when currentRoute == ROUTE_HOME.
                    }

                    composable(ROUTE_SHOWROOM) {
                        SafeModuleHost(
                            moduleId = "digital_garage_3d",
                            moduleTitle = "3D Vehicle Showroom",
                            faultMessage = viewModel.getFaultMessage("digital_garage_3d"),
                            fallbackDescription = "Sculpted 3D Showroom recovery active.",
                            onResetFault = { viewModel.recoverModuleFault("digital_garage_3d") }
                        ) {
                            ShowroomScreen(
                                operatingMode = operatingMode,
                                demoScenario = demoScenario,
                                preferences = preferences,
                                accentPreset = accentPreset,
                                autoOrbit = showroomAutoOrbit,
                                vehicleTelemetry = vehicleTelemetry,
                                visualPreviewPose = visualPreviewPose,
                                selectedCamera = selectedCamera,
                                assetPackManager = viewModel.assetPackManager,
                                assetPackState = assetPackState,
                                onSelectCamera = viewModel::selectCameraPreset,
                                onToggleAutoOrbit = viewModel::toggleShowroomAutoOrbit,
                                onSelectProfile = viewModel::selectProfile,
                                onSetLodTier = viewModel::setLodTier,
                                onSetShowroomLighting = viewModel::setShowroomLighting,
                                onImportSingleGlb = viewModel::inspectAndImportGlb,
                                onImportAssetPackUris = viewModel::importAssetPackUris,
                                onClearAssetPack = viewModel::clearAssetPack,
                                onSetDemoScenario = viewModel::setDemoScenario,
                                onStartHold = viewModel::startControlHold,
                                onStopHold = viewModel::stopControlHold,
                                onDoubleTap = viewModel::doubleTapControl,
                                onToggleDoorOrLight = viewModel::toggleDoorOrLight,
                                onApplyCabinPreset = viewModel::applyCabinPreset,
                                onSetControlTargetValue = viewModel::setControlTargetValue,
                                onSelectWheelFinish = viewModel::setWheelFinishId,
                                importedGlbPayload = importedGlbPayload,
                                customPaintHex = customPaintHex,
                                customPaintName = customPaintName,
                                onSetCustomPaint = viewModel::setCustomPaint,
                                sharedRenderer = sharedVehicleRenderer
                            )
                        }
                    }

                    composable(ROUTE_DRIVE) {
                        SafeModuleHost(
                            moduleId = "battle_drive",
                            moduleTitle = "Battle Drive Cockpit",
                            faultMessage = viewModel.getFaultMessage("battle_drive"),
                            fallbackDescription = "Navigation & audio shortcuts remain operational.",
                            onResetFault = { viewModel.recoverModuleFault("battle_drive") }
                        ) {
                            DriveScreen(
                                operatingMode = operatingMode,
                                preferences = preferences,
                                deviceTelemetry = deviceTelemetry,
                                vehicleTelemetry = vehicleTelemetry,
                                mediaState = mediaState,
                                weatherState = weatherState,
                                activeTripState = activeTripState,
                                onSelectDriveLayout = viewModel::setDriveCockpitLayout,
                                onStartTrip = viewModel::startTripRecorder,
                                onStopAndSaveTrip = viewModel::stopAndSaveTripRecorder,
                                onLaunchNavigation = viewModel::navigateToDestination,
                                onSearchPoi = viewModel::searchMapPoi,
                                onOpenGoogleMaps = viewModel::openGoogleMaps,
                                onSaveNavShortcuts = viewModel::saveNavShortcuts,
                                onMediaPrev = viewModel::mediaPrevious,
                                onMediaPlayPause = viewModel::mediaPlayPause,
                                onMediaNext = viewModel::mediaNext,
                                onMediaVolUp = { viewModel.mediaAdjustVolume(true) },
                                onMediaVolDown = { viewModel.mediaAdjustVolume(false) }
                            )
                        }
                    }

                    composable(ROUTE_HUB) {
                        SafeModuleHost(
                            moduleId = "battle_hub",
                            moduleTitle = "Command Hub",
                            faultMessage = viewModel.getFaultMessage("battle_hub"),
                            fallbackDescription = "Installed Apps Drawer remains accessible.",
                            onResetFault = { viewModel.recoverModuleFault("battle_hub") }
                        ) {
                            HubScreen(
                                operatingMode = operatingMode,
                                preferences = preferences,
                                installedApps = installedApps,
                                mediaState = mediaState,
                                deviceTelemetry = deviceTelemetry,
                                vehicleTelemetry = vehicleTelemetry,
                                onTogglePanelVisibility = viewModel::toggleHubPanelVisibility,
                                onMovePanel = viewModel::moveHubPanel,
                                onLaunchApp = viewModel::launchInstalledApp,
                                onOpenFullAppDrawer = { navigateSecondary(ROUTE_APPS) },
                                onNavigateMaps = viewModel::navigateToDestination,
                                onMediaPrev = viewModel::mediaPrevious,
                                onMediaPlayPause = viewModel::mediaPlayPause,
                                onMediaNext = viewModel::mediaNext,
                                onOpenCapabilities = { navigateTopLevel(ROUTE_CAPABILITIES) },
                                onOpenAi = { navigateTopLevel(ROUTE_AI) },
                                onOpenVision = { navigateSecondary(ROUTE_VISION) },
                                onOpenAutomations = { navigateSecondary(ROUTE_AUTOMATIONS) },
                                onOpenStudio = { navigateSecondary(ROUTE_STUDIO) }
                            )
                        }
                    }

                    composable(ROUTE_AI) {
                        val aiMode by viewModel.aiMode.collectAsStateWithLifecycle()
                        val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
                        val isAiStreaming by viewModel.isAiStreaming.collectAsStateWithLifecycle()
                        val lastVoiceReplyText by viewModel.lastVoiceReplyText.collectAsStateWithLifecycle()
                        SafeModuleHost(
                            moduleId = "ai_co_pilot",
                            moduleTitle = "Battle AI Co-Pilot",
                            faultMessage = viewModel.getFaultMessage("ai_co_pilot"),
                            fallbackDescription = "Offline cockpit mode remains operational.",
                            onResetFault = { viewModel.recoverModuleFault("ai_co_pilot") }
                        ) {
                            BattleAiScreen(
                                aiMode = aiMode,
                                messages = chatMessages,
                                isStreaming = isAiStreaming,
                                lastVoiceReplyText = lastVoiceReplyText,
                                voiceRate = preferences.voiceSpeechRate,
                                voicePitch = preferences.voicePitch,
                                drivingSafeBrevity = preferences.drivingSafeBrevity,
                                voiceLocaleTag = preferences.voiceLocaleTag,
                                initialTtsMuted = preferences.ttsMuted,
                                pendingConfirmation = pendingAiConfirmation,
                                onConfirmPendingAction = viewModel::confirmPendingAiAction,
                                onDismissPendingAction = viewModel::dismissPendingAiAction,
                                onSaveAiUiPrefs = viewModel::setAiVoicePreferences,
                                onUpdateVoiceTuning = viewModel::setVoiceTuning,
                                onSelectMode = viewModel::selectAiMode,
                                onSendMessage = viewModel::sendAiMessage,
                                onClearChat = viewModel::clearChatHistory,
                                onConsumeVoiceReply = viewModel::consumeVoiceReplyText
                            )
                        }
                    }

                    composable(ROUTE_VISION) {
                        val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
                        SecondaryWorkspaceContainer(
                            title = "BATTLE VISION • SENSE • PARK",
                            onBack = { navController.popBackStack() }
                        ) {
                            SafeModuleHost(
                                moduleId = "battle_vision_park",
                                moduleTitle = "Battle Vision & Park",
                                faultMessage = viewModel.getFaultMessage("battle_vision_park"),
                                fallbackDescription = "Factory ADAS and reverse cameras remain untouched.",
                                onResetFault = { viewModel.recoverModuleFault("battle_vision_park") }
                            ) {
                                BattleVisionScreen(
                                    operatingMode = operatingMode,
                                    capabilities = capabilities,
                                    vehicleTelemetry = vehicleTelemetry,
                                    onToggleDemoMode = viewModel::setDemoMode,
                                    onOpenCapabilities = { navigateTopLevel(ROUTE_CAPABILITIES) }
                                )
                            }
                        }
                    }

                    composable(ROUTE_AUTOMATIONS) {
                        val automationRules by viewModel.automationRules.collectAsStateWithLifecycle()
                        val automationLogs by viewModel.automationLogs.collectAsStateWithLifecycle()
                        SecondaryWorkspaceContainer(
                            title = "BATTLE AUTOMATIONS",
                            onBack = { navController.popBackStack() }
                        ) {
                            SafeModuleHost(
                                moduleId = "battle_automations",
                                moduleTitle = "Battle Automations",
                                faultMessage = viewModel.getFaultMessage("battle_automations"),
                                fallbackDescription = "Manual cockpit controls remain operational.",
                                onResetFault = { viewModel.recoverModuleFault("battle_automations") }
                            ) {
                                AutomationsScreen(
                                    rules = automationRules,
                                    logs = automationLogs,
                                    onRunRule = viewModel::runAutomationRule,
                                    onToggleRuleEnabled = viewModel::toggleAutomationRuleEnabled,
                                    onSaveCustomRule = viewModel::saveCustomAutomationRule,
                                    onDeleteRule = viewModel::deleteAutomationRule,
                                    onClearLogs = viewModel::clearAutomationLogs
                                )
                            }
                        }
                    }

                    composable(ROUTE_APPS) {
                        SecondaryWorkspaceContainer(
                            title = "INSTALLED APPS DRAWER",
                            onBack = { navController.popBackStack() }
                        ) {
                            SafeModuleHost(
                                moduleId = "app_drawer",
                                moduleTitle = "App Drawer",
                                faultMessage = viewModel.getFaultMessage("app_drawer"),
                                fallbackDescription = "Native Android Settings recovery remains accessible.",
                                onResetFault = { viewModel.recoverModuleFault("app_drawer") }
                            ) {
                                AppsDrawerScreen(
                                    apps = installedApps,
                                    drawerColumns = preferences.drawerColumns,
                                    pinnedPackages = preferences.pinnedAppPackages,
                                    recentPackages = preferences.recentAppPackages,
                                    hiddenPackages = preferences.hiddenAppPackages,
                                    onLaunchApp = viewModel::launchInstalledApp,
                                    onRefreshApps = viewModel::reloadInstalledApps,
                                    onTogglePinApp = viewModel::togglePinnedApp,
                                    onToggleHideApp = viewModel::toggleHiddenApp,
                                    onSetDrawerColumns = viewModel::setDrawerColumns
                                )
                            }
                        }
                    }

                    composable(ROUTE_STUDIO) {
                        SecondaryWorkspaceContainer(
                            title = stringResource(R.string.studio_title).uppercase(),
                            onBack = { navController.popBackStack() }
                        ) {
                            CustomizationStudioScreen(
                                preferences = preferences,
                                customization = uiCustomization,
                                onSelectVisualTheme = { viewModel.selectVisualTheme(it) },
                                onUpdateGlass = viewModel::updateLiquidGlassSettings,
                                onSetCustomAccent = viewModel::setCustomAccentOverride,
                                onSetCustomSurface = viewModel::setCustomSurfaceHex,
                                onSetCornerStyle = viewModel::setCornerRadiusStyle,
                                onSetDensityMode = viewModel::setUiDensityMode,
                                onSetFontScale = viewModel::setUiFontScale,
                                onSetNavigationStyle = viewModel::setNavigationStyle,
                                onSetAnimationIntensity = viewModel::setAnimationIntensity,
                                onSetHapticsEnabled = viewModel::setHapticsEnabled,
                                onSetHomeLayoutStyle = viewModel::setHomeLayoutStyle,
                                onSetCockpitPersonality = viewModel::setCockpitPersonality,
                                onSetDriveCockpitLayout = viewModel::setDriveCockpitLayout,
                                onSetHomeWidgetOrder = viewModel::setHomeWidgetOrder,
                                onSetHomeWidgetHidden = viewModel::setHomeWidgetHidden,
                                onSetDrawerColumns = viewModel::setDrawerColumns,
                                onApplyStudioPreset = viewModel::applyStudioDesignPreset,
                                onSaveCustomProfile = viewModel::saveCustomDesignProfile,
                                onResetDefaults = viewModel::resetUiCustomizationDefaults
                            )
                        }
                    }

                    composable(ROUTE_CAPABILITIES) {
                        val obdScannerState by viewModel.obdScannerState.collectAsStateWithLifecycle()
                        val diagnosticScans by viewModel.diagnosticScans.collectAsStateWithLifecycle()
                        val maintenanceReminders by viewModel.maintenanceReminders.collectAsStateWithLifecycle()
                        val tripRecords by viewModel.tripRecords.collectAsStateWithLifecycle()
                        val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
                        val moduleStates by viewModel.moduleStates.collectAsStateWithLifecycle()
                        SafeModuleHost(
                            moduleId = "capability_center",
                            moduleTitle = "Vehicle Intelligence & Scan",
                            faultMessage = viewModel.getFaultMessage("capability_center"),
                            fallbackDescription = "Standalone hardware mode remains active.",
                            onResetFault = { viewModel.recoverModuleFault("capability_center") }
                        ) {
                            CapabilitiesScreen(
                                operatingMode = operatingMode,
                                deviceTelemetry = deviceTelemetry,
                                vehicleTelemetry = vehicleTelemetry,
                                preferences = preferences,
                                obdScannerState = obdScannerState,
                                diagnosticScans = diagnosticScans,
                                maintenanceReminders = maintenanceReminders,
                                tripRecords = tripRecords,
                                activeTripState = activeTripState,
                                capabilities = capabilities,
                                moduleStates = moduleStates,
                                onToggleDemoMode = viewModel::setDemoMode,
                                onRefreshAudit = viewModel::refreshDeviceAndCapabilities,
                                onRefreshObdDevices = viewModel::refreshObdDevices,
                                onConnectObdDevice = viewModel::connectObdDevice,
                                onDisconnectObd = viewModel::disconnectObdDevice,
                                onReadObdDtcs = viewModel::readObdDtcs,
                                onSaveScanSnapshot = viewModel::saveVerifiedScanSnapshot,
                                onLinkScanToCare = viewModel::linkScanToNewCareRecord,
                                onSaveScanAiExplanation = viewModel::saveScanAiExplanation,
                                onDeleteScan = viewModel::deleteDiagnosticScan,
                                onSaveOwnerMetadata = viewModel::saveOwnerVehicleMetadata,
                                onUpsertReminder = viewModel::upsertMaintenanceReminder,
                                onDeleteReminder = viewModel::deleteMaintenanceReminder,
                                onStartTrip = viewModel::startTripRecorder,
                                onStopAndSaveTrip = viewModel::stopAndSaveTripRecorder,
                                onDeleteTrip = viewModel::deleteTripRecord,
                                isPinConfigured = isPinConfigured,
                                onVerifySecurityPin = viewModel::verifySecurityPin,
                                onClearObdDtcs = viewModel::clearObdDtcs,
                                onSimulateModuleFault = viewModel::simulateModuleFaultForTest,
                                onRecoverModuleFault = viewModel::recoverModuleFault
                            )
                        }
                    }

                    composable(ROUTE_SYSTEM) {
                        val profiles by viewModel.profiles.collectAsStateWithLifecycle()
                        val aiModelConfigs by viewModel.aiModelConfigs.collectAsStateWithLifecycle()
                        val verifiedRecords by viewModel.verifiedMaintenanceRecords.collectAsStateWithLifecycle()
                        val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
                        val exportedJson by viewModel.exportedConfigJson.collectAsStateWithLifecycle()
                        val pendingCareDraft by viewModel.pendingCareDraft.collectAsStateWithLifecycle()
                        val battleLinkState by viewModel.battleLinkState.collectAsStateWithLifecycle()
                        SafeModuleHost(
                            moduleId = "battle_care",
                            moduleTitle = "Battle Care & System",
                            faultMessage = viewModel.getFaultMessage("battle_care"),
                            fallbackDescription = "Native Android Settings remains accessible.",
                            onResetFault = { viewModel.recoverModuleFault("battle_care") }
                        ) {
                            SystemSettingsScreen(
                                isLauncherAliasEnabled = isLauncherAliasEnabled,
                                preferences = preferences,
                                profiles = profiles,
                                aiModelConfigs = aiModelConfigs,
                                verifiedRecords = verifiedRecords,
                                auditLogs = auditLogs,
                                exportedConfigJson = exportedJson,
                                pendingCareDraft = pendingCareDraft,
                                battleLinkState = battleLinkState,
                                isPinConfigured = isPinConfigured,
                                isCloudAllowed = isCloudAllowed,
                                onVerifySecurityPin = viewModel::verifySecurityPin,
                                onToggleLauncherAlias = viewModel::setDefaultLauncherModeEnabled,
                                onOpenHomeChooser = viewModel::openAndroidHomeChooser,
                                onOpenNativeSettings = viewModel::openNativeAndroidSettings,
                                onAddVerifiedRecord = viewModel::addVerifiedMaintenanceRecord,
                                onDeleteVerifiedRecord = viewModel::deleteVerifiedMaintenanceRecord,
                                onPrepareCareDraftFromText = viewModel::prepareCareDraftFromNaturalLanguage,
                                onPrepareCareDraftFromReceipt = viewModel::prepareCareDraftFromReceiptPhoto,
                                onDismissPendingCareDraft = viewModel::dismissPendingCareDraft,
                                onSelectProfile = viewModel::selectProfile,
                                onApplySavedProfile = viewModel::applySavedProfile,
                                onDeleteCustomProfile = viewModel::deleteCustomProfile,
                                onSaveCustomDesignProfile = viewModel::saveCustomDesignProfile,
                                onSetShowroomLighting = viewModel::setShowroomLighting,
                                onSelectWheelFinish = viewModel::setWheelFinishId,
                                onSetAmbientSound = viewModel::setAmbientSoundEnvironment,
                                onSetAudioMixing = viewModel::setAudioMixing,
                                onSetHapticsEnabled = viewModel::setHapticsEnabled,
                                onSetReducedMotion = viewModel::setReducedMotion,
                                onSetSimulateFlymeHu = viewModel::setSimulateFlymeHu,
                                onSetDrawerColumns = viewModel::setDrawerColumns,
                                onSetGestureMapping = viewModel::setGestureMapping,
                                onResetGestureMappings = viewModel::resetGestureMappings,
                                onToggleHomeWidget = viewModel::setHomeWidgetHidden,
                                onSetAiMode = viewModel::selectAiMode,
                                onSetAiVoicePreferences = viewModel::setAiVoicePreferences,
                                onOpenAutomations = { navigateSecondary(ROUTE_AUTOMATIONS) },
                                onOpenVehicleIntelligence = { navigateTopLevel(ROUTE_CAPABILITIES) },
                                onConfigureSecurityPin = viewModel::configureSecurityPin,
                                onClearSecurityPin = viewModel::clearSecurityPin,
                                onSetCloudPrivacyAllowed = viewModel::setCloudPrivacyAllowed,
                                onSyncBattleLink = viewModel::syncBattleLinkNow,
                                onSignOutBattleLink = viewModel::signOutBattleLink,
                                onSaveBackupToUri = viewModel::saveBackupToUri,
                                onImportBackupJson = viewModel::importOwnershipBackupJson,
                                onUpdateAiModelOverride = viewModel::updateAiModelOverride,
                                onResetAiModelOverrides = viewModel::resetAiModelOverrides,
                                onGenerateExportPreview = viewModel::generateExportConfigurationPreview,
                                onDismissExportPreview = viewModel::dismissExportPreview,
                                onOpenStudio = { navigateSecondary(ROUTE_STUDIO) }
                            )
                        }
                    }
                }

                if (isFullBleedHome) {
                    AutomotiveTopStatusBar(
                        operatingMode = operatingMode,
                        deviceTelemetry = deviceTelemetry,
                        vehicleTelemetry = vehicleTelemetry,
                        onOpenCapabilities = { navigateTopLevel(ROUTE_CAPABILITIES) },
                        onOpenQuickPanel = { showQuickPanel = true },
                        onSearchApps = { navigateSecondary(ROUTE_APPS) },
                        onOpenStudio = { navigateSecondary(ROUTE_STUDIO) },
                        applySystemInsets = !simulateFlymeHu,
                        transparentOverlay = true,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    if (!useSideRail) {
                        AutomotiveBottomDock(
                            currentRoute = currentRoute,
                            operatingMode = operatingMode,
                            onNavigate = { route -> navigateTopLevel(route) },
                            onOpenQuickPanel = { showQuickPanel = true },
                            onVolumeAdjust = { raise -> viewModel.mediaAdjustVolume(raise) },
                            applySystemInsets = !simulateFlymeHu,
                            transparentOverlay = true,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
            }
            }
            }

                if (showQuickPanel) {
                    QuickPanelSheet(
                        operatingMode = operatingMode,
                        preferences = preferences,
                        accentPreset = accentPreset,
                        isLauncherAliasEnabled = isLauncherAliasEnabled,
                        simulateFlymeHu = simulateFlymeHu,
                        mediaBridgeState = mediaBridgeState,
                        deviceTelemetry = deviceTelemetry,
                        mediaState = mediaState,
                        onDismiss = { showQuickPanel = false },
                        onToggleDemoMode = viewModel::setDemoMode,
                        onToggleSimulateFlymeHu = viewModel::setSimulateFlymeHu,
                        onSelectProfile = viewModel::selectProfile,
                        onSetShowroomLighting = viewModel::setShowroomLighting,
                        onSelectPersonality = viewModel::setCockpitPersonality,
                        onSetHapticsEnabled = viewModel::setHapticsEnabled,
                        onSetMediaVolumePercent = viewModel::setMediaVolumePercent,
                        onToggleMediaMute = viewModel::toggleMediaMute,
                        onSetAmbientSound = viewModel::setAmbientSoundEnvironment,
                        onToggleLauncherAlias = viewModel::setDefaultLauncherModeEnabled,
                        onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                        onOpenShowroom = { navigateTopLevel(ROUTE_SHOWROOM) },
                        onOpenDrive = { navigateTopLevel(ROUTE_DRIVE) },
                        onOpenAi = { navigateTopLevel(ROUTE_AI) },
                        onOpenVision = { navigateSecondary(ROUTE_VISION) },
                        onOpenAutomations = { navigateSecondary(ROUTE_AUTOMATIONS) },
                        onOpenCapabilities = { navigateTopLevel(ROUTE_CAPABILITIES) },
                        onOpenSystemSettings = { navigateTopLevel(ROUTE_SYSTEM) },
                        onOpenNativeSettings = viewModel::openNativeAndroidSettings,
                        onOpenStudio = { navigateSecondary(ROUTE_STUDIO) },
                        onSelectVisualTheme = { viewModel.selectVisualTheme(it) },
                        onSelectGlassLevel = { level ->
                            viewModel.updateLiquidGlassSettings(uiCustomization.glass.copy(usageLevel = level))
                        }
                    )
                }

                activeAutomationAlert?.let { alertMessage ->
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = viewModel::dismissAutomationAlert,
                        title = { Text("COOLRAY BATTLE ALERT") },
                        text = { Text(alertMessage) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = viewModel::dismissAutomationAlert) {
                                Text("OK")
                            }
                        }
                    )
                }

                StartupBrandReveal(
                    visible = showStartupReveal,
                    onDismiss = { showStartupReveal = false }
                )
            }
        }
    }
}

@Composable
private fun SecondaryWorkspaceContainer(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            variant = LiquidGlassVariant.FLOATING_CAPSULE,
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("secondary_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_navigate_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
    }
}
