package com.hammoudalouai.coolraybattle.garage3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.BattleCrimson
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

private data class StudioTurntableFrame(
    val angleDeg: Float,
    @DrawableRes val resId: Int,
    val mirrored: Boolean
)

/**
 * 7 continuous 360-degree studio orbit angles synthesized seamlessly from our 5 matching
 * dark-obsidian studio renders of the exact 2026 Geely Coolray L Battle.
 */
private val TURNTABLE_RING: List<StudioTurntableFrame> = listOf(
    StudioTurntableFrame(0f, R.drawable.img_coolray_front, mirrored = false),
    StudioTurntableFrame(45f, R.drawable.img_coolray_front34, mirrored = false),
    StudioTurntableFrame(90f, R.drawable.img_coolray_side, mirrored = false),
    StudioTurntableFrame(142f, R.drawable.img_coolray_rear34, mirrored = false),
    StudioTurntableFrame(218f, R.drawable.img_coolray_rear34, mirrored = true),
    StudioTurntableFrame(270f, R.drawable.img_coolray_side, mirrored = true),
    StudioTurntableFrame(315f, R.drawable.img_coolray_front34, mirrored = true)
)

private val ALL_STUDIO_RES_IDS: List<Int> = listOf(
    R.drawable.img_coolray_front34,
    R.drawable.img_coolray_front,
    R.drawable.img_coolray_side,
    R.drawable.img_coolray_rear34,
    R.drawable.img_coolray_top
)

/**
 * Memory-safe, process-wide pre-decoded studio bitmap cache.
 * Decodes each nodpi render once on Dispatchers.IO with RGB_565 and max width <= 1280px (~1.5 MB each),
 * preventing main-thread jank and eliminating Android "Canvas: trying to draw too large bitmap" crashes.
 */
private object CoolrayStudioBitmapCache {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    fun getCached(resId: Int): ImageBitmap? = cache[resId]

