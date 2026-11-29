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
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackState
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomController
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomView
import com.hammoudalouai.coolraybattle.garage3d.FilamentVehicleSurface
import com.hammoudalouai.coolraybattle.garage3d.ProjectedHotspot
import com.hammoudalouai.coolraybattle.garage3d.VehicleHotspotProjection
import com.hammoudalouai.coolraybattle.garage3d.VehicleProxyVisualState
import com.hammoudalouai.coolraybattle.ui.components.AgenticPulseOrb
import com.hammoudalouai.coolraybattle.ui.components.AnalogAutomotiveClockWidget
import com.hammoudalouai.coolraybattle.ui.components.DarkAutomotiveMapCard
import com.hammoudalouai.coolraybattle.ui.components.FrostedMediaWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedNavSearchWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedQuickControlsWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedTelemetryRingWidget
import com.hammoudalouai.coolraybattle.ui.components.FullHeightSplitMediaCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import com.hammoudalouai.coolraybattle.vehicle.gateway.VisualPreviewPose
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class HomeLayoutStyle {
    CINEMATIC_STAGE, // Full-bleed hero 3D stage + editorial clock + 3D-tracked hotspots + frosted widget strip
    SPLIT_COCKPIT    // 3-pane obsidian cluster + dark automotive map + full-height media player
}

/**
 * Flagship COOLRAY BATTLE Widescreen Automotive Tablet Home Experience:
 * 1) Cinematic Stage Mode: full-bleed interactive 3D Coolray Battle studio, editorial clock/date/Theme,
 *    real-time 3D-projected interactive hotspots anchored to the actual car parts, and frosted bottom widget strip.
 * 2) 3-Pane Split Cockpit Mode: obsidian speed + 3D Coolray Battle + Trip Info left pane,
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

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val clock24 = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val weekdayUpper = remember(nowMs) { SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(nowMs)).uppercase() }
    val monthDay = remember(nowMs) { SimpleDateFormat("MM/dd", Locale.getDefault()).format(Date(nowMs)) }

    val proxyState = remember(
        accentPreset,
        preferences.showroomLighting,
        preferences.lodTier,
        vehicleTelemetry,
        visualPreviewPose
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
            lodTier = preferences.lodTier
        )
    }

    var hotspotFeedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(hotspotFeedback) {
        if (hotspotFeedback != null) {
            delay(2_600L)
            hotspotFeedback = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Obsidian)
            .testTag("home_screen_root")
    ) {
        val isWideLandscape = maxWidth >= 640.dp
        val isCompactHeight = maxHeight < 460.dp
        var userSelectedLayout by rememberSaveable { mutableStateOf<HomeLayoutStyle?>(null) }
        // Default to full-bleed Cinematic 3D Stage so the 3D Coolray Battle immediately takes center stage
        // across widescreen tablets, with instant 1-tap toggle to 3-Pane Split Cockpit.
        val activeLayout = userSelectedLayout ?: HomeLayoutStyle.CINEMATIC_STAGE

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
                threeController = threeController,
                onSwitchToStage = { userSelectedLayout = HomeLayoutStyle.CINEMATIC_STAGE },
                onOpenShowroom = onNavigateShowroom,
                onOpenDrive = onNavigateDrive,
                onNavigateMaps = onNavigateMaps,
                onSearchPoi = onSearchPoi,
                onMediaPrev = onMediaPrev,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onResetCamera = {
                    threeController.setCamera(CameraPreset.THREE_QUARTER)
                    onResetCamera()
                }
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
                threeController = threeController,
                onSelectCamera = onSelectCamera,
                onImportSingleGlb = onImportSingleGlb,
                onImportAssetPack = launchAssetPackPicker,
                onSwitchToSplit = { userSelectedLayout = HomeLayoutStyle.SPLIT_COCKPIT },
                onOpenQuickPanel = onOpenQuickPanel,
                onOpenAi = onNavigateAi,
                onOpenShowroom = onNavigateShowroom,
                onOpenDrive = onNavigateDrive,
                onOpenCare = onNavigateCare,
                onNavigateMaps = onNavigateMaps,
                onSearchPoi = onSearchPoi,
                onMediaPrev = onMediaPrev,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onRefreshWeather = onRefreshWeather,
                onToggleDemoMode = onToggleDemoMode,
                onResetCamera = {
                    threeController.setCamera(CameraPreset.THREE_QUARTER)
                    onResetCamera()
                },
                onTriggerHotspot = { label, action ->
                    action()
                    val scopeTag = if (operatingMode == OperatingMode.DEMO_SIMULATED) "DEMO SIMULATED" else "VISUAL PREVIEW"
                    hotspotFeedback = "$label • $scopeTag"
                },
                onToggleHotspotTarget = onToggleHotspotTarget,
                onDoubleTapHotspotTarget = onDoubleTapHotspotTarget
            )
        }
    }
}

/**
 * Full-bleed Widescreen Cinematic 3D Vehicle Stage:
 * Editorial clock/date/Theme top-left, real-time 3D-tracked glowing hotspots over the Coolray Battle,
 * and floating frosted-glass horizontal widget strip along the bottom.
 */
