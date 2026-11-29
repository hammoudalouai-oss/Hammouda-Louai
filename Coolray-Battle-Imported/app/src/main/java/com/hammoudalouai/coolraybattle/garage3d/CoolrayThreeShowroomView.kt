package com.hammoudalouai.coolraybattle.garage3d

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.FileInputStream
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicInteger

/**
 * Process-scoped lifecycle instrumentation for the Three.js WebGL2 showroom surface.
 * Allows verifying single initialization and zero reload across launcher navigation.
 */
object CoolrayRendererLifecycleTracker {
    private const val TAG = "CoolrayRendererLifecycle"

    val webViewCreatedCount = AtomicInteger(0)
    val webViewDestroyedCount = AtomicInteger(0)
    val engineReadyCount = AtomicInteger(0)
    val packLoadCount = AtomicInteger(0)
    val stagePausedCount = AtomicInteger(0)
    val stageResumedCount = AtomicInteger(0)
    val filamentCreatedCount = AtomicInteger(0)
    val filamentDestroyedCount = AtomicInteger(0)
    val filamentGlbLoadCount = AtomicInteger(0)
    val filamentPausedCount = AtomicInteger(0)
    val filamentResumedCount = AtomicInteger(0)

    fun recordWebViewCreated() {
        val c = webViewCreatedCount.incrementAndGet()
        Log.i(TAG, "webViewCreated count=$c")
    }

    fun recordWebViewDestroyed() {
        val c = webViewDestroyedCount.incrementAndGet()
        Log.i(TAG, "webViewDestroyed count=$c")
    }

    fun recordEngineReady() {
        val c = engineReadyCount.incrementAndGet()
        Log.i(TAG, "engineReady count=$c")
    }

    fun recordPackLoad(version: Int) {
        val c = packLoadCount.incrementAndGet()
        Log.i(TAG, "packLoad version=$version count=$c")
    }

    fun recordStagePaused() {
        val c = stagePausedCount.incrementAndGet()
        Log.i(TAG, "stagePaused count=$c")
    }

    fun recordStageResumed() {
        val c = stageResumedCount.incrementAndGet()
        Log.i(TAG, "stageResumed count=$c")
    }

    fun recordFilamentCreated() {
        val c = filamentCreatedCount.incrementAndGet()
        Log.i(TAG, "filamentCreated count=$c")
    }

    fun recordFilamentDestroyed() {
        val c = filamentDestroyedCount.incrementAndGet()
        Log.i(TAG, "filamentDestroyed count=$c")
    }

    fun recordFilamentGlbLoad(name: String) {
        val c = filamentGlbLoadCount.incrementAndGet()
        Log.i(TAG, "filamentGlbLoad name=$name count=$c")
    }

    fun recordFilamentPaused() {
        val c = filamentPausedCount.incrementAndGet()
        Log.i(TAG, "filamentPaused count=$c")
    }

    fun recordFilamentResumed() {
        val c = filamentResumedCount.incrementAndGet()
        Log.i(TAG, "filamentResumed count=$c")
    }

    fun resetForTest() {
        webViewCreatedCount.set(0)
        webViewDestroyedCount.set(0)
        engineReadyCount.set(0)
        packLoadCount.set(0)
        stagePausedCount.set(0)
        stageResumedCount.set(0)
    }
}

/**
 * Live state reported back from the Three.js WebGL2 2026 Geely Coolray Battle showroom engine.
 */
