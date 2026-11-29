package com.hammoudalouai.coolraybattle.garage3d

import android.opengl.Matrix
import android.util.Log
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Scene
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.MaterialProvider
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Progressive texture streaming resolution tiers for studio floor & clearcoat micro-surface maps.
 */
enum class StreamedTextureTier(val resolutionPx: Int, val label: String) {
    PROXY_64(64, "TEX 64px"),
    DETAIL_128(128, "TEX 128px"),
    ULTRA_256(256, "TEX 256px")
}

/**
 * Live telemetry reported by CoolrayGltfAssetLoader to the renderer & HUD badges.
 */
data class GltfAssetTelemetry(
    val activeLod: ActiveGpuLod = ActiveGpuLod.HIGH,
    val textureStreamProgress: Float = 0f,
    val streamedTextureTier: StreamedTextureTier = StreamedTextureTier.PROXY_64,
    val isExternalAsset: Boolean = false,
    val assetLabel: String = "2026 Coolray Battle Digital Twin",
    val entityCount: Int = 0,
    val articulatedNodeCount: Int = 0
)

/**
 * Resolved Filament entity handles for real-time TransformManager articulation
 * on both the built-in Coolray Battle glTF twin and external .glb models.
 */
data class ArticulatedNodeBindings(
    val rootEntity: Int = 0,
    val driverDoorPivot: Int = 0,
    val passengerDoorPivot: Int = 0,
    val rearLeftDoorPivot: Int = 0,
    val rearRightDoorPivot: Int = 0,
    val tailgatePivot: Int = 0,
    val frontLeftWindow: Int = 0,
    val frontRightWindow: Int = 0,
    val rearLeftWindow: Int = 0,
    val rearRightWindow: Int = 0,
    val sunroofPivot: Int = 0,
    val wheelFl: Int = 0,
    val wheelFr: Int = 0,
    val wheelRl: Int = 0,
    val wheelRr: Int = 0,
    val headlightBeams: Int = 0,
    val initialTransforms: Map<Int, FloatArray> = emptyMap()
) {
    fun countBound(): Int = listOf(
        driverDoorPivot, passengerDoorPivot, rearLeftDoorPivot, rearRightDoorPivot, tailgatePivot,
        frontLeftWindow, frontRightWindow, rearLeftWindow, rearRightWindow, sunroofPivot,
        wheelFl, wheelFr, wheelRl, wheelRr
    ).count { it != 0 }
}

enum class GeelyMaterialPreset(
    val baseColor: FloatArray,
    val metallic: Float,
    val roughness: Float,
    val clearCoat: Float = 0f,
    val clearCoatRoughness: Float = 0.06f,
    val isTransparent: Boolean = false,
    val emissiveRgb: FloatArray? = null
) {
    PAINT(floatArrayOf(0.91f, 0.93f, 0.96f, 1f), metallic = 0.18f, roughness = 0.18f, clearCoat = 1.0f, clearCoatRoughness = 0.03f),
    PIANO(floatArrayOf(0.015f, 0.017f, 0.022f, 1f), metallic = 0.0f, roughness = 0.06f, clearCoat = 1.0f, clearCoatRoughness = 0.02f),
    SMOKED_EXT(floatArrayOf(0.014f, 0.018f, 0.024f, 1f), metallic = 0.06f, roughness = 0.06f, clearCoat = 0.95f, clearCoatRoughness = 0.03f),
    MATTE(floatArrayOf(0.024f, 0.026f, 0.030f, 1f), metallic = 0.08f, roughness = 0.58f),
    GLASS(floatArrayOf(0.045f, 0.065f, 0.085f, 0.44f), metallic = 0.04f, roughness = 0.02f, clearCoat = 1.0f, clearCoatRoughness = 0.01f, isTransparent = true),
    CHROME(floatArrayOf(0.88f, 0.90f, 0.94f, 1f), metallic = 1.0f, roughness = 0.06f),
    WHEEL(floatArrayOf(0.42f, 0.45f, 0.50f, 1f), metallic = 0.92f, roughness = 0.22f),
    CALIPER(floatArrayOf(0.78f, 0.09f, 0.12f, 1f), metallic = 0.38f, roughness = 0.26f, clearCoat = 0.80f, clearCoatRoughness = 0.08f),
    RUBBER(floatArrayOf(0.016f, 0.017f, 0.020f, 1f), metallic = 0.0f, roughness = 0.86f),
    INTERIOR(floatArrayOf(0.024f, 0.024f, 0.028f, 1f), metallic = 0.0f, roughness = 0.72f),
    SEAT(floatArrayOf(0.026f, 0.026f, 0.032f, 1f), metallic = 0.0f, roughness = 0.76f),
    IP_TOP(floatArrayOf(0.022f, 0.023f, 0.026f, 1f), metallic = 0.0f, roughness = 0.65f),
    HEADLINER(floatArrayOf(0.24f, 0.24f, 0.26f, 1f), metallic = 0.0f, roughness = 0.90f),
    SCREEN(floatArrayOf(0.004f, 0.005f, 0.008f, 1f), metallic = 0.20f, roughness = 0.08f, clearCoat = 0.8f, clearCoatRoughness = 0.03f),
    PLATE(floatArrayOf(0.76f, 0.76f, 0.72f, 1f), metallic = 0.0f, roughness = 0.50f),
    HEAD(floatArrayOf(0.80f, 0.86f, 0.94f, 1f), metallic = 0.20f, roughness = 0.08f, clearCoat = 1.0f, clearCoatRoughness = 0.03f, emissiveRgb = floatArrayOf(0.90f, 0.95f, 1.0f)),
    TAIL(floatArrayOf(0.18f, 0.004f, 0.007f, 1f), metallic = 0.04f, roughness = 0.10f, clearCoat = 1.0f, clearCoatRoughness = 0.03f, emissiveRgb = floatArrayOf(0.95f, 0.08f, 0.12f)),
    STRIP(floatArrayOf(0.62f, 0.62f, 0.64f, 1f), metallic = 0.05f, roughness = 0.35f, emissiveRgb = floatArrayOf(0.95f, 0.92f, 0.84f)),
    GREY(floatArrayOf(0.14f, 0.15f, 0.17f, 1f), metallic = 0.10f, roughness = 0.58f)
}

/**
 * Pure Kotlin material classifier mirroring the 2026 Geely Coolray pack's `pickMat()` and
 * per-primitive `BAKED` slot table so Filament PBR matches the Three.js showroom look.
 */
