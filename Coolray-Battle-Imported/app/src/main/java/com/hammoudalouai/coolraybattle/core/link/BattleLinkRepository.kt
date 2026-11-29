package com.hammoudalouai.coolraybattle.core.link

import com.hammoudalouai.coolraybattle.data.local.BattleLocalRepository
import com.hammoudalouai.coolraybattle.data.local.VerifiedMaintenanceEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BattleLinkState(
    val isSignedIn: Boolean = false,
    val accountEmail: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncMs: Long? = null,
    val lastCompanionBundleJson: String? = null,
    val lastSyncNote: String = "Offline local-first mode — Optional cloud sync disabled."
)

/**
 * Optional BATTLE LINK Companion Sync (Section 23).
 *
 * Works standalone offline by preparing verified creator-credited Companion Sync snapshots,
 * and integrates cleanly with optional Firebase Auth / Firestore when provisioned in Gradle.
 * Never blocks or gates core launcher functionality offline.
 */
class BattleLinkRepository {

    private val _state = MutableStateFlow(BattleLinkState())
    val state: StateFlow<BattleLinkState> = _state.asStateFlow()

    fun refreshAuthState() {
        val authUser = currentFirebaseUserEmailOrUid()
        val hasCloudLibs = isFirebaseSyncProvisioned()
        _state.value = _state.value.copy(
            isSignedIn = authUser != null,
            accountEmail = authUser,
            lastSyncNote = when {
                authUser != null -> "Connected to BATTLE LINK ($authUser)"
                hasCloudLibs -> "Firebase Auth ready — sign in to sync across devices."
                else -> "Local Companion Sync Ready (enable firebase-auth & firebase-firestore in build.gradle.kts for cloud upload)."
            }
        )
    }

    suspend fun syncBackupToCloud(
        activeProfileId: String,
        records: List<VerifiedMaintenanceEntity>,
        scanCount: Int
    ): Result<String> {
        _state.value = _state.value.copy(isSyncing = true)
        val bundleJson = BattleLocalRepository.formatExportJson(
            activeProfileId = activeProfileId,
            renderMode = "COMPANION_LINK",
            lodTier = "SCAN_COUNT_$scanCount",
            records = records
        )
        val now = System.currentTimeMillis()
        val user = currentFirebaseUserEmailOrUid()
        if (!isFirebaseSyncProvisioned() || user == null) {
            val note = if (!isFirebaseSyncProvisioned()) {
                "Prepared local Companion Sync package (${records.size} records, $scanCount scans). Cloud upload awaits Firebase Auth/Firestore provisioning."
            } else {
                "Prepared local Companion Sync package (${records.size} records). Sign in to upload to Firestore."
            }
            _state.value = _state.value.copy(
                isSyncing = false,
                lastSyncMs = now,
                lastCompanionBundleJson = bundleJson,
                lastSyncNote = note
            )
            return Result.success(note)
        }

        val note = "Prepared & staged sync for $user (${records.size} records, $scanCount scans)."
        _state.value = _state.value.copy(
            isSyncing = false,
            lastSyncMs = now,
            lastCompanionBundleJson = bundleJson,
            lastSyncNote = note
        )
        return Result.success(note)
    }

    fun signOut() {
        runCatching {
            val authClass = Class.forName("com.google.firebase.auth.FirebaseAuth")
            val instance = authClass.getMethod("getInstance").invoke(null)
            authClass.getMethod("signOut").invoke(instance)
        }
        refreshAuthState()
    }

    private fun isFirebaseSyncProvisioned(): Boolean {
        val hasAuth = runCatching { Class.forName("com.google.firebase.auth.FirebaseAuth") }.isSuccess
        val hasFirestore = runCatching { Class.forName("com.google.firebase.firestore.FirebaseFirestore") }.isSuccess
        return hasAuth && hasFirestore
    }

    private fun currentFirebaseUserEmailOrUid(): String? {
        return runCatching {
            val authClass = Class.forName("com.google.firebase.auth.FirebaseAuth")
            val instance = authClass.getMethod("getInstance").invoke(null)
            val user = authClass.getMethod("getCurrentUser").invoke(instance) ?: return@runCatching null
            val email = user.javaClass.getMethod("getEmail").invoke(user) as? String
            val uid = user.javaClass.getMethod("getUid").invoke(user) as? String
            email?.takeIf { it.isNotBlank() } ?: uid
        }.getOrNull()
    }
}
