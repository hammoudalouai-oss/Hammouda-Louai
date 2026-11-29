package com.hammoudalouai.coolraybattle.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WbIncandescent
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.branding.CreatorWatermarkFooter
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.telemetry.ControlActionState
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackState
import com.hammoudalouai.coolraybattle.garage3d.CoolrayPaintSwatch
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomController
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomView
import com.hammoudalouai.coolraybattle.garage3d.ThreeShowroomLiveState
import com.hammoudalouai.coolraybattle.garage3d.VehicleHeroViewport
import com.hammoudalouai.coolraybattle.garage3d.VehicleProxyVisualState
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.GlbFilePickerCard
import com.hammoudalouai.coolraybattle.ui.components.HoldMoveApertureCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoScenario
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import com.hammoudalouai.coolraybattle.vehicle.gateway.CabinQuickPreset
import com.hammoudalouai.coolraybattle.vehicle.gateway.CoolrayVehicleInterfaceSpec
import com.hammoudalouai.coolraybattle.vehicle.gateway.VisualPreviewPose

private enum class ShowroomTab(val label: String) {
    CONTROLS("Controls"),
    FINISH("Paint & Trim"),
    STUDIO("Studio & ZIP")
}

/**
 * Dedicated Immersive 3D Showroom & Configurator Experience.
 * Hosts the exact 2026 Geely Coolray Battle WebGL2 Three.js Showroom (Draco + Basis + PMREM HDR +
 * UnrealBloom + OEM animation clips + Material Editor + Hinge Tuner) driven by the user's persisted
 * .zip / .glb / .basis asset pack from device storage, with instant switch to Filament PBR fallback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShowroomScreen(
    operatingMode: OperatingMode,
    demoScenario: DemoScenario,
    preferences: BattlePreferences,
    accentPreset: BattleAccentPreset,
    autoOrbit: Boolean,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    visualPreviewPose: VisualPreviewPose,
    selectedCamera: CameraPreset,
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    onSelectCamera: (CameraPreset) -> Unit,
    onToggleAutoOrbit: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onSetLodTier: (RenderLodTier) -> Unit,
    onSetShowroomLighting: (ShowroomLighting) -> Unit,
    onImportSingleGlb: (Uri) -> Unit,
    onImportAssetPackUris: (List<Uri>) -> Unit,
    onClearAssetPack: () -> Unit,
    onSetDemoScenario: (DemoScenario) -> Unit,
    onStartHold: (VehicleControlTarget, Boolean) -> Unit,
    onStopHold: (VehicleControlTarget) -> Unit,
    onDoubleTap: (VehicleControlTarget) -> Unit,
    onToggleDoorOrLight: (VehicleControlTarget) -> Unit,
    onApplyCabinPreset: (CabinQuickPreset) -> Unit,
    importedGlbPayload: Pair<String, ByteArray>? = null,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(ShowroomTab.CONTROLS) }
    var useFilamentFallback by rememberSaveable { mutableStateOf(false) }
    val threeController = remember { CoolrayThreeShowroomController() }
    val liveState = threeController.liveState

    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED
    val assetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            useFilamentFallback = false
            onImportAssetPackUris(uris)
        }
    }

    val flWindow = vehicleTelemetry?.frontLeftWindowOpenPct ?: visualPreviewPose.frontLeftWindowOpenPct
    val frWindow = vehicleTelemetry?.frontRightWindowOpenPct ?: visualPreviewPose.frontRightWindowOpenPct
    val rlWindow = vehicleTelemetry?.rearLeftWindowOpenPct ?: visualPreviewPose.rearLeftWindowOpenPct
    val rrWindow = vehicleTelemetry?.rearRightWindowOpenPct ?: visualPreviewPose.rearRightWindowOpenPct
    val sunroof = vehicleTelemetry?.sunroofOpenPct ?: visualPreviewPose.sunroofOpenPct
    val driverDoor = vehicleTelemetry?.driverDoorOpen ?: visualPreviewPose.driverDoorOpen
    val passengerDoor = vehicleTelemetry?.passengerDoorOpen ?: visualPreviewPose.passengerDoorOpen
    val headlights = vehicleTelemetry?.headlightsOn ?: visualPreviewPose.headlightsOn
    val speedKmh = vehicleTelemetry?.speedKmh ?: 0f
    val lastControlState = vehicleTelemetry?.lastControlState ?: visualPreviewPose.lastControlState
    val lastControlNote = vehicleTelemetry?.lastControlNote ?: visualPreviewPose.lastControlNote

    val proxyState = remember(
        accentPreset, preferences.showroomLighting, autoOrbit,
        flWindow, frWindow, rlWindow, rrWindow, sunroof,
        driverDoor, passengerDoor, headlights, speedKmh, preferences.lodTier
    ) {
        VehicleProxyVisualState(
            accentPreset = accentPreset,
            lighting = preferences.showroomLighting,
            frontLeftWindowOpenPct = flWindow,
            frontRightWindowOpenPct = frWindow,
            rearLeftWindowOpenPct = rlWindow,
            rearRightWindowOpenPct = rrWindow,
            sunroofOpenPct = sunroof,
            driverDoorOpen = driverDoor,
            passengerDoorOpen = passengerDoor,
            headlightsOn = headlights,
            speedKmh = speedKmh,
            autoOrbit = autoOrbit,
            showroomHighDetail = true,
            lodTier = preferences.lodTier
        )
    }

    val onPickAssets: () -> Unit = {
        assetPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isSplitLandscape = maxWidth >= 640.dp

        val stageContent: @Composable (Modifier) -> Unit = { stageModifier ->
            if (!useFilamentFallback) {
                ThreeShowroomHeroStage(
                    assetPackManager = assetPackManager,
                    assetPackState = assetPackState,
                    controller = threeController,
                    selectedCamera = selectedCamera,
                    lighting = preferences.showroomLighting,
                    autoOrbit = autoOrbit,
                    onPickAssets = onPickAssets,
                    onResetCamera = {
                        onSelectCamera(CameraPreset.THREE_QUARTER)
                        threeController.setCamera(CameraPreset.THREE_QUARTER)
                    },
                    onSwitchToFilament = { useFilamentFallback = true },
                    modifier = stageModifier
                )
            } else {
                Box(modifier = stageModifier) {
                    VehicleHeroViewport(
                        lodTier = RenderLodTier.SHOWROOM_LOD,
                        operatingMode = operatingMode,
                        proxyState = proxyState,
                        importedGlbName = preferences.importedGlbName,
                        importedGlbSummary = preferences.importedGlbSummary,
                        selectedCamera = selectedCamera,
                        viewportAspectRatio = 16f / 9f,
                        showSignatureInBar = true,
                        externalGlbPayload = importedGlbPayload,
                        onResetCamera = { onSelectCamera(CameraPreset.THREE_QUARTER) }
                    )
                    LiquidGlassSurface(
                        onClick = { useFilamentFallback = false },
                        variant = LiquidGlassVariant.AGENTIC_GLOW,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "SWITCH TO GEELY 3D PACK ENGINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (isSplitLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.85f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShowroomHeaderRow(
                        operatingMode = operatingMode,
                        assetPackState = assetPackState,
                        onPickAssets = onPickAssets
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        stageContent(
                            Modifier.aspectRatio(16f / 9f, matchHeightConstraintsFirst = false)
                        )
                    }
                    CameraPresetBar(
                        selectedCamera = selectedCamera,
                        onSelectCamera = { preset ->
                            onSelectCamera(preset)
                            threeController.setCamera(preset)
                        }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("showroom_console_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        ShowroomTabBar(activeTab = activeTab, onSelectTab = { activeTab = it })
                    }
                    item {
                        ShowroomConsoleContent(
                            activeTab = activeTab,
                            useThreeEngine = !useFilamentFallback,
                            liveState = liveState,
                            inspectorOpen = threeController.inspectorVisible,
                            assetPackState = assetPackState,
                            isDemo = isDemo,
                            demoScenario = demoScenario,
                            preferences = preferences,
                            accentPreset = accentPreset,
                            autoOrbit = autoOrbit,
                            flWindow = flWindow,
                            frWindow = frWindow,
                            rlWindow = rlWindow,
                            rrWindow = rrWindow,
                            sunroof = sunroof,
                            driverDoor = driverDoor,
                            passengerDoor = passengerDoor,
                            headlights = headlights,
                            lastControlState = lastControlState,
                            lastControlNote = lastControlNote,
                            onThreeTogglePart = threeController::togglePart,
                            onThreeOpenAll = threeController::openAll,
                            onThreeCloseAll = threeController::closeAll,
                            onThreeToggleLight = threeController::toggleLight,
                            onThreeSetPaint = threeController::setPaint,
                            onThreeSetTextures = threeController::setTextures,
                            onThreeToggleInspector = { threeController.setInspectorOpen(!threeController.inspectorVisible) },
                            onSelectProfile = onSelectProfile,
                            onSetShowroomLighting = onSetShowroomLighting,
                            onToggleAutoOrbit = onToggleAutoOrbit,
                            onSetLodTier = onSetLodTier,
                            onImportSingleGlb = { uri ->
                                useFilamentFallback = false
                                onImportSingleGlb(uri)
                            },
                            onPickAssets = onPickAssets,
                            onClearAssetPack = onClearAssetPack,
                            onSetDemoScenario = onSetDemoScenario,
                            onStartHold = onStartHold,
                            onStopHold = onStopHold,
                            onDoubleTap = onDoubleTap,
                            onToggleDoorOrLight = onToggleDoorOrLight,
                            onApplyCabinPreset = onApplyCabinPreset
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("garage_screen_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ShowroomHeaderRow(
                        operatingMode = operatingMode,
                        assetPackState = assetPackState,
                        onPickAssets = onPickAssets
                    )
                }

                item {
                    stageContent(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                }

                item {
                    CameraPresetBar(
                        selectedCamera = selectedCamera,
                        onSelectCamera = { preset ->
                            onSelectCamera(preset)
                            threeController.setCamera(preset)
                        }
                    )
                }

                item {
                    ShowroomTabBar(activeTab = activeTab, onSelectTab = { activeTab = it })
                }

                item {
                    ShowroomConsoleContent(
                        activeTab = activeTab,
                        useThreeEngine = !useFilamentFallback,
                        liveState = liveState,
                        inspectorOpen = threeController.inspectorVisible,
                        assetPackState = assetPackState,
                        isDemo = isDemo,
                        demoScenario = demoScenario,
                        preferences = preferences,
                        accentPreset = accentPreset,
                        autoOrbit = autoOrbit,
                        flWindow = flWindow,
                        frWindow = frWindow,
                        rlWindow = rlWindow,
                        rrWindow = rrWindow,
                        sunroof = sunroof,
                        driverDoor = driverDoor,
                        passengerDoor = passengerDoor,
                        headlights = headlights,
                        lastControlState = lastControlState,
                        lastControlNote = lastControlNote,
                        onThreeTogglePart = threeController::togglePart,
                        onThreeOpenAll = threeController::openAll,
                        onThreeCloseAll = threeController::closeAll,
                        onThreeToggleLight = threeController::toggleLight,
                        onThreeSetPaint = threeController::setPaint,
                        onThreeSetTextures = threeController::setTextures,
                        onThreeToggleInspector = { threeController.setInspectorOpen(!threeController.inspectorVisible) },
                        onSelectProfile = onSelectProfile,
                        onSetShowroomLighting = onSetShowroomLighting,
                        onToggleAutoOrbit = onToggleAutoOrbit,
                        onSetLodTier = onSetLodTier,
                        onImportSingleGlb = { uri ->
                            useFilamentFallback = false
                            onImportSingleGlb(uri)
                        },
                        onPickAssets = onPickAssets,
                        onClearAssetPack = onClearAssetPack,
                        onSetDemoScenario = onSetDemoScenario,
                        onStartHold = onStartHold,
                        onStopHold = onStopHold,
                        onDoubleTap = onDoubleTap,
                        onToggleDoorOrLight = onToggleDoorOrLight,
                        onApplyCabinPreset = onApplyCabinPreset
                    )
                }

                item {
                    CreatorWatermarkFooter(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun ThreeShowroomHeroStage(
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    controller: CoolrayThreeShowroomController,
    selectedCamera: CameraPreset,
    lighting: ShowroomLighting,
    autoOrbit: Boolean,
    onPickAssets: () -> Unit,
    onResetCamera: () -> Unit,
    onSwitchToFilament: () -> Unit,
    modifier: Modifier = Modifier
) {
    val live = controller.liveState
    val stageShape = RoundedCornerShape(24.dp)

    LiquidGlassSurface(
        modifier = modifier.testTag("vehicle_hero_viewport"),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = stageShape,
        enableBackdropBlur = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(stageShape)
                .background(Obsidian)
        ) {
            CoolrayThreeShowroomView(
                assetPackManager = assetPackManager,
                assetPackState = assetPackState,
                controller = controller,
                selectedCamera = selectedCamera,
                lighting = lighting,
                autoOrbit = autoOrbit,
                modifier = Modifier.fillMaxSize()
            )

            // Top-left live pack status badge
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                variant = if (live.carLoaded) LiquidGlassVariant.FLOATING_CAPSULE else LiquidGlassVariant.AGENTIC_GLOW,
                shape = CircleShape,
                accentGlowColor = if (live.carLoaded) StatusVerified else MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(if (live.carLoaded) StatusVerified else MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Text(
                        text = when {
                            assetPackState.isImporting -> assetPackState.importStatus.ifBlank { "IMPORTING ZIP…" }
                            live.carLoaded -> "2026 COOLRAY • ${live.fps} FPS • TAP PARTS"
                            assetPackState.isInstalled -> "LOADING GEELY 3D PACK…"
                            else -> "COOLRAY 3D STUDIO • IMPORT .ZIP"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Top-right quick stage pills: Inspector + Filament fallback + Reset camera
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (live.carLoaded) {
                    LiquidGlassSurface(
                        onClick = { controller.setInspectorOpen(!controller.inspectorVisible) },
                        variant = if (controller.inspectorVisible) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
                        shape = CircleShape,
                        modifier = Modifier.testTag("showroom_inspector_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "3D Material & Hinge Inspector", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(14.dp))
                            Text("INSPECTOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                LiquidGlassSurface(
                    onClick = onSwitchToFilament,
                    variant = LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = CircleShape
                ) {
                    Text(
                        text = "FILAMENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }

                LiquidGlassSurface(
                    variant = LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = onResetCamera,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("viewport_reset_camera_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = stringResource(R.string.cd_reset_camera),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Center interactive Liquid Glass import CTA when user hasn't picked their .zip yet
            if (!assetPackState.isInstalled && !assetPackState.isImporting) {
                LiquidGlassSurface(
                    onClick = onPickAssets,
                    variant = LiquidGlassVariant.AGENTIC_GLOW,
                    shape = RoundedCornerShape(22.dp),
                    accentGlowColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .testTag("stage_import_zip_btn")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderZip,
                            contentDescription = "Select Geely Coolray assets zip",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "SELECT GEELY ASSETS .ZIP / .GLB",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pick your Coolray .zip (or all .glb & .basis files) from device storage.\nSaved locally for instant auto-load on Home & Showroom.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                    }
                }
            } else if (assetPackState.isImporting) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = assetPackState.importStatus.ifBlank { "Extracting Geely 3D assets…" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowroomHeaderRow(
    operatingMode: OperatingMode,
    assetPackState: CoolrayAssetPackState,
    onPickAssets: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "3D SHOWROOM",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (assetPackState.isInstalled) assetPackState.summaryLine else "2026 Geely Coolray Battle • Interactive Studio",
                style = MaterialTheme.typography.bodySmall,
                color = SlateTelemetry,
                maxLines = 1
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassSurface(
                onClick = onPickAssets,
                variant = if (assetPackState.isInstalled) LiquidGlassVariant.FLOATING_CAPSULE else LiquidGlassVariant.AGENTIC_GLOW,
                shape = CircleShape,
                accentGlowColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("header_import_zip_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (assetPackState.isInstalled) "CHANGE .ZIP" else "IMPORT .ZIP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            OperatingModePill(mode = operatingMode)
        }
    }
}

@Composable
private fun CameraPresetBar(
    selectedCamera: CameraPreset,
    onSelectCamera: (CameraPreset) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CameraPreset.entries.forEach { preset ->
            val selected = selectedCamera == preset
            LiquidGlassSurface(
                onClick = { onSelectCamera(preset) },
                variant = if (selected) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
                shape = RoundedCornerShape(14.dp),
                accentGlowColor = if (selected) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .testTag("camera_preset_${preset.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else SlateTelemetry
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowroomTabBar(
    activeTab: ShowroomTab,
    onSelectTab: (ShowroomTab) -> Unit
) {
    LiquidGlassSurface(
        variant = LiquidGlassVariant.FLOATING_CAPSULE,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ShowroomTab.entries.forEach { tab ->
                val selected = activeTab == tab
                if (selected) {
                    LiquidGlassSurface(
                        onClick = { onSelectTab(tab) },
                        variant = LiquidGlassVariant.AGENTIC_GLOW,
                        shape = RoundedCornerShape(12.dp),
                        accentGlowColor = MaterialTheme.colorScheme.primary,
                        elevationOverride = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("showroom_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("showroom_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateTelemetry
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShowroomConsoleContent(
    activeTab: ShowroomTab,
    useThreeEngine: Boolean,
    liveState: ThreeShowroomLiveState,
    inspectorOpen: Boolean,
    assetPackState: CoolrayAssetPackState,
    isDemo: Boolean,
    demoScenario: DemoScenario,
    preferences: BattlePreferences,
    accentPreset: BattleAccentPreset,
    autoOrbit: Boolean,
    flWindow: Float,
    frWindow: Float,
    rlWindow: Float,
    rrWindow: Float,
    sunroof: Float,
    driverDoor: Boolean,
    passengerDoor: Boolean,
    headlights: Boolean,
    lastControlState: ControlActionState,
    lastControlNote: String,
    onThreeTogglePart: (String) -> Unit,
    onThreeOpenAll: () -> Unit,
    onThreeCloseAll: () -> Unit,
    onThreeToggleLight: (String) -> Unit,
    onThreeSetPaint: (Int, String) -> Unit,
    onThreeSetTextures: (Boolean, Boolean) -> Unit,
    onThreeToggleInspector: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onSetShowroomLighting: (ShowroomLighting) -> Unit,
    onToggleAutoOrbit: () -> Unit,
    onSetLodTier: (RenderLodTier) -> Unit,
    onImportSingleGlb: (Uri) -> Unit,
    onPickAssets: () -> Unit,
    onClearAssetPack: () -> Unit,
    onSetDemoScenario: (DemoScenario) -> Unit,
    onStartHold: (VehicleControlTarget, Boolean) -> Unit,
    onStopHold: (VehicleControlTarget) -> Unit,
    onDoubleTap: (VehicleControlTarget) -> Unit,
    onToggleDoorOrLight: (VehicleControlTarget) -> Unit,
    onApplyCabinPreset: (CabinQuickPreset) -> Unit
) {
    when (activeTab) {
        ShowroomTab.FINISH -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Official 2026 Geely Coolray Exterior Paint Swatches + Custom Hex
                var customHex by rememberSaveable { mutableStateOf("") }
                AutomotiveCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("2026 COOLRAY EXTERIOR PAINT", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${liveState.paintName}  #${liveState.paintHex.toString(16).padStart(6, '0').uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTelemetry
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CoolrayPaintSwatch.entries.forEach { swatch ->
                            val selected = liveState.paintHex == swatch.hex
                            LiquidGlassSurface(
                                onClick = { onThreeSetPaint(swatch.hex, swatch.label) },
                                variant = if (selected) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
                                shape = RoundedCornerShape(12.dp),
                                accentGlowColor = if (selected) Color(0xFF000000 or swatch.hex.toLong()) else null,
                                modifier = Modifier.testTag("paint_swatch_${swatch.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .background(Color(0xFF000000 or swatch.hex.toLong()), CircleShape)
                                    )
                                    Text(
                                        text = swatch.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customHex,
                            onValueChange = { customHex = it.take(7) },
                            placeholder = { Text("#RRGGBB exact code", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cleaned = customHex.trim().removePrefix("#")
                                val parsed = cleaned.toIntOrNull(16)
                                if (cleaned.length == 6 && parsed != null) {
                                    onThreeSetPaint(parsed, "Custom")
                                }
                            },
                            modifier = Modifier.heightIn(min = 50.dp)
                        ) {
                            Text("APPLY", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Cockpit Accent & Theme Profiles
                AutomotiveCard {
                    Text("COCKPIT ACCENT PROFILE", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BattleAccentPreset.entries.forEach { preset ->
                            val selected = accentPreset == preset
                            LiquidGlassSurface(
                                onClick = { onSelectProfile(preset.id) },
                                variant = if (selected) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
                                shape = RoundedCornerShape(16.dp),
                                accentGlowColor = if (selected) preset.accent else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_chip_${preset.id.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(modifier = Modifier.size(20.dp).background(Color(preset.bodyHex), CircleShape))
                                            Box(modifier = Modifier.size(20.dp).background(Color(preset.caliperHex), CircleShape))
                                        }
                                        Column {
                                            Text("${preset.label} EDITION", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = when (preset) {
                                                    BattleAccentPreset.BATTLE -> "Obsidian • Graphite • Battle Crimson"
                                                    BattleAccentPreset.ORIGINAL -> "Silver Frost • Cobalt Trim"
                                                    BattleAccentPreset.PURE -> "Glacier White • Pure Titanium"
                                                    BattleAccentPreset.NIGHT -> "Obsidian Stealth • Night Amber"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SlateTelemetry
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = preset.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ShowroomTab.STUDIO -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlbFilePickerCard(
                    importedFileName = preferences.importedGlbName ?: assetPackState.packLabel.takeIf { assetPackState.isInstalled },
                    importedSummary = preferences.importedGlbSummary ?: assetPackState.summaryLine.takeIf { assetPackState.isInstalled },
                    isImporting = assetPackState.isImporting,
                    importStatus = assetPackState.importStatus,
                    onGlbSelected = onImportSingleGlb,
                    onClearImported = onClearAssetPack
                )

                AutomotiveCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("GEELY COOLRAY ASSETS (.ZIP / .GLB / .BASIS)", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (assetPackState.isInstalled) {
                            "${assetPackState.packLabel}\n${assetPackState.summaryLine}"
                        } else {
                            "Select your Geely Coolray .zip archive (or all .glb & .basis files at once) from Android device storage. Saved locally so it auto-loads on every launch."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickAssets,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_glb_button")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = stringResource(R.string.cd_import_glb))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (assetPackState.isInstalled) "REPLACE .ZIP / .GLB" else "IMPORT .ZIP / .GLB", style = MaterialTheme.typography.labelMedium)
                        }
                        if (assetPackState.isInstalled) {
                            OutlinedButton(
                                onClick = onClearAssetPack,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear asset pack", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                AutomotiveCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WbIncandescent, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("ENVIRONMENT & TEXTURES", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShowroomLighting.entries.forEach { rig ->
                            FilterChip(
                                selected = preferences.showroomLighting == rig,
                                onClick = { onSetShowroomLighting(rig) },
                                label = { Text(rig.label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Geely .basis Textures", style = MaterialTheme.typography.titleSmall)
                            Text("Screen, seats, IP, headliner & alloy normal maps", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                        }
                        Switch(
                            checked = liveState.geelyTexturesOn,
                            onCheckedChange = { onThreeSetTextures(it, liveState.bakedAoOn) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Baked AO (Beta)", style = MaterialTheme.typography.titleSmall)
                            Text("Ambient occlusion map on body & wheels", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                        }
                        Switch(
                            checked = liveState.bakedAoOn,
                            onCheckedChange = { onThreeSetTextures(liveState.geelyTexturesOn, it) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoMode, contentDescription = null, tint = SlateTelemetry, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Turntable Auto-Orbit", style = MaterialTheme.typography.titleSmall)
                                Text("Slow showcase rotation", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                            }
                        }
                        Switch(checked = autoOrbit, onCheckedChange = { onToggleAutoOrbit() })
                    }

                    if (useThreeEngine) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onThreeToggleInspector,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (inspectorOpen) "HIDE MATERIAL EDITOR & HINGE TUNER" else "OPEN MATERIAL EDITOR & HINGE TUNER",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("FILAMENT FALLBACK LOD", style = MaterialTheme.typography.labelMedium, color = SlateTelemetry)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RenderLodTier.entries.forEach { tier ->
                            FilterChip(
                                selected = preferences.lodTier == tier,
                                onClick = { onSetLodTier(tier) },
                                label = { Text("${tier.label} (${tier.targetFps} FPS)", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        ShowroomTab.CONTROLS -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (useThreeEngine) {
                    AutomotiveCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("OPEN / CLOSE PARTS", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (liveState.carLoaded) "TAP CAR OR BUTTONS" else "IMPORT .ZIP FIRST",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (liveState.carLoaded) StatusVerified else SlateTelemetry
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShowroomPartToggleButton("Door FL", liveState.doorFL, enabled = liveState.hasDoorFL) { onThreeTogglePart("door:FL") }
                            ShowroomPartToggleButton("Door FR", liveState.doorFR, enabled = liveState.hasDoorFR) { onThreeTogglePart("door:FR") }
                            ShowroomPartToggleButton("Door RL", liveState.doorRL, enabled = liveState.hasDoorRL) { onThreeTogglePart("door:RL") }
                            ShowroomPartToggleButton("Door RR", liveState.doorRR, enabled = liveState.hasDoorRR) { onThreeTogglePart("door:RR") }
                            ShowroomPartToggleButton("Tailgate", liveState.tailgateOpen, enabled = liveState.hasTailgateClips) { onThreeTogglePart("tail") }
                            ShowroomPartToggleButton("Sunroof", liveState.sunroofOpen, enabled = liveState.hasSunroofClips) { onThreeTogglePart("sun") }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassSurface(
                                onClick = onThreeOpenAll,
                                variant = LiquidGlassVariant.REFRACTIVE_TILE,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("OPEN ALL", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            LiquidGlassSurface(
                                onClick = onThreeCloseAll,
                                variant = LiquidGlassVariant.REFRACTIVE_TILE,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("CLOSE ALL", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    AutomotiveCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.LightMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("VEHICLE LIGHTING & BLOOM", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShowroomPartToggleButton("Headlights", liveState.headlightsOn, enabled = liveState.carLoaded, modifier = Modifier.weight(1f)) { onThreeToggleLight("head") }
                            ShowroomPartToggleButton("Taillights", liveState.taillightsOn, enabled = liveState.carLoaded, modifier = Modifier.weight(1f)) { onThreeToggleLight("tail") }
                            ShowroomPartToggleButton("Strips", liveState.stripsOn, enabled = liveState.carLoaded, modifier = Modifier.weight(1f)) { onThreeToggleLight("strip") }
                        }
                    }

                    if (liveState.lastLog.isNotBlank()) {
                        AutomotiveCard {
                            Text("3D ENGINE TELEMETRY", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(liveState.lastLog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    AutomotiveCard(
                        borderColor = when (lastControlState) {
                            ControlActionState.BLOCKED_SAFETY_INTERLOCK -> StatusFault
                            ControlActionState.DEMO_SIMULATED -> StatusDemo.copy(alpha = 0.6f)
                            else -> HairlineBorder
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ARTICULATED 3D CONTROLS", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = lastControlState.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (lastControlState) {
                                    ControlActionState.BLOCKED_SAFETY_INTERLOCK -> StatusFault
                                    ControlActionState.DEMO_SIMULATED -> StatusDemo
                                    else -> SlateTelemetry
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = lastControlNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTelemetry,
                            modifier = Modifier.testTag("control_feedback_note")
                        )

                        if (isDemo) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DemoScenario.entries.forEach { scenario ->
                                    FilterChip(
                                        selected = demoScenario == scenario,
                                        onClick = { onSetDemoScenario(scenario) },
                                        label = { Text(scenario.label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("demo_scenario_${scenario.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CabinQuickPreset.entries.forEach { preset ->
                                LiquidGlassSurface(
                                    onClick = { onApplyCabinPreset(preset) },
                                    variant = LiquidGlassVariant.REFRACTIVE_TILE,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("cabin_preset_${preset.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp)) {
                                        Text(preset.label.uppercase(), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShowroomPartToggleButton(if (driverDoor) "L-OPEN" else "L-DOOR", driverDoor, enabled = true, modifier = Modifier.weight(1f)) {
                                onToggleDoorOrLight(VehicleControlTarget.DRIVER_DOOR)
                            }
                            ShowroomPartToggleButton(if (passengerDoor) "R-OPEN" else "R-DOOR", passengerDoor, enabled = true, modifier = Modifier.weight(1f)) {
                                onToggleDoorOrLight(VehicleControlTarget.PASSENGER_DOOR)
                            }
                            ShowroomPartToggleButton(if (headlights) "LED ON" else "LED OFF", headlights, enabled = true, modifier = Modifier.weight(1f)) {
                                onToggleDoorOrLight(VehicleControlTarget.HEADLIGHTS)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        val modeTag = if (isDemo) "DEMO SIMULATED" else "VISUAL PREVIEW ONLY"
                        HoldMoveApertureCard(
                            title = "Panoramic Sunroof (Toit Ouvrant)",
                            openPercent = sunroof,
                            stageLabel = CoolrayVehicleInterfaceSpec.formatSunroofStage(sunroof),
                            modeTag = modeTag,
                            isDemoMode = isDemo,
                            testTagPrefix = "panoramic_sunroof",
                            onHoldStart = { open -> onStartHold(VehicleControlTarget.PANORAMIC_SUNROOF, open) },
                            onHoldStop = { onStopHold(VehicleControlTarget.PANORAMIC_SUNROOF) },
                            onDoubleTapFull = { onDoubleTap(VehicleControlTarget.PANORAMIC_SUNROOF) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HoldMoveApertureCard(
                            title = "Front-Left Window",
                            openPercent = flWindow,
                            modeTag = modeTag,
                            isDemoMode = isDemo,
                            testTagPrefix = "front_left_window",
                            onHoldStart = { open -> onStartHold(VehicleControlTarget.FRONT_LEFT_WINDOW, open) },
                            onHoldStop = { onStopHold(VehicleControlTarget.FRONT_LEFT_WINDOW) },
                            onDoubleTapFull = { onDoubleTap(VehicleControlTarget.FRONT_LEFT_WINDOW) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HoldMoveApertureCard(
                            title = "Front-Right Window",
                            openPercent = frWindow,
                            modeTag = modeTag,
                            isDemoMode = isDemo,
                            testTagPrefix = "front_right_window",
                            onHoldStart = { open -> onStartHold(VehicleControlTarget.FRONT_RIGHT_WINDOW, open) },
                            onHoldStop = { onStopHold(VehicleControlTarget.FRONT_RIGHT_WINDOW) },
                            onDoubleTapFull = { onDoubleTap(VehicleControlTarget.FRONT_RIGHT_WINDOW) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HoldMoveApertureCard(
                            title = "Rear-Left Window",
                            openPercent = rlWindow,
                            modeTag = modeTag,
                            isDemoMode = isDemo,
                            testTagPrefix = "rear_left_window",
                            onHoldStart = { open -> onStartHold(VehicleControlTarget.REAR_LEFT_WINDOW, open) },
                            onHoldStop = { onStopHold(VehicleControlTarget.REAR_LEFT_WINDOW) },
                            onDoubleTapFull = { onDoubleTap(VehicleControlTarget.REAR_LEFT_WINDOW) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HoldMoveApertureCard(
                            title = "Rear-Right Window",
                            openPercent = rrWindow,
                            modeTag = modeTag,
                            isDemoMode = isDemo,
                            testTagPrefix = "rear_right_window",
                            onHoldStart = { open -> onStartHold(VehicleControlTarget.REAR_RIGHT_WINDOW, open) },
                            onHoldStop = { onStopHold(VehicleControlTarget.REAR_RIGHT_WINDOW) },
                            onDoubleTapFull = { onDoubleTap(VehicleControlTarget.REAR_RIGHT_WINDOW) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowroomPartToggleButton(
    label: String,
    active: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    LiquidGlassSurface(
        onClick = if (enabled) onClick else null,
        variant = if (active) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
        shape = RoundedCornerShape(12.dp),
        accentGlowColor = if (active) MaterialTheme.colorScheme.primary else null,
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(
                        color = when {
                            !enabled -> SlateTelemetry.copy(alpha = 0.35f)
                            active -> StatusVerified
                            else -> SlateTelemetry
                        },
                        shape = CircleShape
                    )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else SlateTelemetry.copy(alpha = 0.45f)
            )
        }
    }
}
