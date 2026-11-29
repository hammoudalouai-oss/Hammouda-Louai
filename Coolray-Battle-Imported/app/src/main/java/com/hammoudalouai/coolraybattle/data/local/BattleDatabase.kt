package com.hammoudalouai.coolraybattle.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

    @Query("DELETE FROM vehicle_profiles WHERE id = :id")
    suspend fun deleteById(id: String)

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
interface DiagnosticScanDao {
    @Query("SELECT * FROM diagnostic_scans ORDER BY createdAtMs DESC LIMIT 60")
    fun observeAll(): Flow<List<DiagnosticScanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scan: DiagnosticScanEntity): Long

    @Query("UPDATE diagnostic_scans SET linkedCareRecordId = :careRecordId WHERE id = :scanId")
    suspend fun linkToCareRecord(scanId: Long, careRecordId: Long)

    @Query("UPDATE diagnostic_scans SET aiExplanation = :explanation WHERE id = :scanId")
    suspend fun updateAiExplanation(scanId: Long, explanation: String)

    @Query("DELETE FROM diagnostic_scans WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AutomationRuleDao {
    @Query("SELECT * FROM automation_rules ORDER BY priority DESC, createdAtMs ASC")
    fun observeAll(): Flow<List<AutomationRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<AutomationRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AutomationRuleEntity)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM automation_rules")
    suspend fun count(): Int
}

@Dao
interface AutomationLogDao {
    @Query("SELECT * FROM automation_logs ORDER BY timestampMs DESC LIMIT 50")
    fun observeRecent(): Flow<List<AutomationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AutomationLogEntity)

    @Query("DELETE FROM automation_logs")
    suspend fun clearAll()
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

@Dao
interface TripRecordDao {
    @Query("SELECT * FROM trip_records ORDER BY endTimeMs DESC LIMIT 100")
    fun observeAll(): Flow<List<TripRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: TripRecordEntity): Long

    @Query("DELETE FROM trip_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MaintenanceReminderDao {
    @Query("SELECT * FROM maintenance_reminders ORDER BY enabled DESC, createdAtMs DESC")
    fun observeAll(): Flow<List<MaintenanceReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: MaintenanceReminderEntity): Long

    @Query("DELETE FROM maintenance_reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        VehicleProfileEntity::class,
        VerifiedMaintenanceEntity::class,
        DiagnosticScanEntity::class,
        AutomationRuleEntity::class,
        AutomationLogEntity::class,
        AuditLogEntity::class,
        TripRecordEntity::class,
        MaintenanceReminderEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class BattleDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun verifiedMaintenanceDao(): VerifiedMaintenanceDao
    abstract fun diagnosticScanDao(): DiagnosticScanDao
    abstract fun automationRuleDao(): AutomationRuleDao
    abstract fun automationLogDao(): AutomationLogDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun tripRecordDao(): TripRecordDao
    abstract fun maintenanceReminderDao(): MaintenanceReminderDao

    companion object {
        @Volatile
        private var INSTANCE: BattleDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE verified_maintenance_records ADD COLUMN receiptPhotoUri TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicle_profiles ADD COLUMN wallpaperAccentHex INTEGER NOT NULL DEFAULT 4240970286")
                db.execSQL("ALTER TABLE vehicle_profiles ADD COLUMN layoutPreset TEXT NOT NULL DEFAULT 'CINEMATIC_STAGE'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diagnostic_scans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        scanType TEXT NOT NULL,
                        adapterName TEXT NOT NULL,
                        vin TEXT,
                        supportedPidCount INTEGER NOT NULL,
                        dtcsCsv TEXT NOT NULL,
                        freezeFrameSummary TEXT NOT NULL,
                        readinessSummary TEXT NOT NULL,
                        rpm INTEGER,
                        coolantTempC INTEGER,
                        batteryVolts REAL,
                        linkedCareRecordId INTEGER,
                        aiExplanation TEXT,
                        createdAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS automation_rules (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        tier TEXT NOT NULL,
                        triggerType TEXT NOT NULL,
                        conditionExpr TEXT NOT NULL,
                        actionType TEXT NOT NULL,
                        actionPayload TEXT NOT NULL,
                        cooldownSec INTEGER NOT NULL,
                        priority INTEGER NOT NULL,
                        requiresConfirmation INTEGER NOT NULL,
                        enabled INTEGER NOT NULL,
                        lastExecutedMs INTEGER NOT NULL,
                        createdAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS automation_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ruleId TEXT NOT NULL,
                        ruleName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        detail TEXT NOT NULL,
                        timestampMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trip_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        label TEXT NOT NULL,
                        sourceDomain TEXT NOT NULL,
                        startTimeMs INTEGER NOT NULL,
                        endTimeMs INTEGER NOT NULL,
                        distanceKm REAL NOT NULL,
                        avgSpeedKmh REAL NOT NULL,
                        maxSpeedKmh REAL NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS maintenance_reminders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        dueOdometerKm INTEGER,
                        dueAtMs INTEGER,
                        enabled INTEGER NOT NULL,
                        lastNotifiedMs INTEGER NOT NULL,
                        createdAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): BattleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BattleDatabase::class.java,
                    "coolray_battle_data.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build().also { INSTANCE = it }
            }
        }
    }
}