@Composable
private fun CinematicStageLayout(
    isCompactHeight: Boolean,
    clock24: String,
    weekdayUpper: String,
    monthDay: String,
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    mediaState: MediaDeckState,
    weatherState: WeatherSnapshot,
    hotspotFeedback: String?,
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    threeController: CoolrayThreeShowroomController,
    onImportAssetPack: () -> Unit,
    onSwitchToSplit: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenShowroom: () -> Unit,
    onOpenDrive: () -> Unit,
    onNavigateMaps: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onRefreshWeather: () -> Unit,
    onResetCamera: () -> Unit,
    onTriggerHotspot: (String, () -> Unit) -> Unit,
    onToggleHotspotTarget: (VehicleControlTarget) -> Unit,
    onDoubleTapHotspotTarget: (VehicleControlTarget) -> Unit
) {
    // Hold hotspots in a State object read ONLY inside Modifier.offset lambdas (zero recompositions!)
    val hotspotsState = remember { mutableStateOf(VehicleHotspotProjection()) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val stageWidthPx = constraints.maxWidth.toFloat()
        val stageHeightPx = constraints.maxHeight.toFloat()

        // 1. Full-bleed interactive 3D Coolray Battle stage:
        // Uses the exact Three.js WebGL2 Geely Coolray engine as soon as the user imports their .zip pack,
        // and falls back gracefully to the Filament PBR stage prior to import.
        if (assetPackState.isInstalled) {
            CoolrayThreeShowroomView(
                assetPackManager = assetPackManager,
                assetPackState = assetPackState,
                controller = threeController,
                selectedCamera = selectedCamera,
                lighting = preferences.showroomLighting,
                autoOrbit = false,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_three_showroom_stage")
            )
        } else {
            BorderlessCoolray3DStage(
                proxyState = proxyState,
                selectedCamera = selectedCamera,
                fitInsideContainer = true,
                carVerticalOffsetFraction = -0.065f,
                onHotspotsProjected = { projection -> hotspotsState.value = projection },
                onDoubleTapReset = onResetCamera,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle atmospheric readability gradient at top/bottom edges
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Obsidian.copy(alpha = 0.48f),
                        0.22f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to Obsidian.copy(alpha = 0.86f)
                    )
                )
        )

        // 2. Real-time 3D-tracked hotspots for Filament fallback (Three.js supports direct raycast taps on car parts)
        if (!assetPackState.isInstalled) {
            ProjectedHotspotOverlay(
                hotspotProvider = { hotspotsState.value.sunroof },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                label = "Sunroof",
                active = proxyState.sunroofOpenPct > 0.1f,
                onClick = {
                    onTriggerHotspot("Panoramic Sunroof") {
                        onDoubleTapHotspotTarget(VehicleControlTarget.PANORAMIC_SUNROOF)
                    }
                }
            )
            ProjectedHotspotOverlay(
                hotspotProvider = { hotspotsState.value.frontWindow },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                label = "Front Window",
                active = proxyState.frontLeftWindowOpenPct > 0.1f,
                onClick = {
                    onTriggerHotspot("Front Window") {
                        onDoubleTapHotspotTarget(VehicleControlTarget.FRONT_LEFT_WINDOW)
                    }
                }
            )
            ProjectedHotspotOverlay(
                hotspotProvider = { hotspotsState.value.headlights },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                label = "LED Headlights",
                active = proxyState.headlightsOn,
                onClick = {
                    onTriggerHotspot("LED Headlights") {
                        onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS)
                    }
                }
            )
            ProjectedHotspotOverlay(
                hotspotProvider = { hotspotsState.value.rearWing },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                label = "3D Showroom",
                active = false,
                onClick = onOpenShowroom
            )
        }

        // 3. Top-left editorial thin clock / weekday / date / ✦ Theme
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    horizontal = if (isCompactHeight) 16.dp else 22.dp,
                    vertical = if (isCompactHeight) 8.dp else 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = clock24,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Light,
                    fontSize = if (isCompactHeight) 28.sp else 36.sp,
                    lineHeight = if (isCompactHeight) 32.sp else 40.sp,
                    letterSpacing = 0.5.sp
                ),
                color = GlacierWhite.copy(alpha = 0.96f)
            )
            Text(
                text = weekdayUpper,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Light,
                    fontSize = if (isCompactHeight) 16.sp else 22.sp,
                    lineHeight = if (isCompactHeight) 20.sp else 26.sp,
                    letterSpacing = 1.4.sp
                ),
                color = GlacierWhite.copy(alpha = 0.88f)
            )
            Text(
                text = monthDay,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Light,
                    fontSize = if (isCompactHeight) 16.sp else 22.sp,
                    lineHeight = if (isCompactHeight) 20.sp else 26.sp,
                    letterSpacing = 1.0.sp
                ),
                color = GlacierWhite.copy(alpha = 0.84f)
            )
            Spacer(modifier = Modifier.height(if (isCompactHeight) 3.dp else 6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenQuickPanel)
                    .padding(vertical = 3.dp, horizontal = 2.dp)
                    .testTag("stage_theme_trigger")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Theme & Quick Controls",
                    tint = GlacierWhite.copy(alpha = 0.82f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Theme • ${preferences.activeProfileId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlacierWhite.copy(alpha = 0.85f)
                )
            }
        }

        // Top-center floating Agentic Liquid Glass AI Command Capsule
        LiquidGlassSurface(
            onClick = onOpenAi,
            variant = LiquidGlassVariant.AGENTIC_GLOW,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isCompactHeight) 8.dp else 14.dp)
                .testTag("home_agentic_ai_capsule")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AgenticPulseOrb(size = 18.dp, active = true)
                Text(
                    text = "BATTLE AI",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "•  AGENTIC",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                    color = MaterialTheme.battleColors.liquidAgenticCyan
                )
            }
        }

        // Top-right layout toggle pill (Stage <-> Split Cockpit) + Import .ZIP + Showroom shortcut
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 8.dp else 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!assetPackState.isInstalled) {
                LiquidGlassSurface(
                    onClick = onImportAssetPack,
                    variant = LiquidGlassVariant.AGENTIC_GLOW,
                    shape = CircleShape,
                    modifier = Modifier.testTag("home_import_zip_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                        Text("IMPORT .ZIP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            LiquidGlassSurface(
                onClick = onSwitchToSplit,
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier.testTag("home_switch_split_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Dashboard, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                    Text("SPLIT COCKPIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            LiquidGlassSurface(
                onClick = onOpenShowroom,
                variant = LiquidGlassVariant.AGENTIC_GLOW,
                shape = CircleShape,
                modifier = Modifier.testTag("home_launch_showroom_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                    Text("360° STUDIO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Hotspot interaction feedback or .zip import progress pill
        val bannerText = when {
            assetPackState.isImporting -> assetPackState.importStatus.ifBlank { "Extracting Geely 3D pack…" }
            hotspotFeedback != null -> hotspotFeedback
            else -> null
        }
        if (bannerText != null) {
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isCompactHeight) 118.dp else 146.dp),
                variant = LiquidGlassVariant.AGENTIC_GLOW,
                shape = CircleShape
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }

        // 4. Bottom floating horizontal frosted-glass widget strip
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = if (isCompactHeight) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stage_widget_carousel")
            ) {
                item {
                    AnalogAutomotiveClockWidget()
                }
                item {
                    FrostedNavSearchWidget(
                        homeAddress = preferences.homeNavAddress,
                        workAddress = preferences.workNavAddress,
                        onOpenDrive = onOpenDrive,
                        onNavigateMaps = onNavigateMaps,
                        onSearchFuel = { onSearchPoi("Gas Station") }
                    )
                }
                item {
                    FrostedMediaWidget(
                        mediaState = mediaState,
                        onPrev = onMediaPrev,
                        onPlayPause = onMediaPlayPause,
                        onNext = onMediaNext
                    )
                }
                item {
                    FrostedTelemetryRingWidget(
                        operatingMode = operatingMode,
                        deviceTelemetry = deviceTelemetry,
                        vehicleTelemetry = vehicleTelemetry,
                        weatherState = weatherState,
                        onRefreshWeather = onRefreshWeather
                    )
                }
                item {
                    val threeLive = threeController.liveState
                    FrostedQuickControlsWidget(
                        headlightsOn = if (assetPackState.isInstalled) threeLive.headlightsOn else proxyState.headlightsOn,
                        sunroofOpen = if (assetPackState.isInstalled) threeLive.sunroofOpen else proxyState.sunroofOpenPct > 0.1f,
                        windowOpen = if (assetPackState.isInstalled) threeLive.doorFL else proxyState.frontLeftWindowOpenPct > 0.1f,
                        onToggleHeadlights = {
                            if (assetPackState.isInstalled) {
                                threeController.toggleLight("head")
                            }
                            onTriggerHotspot("LED Headlights") { onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS) }
                        },
                        onToggleSunroof = {
                            if (assetPackState.isInstalled) {
                                threeController.togglePart("sunroof")
                            }
                            onTriggerHotspot("Panoramic Sunroof") { onDoubleTapHotspotTarget(VehicleControlTarget.PANORAMIC_SUNROOF) }
                        },
                        onToggleWindow = {
                            if (assetPackState.isInstalled) {
                                threeController.togglePart("doorFL")
                            }
                            onTriggerHotspot("Front Left") { onDoubleTapHotspotTarget(VehicleControlTarget.FRONT_LEFT_WINDOW) }
                        },
                        onOpenShowroom = onOpenShowroom
                    )
                }
            }

            // Discreet permanent creator watermark
            Text(
                text = stringResource(R.string.creator_watermark),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 1.6.sp),
                color = SlateTelemetry.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun ProjectedHotspotOverlay(
    hotspotProvider: () -> ProjectedHotspot,
    stageWidthPx: Float,
    stageHeightPx: Float,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val halfNodePx = 18.dp
    Box(
        modifier = Modifier
            .offset {
                val hotspot = hotspotProvider()
                if (!hotspot.visible || stageWidthPx <= 0f || stageHeightPx <= 0f) {
                    IntOffset(-10_000, -10_000)
                } else {
                    val px = (hotspot.nx * stageWidthPx).roundToInt() - halfNodePx.roundToPx()
                    val py = (hotspot.ny * stageHeightPx).roundToInt() - halfNodePx.roundToPx()
                    IntOffset(px, py)
                }
            }
    ) {
        VehicleHotspotNode(
            label = label,
            active = active,
            onClick = onClick
        )
    }
}

/**
 * 3-Pane Split Cockpit Mode:
 * Left: Speed + sculpted 3D Coolray Battle on deep Obsidian + 360° button + Trip Info card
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
    threeController: CoolrayThreeShowroomController,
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
    val speedDisplay = when {
        isDemo -> vehicleTelemetry?.speedKmh?.roundToInt()?.toString() ?: "0"
        deviceTelemetry.gpsSpeedKmh != null -> deviceTelemetry.gpsSpeedKmh.roundToInt().toString()
        else -> "--"
    }
    val tempDisplay = weatherState.temperatureC?.let { "${it.roundToInt()}°C" } ?: "--°C"

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SplitVehicleClusterPane(
                isCompactHeight = isCompactHeight,
                speedDisplay = speedDisplay,
                tempDisplay = tempDisplay,
                isDemo = isDemo,
                proxyState = proxyState,
                selectedCamera = selectedCamera,
                assetPackManager = assetPackManager,
                assetPackState = assetPackState,
                threeController = threeController,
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
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SplitVehicleClusterPane(
                    isCompactHeight = false,
                    speedDisplay = speedDisplay,
                    tempDisplay = tempDisplay,
                    isDemo = isDemo,
                    proxyState = proxyState,
                    selectedCamera = selectedCamera,
                    assetPackManager = assetPackManager,
                    assetPackState = assetPackState,
                    threeController = threeController,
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
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    threeController: CoolrayThreeShowroomController,
    onSwitchToStage: () -> Unit,
    onOpenShowroom: () -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = if (isDemo) "km/h • DEMO" else "km/h",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDemo) StatusDemo else SlateTelemetry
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
            if (assetPackState.isInstalled) {
                CoolrayThreeShowroomView(
                    assetPackManager = assetPackManager,
                    assetPackState = assetPackState,
                    controller = threeController,
                    selectedCamera = selectedCamera,
                    lighting = proxyState.lighting,
                    autoOrbit = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                BorderlessCoolray3DStage(
                    proxyState = proxyState,
                    selectedCamera = selectedCamera,
                    fitInsideContainer = true,
                    carVerticalOffsetFraction = -0.02f,
                    resetSignal = splitResetSignal,
                    onDoubleTapReset = onResetCamera,
                    modifier = Modifier
                        .aspectRatio(16f / 9f, matchHeightConstraintsFirst = false)
                )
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
                    text = if (isDemo) "1576 km • SIM" else "NO CAN LINK",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDemo) StatusDemo else SlateTelemetry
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
                            text = if (isDemo) "Trip Info (Demo)" else "Trip Info",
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
                        TripMetricCol("Distance", if (isDemo) "12.0 km" else "-- km")
                        TripMetricCol("Time", if (isDemo) "0:24" else "--:--")
                        TripMetricCol("Avg", if (isDemo) "7.4 L/100" else "--")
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

@Composable
private fun VehicleHotspotNode(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        onClick = onClick,
        variant = if (active) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
        shape = CircleShape,
        accentGlowColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.battleColors.liquidAgenticCyan,
        borderWidth = 1.25.dp,
        modifier = modifier
            .size(38.dp)
            .testTag("hotspot_${label.lowercase().replace(' ', '_')}")
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
            )
        }
    }
}

/**
 * Borderless Real-Time Filament PBR 3D 2026 Coolray Battle Stage used inside Home Stage & Split Cluster.
 * Uses deferred TextureView attachment to keep Android SurfaceSyncGroup transactions instant,
 * with multi-LOD glTF transitions, progressive texture streaming, and 3D-projected hotspots.
 */
@Composable
private fun BorderlessCoolray3DStage(
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    fitInsideContainer: Boolean = false,
    carVerticalOffsetFraction: Float = 0f,
    resetSignal: Int = 0,
    onHotspotsProjected: ((VehicleHotspotProjection) -> Unit)? = null,
    onDoubleTapReset: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    FilamentVehicleSurface(
        proxyState = proxyState,
        selectedCamera = selectedCamera,
        lodTier = proxyState.lodTier,
        resetSignal = resetSignal,
        onHotspotsProjected = onHotspotsProjected,
        onDoubleTapReset = onDoubleTapReset,
        modifier = modifier
    )
}
