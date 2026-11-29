package com.hammoudalouai.coolraybattle.core.capabilities

import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot

/**
 * Snapshot of active verified hardware connections (none in Milestone 1 until Milestone 3 ELM327
 * or future authorized OEM/Flyme SDK provider attaches).
 */
data class ConnectedInterfaceState(
    val obdAdapterConnected: Boolean = false,
    val obdAdapterName: String? = null,
    val obdSupportedPidsVerified: Boolean = false,
    val oemFlymeGatewayConnected: Boolean = false,
    val oemVerifiedFeatures: Set<VehicleFeature> = emptySet()
)

/**
 * Independently evaluates every vehicle feature.
 * Enforces the rule: connecting ONE interface (e.g., Bluetooth OBD-II) NEVER implies
 * support for body controls, windows, sunroof, cameras, or ADAS.
 */
object CapabilityDetector {

    fun evaluateAll(
        device: DeviceTelemetrySnapshot,
        connected: ConnectedInterfaceState = ConnectedInterfaceState(),
        nowMs: Long = System.currentTimeMillis()
    ): Map<VehicleFeature, FeatureCapability> {
        return VehicleFeature.entries.associateWith { feature ->
            evaluateFeature(feature, device, connected, nowMs)
        }
    }

    private fun evaluateFeature(
        feature: VehicleFeature,
        device: DeviceTelemetrySnapshot,
        connected: ConnectedInterfaceState,
        nowMs: Long
    ): FeatureCapability {
        return when (feature) {
            VehicleFeature.OBD_POWERTRAIN_PIDS,
            VehicleFeature.OBD_DTC_SCANNER -> evaluateObdFeature(feature, device, connected, nowMs)

            VehicleFeature.WINDOWS_CONTROL,
            VehicleFeature.SUNROOF_CONTROL,
            VehicleFeature.DOORS_STATE,
            VehicleFeature.EXTERIOR_LIGHTING -> evaluateOemBodyFeature(feature, connected, nowMs)

            VehicleFeature.BSD_BLIND_SPOT,
            VehicleFeature.RCTA_CROSS_TRAFFIC,
            VehicleFeature.DOW_DOOR_WARNING,
            VehicleFeature.PARKING_RADAR,
            VehicleFeature.CAMERA_360_540,
            VehicleFeature.ADAS_OBJECT_TRACKS -> evaluateOemAdasFeature(feature, connected, nowMs)
        }
    }

    private fun evaluateObdFeature(
        feature: VehicleFeature,
        device: DeviceTelemetrySnapshot,
        connected: ConnectedInterfaceState,
        nowMs: Long
    ): FeatureCapability {
        return when {
            !device.hasBluetoothAdapter -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.UNSUPPORTED,
                activeSource = "No Bluetooth Radio",
                detailReason = "Host device/emulator does not expose a Bluetooth Classic adapter for ELM327 OBD-II.",
                lastCheckedMs = nowMs
            )
            !device.bluetoothPermissionGranted -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.PERMISSION_DENIED,
                activeSource = "Bluetooth Permission Required",
                detailReason = "Grant Bluetooth permissions in Capability Center when ready to pair an ELM327 adapter.",
                lastCheckedMs = nowMs
            )
            connected.obdAdapterConnected && connected.obdSupportedPidsVerified -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.SUPPORTED,
                activeSource = connected.obdAdapterName ?: "Verified Bluetooth OBD-II",
                detailReason = "ELM327 adapter handshaked and verified supported PIDs/protocols.",
                lastCheckedMs = nowMs
            )
            else -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.DISCONNECTED,
                activeSource = "Bluetooth Ready — No Adapter Paired",
                detailReason = "Bluetooth hardware is ready; no OBD-II adapter connected (ELM327 driver wires in Milestone 3).",
                lastCheckedMs = nowMs
            )
        }
    }

    private fun evaluateOemBodyFeature(
        feature: VehicleFeature,
        connected: ConnectedInterfaceState,
        nowMs: Long
    ): FeatureCapability {
        return when {
            connected.oemFlymeGatewayConnected && feature in connected.oemVerifiedFeatures -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.SUPPORTED,
                activeSource = "Authorized OEM / Flyme Gateway",
                detailReason = "Verified authorized body control interface.",
                lastCheckedMs = nowMs
            )
            connected.obdAdapterConnected -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.UNSUPPORTED,
                activeSource = "OBD-II Does Not Expose BCM Control",
                detailReason = "Standard OBD-II does not expose Coolray Battle windows, sunroof, doors, or lights. Visual preview only.",
                lastCheckedMs = nowMs
            )
            else -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.NOT_YET_TESTED,
                activeSource = "No OEM Gateway Attached",
                detailReason = "Requires future target 2026 Coolray Battle / Flyme Auto interface verification. 3D Visual Preview active.",
                lastCheckedMs = nowMs
            )
        }
    }

    private fun evaluateOemAdasFeature(
        feature: VehicleFeature,
        connected: ConnectedInterfaceState,
        nowMs: Long
    ): FeatureCapability {
        return when {
            connected.oemFlymeGatewayConnected && feature in connected.oemVerifiedFeatures -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.SUPPORTED,
                activeSource = "Authorized OEM ADAS Interface",
                detailReason = "Verified live ADAS/sensor feed.",
                lastCheckedMs = nowMs
            )
            connected.obdAdapterConnected -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.UNSUPPORTED,
                activeSource = "OBD-II Does Not Expose ADAS/Cameras",
                detailReason = "Generic OBD-II does not provide BSD, radar distances, object tracks, or 360° camera streams.",
                lastCheckedMs = nowMs
            )
            else -> FeatureCapability(
                feature = feature,
                status = CapabilityStatus.NOT_YET_TESTED,
                activeSource = "No OEM ADAS Bus Attached",
                detailReason = "Awaiting future 2026 Coolray Battle Flyme Auto discovery. Never fabricates nearby vehicles or camera feeds.",
                lastCheckedMs = nowMs
            )
        }
    }
}
