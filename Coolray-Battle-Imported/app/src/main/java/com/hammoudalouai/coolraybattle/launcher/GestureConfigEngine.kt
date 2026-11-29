package com.hammoudalouai.coolraybattle.launcher

enum class LauncherGestureSlot(val label: String, val systemEdgeConflictRisk: Boolean) {
    SWIPE_UP("Swipe Up", systemEdgeConflictRisk = false),
    SWIPE_DOWN("Swipe Down", systemEdgeConflictRisk = false),
    DOUBLE_TAP("Double Tap Stage", systemEdgeConflictRisk = false),
    LEFT_EDGE("Left Edge Swipe", systemEdgeConflictRisk = true),
    RIGHT_EDGE("Right Edge Swipe", systemEdgeConflictRisk = true)
}

enum class GestureTargetAction(val label: String) {
    OPEN_APP_DRAWER("Open App Drawer"),
    OPEN_QUICK_PANEL("Open Quick Panel"),
    TOGGLE_SHOWROOM("Toggle Showroom"),
    TOGGLE_HOME_STATS("Toggle Stats Inspector"),
    OPEN_BATTLE_AI("Open BATTLE AI"),
    OPEN_BATTLE_VISION("Open BATTLE VISION"),
    NONE("Disabled")
}

data class GestureConflictReport(
    val hasConflicts: Boolean,
    val duplicateActions: Map<GestureTargetAction, List<LauncherGestureSlot>>,
    val systemNavWarnings: List<String>
)

/**
 * Customizable launcher gesture mapper & conflict detector (Section 6).
 * Prevents interference with essential Android edge back navigation.
 */
object GestureConfigEngine {

    val defaultMappings: Map<LauncherGestureSlot, GestureTargetAction> = mapOf(
        LauncherGestureSlot.SWIPE_UP to GestureTargetAction.OPEN_APP_DRAWER,
        LauncherGestureSlot.SWIPE_DOWN to GestureTargetAction.OPEN_QUICK_PANEL,
        LauncherGestureSlot.DOUBLE_TAP to GestureTargetAction.TOGGLE_SHOWROOM,
        LauncherGestureSlot.LEFT_EDGE to GestureTargetAction.NONE,
        LauncherGestureSlot.RIGHT_EDGE to GestureTargetAction.NONE
    )

    fun detectConflicts(mappings: Map<LauncherGestureSlot, GestureTargetAction>): GestureConflictReport {
        val grouped = mappings.entries
            .filter { it.value != GestureTargetAction.NONE }
            .groupBy({ it.value }, { it.key })
            .filterValues { it.size > 1 }

        val warnings = buildList {
            LauncherGestureSlot.entries.filter { it.systemEdgeConflictRisk }.forEach { edgeSlot ->
                val act = mappings[edgeSlot] ?: GestureTargetAction.NONE
                if (act != GestureTargetAction.NONE) {
                    add("${edgeSlot.label} mapped to '${act.label}' may conflict with Android gesture Back navigation.")
                }
            }
        }
        return GestureConflictReport(
            hasConflicts = grouped.isNotEmpty() || warnings.isNotEmpty(),
            duplicateActions = grouped,
            systemNavWarnings = warnings
        )
    }

    fun serialize(mappings: Map<LauncherGestureSlot, GestureTargetAction>): String =
        mappings.entries.joinToString(";") { "${it.key.name}=${it.value.name}" }

    fun parse(raw: String?): Map<LauncherGestureSlot, GestureTargetAction> {
        if (raw.isNullOrBlank()) return defaultMappings
        val parsed = linkedMapOf<LauncherGestureSlot, GestureTargetAction>().apply {
            putAll(defaultMappings)
        }
        raw.split(";").forEach { pair ->
            val parts = pair.split("=")
            if (parts.size == 2) {
                val slot = LauncherGestureSlot.entries.firstOrNull { it.name == parts[0].trim() }
                val action = GestureTargetAction.entries.firstOrNull { it.name == parts[1].trim() }
                if (slot != null && action != null) {
                    parsed[slot] = action
                }
            }
        }
        return parsed
    }
}
