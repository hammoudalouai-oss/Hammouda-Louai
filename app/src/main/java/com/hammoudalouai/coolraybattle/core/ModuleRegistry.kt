package com.hammoudalouai.coolraybattle.core

import kotlinx.coroutines.flow.StateFlow
import kotlin.coroutines.cancellation.CancellationException

/**
 * Metadata and live isolation status of a module registered in [ModuleRegistry].
 */
data class RegisteredModule(
    val id: String,
    val name: String,
    val dependencies: List<String> = emptyList(),
    val hardwareRequirements: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val offlineCapable: Boolean = true,
    val cloudRequired: Boolean = false,
    val fallbackBehavior: String,
    val capabilities: List<Capability> = emptyList(),
    val isFaultIsolated: Boolean = false,
    val faultReason: String? = null
)

/**
 * Base architectural contract for the COOLRAY BATTLE Module Registry.
 * Supports modular feature registration, independent capability reporting
 * (Supported / Unsupported / Disconnected), and per-module crash isolation so a fault
 * in any optional or vehicle module never crashes the Universal Core.
 */
interface ModuleRegistry {

    /** Live stream of all registered modules and their current isolation status. */
    val registeredModules: StateFlow<List<RegisteredModule>>

    /** Live map of independently reported capabilities keyed by [Capability.id]. */
    val reportedCapabilities: StateFlow<Map<String, Capability>>

    /** Registers or updates a module descriptor in the registry. */
    fun registerModule(module: RegisteredModule)

    /** Looks up a registered module by its unique identifier. */
    fun getModule(moduleId: String): RegisteredModule?

    /** Publishes or updates the verified state of an individual [Capability]. */
    fun reportCapability(capability: Capability)

    /** Returns the latest reported [Capability] for [capabilityId], if known. */
    fun getCapability(capabilityId: String): Capability?

    /** Marks a single module as fault-isolated without disrupting sibling modules. */
    fun reportModuleFault(moduleId: String, reason: String)

    /** Clears a previously recorded fault on [moduleId] so the module can recover. */
    fun clearModuleFault(moduleId: String)

    /** Returns the active fault message for [moduleId], or null if healthy. */
    fun getFaultFor(moduleId: String): String?

    /**
     * Executes [block] inside a crash-isolation boundary for [moduleId].
     * Cooperative [CancellationException] is always rethrown; any other module exception
     * is isolated via [reportModuleFault] and safely routed to [fallback].
     */
    fun <T> runIsolated(
        moduleId: String,
        fallback: () -> T,
        block: () -> T
    ): T {
        return try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            reportModuleFault(moduleId, t.message ?: t::class.java.simpleName)
            fallback()
        }
    }
}
