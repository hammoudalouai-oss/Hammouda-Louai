package com.hammoudalouai.coolraybattle

import com.hammoudalouai.coolraybattle.core.Capability
import com.hammoudalouai.coolraybattle.core.CapabilityState
import com.hammoudalouai.coolraybattle.core.ModuleRegistry
import com.hammoudalouai.coolraybattle.core.RegisteredModule
import com.hammoudalouai.coolraybattle.core.ai.AiModelRegistry
import com.hammoudalouai.coolraybattle.core.ai.AiWorkloadSlot
import com.hammoudalouai.coolraybattle.core.branding.CreatorBranding
import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityDetector
import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityStatus
import com.hammoudalouai.coolraybattle.core.capabilities.ConnectedInterfaceState
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.registry.BattleModuleRegistry
import com.hammoudalouai.coolraybattle.core.registry.ModuleAvailability
import com.hammoudalouai.coolraybattle.core.telemetry.ControlActionState
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.TelemetryDomain
import com.hammoudalouai.coolraybattle.data.local.BattleLocalRepository
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.data.local.VerifiedMaintenanceEntity
import com.hammoudalouai.coolraybattle.garage3d.ActiveGpuLod
import com.hammoudalouai.coolraybattle.garage3d.AdaptiveLodGovernor
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayGltfTwinBuilder
import com.hammoudalouai.coolraybattle.garage3d.FilamentMsaaQuality
import com.hammoudalouai.coolraybattle.garage3d.FilamentShadowQuality
import com.hammoudalouai.coolraybattle.garage3d.FramePacingTier
import com.hammoudalouai.coolraybattle.garage3d.GlInputCommand
import com.hammoudalouai.coolraybattle.garage3d.GlInputEventBuffer
import com.hammoudalouai.coolraybattle.garage3d.GlbAssetInspector
import com.hammoudalouai.coolraybattle.garage3d.PerformanceManager
import com.hammoudalouai.coolraybattle.garage3d.PerformanceSnapshot
import com.hammoudalouai.coolraybattle.garage3d.RenderQualityAdapter
import com.hammoudalouai.coolraybattle.garage3d.ThermalLoad
import com.hammoudalouai.coolraybattle.ui.screens.GarageStatsFormatter
import com.hammoudalouai.coolraybattle.ui.theme.BattleCrimson
import com.hammoudalouai.coolraybattle.ui.theme.CoolrayBattleDarkColorScheme
import com.hammoudalouai.coolraybattle.ui.theme.CoolrayShapes
import com.hammoudalouai.coolraybattle.ui.theme.Graphite
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassTokens
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoScenario
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoVehicleRepository
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import com.hammoudalouai.coolraybattle.vehicle.gateway.CabinQuickPreset
import com.hammoudalouai.coolraybattle.vehicle.gateway.CoolrayVehicleInterfaceSpec
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure JVM Milestone 1 verification suite — runs deterministically offline without
 * requiring remote Robolectric SDK jar downloads.
 */
class CoolrayBattleFoundationTest {

    @Test
    fun officialCreatorBrandingAndApplicationIdInvariantsHold() {
        assertEquals("com.hammoudalouai.coolraybattle", BuildConfig.APPLICATION_ID)
        assertEquals("HAMMOUDA LOUAI", CreatorBranding.CREATOR_IDENTITY)
        assertEquals("DESIGNED & DEVELOPED BY HAMMOUDA LOUAI", CreatorBranding.ATTRIBUTION_LINE)
    }

    @Test
    fun obdConnectionNeverAssumesWindowsSunroofOrAdasSupported() {
        val device = DeviceTelemetrySnapshot(
            hasBluetoothAdapter = true,
            bluetoothPermissionGranted = true
        )
        val obdOnly = ConnectedInterfaceState(
            obdAdapterConnected = true,
            obdAdapterName = "Vgate iCar Pro",
            obdSupportedPidsVerified = true,
            oemFlymeGatewayConnected = false
        )

        val caps = CapabilityDetector.evaluateAll(device, obdOnly)
        assertEquals(CapabilityStatus.SUPPORTED, caps[VehicleFeature.OBD_POWERTRAIN_PIDS]?.status)
        assertEquals(CapabilityStatus.SUPPORTED, caps[VehicleFeature.OBD_DTC_SCANNER]?.status)
        assertEquals(CapabilityStatus.UNSUPPORTED, caps[VehicleFeature.WINDOWS_CONTROL]?.status)
        assertEquals(CapabilityStatus.UNSUPPORTED, caps[VehicleFeature.SUNROOF_CONTROL]?.status)
        assertEquals(CapabilityStatus.UNSUPPORTED, caps[VehicleFeature.CAMERA_360_540]?.status)
        assertEquals(CapabilityStatus.UNSUPPORTED, caps[VehicleFeature.ADAS_OBJECT_TRACKS]?.status)
    }

