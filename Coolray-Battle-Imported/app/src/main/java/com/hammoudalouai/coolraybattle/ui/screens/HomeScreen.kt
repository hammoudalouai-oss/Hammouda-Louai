package com.hammoudalouai.coolraybattle.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PanoramaHorizontal
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.cockpit.WeatherSnapshot
import com.hammoudalouai.coolraybattle.core.cockpit.rememberCockpitClockSnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.CockpitPersonality
import com.hammoudalouai.coolraybattle.data.local.HomeLayoutStyle
import com.hammoudalouai.coolraybattle.launcher.InstalledAppInfo
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackState
import com.hammoudalouai.coolraybattle.garage3d.CoolrayPhotorealStudioStage
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomController
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomView
import com.hammoudalouai.coolraybattle.garage3d.FilamentVehicleSurface
import com.hammoudalouai.coolraybattle.garage3d.VehicleProxyVisualState
import com.hammoudalouai.coolraybattle.launcher.GestureConfigEngine
import com.hammoudalouai.coolraybattle.launcher.GestureTargetAction
import com.hammoudalouai.coolraybattle.launcher.LauncherGestureSlot
import com.hammoudalouai.coolraybattle.launcher.launcherSwipeGestures
import com.hammoudalouai.coolraybattle.ui.components.DarkAutomotiveMapCard
import com.hammoudalouai.coolraybattle.ui.components.FullHeightSplitMediaCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import com.hammoudalouai.coolraybattle.vehicle.gateway.VisualPreviewPose
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Flagship COOLRAY BATTLE Widescreen Automotive Tablet Home Experience:
 * 1) Cinematic Stage Mode: full-bleed interactive Coolray Battle studio, editorial clock/date/Theme,
 *    real-time tracked interactive hotspots anchored to the car parts, and frosted bottom widget strip.
 * 2) 3-Pane Split Cockpit Mode: obsidian speed + Coolray Battle + Telemetry left pane,
 *    dark automotive map center pane, and atmospheric media deck right pane.
 */
