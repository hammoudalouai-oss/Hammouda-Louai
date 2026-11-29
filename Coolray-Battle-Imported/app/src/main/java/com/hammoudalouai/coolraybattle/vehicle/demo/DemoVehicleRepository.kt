package com.hammoudalouai.coolraybattle.vehicle.demo

import com.hammoudalouai.coolraybattle.core.telemetry.ControlActionState
import com.hammoudalouai.coolraybattle.core.telemetry.TelemetryDomain
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.vehicle.gateway.CabinQuickPreset
import com.hammoudalouai.coolraybattle.vehicle.gateway.CoolrayVehicleInterfaceSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

enum class DemoScenario(val label: String, val isParked: Boolean) {
    PARKED_SHOWROOM("Parked • Showroom Idle", isParked = true),
    CRUISING_HIGHWAY("Simulated Drive • 68 km/h", isParked = false)
}

enum class VehicleControlTarget(val label: String) {
    FRONT_LEFT_WINDOW("Front-Left Window"),
    FRONT_RIGHT_WINDOW("Front-Right Window"),
    REAR_LEFT_WINDOW("Rear-Left Window"),
    REAR_RIGHT_WINDOW("Rear-Right Window"),
    PANORAMIC_SUNROOF("Panoramic Sunroof (Toit Ouvrant)"),
    DRIVER_DOOR("Driver Door"),
    PASSENGER_DOOR("Passenger Door"),
    REAR_LEFT_DOOR("Rear-Left Door"),
    REAR_RIGHT_DOOR("Rear-Right Door"),
    TAILGATE("Rear Tailgate"),
    HEADLIGHTS("LED Headlights"),
    TAILLIGHTS("LED Taillights"),
    LIGHT_STRIPS("Ambient Strips")
}

/**
 * Strictly quarantined Demo Mode repository.
 * - Uses ONLY volatile in-memory state — NEVER writes into Room verified vehicle tables.
 * - Starts emitting ONLY when explicitly enabled.
 * - Cancels all coroutines and resets telemetry to null IMMEDIATELY upon disable().
 */
