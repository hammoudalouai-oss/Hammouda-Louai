package com.hammoudalouai.coolraybattle.core.ai

/**
 * Workload slots for COOLRAY BATTLE AI routing.
 * Never hardcode unverified model IDs directly in UI or ViewModels — always resolve through AiModelRegistry.
 */
enum class AiWorkloadSlot(
    val key: String,
    val title: String,
    val verifiedDefaultModelId: String,
    val fallbackChain: List<String>,
    val billingRequirement: String,
    val apiBackendNote: String
) {
    FAST_COMMANDS(
        key = "fast_commands",
        title = "Low-Latency Cockpit & Driving Replies",
        verifiedDefaultModelId = "gemini-3.5-flash-lite",
        fallbackChain = listOf("gemini-3.8-flash", "offline_local_command_engine"),
        billingRequirement = "No billing required (Gemini Developer API free tier)",
        apiBackendNote = "Firebase AI Logic (Gemini Developer API)"
    ),
    GENERAL_MULTIMODAL(
        key = "general_multimodal",
        title = "Multilingual Chat (Darija/FR/EN), Receipt OCR & Maps Grounding",
        verifiedDefaultModelId = "gemini-3.8-flash",
        fallbackChain = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "offline_local_command_engine"),
        billingRequirement = "No billing required (Gemini Developer API free tier)",
        apiBackendNote = "Firebase AI Logic (Gemini Developer API)"
    ),
    DEEP_REASONING(
        key = "deep_reasoning",
        title = "Deep OBD-II Diagnostic Reasoning",
        verifiedDefaultModelId = "gemini-4-argon",
        fallbackChain = listOf("gemini-3.8-flash", "offline_dtc_reference_table"),
        billingRequirement = "Blaze billing required (auto-falls back to gemini-3.8-flash)",
        apiBackendNote = "Firebase AI Logic (Blaze Tier)"
    ),
    IMAGE_GENERATION(
        key = "image_generation",
        title = "Showroom Studio Image Generation (1K / 2K / 4K)",
        verifiedDefaultModelId = "gemini-nano-banana-2.1",
        fallbackChain = listOf("gemini-3-pro-image", "static_studio_reference_fallback"),
        billingRequirement = "Blaze billing required; uses ResponseModality.IMAGE",
        apiBackendNote = "Firebase AI Logic (Nano Banana family)"
    ),
    LIVE_VOICE(
        key = "live_voice",
        title = "Real-Time Bidirectional Voice",
        verifiedDefaultModelId = "gemini-3.1-flash-live-preview",
        fallbackChain = listOf("android_speech_plus_gemini_3_5_flash_lite", "offline_local_voice_commands"),
        billingRequirement = "Gemini Developer API preview; falls back to SpeechRecognizer + TTS",
        apiBackendNote = "Firebase AI Logic Live API (Gemini Developer API)"
    )
}

data class AiModelSlotConfig(
    val slot: AiWorkloadSlot,
    val activeModelId: String,
    val isUserOverridden: Boolean,
    val fallbackChain: List<String>,
    val billingRequirement: String,
    val cloudProvisioned: Boolean
)

/**
 * Configurable AI Model Registry.
 * Defaults strictly to model IDs verified against official Firebase AI Logic documentation
 * (firebase.google.com/docs/ai-logic/models) and allows runtime override/reset without app rebuilds.
 */
object AiModelRegistry {

    fun buildConfigs(
        overrides: Map<String, String>,
        cloudProvisioned: Boolean
    ): List<AiModelSlotConfig> {
        return AiWorkloadSlot.entries.map { slot ->
            val override = overrides[slot.key]?.trim()?.takeIf { it.isNotEmpty() }
            AiModelSlotConfig(
                slot = slot,
                activeModelId = override ?: slot.verifiedDefaultModelId,
                isUserOverridden = override != null,
                fallbackChain = slot.fallbackChain,
                billingRequirement = slot.billingRequirement,
                cloudProvisioned = cloudProvisioned
            )
        }
    }

    /**
     * Resolves the ordered execution chain for a given workload slot, guaranteeing
     * an offline local fallback is always present when cloud AI is disabled or unreachable.
     */
    fun resolveExecutionChain(
        slot: AiWorkloadSlot,
        overrides: Map<String, String>,
        cloudProvisioned: Boolean
    ): List<String> {
        val primary = overrides[slot.key]?.trim()?.takeIf { it.isNotEmpty() }
            ?: slot.verifiedDefaultModelId
        return if (!cloudProvisioned) {
            listOf(slot.fallbackChain.last())
        } else {
            (listOf(primary) + slot.fallbackChain).distinct()
        }
    }
}
