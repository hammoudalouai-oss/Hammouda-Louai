package com.hammoudalouai.coolraybattle.core.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "BattleAiRepository"

enum class BattleAiMode(
    val label: String,
    val subtitle: String,
    val slot: AiWorkloadSlot
) {
    BALANCED(
        label = "Balanced",
        subtitle = "gemini-3.8-flash",
        slot = AiWorkloadSlot.GENERAL_MULTIMODAL
    ),
    FAST_COCKPIT(
        label = "Fast Co-Pilot",
        subtitle = "gemini-3.5-flash-lite",
        slot = AiWorkloadSlot.FAST_COMMANDS
    ),
    DEEP_DIAGNOSTICS(
        label = "Deep Analysis",
        subtitle = "gemini-4-argon",
        slot = AiWorkloadSlot.DEEP_REASONING
    )
}

data class BattleChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val modelUsed: String? = null,
    val isVoice: Boolean = false,
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

sealed interface BattleAiStreamEvent {
    data class Chunk(val accumulatedText: String, val modelId: String) : BattleAiStreamEvent
    data class Completed(val finalText: String, val modelId: String) : BattleAiStreamEvent
    data class Failed(val errorMessage: String) : BattleAiStreamEvent
}

/**
 * Multi-turn streaming Gemini repository backed by Firebase AI Logic (Firebase.ai).
 * Supports configurable model resolution via AiModelRegistry with realistic 60s timeouts.
 */
class BattleAiRepository {

    private val systemPromptText = """
        You are BATTLE AI, the in-car digital co-pilot for COOLRAY BATTLE (designed & developed by Hammouda Louai) for a 2026 Geely Coolray Battle (1.5TD, 7DCT, Algeria / Flyme Auto).
        Guidelines:
        - Respond concisely, clearly, and safely for an automotive cockpit environment.
        - Support English, French, and Algerian Darija naturally based on the driver's language.
        - Maintain strict hardware honesty: NEVER fabricate live vehicle telemetry, OBD-II fault codes, tire pressures, or sensor readings if no vehicle interface is connected.
        - Help with vehicle specs, maintenance planning (oil grades, 7DCT care, brake intervals), road trip prep in Algeria, OBD-II fault code explanations, and cockpit guidance.
    """.trimIndent()

    fun streamReply(
        history: List<BattleChatMessage>,
        userPrompt: String,
        mode: BattleAiMode,
        overrides: Map<String, String>,
        vehicleContextNote: String
    ): Flow<BattleAiStreamEvent> = flow {
        val modelId = resolvePrimaryModel(mode, overrides)
        val priorTurns: List<Content> = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val fullSystemInstruction = content {
            text("$systemPromptText\nCurrent cockpit status: $vehicleContextNote")
        }

        val model by lazy {
            Firebase.ai.generativeModel(
                modelName = modelId,
                systemInstruction = fullSystemInstruction
            )
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(60_000L) {
                val chat = model.startChat(history = priorTurns)
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(BattleAiStreamEvent.Chunk(accumulated.toString(), modelId))
                    }
                }
            }
            if (accumulated.isNotBlank()) {
                emit(BattleAiStreamEvent.Completed(accumulated.toString().trim(), modelId))
            } else {
                emit(BattleAiStreamEvent.Failed("Model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out ($modelId)", e)
            emit(BattleAiStreamEvent.Failed("AI request timed out after 60 seconds. Check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic error on $modelId", e)
            // Graceful fallback to gemini-3.8-flash if Blaze-only model (e.g. gemini-4-argon) failed
            if (modelId != "gemini-3.8-flash" && mode == BattleAiMode.DEEP_DIAGNOSTICS) {
                try {
                    val fallbackModel = Firebase.ai.generativeModel(
                        modelName = "gemini-3.8-flash",
                        systemInstruction = fullSystemInstruction
                    )
                    val fbAccumulated = StringBuilder()
                    withTimeout(60_000L) {
                        val chat = fallbackModel.startChat(history = priorTurns)
                        chat.sendMessageStream(userPrompt).collect { chunk ->
                            val piece = chunk.text.orEmpty()
                            if (piece.isNotEmpty()) {
                                fbAccumulated.append(piece)
                                emit(BattleAiStreamEvent.Chunk(fbAccumulated.toString(), "gemini-3.8-flash"))
                            }
                        }
                    }
                    if (fbAccumulated.isNotBlank()) {
                        emit(BattleAiStreamEvent.Completed(fbAccumulated.toString().trim(), "gemini-3.8-flash"))
                        return@flow
                    }
                } catch (fallbackErr: CancellationException) {
                    throw fallbackErr
                } catch (fallbackErr: Exception) {
                    Log.e(TAG, "Fallback model gemini-3.8-flash also failed", fallbackErr)
                }
            }
            emit(
                BattleAiStreamEvent.Failed(
                    e.localizedMessage ?: "Unable to reach Firebase AI Logic ($modelId)."
                )
            )
        }
    }

    private fun resolvePrimaryModel(mode: BattleAiMode, overrides: Map<String, String>): String {
        val override = overrides[mode.slot.key]?.trim()
        return if (!override.isNullOrEmpty()) override else mode.slot.verifiedDefaultModelId
    }
}
