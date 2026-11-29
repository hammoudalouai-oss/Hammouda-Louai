package com.hammoudalouai.coolraybattle.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.core.automations.AutomationActionType
import com.hammoudalouai.coolraybattle.core.automations.AutomationTriggerType
import com.hammoudalouai.coolraybattle.core.automations.AutomationsEngine
import com.hammoudalouai.coolraybattle.data.local.AutomationLogEntity
import com.hammoudalouai.coolraybattle.data.local.AutomationRuleEntity
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AutomationTab(val label: String) {
    SIMPLE("Routines"),
    CUSTOM("Builder / Edit"),
    LOGS("History")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationsScreen(
    rules: List<AutomationRuleEntity>,
    logs: List<AutomationLogEntity>,
    onRunRule: (AutomationRuleEntity, Boolean) -> Unit,
    onToggleRuleEnabled: (AutomationRuleEntity, Boolean) -> Unit,
    onSaveCustomRule: (AutomationRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit,
    onClearLogs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.battleColors
    var activeTab by rememberSaveable { mutableStateOf(AutomationTab.SIMPLE) }
    var modeFilter by rememberSaveable { mutableStateOf("ALL") }
    var pendingConfirmRule by remember { mutableStateOf<AutomationRuleEntity?>(null) }

    var editingRuleId by remember { mutableStateOf<String?>(null) }
    var ruleName by remember { mutableStateOf("") }
    var selectedTrigger by remember { mutableStateOf(AutomationTriggerType.MANUAL) }
    var conditionExpr by remember { mutableStateOf("PARKED") }
    var selectedAction by remember { mutableStateOf(AutomationActionType.CHANGE_PROFILE) }
    var actionPayload by remember { mutableStateOf("OBSIDIAN") }
    var cooldownSec by remember { mutableStateOf("30") }
    var conditionError by remember { mutableStateOf<String?>(null) }

    val displayedRules = remember(rules, modeFilter) {
        when (modeFilter) {
            "DRIVE" -> rules.filter { "drive" in it.name.lowercase() || "DRIVING" in it.conditionExpr || it.triggerType == AutomationTriggerType.VEHICLE_DRIVING.name }
            "NIGHT" -> rules.filter { "night" in it.name.lowercase() || "OBSIDIAN" in it.actionPayload || "NIGHT" in it.actionPayload }
            "STUDY" -> rules.filter { "study" in it.name.lowercase() || "STUDY" in it.actionPayload || "SHOWROOM" in it.name.lowercase() }
            "CUSTOM" -> rules.filter { !it.id.startsWith("preset_") }
            else -> rules
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("automations_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("BATTLE AUTOMATIONS", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Offline event-driven routines (Bluetooth, Speed/Park, Network, Battery) with loop & cooldown protection",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.slateTelemetry
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AutomationTab.entries.forEach { tab ->
                    val label = if (tab == AutomationTab.SIMPLE) "Routines (${rules.size})" else tab.label
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        when (activeTab) {
            AutomationTab.SIMPLE -> {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL" to "All", "DRIVE" to "Drive", "NIGHT" to "Night", "STUDY" to "Study", "CUSTOM" to "Custom").forEach { (key, label) ->
                            FilterChip(
                                selected = modeFilter == key,
                                onClick = { modeFilter = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                items(displayedRules, key = { it.id }) { rule ->
                    AutomotiveCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = if (rule.enabled) StatusVerified else colors.slateTelemetry)
                                    Text(rule.name, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "${rule.tier} • ${rule.triggerType} • Cond: ${rule.conditionExpr} • ${rule.cooldownSec}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.slateTelemetry
                                )
                                Text(
                                    text = "Action: ${rule.actionType} -> ${rule.actionPayload}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.slateTelemetry
                                )
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { onToggleRuleEnabled(rule, it) }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (rule.requiresConfirmation) {
                                        pendingConfirmRule = rule
                                    } else {
                                        onRunRule(rule, false)
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Text("RUN NOW", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    editingRuleId = rule.id
                                    ruleName = rule.name
                                    selectedTrigger = AutomationTriggerType.entries.firstOrNull { it.name == rule.triggerType }
                                        ?: AutomationTriggerType.MANUAL
                                    conditionExpr = rule.conditionExpr
                                    selectedAction = AutomationActionType.entries.firstOrNull { it.name == rule.actionType }
                                        ?: AutomationActionType.SHOW_ALERT
                                    actionPayload = rule.actionPayload
                                    cooldownSec = rule.cooldownSec.toString()
                                    conditionError = null
                                    activeTab = AutomationTab.CUSTOM
                                },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text("EDIT", style = MaterialTheme.typography.labelSmall)
                            }
                            if (!rule.id.startsWith("preset_")) {
                                IconButton(onClick = { onDeleteRule(rule.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete rule")
                                }
                            }
                        }
                    }
                }
            }
            AutomationTab.CUSTOM -> {
                item {
                    AutomotiveCard {
                        Text(
                            text = if (editingRuleId != null) "EDIT AUTOMATION RULE" else "CUSTOM / ADVANCED BUILDER",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = ruleName,
                            onValueChange = { ruleName = it },
                            label = { Text("Routine Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Trigger (All 8 Supported)", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AutomationTriggerType.entries.forEach { trg ->
                                FilterChip(
                                    selected = selectedTrigger == trg,
                                    onClick = { selectedTrigger = trg },
                                    label = { Text(trg.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = conditionExpr,
                            onValueChange = {
                                conditionExpr = it
                                conditionError = null
                            },
                            isError = conditionError != null,
                            label = { Text("Condition (NONE, PARKED, DRIVING, BT_READY, ONLINE, LOW_BATTERY)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (conditionError != null) {
                            Text(conditionError!!, style = MaterialTheme.typography.labelSmall, color = StatusFault)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Action", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AutomationActionType.entries.forEach { act ->
                                FilterChip(
                                    selected = selectedAction == act,
                                    onClick = { selectedAction = act },
                                    label = { Text(act.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = actionPayload,
                            onValueChange = { actionPayload = it },
                            label = { Text("Payload (e.g. OBSIDIAN, STUDY, CLOSE_ALL, fuel)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cooldownSec,
                            onValueChange = { cooldownSec = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Cooldown (seconds)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (editingRuleId != null) {
                                OutlinedButton(
                                    onClick = {
                                        editingRuleId = null
                                        ruleName = ""
                                        conditionError = null
                                        activeTab = AutomationTab.SIMPLE
                                    },
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Text("CANCEL", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = {
                                    val cleanCond = conditionExpr.trim().uppercase().ifEmpty { "NONE" }
                                    if (!AutomationsEngine.isValidConditionExpr(cleanCond)) {
                                        conditionError = "Use valid tokens joined by AND: ${AutomationsEngine.supportedConditionTokens.joinToString()}"
                                        return@Button
                                    }
                                    val cleanName = ruleName.trim().ifEmpty { selectedAction.label }
                                    val id = editingRuleId ?: "custom_${System.currentTimeMillis()}"
                                    onSaveCustomRule(
                                        AutomationRuleEntity(
                                            id = id,
                                            name = cleanName,
                                            tier = if (id.startsWith("preset_")) "SIMPLE" else "CUSTOM",
                                            triggerType = selectedTrigger.name,
                                            conditionExpr = cleanCond,
                                            actionType = selectedAction.name,
                                            actionPayload = actionPayload.trim(),
                                            cooldownSec = cooldownSec.toIntOrNull()?.coerceIn(5, 3600) ?: 30,
                                            priority = 70,
                                            requiresConfirmation = selectedAction.isSafetySensitive,
                                            enabled = true
                                        )
                                    )
                                    editingRuleId = null
                                    ruleName = ""
                                    conditionError = null
                                    activeTab = AutomationTab.SIMPLE
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Text(if (editingRuleId != null) "UPDATE RULE" else "SAVE AUTOMATION RULE", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            AutomationTab.LOGS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("EXECUTION HISTORY (${logs.size})", style = MaterialTheme.typography.labelMedium, color = colors.slateTelemetry)
                        if (logs.isNotEmpty()) {
                            OutlinedButton(onClick = onClearLogs, modifier = Modifier.heightIn(min = 40.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                                Text("CLEAR LOGS", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (logs.isEmpty()) {
                    item {
                        AutomotiveCard {
                            Text("No automation executions yet.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                        }
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        val ts = remember(log.timestampMs) {
                            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestampMs))
                        }
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(ts, style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                Text(log.ruleName, style = MaterialTheme.typography.titleSmall)
                                Text(log.status, style = MaterialTheme.typography.labelSmall, color = if (log.status == "EXECUTED") StatusVerified else StatusDemo)
                            }
                            Text(log.detail, style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                        }
                        HorizontalDivider(color = colors.borderHairline)
                    }
                }
            }
        }
    }

    pendingConfirmRule?.let { rule ->
        AlertDialog(
            onDismissRequest = { pendingConfirmRule = null },
            containerColor = colors.graphite,
            title = { Text("Confirm Safety Routine") },
            text = { Text("Execute '${rule.name}' (${rule.actionType}) now?") },
            confirmButton = {
                Button(onClick = {
                    onRunRule(rule, true)
                    pendingConfirmRule = null
                }) { Text("CONFIRM") }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmRule = null }) { Text("CANCEL") }
            }
        )
    }
}