@Composable
fun HomeScreen(
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    accentPreset: BattleAccentPreset,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    visualPreviewPose: VisualPreviewPose,
    selectedCamera: CameraPreset,
    mediaState: MediaDeckState,
    weatherState: WeatherSnapshot,
    verifiedRecordsCount: Int,
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    onSelectCamera: (CameraPreset) -> Unit,
    onImportSingleGlb: (Uri) -> Unit,
    onImportAssetPackUris: (List<Uri>) -> Unit,
    onOpenQuickPanel: () -> Unit,
    onNavigateShowroom: () -> Unit,
    onNavigateDrive: () -> Unit,
    onNavigateHub: () -> Unit,
    onNavigateCapabilities: () -> Unit,
    onNavigateCare: () -> Unit,
    onNavigateAi: () -> Unit,
    onNavigateApps: () -> Unit = {},
    onNavigateVision: () -> Unit = {},
    onNavigateStudio: () -> Unit = {},
    onResetCamera: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleHotspotTarget: (VehicleControlTarget) -> Unit,
    onDoubleTapHotspotTarget: (VehicleControlTarget) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onRefreshWeather: () -> Unit,
    onNavigateMaps: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    onSetHomeLayoutStyle: (HomeLayoutStyle) -> Unit = {},
    onSetCockpitPersonality: (CockpitPersonality) -> Unit = {},
    installedApps: List<InstalledAppInfo> = emptyList(),
    onLaunchApp: (String) -> Unit = {},
    onSetControlTargetValue: (VehicleControlTarget, Float) -> Unit = { _, _ -> },
    onSetHomeWidgetOrder: (List<String>) -> Unit = {},
    onSetHomeWidgetHidden: (String, Boolean) -> Unit = { _, _ -> },
    isHomeVisible: Boolean = true,
    importedGlbPayload: Pair<String, ByteArray>? = null,
    customPaintHex: Int? = null,
    sharedRenderer: com.hammoudalouai.coolraybattle.garage3d.VehicleRenderer? = null,
    modifier: Modifier = Modifier
) {
    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportAssetPackUris(uris)
        }
    }
    val launchAssetPackPicker: () -> Unit = {
        zipPickerLauncher.launch(
            arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "model/gltf-binary",
                "application/octet-stream",
                "*/*"
            )
        )
    }

    val threeController = remember { CoolrayThreeShowroomController() }

    val clockSnapshot = rememberCockpitClockSnapshot()
    val clock24 = clockSnapshot.clock24
    val weekdayUpper = clockSnapshot.weekdayUpper
    val monthDay = clockSnapshot.monthDay

    val proxyState = remember(
        accentPreset,
        preferences.showroomLighting,
        preferences.lodTier,
        vehicleTelemetry,
        visualPreviewPose,
        customPaintHex
    ) {
        VehicleProxyVisualState(
            accentPreset = accentPreset,
            lighting = preferences.showroomLighting,
            frontLeftWindowOpenPct = vehicleTelemetry?.frontLeftWindowOpenPct ?: visualPreviewPose.frontLeftWindowOpenPct,
            frontRightWindowOpenPct = vehicleTelemetry?.frontRightWindowOpenPct ?: visualPreviewPose.frontRightWindowOpenPct,
            rearLeftWindowOpenPct = vehicleTelemetry?.rearLeftWindowOpenPct ?: visualPreviewPose.rearLeftWindowOpenPct,
            rearRightWindowOpenPct = vehicleTelemetry?.rearRightWindowOpenPct ?: visualPreviewPose.rearRightWindowOpenPct,
            sunroofOpenPct = vehicleTelemetry?.sunroofOpenPct ?: visualPreviewPose.sunroofOpenPct,
            driverDoorOpen = vehicleTelemetry?.driverDoorOpen ?: visualPreviewPose.driverDoorOpen,
            passengerDoorOpen = vehicleTelemetry?.passengerDoorOpen ?: visualPreviewPose.passengerDoorOpen,
            headlightsOn = vehicleTelemetry?.headlightsOn ?: visualPreviewPose.headlightsOn,
            speedKmh = vehicleTelemetry?.speedKmh ?: 0f,
            autoOrbit = false,
            showroomHighDetail = true,
            lodTier = preferences.lodTier,
            rearLeftDoorOpen = vehicleTelemetry?.rearLeftDoorOpen ?: visualPreviewPose.rearLeftDoorOpen,
            rearRightDoorOpen = vehicleTelemetry?.rearRightDoorOpen ?: visualPreviewPose.rearRightDoorOpen,
            tailgateOpen = vehicleTelemetry?.tailgateOpen ?: visualPreviewPose.tailgateOpen,
            taillightsOn = vehicleTelemetry?.taillightsOn ?: visualPreviewPose.taillightsOn,
            lightStripsOn = vehicleTelemetry?.lightStripsOn ?: visualPreviewPose.lightStripsOn,
            customPaintHex = customPaintHex,
            wheelFinishId = preferences.wheelFinishId
        )
    }

    var hotspotFeedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(hotspotFeedback) {
        if (hotspotFeedback != null) {
            delay(2_600L)
            hotspotFeedback = null
        }
    }

    var statsInspectorOpen by rememberSaveable { mutableStateOf(false) }
    val gestureMappings = remember(preferences.gestureMappingsRaw) {
        GestureConfigEngine.parse(preferences.gestureMappingsRaw)
    }
    val dispatchGestureAction: (GestureTargetAction) -> Unit = { action ->
        when (action) {
            GestureTargetAction.OPEN_APP_DRAWER -> onNavigateApps()
            GestureTargetAction.OPEN_QUICK_PANEL -> onOpenQuickPanel()
            GestureTargetAction.TOGGLE_SHOWROOM -> onNavigateShowroom()
            GestureTargetAction.TOGGLE_HOME_STATS -> {
                if (preferences.homeLayoutStyle == HomeLayoutStyle.SPLIT_COCKPIT) {
                    onSetHomeLayoutStyle(HomeLayoutStyle.CINEMATIC_STAGE)
                    statsInspectorOpen = true
                } else {
                    statsInspectorOpen = !statsInspectorOpen
                }
            }
            GestureTargetAction.OPEN_BATTLE_AI -> onNavigateAi()
            GestureTargetAction.OPEN_BATTLE_VISION -> onNavigateVision()
            GestureTargetAction.NONE -> Unit
        }
    }
    val doubleTapAction = gestureMappings[LauncherGestureSlot.DOUBLE_TAP] ?: GestureTargetAction.NONE
    val resetCameraOnDoubleTap = doubleTapAction == GestureTargetAction.NONE
    val stageDoubleTapHandler: () -> Unit = {
        if (doubleTapAction != GestureTargetAction.NONE) {
            dispatchGestureAction(doubleTapAction)
        } else {
            threeController.setCamera(CameraPreset.THREE_QUARTER)
            onResetCamera()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .launcherSwipeGestures(
                enabled = isHomeVisible && !statsInspectorOpen,
                mappings = gestureMappings,
                onTriggerAction = { _, action -> dispatchGestureAction(action) }
            )
            .testTag("home_screen_root")
    ) {
        val isWideLandscape = maxWidth >= 640.dp
        val isCompactHeight = maxHeight < 460.dp
        val activeLayout = preferences.homeLayoutStyle

        if (activeLayout == HomeLayoutStyle.SPLIT_COCKPIT) {
            SplitCockpitLayout(
                isWide = isWideLandscape,
                isCompactHeight = isCompactHeight,
                operatingMode = operatingMode,
                preferences = preferences,
                proxyState = proxyState,
                selectedCamera = selectedCamera,
                deviceTelemetry = deviceTelemetry,
                vehicleTelemetry = vehicleTelemetry,
                mediaState = mediaState,
                weatherState = weatherState,
                assetPackManager = assetPackManager,
                assetPackState = assetPackState,
                importedGlbPayload = importedGlbPayload,
                threeController = threeController,
                isVisible = isHomeVisible,
                sharedRenderer = sharedRenderer,
                resetOnDoubleTap = resetCameraOnDoubleTap,
                onSwitchToStage = { onSetHomeLayoutStyle(HomeLayoutStyle.CINEMATIC_STAGE) },
                onOpenShowroom = onNavigateShowroom,
                onOpenDrive = onNavigateDrive,
                onNavigateMaps = onNavigateMaps,
                onSearchPoi = onSearchPoi,
                onMediaPrev = onMediaPrev,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onResetCamera = stageDoubleTapHandler
            )
        } else {
            GarageDashboardScreen(
                clock24 = clock24,
                weekdayUpper = weekdayUpper,
                monthDay = monthDay,
                operatingMode = operatingMode,
                preferences = preferences,
                proxyState = proxyState,
                selectedCamera = selectedCamera,
                deviceTelemetry = deviceTelemetry,
                vehicleTelemetry = vehicleTelemetry,
                mediaState = mediaState,
                weatherState = weatherState,
                verifiedRecordsCount = verifiedRecordsCount,
                hotspotFeedback = hotspotFeedback,
                assetPackManager = assetPackManager,
                assetPackState = assetPackState,
                importedGlbPayload = importedGlbPayload,
                threeController = threeController,
                isVisible = isHomeVisible,
                statsInspectorOpen = statsInspectorOpen,
                resetOnDoubleTap = resetCameraOnDoubleTap,
                onSetStatsInspectorOpen = { statsInspectorOpen = it },
                onSelectCamera = onSelectCamera,
                onImportSingleGlb = onImportSingleGlb,
                onImportAssetPack = launchAssetPackPicker,
                onSwitchToSplit = { onSetHomeLayoutStyle(HomeLayoutStyle.SPLIT_COCKPIT) },
                onSelectPersonality = onSetCockpitPersonality,
                onOpenQuickPanel = onOpenQuickPanel,
                onOpenStudio = onNavigateStudio,
                onOpenAi = onNavigateAi,
                onOpenShowroom = onNavigateShowroom,
                onOpenDrive = onNavigateDrive,
                onOpenAppsDrawer = onNavigateApps,
                onOpenCare = onNavigateCare,
                onNavigateMaps = onNavigateMaps,
                onSearchPoi = onSearchPoi,
                onMediaPrev = onMediaPrev,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onRefreshWeather = onRefreshWeather,
                onToggleDemoMode = onToggleDemoMode,
                onResetCamera = stageDoubleTapHandler,
                onTriggerHotspot = { label, action ->
                    action()
                    val scopeTag = if (operatingMode == OperatingMode.DEMO_SIMULATED) "DEMO SIMULATED" else "VISUAL PREVIEW"
                    hotspotFeedback = "$label • $scopeTag"
                },
                onToggleHotspotTarget = onToggleHotspotTarget,
                onDoubleTapHotspotTarget = onDoubleTapHotspotTarget,
                onSetControlTargetValue = onSetControlTargetValue,
                installedApps = installedApps,
                onLaunchApp = onLaunchApp,
                onSetHomeWidgetOrder = onSetHomeWidgetOrder,
                onSetHomeWidgetHidden = onSetHomeWidgetHidden,
                sharedRenderer = sharedRenderer
            )
        }
    }
}

