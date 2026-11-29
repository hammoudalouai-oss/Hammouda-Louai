package com.hammoudalouai.coolraybattle.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicle_profiles")
data class VehicleProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accentPresetId: String,
    val environmentPreset: String,
    val wallpaperAccentHex: Long = 0xFFC8102EL,
    val layoutPreset: String = "CINEMATIC_STAGE",
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Verified local ownership & maintenance log foundation (BATTLE CARE).
 * Strictly isolated from Demo Mode — simulated data is rejected at the repository boundary.
 */
@Entity(tableName = "verified_maintenance_records")
data class VerifiedMaintenanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val title: String,
    val odometerKm: Int? = null,
    val brand: String? = null,
    val specification: String? = null,
    val costDzd: Int? = null,
    val notes: String = "",
    val receiptPhotoUri: String? = null,
    val inputOrigin: String = "MANUAL",
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Verified OBD-II / Vehicle diagnostic scan snapshot persisted in Room (BATTLE SCAN).
 * Strictly rejects Demo Mode snapshots so simulated DTCs never enter verified history.
 */
@Entity(tableName = "diagnostic_scans")
data class DiagnosticScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scanType: String,
    val adapterName: String,
    val vin: String? = null,
    val supportedPidCount: Int = 0,
    val dtcsCsv: String = "",
    val freezeFrameSummary: String = "",
    val readinessSummary: String = "",
    val rpm: Int? = null,
    val coolantTempC: Int? = null,
    val batteryVolts: Float? = null,
    val linkedCareRecordId: Long? = null,
    val aiExplanation: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * User-defined or preset BATTLE AUTOMATIONS rule (Simple / Custom / Advanced).
 */
@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tier: String,
    val triggerType: String,
    val conditionExpr: String,
    val actionType: String,
    val actionPayload: String,
    val cooldownSec: Int = 30,
    val priority: Int = 50,
    val requiresConfirmation: Boolean = false,
    val enabled: Boolean = true,
    val lastExecutedMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Execution and loop-prevention audit log for BATTLE AUTOMATIONS.
 */
@Entity(tableName = "automation_logs")
data class AutomationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ruleId: String,
    val ruleName: String,
    val status: String,
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Real recorded driving trip session (GPS or Verified OBD-II only; never stores simulated Demo trips).
 */
@Entity(tableName = "trip_records")
data class TripRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val sourceDomain: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val distanceKm: Float,
    val avgSpeedKmh: Float,
    val maxSpeedKmh: Float,
    val notes: String = ""
)

/**
 * Local ownership maintenance reminder (by odometer km threshold and/or due timestamp).
 */
@Entity(tableName = "maintenance_reminders")
data class MaintenanceReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String,
    val dueOdometerKm: Int? = null,
    val dueAtMs: Long? = null,
    val enabled: Boolean = true,
    val lastNotifiedMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)