    @Test
    fun demoModeIsQuarantinedAndStopsImmediatelyOnDisable() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val demoRepo = DemoVehicleRepository(dispatcher)

        assertFalse(demoRepo.isEnabled.value)
        assertNull(demoRepo.telemetry.value)

        demoRepo.enable(DemoScenario.CRUISING_HIGHWAY)
        assertTrue(demoRepo.isEnabled.value)
        val snap = demoRepo.telemetry.value
        assertNotNull(snap)
        assertTrue(snap!!.isSimulated)
        assertEquals(TelemetryDomain.VEHICLE_DEMO_SIMULATED, snap.domain)

        // Parked-only lighting interlock blocks headlights while simulated car is moving
        demoRepo.toggleDoorOrLight(VehicleControlTarget.HEADLIGHTS)
        assertEquals(ControlActionState.BLOCKED_SAFETY_INTERLOCK, demoRepo.telemetry.value?.lastControlState)

        // Front-Right Window double-tap full toggle works cleanly in Demo Mode
        demoRepo.doubleTapFullToggle(VehicleControlTarget.FRONT_RIGHT_WINDOW)
        assertEquals(1f, demoRepo.telemetry.value?.frontRightWindowOpenPct ?: 0f, 0.01f)

        // Disabling Demo Mode immediately stops emissions and clears snapshot
        demoRepo.disable()
        assertFalse(demoRepo.isEnabled.value)
        assertNull(demoRepo.telemetry.value)
    }

    @Test
    fun exportedConfigurationJsonIncludesOfficialCreatorAttribution() {
        val sampleRecords = listOf(
            VerifiedMaintenanceEntity(
                id = 1L,
                category = "Oil Change",
                title = "Castrol 5W-30 + Filter",
                odometerKm = 156000,
                brand = "Castrol",
                specification = "5W-30",
                costDzd = 9500,
                notes = "Verified entry"
            )
        )
        val exportJson = BattleLocalRepository.formatExportJson(
            activeProfileId = "BATTLE",
            renderMode = "INTERACTIVE_3D_PROXY",
            lodTier = "HOME_LOD",
            records = sampleRecords
        )
        assertTrue(exportJson.contains("HAMMOUDA LOUAI"))
        assertTrue(exportJson.contains("DESIGNED & DEVELOPED BY HAMMOUDA LOUAI"))
        assertTrue(exportJson.contains("com.hammoudalouai.coolraybattle"))
        assertTrue(exportJson.contains("Castrol 5W-30 + Filter"))
    }

    @Test
    fun glbBinaryAssetInspectorValidatesGltf2AndRejectsMalformedFiles() {
        val invalid = GlbAssetInspector.inspectBytes(byteArrayOf(1, 2, 3, 4))
        assertFalse(invalid.isValidGlb)

        val jsonPayload = """{"asset":{"version":"2.0"},"meshes":[{"name":"CoolrayBody"}],"nodes":[{"name":"FrontRightWindow"},{"name":"PanoramicSunroof"}],"materials":[{"name":"PearlWhite"}]}"""
            .toByteArray(Charsets.UTF_8)
        val paddedLen = (jsonPayload.size + 3) and 3.inv()
        val buf = ByteBuffer.allocate(20 + paddedLen).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(0x46546C67) // glTF
        buf.putInt(2)          // version 2
        buf.putInt(20 + paddedLen)
        buf.putInt(paddedLen)
        buf.putInt(0x4E4F534A) // JSON
        buf.put(jsonPayload)
        while (buf.hasRemaining()) buf.put(' '.code.toByte())

        val valid = GlbAssetInspector.inspectBytes(buf.array())
        assertTrue(valid.isValidGlb)
        assertEquals(1, valid.meshCount)
        assertEquals(2, valid.nodeCount)
        assertTrue(valid.detectedArticulatedParts.contains("FrontRightWindow"))
        assertTrue(valid.detectedArticulatedParts.contains("PanoramicSunroof"))
    }

    @Test
    fun aiModelRegistryResolvesOfflineFallbackWhenCloudNotProvisioned() {
        val offlineChain = AiModelRegistry.resolveExecutionChain(
            slot = AiWorkloadSlot.GENERAL_MULTIMODAL,
            overrides = emptyMap(),
            cloudProvisioned = false
        )
        assertEquals(listOf("offline_local_command_engine"), offlineChain)

        val cloudChain = AiModelRegistry.resolveExecutionChain(
            slot = AiWorkloadSlot.DEEP_REASONING,
            overrides = emptyMap(),
            cloudProvisioned = true
        )
        assertEquals("gemini-4-argon", cloudChain.first())
        assertTrue(cloudChain.contains("gemini-3.8-flash"))
    }

    @Test
    fun moduleRegistryIsolatesIndividualFaultsWithoutAffectingUniversalCore() {
        val registry = BattleModuleRegistry()
        registry.reportModuleFault("digital_garage_3d", "Simulated GPU context loss")

        val garage = registry.modules.value.first { it.descriptor.id == "digital_garage_3d" }
        val home = registry.modules.value.first { it.descriptor.id == "home_launcher" }

        assertEquals(ModuleAvailability.ISOLATED_FAULT, garage.availability)
        assertEquals(ModuleAvailability.ACTIVE, home.availability)
    }

    @Test
    fun baseModuleRegistrySupportsCapabilityReportingAndCrashIsolation() {
        val registry: ModuleRegistry = BattleModuleRegistry()

        val obdCap = Capability(
            id = "obd_elm327",
            name = "ELM327 Powertrain PIDs",
            state = CapabilityState.Disconnected,
            interfaceSource = "Bluetooth ELM327",
            detail = "No adapter paired"
        )
        val windowsCap = Capability(
            id = "oem_windows",
            name = "OEM Power Windows",
            state = CapabilityState.Unsupported,
            interfaceSource = "Generic OBD-II",
            detail = "Not exposed via generic OBD-II"
        )

        registry.registerModule(
            RegisteredModule(
                id = "custom_obd_probe",
                name = "OBD-II Probe",
                hardwareRequirements = listOf("Bluetooth ELM327"),
                fallbackBehavior = "Report Disconnected cleanly",
                capabilities = listOf(obdCap, windowsCap)
            )
        )

        assertTrue(registry.getCapability("obd_elm327")!!.isDisconnected)
        assertTrue(registry.getCapability("oem_windows")!!.isUnsupported)

        registry.reportCapability(obdCap.copy(state = CapabilityState.Supported))
        assertTrue(registry.getCapability("obd_elm327")!!.isSupported)

        val fallbackResult = registry.runIsolated(
            moduleId = "custom_obd_probe",
            fallback = { "SAFE_FALLBACK" }
        ) {
            throw IllegalStateException("Simulated Bluetooth socket failure")
        }

        assertEquals("SAFE_FALLBACK", fallbackResult)
        assertEquals("Simulated Bluetooth socket failure", registry.getFaultFor("custom_obd_probe"))
        assertTrue(registry.getModule("custom_obd_probe")!!.isFaultIsolated)
        assertFalse(registry.getModule("home_launcher")!!.isFaultIsolated)
    }

    @Test
    fun themeTokensAndMaterial3SchemeMatchAutomotivePalette() {
        assertEquals(Color(0xFF0A0A0A), Obsidian)
        assertEquals(Color(0xFF1F1F1F), Graphite)
        assertEquals(Color(0xFFB22222), BattleCrimson)

        assertEquals(Obsidian, CoolrayBattleDarkColorScheme.background)
        assertEquals(Graphite, CoolrayBattleDarkColorScheme.surface)
        assertEquals(BattleCrimson, CoolrayBattleDarkColorScheme.primary)
        assertNotNull(CoolrayShapes.medium)
    }

    @Test
    fun liquidGlassThemeTokensEnforceLayeredDepthBlurAndInnerGlows() {
        val tokens = LiquidGlassTokens()

        // Semi-transparent glass layers stay strictly translucent (< 1.0f)
        assertTrue(tokens.frostedPanel.fillTopAlpha in 0.2f..0.9f)
        assertTrue(tokens.floatingCapsule.fillTopAlpha in 0.2f..0.9f)
        assertTrue(tokens.modalOverlay.fillBottomAlpha in 0.5f..0.95f)

        // Progressive layered depth & backdrop blur hierarchy: Panel < Tile < Capsule < Modal
        assertTrue(tokens.frostedPanel.shadowElevation < tokens.refractiveTile.shadowElevation)
        assertTrue(tokens.refractiveTile.shadowElevation < tokens.floatingCapsule.shadowElevation)
        assertTrue(tokens.floatingCapsule.shadowElevation < tokens.modalOverlay.shadowElevation)
        assertTrue(tokens.frostedPanel.backdropBlurRadius < tokens.floatingCapsule.backdropBlurRadius)
        assertTrue(tokens.floatingCapsule.backdropBlurRadius < tokens.modalOverlay.backdropBlurRadius)

        // Subtle inner glows & specular refraction configured on all layers
        assertTrue(tokens.frostedPanel.innerGlowAlpha > 0f)
        assertTrue(tokens.agenticGlow.innerGlowAlpha > tokens.frostedPanel.innerGlowAlpha)
        assertTrue(tokens.modalBackdropBlurRadius.value > 0f)
    }

    @Test
    fun coolrayInterfaceSpecEnforcesParkedInterlocksAndSunroofStages() {
        val doorWhileMoving = CoolrayVehicleInterfaceSpec.validateActuation(
            target = VehicleControlTarget.DRIVER_DOOR,
            isParkedConfirmed = false,
            speedKmh = 42f
        )
        assertFalse(doorWhileMoving.allowed)

        val doorWhenParked = CoolrayVehicleInterfaceSpec.validateActuation(
            target = VehicleControlTarget.PASSENGER_DOOR,
            isParkedConfirmed = true,
            speedKmh = 0f
        )
        assertTrue(doorWhenParked.allowed)

        val windowWhileMoving = CoolrayVehicleInterfaceSpec.validateActuation(
            target = VehicleControlTarget.REAR_LEFT_WINDOW,
            isParkedConfirmed = false,
            speedKmh = 68f
        )
        assertTrue(windowWhileMoving.allowed)

        assertEquals("CLOSED", CoolrayVehicleInterfaceSpec.formatSunroofStage(0f))
        assertTrue(CoolrayVehicleInterfaceSpec.formatSunroofStage(0.22f).startsWith("TILT VENT"))
        assertTrue(CoolrayVehicleInterfaceSpec.formatSunroofStage(0.65f).startsWith("SLIDE OPEN"))
        assertEquals("FULL OPEN (100%)", CoolrayVehicleInterfaceSpec.formatSunroofStage(1f))
    }

    @Test
    fun glInputEventBufferCoalescesContinuousGesturesAndRespectsReset() {
        val buffer = GlInputEventBuffer()
        buffer.enqueue(GlInputCommand.DragOrbit(10f, -4f))
        buffer.enqueue(GlInputCommand.DragOrbit(15f, 6f))
        buffer.enqueue(GlInputCommand.PinchZoom(1.1f))
        buffer.enqueue(GlInputCommand.PinchZoom(1.2f))

        var draggedDx = 0f
        var draggedDy = 0f
        var zoomed = 1f
        buffer.drainAndApply(
            onDrag = { dx, dy -> draggedDx = dx; draggedDy = dy },
            onZoom = { z -> zoomed = z },
            onCameraPreset = {},
            onResetHero = {},
            onAutoOrbit = {},
            onRequestedLod = {}
        )
        assertEquals(25f, draggedDx, 0.001f)
        assertEquals(2f, draggedDy, 0.001f)
        assertEquals(1.32f, zoomed, 0.001f)

        var resetCalled = false
        buffer.enqueue(GlInputCommand.DragOrbit(50f, 50f))
        buffer.enqueue(GlInputCommand.ResetCameraToHero)
        draggedDx = 0f
        buffer.drainAndApply(
            onDrag = { dx, _ -> draggedDx = dx },
            onZoom = {},
            onCameraPreset = {},
            onResetHero = { resetCalled = true },
            onAutoOrbit = {},
            onRequestedLod = {}
        )
        assertTrue(resetCalled)
        assertEquals(0f, draggedDx, 0.001f)
    }

    @Test
    fun adaptiveLodGovernorDownshiftsUnderLoadAndRecoversWhenSmooth() {
        val gov = AdaptiveLodGovernor()
        gov.setRequestedTier(RenderLodTier.SHOWROOM_LOD)
        assertEquals(ActiveGpuLod.HIGH, gov.currentLod())

        // Simulate sustained heavy frames (>25ms EMA)
        repeat(40) { gov.recordFrameTimeMs(38f) }
        assertTrue(gov.currentLod() == ActiveGpuLod.MEDIUM || gov.currentLod() == ActiveGpuLod.LOW)

        // Simulate sustained smooth 60 FPS frames (8ms) -> recovers back to HIGH
        repeat(180) { gov.recordFrameTimeMs(8f) }
        assertEquals(ActiveGpuLod.HIGH, gov.currentLod())
    }

    @Test
    fun demoCabinQuickPresetsSynchronizeAllWindowsSunroofAndDoors() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val demoRepo = DemoVehicleRepository(dispatcher)
        demoRepo.enable(DemoScenario.PARKED_SHOWROOM)

        demoRepo.applyCabinPreset(CabinQuickPreset.VENT_CABIN)
        assertEquals(CoolrayVehicleInterfaceSpec.SUNROOF_TILT_THRESHOLD, demoRepo.telemetry.value!!.sunroofOpenPct, 0.001f)
        assertEquals(0.18f, demoRepo.telemetry.value!!.frontLeftWindowOpenPct, 0.001f)

        demoRepo.applyCabinPreset(CabinQuickPreset.OPEN_ALL)
        assertEquals(1f, demoRepo.telemetry.value!!.sunroofOpenPct, 0.001f)
        assertEquals(1f, demoRepo.telemetry.value!!.rearLeftWindowOpenPct, 0.001f)
        assertEquals(1f, demoRepo.telemetry.value!!.rearRightWindowOpenPct, 0.001f)

        demoRepo.toggleDoorOrLight(VehicleControlTarget.DRIVER_DOOR)
        assertTrue(demoRepo.telemetry.value!!.driverDoorOpen)

        demoRepo.applyCabinPreset(CabinQuickPreset.CLOSE_ALL)
        assertEquals(0f, demoRepo.telemetry.value!!.sunroofOpenPct, 0.001f)
        assertEquals(0f, demoRepo.telemetry.value!!.frontLeftWindowOpenPct, 0.001f)
        assertFalse(demoRepo.telemetry.value!!.driverDoorOpen)

        demoRepo.disable()
    }

    @Test
    fun coolrayGltfTwinBuilderProducesValidMultiLodGlbAssets() {
        val highBytes = CoolrayGltfTwinBuilder.buildGlbBytes(ActiveGpuLod.HIGH)
        val medBytes = CoolrayGltfTwinBuilder.buildGlbBytes(ActiveGpuLod.MEDIUM)
        val lowBytes = CoolrayGltfTwinBuilder.buildGlbBytes(ActiveGpuLod.LOW)

        val highInspect = GlbAssetInspector.inspectBytes(highBytes)
        val medInspect = GlbAssetInspector.inspectBytes(medBytes)
        val lowInspect = GlbAssetInspector.inspectBytes(lowBytes)

        assertTrue(highInspect.isValidGlb)
        assertTrue(medInspect.isValidGlb)
        assertTrue(lowInspect.isValidGlb)
        assertTrue("HIGH LOD binary should exceed LOW LOD binary size", highBytes.size > lowBytes.size)
        assertTrue(highInspect.detectedArticulatedParts.contains(CoolrayGltfTwinBuilder.NODE_SUNROOF_PIVOT))
        assertTrue(highInspect.detectedArticulatedParts.contains(CoolrayGltfTwinBuilder.NODE_DRIVER_DOOR_PIVOT))
        assertTrue(highInspect.detectedArticulatedParts.contains(CoolrayGltfTwinBuilder.NODE_FL_WINDOW))
    }

    @Test
    fun performanceManagerMonitorsFramePacingAndThermalState() {
        val manager = PerformanceManager()

        // Smooth 60 FPS consecutive samples stay SMOOTH_60 with 16ms cadence
        var ts = 1_000_000_000L
        repeat(12) {
            ts += 16_600_000L
            manager.recordFrameSample(ts, renderWorkMs = 9.5f)
        }
        assertEquals(FramePacingTier.SMOOTH_60, manager.snapshot.value.framePacingTier)
        assertEquals(ThermalLoad.NOMINAL, manager.snapshot.value.thermalLoad)

        // Long idle pause (>150ms) does not cause false jank
        ts += 600_000_000L
        manager.recordFrameSample(ts, renderWorkMs = 10.0f)
        assertEquals(FramePacingTier.SMOOTH_60, manager.snapshot.value.framePacingTier)

        // Sustained slow frames trigger CONSTRAINED pacing and throttle cadence to 30 FPS
        repeat(20) {
            ts += 36_000_000L
            manager.recordFrameSample(ts, renderWorkMs = 34.0f)
        }
        assertEquals(FramePacingTier.CONSTRAINED, manager.snapshot.value.framePacingTier)
        assertTrue(manager.snapshot.value.recommendedMinFrameIntervalNs >= 32_000_000L)

        // Severe thermal load enforces 30 FPS pacing even after pacing history resets
        manager.resetPacingHistory()
        val severeSnap = manager.updateThermalLoad(ThermalLoad.SEVERE)
        assertEquals(ThermalLoad.SEVERE, severeSnap.thermalLoad)
        assertTrue(severeSnap.recommendedMinFrameIntervalNs >= 32_000_000L)
    }

    @Test
    fun renderQualityAdapterScalesShadowsAndMsaaByThermalLoad() {
        val adapter = RenderQualityAdapter()

        // Cool + fast Showroom headroom -> 4x MSAA + PCF shadows
        val ultra = adapter.resolveProfile(
            snapshot = PerformanceSnapshot(
                thermalLoad = ThermalLoad.NOMINAL,
                framePacingTier = FramePacingTier.SMOOTH_60,
                emaFrameTimeMs = 10.0f
            ),
            requestedLod = RenderLodTier.SHOWROOM_LOD
        )
        assertEquals(FilamentMsaaQuality.MSAA_4X, ultra.msaaQuality)
        assertEquals(FilamentShadowQuality.PCF_HIGH, ultra.shadowQuality)
        assertTrue(ultra.shadowsEnabled)

        // Cool + standard 60Hz headroom -> 2x MSAA + VSM shadows
        val high = adapter.resolveProfile(
            snapshot = PerformanceSnapshot(
                thermalLoad = ThermalLoad.NOMINAL,
                framePacingTier = FramePacingTier.SMOOTH_60,
                emaFrameTimeMs = 15.0f
            ),
            requestedLod = RenderLodTier.SHOWROOM_LOD
        )
        assertEquals(FilamentMsaaQuality.MSAA_2X, high.msaaQuality)
        assertEquals(FilamentShadowQuality.VSM_BALANCED, high.shadowQuality)

        // Light thermal load -> drops MSAA to FXAA
        val balanced = adapter.resolveProfile(
            snapshot = PerformanceSnapshot(
                thermalLoad = ThermalLoad.LIGHT,
                framePacingTier = FramePacingTier.SMOOTH_60
            ),
            requestedLod = RenderLodTier.SHOWROOM_LOD
        )
        assertEquals(FilamentMsaaQuality.FXAA_ONLY, balanced.msaaQuality)
        assertEquals(FilamentShadowQuality.VSM_BALANCED, balanced.shadowQuality)

        // Moderate thermal load -> shadows OFF and MSAA OFF
        val perf = adapter.resolveProfile(
            snapshot = PerformanceSnapshot(
                thermalLoad = ThermalLoad.MODERATE,
                framePacingTier = FramePacingTier.SMOOTH_60
            ),
            requestedLod = RenderLodTier.SHOWROOM_LOD
        )
        assertEquals(FilamentMsaaQuality.OFF, perf.msaaQuality)
        assertEquals(FilamentShadowQuality.OFF, perf.shadowQuality)
        assertFalse(perf.shadowsEnabled)

        // Severe thermal load -> shadows OFF, MSAA OFF, LOW LOD cap
        val thermalSafe = adapter.resolveProfile(
            snapshot = PerformanceSnapshot(
                thermalLoad = ThermalLoad.SEVERE,
                framePacingTier = FramePacingTier.SMOOTH_60
            ),
            requestedLod = RenderLodTier.SHOWROOM_LOD
        )
        assertEquals(FilamentMsaaQuality.OFF, thermalSafe.msaaQuality)
        assertEquals(FilamentShadowQuality.OFF, thermalSafe.shadowQuality)
        assertEquals(ActiveGpuLod.LOW, thermalSafe.maxAllowedLod)
    }

    @Test
    fun coolrayAssetPackManagerSanitizesAndClassifiesGeelyAssets() {
        // Blocks directory traversal and hidden files
        assertNull(CoolrayAssetPackManager.sanitizeFilename("../evil.glb"))
        assertNull(CoolrayAssetPackManager.sanitizeFilename(".hidden.glb"))
        assertNull(CoolrayAssetPackManager.sanitizeFilename(".."))

        // Strips zip folder prefixes cleanly and preserves valid Geely asset filenames
        assertEquals("Geely_Coolray.glb", CoolrayAssetPackManager.sanitizeFilename("assets/models/Geely_Coolray.glb"))
        assertEquals("Coolray_TC_k.glb", CoolrayAssetPackManager.sanitizeFilename("nested\\Coolray_TC_k.glb"))
        assertEquals("5_44589_carpaint.basis", CoolrayAssetPackManager.sanitizeFilename("textures/5_44589_carpaint.basis"))

        // Strict supported extension whitelist (.glb and .basis only)
        assertTrue(CoolrayAssetPackManager.isSupportedAssetFile("Geely_Coolray.glb"))
        assertTrue(CoolrayAssetPackManager.isSupportedAssetFile("5_44589_normal.BASIS"))
        assertFalse(CoolrayAssetPackManager.isSupportedAssetFile("notes.txt"))
        assertFalse(CoolrayAssetPackManager.isSupportedAssetFile("script.js"))

        // Strips numeric prefix for Geely OEM filename matching
        assertEquals("geely_coolray.glb", CoolrayAssetPackManager.normalizeAssetName("1_Geely_Coolray.glb"))
        assertEquals("coolray_hm_k.glb", CoolrayAssetPackManager.normalizeAssetName("03_Coolray_HM_k.glb"))

        // Guarantees safe .glb filename when imported via ActivityResultContracts.GetContent()
        assertEquals("Geely_Coolray.glb", CoolrayAssetPackManager.ensureGlbExtension("Geely_Coolray.glb"))
        assertEquals("coolray_2026.glb", CoolrayAssetPackManager.ensureGlbExtension("document/coolray_2026"))
        assertEquals("coolray_model.glb", CoolrayAssetPackManager.ensureGlbExtension("../bad_path"))
    }

    @Test
    fun garageStatsFormatterReportsHonestPlaceholdersAndLiveValues() {
        // Disconnected standalone state: never fabricates car telemetry
        val offlineItems = GarageStatsFormatter.buildTelemetryItems(null)
        assertEquals(6, offlineItems.size)
        assertTrue(offlineItems.all { it.value == "--" })

        // Connected/Demo telemetry formats numeric vehicle stats cleanly
        val liveSnap = com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot(
            domain = TelemetryDomain.VEHICLE_DEMO_SIMULATED,
            sourceLabel = "Demo",
            isSimulated = true,
            speedKmh = 84.6f,
            engineRpm = 2450,
            coolantTempC = 89,
            boostKpa = 125f,
            fuelLevelPercent = 72,
            vehicleBatteryVolts = 14.1f,
            gearPosition = "D5",
            isParkedConfirmed = false,
            frontLeftWindowOpenPct = 0f,
            frontRightWindowOpenPct = 0f,
            rearLeftWindowOpenPct = 0f,
            rearRightWindowOpenPct = 0f,
            sunroofOpenPct = 0f,
            driverDoorOpen = false,
            passengerDoorOpen = false,
            headlightsOn = true,
            lastControlState = ControlActionState.DEMO_SIMULATED,
            lastControlNote = "Cruising",
            timestampMs = System.currentTimeMillis()
        )
        val liveItems = GarageStatsFormatter.buildTelemetryItems(liveSnap).associateBy { it.key }
        assertEquals("85", liveItems["speed"]?.value)
        assertEquals("2450", liveItems["rpm"]?.value)
        assertEquals("1.25", liveItems["boost"]?.value)
        assertEquals("89", liveItems["coolant"]?.value)
        assertEquals("72", liveItems["fuel"]?.value)
        assertEquals("14.1", liveItems["battery"]?.value)

        // Powertrain & host device hardware specs populate cleanly
        val specs = GarageStatsFormatter.buildPowertrainSpecs(
            deviceTelemetry = DeviceTelemetrySnapshot(thermalStatusLabel = "Nominal", openGlEsVersion = "3.2"),
            verifiedRecordsCount = 4
        ).associateBy { it.key }
        assertEquals("1.5TD", specs["engine"]?.value)
        assertEquals("7DCT", specs["gearbox"]?.value)
        assertEquals("4", specs["logs"]?.value)
    }
}