data class ThreeShowroomLiveState(
    val engineReady: Boolean = false,
    val carLoaded: Boolean = false,
    val doorFL: Boolean = false,
    val doorFR: Boolean = false,
    val doorRL: Boolean = false,
    val doorRR: Boolean = false,
    val hasDoorFL: Boolean = false,
    val hasDoorFR: Boolean = false,
    val hasDoorRL: Boolean = false,
    val hasDoorRR: Boolean = false,
    val tailgateOpen: Boolean = false,
    val sunroofOpen: Boolean = false,
    val hasTailgateClips: Boolean = false,
    val hasSunroofClips: Boolean = false,
    val headlightsOn: Boolean = false,
    val taillightsOn: Boolean = false,
    val stripsOn: Boolean = false,
    val autoOrbit: Boolean = false,
    val envKey: String = "studio",
    val paintHex: Int = 0xF2F2EF,
    val paintName: String = "Bolt White",
    val geelyTexturesOn: Boolean = true,
    val bakedAoOn: Boolean = false,
    val editMode: Boolean = false,
    val fps: Int = 60,
    val lastLog: String = ""
)

/**
 * Official 2026 Geely Coolray Battle paint presets matching the interactive 3D showroom.
 */
enum class CoolrayPaintSwatch(val label: String, val hex: Int) {
    BOLT_WHITE("Bolt White", 0xF2F2EF),
    SILKY_SILVER("Silky Silver", 0xC4C7CB),
    BLUR_GRAY("Blur Gray", 0x7B838C),
    FIREBLAST_RED("Fireblast Red", 0xC8102E),
    VOLTAIC_TEAL("Voltaic Teal", 0x1F7C7E),
    PURPLE_PRISM("Purple Prism", 0x5A3A8E)
}

/**
 * Imperative controller for driving the Three.js Coolray Battle 3D WebGL2 Showroom from Compose UI.
 */
@Stable
class CoolrayThreeShowroomController {
    internal var webView: WebView? = null
    private var pendingCalls = ArrayDeque<String>()

    var liveState by mutableStateOf(ThreeShowroomLiveState())
        internal set

    var fps by mutableIntStateOf(60)
        internal set

    var inspectorVisible by mutableStateOf(false)
        internal set

    internal fun attach(wv: WebView) {
        webView = wv
    }

    internal fun detach() {
        webView = null
        pendingCalls.clear()
    }

    internal fun flushPending() {
        val wv = webView ?: return
        while (pendingCalls.isNotEmpty()) {
            val js = pendingCalls.removeFirst()
            wv.post { wv.evaluateJavascript(js, null) }
        }
    }

    private fun eval(js: String) {
        val wv = webView
        if (wv != null && liveState.engineReady) {
            wv.post { wv.evaluateJavascript(js, null) }
        } else {
            if (pendingCalls.size > 32) pendingCalls.removeFirst()
            pendingCalls.addLast(js)
        }
    }

    fun loadPack(version: Int) = eval("window.CoolrayBridge?.loadFromAndroidPack($version);")
    fun togglePart(feature: String) = eval("window.CoolrayBridge?.togglePart('$feature');")
    fun setPart(feature: String, open: Boolean) = eval("window.CoolrayBridge?.setPart('$feature', $open);")
    fun openAll() = eval("window.CoolrayBridge?.openAll();")
    fun closeAll() = eval("window.CoolrayBridge?.closeAll();")
    fun toggleLight(kind: String) = eval("window.CoolrayBridge?.toggleLight('$kind');")
    fun setLight(kind: String, on: Boolean) = eval("window.CoolrayBridge?.setLight('$kind', $on);")
    fun setPaint(hex: Int, name: String) {
        val safeName = name.replace("'", "\\'")
        eval("window.CoolrayBridge?.setPaint(${hex and 0xFFFFFF}, '$safeName');")
    }
    fun setEnv(envKey: String) = eval("window.CoolrayBridge?.setEnv('$envKey');")
    fun setCamera(preset: CameraPreset) {
        val name = when (preset) {
            CameraPreset.THREE_QUARTER -> "Hero"
            CameraPreset.FRONT -> "Front"
            CameraPreset.FRONT_LEFT -> "Hero"
            CameraPreset.FRONT_RIGHT -> "Hero"
            CameraPreset.SIDE -> "Side"
            CameraPreset.REAR_LEFT -> "Rear"
            CameraPreset.REAR_RIGHT -> "Rear"
            CameraPreset.REAR -> "Rear"
            CameraPreset.TOP -> "Top"
            CameraPreset.ROOF -> "Sunroof"
        }
        eval("window.CoolrayBridge?.setCamera('$name');")
    }
    fun setAutoRotate(enabled: Boolean) = eval("window.CoolrayBridge?.setAutoRotate($enabled);")
    fun setTextures(geelyOn: Boolean, bakedAoOn: Boolean) =
        eval("window.CoolrayBridge?.setTextures($geelyOn, $bakedAoOn);")

