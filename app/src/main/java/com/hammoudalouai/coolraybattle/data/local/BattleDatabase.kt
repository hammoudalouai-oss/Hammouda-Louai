package com.hammoudalouai.coolraybattle.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hammoudalouai.coolraybattle.core.branding.CreatorBranding
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM vehicle_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<VehicleProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(profiles: List<VehicleProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: VehicleProfileEntity)

    @Query("SELECT COUNT(*) FROM vehicle_profiles")
    suspend fun count(): Int
}

@Dao
interface VerifiedMaintenanceDao {
    @Query("SELECT * FROM verified_maintenance_records ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<VerifiedMaintenanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: VerifiedMaintenanceEntity): Long

    @Query("DELETE FROM verified_maintenance_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestampMs DESC LIMIT 50")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
}

@Database(
    entities = [
        VehicleProfileEntity::class,
        VerifiedMaintenanceEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BattleDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun verifiedMaintenanceDao(): VerifiedMaintenanceDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: BattleDatabase? = null

        fun getInstance(context: Context): BattleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BattleDatabase::class.java,
                    "coolray_battle_data.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

/**
 * Local-first BATTLE DATA repository.
 * Enforces strict Demo Mode quarantine: simulated events can NEVER be persisted into verified tables.
 */
class BattleLocalRepository(private val database: BattleDatabase) {

    val profiles: Flow<List<VehicleProfileEntity>> = database.profileDao().observeProfiles()
    val verifiedMaintenance: Flow<List<VerifiedMaintenanceEntity>> =
        database.verifiedMaintenanceDao().observeAll()
    val recentAuditLogs: Flow<List<AuditLogEntity>> = database.auditLogDao().observeRecent()

    suspend fun ensureDefaultProfilesSeeded() {
        if (database.profileDao().count() == 0) {
            database.profileDao().upsertAll(
                listOf(
                    VehicleProfileEntity("BATTLE", "BATTLE", "BATTLE", "PURE_STUDIO"),
                    VehicleProfileEntity("ORIGINAL", "ORIGINAL", "ORIGINAL", "PURE_STUDIO"),
                    VehicleProfileEntity("PURE", "PURE", "PURE", "OUTDOOR"),
                    VehicleProfileEntity("NIGHT", "NIGHT", "NIGHT", "NIGHT_GARAGE")
                )
            )
        }
    }

    /**
     * Persists a verified ownership/maintenance record.
     * Rejects writes if [fromDemoMode] is true so simulated Demo Mode never contaminates real history.
     */
    suspend fun addVerifiedMaintenanceRecord(
        category: String,
        title: String,
        odometerKm: Int?,
        brand: String?,
        specification: String?,
        costDzd: Int?,
        notes: String,
        fromDemoMode: Boolean = false
    ): Result<Long> {
        if (fromDemoMode) {
            return Result.failure(
                IllegalStateException("Quarantine violation blocked: Demo Mode data cannot be written to verified maintenance records.")
            )
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Record title cannot be empty."))
        }
        val id = database.verifiedMaintenanceDao().insert(
            VerifiedMaintenanceEntity(
                category = category.trim().ifEmpty { "General" },
                title = cleanTitle,
                odometerKm = odometerKm,
                brand = brand?.trim()?.takeIf { it.isNotEmpty() },
                specification = specification?.trim()?.takeIf { it.isNotEmpty() },
                costDzd = costDzd,
                notes = notes.trim()
            )
        )
        logAudit("BATTLE_CARE", "Saved verified record #$id: $cleanTitle")
        return Result.success(id)
    }

    suspend fun deleteVerifiedMaintenanceRecord(id: Long) {
        database.verifiedMaintenanceDao().deleteById(id)
        logAudit("BATTLE_CARE", "Deleted verified record #$id")
    }

    suspend fun logAudit(category: String, message: String) {
        database.auditLogDao().insert(
            AuditLogEntity(category = category, message = message)
        )
    }

    /**
     * Exports local visual configuration and verified records with mandatory official creator credit.
     */
    fun buildExportConfigurationJson(
        activeProfileId: String,
        renderMode: String,
        lodTier: String,
        records: List<VerifiedMaintenanceEntity>
    ): String = formatExportJson(activeProfileId, renderMode, lodTier, records)

    companion object {
        private val moshi = Moshi.Builder().build()
        private val mapAdapter = moshi.adapter<Map<String, Any>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        ).indent("  ")

        fun formatExportJson(
            activeProfileId: String,
            renderMode: String,
            lodTier: String,
            records: List<VerifiedMaintenanceEntity>
        ): String {
            val payload = linkedMapOf<String, Any>(
                "product" to CreatorBranding.PRODUCT_NAME,
                "applicationId" to CreatorBranding.APPLICATION_ID,
                "creator" to CreatorBranding.CREATOR_IDENTITY,
                "attribution" to CreatorBranding.ATTRIBUTION_LINE,
                "credit" to CreatorBranding.EXPORT_CREDIT,
                "exportedAtMs" to System.currentTimeMillis(),
                "targetVehicle" to "2026 Geely Coolray Battle (Algeria)",
                "visualConfiguration" to linkedMapOf(
                    "activeProfileId" to activeProfileId,
                    "renderMode" to renderMode,
                    "lodTier" to lodTier
                ),
                "verifiedOwnershipRecords" to records.map { rec ->
                    buildMap<String, Any> {
                        put("id", rec.id)
                        put("category", rec.category)
                        put("title", rec.title)
                        rec.odometerKm?.let { put("odometerKm", it) }
                        rec.brand?.let { put("brand", it) }
                        rec.specification?.let { put("specification", it) }
                        rec.costDzd?.let { put("costDzd", it) }
                        put("notes", rec.notes)
                        put("inputOrigin", rec.inputOrigin)
                        put("createdAtMs", rec.createdAtMs)
                    }
                }
            )
            return mapAdapter.toJson(payload)
        }
    }
}
