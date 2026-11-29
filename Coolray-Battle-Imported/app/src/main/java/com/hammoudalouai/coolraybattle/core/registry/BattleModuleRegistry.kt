package com.hammoudalouai.coolraybattle.core.registry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.core.Capability
import com.hammoudalouai.coolraybattle.core.ModuleRegistry
import com.hammoudalouai.coolraybattle.core.RegisteredModule
import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityStatus
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.toCapability
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusFaultContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ModuleCategory(val label: String) {
    UNIVERSAL_CORE("Universal Core"),
    ISOLATED_SANDBOX("Demo Sandbox"),
    HYBRID_COCKPIT("Hybrid Cockpit"),
    VEHICLE_MODULE("Vehicle Integration"),
    OPTIONAL_CLOUD("Optional AI / Cloud")
}

enum class ModuleAvailability(val label: String) {
    ACTIVE("ACTIVE"),
    READY_DEMO("DEMO ACTIVE"),
    DEGRADED_FALLBACK("FALLBACK"),
    STANDBY_OFFLINE("OFFLINE / OPT-IN"),
    HARDWARE_REQUIRED("VEHICLE REQUIRED"),
    PLANNED_NEXT_MILESTONE("PLANNED"),
    ISOLATED_FAULT("FAULT ISOLATED")
}

data class BattleModuleDescriptor(
    val id: String,
    val title: String,
    val summary: String,
    val category: ModuleCategory,
    val dependencies: List<String>,
    val hardwareRequirements: List<String>,
    val permissions: List<String>,
    val offlineCapable: Boolean,
    val cloudRequired: Boolean,
    val fallbackBehavior: String,
    val targetMilestone: Int,
    val implementedNow: Boolean
)

data class BattleModuleState(
    val descriptor: BattleModuleDescriptor,
    val availability: ModuleAvailability,
    val statusDetail: String,
    val faultMessage: String? = null
)

/**
 * Central BATTLE MODULE REGISTRY.
 * Every module declares dependencies, hardware/permission requirements, offline/cloud capability,
 * and fallback behavior. Faults are isolated per module so the Universal Core never crashes.
 */
class BattleModuleRegistry : ModuleRegistry {