data class CareCostAnalytics(
    val totalDzd: Long,
    val recordCount: Int,
    val topCategory: String?,
    val categoryTotalsDzd: Map<String, Long>
)

/**
 * Local-first BATTLE DATA repository.
 * Enforces strict Demo Mode quarantine: simulated events can NEVER be persisted into verified tables.
 */
class BattleLocalRepository(private val database: BattleDatabase) {

    val profiles: Flow<List<VehicleProfileEntity>> = database.profileDao().observeProfiles()
    val verifiedMaintenance: Flow<List<VerifiedMaintenanceEntity>> =
        database.verifiedMaintenanceDao().observeAll()
    val diagnosticScans: Flow<List<DiagnosticScanEntity>> = database.diagnosticScanDao().observeAll()
    val automationRules: Flow<List<AutomationRuleEntity>> = database.automationRuleDao().observeAll()
    val automationLogs: Flow<List<AutomationLogEntity>> = database.automationLogDao().observeRecent()
    val recentAuditLogs: Flow<List<AuditLogEntity>> = database.auditLogDao().observeRecent()
    val tripRecords: Flow<List<TripRecordEntity>> = database.tripRecordDao().observeAll()
    val maintenanceReminders: Flow<List<MaintenanceReminderEntity>> = database.maintenanceReminderDao().observeAll()

    suspend fun ensureDefaultProfilesSeeded() {
        if (database.profileDao().count() == 0) {
            database.profileDao().upsertAll(
                listOf(
                    VehicleProfileEntity("BATTLE", "BATTLE", "BATTLE", "PURE_STUDIO", 0xFFC8102EL),
                    VehicleProfileEntity("ORIGINAL", "ORIGINAL", "ORIGINAL", "PURE_STUDIO", 0xFFE6E9EFL),
                    VehicleProfileEntity("PURE", "PURE", "PURE", "OUTDOOR", 0xFF38BDF8L),
                    VehicleProfileEntity("NIGHT", "NIGHT", "NIGHT", "NIGHT_GARAGE", 0xFF818CF8L)
                )
            )
        }
    }

    suspend fun upsertCustomProfile(profile: VehicleProfileEntity) {
        database.profileDao().upsert(profile.copy(updatedAtMs = System.currentTimeMillis()))
        logAudit("DESIGN_STUDIO", "Saved profile ${profile.name} (${profile.id})")
    }

