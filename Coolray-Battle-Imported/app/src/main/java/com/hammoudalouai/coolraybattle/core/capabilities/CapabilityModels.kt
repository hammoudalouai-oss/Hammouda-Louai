package com.hammoudalouai.coolraybattle.core.capabilities

/**
 * Top-level operating mode for COOLRAY BATTLE.
 * UNIVERSAL_STANDALONE is the default hardware-independent mode.
 * DEMO_SIMULATED is strictly opt-in and quarantined.
 * CONNECTED_VERIFIED activates ONLY when compatible hardware handshakes and verifies capabilities.
 */
enum class OperatingMode(val badgeLabel: String, val description: String) {
    UNIVERSAL_STANDALONE(
        badgeLabel = "UNIVERSAL • NO VEHICLE",
        description = "Hardware-independent standalone mode. No physical vehicle connected; zero simulated telemetry."
    ),
    DEMO_SIMULATED(
        badgeLabel = "DEMO MODE • SIMULATED",
        description = "Opt-in isolated simulation for phone & emulator testing. Never represents real vehicle data."
    ),
    CONNECTED_VERIFIED(
        badgeLabel = "CONNECTED • VERIFIED",
        description = "Live hardware interface detected and verified. Only individually confirmed features are enabled."
    )
}

/**
 * Independent capability state reported per vehicle feature.
 * Connecting one interface (e.g., Bluetooth OBD-II) NEVER implies other features are supported.
 */
enum class CapabilityStatus(val label: String) {
    SUPPORTED("SUPPORTED"),
    UNSUPPORTED("UNSUPPORTED"),
    DISCONNECTED("DISCONNECTED"),
    PERMISSION_DENIED("PERMISSION DENIED"),
    NOT_YET_TESTED("NOT YET TESTED")
}

enum class VehicleFeatureCategory(val label: String) {
    POWERTRAIN_OBD("Powertrain & Diagnostics"),
    BODY_CONTROLS("Body & Comfort Controls"),
    ADAS_SURROUNDINGS("ADAS & Surroundings")
}

enum class VehicleFeature(
    val id: String,
    val title: String,
    val category: VehicleFeatureCategory,
    val expectedInterface: String,
    val safetyNote: String
) {
    OBD_POWERTRAIN_PIDS(
        id = "obd_powertrain_pids",
        title = "Powertrain Live PIDs (Speed, RPM, Coolant, Boost)",
        category = VehicleFeatureCategory.POWERTRAIN_OBD,
        expectedInterface = "Bluetooth ELM327 / OBD-II (ISO 15765-4)",
        safetyNote = "Read-only SAE J1979 polling."
    ),
    OBD_DTC_SCANNER(
        id = "obd_dtc_scanner",
        title = "OBD-II Trouble Codes & Freeze Frame",
        category = VehicleFeatureCategory.POWERTRAIN_OBD,
        expectedInterface = "Bluetooth ELM327 / OBD-II (Mode 02/03/04/09)",
        safetyNote = "Never clears codes automatically; requires explicit two-step confirmation."
    ),
    WINDOWS_CONTROL(
        id = "windows_control",
        title = "Power Windows (4x incl. Front-Right Hold/Stop)",
        category = VehicleFeatureCategory.BODY_CONTROLS,
        expectedInterface = "Authorized OEM / Flyme Auto Body Gateway",
        safetyNote = "Not exposed by generic OBD-II. Visual preview only until OEM API verified."
    ),
    SUNROOF_CONTROL(
        id = "sunroof_control",
        title = "Panoramic Sunroof (Toit Ouvrant)",
        category = VehicleFeatureCategory.BODY_CONTROLS,
        expectedInterface = "Authorized OEM / Flyme Auto Body Gateway",
        safetyNote = "Not exposed by generic OBD-II. Visual preview only until OEM API verified."
    ),
    DOORS_STATE(
        id = "doors_state",
        title = "Door Latch States & Trunk",
        category = VehicleFeatureCategory.BODY_CONTROLS,
        expectedInterface = "Authorized OEM / Flyme Auto BCM Interface",
        safetyNote = "Physical state separated strictly from 3D preview."
    ),
    EXTERIOR_LIGHTING(
        id = "exterior_lighting",
        title = "Exterior Lighting Status & Parked Control",
        category = VehicleFeatureCategory.BODY_CONTROLS,
        expectedInterface = "Authorized OEM / Flyme Auto Body Gateway",
        safetyNote = "Physical lighting commands blocked while driving or when park state is unknown."
    ),
    BSD_BLIND_SPOT(
        id = "bsd_blind_spot",
        title = "Blind Spot Detection (BSD)",
        category = VehicleFeatureCategory.ADAS_SURROUNDINGS,
        expectedInterface = "Authorized OEM ADAS Interface (Level 1+)",
        safetyNote = "Informational only; never replaces factory ADAS warnings."
    ),
    RCTA_CROSS_TRAFFIC(
        id = "rcta_cross_traffic",
        title = "Rear Cross Traffic Alert (RCTA)",
        category = VehicleFeatureCategory.ADAS_SURROUNDINGS,
        expectedInterface = "Authorized OEM ADAS Interface (Level 1+)",
        safetyNote = "Never inferred from generic sensors."
    ),
    DOW_DOOR_WARNING(
        id = "dow_door_warning",
        title = "Door Opening Warning (DOW)",
        category = VehicleFeatureCategory.ADAS_SURROUNDINGS,
        expectedInterface = "Authorized OEM ADAS Interface (Level 1+)",
        safetyNote = "Requires verified OEM radar warning feed."
    ),
    PARKING_RADAR(
        id = "parking_radar",
        title = "Front & Rear Parking Radar",
        category = VehicleFeatureCategory.ADAS_SURROUNDINGS,
        expectedInterface = "Authorized OEM Park Assist Gateway",
        safetyNote = "Distance values displayed only when genuinely exposed."
    ),
    CAMERA_360_540(
        id = "camera_360_540",
        title = "360° / 540° Surround Camera Feeds",
        category = VehicleFeatureCategory.ADAS_SURROUNDINGS,
        expectedInterface = "Authorized Flyme Auto / OEM Video Interface",
        safetyNote = "Never creates fake camera feeds; preserves factory parking display."
    ),
    ADAS_OBJECT_TRACKS(
        id = "adas_object_tracks",
        title = "Level-3 ADAS Object-Level Tracks",
        category = VehicleFeatureCategory.ADAS_SURROUNDINGS,
        expectedInterface = "Authorized OEM Sensor Fusion Bus (Level 3)",
        safetyNote = "Never fabricates nearby car coordinates from simple warning bits."
    )
}

data class FeatureCapability(
    val feature: VehicleFeature,
    val status: CapabilityStatus,
    val activeSource: String,
    val detailReason: String,
    val lastCheckedMs: Long,
    val demoPreviewAvailable: Boolean = true
)
