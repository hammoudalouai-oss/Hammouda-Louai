package com.hammoudalouai.coolraybattle.core.telemetry

/**
 * Strict provenance domain tag to guarantee host phone/tablet metrics
 * are NEVER presented as vehicle telemetry.
 */
enum class TelemetryDomain(val label: String) {
    HOST_DEVICE("HOST DEVICE ONLY"),
    VEHICLE_VERIFIED("VEHICLE • VERIFIED"),
    VEHICLE_DEMO_SIMULATED("DEMO • SIMULATED"),
    UNAVAILABLE("UNAVAILABLE")
}

/**
 * Strictly host Android device metrics (phone, tablet, or PC emulator).
 * Never mapped into vehicle gauges or represented as car data.
 */
data class DeviceTelemetrySnapshot(
    val domain: TelemetryDomain = TelemetryDomain.HOST_DEVICE,
    val deviceModel: String = "Unknown",
    val manufacturer: String = "Unknown",
    val androidVersion: String = "Unknown",
    val apiLevel: Int = 0,
    val isEmulatorLikely: Boolean = false,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val phoneBatteryPercent: Int? = null,
    val phoneCharging: Boolean = false,
    val thermalStatusLabel: String = "Nominal",
    val openGlEsVersion: String = "Unknown",
    val hasBluetoothAdapter: Boolean = false,
    val hasGpsHardware: Boolean = false,
    val locationPermissionGranted: Boolean = false,
    val bluetoothPermissionGranted: Boolean = false,
    val gpsSpeedKmh: Float? = null,
    val compassHeadingDeg: Float? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val updatedAtMs: Long = 0L
)

enum class ControlActionState(val label: String) {
    VISUAL_PREVIEW("VISUAL PREVIEW"),
    DEMO_SIMULATED("DEMO SIMULATED"),
    COMMAND_PENDING("COMMAND PENDING"),
    COMMAND_ACCEPTED("COMMAND ACCEPTED"),
    MOVEMENT_CONFIRMED("MOVEMENT CONFIRMED"),
    COMMAND_FAILED("COMMAND FAILED"),
    STATE_UNAVAILABLE("STATE UNAVAILABLE"),
    CONNECTION_LOST("CONNECTION LOST"),
    BLOCKED_SAFETY_INTERLOCK("BLOCKED • PARKED REQUIRED")
}

/**
 * Strictly vehicle-originated telemetry (verified hardware OR quarantined Demo Mode).
 * Remains null in Universal Standalone Mode when no vehicle interface is connected.
 */
data class VehicleTelemetrySnapshot(
    val domain: TelemetryDomain,
    val sourceLabel: String,
    val isSimulated: Boolean,
    val speedKmh: Float?,
    val engineRpm: Int?,
    val coolantTempC: Int?,
    val boostKpa: Float?,
    val fuelLevelPercent: Int?,
    val vehicleBatteryVolts: Float?,
    val gearPosition: String?,
    val isParkedConfirmed: Boolean?,
    val frontLeftWindowOpenPct: Float,
    val frontRightWindowOpenPct: Float,
    val rearLeftWindowOpenPct: Float,
    val rearRightWindowOpenPct: Float,
    val sunroofOpenPct: Float,
    val driverDoorOpen: Boolean,
    val passengerDoorOpen: Boolean,
    val headlightsOn: Boolean,
    val lastControlState: ControlActionState,
    val lastControlNote: String,
    val timestampMs: Long,
    val rearLeftDoorOpen: Boolean = false,
    val rearRightDoorOpen: Boolean = false,
    val tailgateOpen: Boolean = false,
    val taillightsOn: Boolean = true,
    val lightStripsOn: Boolean = false
) {
    val isFresh: Boolean
        get() = (System.currentTimeMillis() - timestampMs) < 5_000L
}
