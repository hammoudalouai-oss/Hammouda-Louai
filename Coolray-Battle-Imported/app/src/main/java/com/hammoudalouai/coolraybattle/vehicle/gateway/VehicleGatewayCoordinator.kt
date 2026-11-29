package com.hammoudalouai.coolraybattle.vehicle.gateway

import com.hammoudalouai.coolraybattle.core.capabilities.ConnectedInterfaceState
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.telemetry.ControlActionState
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoScenario
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoVehicleRepository
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pluggable vehicle hardware provider interface.
 * Milestone 3 attaches Bluetooth ELM327 (read-only OBD-II); future milestones can attach
 * authorized OEM / Flyme Auto SDK implementations without modifying Universal Core UI.
 */
interface VehicleGatewayProvider {
    val providerId: String
    val connectedState: StateFlow<ConnectedInterfaceState>
    val liveTelemetry: StateFlow<VehicleTelemetrySnapshot?>
}

/**
 * Visual-only 3D preview state used in Universal Standalone Mode so the user can test
 * window/sunroof/door/light 3D interaction gestures WITHOUT pretending any physical car moved.
 */
data class VisualPreviewPose(
    val frontLeftWindowOpenPct: Float = 0f,
    val frontRightWindowOpenPct: Float = 0f,
    val rearLeftWindowOpenPct: Float = 0f,
    val rearRightWindowOpenPct: Float = 0f,
    val sunroofOpenPct: Float = 0f,
    val driverDoorOpen: Boolean = false,
    val passengerDoorOpen: Boolean = false,
    val headlightsOn: Boolean = true,
    val lastControlState: ControlActionState = ControlActionState.VISUAL_PREVIEW,
    val lastControlNote: String = "Visual Preview Only — no physical vehicle connected.",
    val rearLeftDoorOpen: Boolean = false,
    val rearRightDoorOpen: Boolean = false,
    val tailgateOpen: Boolean = false,
    val taillightsOn: Boolean = true,
    val lightStripsOn: Boolean = false
)

/**
 * Mediates Universal Standalone Mode, Quarantined Demo Mode, and future Verified Connected Mode.
 */
