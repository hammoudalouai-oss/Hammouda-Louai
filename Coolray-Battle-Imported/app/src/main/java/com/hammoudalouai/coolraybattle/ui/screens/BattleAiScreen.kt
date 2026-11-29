package com.hammoudalouai.coolraybattle.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hammoudalouai.coolraybattle.core.ai.BattleAiActionIntent
import com.hammoudalouai.coolraybattle.core.ai.BattleAiMode
import com.hammoudalouai.coolraybattle.core.ai.BattleChatMessage
import com.hammoudalouai.coolraybattle.ui.components.AgenticPulseOrb
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import java.util.Locale

private enum class AiInteractionTab(val label: String) {
    CHAT("Gemini Chat"),
    VOICE("Voice Co-Pilot")
}

/**
 * BATTLE AI Screen — Powered by Firebase AI Logic (Gemini).
 * Supports multi-turn streaming chat with model selection (Fast / Balanced / Deep Diagnostics)
 * AND hands-free Voice Co-Pilot conversation using Android SpeechRecognizer + Gemini + TextToSpeech.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BattleAiScreen(
    aiMode: BattleAiMode,
    messages: List<BattleChatMessage>,
    isStreaming: Boolean,
    lastVoiceReplyText: String?,
    voiceRate: Float = 1.0f,
    voicePitch: Float = 1.0f,
    drivingSafeBrevity: Boolean = true,
    voiceLocaleTag: String = "en-US",
    initialTtsMuted: Boolean = false,
    pendingConfirmation: BattleAiActionIntent? = null,
    onConfirmPendingAction: () -> Unit = {},
    onDismissPendingAction: () -> Unit = {},
    onSaveAiUiPrefs: (String, Boolean) -> Unit = { _, _ -> },
    onUpdateVoiceTuning: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
    onSelectMode: (BattleAiMode) -> Unit,
    onSendMessage: (String, Boolean) -> Unit,
    onClearChat: () -> Unit,
    onConsumeVoiceReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.battleColors
    var activeTab by rememberSaveable { mutableStateOf(AiInteractionTab.CHAT) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsMuted by rememberSaveable(initialTtsMuted) { mutableStateOf(initialTtsMuted) }
    var voiceTranscript by remember { mutableStateOf("") }
    var voiceStatus by remember { mutableStateOf("Tap microphone to speak with BATTLE AI") }

    val listState = rememberLazyListState()

    // Scroll to newest turn automatically
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var activeFocusRequest by remember { mutableStateOf<AudioFocusRequest?>(null) }
    val ttsEngineRef = remember { arrayOfNulls<TextToSpeech>(1) }

    fun releaseVoiceAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activeFocusRequest?.let { req ->
                audioManager?.abandonAudioFocusRequest(req)
                activeFocusRequest = null
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus(null)
        }
    }

    fun requestVoiceAudioFocus() {
        val am = audioManager ?: return
        releaseVoiceAudioFocus()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                        focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                    ) {
                        ttsEngineRef[0]?.stop()
                        isSpeaking = false
                    }
                }
                .setWillPauseWhenDucked(true)
                .build()
            activeFocusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

    // Text-to-Speech engine for spoken voice replies
    val ttsEngine = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            releaseVoiceAudioFocus()
                            isSpeaking = false
                            voiceStatus = "Tap microphone to speak with BATTLE AI"
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            releaseVoiceAudioFocus()
                            isSpeaking = false
                        }
                    }
                })
            }
        }
        engine
    }.also { ttsEngineRef[0] = it }

    // SpeechRecognizer for hands-free voice capture
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                runCatching { speechRecognizer?.cancel() }
                runCatching { ttsEngine.stop() }
                releaseVoiceAudioFocus()
                isListening = false
                isSpeaking = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                releaseVoiceAudioFocus()
                speechRecognizer?.destroy()
                ttsEngine.stop()
                ttsEngine.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    // Speak completed voice replies automatically when Voice Co-Pilot receives a response
    LaunchedEffect(lastVoiceReplyText, ttsMuted, voiceLocaleTag) {
        val reply = lastVoiceReplyText
        if (!reply.isNullOrBlank()) {
            onConsumeVoiceReply()
            if (!ttsMuted) {
                requestVoiceAudioFocus()
                isSpeaking = true
                voiceStatus = "Speaking response..."
                runCatching { ttsEngine.language = Locale.forLanguageTag(voiceLocaleTag) }
                ttsEngine.setSpeechRate(voiceRate)
                ttsEngine.setPitch(voicePitch)
                ttsEngine.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "battle_ai_reply")
            } else {
                voiceStatus = "Reply received (TTS muted)"
            }
        }
    }

    fun startVoiceListening() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            voiceStatus = "Speech recognition service is unavailable on this device/emulator. Use Gemini Chat below."
            return
        }
        ttsEngine.stop()
        releaseVoiceAudioFocus()
        isSpeaking = false
        voiceTranscript = ""
        voiceStatus = "Listening..."
        isListening = true

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                voiceStatus = "Listening — speak now..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                voiceStatus = "Processing voice with Gemini..."
                isListening = false
            }
            override fun onError(error: Int) {
                isListening = false
                voiceStatus = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Tap mic to try again."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    else -> "Voice input stopped (code $error). Tap mic to retry."
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    voiceTranscript = spoken
                    voiceStatus = "Streaming Gemini reply..."
                    onSendMessage(spoken, true)
                } else {
                    voiceStatus = "Could not transcribe speech. Try again."
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    voiceTranscript = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocaleTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            voiceStatus = "Microphone permission denied. Grant RECORD_AUDIO in Android Settings to use Voice Co-Pilot."
        }
    }

    fun triggerVoiceCapture() {
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
            voiceStatus = "Stopped listening."
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            startVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("battle_ai_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AgenticPulseOrb(
                    size = 28.dp,
                    active = true,
                    animated = isStreaming || isListening || isSpeaking
                )
                Column {
                    Text("BATTLE AI", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Firebase AI Logic • ${aiMode.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.slateTelemetry
                    )
                }
            }
            IconButton(
                onClick = onClearChat,
                modifier = Modifier.testTag("ai_clear_chat_btn")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat history", tint = colors.slateTelemetry)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chat / Voice Mode Switcher
        LiquidGlassSurface(
            variant = LiquidGlassVariant.FLOATING_CAPSULE,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AiInteractionTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    if (selected) {
                        LiquidGlassSurface(
                            onClick = { activeTab = tab },
                            variant = LiquidGlassVariant.AGENTIC_GLOW,
                            shape = RoundedCornerShape(12.dp),
                            accentGlowColor = MaterialTheme.colorScheme.primary,
                            elevationOverride = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("ai_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tab == AiInteractionTab.VOICE) Icons.Rounded.GraphicEq else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("ai_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tab == AiInteractionTab.VOICE) Icons.Rounded.GraphicEq else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.slateTelemetry,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.slateTelemetry
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Gemini Model Routing & Voice Language Selector
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BattleAiMode.entries.forEach { mode ->
                FilterChip(
                    selected = aiMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
                )
            }
            listOf("en-US" to "EN", "fr-FR" to "FR", "ar-DZ" to "AR").forEach { (tag, code) ->
                FilterChip(
                    selected = voiceLocaleTag.equals(tag, ignoreCase = true),
                    onClick = { onSaveAiUiPrefs(tag, ttsMuted) },
                    label = { Text(code, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (pendingConfirmation != null) {
            Spacer(modifier = Modifier.height(8.dp))
            AutomotiveCard(borderColor = MaterialTheme.colorScheme.primary) {
                val actionDesc = when (pendingConfirmation) {
                    is BattleAiActionIntent.OpenApp -> "Launch Android app matching '${pendingConfirmation.appQuery}'"
                    is BattleAiActionIntent.StartNavigation -> "Start external navigation to '${pendingConfirmation.destination}'"
                    is BattleAiActionIntent.SwitchProfile -> "Switch active cockpit theme to '${pendingConfirmation.profileId}'"
                    is BattleAiActionIntent.NavigateRoute -> "Open '${pendingConfirmation.label}'"
                    is BattleAiActionIntent.SearchCareRecords -> "Open maintenance records (${pendingConfirmation.keyword})"
                }
                Text("CONFIRM ASSISTANT ACTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(actionDesc, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onConfirmPendingAction,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("CONFIRM & RUN", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onDismissPendingAction,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("DISMISS", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activeTab == AiInteractionTab.VOICE) {
            // Dedicated Hands-Free Voice Co-Pilot Console
            VoiceCoPilotPane(
                isListening = isListening,
                isStreaming = isStreaming,
                isSpeaking = isSpeaking,
                ttsMuted = ttsMuted,
                statusText = voiceStatus,
                transcript = voiceTranscript,
                latestAssistantReply = messages.lastOrNull { !it.isUser }?.text.orEmpty(),
                onToggleMic = ::triggerVoiceCapture,
                onStopSpeech = {
                    ttsEngine.stop()
                    releaseVoiceAudioFocus()
                    isSpeaking = false
                    voiceStatus = "Speech stopped."
                },
                onToggleMute = {
                    ttsMuted = !ttsMuted
                    if (ttsMuted) {
                        ttsEngine.stop()
                        releaseVoiceAudioFocus()
                        isSpeaking = false
                    }
                },
                onQuickVoicePrompt = { prompt ->
                    if (!isStreaming) {
                        voiceTranscript = prompt
                        voiceStatus = "Streaming Gemini reply..."
                        onSendMessage(prompt, true)
                    }
                },
                voiceRate = voiceRate,
                voicePitch = voicePitch,
                drivingSafeBrevity = drivingSafeBrevity,
                onUpdateVoiceTuning = onUpdateVoiceTuning,
                modifier = Modifier.weight(1f)
            )
        } else {
            // Scrollable Multi-Turn Gemini Chat Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("ai_chat_list"),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleRow(
                        message = msg,
                        onSpeak = {
                            if (!msg.isUser && msg.text.isNotBlank()) {
                                requestVoiceAudioFocus()
                                isSpeaking = true
                                runCatching { ttsEngine.language = Locale.forLanguageTag(voiceLocaleTag) }
                                ttsEngine.setSpeechRate(voiceRate)
                                ttsEngine.setPitch(voicePitch)
                                ttsEngine.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, "battle_ai_replay_${msg.id}")
                            }
                        }
                    )
                }
            }

            // Contextual Quick Prompts
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                listOf(
                    "Coolray 1.5TD oil & 7DCT service schedule",
                    "Explain OBD-II code P0171",
                    "Algiers to Oran highway checklist"
                ).forEach { suggestion ->
                    LiquidGlassSurface(
                        onClick = { onSendMessage(suggestion, false) },
                        variant = LiquidGlassVariant.REFRACTIVE_TILE,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.slateTelemetry,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Input Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("Ask BATTLE AI about your Coolray Battle…") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                val canSend = promptText.isNotBlank() && !isStreaming
                LiquidGlassSurface(
                    onClick = {
                        if (canSend) {
                            onSendMessage(promptText, false)
                            promptText = ""
                        }
                    },
                    variant = if (canSend) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
                    shape = RoundedCornerShape(16.dp),
                    accentGlowColor = if (canSend) MaterialTheme.colorScheme.primary else null,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("ai_send_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (isStreaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send message",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleRow(
    message: BattleChatMessage,
    onSpeak: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        LiquidGlassSurface(
            modifier = Modifier.widthIn(max = 320.dp),
            variant = when {
                message.isError -> LiquidGlassVariant.AGENTIC_GLOW
                message.isUser -> LiquidGlassVariant.AGENTIC_GLOW
                else -> LiquidGlassVariant.FROSTED_PANEL
            },
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            accentGlowColor = when {
                message.isError -> StatusFault
                message.isUser -> MaterialTheme.colorScheme.primary
                else -> null
            }
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (message.isUser) {
                                if (message.isVoice) "YOU (VOICE)" else "YOU"
                            } else {
                                "BATTLE AI"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.isError) StatusFault else MaterialTheme.colorScheme.primary
                        )
                        if (!message.isUser && !message.modelUsed.isNullOrBlank()) {
                            Text(
                                text = "• ${message.modelUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.battleColors.slateTelemetry
                            )
                        }
                    }
                    if (!message.isUser && message.text.isNotBlank()) {
                        IconButton(onClick = onSpeak, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Speak reply",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (message.text.isEmpty() && !message.isUser) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text("Thinking…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.battleColors.slateTelemetry)
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceCoPilotPane(
    isListening: Boolean,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    ttsMuted: Boolean,
    statusText: String,
    transcript: String,
    latestAssistantReply: String,
    onToggleMic: () -> Unit,
    onStopSpeech: () -> Unit,
    onToggleMute: () -> Unit,
    onQuickVoicePrompt: (String) -> Unit,
    voiceRate: Float,
    voicePitch: Float,
    drivingSafeBrevity: Boolean,
    onUpdateVoiceTuning: (Float, Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening || isStreaming) 1.16f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            AutomotiveCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("HANDS-FREE VOICE CO-PILOT", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isListening) StatusVerified else MaterialTheme.battleColors.slateTelemetry
                    )
                    Spacer(modifier = Modifier.height(22.dp))

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .scale(pulseScale)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (isListening || isStreaming) 0.24f else 0.08f
                                    ),
                                    shape = CircleShape
                                )
                        )
                        LiquidGlassSurface(
                            onClick = onToggleMic,
                            variant = if (isListening) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
                            shape = CircleShape,
                            accentGlowColor = MaterialTheme.colorScheme.primary,
                            borderWidth = 2.dp,
                            modifier = Modifier
                                .size(86.dp)
                                .testTag("voice_mic_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = if (isListening) "Stop listening" else "Start voice conversation",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onToggleMute, modifier = Modifier.heightIn(min = 44.dp)) {
                            Icon(
                                imageVector = if (ttsMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text(if (ttsMuted) "UNMUTE TTS" else "MUTE TTS", style = MaterialTheme.typography.labelSmall)
                        }
                        if (isSpeaking) {
                            OutlinedButton(onClick = onStopSpeech, modifier = Modifier.heightIn(min = 44.dp)) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                Text("STOP AUDIO", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        if (transcript.isNotBlank()) {
            item {
                AutomotiveCard {
                    Text("LAST SPOKEN INPUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.battleColors.slateTelemetry)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(transcript, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (latestAssistantReply.isNotBlank()) {
            item {
                AutomotiveCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("BATTLE AI VOICE RESPONSE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(latestAssistantReply, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            AutomotiveCard {
                Text("VOICE TUNING & DRIVING SAFETY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.battleColors.slateTelemetry)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Speed: ${String.format(Locale.US, "%.1fx", voiceRate)}", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = voiceRate,
                    onValueChange = { onUpdateVoiceTuning(it, voicePitch, drivingSafeBrevity) },
                    valueRange = 0.6f..1.6f
                )
                Text("Pitch: ${String.format(Locale.US, "%.1f", voicePitch)}", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = voicePitch,
                    onValueChange = { onUpdateVoiceTuning(voiceRate, it, drivingSafeBrevity) },
                    valueRange = 0.7f..1.4f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Driving-Safe Brevity Mode", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = drivingSafeBrevity,
                        onCheckedChange = { onUpdateVoiceTuning(voiceRate, voicePitch, it) }
                    )
                }
            }
        }

        item {
            AutomotiveCard {
                Text("TAP-TO-SPEAK QUICK COMMANDS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.battleColors.slateTelemetry)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Give me a 15-second pre-drive checklist",
                        "Recommended tire pressure for Coolray Battle",
                        "How to care for a 7DCT gearbox in traffic"
                    ).forEach { cmd ->
                        LiquidGlassSurface(
                            onClick = { onQuickVoicePrompt(cmd) },
                            variant = LiquidGlassVariant.REFRACTIVE_TILE,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = cmd,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