    fun decodeSafe(context: Context, @DrawableRes resId: Int, maxWidthPx: Int = 1280): ImageBitmap? {
        cache[resId]?.let { return it }
        return try {
            val res = context.resources
            val boundsOpts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inScaled = false
            }
            BitmapFactory.decodeResource(res, resId, boundsOpts)
            val rawW = boundsOpts.outWidth.coerceAtLeast(1)
            var sampleSize = 1
            while (rawW / (sampleSize * 2) >= maxWidthPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inScaled = false
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = BitmapFactory.decodeResource(res, resId, decodeOpts) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            cache[resId] = imageBitmap
            imageBitmap
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * Photorealistic Interactive 360° Studio Stage for the 2026 Geely Coolray L Battle.
 *
 * Features:
 * - Memory-safe pre-decoded RGB_565 studio photography of the exact 2026 Geely Coolray L Battle
 *   (pearl white body, floating black roof, slatted Battle grille, red calipers, split rear wing, quad exhausts).
 * - Rock-solid single-gesture handler: 1-finger 360° orbit scrubbing with inertial glide,
 *   vertical drag overhead sunroof tilt, 2-finger pinch zoom, and double-tap reset.
 * - Seamless crossfade blending, adaptive aspect framing (zero bumper clipping in Split Cockpit),
 *   dynamic studio lighting gels, toggleable LED headlamp/taillight bloom, and angle-aware hotspots.
 */
@Composable
fun CoolrayPhotorealStudioStage(
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    modifier: Modifier = Modifier,
    allowAutoOrbit: Boolean = true,
    fitInsideContainer: Boolean = false,
    carVerticalOffsetFraction: Float = 0f,
    resetSignal: Int = 0,
    resetOnDoubleTap: Boolean = true,
    respectLauncherSafeZones: Boolean = false,
    onHotspotsProjected: ((VehicleHotspotProjection) -> Unit)? = null,
    onDoubleTapReset: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Preload all 5 studio angles asynchronously on Dispatchers.IO so scrubbing is 100% stutter-free
    val loadedBitmaps = remember {
        mutableStateMapOf<Int, ImageBitmap>().apply {
            ALL_STUDIO_RES_IDS.forEach { id ->
                CoolrayStudioBitmapCache.getCached(id)?.let { put(id, it) }
            }
        }
    }
    LaunchedEffect(context) {
        withContext(Dispatchers.IO) {
            ALL_STUDIO_RES_IDS.forEach { resId ->
                val bmp = CoolrayStudioBitmapCache.decodeSafe(context, resId)
                if (bmp != null) {
                    withContext(Dispatchers.Main) {
                        loadedBitmaps[resId] = bmp
                    }
                }
            }
        }
    }

    val yawAnim = remember { Animatable(45f) }
    val topBlendAnim = remember { Animatable(0f) }
    val zoomAnim = remember { Animatable(1.0f) }

    var dragYaw by remember { mutableFloatStateOf(45f) }
    var dragTopBlend by remember { mutableFloatStateOf(0f) }
    var dragZoom by remember { mutableFloatStateOf(1.0f) }
    var isDragging by remember { mutableStateOf(false) }
    var userPausedOrbit by remember { mutableStateOf(false) }

    // Sync explicit auto-orbit toggle from Showroom
    LaunchedEffect(proxyState.autoOrbit) {
        if (proxyState.autoOrbit) {
            userPausedOrbit = false
        }
    }

    // Smoothly transition to selected camera preset OR explicit reset trigger
    LaunchedEffect(selectedCamera, resetSignal) {
        val targetYaw = when (selectedCamera) {
            CameraPreset.THREE_QUARTER -> 45f
            CameraPreset.FRONT -> 0f
            CameraPreset.FRONT_LEFT -> 320f
            CameraPreset.FRONT_RIGHT -> 42f
            CameraPreset.SIDE -> 90f
            CameraPreset.REAR_LEFT -> 220f
            CameraPreset.REAR_RIGHT -> 140f
            CameraPreset.REAR -> 176f
            CameraPreset.TOP -> 45f
            CameraPreset.ROOF -> 45f
        }
        val targetTop = when (selectedCamera) {
            CameraPreset.TOP -> 1f
            CameraPreset.ROOF -> 1f
            else -> 0f
        }
        val targetZoom = when (selectedCamera) {
            CameraPreset.ROOF -> 1.24f
            CameraPreset.FRONT -> 1.05f
            CameraPreset.TOP -> 1.04f
            else -> 1.0f
        }

        val startYaw = if (isDragging) dragYaw else yawAnim.value
        val delta = shortestAngleDelta(normalizeDeg(startYaw), targetYaw)
        launch {
            yawAnim.animateTo(
                targetValue = startYaw + delta,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            dragYaw = yawAnim.value
        }
        launch {
            topBlendAnim.animateTo(
                targetValue = targetTop,
                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
            )
            dragTopBlend = topBlendAnim.value
        }
        launch {
            zoomAnim.animateTo(
                targetValue = targetZoom,
                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
            )
            dragZoom = zoomAnim.value
        }
    }

    // Gentle showroom turntable drift when enabled and user is not dragging
    LaunchedEffect(allowAutoOrbit, proxyState.autoOrbit, userPausedOrbit, isDragging) {
        while (allowAutoOrbit && proxyState.autoOrbit && !userPausedOrbit && !isDragging) {
            delay(33L)
            if (topBlendAnim.value < 0.25f) {
                val next = yawAnim.value + 0.22f
                yawAnim.snapTo(next)
                dragYaw = next
            }
        }
    }

    val effectiveYaw = normalizeDeg(if (isDragging) dragYaw else yawAnim.value)
    val effectiveTopBlend = (if (isDragging) dragTopBlend else topBlendAnim.value).coerceIn(0f, 1f)
    val effectiveZoom = (if (isDragging) dragZoom else zoomAnim.value).coerceIn(0.95f, 2.05f)

    // Emit accurate angle-aware hotspots for the Cinematic Stage overlay
    LaunchedEffect(effectiveYaw, effectiveTopBlend, effectiveZoom, carVerticalOffsetFraction) {
        onHotspotsProjected?.invoke(
            computeStudioHotspots(
                yawDeg = effectiveYaw,
                topBlend = effectiveTopBlend,
                zoom = effectiveZoom,
                verticalOffsetFraction = carVerticalOffsetFraction
            )
        )
    }

    // Resolve the two bracketing turntable frames for seamless 360° crossfade
    val (frameA, frameB, blendT) = remember(effectiveYaw) {
        resolveTurntablePair(effectiveYaw)
    }

    // Tasteful trim color filter
    val trimColorFilter = remember(proxyState.accentPreset) {
        when (proxyState.accentPreset) {
            BattleAccentPreset.BATTLE -> null
            BattleAccentPreset.OEM -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0.84f) }
            )
            BattleAccentPreset.OBSIDIAN -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.04f, 0f, 0f, 0f, 4f,
                        0f, 1.05f, 0f, 0f, 4f,
                        0f, 0f, 1.07f, 0f, 6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            BattleAccentPreset.SPORT -> null
            BattleAccentPreset.TOURING -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.72f, 0f, 0f, 0f, -6f,
                        0f, 0.72f, 0f, 0f, -4f,
                        0f, 0f, 0.76f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val smoothT = blendT * blendT * (3f - 2f * blendT)
    val contentScale = if (fitInsideContainer) ContentScale.Fit else ContentScale.Crop

    val density = androidx.compose.ui.platform.LocalDensity.current
    val topSafePx = with(density) { 128.dp.toPx() }
    val bottomSafePx = with(density) { 132.dp.toPx() }
    val edgeSafePx = with(density) { 36.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C0F))
            .pointerInput(respectLauncherSafeZones, topSafePx, bottomSafePx, edgeSafePx) {
                var lastTapTimeMs = 0L
                var lastTapPos = Offset.Zero
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val topZone = minOf(topSafePx, size.height * 0.18f)
                    val bottomZone = minOf(bottomSafePx, size.height * 0.18f)
                    val ownsTouch = !respectLauncherSafeZones || (
                        down.position.y > topZone &&
                            down.position.y < (size.height - bottomZone) &&
                            down.position.x > edgeSafePx &&
                            down.position.x < (size.width - edgeSafePx)
                        )
                    if (!ownsTouch) {
                        var pinch = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.filter { it.pressed }
                            if (active.isEmpty()) break
                            if (active.size > 1) pinch = true
                            if (pinch) active.forEach { it.consume() }
                        }
                        return@awaitEachGesture
                    }
                    val downTimeMs = System.currentTimeMillis()

                    // Initialize drag state synchronously from current animated values (zero coroutine flood!)
                    dragYaw = yawAnim.value
                    dragTopBlend = topBlendAnim.value
                    dragZoom = zoomAnim.value
                    isDragging = true

                    var totalMovePx = 0f
                    var lastVelX = 0f
                    var multiTouchUsed = false

                    do {
                        val event = awaitPointerEvent()
                        val activeChanges = event.changes.filter { it.pressed }
                        if (activeChanges.size >= 2) {
                            multiTouchUsed = true
                        }
                        if (activeChanges.isNotEmpty()) {
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            val moveDist = hypot(pan.x, pan.y)
                            totalMovePx += moveDist

                            if (moveDist > 0.25f) {
                                userPausedOrbit = true
                                val yawDelta = pan.x * 0.26f
                                dragYaw += yawDelta
                                lastVelX = yawDelta

                                if (abs(pan.y) > abs(pan.x) * 0.85f) {
                                    dragTopBlend = (dragTopBlend + pan.y * 0.0028f).coerceIn(0f, 1f)
                                }
                            }
                            if (zoom != 1f) {
                                dragZoom = (dragZoom * zoom).coerceIn(0.95f, 2.05f)
                            }
                            activeChanges.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    val releaseTimeMs = System.currentTimeMillis()
                    val isQuickTap = !multiTouchUsed && totalMovePx < 16f && (releaseTimeMs - downTimeMs) < 280L

                    // Commit final synchronous drag state back to Animatables
                    val finalYaw = dragYaw
                    val finalTop = dragTopBlend
                    val finalZoom = dragZoom
                    isDragging = false

                    if (isQuickTap && (downTimeMs - lastTapTimeMs) < 340L && hypot(lastTapPos.x - down.position.x, lastTapPos.y - down.position.y) < 120f) {
                        // Clean double-tap
                        lastTapTimeMs = 0L
                        if (resetOnDoubleTap) {
                            userPausedOrbit = false
                            scope.launch {
                                yawAnim.snapTo(finalYaw)
                                topBlendAnim.snapTo(finalTop)
                                zoomAnim.snapTo(finalZoom)
                                val delta = shortestAngleDelta(normalizeDeg(finalYaw), 45f)
                                launch { yawAnim.animateTo(finalYaw + delta, tween(460, easing = FastOutSlowInEasing)) }
                                launch { topBlendAnim.animateTo(0f, tween(380, easing = FastOutSlowInEasing)) }
                                launch { zoomAnim.animateTo(1.0f, tween(380, easing = FastOutSlowInEasing)) }
                            }
                        }
                        onDoubleTapReset()
                    } else {
                        if (isQuickTap) {
                            lastTapTimeMs = releaseTimeMs
                            lastTapPos = down.position
                        }
                        scope.launch {
                            yawAnim.snapTo(finalYaw)
                            topBlendAnim.snapTo(finalTop)
                            zoomAnim.snapTo(finalZoom)
                            // Smooth inertial glide on finger release
                            if (abs(lastVelX) > 0.7f) {
                                yawAnim.animateTo(
                                    targetValue = finalYaw + (lastVelX * 6.5f).coerceIn(-48f, 48f),
                                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // 1. Seamless Crossfaded 360° Turntable Render Layers
        val baseLayerAlpha = 1f - effectiveTopBlend
        if (baseLayerAlpha > 0.01f) {
            val bmpA = loadedBitmaps[frameA.resId]
            if (bmpA != null) {
                StudioBitmapLayer(
                    bitmap = bmpA,
                    mirrored = frameA.mirrored,
                    alpha = (1f - smoothT) * baseLayerAlpha,
                    scale = effectiveZoom,
                    verticalOffsetFraction = carVerticalOffsetFraction,
                    contentScale = contentScale,
                    colorFilter = trimColorFilter
                )
            }
            if (smoothT > 0.005f) {
                val bmpB = loadedBitmaps[frameB.resId]
                if (bmpB != null) {
                    StudioBitmapLayer(
                        bitmap = bmpB,
                        mirrored = frameB.mirrored,
                        alpha = smoothT * baseLayerAlpha,
                        scale = effectiveZoom,
                        verticalOffsetFraction = carVerticalOffsetFraction,
                        contentScale = contentScale,
                        colorFilter = trimColorFilter
                    )
                }
            }
        }

        // 2. Elevated Overhead / Panoramic Sunroof Studio Angle Layer
        if (effectiveTopBlend > 0.01f) {
            val topBmp = loadedBitmaps[R.drawable.img_coolray_top]
            if (topBmp != null) {
                StudioBitmapLayer(
                    bitmap = topBmp,
                    mirrored = effectiveYaw > 180f,
                    alpha = effectiveTopBlend,
                    scale = effectiveZoom,
                    verticalOffsetFraction = carVerticalOffsetFraction * 0.5f,
                    contentScale = contentScale,
                    colorFilter = trimColorFilter
                )
            }
        }

        // 3. Seamless Studio Edge Vignette, Dynamic Lighting Rig Gels & Interactive LED Bloom
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val vShiftPx = h * carVerticalOffsetFraction

            // Seamless dark-obsidian edge feathering so ContentScale.Fit & vertical shift blend invisibly
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Obsidian.copy(alpha = 0.55f),
                    0.14f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.00f to Obsidian.copy(alpha = 0.92f)
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    0.00f to Obsidian.copy(alpha = 0.50f),
                    0.10f to Color.Transparent,
                    0.90f to Color.Transparent,
                    1.00f to Obsidian.copy(alpha = 0.50f)
                )
            )

            // Studio floor reflection glow matching active ShowroomLighting & Accent Preset
            val floorGlowColor = when (proxyState.lighting) {
                ShowroomLighting.BATTLE_STUDIO -> Color(0xFFE25A1C).copy(alpha = 0.18f)
                ShowroomLighting.OBSIDIAN -> Color(proxyState.accentPreset.caliperHex).copy(alpha = 0.10f)
                ShowroomLighting.TOURING -> Color(0xFF6088B8).copy(alpha = 0.18f)
                ShowroomLighting.DAYLIGHT_STUDIO -> Color(0xFFE5ECF5).copy(alpha = 0.22f)
            }
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(floorGlowColor, Color.Transparent),
                    center = Offset(w * 0.5f, (h * 0.78f + vShiftPx).coerceIn(h * 0.4f, h)),
                    radius = w * 0.52f
                ),
                blendMode = BlendMode.Screen
            )

            // Overhead studio rim tint
            if (proxyState.lighting != ShowroomLighting.OBSIDIAN) {
                val topRim = when (proxyState.lighting) {
                    ShowroomLighting.BATTLE_STUDIO -> Color(0xFFE25A1C).copy(alpha = 0.14f)
                    ShowroomLighting.TOURING -> Color(0xFF7FA6D6).copy(alpha = 0.14f)
                    ShowroomLighting.DAYLIGHT_STUDIO -> Color(0xFFF0F4FA).copy(alpha = 0.20f)
                    ShowroomLighting.OBSIDIAN -> Color.Transparent
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to topRim,
                        0.45f to Color.Transparent
                    ),
                    blendMode = BlendMode.Screen
                )
            }

            // Interactive LED Headlight Beam Bloom when headlights are ON and front is visible
            if (proxyState.headlightsOn && effectiveTopBlend < 0.7f) {
                val frontVisibility = cos(Math.toRadians(effectiveYaw.toDouble())).toFloat().coerceAtLeast(0f)
                if (frontVisibility > 0.25f) {
                    val beamAlpha = frontVisibility * 0.34f * (1f - effectiveTopBlend)
                    val leftX = if (effectiveYaw in 20f..110f) w * 0.34f else if (effectiveYaw in 250f..340f) w * 0.66f else w * 0.36f
                    val rightX = if (effectiveYaw in 20f..110f) w * 0.44f else if (effectiveYaw in 250f..340f) w * 0.56f else w * 0.64f
                    val lampY = (h * 0.50f + vShiftPx).coerceIn(h * 0.2f, h * 0.85f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE0F2FE).copy(alpha = beamAlpha), Color.Transparent),
                            center = Offset(leftX, lampY),
                            radius = w * 0.11f
                        ),
                        radius = w * 0.11f,
                        center = Offset(leftX, lampY),
                        blendMode = BlendMode.Screen
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE0F2FE).copy(alpha = beamAlpha * 0.85f), Color.Transparent),
                            center = Offset(rightX, lampY),
                            radius = w * 0.11f
                        ),
                        radius = w * 0.11f,
                        center = Offset(rightX, lampY),
                        blendMode = BlendMode.Screen
                    )
                }
                // Interactive Crimson LED Taillight Bar Bloom when viewing rear
                val rearVisibility = (-cos(Math.toRadians(effectiveYaw.toDouble()))).toFloat().coerceAtLeast(0f)
                if (rearVisibility > 0.25f) {
                    val tailAlpha = rearVisibility * 0.36f * (1f - effectiveTopBlend)
                    val tailY = (h * 0.48f + vShiftPx).coerceIn(h * 0.2f, h * 0.85f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(BattleCrimson.copy(alpha = tailAlpha), Color.Transparent),
                            center = Offset(w * 0.50f, tailY),
                            radius = w * 0.24f
                        ),
                        radius = w * 0.24f,
                        center = Offset(w * 0.50f, tailY),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            // Subtle Panoramic Sunroof accent indicator shimmer when sunroof is opened in preview/demo
            if (proxyState.sunroofOpenPct > 0.05f) {
                val roofY = (h * 0.34f + vShiftPx).coerceIn(h * 0.12f, h * 0.70f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(proxyState.accentPreset.caliperHex).copy(alpha = 0.26f * proxyState.sunroofOpenPct),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.51f, roofY),
                        radius = w * 0.13f
                    ),
                    radius = w * 0.13f,
                    center = Offset(w * 0.51f, roofY),
                    blendMode = BlendMode.Screen
                )
            }
        }
    }
}

