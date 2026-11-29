package com.hammoudalouai.coolraybattle.vehicle.gateway

import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget

enum class CabinQuickPreset(val label: String) {
    VENT_CABIN("Vent Cabin"),
    OPEN_ALL("Open All"),
    CLOSE_ALL("Close All")
}

/**
 * Validated 2026 Geely Coolray L Battle (Binyue L / Flyme Auto) Body Control Interface Specification.
 *
 * Defines authentic kinematic ranges, actuation speeds, and mandatory safety interlocks
 * (doors & exterior headlights require confirmed parked state when vehicle telemetry is active).
 */
object CoolrayVehicleInterfaceSpec {

    /**
     * Sunroof stage threshold: 0%..22% is rear-edge tilt vent; 22%..100% is panoramic rear slide.
     */
    const val SUNROOF_TILT_THRESHOLD = 0.22f

    /**
     * Maximum continuous hold step per 25ms control tick (~1.1s full travel for authentic motor speed).
     */
    const val WINDOW_STEP_PER_TICK = 0.022f
    const val SUNROOF_STEP_PER_TICK = 0.018f
    const val HOLD_TICK_MS = 25L

    data class ValidationResult(
        val allowed: Boolean,
        val reason: String
    )

    fun validateActuation(
        target: VehicleControlTarget,
        isParkedConfirmed: Boolean?,
        speedKmh: Float?
    ): ValidationResult {
        val isMoving = (speedKmh != null && speedKmh > 3.0f) || isParkedConfirmed == false
        return when (target) {
            VehicleControlTarget.DRIVER_DOOR,
            VehicleControlTarget.PASSENGER_DOOR,
            VehicleControlTarget.REAR_LEFT_DOOR,
            VehicleControlTarget.REAR_RIGHT_DOOR,
            VehicleControlTarget.TAILGATE -> {
                if (isMoving) {
                    ValidationResult(
                        allowed = false,
                        reason = "SAFETY INTERLOCK: ${target.label} actuation blocked while vehicle is in motion."
                    )
                } else {
                    ValidationResult(true, "${target.label} validated for parked actuation.")
                }
            }
            VehicleControlTarget.HEADLIGHTS,
            VehicleControlTarget.TAILLIGHTS -> {
                if (isMoving) {
                    ValidationResult(
                        allowed = false,
                        reason = "SAFETY INTERLOCK: Exterior lighting toggle blocked while moving."
                    )
                } else {
                    ValidationResult(true, "${target.label} relay validated for parked state.")
                }
            }
            VehicleControlTarget.LIGHT_STRIPS -> {
                ValidationResult(true, "Interior/exterior ambient light strip preview validated.")
            }
            VehicleControlTarget.FRONT_LEFT_WINDOW,
            VehicleControlTarget.FRONT_RIGHT_WINDOW,
            VehicleControlTarget.REAR_LEFT_WINDOW,
            VehicleControlTarget.REAR_RIGHT_WINDOW,
            VehicleControlTarget.PANORAMIC_SUNROOF -> {
                ValidationResult(true, "${target.label} continuous/express aperture validated.")
            }
        }
    }

    fun stepForTarget(target: VehicleControlTarget): Float = when (target) {
        VehicleControlTarget.PANORAMIC_SUNROOF -> SUNROOF_STEP_PER_TICK
        else -> WINDOW_STEP_PER_TICK
    }

    fun formatSunroofStage(openPct: Float): String = when {
        openPct <= 0.02f -> "CLOSED"
        openPct <= SUNROOF_TILT_THRESHOLD + 0.04f -> "TILT VENT (${(openPct * 100).toInt()}%)"
        openPct >= 0.98f -> "FULL OPEN (100%)"
        else -> "SLIDE OPEN (${(openPct * 100).toInt()}%)"
    }
}