class VehicleGatewayCoordinator(
    private val scope: CoroutineScope,
    val demoRepository: DemoVehicleRepository,
    private val hardwareProviders: List<VehicleGatewayProvider> = emptyList()
) {
    private val primaryHardwareConnectedFlow: StateFlow<ConnectedInterfaceState> =
        hardwareProviders.firstOrNull()?.connectedState
            ?: MutableStateFlow(ConnectedInterfaceState())

    private val primaryHardwareTelemetryFlow: StateFlow<VehicleTelemetrySnapshot?> =
        hardwareProviders.firstOrNull()?.liveTelemetry
            ?: MutableStateFlow(null)

    val connectedInterfaceState: StateFlow<ConnectedInterfaceState> = primaryHardwareConnectedFlow

    private val _visualPreviewPose = MutableStateFlow(VisualPreviewPose())
    val visualPreviewPose: StateFlow<VisualPreviewPose> = _visualPreviewPose.asStateFlow()

    private var previewHoldJob: Job? = null

    val operatingMode: StateFlow<OperatingMode> = combine(
        demoRepository.isEnabled,
        primaryHardwareConnectedFlow
    ) { demoOn, hw ->
        when {
            demoOn -> OperatingMode.DEMO_SIMULATED
            hw.obdAdapterConnected || hw.oemFlymeGatewayConnected -> OperatingMode.CONNECTED_VERIFIED
            else -> OperatingMode.UNIVERSAL_STANDALONE
        }
    }.stateIn(scope, SharingStarted.Eagerly, OperatingMode.UNIVERSAL_STANDALONE)

    /**
     * Emits ONLY verified hardware telemetry (Connected Mode) OR quarantined demo telemetry (Demo Mode).
     * Strictly null in Universal Standalone Mode.
     */
    val activeVehicleTelemetry: StateFlow<VehicleTelemetrySnapshot?> = combine(
        operatingMode,
        demoRepository.telemetry,
        primaryHardwareTelemetryFlow
    ) { mode, demoSnap, hwSnap ->
        when (mode) {
            OperatingMode.DEMO_SIMULATED -> demoSnap
            OperatingMode.CONNECTED_VERIFIED -> hwSnap
            OperatingMode.UNIVERSAL_STANDALONE -> null
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    fun setDemoMode(enabled: Boolean, scenario: DemoScenario = DemoScenario.PARKED_SHOWROOM) {
        if (enabled) {
            previewHoldJob?.cancel()
            demoRepository.enable(scenario)
        } else {
            demoRepository.disable()
        }
    }

    fun setDemoScenario(scenario: DemoScenario) {
        demoRepository.setScenario(scenario)
    }

    fun startControlHold(target: VehicleControlTarget, openDirection: Boolean) {
        when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> demoRepository.startHoldMove(target, openDirection)
            OperatingMode.UNIVERSAL_STANDALONE,
            OperatingMode.CONNECTED_VERIFIED -> {
                // No verified OEM body gateway connected yet -> strictly Visual Preview Only
                previewHoldJob?.cancel()
                previewHoldJob = scope.launch {
                    val mag = CoolrayVehicleInterfaceSpec.stepForTarget(target)
                    val delta = if (openDirection) mag else -mag
                    while (isActive) {
                        var hitBoundary = false
                        _visualPreviewPose.update { pose ->
                            val next = (readPreviewAperture(pose, target) + delta).coerceIn(0f, 1f)
                            if (next == 0f || next == 1f) hitBoundary = true
                            val stage = if (target == VehicleControlTarget.PANORAMIC_SUNROOF) {
                                CoolrayVehicleInterfaceSpec.formatSunroofStage(next)
                            } else {
                                "${(next * 100).toInt()}%"
                            }
                            setPreviewAperture(
                                pose,
                                target,
                                next,
                                "VISUAL PREVIEW ONLY: ${target.label} → $stage (no physical car command sent)."
                            )
                        }
                        if (hitBoundary) break
                        delay(CoolrayVehicleInterfaceSpec.HOLD_TICK_MS)
                    }
                }
            }
        }
    }

    fun stopControlHold(target: VehicleControlTarget) {
        when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> demoRepository.stopHoldMove(target)
            OperatingMode.UNIVERSAL_STANDALONE,
            OperatingMode.CONNECTED_VERIFIED -> {
                previewHoldJob?.cancel()
                previewHoldJob = null
                _visualPreviewPose.update {
                    it.copy(
                        lastControlState = ControlActionState.VISUAL_PREVIEW,
                        lastControlNote = "VISUAL PREVIEW: ${target.label} stopped on finger release."
                    )
                }
            }
        }
    }

    fun doubleTapControl(target: VehicleControlTarget) {
        when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> demoRepository.doubleTapFullToggle(target)
            OperatingMode.UNIVERSAL_STANDALONE,
            OperatingMode.CONNECTED_VERIFIED -> {
                previewHoldJob?.cancel()
                _visualPreviewPose.update { pose ->
                    val current = readPreviewAperture(pose, target)
                    val dest = if (current < 0.5f) 1f else 0f
                    val label = if (dest > 0.5f) "Full Open" else "Full Closed"
                    setPreviewAperture(
                        pose,
                        target,
                        dest,
                        "VISUAL PREVIEW ONLY: Double-tap ${target.label} → $label (physical interface unavailable)."
                    )
                }
            }
        }
    }

    fun toggleDoorOrLight(target: VehicleControlTarget) {
        when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> demoRepository.toggleDoorOrLight(target)
            OperatingMode.UNIVERSAL_STANDALONE,
            OperatingMode.CONNECTED_VERIFIED -> {
                _visualPreviewPose.update { pose ->
                    when (target) {
                        VehicleControlTarget.DRIVER_DOOR -> pose.copy(
                            driverDoorOpen = !pose.driverDoorOpen,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: Driver door ${if (!pose.driverDoorOpen) "opened" else "closed"} in 3D."
                        )
                        VehicleControlTarget.PASSENGER_DOOR -> pose.copy(
                            passengerDoorOpen = !pose.passengerDoorOpen,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: Passenger door ${if (!pose.passengerDoorOpen) "opened" else "closed"} in 3D."
                        )
                        VehicleControlTarget.REAR_LEFT_DOOR -> pose.copy(
                            rearLeftDoorOpen = !pose.rearLeftDoorOpen,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: Rear-left door ${if (!pose.rearLeftDoorOpen) "opened" else "closed"} in 3D."
                        )
                        VehicleControlTarget.REAR_RIGHT_DOOR -> pose.copy(
                            rearRightDoorOpen = !pose.rearRightDoorOpen,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: Rear-right door ${if (!pose.rearRightDoorOpen) "opened" else "closed"} in 3D."
                        )
                        VehicleControlTarget.TAILGATE -> pose.copy(
                            tailgateOpen = !pose.tailgateOpen,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: Rear tailgate ${if (!pose.tailgateOpen) "opened" else "closed"} in 3D."
                        )
                        VehicleControlTarget.HEADLIGHTS -> pose.copy(
                            headlightsOn = !pose.headlightsOn,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: LED headlights ${if (!pose.headlightsOn) "ON" else "OFF"} (physical lights require verified parked state + OEM API)."
                        )
                        VehicleControlTarget.TAILLIGHTS -> pose.copy(
                            taillightsOn = !pose.taillightsOn,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: LED taillights ${if (!pose.taillightsOn) "ON" else "OFF"}."
                        )
                        VehicleControlTarget.LIGHT_STRIPS -> pose.copy(
                            lightStripsOn = !pose.lightStripsOn,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: Door ambient light strips ${if (!pose.lightStripsOn) "ON" else "OFF"}."
                        )
                        else -> pose
                    }
                }
            }
        }
    }

    fun applyCabinPreset(preset: CabinQuickPreset) {
        when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> demoRepository.applyCabinPreset(preset)
            OperatingMode.UNIVERSAL_STANDALONE,
            OperatingMode.CONNECTED_VERIFIED -> {
                previewHoldJob?.cancel()
                _visualPreviewPose.update { pose ->
                    when (preset) {
                        CabinQuickPreset.VENT_CABIN -> pose.copy(
                            frontLeftWindowOpenPct = 0.18f,
                            frontRightWindowOpenPct = 0.18f,
                            rearLeftWindowOpenPct = 0.12f,
                            rearRightWindowOpenPct = 0.12f,
                            sunroofOpenPct = CoolrayVehicleInterfaceSpec.SUNROOF_TILT_THRESHOLD,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: Cabin Vent — Sunroof Tilt (22%) + Windows Cracked."
                        )
                        CabinQuickPreset.OPEN_ALL -> pose.copy(
                            frontLeftWindowOpenPct = 1f,
                            frontRightWindowOpenPct = 1f,
                            rearLeftWindowOpenPct = 1f,
                            rearRightWindowOpenPct = 1f,
                            sunroofOpenPct = 1f,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: All 4 Windows & Panoramic Sunroof Fully Opened."
                        )
                        CabinQuickPreset.CLOSE_ALL -> pose.copy(
                            frontLeftWindowOpenPct = 0f,
                            frontRightWindowOpenPct = 0f,
                            rearLeftWindowOpenPct = 0f,
                            rearRightWindowOpenPct = 0f,
                            sunroofOpenPct = 0f,
                            driverDoorOpen = false,
                            passengerDoorOpen = false,
                            rearLeftDoorOpen = false,
                            rearRightDoorOpen = false,
                            tailgateOpen = false,
                            lastControlState = ControlActionState.VISUAL_PREVIEW,
                            lastControlNote = "VISUAL PREVIEW ONLY: All Windows, Sunroof, Doors & Tailgate Closed."
                        )
                    }
                }
            }
        }
    }

    fun shutdown() {
        previewHoldJob?.cancel()
        demoRepository.disable()
    }

    fun setControlTargetValue(target: VehicleControlTarget, value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> demoRepository.setApertureValue(target, clamped)
            OperatingMode.UNIVERSAL_STANDALONE,
            OperatingMode.CONNECTED_VERIFIED -> {
                previewHoldJob?.cancel()
                val label = when {
                    target == VehicleControlTarget.PANORAMIC_SUNROOF && clamped in 0.15f..0.32f -> "Vent Tilt"
                    clamped <= 0.02f -> "Closed"
                    clamped >= 0.98f -> "Open"
                    else -> "${(clamped * 100f).toInt()}%"
                }
                _visualPreviewPose.update { pose ->
                    setPreviewAperture(
                        pose,
                        target,
                        clamped,
                        "Visual Preview Only: ${target.label} set to $label."
                    )
                }
            }
        }
    }

    private fun readPreviewAperture(pose: VisualPreviewPose, target: VehicleControlTarget): Float =
        when (target) {
            VehicleControlTarget.FRONT_LEFT_WINDOW -> pose.frontLeftWindowOpenPct
            VehicleControlTarget.FRONT_RIGHT_WINDOW -> pose.frontRightWindowOpenPct
            VehicleControlTarget.REAR_LEFT_WINDOW -> pose.rearLeftWindowOpenPct
            VehicleControlTarget.REAR_RIGHT_WINDOW -> pose.rearRightWindowOpenPct
            VehicleControlTarget.PANORAMIC_SUNROOF -> pose.sunroofOpenPct
            else -> 0f
        }

    private fun applyPreviewDelta(
        pose: VisualPreviewPose,
        target: VehicleControlTarget,
        delta: Float,
        note: String
    ): VisualPreviewPose {
        val next = (readPreviewAperture(pose, target) + delta).coerceIn(0f, 1f)
        return setPreviewAperture(pose, target, next, note)
    }

    private fun setPreviewAperture(
        pose: VisualPreviewPose,
        target: VehicleControlTarget,
        value: Float,
        note: String
    ): VisualPreviewPose = when (target) {
        VehicleControlTarget.FRONT_LEFT_WINDOW -> pose.copy(
            frontLeftWindowOpenPct = value,
            lastControlState = ControlActionState.VISUAL_PREVIEW,
            lastControlNote = note
        )
        VehicleControlTarget.FRONT_RIGHT_WINDOW -> pose.copy(
            frontRightWindowOpenPct = value,
            lastControlState = ControlActionState.VISUAL_PREVIEW,
            lastControlNote = note
        )
        VehicleControlTarget.REAR_LEFT_WINDOW -> pose.copy(
            rearLeftWindowOpenPct = value,
            lastControlState = ControlActionState.VISUAL_PREVIEW,
            lastControlNote = note
        )
        VehicleControlTarget.REAR_RIGHT_WINDOW -> pose.copy(
            rearRightWindowOpenPct = value,
            lastControlState = ControlActionState.VISUAL_PREVIEW,
            lastControlNote = note
        )
        VehicleControlTarget.PANORAMIC_SUNROOF -> pose.copy(
            sunroofOpenPct = value,
            lastControlState = ControlActionState.VISUAL_PREVIEW,
            lastControlNote = note
        )
        else -> pose
    }
}