object GeelyCoolrayMaterialClassifier {
    private val bakedOverrides: Map<String, GeelyMaterialPreset> = mapOf(
        "coolray rear tail light#0" to GeelyMaterialPreset.GLASS,
        "coolray light headlamp#0" to GeelyMaterialPreset.GLASS,
        "coolray wheel hub#0" to GeelyMaterialPreset.CALIPER,
        "coolray wheel hub#1" to GeelyMaterialPreset.PIANO,
        "coolray trunk parts#4" to GeelyMaterialPreset.GLASS,
        "coolray ip#3" to GeelyMaterialPreset.PIANO,
        "ip leather black#0" to GeelyMaterialPreset.RUBBER,
        "coolray screen#1" to GeelyMaterialPreset.PIANO,
        "coolray screen#2" to GeelyMaterialPreset.GLASS,
        "coolray ip#1" to GeelyMaterialPreset.CHROME,
        "coolray ip#2" to GeelyMaterialPreset.PIANO,
        "coolray inner top#0" to GeelyMaterialPreset.GLASS,
        "coolray inner top#2" to GeelyMaterialPreset.INTERIOR,
        "coolray inner top#6" to GeelyMaterialPreset.RUBBER,
        "ip leather mesh#0" to GeelyMaterialPreset.SEAT,
        "coolray license plate l#0" to GeelyMaterialPreset.MATTE,
        "coolray trunk parts#1" to GeelyMaterialPreset.PIANO,
        "coolray door f body#2" to GeelyMaterialPreset.MATTE,
        "coolray door f handle#0" to GeelyMaterialPreset.PAINT,
        "coolray door r handle#0" to GeelyMaterialPreset.PAINT,
        "coolray rear logo#0" to GeelyMaterialPreset.PIANO,
        "coolray houweiqi#0" to GeelyMaterialPreset.CHROME,
        "coolray ext#3" to GeelyMaterialPreset.CHROME,
        "coolray ext#5" to GeelyMaterialPreset.CHROME,
        "coolray trunk parts#2" to GeelyMaterialPreset.TAIL
    )

    fun normalizePartKey(nodeName: String): String =
        nodeName.lowercase()
            .replace(Regex("[_\\s.]+"), " ")
            .replace("001", "")
            .replace(Regex("door (fl|fr)"), "door f")
            .replace(Regex("door (rl|rr)"), "door r")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun classify(nodeName: String, primitiveIndex: Int): GeelyMaterialPreset {
        val canonical = normalizePartKey(nodeName)
        bakedOverrides["$canonical#$primitiveIndex"]?.let { return it }

        val s = nodeName.lowercase().replace(Regex("[_\\s.]+"), " ").trim()
        return when {
            Regex("head ?lamp").containsMatchIn(s) -> GeelyMaterialPreset.HEAD
            s.contains("tail light") -> GeelyMaterialPreset.TAIL
            s.contains("dengdai") -> GeelyMaterialPreset.STRIP
            s.contains("carpaint") || s.contains("car paint") -> GeelyMaterialPreset.PAINT
            Regex("sun ?roof").containsMatchIn(s) -> GeelyMaterialPreset.GLASS
            s.endsWith("windshield") -> GeelyMaterialPreset.GLASS
            Regex("\\broof\\b").containsMatchIn(s) -> GeelyMaterialPreset.PIANO
            Regex("wiper|houweiqi|qianlian|hydraulic|suspension").containsMatchIn(s) -> GeelyMaterialPreset.MATTE
            s.contains("tire") -> GeelyMaterialPreset.RUBBER
            s.contains("wheel") -> GeelyMaterialPreset.WHEEL
            s.contains("screen") -> GeelyMaterialPreset.SCREEN
            s.contains("ip shang") -> GeelyMaterialPreset.IP_TOP
            s.contains("inner top") -> GeelyMaterialPreset.HEADLINER
            s.contains("seatbelt") -> GeelyMaterialPreset.MATTE
            s.contains("seat") -> GeelyMaterialPreset.SEAT
            Regex("\\bip\\b|interior").containsMatchIn(s) -> GeelyMaterialPreset.INTERIOR
            s.contains("license") || s.contains("plate") -> GeelyMaterialPreset.PLATE
            s.contains("handle") || s.contains("logo") -> GeelyMaterialPreset.CHROME
            Regex("door .* body").containsMatchIn(s) -> GeelyMaterialPreset.SMOKED_EXT
            Regex("\\bext$").containsMatchIn(s) -> GeelyMaterialPreset.SMOKED_EXT
            s.contains("trunk parts") -> GeelyMaterialPreset.SMOKED_EXT
            s.contains("rear component") -> GeelyMaterialPreset.PIANO
            else -> GeelyMaterialPreset.GREY
        }
    }
}

/**
 * Resolved Filament MaterialInstance handles for real-time PBR paint, caliper, and LED updates.
 */
data class VehicleMaterialBindings(
    val paintPrimary: List<MaterialInstance> = emptyList(),
    val caliperAccent: List<MaterialInstance> = emptyList(),
    val wheelRim: List<MaterialInstance> = emptyList(),
    val headlightLed: List<MaterialInstance> = emptyList(),
    val headlightBeam: List<MaterialInstance> = emptyList(),
    val taillightLed: List<MaterialInstance> = emptyList(),
    val lightStripLed: List<MaterialInstance> = emptyList(),
    val studioFloor: List<MaterialInstance> = emptyList(),
    val studioShadow: List<MaterialInstance> = emptyList(),
    val studioWall: List<MaterialInstance> = emptyList(),
    val studioSoffit: List<MaterialInstance> = emptyList(),
    val studioRing: List<MaterialInstance> = emptyList()
)

/**
 * High-performance Filament glTF 2.0 Asset Loader for the 2026 Geely Coolray Battle digital twin.
 *
 * Capabilities:
 * - Parses and uploads glTF 2.0 / .glb assets via Filament AssetLoader + UbershaderProvider + ResourceLoader.
 * - Multi-LOD caching & hitch-free LOD transitions (HIGH / MEDIUM / LOW) driven by AdaptiveLodGovernor.
 * - Asynchronous ResourceLoader pumping (`asyncBeginLoad` / `asyncUpdateLoad`) + 3-stage progressive
 *   procedural PBR texture streaming (`64px -> 256px -> 512px`) generated off the main thread.
 * - Automatic bounding-box normalization and articulated node discovery for user-imported .glb files.
 */
