package com.hammoudalouai.coolraybattle.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hammoudalouai.coolraybattle.core.ai.AiWorkloadSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.battleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "coolray_battle_prefs"
)

enum class VehicleRenderMode(val label: String) {
    INTERACTIVE_3D_PROXY("Sculpted 3D"),
    EXTERNAL_GLB("External GLB")
}

enum class RenderLodTier(val label: String, val targetFps: Int) {
    HOME_LOD("Home Adaptive", 60),
    SHOWROOM_LOD("Showroom HQ", 60)
}

enum class ShowroomLighting(val label: String, val subtitle: String) {
    OBSIDIAN_STUDIO("Obsidian Studio", "Cool architectural softbox"),
    NIGHT_GARAGE("Night Garage", "Moody slate & warm rim"),
    CRIMSON_TRACK("Crimson Stage", "Battle red showcase glow")
}

enum class HubPanelId(val title: String, val description: String) {
    NAVIGATION("Navigation Shortcuts", "1-tap Google Maps routes & POIs"),
    MEDIA("Media Transport", "Android AudioManager deck & volume"),
    PINNED_APPS("Quick Launch Apps", "Installed Android apps & full drawer"),
    VEHICLE_SUMMARY("Vehicle Telemetry", "Honest connection & Demo status"),
    HOST_DEVICE("Host Device Monitor", "Phone battery, RAM, thermal & compass"),
    BATTLE_AI_QUICK("Battle AI Co-Pilot", "Fast jump to Gemini chat & voice")
}

data class BattlePreferences(
    val activeProfileId: String = "BATTLE",
    val renderMode: VehicleRenderMode = VehicleRenderMode.INTERACTIVE_3D_PROXY,
    val lodTier: RenderLodTier = RenderLodTier.HOME_LOD,
    val showroomLighting: ShowroomLighting = ShowroomLighting.OBSIDIAN_STUDIO,
    val importedGlbName: String? = null,
    val importedGlbSummary: String? = null,
    val aiModelOverrides: Map<String, String> = emptyMap(),
    val hubPanelOrder: List<HubPanelId> = HubPanelId.entries,
    val hiddenHubPanels: Set<HubPanelId> = emptySet(),
    val homeNavAddress: String = "Algiers Center",
    val workNavAddress: String = "Bab Ezzouar Business District"
)

class BattlePreferencesStore(private val context: Context) {

    private object Keys {
        val ACTIVE_PROFILE = stringPreferencesKey("active_profile_id")
        val RENDER_MODE = stringPreferencesKey("vehicle_render_mode")
        val LOD_TIER = stringPreferencesKey("render_lod_tier")
        val SHOWROOM_LIGHTING = stringPreferencesKey("showroom_lighting")
        val IMPORTED_GLB_NAME = stringPreferencesKey("imported_glb_name")
        val IMPORTED_GLB_SUMMARY = stringPreferencesKey("imported_glb_summary")
        val HUB_PANEL_ORDER = stringPreferencesKey("hub_panel_order")
        val HIDDEN_HUB_PANELS = stringPreferencesKey("hidden_hub_panels")
        val HOME_NAV_ADDRESS = stringPreferencesKey("home_nav_address")
        val WORK_NAV_ADDRESS = stringPreferencesKey("work_nav_address")
        fun aiModelOverride(slotKey: String) = stringPreferencesKey("ai_model_override_$slotKey")
    }