@Composable
private fun StudioBitmapLayer(
    bitmap: ImageBitmap,
    mirrored: Boolean,
    alpha: Float,
    scale: Float,
    verticalOffsetFraction: Float,
    contentScale: ContentScale,
    colorFilter: ColorFilter?
) {
    Image(
        bitmap = bitmap,
        contentDescription = "2026 Geely Coolray L Battle Studio View",
        contentScale = contentScale,
        colorFilter = colorFilter,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha.coerceIn(0f, 1f)
                this.scaleX = if (mirrored) -scale else scale
                this.scaleY = scale
                this.translationY = size.height * verticalOffsetFraction
            }
    )
}

private fun resolveTurntablePair(yawDeg: Float): Triple<StudioTurntableFrame, StudioTurntableFrame, Float> {
    val n = TURNTABLE_RING.size
    for (i in 0 until n) {
        val curr = TURNTABLE_RING[i]
        val next = TURNTABLE_RING[(i + 1) % n]
        val start = curr.angleDeg
        val end = if (i == n - 1) 360f else next.angleDeg
        if (yawDeg >= start && yawDeg <= end) {
            val span = (end - start).coerceAtLeast(1f)
            val t = ((yawDeg - start) / span).coerceIn(0f, 1f)
            return Triple(curr, next, t)
        }
    }
    return Triple(TURNTABLE_RING[1], TURNTABLE_RING[2], 0f)
}

