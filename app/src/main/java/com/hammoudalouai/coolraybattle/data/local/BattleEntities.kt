package com.hammoudalouai.coolraybattle.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicle_profiles")
data class VehicleProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accentPresetId: String,
    val environmentPreset: String,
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
    val inputOrigin: String = "MANUAL",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)
