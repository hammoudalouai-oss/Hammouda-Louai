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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.foundation.shape.RoundedCornerShape
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveBottomDock
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveTopStatusBar
import com.hammoudalouai.coolraybattle.ui.components.FlymeAutoHeadUnitViewport
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassBackdrop
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.StartupBrandReveal
import com.hammoudalouai.coolraybattle.ui.components.liquidBackdropBlur
import com.hammoudalouai.coolraybattle.ui.screens.AppsDrawerScreen
import com.hammoudalouai.coolraybattle.ui.screens.BattleAiScreen
import com.hammoudalouai.coolraybattle.ui.screens.CapabilitiesScreen
import com.hammoudalouai.coolraybattle.ui.screens.DriveScreen
import com.hammoudalouai.coolraybattle.ui.screens.HomeScreen
import com.hammoudalouai.coolraybattle.ui.screens.HubScreen
import com.hammoudalouai.coolraybattle.ui.screens.QuickPanelSheet
import com.hammoudalouai.coolraybattle.ui.screens.ShowroomScreen
import com.hammoudalouai.coolraybattle.ui.screens.SystemSettingsScreen
import com.hammoudalouai.coolraybattle.ui.theme.AppTheme
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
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
    val accentPreset by viewModel.activeAccentPreset.collectAsStateWithLifecycle()
    val operatingMode by viewModel.operatingMode.collectAsStateWithLifecycle()
    val demoScenario by viewModel.demoScenario.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val deviceTelemetry by viewModel.deviceTelemetry.collectAsStateWithLifecycle()
    val vehicleTelemetry by viewModel.activeVehicleTelemetry.collectAsStateWithLifecycle()
    val visualPreviewPose by viewModel.visualPreviewPose.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val moduleStates by viewModel.moduleStates.collectAsStateWithLifecycle()
    val selectedCamera by viewModel.selectedCamera.collectAsStateWithLifecycle()
    val showroomAutoOrbit by viewModel.showroomAutoOrbit.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLauncherAliasEnabled by viewModel.isLauncherAliasEnabled.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val aiModelConfigs by viewModel.aiModelConfigs.collectAsStateWithLifecycle()
    val aiMode by viewModel.aiMode.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAiStreaming by viewModel.isAiStreaming.collectAsStateWithLifecycle()
    val lastVoiceReplyText by viewModel.lastVoiceReplyText.collectAsStateWithLifecycle()
    val verifiedRecords by viewModel.verifiedMaintenanceRecords.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedConfigJson.collectAsStateWithLifecycle()
    val importedGlbPayload by viewModel.importedGlbPayload.collectAsStateWithLifecycle()
    val assetPackState by viewModel.assetPackState.collectAsStateWithLifecycle()

    var showStartupReveal by rememberSaveable { mutableStateOf(true) }
    var showQuickPanel by remember { mutableStateOf(false) }
    var simulateFlymeHu by rememberSaveable { mutableStateOf(true) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }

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

    AppTheme(accentPreset = accentPreset) {
        FlymeAutoHeadUnitViewport(
            simulateFlymeHu = simulateFlymeHu,
            onToggleSimulateHu = { simulateFlymeHu = !simulateFlymeHu }
        ) {
            LiquidGlassBackdrop(
                modifier = Modifier.fillMaxSize()
            ) {
                val isFullBleedHome = currentRoute == ROUTE_HOME
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidBackdropBlur(
                            blurred = showQuickPanel || showStartupReveal,
                            radius = MaterialTheme.liquidGlass.modalBackdropBlurRadius
                        ),
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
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
                                applySystemInsets = !simulateFlymeHu,
                                transparentOverlay = false
                            )
                        }
                    },
                    bottomBar = {
                        if (!isFullBleedHome) {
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
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isFullBleedHome) Modifier else Modifier.padding(innerPadding))
                ) {
                    composable(ROUTE_HOME) {
                        SafeModuleHost(
                            moduleId = "home_launcher",
                            moduleTitle = "Home Command Center",
                            faultMessage = viewModel.getFaultMessage("home_launcher"),
                            fallbackDescription = "Fallback cockpit recovery active.",
                            onResetFault = { viewModel.recoverModuleFault("home_launcher") }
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
                                verifiedRecordsCount = verifiedRecords.size,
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
                                onResetCamera = { viewModel.selectCameraPreset(CameraPreset.THREE_QUARTER) },
                                onToggleDemoMode = viewModel::setDemoMode,
                                onToggleHotspotTarget = viewModel::toggleDoorOrLight,
                                onDoubleTapHotspotTarget = viewModel::doubleTapControl,
                                onMediaPrev = viewModel::mediaPrevious,
                                onMediaPlayPause = viewModel::mediaPlayPause,
                                onMediaNext = viewModel::mediaNext,
                                onRefreshWeather = viewModel::refreshWeather,
                                onNavigateMaps = viewModel::navigateToDestination,
                                onSearchPoi = viewModel::searchMapPoi
                            )
                        }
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
                                importedGlbPayload = importedGlbPayload
                            )
                        }
                    }

                    composable(ROUTE_DRIVE) {
                        DriveScreen(
                            operatingMode = operatingMode,
                            preferences = preferences,
                            deviceTelemetry = deviceTelemetry,
                            vehicleTelemetry = vehicleTelemetry,
                            mediaState = mediaState,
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

                    composable(ROUTE_HUB) {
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
                            onOpenAi = { navigateTopLevel(ROUTE_AI) }
                        )
                    }

                    composable(ROUTE_AI) {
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
                                onSelectMode = viewModel::selectAiMode,
                                onSendMessage = viewModel::sendAiMessage,
                                onClearChat = viewModel::clearChatHistory,
                                onConsumeVoiceReply = viewModel::consumeVoiceReplyText
                            )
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
                                    onLaunchApp = viewModel::launchInstalledApp,
                                    onRefreshApps = viewModel::reloadInstalledApps,
                                    onOpenNativeSettings = viewModel::openNativeAndroidSettings
                                )
                            }
                        }
                    }

                    composable(ROUTE_CAPABILITIES) {
                        CapabilitiesScreen(
                            operatingMode = operatingMode,
                            deviceTelemetry = deviceTelemetry,
                            capabilities = capabilities,
                            moduleStates = moduleStates,
                            onToggleDemoMode = viewModel::setDemoMode,
                            onRefreshAudit = viewModel::refreshDeviceAndCapabilities,
                            onSimulateModuleFault = viewModel::simulateModuleFaultForTest,
                            onRecoverModuleFault = viewModel::recoverModuleFault
                        )
                    }

                    composable(ROUTE_SYSTEM) {
                        SystemSettingsScreen(
                            isLauncherAliasEnabled = isLauncherAliasEnabled,
                            aiModelConfigs = aiModelConfigs,
                            verifiedRecords = verifiedRecords,
                            auditLogs = auditLogs,
                            exportedConfigJson = exportedJson,
                            onToggleLauncherAlias = viewModel::setDefaultLauncherModeEnabled,
                            onOpenHomeChooser = viewModel::openAndroidHomeChooser,
                            onOpenNativeSettings = viewModel::openNativeAndroidSettings,
                            onAddVerifiedRecord = viewModel::addVerifiedMaintenanceRecord,
                            onDeleteVerifiedRecord = viewModel::deleteVerifiedMaintenanceRecord,
                            onUpdateAiModelOverride = viewModel::updateAiModelOverride,
                            onResetAiModelOverrides = viewModel::resetAiModelOverrides,
                            onGenerateExportPreview = viewModel::generateExportConfigurationPreview,
                            onDismissExportPreview = viewModel::dismissExportPreview
                        )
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
                        applySystemInsets = !simulateFlymeHu,
                        transparentOverlay = true,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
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

                if (showQuickPanel) {
                    QuickPanelSheet(
                        operatingMode = operatingMode,
                        preferences = preferences,
                        accentPreset = accentPreset,
                        isLauncherAliasEnabled = isLauncherAliasEnabled,
                        simulateFlymeHu = simulateFlymeHu,
                        onDismiss = { showQuickPanel = false },
                        onToggleDemoMode = viewModel::setDemoMode,
                        onToggleSimulateFlymeHu = { simulateFlymeHu = it },
                        onSelectProfile = viewModel::selectProfile,
                        onSetShowroomLighting = viewModel::setShowroomLighting,
                        onToggleLauncherAlias = viewModel::setDefaultLauncherModeEnabled,
                        onOpenCapabilities = { navigateTopLevel(ROUTE_CAPABILITIES) },
                        onOpenSystemSettings = { navigateTopLevel(ROUTE_SYSTEM) },
                        onOpenNativeSettings = viewModel::openNativeAndroidSettings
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