    fun setInspectorOpen(visible: Boolean) {
        inspectorVisible = visible
        eval("window.CoolrayBridge?.setInspectorVisible($visible);")
    }

    fun setStageVisible(visible: Boolean) {
        eval("window.CoolrayBridge?.setStageVisible($visible);")
    }
}

fun ShowroomLighting.toThreeEnvKey(): String = when (this) {
    ShowroomLighting.BATTLE_STUDIO -> "studio"
    ShowroomLighting.OBSIDIAN -> "garage"
    ShowroomLighting.TOURING -> "outdoor"
    ShowroomLighting.DAYLIGHT_STUDIO -> "outdoor"
}

/**
 * Hardware-accelerated Android WebGL2 Three.js 2026 Geely Coolray Battle 3D Showroom surface.
 * Streams the user's persisted .zip / .glb / .basis assets directly from app-private storage
 * over a local HTTPS virtual host (`https://appassets.androidplatform.net`) with zero Base64 overhead.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun CoolrayThreeShowroomView(
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    controller: CoolrayThreeShowroomController,
    selectedCamera: CameraPreset,
    lighting: ShowroomLighting,
    autoOrbit: Boolean,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsVisible by rememberUpdatedState(isVisible)
    var engineReadySignal by remember { mutableIntStateOf(0) }
    var lastLoadedPackVersion by remember { mutableIntStateOf(-1) }

    LaunchedEffect(assetPackState.version, assetPackState.isInstalled, engineReadySignal) {
        if (engineReadySignal > 0 && assetPackState.isInstalled && assetPackState.version != lastLoadedPackVersion) {
            lastLoadedPackVersion = assetPackState.version
            CoolrayRendererLifecycleTracker.recordPackLoad(assetPackState.version)
            controller.loadPack(assetPackState.version)
        }
    }

    LaunchedEffect(selectedCamera, engineReadySignal) {
        if (engineReadySignal > 0) {
            controller.setCamera(selectedCamera)
        }
    }

    LaunchedEffect(lighting, engineReadySignal) {
        if (engineReadySignal > 0) {
            controller.setEnv(lighting.toThreeEnvKey())
        }
    }

    LaunchedEffect(autoOrbit, engineReadySignal) {
        if (engineReadySignal > 0) {
            controller.setAutoRotate(autoOrbit)
        }
    }

    val webViewHolder = remember { arrayOfNulls<WebView>(1) }
    var lastAppliedVisibility by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(isVisible, engineReadySignal) {
        val wv = webViewHolder[0]
        if (lastAppliedVisibility != isVisible) {
            lastAppliedVisibility = isVisible
            if (isVisible) {
                wv?.visibility = View.VISIBLE
                wv?.onResume()
                controller.setStageVisible(true)
                CoolrayRendererLifecycleTracker.recordStageResumed()
            } else {
                controller.setStageVisible(false)
                wv?.onPause()
                wv?.visibility = View.INVISIBLE
                CoolrayRendererLifecycleTracker.recordStagePaused()
            }
        } else if (isVisible && engineReadySignal > 0) {
            controller.setStageVisible(true)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewHolder[0] ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (currentIsVisible) {
                    wv.visibility = View.VISIBLE
                    wv.onResume()
                    controller.setStageVisible(true)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    controller.setStageVisible(false)
                    wv.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.detach()
            webViewHolder[0]?.apply {
                stopLoading()
                removeJavascriptInterface("AndroidCoolray")
                destroy()
                CoolrayRendererLifecycleTracker.recordWebViewDestroyed()
            }
            webViewHolder[0] = null
        }
    }

    AndroidView(
        modifier = modifier,
        update = { webView ->
            val targetVis = if (isVisible) View.VISIBLE else View.INVISIBLE
            if (webView.visibility != targetVis) {
                webView.visibility = targetVis
            }
        },
        factory = { context ->
            CoolrayRendererLifecycleTracker.recordWebViewCreated()
            WebView(context).apply {
                webViewHolder[0] = this
                setBackgroundColor(AndroidColor.parseColor("#0A0A0A"))
                setLayerType(View.LAYER_TYPE_HARDWARE, null)

                // Prevent parent scroll containers from stealing 3D orbit / pinch gestures
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN ->
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    mediaPlaybackRequiresUserGesture = false
                    cacheMode = WebSettings.LOAD_DEFAULT
                }

                val jsBridge = object {
                    @JavascriptInterface
                    fun onEngineReady(ignored: String) {
                        post {
                            CoolrayRendererLifecycleTracker.recordEngineReady()
                            controller.liveState = controller.liveState.copy(engineReady = true)
                            engineReadySignal += 1
                            controller.flushPending()
                        }
                    }

                    @JavascriptInterface
                    fun onStateChanged(jsonStr: String) {
                        post {
                            runCatching {
                                val j = JSONObject(jsonStr)
                                controller.liveState = controller.liveState.copy(
                                    engineReady = true,
                                    carLoaded = j.optBoolean("carLoaded", false),
                                    doorFL = j.optBoolean("doorFL", false),
                                    doorFR = j.optBoolean("doorFR", false),
                                    doorRL = j.optBoolean("doorRL", false),
                                    doorRR = j.optBoolean("doorRR", false),
                                    hasDoorFL = j.optBoolean("hasDoorFL", false),
                                    hasDoorFR = j.optBoolean("hasDoorFR", false),
                                    hasDoorRL = j.optBoolean("hasDoorRL", false),
                                    hasDoorRR = j.optBoolean("hasDoorRR", false),
                                    tailgateOpen = j.optBoolean("tailgateOpen", false),
                                    sunroofOpen = j.optBoolean("sunroofOpen", false),
                                    hasTailgateClips = j.optBoolean("hasTailgateClips", false),
                                    hasSunroofClips = j.optBoolean("hasSunroofClips", false),
                                    headlightsOn = j.optBoolean("headlightsOn", false),
                                    taillightsOn = j.optBoolean("taillightsOn", false),
                                    stripsOn = j.optBoolean("stripsOn", false),
                                    autoOrbit = j.optBoolean("autoOrbit", false),
                                    envKey = j.optString("envKey", "studio"),
                                    paintHex = j.optInt("paintHex", 0xF2F2EF),
                                    paintName = j.optString("paintName", "Bolt White"),
                                    geelyTexturesOn = j.optBoolean("geelyTexturesOn", true),
                                    bakedAoOn = j.optBoolean("bakedAoOn", false),
                                    editMode = j.optBoolean("editMode", false)
                                )
                            }
                        }
                    }

                    @JavascriptInterface
                    fun onFps(fpsStr: String) {
                        val parsed = fpsStr.toIntOrNull() ?: return
                        post {
                            if (controller.fps != parsed) {
                                controller.fps = parsed
                            }
                        }
                    }

                    @JavascriptInterface
                    fun onLog(message: String) {
                        post {
                            controller.liveState = controller.liveState.copy(lastLog = message)
                        }
                    }

                    @JavascriptInterface
                    fun onInspectorClosed(ignored: String) {
                        post {
                            controller.inspectorVisible = false
                        }
                    }
                }

                addJavascriptInterface(jsBridge, "AndroidCoolray")
                webChromeClient = WebChromeClient()

                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val uri = request?.url ?: return super.shouldInterceptRequest(view, request)
                        if (uri.host != VIRTUAL_HOST) {
                            return super.shouldInterceptRequest(view, request)
                        }
                        val path = uri.path ?: return null
                        val corsHeaders = mapOf(
                            "Access-Control-Allow-Origin" to "https://$VIRTUAL_HOST",
                            "Cache-Control" to "no-store"
                        )

                        return when {
                            path == "/assets/coolray_showroom_engine.html" -> {
                                runCatching {
                                    val stream = context.assets.open("coolray_showroom_engine.html")
                                    WebResourceResponse("text/html", "UTF-8", 200, "OK", corsHeaders, stream)
                                }.getOrNull()
                            }

                            path.startsWith("/assets/vendor/") -> {
                                val relPath = path.removePrefix("/assets/")
                                if (relPath.contains("..")) {
                                    WebResourceResponse(
                                        "text/plain",
                                        "UTF-8",
                                        403,
                                        "Forbidden",
                                        corsHeaders,
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                } else {
                                    runCatching {
                                        val stream = context.assets.open(relPath)
                                        val mime = when {
                                            relPath.endsWith(".js", ignoreCase = true) ||
                                                relPath.endsWith(".mjs", ignoreCase = true) -> "application/javascript"
                                            relPath.endsWith(".wasm", ignoreCase = true) -> "application/wasm"
                                            relPath.endsWith(".css", ignoreCase = true) -> "text/css"
                                            relPath.endsWith(".json", ignoreCase = true) -> "application/json"
                                            else -> "application/octet-stream"
                                        }
                                        val encoding = if (mime == "application/wasm" || mime == "application/octet-stream") null else "UTF-8"
                                        WebResourceResponse(
                                            mime,
                                            encoding,
                                            200,
                                            "OK",
                                            mapOf(
                                                "Access-Control-Allow-Origin" to "https://$VIRTUAL_HOST",
                                                "Cache-Control" to "max-age=86400"
                                            ),
                                            stream
                                        )
                                    }.getOrElse {
                                        WebResourceResponse(
                                            "text/plain",
                                            "UTF-8",
                                            404,
                                            "Not Found",
                                            corsHeaders,
                                            ByteArrayInputStream(ByteArray(0))
                                        )
                                    }
                                }
                            }

                            path == "/coolray-pack/manifest.json" -> {
                                val bytes = assetPackManager.buildManifestJson().toByteArray(Charsets.UTF_8)
                                WebResourceResponse(
                                    "application/json",
                                    "UTF-8",
                                    200,
                                    "OK",
                                    corsHeaders,
                                    ByteArrayInputStream(bytes)
                                )
                            }

                            path.startsWith("/coolray-pack/files/") -> {
                                val encodedName = path.removePrefix("/coolray-pack/files/")
                                val decodedName = runCatching {
                                    URLDecoder.decode(encodedName, "UTF-8")
                                }.getOrDefault(encodedName)
                                val file = assetPackManager.getPackFile(decodedName)
                                if (file != null) {
                                    val mime = if (file.name.endsWith(".glb", ignoreCase = true)) {
                                        "model/gltf-binary"
                                    } else {
                                        "application/octet-stream"
                                    }
                                    WebResourceResponse(
                                        mime,
                                        null,
                                        200,
                                        "OK",
                                        corsHeaders,
                                        FileInputStream(file)
                                    )
                                } else {
                                    WebResourceResponse(
                                        "text/plain",
                                        "UTF-8",
                                        404,
                                        "Not Found",
                                        corsHeaders,
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                }
                            }

                            else -> super.shouldInterceptRequest(view, request)
                        }
                    }
                }

                controller.attach(this)
                loadUrl("https://$VIRTUAL_HOST/assets/coolray_showroom_engine.html")
            }
        }
    )
}

private const val VIRTUAL_HOST = "appassets.androidplatform.net"
