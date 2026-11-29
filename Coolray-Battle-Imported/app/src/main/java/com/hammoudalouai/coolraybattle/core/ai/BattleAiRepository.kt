package com.hammoudalouai.coolraybattle.core.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.hammoudalouai.coolraybattle.data.local.CareDraftExtractor
import com.hammoudalouai.coolraybattle.data.local.CareEventDraft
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
        val executionChain = AiModelRegistry.resolveExecutionChain(
            slot = mode.slot,
            overrides = overrides,
            cloudProvisioned = true
        )
        val cloudCandidates = executionChain.filter { !it.startsWith("offline_") && !it.startsWith("static_") }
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

        for (candidateModelId in cloudCandidates) {
            val accumulated = StringBuilder()
            try {
                withTimeout(60_000L) {
                    val model = Firebase.ai.generativeModel(
                        modelName = candidateModelId,
                        systemInstruction = fullSystemInstruction
                    )
                    val chat = model.startChat(history = priorTurns)
                    chat.sendMessageStream(userPrompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            emit(BattleAiStreamEvent.Chunk(accumulated.toString(), candidateModelId))
                        }
                    }
                }
                if (accumulated.isNotBlank()) {
                    emit(BattleAiStreamEvent.Completed(accumulated.toString().trim(), candidateModelId))
                    return@flow
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Model $candidateModelId timed out; advancing fallback chain", e)
            } catch (e: Exception) {
                Log.w(TAG, "Firebase AI Logic error on $candidateModelId; trying next fallback", e)
            }
        }

        val offline = OfflineLocalCommandEngine.generateReply(userPrompt, vehicleContextNote)
        emit(BattleAiStreamEvent.Completed(offline.text, offline.engineId))
    }

    suspend fun extractCareDraftFromReceiptBitmap(
        bitmap: Bitmap,
        overrides: Map<String, String>
    ): Result<CareEventDraft> {
        val modelId = overrides[AiWorkloadSlot.GENERAL_MULTIMODAL.key]?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: AiWorkloadSlot.GENERAL_MULTIMODAL.verifiedDefaultModelId
        return try {
            withTimeout(45_000L) {
                val model = Firebase.ai.generativeModel(modelName = modelId)
                val prompt = content {
                    image(bitmap)
                    text(
                        """
                        Extract maintenance / service receipt fields from this image as pure JSON only:
                        {"category":"Oil Change|Wash|Tires|Brakes|Filter|Battery|Repair|Inspection|General","title":"...","odometerKm":null,"brand":null,"specification":null,"costDzd":null,"notes":"..."}
                        NEVER guess or invent missing numbers or brands; use null when absent.
                        """.trimIndent()
                    )
                }
                val response = model.generateContent(prompt)
                val raw = response.text.orEmpty()
                val parsed = CareDraftExtractor.parseJsonOcrDraft(raw, "Scanned receipt image")
                if (parsed != null) {
                    Result.success(parsed)
                } else {
                    Result.failure(IllegalStateException("Receipt OCR did not return structured JSON."))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Receipt OCR failed/offline on $modelId: ${e.message}")
            Result.failure(e)
        }
    }

    private fun resolvePrimaryModel(mode: BattleAiMode, overrides: Map<String, String>): String {
        val override = overrides[mode.slot.key]?.trim()
        return if (!override.isNullOrEmpty()) override else mode.slot.verifiedDefaultModelId
    }
}
