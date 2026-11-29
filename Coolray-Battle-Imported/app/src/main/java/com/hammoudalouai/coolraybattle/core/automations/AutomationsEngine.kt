package com.hammoudalouai.coolraybattle.core.automations

import com.hammoudalouai.coolraybattle.data.local.AutomationRuleEntity

enum class AutomationTriggerType(val label: String) {
    MANUAL("One-Tap Routine"),
    BLUETOOTH_CONNECTED("Bluetooth Adapter Connected"),
    VEHICLE_PARKED("Vehicle Parked (Confirmed P)"),
    VEHICLE_DRIVING("Vehicle Driving"),
    TIME_WINDOW("Scheduled Time Window"),
    APP_LAUNCH("Launcher Startup / Resume"),
    NETWORK_ONLINE("Wi-Fi / Mobile Connected"),
    BATTERY_LOW("Host Battery Low (<25%)")
}

enum class AutomationActionType(val label: String, val isSafetySensitive: Boolean) {
    CHANGE_PROFILE("Switch Visual Profile", isSafetySensitive = false),
    ACTIVATE_DRIVE_MODE("Switch to BATTLE DRIVE", isSafetySensitive = false),
    OPEN_NAVIGATION("Launch Google Maps Navigation", isSafetySensitive = false),
    SHOW_ALERT("Display Cockpit Alert", isSafetySensitive = false),
    SET_AMBIENT_AUDIO("Set Ambient Soundscape", isSafetySensitive = false),
    RUN_QUICK_SCAN("Trigger Safe OBD-II Read Scan", isSafetySensitive = true),
    VEHICLE_PREVIEW_MACRO("Safe 3D Preview / Cabin Check", isSafetySensitive = true)
}

sealed interface AutomationEvalResult {
    data class Executed(val rule: AutomationRuleEntity, val message: String) : AutomationEvalResult
    data class NeedsConfirmation(val rule: AutomationRuleEntity, val reason: String) : AutomationEvalResult
    data class Blocked(val rule: AutomationRuleEntity, val reason: String) : AutomationEvalResult
}

data class AutomationRuntimeContext(
    val bluetoothConnected: Boolean = false,
    val isParked: Boolean = false,
    val isDriving: Boolean = false,
    val isNetworkOnline: Boolean = false,
    val hostBatteryPercent: Int? = null
)

/**
 * Loop-guarded 3-tier BATTLE AUTOMATIONS engine (Section 17):
 * - Simple: 6 ready-made one-tap routines (Night Arrival, Drive Ready, Showroom Moment, Music Session, Scan Session, Morning Reset).
 * - Custom & Advanced: trigger + AND condition + delay + cooldown + priority + cycle prevention.
 */
object AutomationsEngine {

    const val MAX_CHAIN_DEPTH = 3

    fun defaultPresetRules(): List<AutomationRuleEntity> = listOf(
        AutomationRuleEntity(
            id = "preset_night_arrival",
            name = "Night Arrival",
            tier = "SIMPLE",
            triggerType = AutomationTriggerType.TIME_WINDOW.name,
            conditionExpr = "PARKED",
            actionType = AutomationActionType.CHANGE_PROFILE.name,
            actionPayload = "NIGHT",
            cooldownSec = 60,
            priority = 80,
            requiresConfirmation = false
        ),
        AutomationRuleEntity(
            id = "preset_drive_ready",
            name = "Drive Ready",
            tier = "SIMPLE",
            triggerType = AutomationTriggerType.VEHICLE_DRIVING.name,
            conditionExpr = "NONE",
            actionType = AutomationActionType.ACTIVATE_DRIVE_MODE.name,
            actionPayload = "DRIVE",
            cooldownSec = 30,
            priority = 95,
            requiresConfirmation = false
        ),
        AutomationRuleEntity(
            id = "preset_showroom_moment",
            name = "Showroom Moment",
            tier = "SIMPLE",
            triggerType = AutomationTriggerType.VEHICLE_PARKED.name,
            conditionExpr = "PARKED",
            actionType = AutomationActionType.SET_AMBIENT_AUDIO.name,
            actionPayload = "STUDIO",
            cooldownSec = 30,
            priority = 60,
            requiresConfirmation = false
        ),
        AutomationRuleEntity(
            id = "preset_music_session",
            name = "Music Session",
            tier = "SIMPLE",
            triggerType = AutomationTriggerType.MANUAL.name,
            conditionExpr = "NONE",
            actionType = AutomationActionType.SHOW_ALERT.name,
            actionPayload = "Battle Crimson atmosphere & media controls ready.",
            cooldownSec = 15,
            priority = 55,
            requiresConfirmation = false
        ),
        AutomationRuleEntity(
            id = "preset_scan_session",
            name = "Scan Session",
            tier = "SIMPLE",
            triggerType = AutomationTriggerType.BLUETOOTH_CONNECTED.name,
            conditionExpr = "PARKED",
            actionType = AutomationActionType.RUN_QUICK_SCAN.name,
            actionPayload = "MODE_03_READ",
            cooldownSec = 45,
            priority = 85,
            requiresConfirmation = true
        ),
        AutomationRuleEntity(
            id = "preset_morning_reset",
            name = "Morning Reset",
            tier = "SIMPLE",
            triggerType = AutomationTriggerType.APP_LAUNCH.name,
            conditionExpr = "NONE",
            actionType = AutomationActionType.CHANGE_PROFILE.name,
            actionPayload = "BATTLE",
            cooldownSec = 120,
            priority = 40,
            requiresConfirmation = false
        ),
        AutomationRuleEntity(
            id = "preset_study_mode",
            name = "Study Focus Mode",
            tier = "SIMPLE",
            triggerType = AutomationTriggerType.VEHICLE_PARKED.name,
            conditionExpr = "PARKED",
            actionType = AutomationActionType.SET_AMBIENT_AUDIO.name,
            actionPayload = "STUDY",
            cooldownSec = 45,
            priority = 65,
            requiresConfirmation = false
        )
    )