    private val descriptors: MutableList<BattleModuleDescriptor> = mutableListOf(
        BattleModuleDescriptor(
            id = "home_launcher",
            title = "Home & Adaptive Launcher",
            summary = "Architectural clock, hero vehicle viewport, shortcuts, standalone & optional HOME mode.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("theme_system", "local_persistence"),
            hardwareRequirements = emptyList(),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Falls back to 2D Studio hero if 3D GPU throttles.",
            targetMilestone = 1,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "app_drawer",
            title = "App Drawer",
            summary = "Search-first installed application launcher with grid/list modes and recovery.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("home_launcher"),
            hardwareRequirements = emptyList(),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Handles launch exceptions safely and retains native Settings link.",
            targetMilestone = 1,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "quick_panel",
            title = "BATTLE Quick Panel",
            summary = "Control center for Operating Mode, Profiles, 3D LOD, and Android Settings fallback.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("home_launcher", "capability_center"),
            hardwareRequirements = emptyList(),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Always falls back to native Android system settings intents.",
            targetMilestone = 1,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "digital_garage_3d",
            title = "Digital Garage & 3D Pipeline",
            summary = "OpenGL ES 3.0 interactive proxy, external glTF/GLB importer, LOD & 2D Studio fallback.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("theme_system", "local_persistence"),
            hardwareRequirements = listOf("OpenGL ES 3.0 (optional; 2D fallback supported)"),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Switches cleanly to Photorealistic 2D Studio Reference on software/constrained GPUs.",
            targetMilestone = 1,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "capability_center",
            title = "Capability Center & Device Audit",
            summary = "Independent 12-feature vehicle capability matrix and separated host device telemetry.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("local_persistence"),
            hardwareRequirements = emptyList(),
            permissions = listOf("Optional: BLUETOOTH_CONNECT, ACCESS_FINE_LOCATION"),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Reports PERMISSION_DENIED or UNSUPPORTED individually without blocking launch.",
            targetMilestone = 1,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "demo_sandbox",
            title = "Demo Mode Sandbox",
            summary = "Quarantined opt-in simulated vehicle telemetry and interactive 3D preview emitter.",
            category = ModuleCategory.ISOLATED_SANDBOX,
            dependencies = listOf("capability_center"),
            hardwareRequirements = emptyList(),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Cancels all simulated jobs immediately on disable; zero write access to verified DB.",
            targetMilestone = 1,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "design_studio",
            title = "Design Studio & Profiles",
            summary = "Profile presets (BATTLE, ORIGINAL, PURE, NIGHT), visual configurator & export credit.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("theme_system", "local_persistence"),
            hardwareRequirements = emptyList(),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Full offline theme/profile editing; optional 1K/2K/4K AI Showroom gated in Milestone 4.",
            targetMilestone = 2,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "vehicle_controls_3d",
            title = "Direct 3D Vehicle Controls",
            summary = "Hold-move/release-stop/double-tap windows & sunroof FSM + parked lighting interlock.",
            category = ModuleCategory.VEHICLE_MODULE,
            dependencies = listOf("digital_garage_3d", "capability_center"),
            hardwareRequirements = listOf("Authorized OEM / Flyme Auto Body Gateway"),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Strictly Visual Preview or Demo Simulated until authorized OEM interface verified.",
            targetMilestone = 2,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_care",
            title = "BATTLE CARE Ownership Memory",
            summary = "Local-first Room maintenance logbook, oil/tire/warranty history & JSON backup.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("local_persistence"),
            hardwareRequirements = emptyList(),
            permissions = listOf("Zero-permission Android Photo Picker (Milestone 3)"),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Works 100% offline with manual entry; AI Darija/FR/EN draft parsing optional.",
            targetMilestone = 3,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_scan",
            title = "BATTLE SCAN Diagnostics",
            summary = "Bluetooth ELM327 OBD-II Mode 01/02/03/04/09 scanner with explicit clear confirmation.",
            category = ModuleCategory.VEHICLE_MODULE,
            dependencies = listOf("capability_center", "local_persistence"),
            hardwareRequirements = listOf("Bluetooth ELM327 / STN OBD-II Adapter"),
            permissions = listOf("BLUETOOTH_SCAN", "BLUETOOTH_CONNECT"),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Reports DISCONNECTED or PERMISSION_DENIED; optional Demo Scan in Demo Mode.",
            targetMilestone = 3,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_ai",
            title = "BATTLE AI Unified Assistant",
            summary = "Local-first command engine + Configurable Firebase AI Logic Model Registry.",
            category = ModuleCategory.OPTIONAL_CLOUD,
            dependencies = listOf("ai_model_registry"),
            hardwareRequirements = listOf("Optional Microphone for voice"),
            permissions = listOf("Optional: RECORD_AUDIO"),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Model fallback chain -> Local Offline Command Engine when cloud unavailable.",
            targetMilestone = 4,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_automations",
            title = "BATTLE AUTOMATIONS",
            summary = "Simple, Custom, and Advanced trigger-condition-action routines with loop protection.",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("local_persistence"),
            hardwareRequirements = emptyList(),
            permissions = listOf("Optional: Bluetooth/Location triggers"),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Local routines run offline; safety-sensitive actions always require confirmation.",
            targetMilestone = 4,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_drive",
            title = "BATTLE DRIVE Cockpit",
            summary = "Distraction-guarded split cockpit with large driving controls and priority alerts.",
            category = ModuleCategory.HYBRID_COCKPIT,
            dependencies = listOf("capability_center", "battle_nav"),
            hardwareRequirements = emptyList(),
            permissions = listOf("Optional: ACCESS_FINE_LOCATION"),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Operates with media & nav shortcuts without vehicle gauges.",
            targetMilestone = 5,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_nav",
            title = "BATTLE NAV Shortcuts & POIs",
            summary = "Real Google Maps & Waze intent handoff, favorites, and optional Maps Grounding.",
            category = ModuleCategory.HYBRID_COCKPIT,
            dependencies = listOf("home_launcher"),
            hardwareRequirements = emptyList(),
            permissions = listOf("Optional: ACCESS_FINE_LOCATION"),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Launches installed map apps directly offline; POI grounding optional when online.",
            targetMilestone = 5,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_vision_park",
            title = "BATTLE VISION / SENSE / PARK",
            summary = "3-tier capability-gated surroundings and parking views preserving factory ADAS.",
            category = ModuleCategory.VEHICLE_MODULE,
            dependencies = listOf("capability_center", "digital_garage_3d"),
            hardwareRequirements = listOf("Authorized OEM ADAS / Radar / 360° Camera Interface"),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Shows honest NOT_YET_TESTED outside Demo Mode; never invents nearby cars.",
            targetMilestone = 5,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_hub",
            title = "BATTLE HUB Workspaces",
            summary = "Adaptive multitasking presets (NAV DRIVE, MEDIA, DIAGNOSTICS, CUSTOM).",
            category = ModuleCategory.UNIVERSAL_CORE,
            dependencies = listOf("home_launcher"),
            hardwareRequirements = emptyList(),
            permissions = emptyList(),
            offlineCapable = true,
            cloudRequired = false,
            fallbackBehavior = "Gracefully collapses to single-pane cards on compact phone screens.",
            targetMilestone = 5,
            implementedNow = true
        ),
        BattleModuleDescriptor(
            id = "battle_link",
            title = "BATTLE LINK Cloud Sync",
            summary = "Optional Google Sign-In & Firestore encrypted backup across tablet and phone.",
            category = ModuleCategory.OPTIONAL_CLOUD,
            dependencies = listOf("local_persistence"),
            hardwareRequirements = listOf("Network connection"),
            permissions = emptyList(),
            offlineCapable = false,
            cloudRequired = true,
            fallbackBehavior = "Disabled by default; Universal Core remains 100% functional offline.",
            targetMilestone = 5,
            implementedNow = true
        )
    )