class CoolrayGltfAssetLoader(
    private val engine: Engine,
    private val scene: Scene
) {
    private val materialProvider = UbershaderProvider(engine)
    private val assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
    private val resourceLoader = ResourceLoader(engine, true)

    private val loaderScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val cachedLodAssets = ConcurrentHashMap<ActiveGpuLod, FilamentAsset>()
    private val pendingLodBuffers = ConcurrentHashMap<ActiveGpuLod, ByteBuffer>()
    private val pendingTextureUpload = AtomicReference<PendingTexturePixels?>(null)

    private var activeAsset: FilamentAsset? = null
    private var externalAsset: FilamentAsset? = null
    private var doorWindowsAsset: FilamentAsset? = null
    private var studioFloorAsset: FilamentAsset? = null
    private var externalDisplayName: String? = null
    private var externalByteLength: Int = -1
    private val externalCustomMaterials = mutableListOf<MaterialInstance>()
    private var activeLod: ActiveGpuLod = ActiveGpuLod.HIGH
    private var isExternalMode: Boolean = false

    private var activeStudioTexture: Texture? = null
    private var activeShadowTexture: Texture? = null
    private var streamedTier: StreamedTextureTier = StreamedTextureTier.PROXY_64
    private var streamJob: Job? = null
    private var lodBuildJob: Job? = null
    private var resourceLoadComplete: Boolean = false
    private var initialTwinLoaded: Boolean = false

    var assetGeneration: Int = 0
        private set
    var nodeBindings: ArticulatedNodeBindings = ArticulatedNodeBindings()
        private set
    var materialBindings: VehicleMaterialBindings = VehicleMaterialBindings()
        private set
    var telemetry: GltfAssetTelemetry = GltfAssetTelemetry()
        private set

    fun hasPendingWork(): Boolean {
        if (!initialTwinLoaded && !isExternalMode) return true
        if (!resourceLoadComplete && activeAsset != null) return true
        if (pendingTextureUpload.get() != null) return true
        if (!isExternalMode && pendingLodBuffers.containsKey(activeLod)) return true
        if (!isExternalMode && activeAsset !== cachedLodAssets[activeLod]) return true
        return false
    }

    private data class PendingTexturePixels(
        val tier: StreamedTextureTier,
        val rgbaBytes: ByteBuffer
    )

    /**
     * Pre-compiles ONLY the initial requested LOD glTF buffer on a background worker so startup
     * never saturates CPU cores; secondary LODs compile lazily on demand during LOD transitions.
     */
    fun preloadInitialDigitalTwin(initialLod: ActiveGpuLod) {
        activeLod = initialLod
        lodBuildJob?.cancel()
        lodBuildJob = loaderScope.launch {
            pendingLodBuffers[initialLod] = CoolrayGltfTwinBuilder.buildGlbBuffer(initialLod)
        }
        startProgressiveTextureStreaming()
    }

    /**
     * Loads a user-imported external Khronos glTF 2.0 (.glb) binary cleanly on the render thread.
     * Automatically normalizes bounding scale & centers it on the studio turntable.
     */
    fun loadExternalGlbBytes(glbBytes: ByteArray, displayName: String): Boolean {
        if (isExternalMode && externalAsset != null && externalDisplayName == displayName && externalByteLength == glbBytes.size) {
            return true
        }
        val effectiveBytes = patchExternalCoolrayDoorGlass(glbBytes)
        val directBuf = ByteBuffer.allocateDirect(effectiveBytes.size).apply {
            put(effectiveBytes)
            flip()
        }
        val parsed = assetLoader.createAsset(directBuf) ?: return false

        detachActiveEntities()
        removeExternalDoorWindowsFromScene()
        doorWindowsAsset?.let { assetLoader.destroyAsset(it) }
        doorWindowsAsset = null
        externalAsset?.let { assetLoader.destroyAsset(it) }
        externalAsset = null
        clearExternalMaterialInstances()
        externalAsset = parsed
        externalDisplayName = displayName
        externalByteLength = glbBytes.size
        isExternalMode = true

        ensureExternalStudioFloorAdded()

        resourceLoadComplete = false
        val asyncStarted = resourceLoader.asyncBeginLoad(parsed)

        normalizeExternalTransform(parsed)
        attachAsset(parsed)
        attachDoorWindowsToExternalAsset(parsed)
        applyExternalPbrMaterialMapping(parsed)
        Log.i(
            "CoolrayGltfAssetLoader",
            "Loaded external GLB '$displayName' (${glbBytes.size}B): entities=${parsed.entities.size}, " +
                "renderables=${parsed.renderableEntities.size}, origMats=${parsed.instance.materialInstances.size}, " +
                "customMats=${externalCustomMaterials.size}, asyncStarted=$asyncStarted"
        )
        return true
    }

    /**
     * Reverts from an external imported .glb back to the multi-LOD Coolray Battle digital twin.
     */
    fun clearExternalGlb() {
        if (!isExternalMode) return
        detachActiveEntities()
        removeExternalDoorWindowsFromScene()
        removeExternalStudioFloorFromScene()
        doorWindowsAsset?.let { assetLoader.destroyAsset(it) }
        doorWindowsAsset = null
        externalAsset?.let { assetLoader.destroyAsset(it) }
        externalAsset = null
        clearExternalMaterialInstances()
        externalDisplayName = null
        externalByteLength = -1
        isExternalMode = false
        transitionToLod(activeLod)
    }

    /**
     * Smoothly transitions the built-in 2026 Coolray Battle digital twin to the requested LOD tier.
     * If the LOD buffer is already pre-warmed, swaps entities atomically in a single frame.
     */
    fun transitionToLod(targetLod: ActiveGpuLod) {
        activeLod = targetLod
        if (isExternalMode) return

        val cached = cachedLodAssets[targetLod]
        if (cached != null) {
            if (activeAsset !== cached) {
                detachActiveEntities()
                attachAsset(cached)
            }
            return
        }

        val readyBuffer = pendingLodBuffers.remove(targetLod)
        if (readyBuffer != null) {
            val created = assetLoader.createAsset(readyBuffer) ?: return
            resourceLoadComplete = false
            resourceLoader.asyncBeginLoad(created)
            cachedLodAssets[targetLod] = created
            detachActiveEntities()
            attachAsset(created)
        } else {
            loaderScope.launch {
                if (!pendingLodBuffers.containsKey(targetLod) && !cachedLodAssets.containsKey(targetLod)) {
                    pendingLodBuffers[targetLod] = CoolrayGltfTwinBuilder.buildGlbBuffer(targetLod)
                }
            }
        }
    }

    /**
     * Called once per rendered frame on the Filament/UI thread:
     * 1. Attaches pre-built LOD .glb buffers if ready.
     * 2. Pumps Filament ResourceLoader async texture/buffer uploads ONLY while still streaming.
     * 3. Uploads newly streamed progressive studio texture mipmaps cleanly.
     *
     * @return true if any scene entity, resource upload, or streamed texture changed this frame.
     */
    fun tickFrame(): Boolean {
        var didChange = false
        if (!isExternalMode) {
            val desired = activeLod
            val cached = cachedLodAssets[desired]
            if (cached == null) {
                val buf = pendingLodBuffers.remove(desired)
                if (buf != null) {
                    val created = assetLoader.createAsset(buf)
                    if (created != null) {
                        resourceLoadComplete = false
                        resourceLoader.asyncBeginLoad(created)
                        cachedLodAssets[desired] = created
                        detachActiveEntities()
                        attachAsset(created)
                        initialTwinLoaded = true
                        didChange = true
                    }
                }
            } else if (activeAsset !== cached) {
                detachActiveEntities()
                attachAsset(cached)
                initialTwinLoaded = true
                didChange = true
            }
        }

        val progress = if (!resourceLoadComplete && activeAsset != null) {
            resourceLoader.asyncUpdateLoad()
            val p = resourceLoader.asyncGetLoadProgress().coerceIn(0f, 1f)
            if (p >= 1f) {
                resourceLoadComplete = true
                Log.i("CoolrayGltfAssetLoader", "ResourceLoader finished (external=$isExternalMode, progress=$p)")
            }
            didChange = true
            p
        } else {
            1f
        }

        val readyTex = pendingTextureUpload.getAndSet(null)
        if (readyTex != null) {
            uploadStreamedStudioTexture(readyTex)
            didChange = true
        }

        if (didChange) {
            val asset = activeAsset
            telemetry = GltfAssetTelemetry(
                activeLod = activeLod,
                textureStreamProgress = max(progress, streamedTier.resolutionPx / 256f),
                streamedTextureTier = streamedTier,
                isExternalAsset = isExternalMode,
                assetLabel = externalDisplayName ?: "2026 Coolray Battle Digital Twin",
                entityCount = asset?.entities?.size ?: 0,
                articulatedNodeCount = nodeBindings.countBound()
            )
        }
        return didChange
    }

    private fun detachActiveEntities() {
        activeAsset?.let { prev ->
            scene.removeEntities(prev.entities)
        }
        activeAsset = null
    }

    private fun attachAsset(asset: FilamentAsset) {
        activeAsset = asset
        scene.addEntities(asset.entities)
        nodeBindings = resolveNodeBindings(asset)
        materialBindings = resolveMaterialBindings(asset)
        applyStudioTextureToFloorMaterials()
        assetGeneration += 1
    }

    private fun ensureExternalStudioFloorAdded() {
        val floor = studioFloorAsset ?: run {
            val created = assetLoader.createAsset(CoolrayGltfTwinBuilder.buildStudioFloorGlbBuffer()) ?: return
            val floorRes = ResourceLoader(engine, true)
            floorRes.loadResources(created)
            floorRes.destroy()
            val rm = engine.renderableManager
            for (entity in created.entities) {
                val ri = rm.getInstance(entity)
                if (ri != 0) {
                    val name = created.getName(entity).orEmpty()
                    rm.setCastShadows(ri, false)
                    rm.setReceiveShadows(ri, name == CoolrayGltfTwinBuilder.NODE_STUDIO_FLOOR || name == CoolrayGltfTwinBuilder.NODE_STUDIO_WALL)
                    if (name == CoolrayGltfTwinBuilder.NODE_STUDIO_SHADOW) {
                        rm.setPriority(ri, 5)
                    }
                }
            }
            studioFloorAsset = created
            created
        }
        scene.addEntities(floor.entities)
    }

    private fun removeExternalStudioFloorFromScene() {
        studioFloorAsset?.let { floor ->
            scene.removeEntities(floor.entities)
        }
    }

    private fun removeExternalDoorWindowsFromScene() {
        doorWindowsAsset?.let { winAsset ->
            scene.removeEntities(winAsset.entities)
        }
    }

    /**
     * Strips the static baked window glass primitive (#11) from Geely Coolray's 12-primitive door body meshes
     * (`Coolray_Door_FL_Body`, `Coolray_Door_FR_Body`, `Coolray_Door_RL_Body`, `Coolray_Door_RL_Body001`) in JSON
     * so our independent articulated 4-window glass meshes roll down cleanly with zero ghost/static pane overlap.
     */
    private fun patchExternalCoolrayDoorGlass(glbBytes: ByteArray): ByteArray {
        return runCatching {
            if (glbBytes.size < 28) return glbBytes
            val header = ByteBuffer.wrap(glbBytes, 0, 20).order(ByteOrder.LITTLE_ENDIAN)
            val magic = header.int
            val version = header.int
            val totalLen = header.int
            val jsonChunkLen = header.int
            val jsonType = header.int
            if (magic != 0x46546C67 || version != 2 || jsonType != 0x4E4F534A || 20 + jsonChunkLen > glbBytes.size) {
                return glbBytes
            }
            val jsonStr = String(glbBytes, 20, jsonChunkLen, Charsets.UTF_8)
            if (!jsonStr.contains("Coolray_Door_FL_Body")) return glbBytes

            val root = JSONObject(jsonStr)
            val meshes = root.optJSONArray("meshes") ?: return glbBytes
            val nodes = root.optJSONArray("nodes") ?: return glbBytes
            var modified = false
            val targetDoors = setOf(
                "Coolray_Door_FL_Body",
                "Coolray_Door_FR_Body",
                "Coolray_Door_RL_Body",
                "Coolray_Door_RL_Body001"
            )
            for (ni in 0 until nodes.length()) {
                val n = nodes.optJSONObject(ni) ?: continue
                val nName = n.optString("name")
                if (nName in targetDoors && n.has("mesh")) {
                    val mIdx = n.optInt("mesh", -1)
                    val mesh = if (mIdx in 0 until meshes.length()) meshes.optJSONObject(mIdx) else null
                    val prims = mesh?.optJSONArray("primitives")
                    if (prims != null && prims.length() == 12) {
                        prims.remove(11)
                        modified = true
                    }
                }
            }
            if (!modified) return glbBytes

            val newJsonRaw = root.toString().toByteArray(Charsets.UTF_8)
            val newJsonPaddedLen = (newJsonRaw.size + 3) and 3.inv()
            val tailOffset = 20 + jsonChunkLen
            val tailLen = totalLen.coerceAtMost(glbBytes.size) - tailOffset
            if (tailLen <= 0) return glbBytes

            val newTotalLen = 20 + newJsonPaddedLen + tailLen
            val out = ByteBuffer.allocate(newTotalLen).order(ByteOrder.LITTLE_ENDIAN)
            out.putInt(0x46546C67)
            out.putInt(2)
            out.putInt(newTotalLen)
            out.putInt(newJsonPaddedLen)
            out.putInt(0x4E4F534A)
            out.put(newJsonRaw)
            repeat(newJsonPaddedLen - newJsonRaw.size) { out.put(0x20.toByte()) }
            out.put(glbBytes, tailOffset, tailLen)
            out.array()
        }.getOrElse { glbBytes }
    }

    /**
     * Attaches independent real-contour curved Coolray door window glass meshes directly to the
     * 4 Coolray door entities (`Coolray_Door_FL`, `Coolray__Door_FR`, `Coolray_Door_RL`, `Coolray_Door_RL001`)
     * via Filament TransformManager parenting so each window tracks its door swing and rolls smoothly
     * down into the door pocket.
     */
    private fun attachDoorWindowsToExternalAsset(carAsset: FilamentAsset) {
        if (nodeBindings.driverDoorPivot == 0 || nodeBindings.passengerDoorPivot == 0) return
        val winAsset = assetLoader.createAsset(CoolrayGltfTwinBuilder.buildDoorWindowsGlbBuffer()) ?: return
        val winRes = ResourceLoader(engine, true)
        winRes.loadResources(winAsset)
        winRes.destroy()

        val tm = engine.transformManager
        val rm = engine.renderableManager

        val winFl = winAsset.getFirstEntityByName(CoolrayGltfTwinBuilder.NODE_EXT_WIN_FL)
        val winFr = winAsset.getFirstEntityByName(CoolrayGltfTwinBuilder.NODE_EXT_WIN_FR)
        val winRl = winAsset.getFirstEntityByName(CoolrayGltfTwinBuilder.NODE_EXT_WIN_RL)
        val winRr = winAsset.getFirstEntityByName(CoolrayGltfTwinBuilder.NODE_EXT_WIN_RR)

        val pairs = listOf(
            winFl to nodeBindings.driverDoorPivot,
            winFr to nodeBindings.passengerDoorPivot,
            winRl to nodeBindings.rearLeftDoorPivot,
            winRr to nodeBindings.rearRightDoorPivot
        )
        val updatedTransforms = nodeBindings.initialTransforms.toMutableMap()
        val glassFallbackMi = carAsset.instance.materialInstances.firstOrNull()
        val sharedGlassMi = glassFallbackMi?.let {
            createExternalPresetMaterialInstance(GeelyMaterialPreset.GLASS, it).also { created ->
                externalCustomMaterials.add(created)
            }
        }

        for ((winEntity, doorEntity) in pairs) {
            if (winEntity == 0 || doorEntity == 0) continue
            val winInst = tm.getInstance(winEntity)
            val doorInst = tm.getInstance(doorEntity)
            if (winInst != 0 && doorInst != 0) {
                tm.setParent(winInst, doorInst)
                val idMat = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
                tm.setTransform(winInst, idMat)
                updatedTransforms[winEntity] = idMat
            }
            val ri = rm.getInstance(winEntity)
            if (ri != 0) {
                rm.setCastShadows(ri, false)
                rm.setReceiveShadows(ri, true)
                rm.setPriority(ri, 6)
                if (sharedGlassMi != null) {
                    rm.setMaterialInstanceAt(ri, 0, sharedGlassMi)
                }
            }
        }

        doorWindowsAsset = winAsset
        scene.addEntities(winAsset.entities)
        nodeBindings = nodeBindings.copy(
            frontLeftWindow = if (winFl != 0) winFl else nodeBindings.frontLeftWindow,
            frontRightWindow = if (winFr != 0) winFr else nodeBindings.frontRightWindow,
            rearLeftWindow = if (winRl != 0) winRl else nodeBindings.rearLeftWindow,
            rearRightWindow = if (winRr != 0) winRr else nodeBindings.rearRightWindow,
            initialTransforms = updatedTransforms
        )
    }

    private fun clearExternalMaterialInstances() {
        for (mi in externalCustomMaterials) {
            runCatching { engine.destroyMaterialInstance(mi) }
        }
        externalCustomMaterials.clear()
    }

    private fun resolveNodeBindings(asset: FilamentAsset): ArticulatedNodeBindings {
        fun findAny(vararg candidates: String): Int {
            for (name in candidates) {
                val entity = asset.getFirstEntityByName(name)
                if (entity != 0) return entity
            }
            return 0
        }
        val driverDoor = findAny(CoolrayGltfTwinBuilder.NODE_DRIVER_DOOR_PIVOT, "DriverDoor", "Door_FL", "Coolray_Door_FL")
        val passengerDoor = findAny(CoolrayGltfTwinBuilder.NODE_PASSENGER_DOOR_PIVOT, "PassengerDoor", "Door_FR", "Coolray__Door_FR")
        val rearLeftDoor = findAny(CoolrayGltfTwinBuilder.NODE_REAR_LEFT_DOOR_PIVOT, "Coolray_Door_RL", "Door_RL")
        val rearRightDoor = findAny(CoolrayGltfTwinBuilder.NODE_REAR_RIGHT_DOOR_PIVOT, "Coolray_Door_RL001", "Coolray_Door_RR", "Door_RR")
        val tailgate = findAny(CoolrayGltfTwinBuilder.NODE_TAILGATE_PIVOT, "Coolray_Rear tailgate", "Coolray_Rear_tailgate", "Tailgate")
        val flWin = findAny(CoolrayGltfTwinBuilder.NODE_FL_WINDOW, "Window_FL")
        val frWin = findAny(CoolrayGltfTwinBuilder.NODE_FR_WINDOW, "Window_FR")
        val rlWin = findAny(CoolrayGltfTwinBuilder.NODE_RL_WINDOW, "Window_RL")
        val rrWin = findAny(CoolrayGltfTwinBuilder.NODE_RR_WINDOW, "Window_RR")
        val sunroof = findAny(CoolrayGltfTwinBuilder.NODE_SUNROOF_PIVOT, "PanoramicSunroof", "Sunroof", "Coolray_SunRoof_Front")
        val wheelFl = findAny(CoolrayGltfTwinBuilder.NODE_WHEEL_FL, "FrontLeftWheel")
        val wheelFr = findAny(CoolrayGltfTwinBuilder.NODE_WHEEL_FR, "FrontRightWheel")
        val wheelRl = findAny(CoolrayGltfTwinBuilder.NODE_WHEEL_RL, "RearLeftWheel")
        val wheelRr = findAny(CoolrayGltfTwinBuilder.NODE_WHEEL_RR, "RearRightWheel")

        val tm = engine.transformManager
        val initialTransforms = buildMap<Int, FloatArray> {
            for (entity in intArrayOf(
                driverDoor, passengerDoor, rearLeftDoor, rearRightDoor, tailgate,
                flWin, frWin, rlWin, rrWin, sunroof, wheelFl, wheelFr, wheelRl, wheelRr
            )) {
                if (entity == 0) continue
                val inst = tm.getInstance(entity)
                if (inst != 0) {
                    val mat = FloatArray(16)
                    tm.getTransform(inst, mat)
                    put(entity, mat)
                }
            }
        }
        return ArticulatedNodeBindings(
            rootEntity = asset.root,
            driverDoorPivot = driverDoor,
            passengerDoorPivot = passengerDoor,
            rearLeftDoorPivot = rearLeftDoor,
            rearRightDoorPivot = rearRightDoor,
            tailgatePivot = tailgate,
            frontLeftWindow = flWin,
            frontRightWindow = frWin,
            rearLeftWindow = rlWin,
            rearRightWindow = rrWin,
            sunroofPivot = sunroof,
            wheelFl = wheelFl,
            wheelFr = wheelFr,
            wheelRl = wheelRl,
            wheelRr = wheelRr,
            headlightBeams = findAny(CoolrayGltfTwinBuilder.NODE_HEADLIGHT_BEAMS),
            initialTransforms = initialTransforms
        )
    }

    private fun resolveMaterialBindings(asset: FilamentAsset): VehicleMaterialBindings {
        val allInstances = asset.instance.materialInstances
        val paint = mutableListOf<MaterialInstance>()
        val caliper = mutableListOf<MaterialInstance>()
        val wheelRim = mutableListOf<MaterialInstance>()
        val hlLed = mutableListOf<MaterialInstance>()
        val hlBeam = mutableListOf<MaterialInstance>()
        val tailLed = mutableListOf<MaterialInstance>()
        val floor = mutableListOf<MaterialInstance>()
        val shadow = mutableListOf<MaterialInstance>()
        val wall = mutableListOf<MaterialInstance>()
        val soffit = mutableListOf<MaterialInstance>()
        val ring = mutableListOf<MaterialInstance>()

        fun scanInstances(instances: Array<MaterialInstance>) {
            for (mi in instances) {
                val n = mi.name.takeIf { it.isNotBlank() } ?: continue
                when {
                    n.equals(CoolrayGltfTwinBuilder.MAT_PAINT_PRIMARY, ignoreCase = true) ||
                        n.contains("paint", ignoreCase = true) -> paint.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_CALIPER_ACCENT, ignoreCase = true) ||
                        n.contains("caliper", ignoreCase = true) -> caliper.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_ALLOY_RIM, ignoreCase = true) -> wheelRim.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_HEADLIGHT_LED, ignoreCase = true) -> hlLed.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_HEADLIGHT_BEAM, ignoreCase = true) -> hlBeam.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_TAILLIGHT_LED, ignoreCase = true) -> tailLed.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_STUDIO_FLOOR, ignoreCase = true) -> floor.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_STUDIO_SHADOW, ignoreCase = true) -> shadow.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_STUDIO_WALL, ignoreCase = true) -> wall.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_STUDIO_SOFFIT, ignoreCase = true) -> soffit.add(mi)
                    n.equals(CoolrayGltfTwinBuilder.MAT_STUDIO_RING, ignoreCase = true) -> ring.add(mi)
                }
            }
        }
        scanInstances(allInstances)
        if (isExternalMode) {
            studioFloorAsset?.instance?.materialInstances?.let { scanInstances(it) }
        }
        return VehicleMaterialBindings(
            paintPrimary = paint,
            caliperAccent = caliper,
            wheelRim = wheelRim,
            headlightLed = hlLed,
            headlightBeam = hlBeam,
            taillightLed = tailLed,
            studioFloor = floor,
            studioShadow = shadow,
            studioWall = wall,
            studioSoffit = soffit,
            studioRing = ring
        )
    }

    private fun normalizeExternalTransform(asset: FilamentAsset) {
        val box = asset.boundingBox
        val half = box.halfExtent
        val center = box.center
        val maxExtent = max(half[0], max(half[1], half[2])).coerceAtLeast(0.01f)
        val uniformScale = 2.15f / maxExtent
        // Geely pack faces -X with length along X; rotate +90 deg around Y to align front to +Z.
        val needsYaw90ToPlusZ = half[0] > half[2] * 1.25f

        val tm = engine.transformManager
        val rootInst = tm.getInstance(asset.root)
        Log.i(
            "CoolrayGltfAssetLoader",
            "normalizeExternalTransform center=(${center[0]}, ${center[1]}, ${center[2]}) " +
                "half=(${half[0]}, ${half[1]}, ${half[2]}) scale=$uniformScale yaw90=$needsYaw90ToPlusZ rootInst=$rootInst"
        )
        if (rootInst != 0) {
            val existingRoot = FloatArray(16)
            tm.getTransform(rootInst, existingRoot)

            val normMat = FloatArray(16)
            Matrix.setIdentityM(normMat, 0)
            // Ground tires flush onto the -0.595f studio floor
            Matrix.translateM(normMat, 0, 0f, -0.595f + half[1] * uniformScale, 0f)
            Matrix.scaleM(normMat, 0, uniformScale, uniformScale, uniformScale)
            if (needsYaw90ToPlusZ) {
                Matrix.rotateM(normMat, 0, 90f, 0f, 1f, 0f)
            }
            Matrix.translateM(normMat, 0, -center[0], -center[1], -center[2])

            val combined = FloatArray(16)
            Matrix.multiplyMM(combined, 0, normMat, 0, existingRoot, 0)
            tm.setTransform(rootInst, combined)
        }
    }

    /**
     * Creates dedicated per-preset PBR MaterialInstances via Filament's UbershaderProvider
     * (with clearcoat, double-sided rendering for negatively-scaled Door_FR mirrors, and
     * translucent automotive glass) and binds every primitive individually so default instances
     * are never overwritten across parts.
     */
    private fun applyExternalPbrMaterialMapping(asset: FilamentAsset) {
        val instances = asset.instance.materialInstances
        val hasRealNamedMaterials = instances.size > 1 && instances.any {
            val n = it.name
            n.isNotBlank() &&
                !n.equals("DefaultMaterial", ignoreCase = true) &&
                !n.equals("default", ignoreCase = true)
        }
        if (hasRealNamedMaterials) return

        val fallbackBaseMi = instances.firstOrNull() ?: return
        val presetCache = HashMap<GeelyMaterialPreset, MaterialInstance>(18)

        fun getOrCreatePresetMi(preset: GeelyMaterialPreset): MaterialInstance {
            presetCache[preset]?.let { return it }
            val created = createExternalPresetMaterialInstance(preset, fallbackBaseMi)
            presetCache[preset] = created
            externalCustomMaterials.add(created)
            return created
        }

        val rm = engine.renderableManager
        for (entity in asset.entities) {
            val nodeName = asset.getName(entity) ?: continue
            if (nodeName.isBlank()) continue
            val ri = rm.getInstance(entity)
            if (ri == 0) continue
            val primCount = rm.getPrimitiveCount(ri)
            var castsShadow = false
            for (primIdx in 0 until primCount) {
                val preset = GeelyCoolrayMaterialClassifier.classify(nodeName, primIdx)
                if (!preset.isTransparent) castsShadow = true
                val mi = getOrCreatePresetMi(preset)
                rm.setMaterialInstanceAt(ri, primIdx, mi)
            }
            rm.setCastShadows(ri, castsShadow)
            rm.setReceiveShadows(ri, true)
        }

        // Wire painted panels, calipers, wheel rims, and LED optics into VehicleMaterialBindings
        materialBindings = materialBindings.copy(
            paintPrimary = listOfNotNull(presetCache[GeelyMaterialPreset.PAINT]),
            caliperAccent = listOfNotNull(presetCache[GeelyMaterialPreset.CALIPER]),
            wheelRim = listOfNotNull(presetCache[GeelyMaterialPreset.WHEEL]),
            headlightLed = listOfNotNull(presetCache[GeelyMaterialPreset.HEAD]),
            taillightLed = listOfNotNull(presetCache[GeelyMaterialPreset.TAIL]),
            lightStripLed = listOfNotNull(presetCache[GeelyMaterialPreset.STRIP])
        )
    }

    private fun createExternalPresetMaterialInstance(
        preset: GeelyMaterialPreset,
        fallbackBaseMi: MaterialInstance
    ): MaterialInstance {
        val name = "geely_${preset.name.lowercase()}"
        val uvMap = IntArray(8)
        val primaryKey = MaterialProvider.MaterialKey().apply {
            doubleSided = true
            hasClearCoat = preset.clearCoat > 0f
            alphaMode = if (preset.isTransparent) 2 else 0
            constrainMaterial(uvMap)
        }
        var mi = runCatching {
            materialProvider.createMaterialInstance(primaryKey, uvMap, name, null)
        }.getOrNull()

        if (mi == null && preset.isTransparent && preset.clearCoat > 0f) {
            val noCoatUv = IntArray(8)
            val glassFallbackKey = MaterialProvider.MaterialKey().apply {
                doubleSided = true
                hasClearCoat = false
                alphaMode = 2
                constrainMaterial(noCoatUv)
            }
            mi = runCatching {
                materialProvider.createMaterialInstance(glassFallbackKey, noCoatUv, name, null)
            }.getOrNull()
        }

        val resolved = mi ?: MaterialInstance.duplicate(fallbackBaseMi, name)
        if (mi == null) {
            Log.w("CoolrayGltfAssetLoader", "UbershaderProvider returned null for $name; using duplicated default MaterialInstance")
        }
        runCatching {
            resolved.setDoubleSided(true)
            resolved.setCullingMode(Material.CullingMode.NONE)
        }

        val c = preset.baseColor
        runCatching {
            if (resolved.material.hasParameter("baseColorFactor")) {
                resolved.setParameter("baseColorFactor", c[0], c[1], c[2], c[3])
            }
            if (resolved.material.hasParameter("metallicFactor")) {
                resolved.setParameter("metallicFactor", preset.metallic)
            }
            if (resolved.material.hasParameter("roughnessFactor")) {
                resolved.setParameter("roughnessFactor", preset.roughness)
            }
            if (preset.clearCoat > 0f && resolved.material.hasParameter("clearCoatFactor")) {
                resolved.setParameter("clearCoatFactor", preset.clearCoat)
            }
            if (preset.clearCoat > 0f && resolved.material.hasParameter("clearCoatRoughnessFactor")) {
                resolved.setParameter("clearCoatRoughnessFactor", preset.clearCoatRoughness)
            }
            preset.emissiveRgb?.let { em ->
                if (resolved.material.hasParameter("emissiveFactor")) {
                    resolved.setParameter("emissiveFactor", em[0] * 0.25f, em[1] * 0.25f, em[2] * 0.25f)
                }
            }
        }
        return resolved
    }

    /**
     * Streams procedural brushed-obsidian radial studio turntable textures progressively
     * (64x64 -> 256x256 -> 512x512) off the main thread so startup frame latency stays <16ms.
     */
    private fun startProgressiveTextureStreaming() {
        streamJob?.cancel()
        streamJob = loaderScope.launch {
            for ((idx, tier) in StreamedTextureTier.entries.withIndex()) {
                if (idx > 0) kotlinx.coroutines.delay(450L)
                val rgba = withContext(Dispatchers.Default) {
                    generateProceduralStudioFloorTexture(tier.resolutionPx)
                }
                pendingTextureUpload.set(PendingTexturePixels(tier, rgba))
            }
        }
    }

    private fun uploadStreamedStudioTexture(payload: PendingTexturePixels) {
        val size = payload.tier.resolutionPx
        val texture = Texture.Builder()
            .width(size)
            .height(size)
            .levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .build(engine)

        val descriptor = Texture.PixelBufferDescriptor(
            payload.rgbaBytes,
            Texture.Format.RGBA,
            Texture.Type.UBYTE
        )
        texture.setImage(engine, 0, descriptor)

        val previousShadow = activeShadowTexture
        val shadowTex = Texture.Builder()
            .width(size)
            .height(size)
            .levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.RGBA8)
            .build(engine)
        val shadowBuf = generateContactShadowTexture(size)
        shadowTex.setImage(
            engine,
            0,
            Texture.PixelBufferDescriptor(shadowBuf, Texture.Format.RGBA, Texture.Type.UBYTE)
        )
        activeShadowTexture = shadowTex

        val previous = activeStudioTexture
        activeStudioTexture = texture
        streamedTier = payload.tier
        applyStudioTextureToFloorMaterials()
        if (previous != null) {
            engine.destroyTexture(previous)
        }
        if (previousShadow != null) {
            engine.destroyTexture(previousShadow)
        }
    }

    private fun applyStudioTextureToFloorMaterials() {
        val sampler = TextureSampler(
            TextureSampler.MinFilter.LINEAR,
            TextureSampler.MagFilter.LINEAR,
            TextureSampler.WrapMode.CLAMP_TO_EDGE
        )
        activeStudioTexture?.let { tex ->
            for (mi in materialBindings.studioFloor) {
                try {
                    if (mi.material.hasParameter("baseColorMap")) {
                        mi.setParameter("baseColorMap", tex, sampler)
                    }
                } catch (_: Throwable) {
                }
            }
        }
        activeShadowTexture?.let { shadowTex ->
            for (mi in materialBindings.studioShadow) {
                try {
                    if (mi.material.hasParameter("baseColorMap")) {
                        mi.setParameter("baseColorMap", shadowTex, sampler)
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun generateContactShadowTexture(size: Int): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(size * size * 4)
        val half = size * 0.5f
        // Four tire contact centers in normalized shadow plane UV (-1..+1, halfW=2.3m, halfD=3.1m)
        val wheelX = 0.34f
        val wheelFrontZ = 0.43f
        val wheelRearZ = -0.45f
        for (y in 0 until size) {
            val nz = (y - half) / half
            for (x in 0 until size) {
                val nx = (x - half) / half
                // Broad underbody soft ambient shadow
                val ux = abs(nx) / 0.39f
                val uz = abs(nz) / 0.64f
                val underbodyAlpha = 0.72f * exp((-(ux * ux + uz * uz) / 0.62f).toDouble()).toFloat()
                // Crisp dark tire contact patches for all 4 wheels
                var tireAlpha = 0f
                for (sx in floatArrayOf(-wheelX, wheelX)) {
                    for (sz in floatArrayOf(wheelFrontZ, wheelRearZ)) {
                        val dx = (nx - sx) / 0.085f
                        val dz = (nz - sz) / 0.145f
                        val d2 = dx * dx + dz * dz
                        val t = 0.94f * exp((-d2 / 0.55f).toDouble()).toFloat()
                        if (t > tireAlpha) tireAlpha = t
                    }
                }
                val alpha = max(underbodyAlpha, tireAlpha).coerceIn(0f, 0.94f)
                buf.put(0)
                buf.put(0)
                buf.put(0)
                buf.put((alpha * 255f).toInt().toByte())
            }
        }
        buf.flip()
        return buf
    }

    private fun generateProceduralStudioFloorTexture(size: Int): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(size * size * 4)
        val half = size * 0.5f
        for (y in 0 until size) {
            val ny = (y - half) / half
            for (x in 0 until size) {
                val nx = (x - half) / half
                val r = hypot(nx.toDouble(), ny.toDouble()).toFloat()
                // Radial spotlight pool around vehicle + subtle architectural turntable rings + seamless horizon fade
                val t = (1f - (r / 0.96f).coerceIn(0f, 1f))
                val smoothRadial = t * t * (3f - 2f * t)
                val ringDistOuter = abs(r - 0.24f)
                val ringDistInner = abs(r - 0.19f)
                val turntableRing = if (ringDistOuter < 0.0045f || ringDistInner < 0.0025f) 1.07f else 1.0f
                val grain = ((sin((x * 12.9898 + y * 78.233)) * 43758.5453) % 1.0).toFloat() * 0.010f
                val luma = ((0.14f + smoothRadial * 0.78f) * turntableRing + grain).coerceIn(0f, 1f)
                buf.put((luma * 0.95f * 255f).toInt().toByte())
                buf.put((luma * 0.97f * 255f).toInt().toByte())
                buf.put((luma * 255f).toInt().toByte())
                buf.put(255.toByte())
            }
        }
        buf.flip()
        return buf
    }

    fun destroy() {
        streamJob?.cancel()
        lodBuildJob?.cancel()
        loaderScope.cancel()
        detachActiveEntities()
        removeExternalDoorWindowsFromScene()
        removeExternalStudioFloorFromScene()
        // Wait: destroy every FilamentAsset (and its Renderables) BEFORE destroying
        // custom MaterialInstances so Filament's native teardown precondition never panics.
        doorWindowsAsset?.let { assetLoader.destroyAsset(it) }
        doorWindowsAsset = null
        externalAsset?.let { assetLoader.destroyAsset(it) }
        externalAsset = null
        studioFloorAsset?.let { assetLoader.destroyAsset(it) }
        studioFloorAsset = null
        cachedLodAssets.values.forEach { assetLoader.destroyAsset(it) }
        cachedLodAssets.clear()
        clearExternalMaterialInstances()
        pendingLodBuffers.clear()
        activeStudioTexture?.let { engine.destroyTexture(it) }
        activeStudioTexture = null
        activeShadowTexture?.let { engine.destroyTexture(it) }
        activeShadowTexture = null
        resourceLoader.destroy()
        assetLoader.destroy()
        materialProvider.destroyMaterials()
        materialProvider.destroy()
    }
}
