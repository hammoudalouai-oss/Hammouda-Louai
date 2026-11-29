package com.hammoudalouai.coolraybattle.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hammoudalouai.coolraybattle.core.ai.AiWorkloadSlot
import com.hammoudalouai.coolraybattle.core.cockpit.AmbientSoundEnvironment
import com.hammoudalouai.coolraybattle.ui.theme.AnimationIntensity
import com.hammoudalouai.coolraybattle.ui.theme.BattleVisualTheme
import com.hammoudalouai.coolraybattle.ui.theme.CornerRadiusStyle
import com.hammoudalouai.coolraybattle.ui.theme.GlassUsageLevel
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassSettings
import com.hammoudalouai.coolraybattle.ui.theme.NavigationChromeStyle
import com.hammoudalouai.coolraybattle.ui.theme.StudioDesignPreset
import com.hammoudalouai.coolraybattle.ui.theme.UiCustomizationConfig
import com.hammoudalouai.coolraybattle.ui.theme.UiDensityMode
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
    BATTLE_STUDIO("Battle Studio", "Dark graphite • Restrained orange rim"),
    OBSIDIAN("Obsidian", "Stealth black • Cool neutral studio"),
    TOURING("Touring", "Balanced neutral light • Warm asphalt"),
    DAYLIGHT_STUDIO("Daylight Studio", "Bright controlled showroom • True color");

    companion object {
        val OBSIDIAN_STUDIO: ShowroomLighting get() = OBSIDIAN
        val NIGHT_GARAGE: ShowroomLighting get() = TOURING
        val CRIMSON_TRACK: ShowroomLighting get() = BATTLE_STUDIO

        fun fromName(name: String?): ShowroomLighting = when (name) {
            "OBSIDIAN_STUDIO", "OBSIDIAN" -> OBSIDIAN
            "NIGHT_GARAGE", "TOURING" -> TOURING
            "CRIMSON_TRACK", "BATTLE_STUDIO" -> BATTLE_STUDIO
            "DAYLIGHT_STUDIO" -> DAYLIGHT_STUDIO
            else -> BATTLE_STUDIO
        }
    }
}

enum class DriveCockpitLayout(val label: String, val description: String) {
    MINIMAL("Minimal", "Clean primary speed, status & nav pill"),
    PERFORMANCE("Performance", "RPM, turbo pressure, coolant & telemetry focus"),
    TOURING("Touring", "Route, weather, compass & trip computer focus"),
    EVERYDAY("Everyday", "Practical time, media, connectivity & shortcuts")
}

enum class WheelFinishPreset(val id: String, val label: String, val tintRgb: FloatArray, val metallic: Float, val roughness: Float) {
    BATTLE_AXE_DARK("BATTLE_AXE_DARK", "Battle Axe Dark", floatArrayOf(0.42f, 0.45f, 0.50f), 0.92f, 0.22f),
    DIAMOND_CUT("DIAMOND_CUT", "Diamond Cut", floatArrayOf(0.76f, 0.80f, 0.86f), 0.96f, 0.14f),
    GLOSS_BLACK("GLOSS_BLACK", "Gloss Black", floatArrayOf(0.06f, 0.065f, 0.075f), 0.30f, 0.08f),
    BRONZE_TRACK("BRONZE_TRACK", "Bronze Track", floatArrayOf(0.56f, 0.43f, 0.26f), 0.90f, 0.24f);

    companion object {
        fun fromId(id: String?): WheelFinishPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BATTLE_AXE_DARK
    }
}

enum class HomeLayoutStyle {
    CINEMATIC_STAGE, // Full-bleed hero 3D stage + editorial clock + 3D-tracked hotspots + frosted widget strip
    SPLIT_COCKPIT    // 3-pane obsidian cluster + dark automotive map + full-height media player
}