    private val _faults = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _reportedCapabilities = MutableStateFlow<Map<String, Capability>>(emptyMap())
    override val reportedCapabilities: StateFlow<Map<String, Capability>> = _reportedCapabilities.asStateFlow()

    private val _modules = MutableStateFlow<List<BattleModuleState>>(
        descriptors.map {
            BattleModuleState(
                descriptor = it,
                availability = if (it.implementedNow) ModuleAvailability.ACTIVE else ModuleAvailability.PLANNED_NEXT_MILESTONE,
                statusDetail = if (it.implementedNow) "Initialized in Universal Core" else "Scheduled for Milestone ${it.targetMilestone}"
            )
        }
    )
    val modules: StateFlow<List<BattleModuleState>> = _modules.asStateFlow()

    private val _registeredModules = MutableStateFlow<List<RegisteredModule>>(buildRegisteredModulesSnapshot())
    override val registeredModules: StateFlow<List<RegisteredModule>> = _registeredModules.asStateFlow()

    override fun registerModule(module: RegisteredModule) {
        val existingIdx = descriptors.indexOfFirst { it.id == module.id }
        val descriptor = BattleModuleDescriptor(
            id = module.id,
            title = module.name,
            summary = module.fallbackBehavior,
            category = if (module.cloudRequired) ModuleCategory.OPTIONAL_CLOUD
            else if (module.hardwareRequirements.isNotEmpty()) ModuleCategory.VEHICLE_MODULE
            else ModuleCategory.UNIVERSAL_CORE,
            dependencies = module.dependencies,
            hardwareRequirements = module.hardwareRequirements,
            permissions = module.permissions,
            offlineCapable = module.offlineCapable,
            cloudRequired = module.cloudRequired,
            fallbackBehavior = module.fallbackBehavior,
            targetMilestone = 1,
            implementedNow = true
        )
        if (existingIdx >= 0) {
            descriptors[existingIdx] = descriptor
        } else {
            descriptors.add(descriptor)
        }
        module.capabilities.forEach { reportCapability(it) }
        if (module.isFaultIsolated && module.faultReason != null) {
            _faults.update { it + (module.id to module.faultReason) }
        }
        _registeredModules.value = buildRegisteredModulesSnapshot()
    }