/**
 * 3-Pane Split Cockpit Mode:
 * Left: Speed + 2026 Coolray Battle stage on deep Obsidian + 360° button + Live Telemetry card
 * Center: Full-height Dark Automotive Map Card with floating "Where to?" & POI buttons
 * Right: Full-height Atmospheric Media Player Card
 */
@Composable
private fun SplitCockpitLayout(
    isWide: Boolean,
    isCompactHeight: Boolean,
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    mediaState: MediaDeckState,
    weatherState: WeatherSnapshot,
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    importedGlbPayload: Pair<String, ByteArray>?,
    threeController: CoolrayThreeShowroomController,
    isVisible: Boolean = true,
    sharedRenderer: com.hammoudalouai.coolraybattle.garage3d.VehicleRenderer? = null,
    renderMode: com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode = com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode.INTERACTIVE_3D_PROXY,
    resetOnDoubleTap: Boolean = true,
    onSwitchToStage: () -> Unit,
    onOpenShowroom: () -> Unit,
    onOpenDrive: () -> Unit,
    onNavigateMaps: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onResetCamera: () -> Unit
) {
    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED && vehicleTelemetry != null
    val isConnected = operatingMode == OperatingMode.CONNECTED_VERIFIED && vehicleTelemetry != null
    val speedDisplay = when {
        isDemo || isConnected -> vehicleTelemetry.speedKmh?.roundToInt()?.toString() ?: "--"
        deviceTelemetry.gpsSpeedKmh != null -> deviceTelemetry.gpsSpeedKmh.roundToInt().toString()
        else -> "--"
    }
    val tempDisplay = weatherState.temperatureC?.let { "${it.roundToInt()}°C" } ?: "--°C"

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 40.dp, bottom = 68.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SplitVehicleClusterPane(
                isCompactHeight = isCompactHeight,
                speedDisplay = speedDisplay,
                tempDisplay = tempDisplay,
                isDemo = isDemo,
                isConnected = isConnected,
                vehicleTelemetry = vehicleTelemetry,
                proxyState = proxyState,
                selectedCamera = selectedCamera,
                assetPackManager = assetPackManager,
                assetPackState = assetPackState,
                importedGlbPayload = importedGlbPayload,
                threeController = threeController,
                isVisible = isVisible,
                sharedRenderer = sharedRenderer,
                renderMode = preferences.renderMode,
                resetOnDoubleTap = resetOnDoubleTap,
                onSwitchToStage = onSwitchToStage,
                onOpenShowroom = onOpenShowroom,
                onResetCamera = onResetCamera,
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight()
            )

            DarkAutomotiveMapCard(
                homeAddress = preferences.homeNavAddress,
                workAddress = preferences.workNavAddress,
                locationLabel = weatherState.locationLabel,
                onOpenDrive = onOpenDrive,
                onNavigateMaps = onNavigateMaps,
                onSearchPoi = onSearchPoi,
                modifier = Modifier.weight(0.33f)
            )

            FullHeightSplitMediaCard(
                mediaState = mediaState,
                onPrev = onMediaPrev,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                modifier = Modifier.weight(0.29f)
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 44.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SplitVehicleClusterPane(
                    isCompactHeight = false,
                    speedDisplay = speedDisplay,
                    tempDisplay = tempDisplay,
                    isDemo = isDemo,
                    isConnected = isConnected,
                    vehicleTelemetry = vehicleTelemetry,
                    proxyState = proxyState,
                    selectedCamera = selectedCamera,
                    assetPackManager = assetPackManager,
                    assetPackState = assetPackState,
                    importedGlbPayload = importedGlbPayload,
                    threeController = threeController,
                    isVisible = isVisible,
                    renderMode = preferences.renderMode,
                    onSwitchToStage = onSwitchToStage,
                    onOpenShowroom = onOpenShowroom,
                    onResetCamera = onResetCamera,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                )
            }
            item {
                DarkAutomotiveMapCard(
                    homeAddress = preferences.homeNavAddress,
                    workAddress = preferences.workNavAddress,
                    locationLabel = weatherState.locationLabel,
                    onOpenDrive = onOpenDrive,
                    onNavigateMaps = onNavigateMaps,
                    onSearchPoi = onSearchPoi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                )
            }
            item {
                FullHeightSplitMediaCard(
                    mediaState = mediaState,
                    onPrev = onMediaPrev,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                )
            }
        }
    }
}

