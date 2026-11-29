package com.hammoudalouai.coolraybattle.garage3d

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class GlbInspectionResult(
    val isValidGlb: Boolean,
    val gltfVersion: Int = 0,
    val totalBytes: Int = 0,
    val meshCount: Int = 0,
    val nodeCount: Int = 0,
    val materialCount: Int = 0,
    val detectedArticulatedParts: List<String> = emptyList(),
    val summary: String
)

/**
 * Validates and inspects external Khronos glTF 2.0 binary (.glb) vehicle models imported via SAF.
 * Uses pure JVM/Moshi JSON parsing so validation works identically on Android devices and JVM tests.
 */
object GlbAssetInspector {

    private const val GLB_MAGIC = 0x46546C67 // ASCII "glTF" little-endian
    private const val CHUNK_TYPE_JSON = 0x4E4F534A // ASCII "JSON" little-endian

    private val moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    private val articulatedKeywords = listOf(
        "door", "window", "sunroof", "roof", "wheel", "rim", "caliper", "headlight", "taillight", "spoiler"
    )

    fun inspect(inputStream: InputStream): GlbInspectionResult {
        return try {
            val bytes = inputStream.readBytes()
            inspectBytes(bytes)
        } catch (e: Exception) {
            GlbInspectionResult(
                isValidGlb = false,
                summary = "Could not read 3D asset: ${e.localizedMessage ?: "I/O error"}"
            )
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun inspectBytes(bytes: ByteArray): GlbInspectionResult {
        if (bytes.size < 20) {
            return GlbInspectionResult(
                isValidGlb = false,
                summary = "File too small to be a valid Khronos .glb binary asset."
            )
        }
        val header = ByteBuffer.wrap(bytes, 0, 20).order(ByteOrder.LITTLE_ENDIAN)
        val magic = header.int
        val version = header.int
        val totalLength = header.int
        val chunk0Length = header.int
        val chunk0Type = header.int

        if (magic != GLB_MAGIC || version != 2) {
            return GlbInspectionResult(
                isValidGlb = false,
                summary = "Invalid binary header (expected glTF 2.0 .glb magic 0x46546C67)."
            )
        }
        if (chunk0Type != CHUNK_TYPE_JSON || chunk0Length <= 0 || 20 + chunk0Length > bytes.size) {
            return GlbInspectionResult(
                isValidGlb = false,
                gltfVersion = version,
                totalBytes = totalLength,
                summary = "glTF 2.0 JSON chunk missing or truncated."
            )
        }

        val jsonText = String(bytes, 20, chunk0Length, Charsets.UTF_8).trimEnd('\u0000', ' ')
        val parsed = try {
            mapAdapter.fromJson(jsonText)
        } catch (_: Exception) {
            null
        } ?: return GlbInspectionResult(
            isValidGlb = false,
            gltfVersion = version,
            totalBytes = totalLength,
            summary = "glTF 2.0 JSON chunk could not be parsed."
        )

        val meshes = (parsed["meshes"] as? List<*>)?.size ?: 0
        val nodesList = parsed["nodes"] as? List<*>
        val nodes = nodesList?.size ?: 0
        val materials = (parsed["materials"] as? List<*>)?.size ?: 0

        val detectedParts = buildList {
            nodesList?.forEach { entry ->
                val nodeMap = entry as? Map<*, *>
                val nodeName = nodeMap?.get("name") as? String
                if (!nodeName.isNullOrBlank() &&
                    articulatedKeywords.any { kw -> nodeName.lowercase().contains(kw) }
                ) {
                    add(nodeName)
                }
            }
        }.distinct().take(24)

        val sizeKb = (totalLength / 1024).coerceAtLeast(1)
        val partsInfo = if (detectedParts.isEmpty()) {
            "static shell"
        } else {
            "parts: ${detectedParts.take(6).joinToString(", ")}"
        }
        return GlbInspectionResult(
            isValidGlb = true,
            gltfVersion = version,
            totalBytes = totalLength,
            meshCount = meshes,
            nodeCount = nodes,
            materialCount = materials,
            detectedArticulatedParts = detectedParts,
            summary = "glTF 2.0 verified • ${sizeKb}KB • $meshes meshes, $nodes nodes, $materials materials ($partsInfo)"
        )
    }
}