    override fun getModule(moduleId: String): RegisteredModule? =
        _registeredModules.value.firstOrNull { it.id == moduleId }

    override fun reportCapability(capability: Capability) {
        _reportedCapabilities.update { it + (capability.id to capability) }
        _registeredModules.value = buildRegisteredModulesSnapshot()
    }

    override fun getCapability(capabilityId: String): Capability? =
        _reportedCapabilities.value[capabilityId]

    fun refreshStates(
        mode: OperatingMode,
        capabilities: Map<VehicleFeature, FeatureCapability>,
        cloudAiConfigured: Boolean
    ) {
        _reportedCapabilities.value = capabilities.values.associate { fc ->
            val cap = fc.toCapability()
            cap.id to cap
        }
        val currentFaults = _faults.value
        _modules.value = descriptors.map { descriptor ->
            val fault = currentFaults[descriptor.id]
            if (fault != null) {
                BattleModuleState(
                    descriptor = descriptor,
                    availability = ModuleAvailability.ISOLATED_FAULT,
                    statusDetail = "Isolated error: $fault. Universal Core unaffected.",
                    faultMessage = fault
                )
            } else if (!descriptor.implementedNow) {
                val plannedDetail = when {
                    descriptor.id == "battle_ai" -> "Model Registry ready; Gemini runtime wires in Milestone 4 (optional)."
                    descriptor.id == "battle_link" -> "Optional cloud sync; offline Room database active now."
                    else -> "Architected in registry; scheduled for Milestone ${descriptor.targetMilestone}."
                }
                BattleModuleState(
                    descriptor = descriptor,
                    availability = ModuleAvailability.PLANNED_NEXT_MILESTONE,
                    statusDetail = plannedDetail
                )
            } else {
                resolveImplementedAvailability(descriptor, mode, capabilities, cloudAiConfigured)
            }
        }
        _registeredModules.value = buildRegisteredModulesSnapshot()
    }

    private fun buildRegisteredModulesSnapshot(): List<RegisteredModule> {
        val currentFaults = _faults.value
        val allCaps = _reportedCapabilities.value.values.toList()
        return descriptors.map { d ->
            val fault = currentFaults[d.id]
            RegisteredModule(
                id = d.id,
                name = d.title,
                dependencies = d.dependencies,
                hardwareRequirements = d.hardwareRequirements,
                permissions = d.permissions,
                offlineCapable = d.offlineCapable,
                cloudRequired = d.cloudRequired,
                fallbackBehavior = d.fallbackBehavior,
                capabilities = if (d.id == "capability_center") allCaps else emptyList(),
                isFaultIsolated = fault != null,
                faultReason = fault
            )
        }
    }

