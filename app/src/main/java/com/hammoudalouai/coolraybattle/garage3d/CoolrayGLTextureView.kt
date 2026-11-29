package com.hammoudalouai.coolraybattle.garage3d

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLSurfaceView
import android.util.Log
import android.view.TextureView
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Hardware-composited OpenGL ES 2.0 TextureView host for COOLRAY BATTLE 3D rendering.
 *
 * Stability guarantees on Android 14/15/16, Compose, and emulators:
 * - Never terminates shared EGL_DEFAULT_DISPLAY (preserves HWUI RenderThread).
 * - Never blocks the UI thread with Thread.join() (prevents SurfaceSyncGroup 1000ms timeouts).
 * - Coordinates SurfaceTexture ownership atomically between onSurfaceTextureDestroyed and the
 *   GL thread so eglSwapBuffers and eglDestroySurface never touch an abandoned BufferQueue
 *   (eliminates queueBuffer -19 / EGL_BAD_SURFACE 0x300d).
 */
class CoolrayGLTextureView(
    context: Context,
    private val renderer: GLSurfaceView.Renderer
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var renderThread: GLRenderThread? = null
    private val isPaused = AtomicBoolean(false)
    @Volatile private var targetFrameMs: Long = DEFAULT_TARGET_FRAME_MS

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun setTargetFps(fps: Int) {
        val ms = (1000L / fps.coerceIn(24, 60)).coerceIn(16L, 42L)
        targetFrameMs = ms
        renderThread?.targetFrameMs = ms
    }

    fun onResume() {
        isPaused.set(false)
        renderThread?.notifyResume()
    }

    fun onPause() {
        isPaused.set(true)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        renderThread?.requestExitOnly()
        val thread = GLRenderThread(
            surfaceTexture = surface,
            renderer = renderer,
            isPaused = isPaused,
            initialWidth = width.coerceAtLeast(1),
            initialHeight = height.coerceAtLeast(1),
            initialTargetFrameMs = targetFrameMs
        )
        renderThread = thread
        thread.start()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        renderThread?.updateSize(width.coerceAtLeast(1), height.coerceAtLeast(1))
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        val active = renderThread
        renderThread = null
        if (active != null) {
            val threadOwnsRelease = active.requestExitAndTakeSurfaceOwnership()
            // Return false when the GL thread will call surfaceTexture.release() AFTER eglDestroySurface.
            // This guarantees the BufferQueue stays alive during any in-flight swapBuffers/cleanup.
            return !threadOwnsRelease
        }
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        // Pause drawing immediately, but keep renderThread intact until onSurfaceTextureDestroyed
        // completes the atomic SurfaceTexture release handshake.
        isPaused.set(true)
        renderThread?.stopRenderingOnly()
        super.onDetachedFromWindow()
    }

    private class GLRenderThread(
        private val surfaceTexture: SurfaceTexture,
        private val renderer: GLSurfaceView.Renderer,
        private val isPaused: AtomicBoolean,
        initialWidth: Int,
        initialHeight: Int,
        initialTargetFrameMs: Long
    ) : Thread("CoolrayGLThread") {

        private val running = AtomicBoolean(true)
        private val surfaceValid = AtomicBoolean(true)
        private val pauseLock = Object()
        private val releaseLock = Object()

        private var eglCleanedUp = false
        private var threadWillReleaseSurface = false

        @Volatile private var targetWidth = initialWidth
        @Volatile private var targetHeight = initialHeight
        @Volatile private var sizeChanged = true
        @Volatile var targetFrameMs: Long = initialTargetFrameMs

        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        fun updateSize(width: Int, height: Int) {
            targetWidth = width
            targetHeight = height
            sizeChanged = true
        }

        fun notifyResume() {
            synchronized(pauseLock) {
                pauseLock.notifyAll()
            }
        }

        fun stopRenderingOnly() {
            surfaceValid.set(false)
            synchronized(pauseLock) {
                pauseLock.notifyAll()
            }
        }

        fun requestExitOnly() {
            surfaceValid.set(false)
            running.set(false)
            synchronized(pauseLock) {
                pauseLock.notifyAll()
            }
        }

        /**
         * Atomically signals thread exit and claims SurfaceTexture release ownership if EGL
         * cleanup has not yet completed. Returns true if this thread will call surfaceTexture.release().
         */
        fun requestExitAndTakeSurfaceOwnership(): Boolean {
            surfaceValid.set(false)
            running.set(false)
            synchronized(pauseLock) {
                pauseLock.notifyAll()
            }
            synchronized(releaseLock) {
                return if (!eglCleanedUp) {
                    threadWillReleaseSurface = true
                    true
                } else {
                    false
                }
            }
        }

        override fun run() {
            try {
                if (!surfaceValid.get() || !initEgl()) {
                    return
                }

                renderer.onSurfaceCreated(null, null)

                while (running.get() && surfaceValid.get()) {
                    if (isPaused.get()) {
                        synchronized(pauseLock) {
                            if (running.get() && surfaceValid.get() && isPaused.get()) {
                                try {
                                    pauseLock.wait(250L)
                                } catch (_: InterruptedException) {
                                    break
                                }
                            }
                        }
                        continue
                    }

                    val frameStartMs = System.nanoTime() / 1_000_000L

                    if (sizeChanged) {
                        sizeChanged = false
                        renderer.onSurfaceChanged(null, targetWidth, targetHeight)
                    }

                    if (!running.get() || !surfaceValid.get()) break

                    renderer.onDrawFrame(null)

                    // Guard swapBuffers right before submitting to BufferQueue
                    if (!running.get() || !surfaceValid.get()) break

                    if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                        val err = EGL14.eglGetError()
                        if (err == EGL14.EGL_BAD_SURFACE || err == EGL14.EGL_CONTEXT_LOST) {
                            break
                        }
                    }

                    val elapsedMs = (System.nanoTime() / 1_000_000L) - frameStartMs
                    val targetMs = targetFrameMs
                    val sleepMs = (targetMs - elapsedMs).coerceAtLeast(2L)
                    if (sleepMs > 2L) {
                        synchronized(pauseLock) {
                            if (running.get() && surfaceValid.get() && !isPaused.get()) {
                                try {
                                    pauseLock.wait(sleepMs)
                                } catch (_: InterruptedException) {
                                    break
                                }
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "3D render loop exited safely: ${t.message}")
            } finally {
                val shouldRelease: Boolean
                synchronized(releaseLock) {
                    cleanupEgl()
                    eglCleanedUp = true
                    shouldRelease = threadWillReleaseSurface
                }
                if (shouldRelease) {
                    try {
                        surfaceTexture.release()
                    } catch (_: Throwable) {
                        // Already released
                    }
                }
            }
        }

        private fun initEgl(): Boolean {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false

            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

            val config = chooseBestConfig(eglDisplay) ?: return false

            val contextAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                EGL14.EGL_NONE
            )
            eglContext = EGL14.eglCreateContext(
                eglDisplay,
                config,
                EGL14.EGL_NO_CONTEXT,
                contextAttribs,
                0
            )
            if (eglContext == EGL14.EGL_NO_CONTEXT) return false

            if (!surfaceValid.get()) return false

            val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(
                eglDisplay,
                config,
                surfaceTexture,
                surfaceAttribs,
                0
            )
            if (eglSurface == EGL14.EGL_NO_SURFACE) return false

            return EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
        }

        private fun chooseBestConfig(display: EGLDisplay): EGLConfig? {
            val attempts = listOf(
                intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_DEPTH_SIZE, 16,
                    EGL14.EGL_NONE
                ),
                intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 5,
                    EGL14.EGL_GREEN_SIZE, 6,
                    EGL14.EGL_BLUE_SIZE, 5,
                    EGL14.EGL_DEPTH_SIZE, 16,
                    EGL14.EGL_NONE
                )
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            for (attribs in attempts) {
                if (EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, numConfig, 0) &&
                    numConfig[0] > 0 && configs[0] != null
                ) {
                    return configs[0]
                }
            }
            return null
        }

        private fun cleanupEgl() {
            // NEVER call EGL14.eglTerminate(EGL_DEFAULT_DISPLAY) — shared with Android HWUI.
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(
                    eglDisplay,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_CONTEXT
                )
                if (eglSurface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                }
                if (eglContext != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                }
            }
            eglSurface = EGL14.EGL_NO_SURFACE
            eglContext = EGL14.EGL_NO_CONTEXT
            eglDisplay = EGL14.EGL_NO_DISPLAY
        }
    }

    companion object {
        private const val TAG = "CoolrayGLTextureView"
        private const val DEFAULT_TARGET_FRAME_MS = 16L
    }
}