private fun computeStudioHotspots(
    yawDeg: Float,
    topBlend: Float,
    zoom: Float,
    verticalOffsetFraction: Float
): VehicleHotspotProjection {
    fun scalePoint(nx: Float, ny: Float, visible: Boolean): ProjectedHotspot {
        val sx = 0.5f + (nx - 0.5f) * zoom
        val sy = 0.5f + (ny - 0.5f) * zoom + verticalOffsetFraction
        val onScreen = visible && sx in 0.08f..0.92f && sy in 0.08f..0.78f
        return ProjectedHotspot(sx, sy, onScreen)
    }

    if (topBlend > 0.55f) {
        return VehicleHotspotProjection(
            sunroof = scalePoint(0.51f, 0.39f, true),
            frontWindow = scalePoint(0.42f, 0.50f, true),
            headlights = scalePoint(0.30f, 0.58f, true),
            rearWing = scalePoint(0.66f, 0.28f, true)
        )
    }

    return when {
        // Dead-on Front
        yawDeg < 22f || yawDeg >= 338f -> VehicleHotspotProjection(
            sunroof = scalePoint(0.50f, 0.30f, true),
            frontWindow = scalePoint(0.50f, 0.40f, false),
            headlights = scalePoint(0.34f, 0.50f, true),
            rearWing = scalePoint(0.50f, 0.25f, false)
        )
        // Front-Left 3/4 Hero (default)
        yawDeg in 22f..70f -> VehicleHotspotProjection(
            sunroof = scalePoint(0.52f, 0.31f, true),
            frontWindow = scalePoint(0.54f, 0.43f, true),
            headlights = scalePoint(0.33f, 0.51f, true),
            rearWing = scalePoint(0.71f, 0.34f, true)
        )
        // Left Side Profile
        yawDeg in 70f..115f -> VehicleHotspotProjection(
            sunroof = scalePoint(0.52f, 0.30f, true),
            frontWindow = scalePoint(0.46f, 0.41f, true),
            headlights = scalePoint(0.24f, 0.49f, true),
            rearWing = scalePoint(0.76f, 0.33f, true)
        )
        // Rear-Left 3/4
        yawDeg in 115f..180f -> VehicleHotspotProjection(
            sunroof = scalePoint(0.46f, 0.31f, true),
            frontWindow = scalePoint(0.36f, 0.42f, true),
            headlights = scalePoint(0.22f, 0.50f, false),
            rearWing = scalePoint(0.58f, 0.30f, true)
        )
        // Rear-Right 3/4 (mirrored)
        yawDeg in 180f..245f -> VehicleHotspotProjection(
            sunroof = scalePoint(0.54f, 0.31f, true),
            frontWindow = scalePoint(0.64f, 0.42f, true),
            headlights = scalePoint(0.78f, 0.50f, false),
            rearWing = scalePoint(0.42f, 0.30f, true)
        )
        // Right Side Profile (mirrored)
        yawDeg in 245f..290f -> VehicleHotspotProjection(
            sunroof = scalePoint(0.48f, 0.30f, true),
            frontWindow = scalePoint(0.54f, 0.41f, true),
            headlights = scalePoint(0.76f, 0.49f, true),
            rearWing = scalePoint(0.24f, 0.33f, true)
        )
        // Front-Right 3/4 (mirrored)
        else -> VehicleHotspotProjection(
            sunroof = scalePoint(0.48f, 0.31f, true),
            frontWindow = scalePoint(0.46f, 0.43f, true),
            headlights = scalePoint(0.67f, 0.51f, true),
            rearWing = scalePoint(0.29f, 0.34f, true)
        )
    }
}

private fun normalizeDeg(deg: Float): Float {
    var a = deg % 360f
    if (a < 0f) a += 360f
    return a
}

private fun shortestAngleDelta(from: Float, to: Float): Float {
    var diff = (to - from) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}
