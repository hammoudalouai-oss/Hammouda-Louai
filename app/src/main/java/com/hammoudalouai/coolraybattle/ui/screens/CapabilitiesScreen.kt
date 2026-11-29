package com.hammoudalouai.coolraybattle.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.registry.BattleModuleState
import com.hammoudalouai.coolraybattle.core.registry.ModuleAvailability
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.CapabilityStatusBadge
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemoContainer
import com.hammoudalouai.coolraybattle.ui.theme.StatusDeviceInfo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDeviceInfoContainer
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusUnavailable
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.SubtleDivider
import kotlin.math.roundToInt

@Composable
fun CapabilitiesScreen(
    operatingMode: OperatingMode,
    deviceTelemetry: DeviceTelemetrySnapshot,
    capabilities: Map<VehicleFeature, FeatureCapability>,
    moduleStates: List<BattleModuleState>,
    onToggleDemoMode: (Boolean) -> Unit,
    onRefreshAudit: () -> Unit,
    onSimulateModuleFault: (String) -> Unit,
    onRecoverModuleFault: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                        text = "CAPABILITY CENTER",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Independent detection • Device vs Vehicle isolation",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry
                    )
                }
                IconButton(
                    onClick = onRefreshAudit,
                    modifier = Modifier.testTag("refresh_capabilities_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh capability audit")
                }
            }
        }

        // Operating Mode & Quarantined Demo Sandbox Control
        item {
            AutomotiveCard(
                borderColor = if (isDemo) StatusDemo else HairlineBorder,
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
