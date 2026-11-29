package com.hammoudalouai.coolraybattle.garage3d

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/**
 * Result of validating and importing a single .glb model into the app's private 3D garage directory.
 */
data class ImportedGlbRecord(
    val fileName: String,
    val localFile: File,
    val sizeBytes: Long,
    val inspection: GlbInspectionResult,
    val packState: CoolrayAssetPackState,
    val bytes: ByteArray
)

/**
 * Snapshot of the persisted Geely Coolray 3D asset pack (.glb + .basis files extracted
 * from user-selected .zip or multi-file selections into app-private storage).
 */
data class CoolrayAssetPackState(
    val isInstalled: Boolean = false,
    val version: Int = 0,
    val packLabel: String = "",
    val hasCarGlb: Boolean = false,
    val glbCount: Int = 0,
    val basisCount: Int = 0,
    val hasSunroofClips: Boolean = false,
    val hasTailgateClips: Boolean = false,
    val totalSizeBytes: Long = 0L,
    val isImporting: Boolean = false,
    val importStatus: String = ""
) {
    val summaryLine: String
        get() = if (!isInstalled) {
            "No Geely Coolray .zip pack imported yet"
        } else {
            val mb = String.format(java.util.Locale.US, "%.1f MB", totalSizeBytes / (1024.0 * 1024.0))
            val parts = buildList {
                if (hasCarGlb) add("Geely_Coolray.glb")
                if (glbCount > 1) add("${glbCount - 1} clips")
                if (basisCount > 0) add("$basisCount .basis textures")
                add(mb)
            }
            parts.joinToString(" • ")
        }
}

/**
 * Manages user-selected Geely Coolray .zip / .glb / .basis asset packs in app-private storage
 * (`filesDir/coolray_asset_pack/`) using Storage Access Framework URIs (zero storage permissions).
 * Extracted assets persist across app restarts and stream directly to WebGL2 via HTTPS intercept.
 */
class CoolrayAssetPackManager(private val context: Context) {

    private val packDir: File
        get() = File(context.filesDir, PACK_DIR_NAME).apply { if (!exists()) mkdirs() }

    private val manifestFile: File
        get() = File(packDir, MANIFEST_NAME)

    private val _state = MutableStateFlow(readPersistedState(version = 1))
    val state: StateFlow<CoolrayAssetPackState> = _state.asStateFlow()

    fun getPackFile(requestedName: String): File? {
        val safeName = sanitizeFilename(requestedName) ?: return null
        val target = File(packDir, safeName)
        if (!target.exists() || !target.isFile) return null
        val canonicalRoot = packDir.canonicalPath
        val canonicalTarget = target.canonicalPath
        if (!canonicalTarget.startsWith(canonicalRoot + File.separator)) return null
        return target
    }

    fun buildManifestJson(): String {
        val files = packDir.listFiles()
            ?.filter { it.isFile && isSupportedAssetFile(it.name) }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
        val arr = JSONArray()
        files.forEach { arr.put(it) }
        return JSONObject()
            .put("files", arr)
            .put("version", _state.value.version)
            .toString()
    }

    /**
     * Imports one or more SAF document URIs (.zip archive and/or individual .glb / .basis files).
     * Extracts valid .glb and .basis files safely into app-private storage so they auto-load forever.
     */
    suspend fun importFromUris(uris: List<Uri>): Result<CoolrayAssetPackState> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext Result.failure(IllegalArgumentException("No files selected."))

        _state.value = _state.value.copy(
            isImporting = true,
            importStatus = "Reading selected Geely assets…"
        )