    val preferences: Flow<BattlePreferences> = context.battleDataStore.data.map { prefs ->
        val overrides = buildMap {
            AiWorkloadSlot.entries.forEach { slot ->
                val value = prefs[Keys.aiModelOverride(slot.key)]
                if (!value.isNullOrBlank()) {
                    put(slot.key, value)
                }
            }
        }
        val parsedOrder = prefs[Keys.HUB_PANEL_ORDER]
            ?.split(",")
            ?.mapNotNull { name -> HubPanelId.entries.firstOrNull { it.name == name } }
            ?.distinct()
            ?.let { list ->
                val missing = HubPanelId.entries.filter { it !in list }
                list + missing
            } ?: HubPanelId.entries

        val parsedHidden = prefs[Keys.HIDDEN_HUB_PANELS]
            ?.split(",")
            ?.mapNotNull { name -> HubPanelId.entries.firstOrNull { it.name == name } }
            ?.toSet() ?: emptySet()

        BattlePreferences(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE] ?: "BATTLE",
            renderMode = prefs[Keys.RENDER_MODE]?.let { name ->
                VehicleRenderMode.entries.firstOrNull { it.name == name }
            } ?: VehicleRenderMode.INTERACTIVE_3D_PROXY,
            lodTier = prefs[Keys.LOD_TIER]?.let { name ->
                RenderLodTier.entries.firstOrNull { it.name == name }
            } ?: RenderLodTier.HOME_LOD,
            showroomLighting = prefs[Keys.SHOWROOM_LIGHTING]?.let { name ->
                ShowroomLighting.entries.firstOrNull { it.name == name }
            } ?: ShowroomLighting.OBSIDIAN_STUDIO,
            importedGlbName = prefs[Keys.IMPORTED_GLB_NAME],
            importedGlbSummary = prefs[Keys.IMPORTED_GLB_SUMMARY],
            aiModelOverrides = overrides,
            hubPanelOrder = parsedOrder,
            hiddenHubPanels = parsedHidden,
            homeNavAddress = prefs[Keys.HOME_NAV_ADDRESS] ?: "Algiers Center",
            workNavAddress = prefs[Keys.WORK_NAV_ADDRESS] ?: "Bab Ezzouar Business District"
        )
    }

    suspend fun setActiveProfile(profileId: String) {
        context.battleDataStore.edit { it[Keys.ACTIVE_PROFILE] = profileId }
    }

    suspend fun setRenderMode(mode: VehicleRenderMode) {
        context.battleDataStore.edit { it[Keys.RENDER_MODE] = mode.name }
    }

    suspend fun setLodTier(tier: RenderLodTier) {
        context.battleDataStore.edit { it[Keys.LOD_TIER] = tier.name }
    }

    suspend fun setShowroomLighting(lighting: ShowroomLighting) {
        context.battleDataStore.edit { it[Keys.SHOWROOM_LIGHTING] = lighting.name }
    }

    suspend fun saveImportedGlbMetadata(name: String, summary: String) {
        context.battleDataStore.edit {
            it[Keys.IMPORTED_GLB_NAME] = name
            it[Keys.IMPORTED_GLB_SUMMARY] = summary
            it[Keys.RENDER_MODE] = VehicleRenderMode.EXTERNAL_GLB.name
        }
    }

    suspend fun clearImportedGlbMetadata() {
        context.battleDataStore.edit {
            it.remove(Keys.IMPORTED_GLB_NAME)
            it.remove(Keys.IMPORTED_GLB_SUMMARY)
            it[Keys.RENDER_MODE] = VehicleRenderMode.INTERACTIVE_3D_PROXY.name
        }
    }

    suspend fun setHubPanelOrder(order: List<HubPanelId>) {
        context.battleDataStore.edit {
            it[Keys.HUB_PANEL_ORDER] = order.joinToString(",") { p -> p.name }
        }
    }

    suspend fun setHiddenHubPanels(hidden: Set<HubPanelId>) {
        context.battleDataStore.edit {
            it[Keys.HIDDEN_HUB_PANELS] = hidden.joinToString(",") { p -> p.name }
        }
    }

    suspend fun setNavShortcuts(homeAddress: String, workAddress: String) {
        context.battleDataStore.edit {
            if (homeAddress.isNotBlank()) it[Keys.HOME_NAV_ADDRESS] = homeAddress.trim()
            if (workAddress.isNotBlank()) it[Keys.WORK_NAV_ADDRESS] = workAddress.trim()
        }
    }

    suspend fun setAiModelOverride(slot: AiWorkloadSlot, modelId: String) {
        context.battleDataStore.edit { prefs ->
            val cleaned = modelId.trim()
            if (cleaned.isEmpty() || cleaned == slot.verifiedDefaultModelId) {
                prefs.remove(Keys.aiModelOverride(slot.key))
            } else {
                prefs[Keys.aiModelOverride(slot.key)] = cleaned
            }
        }
    }

    suspend fun resetAllAiModelOverrides() {
        context.battleDataStore.edit { prefs ->
            AiWorkloadSlot.entries.forEach { slot ->
                prefs.remove(Keys.aiModelOverride(slot.key))
            }
        }
    }
}