enum class CockpitPersonality(val label: String, val description: String) {
    AUTOMOTIVE("Automotive", "Vehicle stage, interactive doors/windows & telemetry focus"),
    EVERYDAY("Everyday", "Practical daily widgets, media, apps & shortcuts focus"),
    CINEMATIC("Cinematic", "Pure unobstructed 3D vehicle & studio lighting showcase")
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
    val showroomLighting: ShowroomLighting = ShowroomLighting.BATTLE_STUDIO,
    val importedGlbName: String? = null,
    val importedGlbSummary: String? = null,
    val aiModelOverrides: Map<String, String> = emptyMap(),
    val hubPanelOrder: List<HubPanelId> = HubPanelId.entries,
    val hiddenHubPanels: Set<HubPanelId> = emptySet(),
    val homeNavAddress: String = "Algiers Center",
    val workNavAddress: String = "Bab Ezzouar Business District",
    val voiceSpeechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val drivingSafeBrevity: Boolean = true,
    val voiceLocaleTag: String = "en",
    val gestureMappingsRaw: String = "",
    val hiddenHomeWidgets: Set<String> = emptySet(),
    val homeWidgetOrder: List<String> = listOf("CLOCK", "NAV", "MEDIA", "TELEMETRY", "APPS", "CONTROLS"),
    val customAccentHex: Long? = null,
    val colorOverrideLocked: Boolean = false,
    val ambientSoundEnv: AmbientSoundEnvironment = AmbientSoundEnvironment.SILENT,
    val ambientVolume: Float = 0.28f,
    val interactionCuesVolume: Float = 0.42f,
    val quietDrivingMode: Boolean = false,
    val lockscreenOverlayEnabled: Boolean = false,
    val homeLayoutStyle: HomeLayoutStyle = HomeLayoutStyle.CINEMATIC_STAGE,
    val cockpitPersonality: CockpitPersonality = CockpitPersonality.AUTOMOTIVE,
    val driveCockpitLayout: DriveCockpitLayout = DriveCockpitLayout.PERFORMANCE,
    val customPaintHex: Int? = null,
    val customPaintName: String? = null,
    val wheelFinishId: String = WheelFinishPreset.BATTLE_AXE_DARK.id,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val simulateFlymeHu: Boolean = true,
    val showroomAutoOrbit: Boolean = false,
    val drawerColumns: Int = 5,
    val pinnedAppPackages: List<String> = emptyList(),
    val recentAppPackages: List<String> = emptyList(),
    val hiddenAppPackages: Set<String> = emptySet(),
    val aiModeName: String = "BALANCED",
    val ttsMuted: Boolean = false,
    val ownerVehicleName: String = "2026 Geely Coolray Battle",
    val ownerVehicleVin: String = "",
    val ownerVehiclePlate: String = "",
    val ownerVehicleOdometerKm: Int = 0,
    val ownerVehicleNotes: String = "",
    val visualThemeId: String = BattleVisualTheme.COOLRAY_BLACKLINE.id,
    val glassUsageLevel: GlassUsageLevel = GlassUsageLevel.BALANCED,
    val glassIntensity: Float = 0.68f,
    val glassTransparency: Float = 0.44f,
    val glassReflection: Float = 0.62f,
    val glassEdgeHighlight: Float = 0.60f,
    val glassTintHex: Long? = null,
    val cornerRadiusStyle: CornerRadiusStyle = CornerRadiusStyle.AUTOMOTIVE,
    val uiDensityMode: UiDensityMode = UiDensityMode.BALANCED,
    val uiFontScale: Float = 1.0f,
    val navigationStyle: NavigationChromeStyle = NavigationChromeStyle.FLOATING_DOCK,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    val customSurfaceHex: Long? = null
) {
    fun toUiCustomizationConfig(): UiCustomizationConfig = UiCustomizationConfig(
        visualTheme = BattleVisualTheme.fromId(visualThemeId),
        glass = LiquidGlassSettings(
            usageLevel = glassUsageLevel,
            glassIntensity = glassIntensity,
            transparency = glassTransparency,
            reflectionIntensity = glassReflection,
            edgeHighlight = glassEdgeHighlight,
            tintHex = glassTintHex
        ),
        cornerRadiusStyle = cornerRadiusStyle,
        densityMode = uiDensityMode,
        fontScale = uiFontScale,
        navigationStyle = navigationStyle,
        animationIntensity = if (reducedMotion) AnimationIntensity.REDUCED else animationIntensity,
        customAccentHex = customAccentHex,
        customSurfaceHex = customSurfaceHex,
        colorOverrideLocked = colorOverrideLocked,
        reducedMotion = reducedMotion
    )
}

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
        val VOICE_RATE = floatPreferencesKey("voice_speech_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val DRIVING_BREVITY = booleanPreferencesKey("driving_safe_brevity")
        val GESTURE_MAPPINGS = stringPreferencesKey("gesture_mappings_raw")
        val HIDDEN_HOME_WIDGETS = stringPreferencesKey("hidden_home_widgets")
        val CUSTOM_ACCENT_HEX = longPreferencesKey("custom_accent_hex")
        val COLOR_OVERRIDE_LOCKED = booleanPreferencesKey("color_override_locked")
        val AMBIENT_SOUND_ENV = stringPreferencesKey("ambient_sound_env")
        val LOCKSCREEN_OVERLAY = booleanPreferencesKey("lockscreen_overlay_enabled")
        val HOME_LAYOUT_STYLE = stringPreferencesKey("home_layout_style")
        val COCKPIT_PERSONALITY = stringPreferencesKey("cockpit_personality")
        val CUSTOM_PAINT_HEX = longPreferencesKey("custom_paint_hex")
        val CUSTOM_PAINT_NAME = stringPreferencesKey("custom_paint_name")
        val DRIVE_COCKPIT_LAYOUT = stringPreferencesKey("drive_cockpit_layout")
        val WHEEL_FINISH_ID = stringPreferencesKey("wheel_finish_id")
        val VOICE_LOCALE_TAG = stringPreferencesKey("voice_locale_tag")
        val HOME_WIDGET_ORDER = stringPreferencesKey("home_widget_order")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val CUE_VOLUME = floatPreferencesKey("interaction_cues_volume")
        val QUIET_DRIVING_MODE = booleanPreferencesKey("quiet_driving_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val SIMULATE_FLYME_HU = booleanPreferencesKey("simulate_flyme_hu")
        val SHOWROOM_AUTO_ORBIT = booleanPreferencesKey("showroom_auto_orbit")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val PINNED_APP_PACKAGES = stringPreferencesKey("pinned_app_packages")
        val RECENT_APP_PACKAGES = stringPreferencesKey("recent_app_packages")
        val HIDDEN_APP_PACKAGES = stringPreferencesKey("hidden_app_packages")
        val AI_MODE_NAME = stringPreferencesKey("ai_mode_name")
        val TTS_MUTED = booleanPreferencesKey("tts_muted")
        val OWNER_VEHICLE_NAME = stringPreferencesKey("owner_vehicle_name")
        val OWNER_VEHICLE_VIN = stringPreferencesKey("owner_vehicle_vin")
        val OWNER_VEHICLE_PLATE = stringPreferencesKey("owner_vehicle_plate")
        val OWNER_VEHICLE_ODO = intPreferencesKey("owner_vehicle_odometer_km")
        val OWNER_VEHICLE_NOTES = stringPreferencesKey("owner_vehicle_notes")
        val VISUAL_THEME_ID = stringPreferencesKey("visual_theme_id")
        val GLASS_USAGE_LEVEL = stringPreferencesKey("glass_usage_level")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
        val GLASS_REFLECTION = floatPreferencesKey("glass_reflection")
        val GLASS_EDGE_HIGHLIGHT = floatPreferencesKey("glass_edge_highlight")
        val GLASS_TINT_HEX = longPreferencesKey("glass_tint_hex")
        val CORNER_RADIUS_STYLE = stringPreferencesKey("corner_radius_style")
        val UI_DENSITY_MODE = stringPreferencesKey("ui_density_mode")
        val UI_FONT_SCALE = floatPreferencesKey("ui_font_scale")
        val NAVIGATION_STYLE = stringPreferencesKey("navigation_style")
        val ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val CUSTOM_SURFACE_HEX = longPreferencesKey("custom_surface_hex")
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

        val parsedHomeWidgets = prefs[Keys.HIDDEN_HOME_WIDGETS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet() ?: emptySet()

        val defaultWidgetOrder = listOf("CLOCK", "NAV", "MEDIA", "TELEMETRY", "APPS", "CONTROLS")
        val parsedWidgetOrder = prefs[Keys.HOME_WIDGET_ORDER]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.let { list -> list + defaultWidgetOrder.filter { it !in list } }
            ?: defaultWidgetOrder

        val ambientEnv = prefs[Keys.AMBIENT_SOUND_ENV]?.let { name ->
            AmbientSoundEnvironment.entries.firstOrNull { it.name == name }
        } ?: AmbientSoundEnvironment.SILENT

        BattlePreferences(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE] ?: "BATTLE",
            renderMode = prefs[Keys.RENDER_MODE]?.let { name ->
                VehicleRenderMode.entries.firstOrNull { it.name == name }
            } ?: VehicleRenderMode.INTERACTIVE_3D_PROXY,
            lodTier = prefs[Keys.LOD_TIER]?.let { name ->
                RenderLodTier.entries.firstOrNull { it.name == name }
            } ?: RenderLodTier.HOME_LOD,
            showroomLighting = ShowroomLighting.fromName(prefs[Keys.SHOWROOM_LIGHTING]),
            importedGlbName = prefs[Keys.IMPORTED_GLB_NAME],
            importedGlbSummary = prefs[Keys.IMPORTED_GLB_SUMMARY],
            aiModelOverrides = overrides,
            hubPanelOrder = parsedOrder,
            hiddenHubPanels = parsedHidden,
            homeNavAddress = prefs[Keys.HOME_NAV_ADDRESS] ?: "Algiers Center",
            workNavAddress = prefs[Keys.WORK_NAV_ADDRESS] ?: "Bab Ezzouar Business District",
            voiceSpeechRate = (prefs[Keys.VOICE_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
            voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.0f).coerceIn(0.6f, 1.5f),
            drivingSafeBrevity = prefs[Keys.DRIVING_BREVITY] ?: true,
            voiceLocaleTag = prefs[Keys.VOICE_LOCALE_TAG] ?: "en",
            gestureMappingsRaw = prefs[Keys.GESTURE_MAPPINGS] ?: "",
            hiddenHomeWidgets = parsedHomeWidgets,
            homeWidgetOrder = parsedWidgetOrder,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX],
            colorOverrideLocked = prefs[Keys.COLOR_OVERRIDE_LOCKED] ?: false,
            ambientSoundEnv = ambientEnv,
            ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: 0.28f).coerceIn(0f, 1f),
            interactionCuesVolume = (prefs[Keys.CUE_VOLUME] ?: 0.42f).coerceIn(0f, 1f),
            quietDrivingMode = prefs[Keys.QUIET_DRIVING_MODE] ?: false,
            lockscreenOverlayEnabled = prefs[Keys.LOCKSCREEN_OVERLAY] ?: false,
            homeLayoutStyle = prefs[Keys.HOME_LAYOUT_STYLE]?.let { name ->
                HomeLayoutStyle.entries.firstOrNull { it.name == name }
            } ?: HomeLayoutStyle.CINEMATIC_STAGE,
            cockpitPersonality = prefs[Keys.COCKPIT_PERSONALITY]?.let { name ->
                CockpitPersonality.entries.firstOrNull { it.name == name }
            } ?: CockpitPersonality.AUTOMOTIVE,
            driveCockpitLayout = prefs[Keys.DRIVE_COCKPIT_LAYOUT]?.let { name ->
                DriveCockpitLayout.entries.firstOrNull { it.name == name }
            } ?: DriveCockpitLayout.PERFORMANCE,
            customPaintHex = prefs[Keys.CUSTOM_PAINT_HEX]?.toInt(),
            customPaintName = prefs[Keys.CUSTOM_PAINT_NAME],
            wheelFinishId = prefs[Keys.WHEEL_FINISH_ID] ?: WheelFinishPreset.BATTLE_AXE_DARK.id,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            simulateFlymeHu = prefs[Keys.SIMULATE_FLYME_HU] ?: true,
            showroomAutoOrbit = prefs[Keys.SHOWROOM_AUTO_ORBIT] ?: false,
            drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 5).coerceIn(3, 6),
            pinnedAppPackages = prefs[Keys.PINNED_APP_PACKAGES]?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
            recentAppPackages = prefs[Keys.RECENT_APP_PACKAGES]?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
            hiddenAppPackages = prefs[Keys.HIDDEN_APP_PACKAGES]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            aiModeName = prefs[Keys.AI_MODE_NAME] ?: "BALANCED",
            ttsMuted = prefs[Keys.TTS_MUTED] ?: false,
            ownerVehicleName = prefs[Keys.OWNER_VEHICLE_NAME] ?: "2026 Geely Coolray Battle",
            ownerVehicleVin = prefs[Keys.OWNER_VEHICLE_VIN] ?: "",
            ownerVehiclePlate = prefs[Keys.OWNER_VEHICLE_PLATE] ?: "",
            ownerVehicleOdometerKm = (prefs[Keys.OWNER_VEHICLE_ODO] ?: 0).coerceAtLeast(0),
            ownerVehicleNotes = prefs[Keys.OWNER_VEHICLE_NOTES] ?: "",
            visualThemeId = prefs[Keys.VISUAL_THEME_ID] ?: BattleVisualTheme.COOLRAY_BLACKLINE.id,
            glassUsageLevel = GlassUsageLevel.fromName(prefs[Keys.GLASS_USAGE_LEVEL]),
            glassIntensity = (prefs[Keys.GLASS_INTENSITY] ?: 0.68f).coerceIn(0f, 1f),
            glassTransparency = (prefs[Keys.GLASS_TRANSPARENCY] ?: 0.44f).coerceIn(0f, 1f),
            glassReflection = (prefs[Keys.GLASS_REFLECTION] ?: 0.62f).coerceIn(0f, 1f),
            glassEdgeHighlight = (prefs[Keys.GLASS_EDGE_HIGHLIGHT] ?: 0.60f).coerceIn(0f, 1f),
            glassTintHex = prefs[Keys.GLASS_TINT_HEX],
            cornerRadiusStyle = CornerRadiusStyle.fromName(prefs[Keys.CORNER_RADIUS_STYLE]),
            uiDensityMode = UiDensityMode.fromName(prefs[Keys.UI_DENSITY_MODE]),
            uiFontScale = (prefs[Keys.UI_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            navigationStyle = NavigationChromeStyle.fromName(prefs[Keys.NAVIGATION_STYLE]),
            animationIntensity = AnimationIntensity.fromName(prefs[Keys.ANIMATION_INTENSITY]),
            customSurfaceHex = prefs[Keys.CUSTOM_SURFACE_HEX]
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

    suspend fun setVoiceTuning(rate: Float, pitch: Float, drivingBrevity: Boolean) {
        context.battleDataStore.edit {
            it[Keys.VOICE_RATE] = rate.coerceIn(0.6f, 1.8f)
            it[Keys.VOICE_PITCH] = pitch.coerceIn(0.6f, 1.5f)
            it[Keys.DRIVING_BREVITY] = drivingBrevity
        }
    }

    suspend fun setGestureMappingsRaw(raw: String) {
        context.battleDataStore.edit { it[Keys.GESTURE_MAPPINGS] = raw }
    }

    suspend fun setHiddenHomeWidgets(hidden: Set<String>) {
        context.battleDataStore.edit { it[Keys.HIDDEN_HOME_WIDGETS] = hidden.joinToString(",") }
    }

    suspend fun setCustomAccentOverride(hex: Long?, locked: Boolean) {
        context.battleDataStore.edit {
            if (hex == null) it.remove(Keys.CUSTOM_ACCENT_HEX) else it[Keys.CUSTOM_ACCENT_HEX] = hex
            it[Keys.COLOR_OVERRIDE_LOCKED] = locked
        }
    }

    suspend fun setAmbientSoundEnvironment(env: AmbientSoundEnvironment) {
        context.battleDataStore.edit { it[Keys.AMBIENT_SOUND_ENV] = env.name }
    }

    suspend fun setLockscreenOverlayEnabled(enabled: Boolean) {
        context.battleDataStore.edit { it[Keys.LOCKSCREEN_OVERLAY] = enabled }
    }

    suspend fun setHomeLayoutStyle(style: HomeLayoutStyle) {
        context.battleDataStore.edit { it[Keys.HOME_LAYOUT_STYLE] = style.name }
    }

    suspend fun setCockpitPersonality(personality: CockpitPersonality) {
        context.battleDataStore.edit { it[Keys.COCKPIT_PERSONALITY] = personality.name }
    }

    suspend fun setCustomPaint(hex: Int?, name: String?) {
        context.battleDataStore.edit {
            if (hex == null) it.remove(Keys.CUSTOM_PAINT_HEX) else it[Keys.CUSTOM_PAINT_HEX] = hex.toLong()
            if (name.isNullOrBlank()) it.remove(Keys.CUSTOM_PAINT_NAME) else it[Keys.CUSTOM_PAINT_NAME] = name
        }
    }

    suspend fun moveHubPanelAtomic(panelId: HubPanelId, moveUp: Boolean) {
        context.battleDataStore.edit { prefs ->
            val current = prefs[Keys.HUB_PANEL_ORDER]
                ?.split(",")
                ?.mapNotNull { n -> HubPanelId.entries.firstOrNull { it.name == n } }
                ?.distinct()
                ?.let { list -> list + HubPanelId.entries.filter { it !in list } }
                ?.toMutableList()
                ?: HubPanelId.entries.toMutableList()
            val idx = current.indexOf(panelId)
            if (idx < 0) return@edit
            val targetIdx = if (moveUp) (idx - 1).coerceAtLeast(0) else (idx + 1).coerceAtMost(current.lastIndex)
            if (targetIdx != idx) {
                val item = current.removeAt(idx)
                current.add(targetIdx, item)
                prefs[Keys.HUB_PANEL_ORDER] = current.joinToString(",") { it.name }
            }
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

    suspend fun setDriveCockpitLayout(layout: DriveCockpitLayout) {
        context.battleDataStore.edit { it[Keys.DRIVE_COCKPIT_LAYOUT] = layout.name }
    }

    suspend fun setWheelFinishId(finishId: String) {
        context.battleDataStore.edit { it[Keys.WHEEL_FINISH_ID] = finishId }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.battleDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.battleDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setSimulateFlymeHu(enabled: Boolean) {
        context.battleDataStore.edit { it[Keys.SIMULATE_FLYME_HU] = enabled }
    }

    suspend fun setShowroomAutoOrbit(enabled: Boolean) {
        context.battleDataStore.edit { it[Keys.SHOWROOM_AUTO_ORBIT] = enabled }
    }

    suspend fun setDrawerColumns(columns: Int) {
        context.battleDataStore.edit { it[Keys.DRAWER_COLUMNS] = columns.coerceIn(3, 6) }
    }

    suspend fun setPinnedAppPackages(packages: List<String>) {
        context.battleDataStore.edit { it[Keys.PINNED_APP_PACKAGES] = packages.distinct().joinToString(",") }
    }

    suspend fun recordRecentAppLaunch(packageName: String) {
        context.battleDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_APP_PACKAGES]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(packageName) + current.filterNot { it == packageName }).take(8)
            prefs[Keys.RECENT_APP_PACKAGES] = updated.joinToString(",")
        }
    }

    suspend fun setHiddenAppPackages(packages: Set<String>) {
        context.battleDataStore.edit { it[Keys.HIDDEN_APP_PACKAGES] = packages.joinToString(",") }
    }

    suspend fun setHomeWidgetOrder(order: List<String>) {
        context.battleDataStore.edit { it[Keys.HOME_WIDGET_ORDER] = order.distinct().joinToString(",") }
    }

    suspend fun setAiUiPreferences(aiModeName: String, ttsMuted: Boolean, voiceLocaleTag: String) {
        context.battleDataStore.edit {
            it[Keys.AI_MODE_NAME] = aiModeName
            it[Keys.TTS_MUTED] = ttsMuted
            it[Keys.VOICE_LOCALE_TAG] = voiceLocaleTag
        }
    }

    suspend fun setAudioMixing(ambientVol: Float, cuesVol: Float, quietDriving: Boolean) {
        context.battleDataStore.edit {
            it[Keys.AMBIENT_VOLUME] = ambientVol.coerceIn(0f, 1f)
            it[Keys.CUE_VOLUME] = cuesVol.coerceIn(0f, 1f)
            it[Keys.QUIET_DRIVING_MODE] = quietDriving
        }
    }

    suspend fun saveOwnerVehicleMetadata(
        name: String,
        vin: String,
        plate: String,
        odometerKm: Int,
        notes: String
    ) {
        context.battleDataStore.edit {
            it[Keys.OWNER_VEHICLE_NAME] = name.trim().ifEmpty { "2026 Geely Coolray Battle" }
            it[Keys.OWNER_VEHICLE_VIN] = vin.trim().uppercase()
            it[Keys.OWNER_VEHICLE_PLATE] = plate.trim().uppercase()
            it[Keys.OWNER_VEHICLE_ODO] = odometerKm.coerceAtLeast(0)
            it[Keys.OWNER_VEHICLE_NOTES] = notes.trim()
        }
    }

    suspend fun setVisualTheme(theme: BattleVisualTheme, applyRecommendedGlass: Boolean = true) {
        context.battleDataStore.edit { prefs ->
            prefs[Keys.VISUAL_THEME_ID] = theme.id
            prefs[Keys.ACTIVE_PROFILE] = theme.linkedAccentPreset.id
            if (applyRecommendedGlass) {
                val rec = theme.recommendedGlass
                prefs[Keys.GLASS_USAGE_LEVEL] = rec.usageLevel.name
                prefs[Keys.GLASS_INTENSITY] = rec.glassIntensity
                prefs[Keys.GLASS_TRANSPARENCY] = rec.transparency
                prefs[Keys.GLASS_REFLECTION] = rec.reflectionIntensity
                prefs[Keys.GLASS_EDGE_HIGHLIGHT] = rec.edgeHighlight
                if (rec.tintHex == null) prefs.remove(Keys.GLASS_TINT_HEX) else prefs[Keys.GLASS_TINT_HEX] = rec.tintHex
            }
        }
    }

    suspend fun setLiquidGlassSettings(settings: LiquidGlassSettings) {
        context.battleDataStore.edit { prefs ->
            prefs[Keys.GLASS_USAGE_LEVEL] = settings.usageLevel.name
            prefs[Keys.GLASS_INTENSITY] = settings.glassIntensity.coerceIn(0f, 1f)
            prefs[Keys.GLASS_TRANSPARENCY] = settings.transparency.coerceIn(0f, 1f)
            prefs[Keys.GLASS_REFLECTION] = settings.reflectionIntensity.coerceIn(0f, 1f)
            prefs[Keys.GLASS_EDGE_HIGHLIGHT] = settings.edgeHighlight.coerceIn(0f, 1f)
            if (settings.tintHex == null) prefs.remove(Keys.GLASS_TINT_HEX) else prefs[Keys.GLASS_TINT_HEX] = settings.tintHex
        }
    }

    suspend fun setCornerRadiusStyle(style: CornerRadiusStyle) {
        context.battleDataStore.edit { it[Keys.CORNER_RADIUS_STYLE] = style.name }
    }

    suspend fun setUiDensityMode(mode: UiDensityMode) {
        context.battleDataStore.edit { it[Keys.UI_DENSITY_MODE] = mode.name }
    }

    suspend fun setUiFontScale(scale: Float) {
        context.battleDataStore.edit { it[Keys.UI_FONT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setNavigationStyle(style: NavigationChromeStyle) {
        context.battleDataStore.edit { it[Keys.NAVIGATION_STYLE] = style.name }
    }

    suspend fun setAnimationIntensity(intensity: AnimationIntensity) {
        context.battleDataStore.edit {
            it[Keys.ANIMATION_INTENSITY] = intensity.name
            it[Keys.REDUCED_MOTION] = (intensity == AnimationIntensity.REDUCED)
        }
    }

    suspend fun setCustomSurfaceHex(hex: Long?) {
        context.battleDataStore.edit {
            if (hex == null) it.remove(Keys.CUSTOM_SURFACE_HEX) else it[Keys.CUSTOM_SURFACE_HEX] = hex
        }
    }

    suspend fun applyStudioPreset(preset: StudioDesignPreset) {
        context.battleDataStore.edit { prefs ->
            prefs[Keys.VISUAL_THEME_ID] = preset.visualTheme.id
            prefs[Keys.ACTIVE_PROFILE] = preset.visualTheme.linkedAccentPreset.id
            prefs[Keys.GLASS_USAGE_LEVEL] = preset.glass.usageLevel.name
            prefs[Keys.GLASS_INTENSITY] = preset.glass.glassIntensity
            prefs[Keys.GLASS_TRANSPARENCY] = preset.glass.transparency
            prefs[Keys.GLASS_REFLECTION] = preset.glass.reflectionIntensity
            prefs[Keys.GLASS_EDGE_HIGHLIGHT] = preset.glass.edgeHighlight
            prefs.remove(Keys.GLASS_TINT_HEX)
            prefs[Keys.CORNER_RADIUS_STYLE] = preset.cornerStyle.name
            prefs[Keys.UI_DENSITY_MODE] = preset.density.name
            prefs[Keys.NAVIGATION_STYLE] = preset.navStyle.name
            prefs[Keys.ANIMATION_INTENSITY] = preset.animation.name
            prefs[Keys.REDUCED_MOTION] = (preset.animation == AnimationIntensity.REDUCED)
            prefs[Keys.COLOR_OVERRIDE_LOCKED] = false
            prefs.remove(Keys.CUSTOM_ACCENT_HEX)
            prefs.remove(Keys.CUSTOM_SURFACE_HEX)
        }
    }

    suspend fun resetCustomizationToDefaults() {
        context.battleDataStore.edit { prefs ->
            val def = BattleVisualTheme.COOLRAY_BLACKLINE
            prefs[Keys.VISUAL_THEME_ID] = def.id
            prefs[Keys.ACTIVE_PROFILE] = def.linkedAccentPreset.id
            prefs[Keys.GLASS_USAGE_LEVEL] = def.recommendedGlass.usageLevel.name
            prefs[Keys.GLASS_INTENSITY] = def.recommendedGlass.glassIntensity
            prefs[Keys.GLASS_TRANSPARENCY] = def.recommendedGlass.transparency
            prefs[Keys.GLASS_REFLECTION] = def.recommendedGlass.reflectionIntensity
            prefs[Keys.GLASS_EDGE_HIGHLIGHT] = def.recommendedGlass.edgeHighlight
            prefs.remove(Keys.GLASS_TINT_HEX)
            prefs[Keys.CORNER_RADIUS_STYLE] = CornerRadiusStyle.AUTOMOTIVE.name
            prefs[Keys.UI_DENSITY_MODE] = UiDensityMode.BALANCED.name
            prefs[Keys.UI_FONT_SCALE] = 1.0f
            prefs[Keys.NAVIGATION_STYLE] = NavigationChromeStyle.FLOATING_DOCK.name
            prefs[Keys.ANIMATION_INTENSITY] = AnimationIntensity.FULL.name
            prefs[Keys.REDUCED_MOTION] = false
            prefs[Keys.COLOR_OVERRIDE_LOCKED] = false
            prefs.remove(Keys.CUSTOM_ACCENT_HEX)
            prefs.remove(Keys.CUSTOM_SURFACE_HEX)
            prefs.remove(Keys.HIDDEN_HOME_WIDGETS)
            prefs.remove(Keys.HOME_WIDGET_ORDER)
        }
    }
}
