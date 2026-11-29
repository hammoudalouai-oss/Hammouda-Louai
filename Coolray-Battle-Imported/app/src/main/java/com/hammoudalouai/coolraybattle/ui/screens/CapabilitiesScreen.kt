package com.hammoudalouai.coolraybattle.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.ai.OfflineLocalCommandEngine
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.registry.BattleModuleState
import com.hammoudalouai.coolraybattle.core.registry.ModuleAvailability
import com.hammoudalouai.coolraybattle.core.security.PinVerifyResult
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.DiagnosticScanEntity
import com.hammoudalouai.coolraybattle.data.local.MaintenanceReminderEntity
import com.hammoudalouai.coolraybattle.data.local.TripRecordEntity
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.CapabilityStatusBadge
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.components.SecurityPinDialog
import com.hammoudalouai.coolraybattle.ui.components.SecurityPinDialogMode
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemoContainer
import com.hammoudalouai.coolraybattle.ui.theme.StatusDeviceInfo
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusUnavailable
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.SubtleDivider
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.viewmodel.ActiveTripRecorderState
import com.hammoudalouai.coolraybattle.vehicle.obd.ObdScannerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class IntelTab(val label: String) {
    OBD_MATRIX("OBD-II & Audit"),
    VEHICLE_PROFILE("Vehicle Info"),
    REMINDERS("Reminders"),
    TRIPS("Trip Logs")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapabilitiesScreen(
    operatingMode: OperatingMode,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot? = null,
    preferences: BattlePreferences = BattlePreferences(),
    obdScannerState: ObdScannerUiState = ObdScannerUiState(),
    diagnosticScans: List<DiagnosticScanEntity> = emptyList(),
    maintenanceReminders: List<MaintenanceReminderEntity> = emptyList(),
    tripRecords: List<TripRecordEntity> = emptyList(),
    activeTripState: ActiveTripRecorderState = ActiveTripRecorderState(),
    capabilities: Map<VehicleFeature, FeatureCapability>,
    moduleStates: List<BattleModuleState>,
    onToggleDemoMode: (Boolean) -> Unit,
    onRefreshAudit: () -> Unit,
    onRefreshObdDevices: () -> Unit = {},
    onConnectObdDevice: (String) -> Unit = {},
    onDisconnectObd: () -> Unit = {},
    onReadObdDtcs: () -> Unit = {},
    onSaveScanSnapshot: (String) -> Unit = {},
    onLinkScanToCare: (DiagnosticScanEntity) -> Unit = {},
    onSaveScanAiExplanation: (Long, String) -> Unit = { _, _ -> },
    onDeleteScan: (Long) -> Unit = {},
    onSaveOwnerMetadata: (String, String, String, Int?, String) -> Unit = { _, _, _, _, _ -> },
    onUpsertReminder: (Long, String, String, Int?, Long?, String, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteReminder: (Long) -> Unit = {},
    onStartTrip: () -> Unit = {},
    onStopAndSaveTrip: (String) -> Unit = {},
    onDeleteTrip: (Long) -> Unit = {},
    isPinConfigured: Boolean = false,
    onVerifySecurityPin: (String) -> PinVerifyResult = { PinVerifyResult.Verified },
    onClearObdDtcs: (Boolean, Boolean) -> Unit = { _, _ -> },
    onSimulateModuleFault: (String) -> Unit,
    onRecoverModuleFault: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.battleColors
    var activeTab by rememberSaveable { mutableStateOf(IntelTab.OBD_MATRIX) }
    var showClearDtcDialog by remember { mutableStateOf(false) }
    var showClearDtcPinDialog by remember { mutableStateOf(false) }
    var armMode04StepOne by remember { mutableStateOf(false) }
    var pendingPinProtectedAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    var ownerName by remember(preferences.ownerVehicleName) { mutableStateOf(preferences.ownerVehicleName) }
    var ownerVin by remember(preferences.ownerVehicleVin) { mutableStateOf(preferences.ownerVehicleVin) }
    var ownerPlate by remember(preferences.ownerVehiclePlate) { mutableStateOf(preferences.ownerVehiclePlate) }
    var ownerOdo by remember(preferences.ownerVehicleOdometerKm) {
        mutableStateOf(if (preferences.ownerVehicleOdometerKm > 0) preferences.ownerVehicleOdometerKm.toString() else "")
    }
    var ownerNotes by remember(preferences.ownerVehicleNotes) { mutableStateOf(preferences.ownerVehicleNotes) }

    var showReminderDialog by remember { mutableStateOf(false) }
    var remTitle by remember { mutableStateOf("") }
    var remCategory by remember { mutableStateOf("Oil Change") }
    var remDueKm by remember { mutableStateOf("") }
    var remNotes by remember { mutableStateOf("") }

    val runPinGuarded: (String, () -> Unit) -> Unit = { desc, action ->
        if (isPinConfigured) pendingPinProtectedAction = desc to action else action()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshAudit()
    }

    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED
    val orderedCapabilities = VehicleFeature.entries.mapNotNull { capabilities[it] }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("capabilities_screen_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VEHICLE INTELLIGENCE",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "OBD-II diagnostics, vehicle profile, maintenance reminders & trip logs",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateTelemetry
                    )
                }
                IconButton(
                    onClick = onRefreshAudit,
                    modifier = Modifier.testTag("refresh_capabilities_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh capability audit")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IntelTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (activeTab == IntelTab.VEHICLE_PROFILE) {
            item {
                AutomotiveCard {
                    Text("OWNER VEHICLE PROFILE & NOTES", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Blank unless entered by you. Local-only ownership profile — never fabricated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateTelemetry
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("Vehicle Label / Trim (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ownerVin,
                        onValueChange = { ownerVin = it.uppercase().take(17) },
                        label = { Text("VIN (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ownerPlate,
                            onValueChange = { ownerPlate = it },
                            label = { Text("Plate / Wilaya") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ownerOdo,
                            onValueChange = { ownerOdo = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Odometer (km)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ownerNotes,
                        onValueChange = { ownerNotes = it },
                        label = { Text("Owner Notes (oil grade, warranty, tires...)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveOwnerMetadata(
                                ownerName,
                                ownerVin,
                                ownerPlate,
                                ownerOdo.toIntOrNull(),
                                ownerNotes
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("SAVE VEHICLE PROFILE", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        } else if (activeTab == IntelTab.REMINDERS) {
            item {
                AutomotiveCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MAINTENANCE REMINDERS (${maintenanceReminders.size})", style = MaterialTheme.typography.titleSmall)
                            Text("Track oil, 7DCT fluid, filters & tire rotation by km or completion.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                        }
                        Button(
                            onClick = { showReminderDialog = true },
                            modifier = Modifier.heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("NEW", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (maintenanceReminders.isEmpty()) {
                item {
                    AutomotiveCard {
                        Text("No maintenance reminders created yet. Tap NEW to schedule your first service alert.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                    }
                }
            } else {
                items(maintenanceReminders, key = { it.id }) { rem ->
                    AutomotiveCard {
                        val isCompleted = !rem.enabled
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rem.title} (${rem.category})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCompleted) colors.slateTelemetry else MaterialTheme.colorScheme.onSurface
                                )
                                val dueText = buildList {
                                    rem.dueOdometerKm?.let { add("Due @ $it km") }
                                    if (isCompleted) add("Completed") else add("Active")
                                }.joinToString(" • ")
                                Text(dueText, style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        onUpsertReminder(rem.id, rem.title, rem.category, rem.dueOdometerKm, rem.dueAtMs, "", !isCompleted)
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircleOutline,
                                        contentDescription = "Toggle completed",
                                        tint = if (isCompleted) StatusVerified else colors.slateTelemetry
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        runPinGuarded("Enter your Security PIN to delete reminder '${rem.title}'.") {
                                            onDeleteReminder(rem.id)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", tint = colors.slateTelemetry)
                                }
                            }
                        }
                    }
                }
            }
        } else if (activeTab == IntelTab.TRIPS) {
            item {
                AutomotiveCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TRIP RECORDER LOGS (${tripRecords.size})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (activeTripState.isRecording) {
                                    "Recording ${String.format(Locale.US, "%.2f", activeTripState.distanceKm)} km (${activeTripState.sourceDomain})"
                                } else {
                                    "Uses verified OBD-II or host GPS speed. Disabled in Demo Mode."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (activeTripState.isRecording) StatusVerified else colors.slateTelemetry
                            )
                        }
                        if (activeTripState.isRecording) {
                            Button(onClick = { onStopAndSaveTrip("Recorded Drive") }) {
                                Text("STOP & SAVE", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(onClick = onStartTrip) {
                                Text("START TRIP", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            if (tripRecords.isEmpty()) {
                item {
                    AutomotiveCard {
                        Text("No real trips saved yet. Start a trip in Cockpit 2.0 or above while driving with GPS/OBD-II.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                    }
                }
            } else {
                items(tripRecords, key = { it.id }) { trip ->
                    val dateStr = remember(trip.startTimeMs) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(trip.startTimeMs))
                    }
                    AutomotiveCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${trip.label} • $dateStr", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", trip.distanceKm)} km • Avg ${String.format(Locale.US, "%.1f", trip.avgSpeedKmh)} km/h • Max ${String.format(Locale.US, "%.0f", trip.maxSpeedKmh)} km/h • ${trip.sourceDomain}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.slateTelemetry
                                )
                            }
                            IconButton(
                                onClick = {
                                    runPinGuarded("Enter your Security PIN to delete trip '${trip.label}'.") {
                                        onDeleteTrip(trip.id)
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete trip", tint = colors.slateTelemetry)
                            }
                        }
                    }
                }
            }
        } else {

        // Operating Mode & Quarantined Demo Sandbox Control
        item {
            AutomotiveCard(
                borderColor = if (isDemo) StatusDemo else colors.borderHairline,
                containerColor = if (isDemo) StatusDemoContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        OperatingModePill(mode = operatingMode)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = operatingMode.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isDemo,
                        onCheckedChange = onToggleDemoMode,
                        modifier = Modifier.testTag("demo_mode_switch")
                    )
                }
            }
        }

        // BATTLE SCAN — Real Bluetooth ELM327 OBD-II Console (or Quarantined Demo Scan showcase)
        item {
            AutomotiveCard(
                borderColor = when {
                    obdScannerState.isConnected -> StatusVerified.copy(alpha = 0.6f)
                    isDemo -> StatusDemo.copy(alpha = 0.55f)
                    else -> colors.borderHairline
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BATTLE SCAN — ELM327 OBD-II", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = obdScannerState.lastStatusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (obdScannerState.isConnected) StatusVerified else colors.slateTelemetry
                        )
                    }
                    if (obdScannerState.isConnected) {
                        OutlinedButton(
                            onClick = onDisconnectObd,
                            modifier = Modifier.testTag("obd_disconnect_btn")
                        ) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = null)
                            Text("DISCONNECT", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                if (!deviceTelemetry.bluetoothPermissionGranted) {
                                    val btPerms = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                        arrayOf(
                                            android.Manifest.permission.BLUETOOTH_CONNECT,
                                            android.Manifest.permission.BLUETOOTH_SCAN
                                        )
                                    } else {
                                        arrayOf(android.Manifest.permission.BLUETOOTH)
                                    }
                                    permissionLauncher.launch(btPerms)
                                }
                                onRefreshObdDevices()
                            },
                            modifier = Modifier.testTag("obd_scan_paired_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.BluetoothSearching, contentDescription = null)
                            Text("SCAN BT", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (obdScannerState.isConnected || isDemo) {
                    Spacer(modifier = Modifier.height(10.dp))
                    DeviceMetricRow(
                        "Source",
                        if (obdScannerState.isConnected) {
                            "${obdScannerState.connectedDeviceName ?: "ELM327"} • ${obdScannerState.supportedPids.size} PIDs"
                        } else {
                            "DEMO SHOWCASE (Quarantined)"
                        }
                    )
                    obdScannerState.vin?.let { vin ->
                        DeviceMetricRow("Vehicle VIN (Mode 09)", vin)
                    }
                    DeviceMetricRow(
                        "RPM / Speed",
                        "${vehicleTelemetry?.engineRpm ?: "--"} rpm  •  ${vehicleTelemetry?.speedKmh?.roundToInt() ?: "--"} km/h"
                    )
                    DeviceMetricRow(
                        "Coolant / 12V Bus",
                        "${vehicleTelemetry?.coolantTempC ?: "--"} °C  •  ${vehicleTelemetry?.vehicleBatteryVolts ?: "--"} V"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val dtcText = if (obdScannerState.storedDtcs.isEmpty()) {
                        if (isDemo && !obdScannerState.isConnected) "Demo: P0171 (Sample Reference Only)" else "0 stored (Mode 03)"
                    } else {
                        obdScannerState.storedDtcs.joinToString(", ")
                    }
                    val pendingText = if (obdScannerState.pendingDtcs.isEmpty()) "0 pending (Mode 07)" else obdScannerState.pendingDtcs.joinToString(", ")
                    Text(
                        text = "DTCs: $dtcText | Pending: $pendingText",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (obdScannerState.storedDtcs.isNotEmpty() || obdScannerState.pendingDtcs.isNotEmpty()) StatusFault else SlateTelemetry
                    )
                    if (obdScannerState.isConnected) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReadObdDtcs,
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("READ MODE 03", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { onSaveScanSnapshot("PRO") },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("SAVE SCAN", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    armMode04StepOne = false
                                    showClearDtcDialog = true
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("obd_clear_dtc_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                                Text("CLEAR 04", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                } else if (obdScannerState.pairedDevices.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("PAIRED BLUETOOTH ADAPTERS", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                    Spacer(modifier = Modifier.height(6.dp))
                    obdScannerState.pairedDevices.take(5).forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.bodyMedium)
                                Text(dev.address, style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                            }
                            Button(
                                onClick = { onConnectObdDevice(dev.address) },
                                enabled = !obdScannerState.isConnecting,
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text("CONNECT", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if (diagnosticScans.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = SubtleDivider)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("VERIFIED SCAN HISTORY (${diagnosticScans.size})", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                    diagnosticScans.take(5).forEach { scan ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${scan.scanType} • ${scan.adapterName} (${scan.dtcsCsv.ifEmpty { "0 DTCs" }})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = scan.readinessSummary + (scan.linkedCareRecordId?.let { " • Linked Care #$it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateTelemetry
                                )
                                scan.aiExplanation?.takeIf { it.isNotBlank() }?.let { aiExp ->
                                    Text(
                                        text = "AI Insight: $aiExp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (scan.linkedCareRecordId == null) {
                                TextButton(onClick = { onLinkScanToCare(scan) }) {
                                    Text("LINK CARE", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(
                                onClick = {
                                    val firstCode = scan.dtcsCsv.split(",").map { it.trim() }.firstOrNull { it.isNotEmpty() }
                                    val expl = if (firstCode != null) {
                                        OfflineLocalCommandEngine.lookupDtc(firstCode)
                                            ?: "Code $firstCode captured (${scan.readinessSummary}). Inspect freeze-frame data before Mode 04 clear."
                                    } else {
                                        "Zero trouble codes recorded (${scan.readinessSummary}). Powertrain readiness check passed."
                                    }
                                    onSaveScanAiExplanation(scan.id, expl)
                                }
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Explain with AI", tint = MaterialTheme.colorScheme.primary)
                            }
                            TextButton(
                                onClick = {
                                    runPinGuarded("Enter your Security PIN to delete scan #${scan.id}.") {
                                        onDeleteScan(scan.id)
                                    }
                                }
                            ) {
                                Text("DEL", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Separated Host Device Telemetry & Hardware Discovery Section
        item {
            AutomotiveCard(borderColor = StatusDeviceInfo.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("HOST DEVICE TELEMETRY", style = MaterialTheme.typography.titleSmall)
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.REFRACTIVE_TILE,
                        shape = RoundedCornerShape(8.dp),
                        accentGlowColor = StatusDeviceInfo,
                        elevationOverride = 3.dp
                    ) {
                        Text(
                            text = "NOT VEHICLE DATA",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusDeviceInfo,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.device_telemetry_disclaimer),
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusDeviceInfo
                )
                Spacer(modifier = Modifier.height(10.dp))
                DeviceMetricRow("Host Hardware", "${deviceTelemetry.manufacturer} ${deviceTelemetry.deviceModel}")
                DeviceMetricRow("Environment", if (deviceTelemetry.isEmulatorLikely) "Android Emulator Detected" else "Physical Android Device")
                DeviceMetricRow("Android OS", "Android ${deviceTelemetry.androidVersion} (API ${deviceTelemetry.apiLevel})")
                DeviceMetricRow("Graphics API", deviceTelemetry.openGlEsVersion)
                DeviceMetricRow("Host RAM", "${deviceTelemetry.ramUsedMb} MB / ${deviceTelemetry.ramTotalMb} MB")
                DeviceMetricRow("Host Thermal", deviceTelemetry.thermalStatusLabel)
                DeviceMetricRow(
                    "Phone Battery",
                    deviceTelemetry.phoneBatteryPercent?.let { "$it%${if (deviceTelemetry.phoneCharging) " (Charging)" else ""}" } ?: "Unavailable"
                )
                DeviceMetricRow(
                    "Phone GPS Speed",
                    if (deviceTelemetry.locationPermissionGranted) {
                        deviceTelemetry.gpsSpeedKmh?.let { "$it km/h (Phone GPS)" } ?: "Waiting for fix"
                    } else {
                        "Permission not granted"
                    }
                )
                DeviceMetricRow(
                    "Phone Compass",
                    deviceTelemetry.compassHeadingDeg?.let { "${it.roundToInt()}° (Host Sensor)" } ?: "Sensor unavailable"
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("grant_location_perm_btn")
                    ) {
                        Text("GPS PERMISSION", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val btPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.BLUETOOTH_SCAN
                                )
                            } else {
                                arrayOf(Manifest.permission.BLUETOOTH)
                            }
                            permissionLauncher.launch(btPerms)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("grant_bt_perm_btn")
                    ) {
                        Text("BT OBD PERMISSION", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Independent 12-Feature Vehicle Capability Matrix
        item {
            Text(
                text = "VEHICLE CAPABILITY MATRIX (12 INDEPENDENT CHECKS)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        items(orderedCapabilities, key = { it.feature.id }) { cap ->
            AutomotiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cap.feature.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${cap.feature.category.label} • ${cap.feature.expectedInterface}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                    }
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    CapabilityStatusBadge(status = cap.status)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = cap.detailReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Safety: ${cap.feature.safetyNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTelemetry
                )
            }
        }

        // BATTLE MODULE REGISTRY Explorer
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "BATTLE MODULE REGISTRY (${moduleStates.size} MODULES)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Every module declares offline/cloud requirements and fault isolation fallbacks.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateTelemetry
            )
        }
        items(moduleStates, key = { it.descriptor.id }) { mod ->
            val badgeColor = when (mod.availability) {
                ModuleAvailability.ACTIVE -> StatusVerified
                ModuleAvailability.READY_DEMO -> StatusDemo
                ModuleAvailability.ISOLATED_FAULT -> StatusFault
                else -> StatusUnavailable
            }
            AutomotiveCard(
                borderColor = if (mod.availability == ModuleAvailability.ISOLATED_FAULT) StatusFault else HairlineBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mod.descriptor.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${mod.descriptor.category.label} • Offline: ${if (mod.descriptor.offlineCapable) "Yes" else "No"} • Cloud: ${if (mod.descriptor.cloudRequired) "Required" else "Optional"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                    }
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.REFRACTIVE_TILE,
                        shape = RoundedCornerShape(8.dp),
                        accentGlowColor = badgeColor,
                        elevationOverride = 3.dp
                    ) {
                        Text(
                            text = mod.availability.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(mod.statusDetail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "Fallback: ${mod.descriptor.fallbackBehavior}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTelemetry
                )
                if (mod.descriptor.id == "digital_garage_3d") {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (mod.faultMessage == null) {
                        OutlinedButton(
                            onClick = { onSimulateModuleFault("digital_garage_3d") },
                            modifier = Modifier.testTag("test_fault_isolation_btn")
                        ) {
                            Text("TEST FAULT ISOLATION", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Button(
                            onClick = { onRecoverModuleFault("digital_garage_3d") },
                            modifier = Modifier.testTag("recover_fault_isolation_btn")
                        ) {
                            Text("RECOVER MODULE", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        }
    }

    if (showClearDtcDialog) {
        AlertDialog(
            onDismissRequest = { showClearDtcDialog = false },
            title = { Text("Confirm Mode 04 DTC Clear") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Clearing OBD-II trouble codes resets readiness monitors and diagnostic freeze frames. Verify the vehicle is safely parked before proceeding.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = armMode04StepOne,
                            onCheckedChange = { armMode04StepOne = it }
                        )
                        Text(
                            text = "Step 1: Vehicle is parked and issue has been inspected.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDtcDialog = false
                        if (isPinConfigured) {
                            showClearDtcPinDialog = true
                        } else {
                            onClearObdDtcs(armMode04StepOne, true)
                        }
                    },
                    enabled = armMode04StepOne
                ) {
                    Text("STEP 2: CLEAR DTCs")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDtcDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }

    if (showClearDtcPinDialog) {
        SecurityPinDialog(
            mode = SecurityPinDialogMode.VERIFY,
            actionDescription = "Enter your Security PIN to authorize OBD-II Mode 04 DTC reset.",
            onVerifyPin = onVerifySecurityPin,
            onVerified = { onClearObdDtcs(armMode04StepOne, true) },
            onDismiss = { showClearDtcPinDialog = false }
        )
    }

    pendingPinProtectedAction?.let { (desc, action) ->
        SecurityPinDialog(
            mode = SecurityPinDialogMode.VERIFY,
            actionDescription = desc,
            onVerifyPin = onVerifySecurityPin,
            onVerified = action,
            onDismiss = { pendingPinProtectedAction = null }
        )
    }

    if (showReminderDialog) {
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            containerColor = colors.graphite,
            title = { Text("New Maintenance Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = remTitle, onValueChange = { remTitle = it }, label = { Text("Title (e.g. 10,000km Oil & Filter)") }, singleLine = true)
                    OutlinedTextField(value = remCategory, onValueChange = { remCategory = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = remDueKm, onValueChange = { remDueKm = it.filter { c -> c.isDigit() } }, label = { Text("Due Odometer (km, optional)") }, singleLine = true)
                    OutlinedTextField(value = remNotes, onValueChange = { remNotes = it }, label = { Text("Notes (optional)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertReminder(0L, remTitle, remCategory, remDueKm.toIntOrNull(), null, remNotes, false)
                        remTitle = ""
                        remDueKm = ""
                        remNotes = ""
                        showReminderDialog = false
                    },
                    enabled = remTitle.isNotBlank()
                ) { Text("SAVE REMINDER") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun DeviceMetricRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = SlateTelemetry)
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        HorizontalDivider(color = SubtleDivider)
    }
}
