package com.hammoudalouai.coolraybattle.vehicle.vision

import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityStatus
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot

enum class BattleVisionCapabilityTier(val label: String, val description: String) {
    UNAVAILABLE(
        "UNAVAILABLE • ZERO FABRICATION",
        "No verified OEM BSD, PDC radar, 360° camera, or ADAS object bus connected. Never simulates nearby cars outside Demo Mode."
    ),
    LEVEL_1_SENSOR_WARNINGS(
        "LEVEL 1 • SENSOR WARNINGS",
        "Displays verified left/right BSD, RCTA, DOW, and front/rear radar zones without inventing object coordinates."
    ),
    LEVEL_2_CAMERA_INTEGRATION(
        "LEVEL 2 • CAMERA STREAM",
        "Shows authorized surround/reverse camera views while preserving factory parking overlays."
    ),
    LEVEL_3_OBJECT_TRACKS(
        "LEVEL 3 • OBJECT TRACKS",
        "Real-time timestamped nearby vehicles, lane boundaries, and pedestrian detections."
    )
}

enum class SensorHealthStatus(val label: String) {
    LIVE("LIVE"),
    STALE("STALE"),
    DEMO("DEMO SIMULATED"),
    NOT_TESTED("NOT YET TESTED"),
    UNAVAILABLE("UNAVAILABLE")
}

data class BattleSensorHealth(
    val feature: VehicleFeature,
    val title: String,
    val hardwareLocation: String,
    val protocolOrBus: String,
    val status: SensorHealthStatus,
    val freshnessLabel: String,
    val detail: String
)

data class SensorObjectTrack(
    val id: String,
    val kind: String,
    val lateralMeters: Float,
    val longitudinalMeters: Float,
    val relativeSpeedKmh: Float,
    val confidence: Float,
    val timestampMs: Long
)

data class ParkingRadarZones(
    val frontLeftCm: Int? = null,
    val frontCenterCm: Int? = null,
    val frontRightCm: Int? = null,
    val rearLeftCm: Int? = null,
    val rearCenterCm: Int? = null,
    val rearRightCm: Int? = null
)

data class BattleVisionSnapshot(
    val tier: BattleVisionCapabilityTier,
    val isDemo: Boolean,
    val isParkingWorkspaceActive: Boolean,
    val leftBsdAlert: Boolean,
    val rightBsdAlert: Boolean,
    val rctaAlert: Boolean,
    val dowAlert: Boolean,
    val laneLeftDetected: Boolean,
    val laneRightDetected: Boolean,
    val radarZones: ParkingRadarZones,
    val objectTracks: List<SensorObjectTrack>,
    val sensorHealthList: List<BattleSensorHealth>,
    val bannerMessage: String
)

/**
 * Unified BATTLE VISION / BATTLE SENSE / BATTLE PARK builder (Sections 9, 10, 11).
 *
 * Strictly enforces:
 * - Never invent object positions or fake camera feeds outside Demo Mode.
 * - Identify stale data (> 5s old).
 * - Never infer coordinates from single-bit blind-spot flags.
 */
object BattleVisionEngine {

