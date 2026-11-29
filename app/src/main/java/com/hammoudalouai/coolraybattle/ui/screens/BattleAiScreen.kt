package com.hammoudalouai.coolraybattle.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.hammoudalouai.coolraybattle.core.ai.BattleAiMode
import com.hammoudalouai.coolraybattle.core.ai.BattleChatMessage
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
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
    onSelectMode: (BattleAiMode) -> Unit,
    onSendMessage: (String, Boolean) -> Unit,
    onClearChat: () -> Unit,
    onConsumeVoiceReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(AiInteractionTab.CHAT) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsMuted by rememberSaveable { mutableStateOf(false) }
    var voiceTranscript by remember { mutableStateOf("") }
    var voiceStatus by remember { mutableStateOf("Tap microphone to speak with BATTLE AI") }

    val listState = rememberLazyListState()

    // Scroll to newest turn automatically
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Text-to-Speech engine for spoken voice replies
    val ttsEngine = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
            }
        }
        engine
    }

    // SpeechRecognizer for hands-free voice capture
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                speechRecognizer?.destroy()
                ttsEngine.stop()
                ttsEngine.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    // Speak completed voice replies automatically when Voice Co-Pilot receives a response
    LaunchedEffect(lastVoiceReplyText, ttsMuted) {
        val reply = lastVoiceReplyText
        if (!reply.isNullOrBlank()) {
            onConsumeVoiceReply()
            if (!ttsMuted) {
                isSpeaking = true
                voiceStatus = "Speaking response..."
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("battle_ai_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("BATTLE AI", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Firebase AI Logic • ${aiMode.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTelemetry
                    )
                }
            }
            IconButton(
                onClick = onClearChat,
                modifier = Modifier.testTag("ai_clear_chat_btn")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat history", tint = SlateTelemetry)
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
                                    tint = SlateTelemetry,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SlateTelemetry
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Gemini Model Routing Selector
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
                    isSpeaking = false
                    voiceStatus = "Speech stopped."
                },
                onToggleMute = {
                    ttsMuted = !ttsMuted
                    if (ttsMuted) {
                        ttsEngine.stop()
                        isSpeaking = false
                    }
                },
                onQuickVoicePrompt = { prompt ->
                    voiceTranscript = prompt
                    voiceStatus = "Streaming Gemini reply..."
                    onSendMessage(prompt, true)
                },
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
                    ChatBubbleRow(message = msg)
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
                            color = SlateTelemetry,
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
private fun ChatBubbleRow(message: BattleChatMessage) {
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                            color = SlateTelemetry
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (message.text.isEmpty() && !message.isUser) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text("Thinking…", style = MaterialTheme.typography.bodySmall, color = SlateTelemetry)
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
                        color = if (isListening) StatusVerified else SlateTelemetry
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
                                imageVector = if (ttsMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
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
                    Text("LAST SPOKEN INPUT", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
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
                Text("TAP-TO-SPEAK QUICK COMMANDS", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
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