    val supportedConditionTokens = setOf("NONE", "PARKED", "DRIVING", "BT_READY", "ONLINE", "LOW_BATTERY")

    fun isValidConditionExpr(conditionExpr: String): Boolean {
        val norm = conditionExpr.trim().uppercase()
        if (norm.isEmpty() || norm == "NONE") return true
        val clauses = norm.split("AND").map { it.trim() }
        return clauses.isNotEmpty() && clauses.all { it in supportedConditionTokens }
    }

    fun evaluateExecution(
        rule: AutomationRuleEntity,
        runtimeContext: AutomationRuntimeContext,
        userConfirmed: Boolean,
        activeExecutionChainIds: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): AutomationEvalResult {
        if (!rule.enabled) {
            return AutomationEvalResult.Blocked(rule, "Rule is disabled.")
        }
        if (rule.id in activeExecutionChainIds || activeExecutionChainIds.size >= MAX_CHAIN_DEPTH) {
            return AutomationEvalResult.Blocked(
                rule,
                "Loop/cycle guard prevented recursive re-execution (depth ${activeExecutionChainIds.size})."
            )
        }
        val elapsedSec = ((nowMs - rule.lastExecutedMs).coerceAtLeast(0L) / 1000L)
        if (rule.lastExecutedMs > 0L && elapsedSec < rule.cooldownSec) {
            return AutomationEvalResult.Blocked(
                rule,
                "Cooldown active (${rule.cooldownSec - elapsedSec}s remaining) to prevent flickering loops."
            )
        }
        if (!matchesCondition(rule.conditionExpr, runtimeContext)) {
            return AutomationEvalResult.Blocked(
                rule,
                "Condition '${rule.conditionExpr}' not satisfied in current state."
            )
        }

        val actionEnum = AutomationActionType.entries.firstOrNull { it.name == rule.actionType }
        val safetyRequired = rule.requiresConfirmation || (actionEnum?.isSafetySensitive == true)
        if (safetyRequired && !userConfirmed) {
            return AutomationEvalResult.NeedsConfirmation(
                rule,
                "Safety confirmation required before running '${rule.name}'."
            )
        }
        return AutomationEvalResult.Executed(
            rule,
            "Executed ${actionEnum?.label ?: rule.actionType} (${rule.actionPayload})."
        )
    }

    private fun matchesCondition(conditionExpr: String, ctx: AutomationRuntimeContext): Boolean {
        val norm = conditionExpr.trim().uppercase()
        if (norm.isEmpty() || norm == "NONE") return true
        val clauses = norm.split("AND").map { it.trim() }
        return clauses.all { clause ->
            when (clause) {
                "PARKED" -> ctx.isParked || !ctx.isDriving
                "DRIVING" -> ctx.isDriving
                "BT_READY" -> ctx.bluetoothConnected
                "ONLINE" -> ctx.isNetworkOnline
                "LOW_BATTERY" -> (ctx.hostBatteryPercent ?: 100) < 25
                else -> false
            }
        }
    }
}