    fun buildSnapshot(
        operatingMode: OperatingMode,
        capabilities: Map<VehicleFeature, FeatureCapability>,
        vehicleTelemetry: VehicleTelemetrySnapshot?,
        demoParkingMode: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): BattleVisionSnapshot {
        val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED

        val sensorFeatures = listOf(
            Triple(VehicleFeature.BSD_BLIND_SPOT, "Blind Spot Detection (BSD)", "Rear bumper corners (L/R)"),
            Triple(VehicleFeature.RCTA_CROSS_TRAFFIC, "Rear Cross Traffic (RCTA)", "Rear millimeter-wave radars"),
            Triple(VehicleFeature.DOW_DOOR_WARNING, "Door Opening Warning (DOW)", "Rear corner radar + BCM"),
            Triple(VehicleFeature.PARKING_RADAR, "Front & Rear Parking Radar", "Bumpers (ultrasonic PDC)"),
            Triple(VehicleFeature.CAMERA_360_540, "360° / 540° Cameras", "Grille, mirrors, tailgate LVDS"),
            Triple(VehicleFeature.ADAS_OBJECT_TRACKS, "Forward ADAS Radar & Mono Cam", "Windshield header & grille")
        )

        val ageMs = vehicleTelemetry?.let { (nowMs - it.timestampMs).coerceAtLeast(0L) }
        val isStale = ageMs != null && ageMs > 5_000L

        if (isDemo) {
            val health = sensorFeatures.map { (feat, title, loc) ->
                BattleSensorHealth(
                    feature = feat,
                    title = title,
                    hardwareLocation = loc,
                    protocolOrBus = "DEMO SANDBOX (Quarantined)",
                    status = SensorHealthStatus.DEMO,
                    freshnessLabel = "${ageMs ?: 0} ms",
                    detail = "Simulated educational preview only — NOT live Geely Coolray sensors."
                )
            }
            val demoTracks = if (demoParkingMode) {
                listOf(
                    SensorObjectTrack("bollard-r", "Obstacle", -0.8f, -2.4f, 0f, 0.96f, nowMs),
                    SensorObjectTrack("curb-l", "Curb", 1.3f, -1.9f, 0f, 0.91f, nowMs)
                )
            } else {
                listOf(
                    SensorObjectTrack("car-front", "Sedan", 0.0f, 18.5f, -4.0f, 0.94f, nowMs),
                    SensorObjectTrack("car-left", "SUV (BSD)", -3.4f, -3.1f, +6.5f, 0.89f, nowMs)
                )
            }
            return BattleVisionSnapshot(
                tier = BattleVisionCapabilityTier.LEVEL_3_OBJECT_TRACKS,
                isDemo = true,
                isParkingWorkspaceActive = demoParkingMode,
                leftBsdAlert = !demoParkingMode,
                rightBsdAlert = false,
                rctaAlert = demoParkingMode,
                dowAlert = false,
                laneLeftDetected = !demoParkingMode,
                laneRightDetected = !demoParkingMode,
                radarZones = if (demoParkingMode) {
                    ParkingRadarZones(180, 210, 195, 72, 64, 118)
                } else {
                    ParkingRadarZones()
                },
                objectTracks = demoTracks,
                sensorHealthList = health,
                bannerMessage = if (demoParkingMode) {
                    "DEMO • BATTLE PARK SIMULATED (Factory reverse camera preserved on real car)"
                } else {
                    "DEMO • BATTLE VISION L3 SIMULATED (Zero connection to real Coolray ADAS bus)"
                }
            )
        }

        // Honest real-world evaluation
        val bsdCap = capabilities[VehicleFeature.BSD_BLIND_SPOT]
        val adasCap = capabilities[VehicleFeature.ADAS_OBJECT_TRACKS]
        val camCap = capabilities[VehicleFeature.CAMERA_360_540]
        val pdcCap = capabilities[VehicleFeature.PARKING_RADAR]

        val tier = when {
            adasCap?.status == CapabilityStatus.SUPPORTED -> BattleVisionCapabilityTier.LEVEL_3_OBJECT_TRACKS
            camCap?.status == CapabilityStatus.SUPPORTED -> BattleVisionCapabilityTier.LEVEL_2_CAMERA_INTEGRATION
            bsdCap?.status == CapabilityStatus.SUPPORTED || pdcCap?.status == CapabilityStatus.SUPPORTED ->
                BattleVisionCapabilityTier.LEVEL_1_SENSOR_WARNINGS
            else -> BattleVisionCapabilityTier.UNAVAILABLE
        }

        val health = sensorFeatures.map { (feat, title, loc) ->
            val cap = capabilities[feat]
            val status = when {
                cap?.status == CapabilityStatus.SUPPORTED && isStale -> SensorHealthStatus.STALE
                cap?.status == CapabilityStatus.SUPPORTED -> SensorHealthStatus.LIVE
                cap?.status == CapabilityStatus.UNSUPPORTED -> SensorHealthStatus.UNAVAILABLE
                else -> SensorHealthStatus.NOT_TESTED
            }
            BattleSensorHealth(
                feature = feat,
                title = title,
                hardwareLocation = loc,
                protocolOrBus = cap?.activeSource ?: "No OEM ADAS Bus",
                status = status,
                freshnessLabel = when (status) {
                    SensorHealthStatus.LIVE -> "${ageMs ?: 0} ms"
                    SensorHealthStatus.STALE -> "STALE (${(ageMs ?: 0) / 1000}s)"
                    else -> "--"
                },
                detail = cap?.detailReason ?: "Requires verified ECARX/Flyme ADAS gateway."
            )
        }

        val reverseActive = vehicleTelemetry?.gearPosition?.equals("R", ignoreCase = true) == true
        return BattleVisionSnapshot(
            tier = tier,
            isDemo = false,
            isParkingWorkspaceActive = reverseActive,
            leftBsdAlert = false,
            rightBsdAlert = false,
            rctaAlert = false,
            dowAlert = false,
            laneLeftDetected = false,
            laneRightDetected = false,
            radarZones = ParkingRadarZones(),
            objectTracks = emptyList(),
            sensorHealthList = health,
            bannerMessage = when (tier) {
                BattleVisionCapabilityTier.UNAVAILABLE ->
                    "UNAVAILABLE • OBD-II does not expose Coolray BSD/PDC/ADAS/360° streams. Zero fake cars shown."
                else -> tier.description
            }
        )
    }
}