    suspend fun deleteCustomProfile(id: String): Boolean {
        if (id in setOf("BATTLE", "ORIGINAL", "PURE", "NIGHT")) return false
        database.profileDao().deleteById(id)
        logAudit("DESIGN_STUDIO", "Deleted custom profile $id")
        return true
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
        receiptPhotoUri: String? = null,
        inputOrigin: String = "MANUAL",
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
                notes = notes.trim(),
                receiptPhotoUri = receiptPhotoUri?.trim()?.takeIf { it.isNotEmpty() },
                inputOrigin = inputOrigin
            )
        )
        logAudit("BATTLE_CARE", "Saved verified record #$id: $cleanTitle")
        return Result.success(id)
    }

    suspend fun saveDiagnosticScan(
        scan: DiagnosticScanEntity,
        fromDemoMode: Boolean = false
    ): Result<Long> {
        if (fromDemoMode) {
            return Result.failure(
                IllegalStateException("Quarantine violation blocked: Demo Mode scans cannot enter verified history.")
            )
        }
        val id = database.diagnosticScanDao().insert(scan)
        logAudit("BATTLE_SCAN", "Saved ${scan.scanType} scan #$id (${scan.supportedPidCount} PIDs)")
        return Result.success(id)
    }

    suspend fun linkScanToCareRecord(scanId: Long, careRecordId: Long) {
        database.diagnosticScanDao().linkToCareRecord(scanId, careRecordId)
        logAudit("BATTLE_SCAN", "Linked scan #$scanId to BATTLE CARE record #$careRecordId")
    }

    suspend fun deleteDiagnosticScan(scanId: Long) {
        database.diagnosticScanDao().deleteById(scanId)
        logAudit("BATTLE_SCAN", "Deleted scan snapshot #$scanId")
    }

    suspend fun updateScanAiExplanation(scanId: Long, explanation: String) {
        database.diagnosticScanDao().updateAiExplanation(scanId, explanation)
        logAudit("BATTLE_SCAN", "Saved Battle AI analysis for scan #$scanId")
    }

    suspend fun clearAutomationLogs() {
        database.automationLogDao().clearAll()
        logAudit("BATTLE_AUTOMATIONS", "Cleared automation execution logs")
    }

    suspend fun addVerifiedTripRecord(trip: TripRecordEntity, fromDemoMode: Boolean = false): Result<Long> {
        if (fromDemoMode) {
            return Result.failure(IllegalStateException("Quarantine violation blocked: Demo trips cannot enter verified trip history."))
        }
        val id = database.tripRecordDao().insert(trip.copy(id = 0L))
        logAudit("TRIPS", "Saved trip #${id}: ${trip.label} (${"%.1f".format(java.util.Locale.US, trip.distanceKm)} km)")
        return Result.success(id)
    }

    suspend fun deleteTripRecord(id: Long) {
        database.tripRecordDao().deleteById(id)
        logAudit("TRIPS", "Deleted trip #$id")
    }

    suspend fun upsertMaintenanceReminder(reminder: MaintenanceReminderEntity): Long {
        val id = database.maintenanceReminderDao().upsert(reminder)
        logAudit("REMINDERS", "Saved maintenance reminder: ${reminder.title}")
        return id
    }

    suspend fun deleteMaintenanceReminder(id: Long) {
        database.maintenanceReminderDao().deleteById(id)
        logAudit("REMINDERS", "Deleted maintenance reminder #$id")
    }

    suspend fun ensureDefaultAutomationsSeeded(defaultRules: List<AutomationRuleEntity>) {
        if (database.automationRuleDao().count() == 0 && defaultRules.isNotEmpty()) {
            database.automationRuleDao().upsertAll(defaultRules)
        }
    }

    suspend fun upsertAutomationRule(rule: AutomationRuleEntity) {
        database.automationRuleDao().upsert(rule)
        logAudit("BATTLE_AUTOMATIONS", "Saved automation rule: ${rule.name}")
    }

    suspend fun deleteAutomationRule(ruleId: String) {
        database.automationRuleDao().deleteById(ruleId)
        logAudit("BATTLE_AUTOMATIONS", "Deleted automation rule: $ruleId")
    }

    suspend fun recordAutomationExecution(
        rule: AutomationRuleEntity,
        status: String,
        detail: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (status == "EXECUTED") {
            database.automationRuleDao().upsert(rule.copy(lastExecutedMs = nowMs))
        }
        database.automationLogDao().insert(
            AutomationLogEntity(
                ruleId = rule.id,
                ruleName = rule.name,
                status = status,
                detail = detail,
                timestampMs = nowMs
            )
        )
    }

    suspend fun importBackupJson(
        rawJson: String,
        fromDemoMode: Boolean = false
    ): Result<Int> {
        if (fromDemoMode) {
            return Result.failure(
                IllegalStateException("Quarantine violation blocked: Demo Mode cannot import into verified records.")
            )
        }
        val parsed = parseBackupRecordsJson(rawJson)
            ?: return Result.failure(IllegalArgumentException("Invalid or empty COOLRAY BATTLE JSON backup."))
        var inserted = 0
        for (item in parsed) {
            database.verifiedMaintenanceDao().insert(item.copy(id = 0L, inputOrigin = "JSON_IMPORT"))
            inserted++
        }
        logAudit("BATTLE_CARE", "Imported $inserted verified ownership record(s) from JSON backup.")
        return Result.success(inserted)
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

    suspend fun importBackupV2Json(
        rawJson: String,
        categoryOverride: String? = null
    ): Result<String> {
        val parsed = parseBackupV2Json(rawJson)
            ?: return Result.failure(IllegalArgumentException("Invalid or empty COOLRAY BATTLE JSON backup."))
        var recordsAdded = 0
        parsed.records.forEach { rec ->
            database.verifiedMaintenanceDao().insert(
                rec.copy(category = categoryOverride ?: rec.category)
            )
            recordsAdded++
        }
        var remindersAdded = 0
        parsed.reminders.forEach { rem ->
            database.maintenanceReminderDao().upsert(rem.copy(id = 0L))
            remindersAdded++
        }
        var tripsAdded = 0
        parsed.trips.forEach { trip ->
            database.tripRecordDao().insert(trip.copy(id = 0L))
            tripsAdded++
        }
        var rulesUpserted = 0
        if (parsed.rules.isNotEmpty()) {
            database.automationRuleDao().upsertAll(parsed.rules)
            rulesUpserted = parsed.rules.size
        }
        val summary = "Imported $recordsAdded care logs, $remindersAdded reminders, $tripsAdded trips, $rulesUpserted automation rules (non-destructive)."
        logAudit("BACKUP", summary)
        return Result.success(summary)
    }

    data class BackupV2Bundle(
        val backupVersion: Int = 2,
        val records: List<VerifiedMaintenanceEntity> = emptyList(),
        val reminders: List<MaintenanceReminderEntity> = emptyList(),
        val trips: List<TripRecordEntity> = emptyList(),
        val rules: List<AutomationRuleEntity> = emptyList()
    )

    companion object {
        private val moshi = Moshi.Builder().build()
        private val mapAdapter = moshi.adapter<Map<String, Any>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        ).indent("  ")

        fun formatExportJson(
            activeProfileId: String,
            renderMode: String,
            lodTier: String,
            records: List<VerifiedMaintenanceEntity>,
            reminders: List<MaintenanceReminderEntity> = emptyList(),
            trips: List<TripRecordEntity> = emptyList(),
            rules: List<AutomationRuleEntity> = emptyList(),
            visualExtras: Map<String, String> = emptyMap()
        ): String {
            val visualMap = linkedMapOf<String, Any>(
                "activeProfileId" to activeProfileId,
                "renderMode" to renderMode,
                "lodTier" to lodTier
            ).apply {
                visualExtras.forEach { (k, v) -> put(k, v) }
            }
            val payload = linkedMapOf<String, Any>(
                "backupVersion" to 2,
                "product" to CreatorBranding.PRODUCT_NAME,
                "applicationId" to CreatorBranding.APPLICATION_ID,
                "creator" to CreatorBranding.CREATOR_IDENTITY,
                "attribution" to CreatorBranding.ATTRIBUTION_LINE,
                "credit" to CreatorBranding.EXPORT_CREDIT,
                "exportedAtMs" to System.currentTimeMillis(),
                "targetVehicle" to "2026 Geely Coolray Battle (Algeria)",
                "visualConfiguration" to visualMap,
                "verifiedOwnershipRecords" to records.map { rec ->
                    buildMap<String, Any> {
                        put("id", rec.id)
                        put("category", rec.category)
                        put("title", rec.title)
                        rec.odometerKm?.let { put("odometerKm", it) }
                        rec.brand?.let { put("brand", it) }
                        rec.specification?.let { put("specification", it) }
                        rec.costDzd?.let { put("costDzd", it) }
                        rec.receiptPhotoUri?.let { put("receiptPhotoUri", it) }
                        put("notes", rec.notes)
                        put("inputOrigin", rec.inputOrigin)
                        put("createdAtMs", rec.createdAtMs)
                    }
                },
                "maintenanceReminders" to reminders.map { rem ->
                    buildMap<String, Any> {
                        put("title", rem.title)
                        put("category", rem.category)
                        rem.dueOdometerKm?.let { put("dueOdometerKm", it) }
                        rem.dueAtMs?.let { put("dueAtMs", it) }
                        put("enabled", rem.enabled)
                        put("createdAtMs", rem.createdAtMs)
                    }
                },
                "tripRecords" to trips.map { tr ->
                    buildMap<String, Any> {
                        put("label", tr.label)
                        put("startTimeMs", tr.startTimeMs)
                        put("endTimeMs", tr.endTimeMs)
                        put("distanceKm", tr.distanceKm)
                        put("maxSpeedKmh", tr.maxSpeedKmh)
                        put("avgSpeedKmh", tr.avgSpeedKmh)
                        put("sourceDomain", tr.sourceDomain)
                        put("notes", tr.notes)
                    }
                },
                "automationRules" to rules.map { ru ->
                    buildMap<String, Any> {
                        put("id", ru.id)
                        put("name", ru.name)
                        put("tier", ru.tier)
                        put("triggerType", ru.triggerType)
                        put("conditionExpr", ru.conditionExpr)
                        put("actionType", ru.actionType)
                        put("actionPayload", ru.actionPayload)
                        put("enabled", ru.enabled)
                        put("cooldownSec", ru.cooldownSec)
                        put("priority", ru.priority)
                        put("requiresConfirmation", ru.requiresConfirmation)
                    }
                }
            )
            return mapAdapter.toJson(payload)
        }

        fun computeCareAnalytics(records: List<VerifiedMaintenanceEntity>): CareCostAnalytics {
            val byCategory = linkedMapOf<String, Long>()
            var total = 0L
            for (rec in records) {
                val cost = (rec.costDzd ?: 0).coerceAtLeast(0).toLong()
                total += cost
                byCategory[rec.category] = (byCategory[rec.category] ?: 0L) + cost
            }
            val topCat = byCategory.maxByOrNull { it.value }?.takeIf { it.value > 0L }?.key
            return CareCostAnalytics(
                totalDzd = total,
                recordCount = records.size,
                topCategory = topCat,
                categoryTotalsDzd = byCategory
            )
        }

        fun parseBackupV2Json(rawJson: String): BackupV2Bundle? {
            return runCatching {
                val root = moshi.adapter<Map<String, Any>>(
                    Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                ).fromJson(rawJson) ?: return null

                @Suppress("UNCHECKED_CAST")
                val rawRecords = (root["verifiedOwnershipRecords"] as? List<Map<String, Any>>).orEmpty()
                val records = rawRecords.mapNotNull { m ->
                    val title = (m["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    VerifiedMaintenanceEntity(
                        category = (m["category"] as? String)?.trim()?.ifEmpty { "General" } ?: "General",
                        title = title,
                        odometerKm = (m["odometerKm"] as? Number)?.toInt(),
                        brand = (m["brand"] as? String)?.trim()?.takeIf { it.isNotEmpty() },
                        specification = (m["specification"] as? String)?.trim()?.takeIf { it.isNotEmpty() },
                        costDzd = (m["costDzd"] as? Number)?.toInt(),
                        notes = (m["notes"] as? String)?.trim().orEmpty(),
                        receiptPhotoUri = (m["receiptPhotoUri"] as? String)?.trim()?.takeIf { it.isNotEmpty() },
                        inputOrigin = "JSON_IMPORT",
                        createdAtMs = (m["createdAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )
                }

                @Suppress("UNCHECKED_CAST")
                val rawReminders = (root["maintenanceReminders"] as? List<Map<String, Any>>).orEmpty()
                val reminders = rawReminders.mapNotNull { m ->
                    val title = (m["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    MaintenanceReminderEntity(
                        title = title,
                        category = (m["category"] as? String)?.trim()?.ifEmpty { "Service" } ?: "Service",
                        dueOdometerKm = (m["dueOdometerKm"] as? Number)?.toInt(),
                        dueAtMs = (m["dueAtMs"] as? Number)?.toLong() ?: (m["dueDateMs"] as? Number)?.toLong(),
                        enabled = (m["enabled"] as? Boolean) ?: !((m["completed"] as? Boolean) ?: false),
                        createdAtMs = (m["createdAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )
                }

                @Suppress("UNCHECKED_CAST")
                val rawTrips = (root["tripRecords"] as? List<Map<String, Any>>).orEmpty()
                val trips = rawTrips.mapNotNull { m ->
                    val label = (m["label"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val startMs = (m["startTimeMs"] as? Number)?.toLong() ?: return@mapNotNull null
                    TripRecordEntity(
                        label = label,
                        startTimeMs = startMs,
                        endTimeMs = (m["endTimeMs"] as? Number)?.toLong() ?: startMs,
                        distanceKm = (m["distanceKm"] as? Number)?.toFloat() ?: 0f,
                        maxSpeedKmh = (m["maxSpeedKmh"] as? Number)?.toFloat() ?: 0f,
                        avgSpeedKmh = (m["avgSpeedKmh"] as? Number)?.toFloat() ?: 0f,
                        sourceDomain = (m["sourceDomain"] as? String)?.trim()?.ifEmpty { "HOST_GPS" } ?: "HOST_GPS",
                        notes = (m["notes"] as? String)?.trim().orEmpty()
                    )
                }

                @Suppress("UNCHECKED_CAST")
                val rawRules = (root["automationRules"] as? List<Map<String, Any>>).orEmpty()
                val rules = rawRules.mapNotNull { m ->
                    val id = (m["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val name = (m["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    AutomationRuleEntity(
                        id = id,
                        name = name,
                        tier = (m["tier"] as? String)?.trim()?.ifEmpty { "CUSTOM" } ?: "CUSTOM",
                        triggerType = (m["triggerType"] as? String)?.trim()?.ifEmpty { "MANUAL" } ?: "MANUAL",
                        conditionExpr = (m["conditionExpr"] as? String)?.trim()?.ifEmpty { "NONE" } ?: "NONE",
                        actionType = (m["actionType"] as? String)?.trim()?.ifEmpty { "SHOW_ALERT" } ?: "SHOW_ALERT",
                        actionPayload = (m["actionPayload"] as? String)?.trim().orEmpty(),
                        enabled = (m["enabled"] as? Boolean) ?: true,
                        cooldownSec = (m["cooldownSec"] as? Number)?.toInt() ?: 30,
                        priority = (m["priority"] as? Number)?.toInt() ?: 50,
                        requiresConfirmation = (m["requiresConfirmation"] as? Boolean) ?: false
                    )
                }

                val hasKnownSection = root.containsKey("verifiedOwnershipRecords") ||
                    root.containsKey("maintenanceReminders") ||
                    root.containsKey("tripRecords") ||
                    root.containsKey("automationRules")
                if (!hasKnownSection) return null

                BackupV2Bundle(
                    backupVersion = (root["backupVersion"] as? Number)?.toInt() ?: 1,
                    records = records,
                    reminders = reminders,
                    trips = trips,
                    rules = rules
                )
            }.getOrNull()
        }

        fun parseBackupRecordsJson(rawJson: String): List<VerifiedMaintenanceEntity>? =
            parseBackupV2Json(rawJson)?.records
    }
}