@Composable
private fun SplitVehicleClusterPane(
    isCompactHeight: Boolean,
    speedDisplay: String,
    tempDisplay: String,
    isDemo: Boolean,
    isConnected: Boolean,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    importedGlbPayload: Pair<String, ByteArray>?,
    threeController: CoolrayThreeShowroomController,
    isVisible: Boolean = true,
    sharedRenderer: com.hammoudalouai.coolraybattle.garage3d.VehicleRenderer? = null,
    renderMode: com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode = com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode.INTERACTIVE_3D_PROXY,
    resetOnDoubleTap: Boolean = true,
    onSwitchToStage: () -> Unit,
    onOpenShowroom: () -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFullThreePack = assetPackState.isInstalled && (
        assetPackState.basisCount > 0 ||
            assetPackState.glbCount > 1 ||
            assetPackState.hasSunroofClips ||
            assetPackState.hasTailgateClips
        )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Obsidian)
            .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 6.dp else 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = speedDisplay,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = if (isCompactHeight) 32.sp else 42.sp,
                        lineHeight = if (isCompactHeight) 34.sp else 44.sp
                    ),
                    color = GlacierWhite
                )
                Text(
                    text = when {
                        isDemo -> "km/h • DEMO"
                        isConnected -> "km/h • OBD"
                        else -> "km/h"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isDemo -> StatusDemo
                        isConnected -> StatusVerified
                        else -> SlateTelemetry
                    }
                )
            }

            LiquidGlassSurface(
                onClick = onSwitchToStage,
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("home_switch_stage_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.PanoramaHorizontal, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(14.dp))
                    Text("STAGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        var splitResetSignal by remember { mutableIntStateOf(0) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                importedGlbPayload != null ||
                    renderMode == com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode.EXTERNAL_GLB -> {
                    FilamentVehicleSurface(
                        proxyState = proxyState,
                        selectedCamera = selectedCamera,
                        lodTier = proxyState.lodTier,
                        isVisible = isVisible,
                        resetSignal = splitResetSignal,
                        externalGlbBytes = importedGlbPayload,
                        sharedRenderer = sharedRenderer,
                        resetOnDoubleTap = resetOnDoubleTap,
                        onDoubleTapReset = onResetCamera,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                isFullThreePack -> {
                    CoolrayThreeShowroomView(
                        assetPackManager = assetPackManager,
                        assetPackState = assetPackState,
                        controller = threeController,
                        selectedCamera = selectedCamera,
                        lighting = proxyState.lighting,
                        autoOrbit = false,
                        isVisible = isVisible,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                else -> {
                    CoolrayPhotorealStudioStage(
                        proxyState = proxyState,
                        selectedCamera = selectedCamera,
                        allowAutoOrbit = false,
                        fitInsideContainer = true,
                        carVerticalOffsetFraction = -0.02f,
                        resetSignal = splitResetSignal,
                        resetOnDoubleTap = resetOnDoubleTap,
                        onDoubleTapReset = onResetCamera,
                        modifier = Modifier
                            .aspectRatio(16f / 9f, matchHeightConstraintsFirst = false)
                    )
                }
            }
            LiquidGlassSurface(
                onClick = onOpenShowroom,
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(34.dp)
                    .testTag("split_360_showroom_btn")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = "Open 3D Showroom",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isDemo -> "${vehicleTelemetry?.gearPosition ?: "P"} • DEMO SIMULATED"
                        isConnected -> "${vehicleTelemetry?.sourceLabel ?: "OBD-II"} • VERIFIED"
                        else -> "NO VEHICLE LINKED"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isDemo -> StatusDemo
                        isConnected -> StatusVerified
                        else -> SlateTelemetry
                    }
                )
                Text(
                    text = tempDisplay,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            LiquidGlassSurface(
                variant = LiquidGlassVariant.FROSTED_PANEL,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = if (isCompactHeight) 6.dp else 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isDemo -> "Powertrain (Demo)"
                                isConnected -> "Powertrain (Live)"
                                else -> "Powertrain"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                        LiquidGlassSurface(
                            onClick = {
                                splitResetSignal += 1
                                onResetCamera()
                            },
                            variant = LiquidGlassVariant.REFRACTIVE_TILE,
                            shape = RoundedCornerShape(8.dp),
                            elevationOverride = 3.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset view", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(10.dp))
                                Text("Reset", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val hasLiveOrDemo = (isDemo || isConnected) && vehicleTelemetry != null
                        TripMetricCol("Engine", if (hasLiveOrDemo) "${vehicleTelemetry.engineRpm} rpm" else "-- rpm")
                        TripMetricCol("Coolant", if (hasLiveOrDemo) "${vehicleTelemetry.coolantTempC} °C" else "-- °C")
                        TripMetricCol("Fuel", if (hasLiveOrDemo) "${vehicleTelemetry.fuelLevelPercent}%" else "--%")
                    }
                }
            }
        }
    }
}

@Composable
private fun TripMetricCol(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = SlateTelemetry)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = GlacierWhite)
    }
}