        try {
            val dir = packDir
            var extractedCount = 0
            var firstLabel = ""

            // If user selected a .zip archive or Geely_Coolray.glb, start fresh so old models don't linger
            val names = uris.map { resolveDisplayName(it) ?: "asset" }
            val replacingWholePack = names.any {
                it.endsWith(".zip", ignoreCase = true) ||
                    normalizeAssetName(it) == "geely_coolray.glb"
            }
            if (replacingWholePack) {
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && (isSupportedAssetFile(f.name) || f.name == MANIFEST_NAME)) {
                        f.delete()
                    }
                }
            }

            uris.forEachIndexed { idx, uri ->
                val displayName = names[idx]
                if (firstLabel.isEmpty()) firstLabel = displayName
                val lower = displayName.lowercase()

                if (lower.endsWith(".zip") || isZipMagic(uri)) {
                    _state.value = _state.value.copy(importStatus = "Extracting $displayName…")
                    extractedCount += extractZipToPack(uri, dir)
                } else if (isSupportedAssetFile(displayName)) {
                    val safeName = sanitizeFilename(displayName)
                    if (safeName != null) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(File(dir, safeName)).use { out ->
                                input.copyTo(out, bufferSize = 64 * 1024)
                            }
                            extractedCount++
                        }
                    }
                }
            }

            if (extractedCount == 0) {
                val restored = readPersistedState(version = _state.value.version)
                _state.value = restored.copy(isImporting = false, importStatus = "")
                return@withContext Result.failure(
                    IllegalArgumentException("No .glb or .basis files found in the selected file(s).")
                )
            }

            val nextVersion = _state.value.version + 1
            val updated = readPersistedState(version = nextVersion, labelOverride = firstLabel)
            persistManifestMeta(updated)
            _state.value = updated
            Result.success(updated)
        } catch (e: Exception) {
            val fallback = readPersistedState(version = _state.value.version)
            _state.value = fallback.copy(isImporting = false, importStatus = "")
            Result.failure(e)
        }
    }

    /**
     * Validates a single user-selected .glb file from device storage (via GetContent / SAF),
     * copies it into the local app-private 3D garage directory (`filesDir/coolray_asset_pack/`),
     * persists manifest metadata, and returns the inspected glTF 2.0 record.
     */
    suspend fun importGlbFromUri(uri: Uri): Result<ImportedGlbRecord> = withContext(Dispatchers.IO) {
        _state.value = _state.value.copy(
            isImporting = true,
            importStatus = "Validating .glb model…"
        )
        try {
            val rawDisplayName = resolveDisplayName(uri) ?: "coolray_model.glb"
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes()
            } ?: run {
                val restored = readPersistedState(version = _state.value.version)
                _state.value = restored.copy(isImporting = false, importStatus = "")
                return@withContext Result.failure(
                    IllegalStateException("Could not open the selected file from device storage.")
                )
            }

            val inspection = GlbAssetInspector.inspectBytes(bytes)
            if (!inspection.isValidGlb) {
                val restored = readPersistedState(version = _state.value.version)
                _state.value = restored.copy(isImporting = false, importStatus = "")
                return@withContext Result.failure(
                    IllegalArgumentException(inspection.summary)
                )
            }

            val safeGlbName = ensureGlbExtension(rawDisplayName)
            val dir = packDir
            // Remove previous standalone .glb files when replacing the primary car model
            dir.listFiles()?.forEach { f ->
                if (f.isFile && (isSupportedAssetFile(f.name) || f.name == MANIFEST_NAME)) {
                    f.delete()
                }
            }

            _state.value = _state.value.copy(importStatus = "Copying $safeGlbName to local garage…")
            val destFile = File(dir, safeGlbName)
            FileOutputStream(destFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }

            val nextVersion = _state.value.version + 1
            val updated = readPersistedState(version = nextVersion, labelOverride = safeGlbName)
            persistManifestMeta(updated)
            _state.value = updated

            Result.success(
                ImportedGlbRecord(
                    fileName = safeGlbName,
                    localFile = destFile,
                    sizeBytes = destFile.length(),
                    inspection = inspection,
                    packState = updated,
                    bytes = bytes
                )
            )
        } catch (e: Exception) {
            val fallback = readPersistedState(version = _state.value.version)
            _state.value = fallback.copy(isImporting = false, importStatus = "")
            Result.failure(e)
        }
    }

    /**
     * Loads the persisted primary .glb model bytes from the local app directory if present,
     * allowing both Filament and Three.js digital garage viewports to auto-restore across restarts.
     */
    suspend fun readPrimaryGlbBytes(): Pair<String, ByteArray>? = withContext(Dispatchers.IO) {
        val glbs = packDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".glb", ignoreCase = true) }
            ?: return@withContext null
        val primary = glbs.firstOrNull { normalizeAssetName(it.name) == "geely_coolray.glb" }
            ?: glbs.maxByOrNull { it.length() }
            ?: return@withContext null
        runCatching { primary.name to primary.readBytes() }.getOrNull()
    }

    suspend fun clearPack() = withContext(Dispatchers.IO) {
        packDir.listFiles()?.forEach { it.delete() }
        val nextVersion = _state.value.version + 1
        _state.value = CoolrayAssetPackState(isInstalled = false, version = nextVersion)
    }

    private fun extractZipToPack(uri: Uri, targetDir: File): Int {
        var count = 0
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val baseName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                        val safeName = sanitizeFilename(baseName)
                        if (safeName != null && isSupportedAssetFile(safeName)) {
                            val outFile = File(targetDir, safeName)
                            FileOutputStream(outFile).use { fos ->
                                zis.copyTo(fos, bufferSize = 64 * 1024)
                            }
                            count++
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return count
    }

    private fun isZipMagic(uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                read >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun persistManifestMeta(state: CoolrayAssetPackState) {
        val json = JSONObject()
            .put("packLabel", state.packLabel)
            .put("version", state.version)
            .toString()
        manifestFile.writeText(json)
    }

    private fun readPersistedState(version: Int, labelOverride: String? = null): CoolrayAssetPackState {
        val files = packDir.listFiles()?.filter { it.isFile && isSupportedAssetFile(it.name) } ?: emptyList()
        if (files.isEmpty()) {
            return CoolrayAssetPackState(isInstalled = false, version = version)
        }
        val glbs = files.filter { it.name.endsWith(".glb", ignoreCase = true) }
        val basis = files.filter { it.name.endsWith(".basis", ignoreCase = true) }
        val normalizedNames = glbs.map { normalizeAssetName(it.name) }.toSet()
        val hasCar = "geely_coolray.glb" in normalizedNames || glbs.size == 1
        val hasSunClips = "coolray_tc_k.glb" in normalizedNames && "coolray_tc_g.glb" in normalizedNames
        val hasTailClips = "coolray_hm_k.glb" in normalizedNames && "coolray_hm_g.glb" in normalizedNames
        val savedLabel = labelOverride ?: runCatching {
            if (manifestFile.exists()) JSONObject(manifestFile.readText()).optString("packLabel", "") else ""
        }.getOrDefault("")

        return CoolrayAssetPackState(
            isInstalled = glbs.isNotEmpty(),
            version = version,
            packLabel = savedLabel.ifBlank { "Geely Coolray 3D Pack" },
            hasCarGlb = hasCar,
            glbCount = glbs.size,
            basisCount = basis.size,
            hasSunroofClips = hasSunClips,
            hasTailgateClips = hasTailClips,
            totalSizeBytes = files.sumOf { it.length() },
            isImporting = false,
            importStatus = ""
        )
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        } ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    companion object {
        private const val PACK_DIR_NAME = "coolray_asset_pack"
        private const val MANIFEST_NAME = "pack_meta.json"

        fun sanitizeFilename(rawName: String): String? {
            if (rawName.contains("..")) return null
            val base = rawName.substringAfterLast('/').substringAfterLast('\\').trim()
            if (base.isEmpty() || base.startsWith(".")) return null
            val cleaned = base.replace(Regex("[^A-Za-z0-9._-]"), "_")
            return cleaned.takeIf { it.isNotEmpty() }
        }

        fun isSupportedAssetFile(name: String): Boolean {
            val lower = name.lowercase()
            return lower.endsWith(".glb") || lower.endsWith(".basis")
        }

        fun normalizeAssetName(name: String): String {
            return name.lowercase().replace(Regex("^\\d+_"), "")
        }

        fun ensureGlbExtension(rawName: String): String {
            val sanitized = sanitizeFilename(rawName) ?: "coolray_model.glb"
            return if (sanitized.endsWith(".glb", ignoreCase = true)) {
                sanitized
            } else {
                val stem = sanitized.substringBeforeLast('.').ifBlank { "coolray_model" }
                "$stem.glb"
            }
        }
    }
}