class DemoVehicleRepository(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var demoScope: CoroutineScope? = null
    private var telemetryLoopJob: Job? = null
    private var holdMoveJob: Job? = null

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _scenario = MutableStateFlow(DemoScenario.PARKED_SHOWROOM)
    val scenario: StateFlow<DemoScenario> = _scenario.asStateFlow()

    private val _telemetry = MutableStateFlow<VehicleTelemetrySnapshot?>(null)
    val telemetry: StateFlow<VehicleTelemetrySnapshot?> = _telemetry.asStateFlow()

    fun enable(initialScenario: DemoScenario = DemoScenario.PARKED_SHOWROOM) {
        if (_isEnabled.value) return
        _scenario.value = initialScenario
        _isEnabled.value = true

        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        demoScope = scope

        _telemetry.value = buildSnapshot(tick = 0, scenario = initialScenario, previous = null)
        telemetryLoopJob = scope.launch {
            var tick = 1
            while (isActive) {
                delay(1_000L)
                _telemetry.update { prev ->
                    if (!_isEnabled.value) return@update null
                    buildSnapshot(tick = tick, scenario = _scenario.value, previous = prev)
                }
                tick++
            }
        }
    }

    /**
     * Immediately stops all simulated telemetry and clears volatile state.
     */
    fun disable() {
        _isEnabled.value = false
        holdMoveJob?.cancel()
        holdMoveJob = null
        telemetryLoopJob?.cancel()
        telemetryLoopJob = null
        demoScope?.cancel()
        demoScope = null
        _telemetry.value = null
    }

    fun setScenario(newScenario: DemoScenario) {
        if (!_isEnabled.value) return
        _scenario.value = newScenario
        _telemetry.update { prev ->
            buildSnapshot(tick = 0, scenario = newScenario, previous = prev)
        }
    }

    /**
     * Mandatory hold-to-move interaction in Demo Mode: moves target smoothly at 40Hz (25ms ticks)
     * matching 2026 Geely Coolray Battle motor actuation rates while finger remains held.
     */
    fun startHoldMove(target: VehicleControlTarget, openDirection: Boolean) {
        val scope = demoScope ?: return
        if (!_isEnabled.value) return
        holdMoveJob?.cancel()
        holdMoveJob = scope.launch {
            val mag = CoolrayVehicleInterfaceSpec.stepForTarget(target)
            val step = if (openDirection) mag else -mag
            while (isActive && _isEnabled.value) {
                var hitBoundary = false
                _telemetry.update { snap ->
                    snap?.let {
                        val next = (readAperture(it, target) + step).coerceIn(0f, 1f)
                        if (next == 0f || next == 1f) hitBoundary = true
                        val stage = if (target == VehicleControlTarget.PANORAMIC_SUNROOF) {
                            CoolrayVehicleInterfaceSpec.formatSunroofStage(next)
                        } else {
                            "${(next * 100).toInt()}%"
                        }
                        setAperture(it, target, next, "DEMO HOLD: ${target.label} → $stage")
                    }
                }
                if (hitBoundary) break
                delay(CoolrayVehicleInterfaceSpec.HOLD_TICK_MS)
            }
        }
    }

    /**
     * Mandatory release-to-stop interaction: halts movement immediately on finger lift.
     */
    fun stopHoldMove(target: VehicleControlTarget) {
        holdMoveJob?.cancel()
        holdMoveJob = null
        if (!_isEnabled.value) return
        _telemetry.update { snap ->
            snap?.copy(
                lastControlState = ControlActionState.DEMO_SIMULATED,
                lastControlNote = "DEMO RELEASE: ${target.label} stopped immediately.",
                timestampMs = System.currentTimeMillis()
            )
        }
    }

    /**
     * Mandatory double-tap full open/close interaction in Demo Mode.
     */
    fun doubleTapFullToggle(target: VehicleControlTarget) {
        if (!_isEnabled.value) return
        holdMoveJob?.cancel()
        _telemetry.update { snap ->
            snap ?: return@update null
            val currentPct = readAperture(snap, target)
            val destination = if (currentPct < 0.5f) 1f else 0f
            val verb = if (destination > 0.5f) "Fully Opened" else "Fully Closed"
            setAperture(snap, target, destination, "DEMO DOUBLE-TAP: ${target.label} $verb (Simulated).")
        }
    }

    fun setApertureValue(target: VehicleControlTarget, value: Float) {
        if (!_isEnabled.value) return
        val clamped = value.coerceIn(0f, 1f)
        holdMoveJob?.cancel()
        _telemetry.update { snap ->
            snap ?: return@update null
            val desc = when {
                target == VehicleControlTarget.PANORAMIC_SUNROOF && clamped in 0.15f..0.32f -> "Vent Tilt"
                clamped <= 0.02f -> "Closed"
                clamped >= 0.98f -> "Open"
                else -> "${(clamped * 100f).toInt()}%"
            }
            setAperture(snap, target, clamped, "DEMO: ${target.label} set to $desc (Simulated).")
        }
    }

    fun toggleDoorOrLight(target: VehicleControlTarget) {
        if (!_isEnabled.value) return
        _telemetry.update { snap ->
            snap ?: return@update null
            val validation = CoolrayVehicleInterfaceSpec.validateActuation(
                target = target,
                isParkedConfirmed = snap.isParkedConfirmed,
                speedKmh = snap.speedKmh
            )
            if (!validation.allowed) {
                return@update snap.copy(
                    lastControlState = ControlActionState.BLOCKED_SAFETY_INTERLOCK,
                    lastControlNote = validation.reason,
                    timestampMs = System.currentTimeMillis()
                )
            }
            when (target) {
                VehicleControlTarget.DRIVER_DOOR -> snap.copy(
                    driverDoorOpen = !snap.driverDoorOpen,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO (PARKED): Driver door ${if (!snap.driverDoorOpen) "opened" else "closed"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                VehicleControlTarget.PASSENGER_DOOR -> snap.copy(
                    passengerDoorOpen = !snap.passengerDoorOpen,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO (PARKED): Passenger door ${if (!snap.passengerDoorOpen) "opened" else "closed"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                VehicleControlTarget.REAR_LEFT_DOOR -> snap.copy(
                    rearLeftDoorOpen = !snap.rearLeftDoorOpen,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO (PARKED): Rear-left door ${if (!snap.rearLeftDoorOpen) "opened" else "closed"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                VehicleControlTarget.REAR_RIGHT_DOOR -> snap.copy(
                    rearRightDoorOpen = !snap.rearRightDoorOpen,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO (PARKED): Rear-right door ${if (!snap.rearRightDoorOpen) "opened" else "closed"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                VehicleControlTarget.TAILGATE -> snap.copy(
                    tailgateOpen = !snap.tailgateOpen,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO (PARKED): Rear tailgate ${if (!snap.tailgateOpen) "opened" else "closed"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                VehicleControlTarget.HEADLIGHTS -> snap.copy(
                    headlightsOn = !snap.headlightsOn,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO (PARKED): LED headlights ${if (!snap.headlightsOn) "ON" else "OFF"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                VehicleControlTarget.TAILLIGHTS -> snap.copy(
                    taillightsOn = !snap.taillightsOn,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO (PARKED): LED taillights ${if (!snap.taillightsOn) "ON" else "OFF"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                VehicleControlTarget.LIGHT_STRIPS -> snap.copy(
                    lightStripsOn = !snap.lightStripsOn,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO: Door accent light strips ${if (!snap.lightStripsOn) "ON" else "OFF"} (Simulated).",
                    timestampMs = System.currentTimeMillis()
                )
                else -> snap
            }
        }
    }

    fun applyCabinPreset(preset: CabinQuickPreset) {
        if (!_isEnabled.value) return
        holdMoveJob?.cancel()
        _telemetry.update { snap ->
            snap ?: return@update null
            val now = System.currentTimeMillis()
            when (preset) {
                CabinQuickPreset.VENT_CABIN -> snap.copy(
                    frontLeftWindowOpenPct = 0.18f,
                    frontRightWindowOpenPct = 0.18f,
                    rearLeftWindowOpenPct = 0.12f,
                    rearRightWindowOpenPct = 0.12f,
                    sunroofOpenPct = CoolrayVehicleInterfaceSpec.SUNROOF_TILT_THRESHOLD,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO MACRO: Cabin Vent — Sunroof Tilt (22%) + Windows Cracked.",
                    timestampMs = now
                )
                CabinQuickPreset.OPEN_ALL -> snap.copy(
                    frontLeftWindowOpenPct = 1f,
                    frontRightWindowOpenPct = 1f,
                    rearLeftWindowOpenPct = 1f,
                    rearRightWindowOpenPct = 1f,
                    sunroofOpenPct = 1f,
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO MACRO: All 4 Windows & Panoramic Sunroof Fully Opened.",
                    timestampMs = now
                )
                CabinQuickPreset.CLOSE_ALL -> snap.copy(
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
                    lastControlState = ControlActionState.DEMO_SIMULATED,
                    lastControlNote = "DEMO MACRO: All Windows, Sunroof, Doors & Tailgate Closed.",
                    timestampMs = now
                )
            }
        }
    }

    private fun readAperture(snap: VehicleTelemetrySnapshot, target: VehicleControlTarget): Float =
        when (target) {
            VehicleControlTarget.FRONT_LEFT_WINDOW -> snap.frontLeftWindowOpenPct
            VehicleControlTarget.FRONT_RIGHT_WINDOW -> snap.frontRightWindowOpenPct
            VehicleControlTarget.REAR_LEFT_WINDOW -> snap.rearLeftWindowOpenPct
            VehicleControlTarget.REAR_RIGHT_WINDOW -> snap.rearRightWindowOpenPct
            VehicleControlTarget.PANORAMIC_SUNROOF -> snap.sunroofOpenPct
            else -> 0f
        }

    private fun applyApertureDelta(
        snap: VehicleTelemetrySnapshot,
        target: VehicleControlTarget,
        delta: Float,
        note: String
    ): VehicleTelemetrySnapshot {
        val updated = (readAperture(snap, target) + delta).coerceIn(0f, 1f)
        return setAperture(snap, target, updated, note)
    }

    private fun setAperture(
        snap: VehicleTelemetrySnapshot,
        target: VehicleControlTarget,
        value: Float,
        note: String
    ): VehicleTelemetrySnapshot {
        val now = System.currentTimeMillis()
        return when (target) {
            VehicleControlTarget.FRONT_LEFT_WINDOW -> snap.copy(
                frontLeftWindowOpenPct = value,
                lastControlState = ControlActionState.DEMO_SIMULATED,
                lastControlNote = note,
                timestampMs = now
            )
            VehicleControlTarget.FRONT_RIGHT_WINDOW -> snap.copy(
                frontRightWindowOpenPct = value,
                lastControlState = ControlActionState.DEMO_SIMULATED,
                lastControlNote = note,
                timestampMs = now
            )
            VehicleControlTarget.REAR_LEFT_WINDOW -> snap.copy(
                rearLeftWindowOpenPct = value,
                lastControlState = ControlActionState.DEMO_SIMULATED,
                lastControlNote = note,
                timestampMs = now
            )
            VehicleControlTarget.REAR_RIGHT_WINDOW -> snap.copy(
                rearRightWindowOpenPct = value,
                lastControlState = ControlActionState.DEMO_SIMULATED,
                lastControlNote = note,
                timestampMs = now
            )
            VehicleControlTarget.PANORAMIC_SUNROOF -> snap.copy(
                sunroofOpenPct = value,
                lastControlState = ControlActionState.DEMO_SIMULATED,
                lastControlNote = note,
                timestampMs = now
            )
            else -> snap
        }
    }

    private fun buildSnapshot(
        tick: Int,
        scenario: DemoScenario,
        previous: VehicleTelemetrySnapshot?
    ): VehicleTelemetrySnapshot {
        val wave = sin(tick * 0.45).toFloat()
        val isParked = scenario.isParked
        return VehicleTelemetrySnapshot(
            domain = TelemetryDomain.VEHICLE_DEMO_SIMULATED,
            sourceLabel = "DEMO SANDBOX (SIMULATED • NOT REAL CAR)",
            isSimulated = true,
            speedKmh = if (isParked) 0f else (68f + wave * 6f),
            engineRpm = if (isParked) (780 + (wave * 20).toInt()) else (2150 + (wave * 180).toInt()),
            coolantTempC = if (isParked) 86 else 90,
            boostKpa = if (isParked) 99.5f else (138f + wave * 12f),
            fuelLevelPercent = 74,
            vehicleBatteryVolts = if (isParked) 12.6f else 14.2f,
            gearPosition = if (isParked) "P" else "D5",
            isParkedConfirmed = isParked,
            frontLeftWindowOpenPct = previous?.frontLeftWindowOpenPct ?: 0f,
            frontRightWindowOpenPct = previous?.frontRightWindowOpenPct ?: 0.15f,
            rearLeftWindowOpenPct = previous?.rearLeftWindowOpenPct ?: 0f,
            rearRightWindowOpenPct = previous?.rearRightWindowOpenPct ?: 0f,
            sunroofOpenPct = previous?.sunroofOpenPct ?: 0.2f,
            driverDoorOpen = previous?.driverDoorOpen ?: false,
            passengerDoorOpen = previous?.passengerDoorOpen ?: false,
            headlightsOn = previous?.headlightsOn ?: true,
            lastControlState = previous?.lastControlState ?: ControlActionState.DEMO_SIMULATED,
            lastControlNote = previous?.lastControlNote ?: "Demo sandbox active. Telemetry is simulated.",
            timestampMs = System.currentTimeMillis(),
            rearLeftDoorOpen = previous?.rearLeftDoorOpen ?: false,
            rearRightDoorOpen = previous?.rearRightDoorOpen ?: false,
            tailgateOpen = previous?.tailgateOpen ?: false,
            taillightsOn = previous?.taillightsOn ?: true,
            lightStripsOn = previous?.lightStripsOn ?: false
        )
    }
}
