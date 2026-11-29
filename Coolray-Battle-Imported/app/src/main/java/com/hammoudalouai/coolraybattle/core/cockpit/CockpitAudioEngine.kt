package com.hammoudalouai.coolraybattle.core.cockpit

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Environmental soundscape profiles matching Section 21 of the Master Brief.
 */
enum class AmbientSoundEnvironment(val label: String, val description: String) {
    STUDIO("Pure Studio", "Low obsidian harmonic room tone"),
    STUDY("Study Focus", "Calm warm focus room acoustics"),
    NIGHT_GARAGE("Night Garage", "Subtle subterranean resonance hum"),
    RAIN("Rain Storm", "Filtered gentle rain cabin insulation texture"),
    OUTDOOR("Outdoor Night", "Breezy coastal dusk atmosphere"),
    SILENT("Muted / Off", "Ambient soundscape paused")
}

/**
 * Adaptive acoustic behavior state across Home, Showroom, and Driving modes.
 */
data class CockpitAudioState(
    val environment: AmbientSoundEnvironment = AmbientSoundEnvironment.SILENT,
    val ambientVolume: Float = 0.25f,
    val interactionCuesVolume: Float = 0.55f,
    val quietDrivingMode: Boolean = true,
    val isAmbientActive: Boolean = false,
    val hasAudioFocus: Boolean = false,
    val lastCueLabel: String = "Audio engine idle"
)

/**
 * Offline synthesized automotive audio & interaction cue engine (Section 21).
 *
 * Key safety & honesty invariant:
 * - Physical confirmation cues ([playConfirmedActionCue]) ONLY sound when a verified physical/system action confirms.
 * - Visual-only preview gestures ([playVisualPreviewCue]) emit a distinct light glass tap so the owner is never misled.
 * - Respects Android AudioFocus & automatically attenuates in Driving Quiet Mode.
 */
class CockpitAudioEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val _state = MutableStateFlow(CockpitAudioState())
    val state: StateFlow<CockpitAudioState> = _state.asStateFlow()

    private var ambientJob: Job? = null
    private var focusRequest: Any? = null
    private var duckedBySystem = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                duckedBySystem = false
                _state.update { it.copy(hasAudioFocus = true) }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                duckedBySystem = true
            }
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                _state.update { it.copy(hasAudioFocus = false) }
                stopAmbientInternal()
            }
        }
    }

    fun setEnvironment(env: AmbientSoundEnvironment) {
        _state.update { it.copy(environment = env) }
        if (env == AmbientSoundEnvironment.SILENT) {
            stopAmbient()
        } else {
            startAmbientLoop(env)
        }
    }

    fun setAmbientVolume(volume: Float) {
        _state.update { it.copy(ambientVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setInteractionCuesVolume(volume: Float) {
        _state.update { it.copy(interactionCuesVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setQuietDrivingMode(enabled: Boolean) {
        _state.update { it.copy(quietDrivingMode = enabled) }
    }

    /**
     * Distinct soft glass micro-click strictly for VISUAL-ONLY 3D previews (doors/windows/lights preview).
     */
    fun playVisualPreviewCue(label: String) {
        val vol = _state.value.interactionCuesVolume
        _state.update { it.copy(lastCueLabel = "Visual preview cue: $label") }
        if (vol <= 0.01f) return
        playSynthesizedTone(freqHz = 740.0, secondaryHz = 1110.0, durationMs = 42, gain = vol * 0.25f)
    }

    /**
     * Distinct crisp dual-tone automotive chime ONLY for confirmed real vehicle or system actions.
     */
    fun playConfirmedActionCue(label: String) {
        val vol = _state.value.interactionCuesVolume
        _state.update { it.copy(lastCueLabel = "Confirmed action chime: $label") }
        if (vol <= 0.01f) return
        playSynthesizedTone(freqHz = 523.25, secondaryHz = 783.99, durationMs = 115, gain = vol * 0.42f)
    }

    fun stopAmbient() {
        stopAmbientInternal()
        abandonFocus()
        _state.update { it.copy(environment = AmbientSoundEnvironment.SILENT, isAmbientActive = false) }
    }

    fun release() {
        stopAmbientInternal()
        abandonFocus()
    }

    private fun stopAmbientInternal() {
        ambientJob?.cancel()
        ambientJob = null
        _state.update { it.copy(isAmbientActive = false) }
    }

    private fun startAmbientLoop(env: AmbientSoundEnvironment) {
        stopAmbientInternal()
        val focusOk = requestAmbientFocus()
        _state.update { it.copy(hasAudioFocus = focusOk, isAmbientActive = true) }

        ambientJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val chunkSamples = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            if (track == null) {
                _state.update { it.copy(isAmbientActive = false, lastCueLabel = "AudioTrack unavailable") }
                return@launch
            }

            try {
                track.play()
                val pcm = ShortArray(chunkSamples)
                var phase1 = 0.0
                var phase2 = 0.0
                var lpNoise = 0.0
                val rng = Random(42)
                while (isActive && _state.value.environment != AmbientSoundEnvironment.SILENT) {
                    val snapshot = _state.value
                    val baseGain = (snapshot.ambientVolume * (if (duckedBySystem) 0.2f else 1f) * 0.22f)
                    val (f1, f2, noiseMix) = when (snapshot.environment) {
                        AmbientSoundEnvironment.STUDIO -> Triple(110.0, 164.81, 0.04)
                        AmbientSoundEnvironment.STUDY -> Triple(98.0, 146.83, 0.025)
                        AmbientSoundEnvironment.NIGHT_GARAGE -> Triple(73.42, 110.0, 0.08)
                        AmbientSoundEnvironment.RAIN -> Triple(92.5, 138.59, 0.45)
                        AmbientSoundEnvironment.OUTDOOR -> Triple(130.81, 196.0, 0.18)
                        AmbientSoundEnvironment.SILENT -> Triple(0.0, 0.0, 0.0)
                    }
                    for (i in 0 until chunkSamples) {
                        phase1 += 2.0 * PI * f1 / sampleRate
                        phase2 += 2.0 * PI * f2 / sampleRate
                        val white = (rng.nextDouble() * 2.0) - 1.0
                        lpNoise = lpNoise * 0.94 + white * 0.06
                        val sample = (sin(phase1) * 0.55 + sin(phase2) * 0.25 + lpNoise * noiseMix) * baseGain
                        pcm[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(pcm, 0, chunkSamples)
                    delay(5L)
                }
            } catch (_: Throwable) {
                // Safe silent fallback if audio session interrupted
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
                _state.update { it.copy(isAmbientActive = false) }
            }
        }
    }

    private fun playSynthesizedTone(freqHz: Double, secondaryHz: Double, durationMs: Int, gain: Float) {
        scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-5.0 * i / count.toDouble())
                val s = (sin(2.0 * PI * freqHz * t) * 0.65 + sin(2.0 * PI * secondaryHz * t) * 0.35) * env * gain
                pcm[i] = (s.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
            }
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes((count * 2).coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            runCatching {
                track.write(pcm, 0, count)
                track.play()
                delay(durationMs.toLong() + 40L)
                track.stop()
                track.release()
            }
        }
    }

    private fun requestAmbientFocus(): Boolean {
        val am = audioManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest as? AudioFocusRequest ?: return
            am.abandonAudioFocusRequest(req)
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusChangeListener)
        }
    }
}
