package com.hammoudalouai.coolraybattle.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hammoudalouai.coolraybattle.core.ai.AiModelRegistry
import com.hammoudalouai.coolraybattle.core.ai.AiModelSlotConfig
import com.hammoudalouai.coolraybattle.core.ai.AiWorkloadSlot
import com.hammoudalouai.coolraybattle.core.ai.BattleAiMode
import com.hammoudalouai.coolraybattle.core.ai.BattleAiRepository
import com.hammoudalouai.coolraybattle.core.ai.BattleAiStreamEvent
import com.hammoudalouai.coolraybattle.core.ai.BattleChatMessage
import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityDetector
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.cockpit.LiveWeatherRepository
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.cockpit.NavigationShortcutsHelper
import com.hammoudalouai.coolraybattle.core.cockpit.SystemMediaController
import com.hammoudalouai.coolraybattle.core.cockpit.WeatherSnapshot
import com.hammoudalouai.coolraybattle.core.registry.BattleModuleRegistry
import com.hammoudalouai.coolraybattle.core.registry.BattleModuleState
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetryCollector
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.AuditLogEntity
import com.hammoudalouai.coolraybattle.data.local.BattleDatabase
import com.hammoudalouai.coolraybattle.data.local.BattleLocalRepository
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.BattlePreferencesStore
import com.hammoudalouai.coolraybattle.data.local.HubPanelId
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.data.local.VehicleProfileEntity
import com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode
import com.hammoudalouai.coolraybattle.data.local.VerifiedMaintenanceEntity
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackState
import com.hammoudalouai.coolraybattle.garage3d.GlbAssetInspector
import com.hammoudalouai.coolraybattle.launcher.InstalledAppInfo
import com.hammoudalouai.coolraybattle.launcher.InstalledAppsRepository
import com.hammoudalouai.coolraybattle.launcher.LauncherModeManager
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoScenario
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoVehicleRepository
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import com.hammoudalouai.coolraybattle.vehicle.gateway.CabinQuickPreset
import com.hammoudalouai.coolraybattle.vehicle.gateway.VehicleGatewayCoordinator
import com.hammoudalouai.coolraybattle.vehicle.gateway.VisualPreviewPose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

class CoolrayBattleViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BattleDatabase.getInstance(application)
    private val localRepository = BattleLocalRepository(database)
    private val preferencesStore = BattlePreferencesStore(application)
    private val deviceCollector = DeviceTelemetryCollector(application)
    private val demoRepository = DemoVehicleRepository()
    private val gatewayCoordinator = VehicleGatewayCoordinator(viewModelScope, demoRepository)
    private val moduleRegistry = BattleModuleRegistry()
    private val installedAppsRepository = InstalledAppsRepository(application)
    private val launcherModeManager = LauncherModeManager(application)
    private val mediaController = SystemMediaController(application)
    private val battleAiRepository = BattleAiRepository()
    val assetPackManager = CoolrayAssetPackManager(application)
    val assetPackState: StateFlow<CoolrayAssetPackState> = assetPackManager.state
    private val msgIdCounter = AtomicLong(10L)

    val preferences: StateFlow<BattlePreferences> = preferencesStore.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, BattlePreferences())

    val activeAccentPreset: StateFlow<BattleAccentPreset> = preferences
        .map { BattleAccentPreset.fromId(it.activeProfileId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BattleAccentPreset.BATTLE)

    val profiles: StateFlow<List<VehicleProfileEntity>> = localRepository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val verifiedMaintenanceRecords: StateFlow<List<VerifiedMaintenanceEntity>> =
        localRepository.verifiedMaintenance
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = localRepository.recentAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val deviceTelemetry: StateFlow<DeviceTelemetrySnapshot> = deviceCollector.snapshot
    val operatingMode: StateFlow<OperatingMode> = gatewayCoordinator.operatingMode
    val demoScenario: StateFlow<DemoScenario> = demoRepository.scenario
    val activeVehicleTelemetry: StateFlow<VehicleTelemetrySnapshot?> =
        gatewayCoordinator.activeVehicleTelemetry
    val visualPreviewPose: StateFlow<VisualPreviewPose> = gatewayCoordinator.visualPreviewPose

    val capabilities: StateFlow<Map<VehicleFeature, FeatureCapability>> = combine(
        deviceTelemetry,
        gatewayCoordinator.connectedInterfaceState
    ) { device, connected ->
        CapabilityDetector.evaluateAll(device, connected)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        CapabilityDetector.evaluateAll(deviceCollector.snapshot.value)
    )

    val moduleStates: StateFlow<List<BattleModuleState>> = moduleRegistry.modules

    val aiModelConfigs: StateFlow<List<AiModelSlotConfig>> = preferences
        .map { prefs ->
            AiModelRegistry.buildConfigs(
                overrides = prefs.aiModelOverrides,
                cloudProvisioned = true
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AiModelRegistry.buildConfigs(emptyMap(), cloudProvisioned = true)
        )

    private val _selectedCamera = MutableStateFlow(CameraPreset.THREE_QUARTER)
    val selectedCamera: StateFlow<CameraPreset> = _selectedCamera.asStateFlow()

    private val _showroomAutoOrbit = MutableStateFlow(false)
    val showroomAutoOrbit: StateFlow<Boolean> = _showroomAutoOrbit.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLauncherAliasEnabled = MutableStateFlow(false)
    val isLauncherAliasEnabled: StateFlow<Boolean> = _isLauncherAliasEnabled.asStateFlow()

    private val _mediaState = MutableStateFlow(MediaDeckState())
    val mediaState: StateFlow<MediaDeckState> = _mediaState.asStateFlow()

    private val _weatherState = MutableStateFlow(WeatherSnapshot())
    val weatherState: StateFlow<WeatherSnapshot> = _weatherState.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _exportedConfigJson = MutableStateFlow<String?>(null)
    val exportedConfigJson: StateFlow<String?> = _exportedConfigJson.asStateFlow()

    private val _importedGlbPayload = MutableStateFlow<Pair<String, ByteArray>?>(null)
    val importedGlbPayload: StateFlow<Pair<String, ByteArray>?> = _importedGlbPayload.asStateFlow()

    // Battle AI multi-turn chat & voice conversation state
    private val _aiMode = MutableStateFlow(BattleAiMode.BALANCED)
    val aiMode: StateFlow<BattleAiMode> = _aiMode.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            BattleChatMessage(
                id = 1L,
                isUser = false,
                text = "BATTLE AI online. Ask me anything about your 2026 Geely Coolray Battle — maintenance schedules, 7DCT care, Algeria road trips, OBD-II fault codes, or cockpit setup — or switch to Voice Co-Pilot for hands-free conversation.",
                modelUsed = "gemini-3.8-flash"
            )
        )
    )
    val chatMessages: StateFlow<List<BattleChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiStreaming = MutableStateFlow(false)
    val isAiStreaming: StateFlow<Boolean> = _isAiStreaming.asStateFlow()

    private val _lastVoiceReplyText = MutableStateFlow<String?>(null)
    val lastVoiceReplyText: StateFlow<String?> = _lastVoiceReplyText.asStateFlow()

    private var activeAiJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _isLauncherAliasEnabled.value = launcherModeManager.isHomeLauncherAliasEnabled()
            _mediaState.value = mediaController.readState()
            deviceCollector.refreshNow()
            withContext(Dispatchers.Main) {
                deviceCollector.startMonitoring()
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            localRepository.ensureDefaultProfilesSeeded()
            localRepository.logAudit("SYSTEM", "COOLRAY BATTLE Command Center booted (Universal Standalone).")
            assetPackManager.readPrimaryGlbBytes()?.let { persistedGlb ->
                _importedGlbPayload.value = persistedGlb
            }
        }

        viewModelScope.launch {
            _installedApps.value = installedAppsRepository.loadLaunchableApps()
        }

        viewModelScope.launch {
            combine(operatingMode, capabilities) { mode, caps -> mode to caps }
                .collect { (mode, caps) ->
                    moduleRegistry.refreshStates(mode, caps, cloudAiConfigured = true)
                }
        }

        refreshWeather()
    }

    // ---- Media Deck (Real Android AudioManager Bridge) ----
    fun mediaPlayPause() {
        _mediaState.value = mediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Play/Pause")
    }

    fun mediaNext() {
        _mediaState.value = mediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Next Track")
    }

    fun mediaPrevious() {
        _mediaState.value = mediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous Track")
    }

    fun mediaAdjustVolume(raise: Boolean) {
        _mediaState.value = mediaController.adjustVolume(raise)
    }

    fun refreshMediaState() {
        _mediaState.value = mediaController.readState()
    }

    // ---- Weather (Real Open-Meteo Sync, Zero Fabricated Data) ----
    fun refreshWeather() {
        viewModelScope.launch {
            _weatherState.value = _weatherState.value.copy(isLoading = true, errorNote = null)
            val snap = LiveWeatherRepository.fetchCurrentWeather(latitude = null, longitude = null)
            _weatherState.value = snap
        }
    }

    // ---- Navigation Shortcuts (Real Google Maps Intents) ----
    fun navigateToDestination(query: String) {
        val ok = NavigationShortcutsHelper.launchNavigation(getApplication(), query)
        if (!ok) {
            _statusBannerMessage.value = "No maps or browser app available to open navigation."
        }
    }

    fun searchMapPoi(poiQuery: String) {
        val ok = NavigationShortcutsHelper.launchMapSearch(getApplication(), poiQuery)
        if (!ok) {
            _statusBannerMessage.value = "Unable to open map search for $poiQuery."
        }
    }

    fun openGoogleMaps() {
        val ok = NavigationShortcutsHelper.openGoogleMapsApp(getApplication())
        if (!ok) {
            _statusBannerMessage.value = "Google Maps is not installed on this device."
        }
    }

    fun saveNavShortcuts(homeAddress: String, workAddress: String) {
        viewModelScope.launch {
            preferencesStore.setNavShortcuts(homeAddress, workAddress)
            _statusBannerMessage.value = "Saved Home & Work Google Maps shortcuts."
        }
    }

    // ---- Configurable Hub Panels ----
    fun toggleHubPanelVisibility(panelId: HubPanelId) {
        viewModelScope.launch {
            val current = preferences.value.hiddenHubPanels
            val updated = if (panelId in current) current - panelId else current + panelId
            preferencesStore.setHiddenHubPanels(updated)
        }
    }

    fun moveHubPanel(panelId: HubPanelId, moveUp: Boolean) {
        viewModelScope.launch {
            val list = preferences.value.hubPanelOrder.toMutableList()
            val idx = list.indexOf(panelId)
            if (idx < 0) return@launch
            val targetIdx = if (moveUp) (idx - 1).coerceAtLeast(0) else (idx + 1).coerceAtMost(list.lastIndex)
            if (targetIdx != idx) {
                val item = list.removeAt(idx)
                list.add(targetIdx, item)
                preferencesStore.setHubPanelOrder(list)
            }
        }
    }

    // ---- Battle AI Multi-Turn Chat & Voice (Firebase AI Logic) ----
    fun selectAiMode(mode: BattleAiMode) {
        _aiMode.value = mode
    }

    fun clearChatHistory() {
        activeAiJob?.cancel()
        _isAiStreaming.value = false
        _chatMessages.value = listOf(
            BattleChatMessage(
                id = msgIdCounter.incrementAndGet(),
                isUser = false,
                text = "Conversation cleared. Ready for your next 2026 Coolray Battle question or voice command.",
                modelUsed = _aiMode.value.subtitle
            )
        )
    }

    fun sendAiMessage(prompt: String, fromVoice: Boolean = false) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty() || _isAiStreaming.value) return

        val historySnapshot = _chatMessages.value
        val userMsg = BattleChatMessage(
            id = msgIdCounter.incrementAndGet(),
            isUser = true,
            text = cleaned,
            isVoice = fromVoice
        )
        val assistantPlaceholderId = msgIdCounter.incrementAndGet()
        val placeholderMsg = BattleChatMessage(
            id = assistantPlaceholderId,
            isUser = false,
            text = "",
            modelUsed = _aiMode.value.subtitle,
            isVoice = fromVoice
        )

        _chatMessages.value = historySnapshot + userMsg + placeholderMsg
        _isAiStreaming.value = true

        val vehicleContext = when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> "Demo Mode active (simulated telemetry only, NOT a physical vehicle)."
            OperatingMode.CONNECTED_VERIFIED -> "Verified vehicle interface connected."
            OperatingMode.UNIVERSAL_STANDALONE -> "Universal Standalone Mode — no physical vehicle or OBD-II adapter connected."
        }
        val activeMode = if (fromVoice) BattleAiMode.FAST_COCKPIT else _aiMode.value

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            battleAiRepository.streamReply(
                history = historySnapshot,
                userPrompt = cleaned,
                mode = activeMode,
                overrides = preferences.value.aiModelOverrides,
                vehicleContextNote = vehicleContext
            ).collect { event ->
                when (event) {
                    is BattleAiStreamEvent.Chunk -> {
                        updateAssistantMessage(
                            id = assistantPlaceholderId,
                            text = event.accumulatedText,
                            modelUsed = event.modelId,
                            isError = false
                        )
                    }
                    is BattleAiStreamEvent.Completed -> {
                        updateAssistantMessage(
                            id = assistantPlaceholderId,
                            text = event.finalText,
                            modelUsed = event.modelId,
                            isError = false
                        )
                        _isAiStreaming.value = false
                        if (fromVoice) {
                            _lastVoiceReplyText.value = event.finalText
                        }
                    }
                    is BattleAiStreamEvent.Failed -> {
                        updateAssistantMessage(
                            id = assistantPlaceholderId,
                            text = event.errorMessage,
                            modelUsed = activeMode.subtitle,
                            isError = true
                        )
                        _isAiStreaming.value = false
                    }
                }
            }
        }
    }

    fun consumeVoiceReplyText() {
        _lastVoiceReplyText.value = null
    }

    private fun updateAssistantMessage(id: Long, text: String, modelUsed: String, isError: Boolean) {
        _chatMessages.value = _chatMessages.value.map { msg ->
            if (msg.id == id) msg.copy(text = text, modelUsed = modelUsed, isError = isError) else msg
        }
    }

    // ---- Core Architecture, Showroom 3D & Vehicle Controls ----
    fun refreshDeviceAndCapabilities() {
        viewModelScope.launch(Dispatchers.IO) {
            deviceCollector.refreshNow()
            localRepository.logAudit("CAPABILITY", "Refreshed host device telemetry & 12-feature capability matrix.")
        }
    }

    fun setDemoMode(enabled: Boolean) {
        gatewayCoordinator.setDemoMode(enabled)
        viewModelScope.launch {
            localRepository.logAudit(
                "DEMO_MODE",
                if (enabled) "Demo Mode ENABLED (isolated in-memory simulation)."
                else "Demo Mode DISABLED — simulated emitters halted immediately."
            )
        }
        _statusBannerMessage.value = if (enabled) {
            "Demo Mode active — all vehicle telemetry is simulated and quarantined."
        } else {
            "Demo Mode disabled — returned to Universal Standalone Mode."
        }
    }

    fun setDemoScenario(scenario: DemoScenario) {
        gatewayCoordinator.setDemoScenario(scenario)
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            preferencesStore.setActiveProfile(profileId)
            localRepository.logAudit("PROFILE", "Active profile switched to $profileId.")
        }
    }

    fun setRenderMode(mode: VehicleRenderMode) {
        viewModelScope.launch {
            preferencesStore.setRenderMode(mode)
        }
    }

    fun setLodTier(tier: RenderLodTier) {
        viewModelScope.launch {
            preferencesStore.setLodTier(tier)
        }
    }

    fun setShowroomLighting(lighting: ShowroomLighting) {
        viewModelScope.launch {
            preferencesStore.setShowroomLighting(lighting)
        }
    }

    fun toggleShowroomAutoOrbit() {
        _showroomAutoOrbit.value = !_showroomAutoOrbit.value
    }

    fun selectCameraPreset(preset: CameraPreset) {
        _selectedCamera.value = preset
    }

    fun startControlHold(target: VehicleControlTarget, openDirection: Boolean) {
        gatewayCoordinator.startControlHold(target, openDirection)
    }

    fun stopControlHold(target: VehicleControlTarget) {
        gatewayCoordinator.stopControlHold(target)
    }

    fun doubleTapControl(target: VehicleControlTarget) {
        gatewayCoordinator.doubleTapControl(target)
    }

    fun toggleDoorOrLight(target: VehicleControlTarget) {
        gatewayCoordinator.toggleDoorOrLight(target)
    }

    fun applyCabinPreset(preset: CabinQuickPreset) {
        gatewayCoordinator.applyCabinPreset(preset)
    }

    fun importAssetPackUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val result = assetPackManager.importFromUris(uris)
            result.onSuccess { pack ->
                preferencesStore.saveImportedGlbMetadata(pack.packLabel, pack.summaryLine)
                localRepository.logAudit("3D_ASSET", "Imported Geely 3D asset pack: ${pack.packLabel} (${pack.summaryLine})")
                _statusBannerMessage.value = "Loaded 3D Showroom pack: ${pack.summaryLine}"
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "Failed to import Geely .zip / .glb asset pack."
            }
        }
    }

    fun clearAssetPack() {
        viewModelScope.launch {
            assetPackManager.clearPack()
            _importedGlbPayload.value = null
            preferencesStore.clearImportedGlbMetadata()
            _statusBannerMessage.value = "Cleared Geely 3D asset pack."
        }
    }

    fun inspectAndImportGlb(uri: Uri) {
        viewModelScope.launch {
            val result = assetPackManager.importGlbFromUri(uri)
            result.onSuccess { record ->
                _importedGlbPayload.value = record.fileName to record.bytes
                preferencesStore.saveImportedGlbMetadata(record.fileName, record.inspection.summary)
                localRepository.logAudit(
                    "3D_ASSET",
                    "Imported .glb into local garage directory (${record.localFile.name}): ${record.inspection.summary}"
                )
                _statusBannerMessage.value = "Imported ${record.fileName} • ${record.inspection.summary}"
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "Selected file is not a valid glTF 2.0 .glb model."
            }
        }
    }

    fun clearImportedGlb() {
        clearAssetPack()
    }

    fun launchInstalledApp(packageName: String) {
        val ok = installedAppsRepository.launchApp(packageName)
        if (!ok) {
            _statusBannerMessage.value = "Unable to launch package $packageName."
        }
    }

    fun reloadInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = installedAppsRepository.loadLaunchableApps()
        }
    }

    fun setDefaultLauncherModeEnabled(enabled: Boolean) {
        val ok = launcherModeManager.setHomeLauncherAliasEnabled(enabled)
        _isLauncherAliasEnabled.value = launcherModeManager.isHomeLauncherAliasEnabled()
        viewModelScope.launch {
            localRepository.logAudit(
                "LAUNCHER",
                if (enabled && ok) "Optional Android Default Launcher alias ENABLED."
                else "Returned to Standalone App Mode (HOME alias disabled)."
            )
        }
        _statusBannerMessage.value = if (enabled && ok) {
            "Default Launcher alias enabled. Tap 'Open Home Chooser' to assign or revert anytime."
        } else {
            "Standalone App Mode active. Android Home button uses your stock launcher."
        }
    }

    fun openAndroidHomeChooser() {
        launcherModeManager.openAndroidHomeAppChooser()
    }

    fun openNativeAndroidSettings() {
        launcherModeManager.openNativeAndroidSettings()
    }

    fun addVerifiedMaintenanceRecord(
        category: String,
        title: String,
        odometerText: String,
        brand: String,
        specification: String,
        costText: String,
        notes: String
    ) {
        viewModelScope.launch {
            val result = localRepository.addVerifiedMaintenanceRecord(
                category = category,
                title = title,
                odometerKm = odometerText.trim().toIntOrNull(),
                brand = brand,
                specification = specification,
                costDzd = costText.trim().toIntOrNull(),
                notes = notes,
                fromDemoMode = false
            )
            result.onSuccess {
                _statusBannerMessage.value = "Saved verified maintenance record locally."
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "Failed to save record."
            }
        }
    }

    fun deleteVerifiedMaintenanceRecord(id: Long) {
        viewModelScope.launch {
            localRepository.deleteVerifiedMaintenanceRecord(id)
        }
    }

    fun updateAiModelOverride(slot: AiWorkloadSlot, modelId: String) {
        viewModelScope.launch {
            preferencesStore.setAiModelOverride(slot, modelId)
            localRepository.logAudit("AI_REGISTRY", "Updated ${slot.key} model override.")
        }
    }

    fun resetAiModelOverrides() {
        viewModelScope.launch {
            preferencesStore.resetAllAiModelOverrides()
            localRepository.logAudit("AI_REGISTRY", "Reset AI Model Registry to verified defaults.")
            _statusBannerMessage.value = "AI Model Registry restored to verified defaults."
        }
    }

    fun generateExportConfigurationPreview() {
        val prefs = preferences.value
        val json = localRepository.buildExportConfigurationJson(
            activeProfileId = prefs.activeProfileId,
            renderMode = prefs.renderMode.name,
            lodTier = prefs.lodTier.name,
            records = verifiedMaintenanceRecords.value
        )
        _exportedConfigJson.value = json
        viewModelScope.launch {
            localRepository.logAudit("EXPORT", "Generated creator-attributed configuration JSON export.")
        }
    }

    fun dismissExportPreview() {
        _exportedConfigJson.value = null
    }

    fun simulateModuleFaultForTest(moduleId: String) {
        moduleRegistry.reportModuleFault(
            moduleId = moduleId,
            reason = "Simulated fault check — verifying Universal Core crash isolation."
        )
    }

    fun recoverModuleFault(moduleId: String) {
        moduleRegistry.clearModuleFault(moduleId)
        moduleRegistry.refreshStates(operatingMode.value, capabilities.value, cloudAiConfigured = true)
    }

    fun getFaultMessage(moduleId: String): String? = moduleRegistry.getFaultFor(moduleId)

    fun dismissStatusBanner() {
        _statusBannerMessage.value = null
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeAiJob?.cancel()
        deviceCollector.stopMonitoring()
        gatewayCoordinator.shutdown()
    }
}