    private fun resolveImplementedAvailability(
        descriptor: BattleModuleDescriptor,
        mode: OperatingMode,
        capabilities: Map<VehicleFeature, FeatureCapability>,
        cloudAiConfigured: Boolean
    ): BattleModuleState {
        return when (descriptor.id) {
            "demo_sandbox" -> {
                if (mode == OperatingMode.DEMO_SIMULATED) {
                    BattleModuleState(descriptor, ModuleAvailability.READY_DEMO, "Isolated simulated streams active (quarantined from DB).")
                } else {
                    BattleModuleState(descriptor, ModuleAvailability.STANDBY_OFFLINE, "Inactive. Zero simulated data emitted.")
                }
            }
            "vehicle_controls_3d" -> {
                val windowsStatus = capabilities[VehicleFeature.WINDOWS_CONTROL]?.status ?: CapabilityStatus.NOT_YET_TESTED
                when {
                    mode == OperatingMode.DEMO_SIMULATED -> BattleModuleState(
                        descriptor,
                        ModuleAvailability.READY_DEMO,
                        "Interactive Demo Simulation active (hold-move / release-stop / double-tap)."
                    )
                    windowsStatus == CapabilityStatus.SUPPORTED -> BattleModuleState(
                        descriptor,
                        ModuleAvailability.ACTIVE,
                        "Verified OEM body gateway connected."
                    )
                    else -> BattleModuleState(
                        descriptor,
                        ModuleAvailability.DEGRADED_FALLBACK,
                        "Visual Preview Only — ${windowsStatus.label} (no OEM gateway)."
                    )
                }
            }
            "battle_scan" -> {
                val obdStatus = capabilities[VehicleFeature.OBD_POWERTRAIN_PIDS]?.status ?: CapabilityStatus.DISCONNECTED
                when {
                    mode == OperatingMode.DEMO_SIMULATED -> BattleModuleState(
                        descriptor,
                        ModuleAvailability.READY_DEMO,
                        "Demo OBD-II diagnostic showcase active."
                    )
                    obdStatus == CapabilityStatus.SUPPORTED -> BattleModuleState(
                        descriptor,
                        ModuleAvailability.ACTIVE,
                        "Verified Bluetooth ELM327 OBD-II connected."
                    )
                    else -> BattleModuleState(
                        descriptor,
                        ModuleAvailability.HARDWARE_REQUIRED,
                        "OBD-II Scanner ready (${obdStatus.label})."
                    )
                }
            }
            "battle_ai" -> {
                if (cloudAiConfigured) {
                    BattleModuleState(descriptor, ModuleAvailability.ACTIVE, "Local command engine + Firebase AI Logic active.")
                } else {
                    BattleModuleState(descriptor, ModuleAvailability.STANDBY_OFFLINE, "Offline local command engine active; cloud AI optional.")
                }
            }
            "battle_drive", "battle_nav" -> BattleModuleState(
                descriptor,
                if (mode == OperatingMode.DEMO_SIMULATED) ModuleAvailability.READY_DEMO else ModuleAvailability.ACTIVE,
                "Navigation, media deck & compass active offline."
            )
            else -> BattleModuleState(descriptor, ModuleAvailability.ACTIVE, "Operational offline in Universal Core.")
        }
    }

    override fun reportModuleFault(moduleId: String, reason: String) {
        _faults.update { it + (moduleId to reason) }
        _modules.update { list ->
            list.map { state ->
                if (state.descriptor.id == moduleId) {
                    state.copy(
                        availability = ModuleAvailability.ISOLATED_FAULT,
                        statusDetail = "Isolated error: $reason. Universal Core unaffected.",
                        faultMessage = reason
                    )
                } else {
                    state
                }
            }
        }
        _registeredModules.value = buildRegisteredModulesSnapshot()
    }

    override fun clearModuleFault(moduleId: String) {
        _faults.update { it - moduleId }
        _registeredModules.value = buildRegisteredModulesSnapshot()
    }

    override fun getFaultFor(moduleId: String): String? = _faults.value[moduleId]
}

/**
 * Isolated crash/error boundary composable for every COOLRAY BATTLE module.
 * Ensures a failing module displays a controlled fallback without crashing the launcher shell.
 */
@Composable
fun SafeModuleHost(
    moduleId: String,
    moduleTitle: String,
    faultMessage: String?,
    fallbackDescription: String,
    onResetFault: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (faultMessage != null) {
        LiquidGlassSurface(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("module_fault_card_$moduleId"),
            variant = LiquidGlassVariant.AGENTIC_GLOW,
            shape = MaterialTheme.shapes.large,
            accentGlowColor = StatusFault
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Module fault isolated",
                        tint = StatusFault
                    )
                    Text(
                        text = "$moduleTitle — Fault Isolated",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = faultMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Fallback: $fallbackDescription",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onResetFault,
                    modifier = Modifier.testTag("reset_module_fault_$moduleId")
                ) {
                    Text("Recover Module")
                }
            }
        }
    } else {
        content()
    }
}
