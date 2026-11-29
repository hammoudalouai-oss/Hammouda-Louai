package com.hammoudalouai.coolraybattle.core

import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityStatus
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability

/**
 * Independent runtime availability state for any modular feature or hardware capability.
 * Connecting one interface (such as Bluetooth OBD-II) never implies other capabilities are Supported.
 */
sealed class CapabilityState(val label: String) {
    /** Hardware/interface verified and actively ready for use. */
    data object Supported : CapabilityState("SUPPORTED")

    /** Explicitly unsupported by the connected hardware or target interface. */
    data object Unsupported : CapabilityState("UNSUPPORTED")

    /** No compatible hardware or external interface is currently connected. */
    data object Disconnected : CapabilityState("DISCONNECTED")

    /** Required runtime Android permission has not been granted by the user. */
    data object PermissionDenied : CapabilityState("PERMISSION DENIED")

    /** Capability has not yet been probed on a physical vehicle/interface. */
    data object NotYetTested : CapabilityState("NOT YET TESTED")

    fun toCapabilityStatus(): CapabilityStatus = when (this) {
        Supported -> CapabilityStatus.SUPPORTED
        Unsupported -> CapabilityStatus.UNSUPPORTED
        Disconnected -> CapabilityStatus.DISCONNECTED
        PermissionDenied -> CapabilityStatus.PERMISSION_DENIED
        NotYetTested -> CapabilityStatus.NOT_YET_TESTED
    }

    companion object {
        fun fromCapabilityStatus(status: CapabilityStatus): CapabilityState = when (status) {
            CapabilityStatus.SUPPORTED -> Supported
            CapabilityStatus.UNSUPPORTED -> Unsupported
            CapabilityStatus.DISCONNECTED -> Disconnected
            CapabilityStatus.PERMISSION_DENIED -> PermissionDenied
            CapabilityStatus.NOT_YET_TESTED -> NotYetTested
        }
    }
}

/**
 * Canonical modular capability descriptor and live verification state.
 * Used across Universal Core, Vehicle Integration, and Demo Sandbox boundaries so every feature
 * independently reports Supported, Unsupported, Disconnected, PermissionDenied, or NotYetTested.
 */
data class Capability(
    val id: String,
    val name: String,
    val state: CapabilityState = CapabilityState.Disconnected,
    val interfaceSource: String = "Unverified Interface",
    val detail: String = "",
    val requiresVehicleHardware: Boolean = true,
    val demoFallbackAvailable: Boolean = true,
    val lastVerifiedAtMs: Long = 0L
) {
    val isSupported: Boolean get() = state is CapabilityState.Supported
    val isUnsupported: Boolean get() = state is CapabilityState.Unsupported
    val isDisconnected: Boolean get() = state is CapabilityState.Disconnected
}

fun FeatureCapability.toCapability(): Capability = Capability(
    id = feature.id,
    name = feature.title,
    state = CapabilityState.fromCapabilityStatus(status),
    interfaceSource = activeSource,
    detail = detailReason,
    requiresVehicleHardware = true,
    demoFallbackAvailable = demoPreviewAvailable,
    lastVerifiedAtMs = lastCheckedMs
)
