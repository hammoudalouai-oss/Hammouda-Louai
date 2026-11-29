package com.hammoudalouai.coolraybattle.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hammoudalouai.coolraybattle.core.ai.AiModelRegistry
import com.hammoudalouai.coolraybattle.core.ai.AiModelSlotConfig
import com.hammoudalouai.coolraybattle.core.ai.AiWorkloadSlot
import com.hammoudalouai.coolraybattle.core.ai.BattleAiActionIntent
import com.hammoudalouai.coolraybattle.core.ai.BattleAiMode
import com.hammoudalouai.coolraybattle.core.ai.BattleAiRepository
import com.hammoudalouai.coolraybattle.core.ai.BattleAiStreamEvent
import com.hammoudalouai.coolraybattle.core.ai.BattleChatMessage
import com.hammoudalouai.coolraybattle.core.ai.OfflineLocalCommandEngine
import com.hammoudalouai.coolraybattle.core.automations.AutomationActionType
import com.hammoudalouai.coolraybattle.core.automations.AutomationEvalResult
import com.hammoudalouai.coolraybattle.core.automations.AutomationRuntimeContext
import com.hammoudalouai.coolraybattle.core.automations.AutomationTriggerType
import com.hammoudalouai.coolraybattle.core.automations.AutomationsEngine
import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityDetector
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.cockpit.AmbientSoundEnvironment
import com.hammoudalouai.coolraybattle.core.cockpit.BattleNotificationsHelper
import com.hammoudalouai.coolraybattle.core.cockpit.CockpitAudioEngine
import com.hammoudalouai.coolraybattle.core.cockpit.CockpitAudioState
import com.hammoudalouai.coolraybattle.core.cockpit.LiveWeatherRepository
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.cockpit.MediaSessionBridge
import com.hammoudalouai.coolraybattle.core.cockpit.MediaSessionBridgeSnapshot
import com.hammoudalouai.coolraybattle.core.cockpit.NavigationShortcutsHelper
import com.hammoudalouai.coolraybattle.core.cockpit.SystemMediaController
import com.hammoudalouai.coolraybattle.core.cockpit.WeatherSnapshot
import com.hammoudalouai.coolraybattle.core.link.BattleLinkRepository
import com.hammoudalouai.coolraybattle.core.link.BattleLinkState
import com.hammoudalouai.coolraybattle.core.registry.BattleModuleRegistry
import com.hammoudalouai.coolraybattle.core.registry.BattleModuleState
import com.hammoudalouai.coolraybattle.core.security.PinVerifyResult
import com.hammoudalouai.coolraybattle.core.security.SecurityPinManager
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetryCollector
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.AuditLogEntity
import com.hammoudalouai.coolraybattle.data.local.AutomationLogEntity
import com.hammoudalouai.coolraybattle.data.local.AutomationRuleEntity
import com.hammoudalouai.coolraybattle.data.local.BattleDatabase
import com.hammoudalouai.coolraybattle.data.local.BattleLocalRepository
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.BattlePreferencesStore
import com.hammoudalouai.coolraybattle.data.local.CareDraftExtractor
import com.hammoudalouai.coolraybattle.data.local.CareEventDraft
import com.hammoudalouai.coolraybattle.data.local.CockpitPersonality
import com.hammoudalouai.coolraybattle.data.local.DiagnosticScanEntity
import com.hammoudalouai.coolraybattle.data.local.DriveCockpitLayout
import com.hammoudalouai.coolraybattle.data.local.HomeLayoutStyle
import com.hammoudalouai.coolraybattle.data.local.HubPanelId
import com.hammoudalouai.coolraybattle.data.local.MaintenanceReminderEntity
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.data.local.TripRecordEntity
import com.hammoudalouai.coolraybattle.data.local.VehicleProfileEntity
import com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode
import com.hammoudalouai.coolraybattle.data.local.VerifiedMaintenanceEntity
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackState
import com.hammoudalouai.coolraybattle.launcher.GestureConfigEngine
import com.hammoudalouai.coolraybattle.launcher.GestureTargetAction
import com.hammoudalouai.coolraybattle.launcher.InstalledAppInfo
import com.hammoudalouai.coolraybattle.launcher.InstalledAppsRepository
import com.hammoudalouai.coolraybattle.launcher.LauncherGestureSlot
import com.hammoudalouai.coolraybattle.launcher.LauncherModeManager
import com.hammoudalouai.coolraybattle.ui.theme.AnimationIntensity
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.BattleVisualTheme
import com.hammoudalouai.coolraybattle.ui.theme.CornerRadiusStyle
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassSettings
import com.hammoudalouai.coolraybattle.ui.theme.NavigationChromeStyle
import com.hammoudalouai.coolraybattle.ui.theme.StudioDesignPreset
import com.hammoudalouai.coolraybattle.ui.theme.UiCustomizationConfig
import com.hammoudalouai.coolraybattle.ui.theme.UiDensityMode
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoScenario
import com.hammoudalouai.coolraybattle.vehicle.demo.DemoVehicleRepository
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import com.hammoudalouai.coolraybattle.vehicle.gateway.CabinQuickPreset
import com.hammoudalouai.coolraybattle.vehicle.gateway.VehicleGatewayCoordinator
import com.hammoudalouai.coolraybattle.vehicle.gateway.VisualPreviewPose
import com.hammoudalouai.coolraybattle.vehicle.obd.BluetoothElm327Gateway
import com.hammoudalouai.coolraybattle.vehicle.obd.ObdScannerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class ActiveTripRecorderState(
    val isRecording: Boolean = false,
    val startTimeMs: Long = 0L,
    val distanceKm: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val elapsedSec: Long = 0L,
    val sourceDomain: String = "HOST_GPS"
)

class CoolrayBattleViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BattleDatabase.getInstance(application)
    private val localRepository = BattleLocalRepository(database)
    private val preferencesStore = BattlePreferencesStore(application)
    private val deviceCollector = DeviceTelemetryCollector(application)
    private val demoRepository = DemoVehicleRepository()
    private val obdGateway = BluetoothElm327Gateway(application, viewModelScope)
    private val gatewayCoordinator = VehicleGatewayCoordinator(
        scope = viewModelScope,
        demoRepository = demoRepository,
        hardwareProviders = listOf(obdGateway)
    )
    private val moduleRegistry = BattleModuleRegistry()
    private val installedAppsRepository = InstalledAppsRepository(application)
    private val launcherModeManager = LauncherModeManager(application)
    private val mediaController = SystemMediaController(application)
    private val battleAiRepository = BattleAiRepository()
    private val cockpitAudio = CockpitAudioEngine(application, viewModelScope)
    private val securityPinManager = SecurityPinManager(application)
    private val battleLinkRepository = BattleLinkRepository()
    private val notificationsHelper = BattleNotificationsHelper(application)
    val assetPackManager = CoolrayAssetPackManager(application)
    val assetPackState: StateFlow<CoolrayAssetPackState> = assetPackManager.state
    private val msgIdCounter = AtomicLong(10L)

    private val _preferencesLoaded = MutableStateFlow(false)
    private val _glbHydrated = MutableStateFlow(false)
    val isStartupReady: StateFlow<Boolean> = combine(_preferencesLoaded, _glbHydrated) { prefsReady, glbReady ->
        prefsReady && glbReady
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val preferences: StateFlow<BattlePreferences> = preferencesStore.preferences
        .onEach { _preferencesLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BattlePreferences())

    private val _cloudPrivacyAllowed = MutableStateFlow(true)
    val cloudPrivacyAllowed: StateFlow<Boolean> = _cloudPrivacyAllowed.asStateFlow()

    val activeAccentPreset: StateFlow<BattleAccentPreset> = preferences
        .map { BattleAccentPreset.fromId(it.activeProfileId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BattleAccentPreset.BATTLE)

    val uiCustomization: StateFlow<UiCustomizationConfig> = preferences
        .map { it.toUiCustomizationConfig() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UiCustomizationConfig())

    val profiles: StateFlow<List<VehicleProfileEntity>> = localRepository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val verifiedMaintenanceRecords: StateFlow<List<VerifiedMaintenanceEntity>> =
        localRepository.verifiedMaintenance
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val verifiedRecordsCount: StateFlow<Int> = localRepository.verifiedMaintenance
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), 0)

    val diagnosticScans: StateFlow<List<DiagnosticScanEntity>> =
        localRepository.diagnosticScans
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val automationRules: StateFlow<List<AutomationRuleEntity>> =
        localRepository.automationRules
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val automationLogs: StateFlow<List<AutomationLogEntity>> =
        localRepository.automationLogs
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = localRepository.recentAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val tripRecords: StateFlow<List<TripRecordEntity>> = localRepository.tripRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val maintenanceReminders: StateFlow<List<MaintenanceReminderEntity>> = localRepository.maintenanceReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _activeTripState = MutableStateFlow(ActiveTripRecorderState())
    val activeTripState: StateFlow<ActiveTripRecorderState> = _activeTripState.asStateFlow()

    private val _activeAutomationAlert = MutableStateFlow<String?>(null)
    val activeAutomationAlert: StateFlow<String?> = _activeAutomationAlert.asStateFlow()

    private val _pendingAiConfirmation = MutableStateFlow<BattleAiActionIntent?>(null)
    val pendingAiConfirmation: StateFlow<BattleAiActionIntent?> = _pendingAiConfirmation.asStateFlow()

    private var tripTickerJob: Job? = null
    private var appLaunchAutomationDispatched = false
    private var lastAutoBtConnected = false
    private var lastAutoDriving = false
    private var lastAutoNetworkOnline = false
    private var lastAutoBatteryLow = false

    val deviceTelemetry: StateFlow<DeviceTelemetrySnapshot> = deviceCollector.snapshot
    val operatingMode: StateFlow<OperatingMode> = gatewayCoordinator.operatingMode
    val obdScannerState: StateFlow<ObdScannerUiState> = obdGateway.scannerState
    val demoScenario: StateFlow<DemoScenario> = demoRepository.scenario
    val activeVehicleTelemetry: StateFlow<VehicleTelemetrySnapshot?> =
        gatewayCoordinator.activeVehicleTelemetry
    val visualPreviewPose: StateFlow<VisualPreviewPose> = gatewayCoordinator.visualPreviewPose
    val audioState: StateFlow<CockpitAudioState> = cockpitAudio.state
    val mediaBridgeState: StateFlow<MediaSessionBridgeSnapshot> = MediaSessionBridge.snapshot
    val battleLinkState: StateFlow<BattleLinkState> = battleLinkRepository.state

    val capabilities: StateFlow<Map<VehicleFeature, FeatureCapability>> = combine(
        deviceTelemetry,
        gatewayCoordinator.connectedInterfaceState
    ) { device, connected ->
        CapabilityDetector.evaluateAll(device, connected)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000L),
        CapabilityDetector.evaluateAll(deviceCollector.snapshot.value)
    )

    val moduleStates: StateFlow<List<BattleModuleState>> = moduleRegistry.modules

    val aiModelConfigs: StateFlow<List<AiModelSlotConfig>> = combine(
        preferences,
        _cloudPrivacyAllowed
    ) { prefs, cloudAllowed ->
        AiModelRegistry.buildConfigs(
            overrides = prefs.aiModelOverrides,
            cloudProvisioned = cloudAllowed
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000L),
        AiModelRegistry.buildConfigs(emptyMap(), cloudProvisioned = true)
    )

    private val _selectedCamera = MutableStateFlow(CameraPreset.THREE_QUARTER)
    val selectedCamera: StateFlow<CameraPreset> = _selectedCamera.asStateFlow()

    private val _showroomAutoOrbit = MutableStateFlow(false)
    val showroomAutoOrbit: StateFlow<Boolean> = _showroomAutoOrbit.asStateFlow()

    private val _customPaintHex = MutableStateFlow<Int?>(null)
    val customPaintHex: StateFlow<Int?> = _customPaintHex.asStateFlow()

    private val _customPaintName = MutableStateFlow<String?>(null)
    val customPaintName: StateFlow<String?> = _customPaintName.asStateFlow()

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

    private val _isSecurityPinConfigured = MutableStateFlow(false)
    val isSecurityPinConfigured: StateFlow<Boolean> = _isSecurityPinConfigured.asStateFlow()

    private val _importedGlbPayload = MutableStateFlow<Pair<String, ByteArray>?>(null)
    val importedGlbPayload: StateFlow<Pair<String, ByteArray>?> = _importedGlbPayload.asStateFlow()

    private val _pendingCareDraft = MutableStateFlow<CareEventDraft?>(null)
    val pendingCareDraft: StateFlow<CareEventDraft?> = _pendingCareDraft.asStateFlow()

    private val _aiActionRouteRequest = MutableStateFlow<String?>(null)
    val aiActionRouteRequest: StateFlow<String?> = _aiActionRouteRequest.asStateFlow()

    // Battle AI multi-turn chat & voice conversation state
    private val _aiMode = MutableStateFlow(BattleAiMode.BALANCED)
    val aiMode: StateFlow<BattleAiMode> = _aiMode.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            BattleChatMessage(
                id = 1L,
                isUser = false,
                text = "BATTLE AI online. Ask me anything about your 2026 Geely Coolray Battle — maintenance schedules, 7DCT care, Algeria road trips, OBD-II fault codes, or cockpit commands — or switch to Voice Co-Pilot.",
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
            _isSecurityPinConfigured.value = securityPinManager.isPinConfigured()
            _cloudPrivacyAllowed.value = securityPinManager.isCloudPrivacyAllowed()
            _isLauncherAliasEnabled.value = launcherModeManager.isHomeLauncherAliasEnabled()
            MediaSessionBridge.syncFromContext(getApplication())
            battleLinkRepository.refreshAuthState()
            _mediaState.value = buildMergedMediaState()
            deviceCollector.refreshNow()
            obdGateway.refreshPairedDevices()
            withContext(Dispatchers.Main) {
                deviceCollector.startMonitoring()
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                localRepository.ensureDefaultProfilesSeeded()
                localRepository.ensureDefaultAutomationsSeeded(AutomationsEngine.defaultPresetRules())
                localRepository.logAudit("SYSTEM", "COOLRAY BATTLE Command Center booted (Universal Standalone).")
                assetPackManager.readPrimaryGlbBytes()?.let { persistedGlb ->
                    _importedGlbPayload.value = persistedGlb
                }
            } finally {
                _glbHydrated.value = true
            }
        }

        viewModelScope.launch {
            preferencesStore.preferences.collect { prefs ->
                if (_customPaintHex.value == null && prefs.customPaintHex != null) {
                    _customPaintHex.value = prefs.customPaintHex
                    _customPaintName.value = prefs.customPaintName
                }
                BattleAiMode.entries.firstOrNull { it.name == prefs.aiModeName }?.let { _aiMode.value = it }
                cockpitAudio.setAmbientVolume(prefs.ambientVolume)
                cockpitAudio.setInteractionCuesVolume(prefs.interactionCuesVolume)
                cockpitAudio.setQuietDrivingMode(prefs.quietDrivingMode)
                _showroomAutoOrbit.value = prefs.showroomAutoOrbit
            }
        }

        // Event-driven runtime observer for non-manual BATTLE AUTOMATIONS rules
        viewModelScope.launch {
            combine(
                operatingMode,
                obdScannerState,
                deviceTelemetry,
                automationRules
            ) { mode, obd, dev, rules ->
                QuadAutoSnapshot(mode, obd, dev, rules)
            }.collect { snap ->
                val networkOn = isDeviceNetworkOnline()
                val isDriving = (activeVehicleTelemetry.value?.isParkedConfirmed == false) ||
                    ((snap.dev.gpsSpeedKmh ?: 0f) > 5f)
                val isLowBattery = (snap.dev.phoneBatteryPercent ?: 100) < 25

                if (!appLaunchAutomationDispatched && snap.rules.isNotEmpty()) {
                    appLaunchAutomationDispatched = true
                    triggerMatchingAutomations(AutomationTriggerType.APP_LAUNCH)
                }
                if (snap.obd.isConnected && !lastAutoBtConnected) {
                    triggerMatchingAutomations(AutomationTriggerType.BLUETOOTH_CONNECTED)
                }
                lastAutoBtConnected = snap.obd.isConnected

                if (isDriving && !lastAutoDriving) {
                    triggerMatchingAutomations(AutomationTriggerType.VEHICLE_DRIVING)
                } else if (!isDriving && lastAutoDriving) {
                    triggerMatchingAutomations(AutomationTriggerType.VEHICLE_PARKED)
                }
                lastAutoDriving = isDriving

                if (networkOn && !lastAutoNetworkOnline) {
                    triggerMatchingAutomations(AutomationTriggerType.NETWORK_ONLINE)
                }
                lastAutoNetworkOnline = networkOn

                if (isLowBattery && !lastAutoBatteryLow) {
                    triggerMatchingAutomations(AutomationTriggerType.BATTERY_LOW)
                }
                lastAutoBatteryLow = isLowBattery
            }
        }

        viewModelScope.launch {
            _installedApps.value = installedAppsRepository.loadLaunchableApps()
        }

        viewModelScope.launch {
            MediaSessionBridge.snapshot.collect {
                _mediaState.value = buildMergedMediaState()
            }
        }

        viewModelScope.launch {
            combine(operatingMode, capabilities) { mode, caps -> mode to caps }
                .collect { (mode, caps) ->
                    moduleRegistry.refreshStates(mode, caps, cloudAiConfigured = securityPinManager.isCloudPrivacyAllowed())
                }
        }

        refreshWeather()
    }

    private fun buildMergedMediaState(): MediaDeckState {
        val base = mediaController.readState()
        val bridge = MediaSessionBridge.snapshot.value
        return base.copy(
            isAudioPlaying = base.isAudioPlaying || bridge.isPlaying,
            trackTitle = bridge.activeTrackTitle,
            trackArtist = bridge.activeTrackArtist,
            sourcePackage = bridge.activeSourcePackage
        )
    }

    // ---- Media Deck & Notification Bridge ----
    fun mediaPlayPause() {
        viewModelScope.launch(Dispatchers.IO) {
            mediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Play/Pause")
            _mediaState.value = buildMergedMediaState()
        }
    }

    fun mediaNext() {
        viewModelScope.launch(Dispatchers.IO) {
            mediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Next Track")
            _mediaState.value = buildMergedMediaState()
        }
    }

    fun mediaPrevious() {
        viewModelScope.launch(Dispatchers.IO) {
            mediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous Track")
            _mediaState.value = buildMergedMediaState()
        }
    }

    fun mediaAdjustVolume(raise: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            mediaController.adjustVolume(raise)
            _mediaState.value = buildMergedMediaState()
        }
    }

    fun refreshMediaState() {
        viewModelScope.launch(Dispatchers.IO) {
            MediaSessionBridge.syncFromContext(getApplication())
            _mediaState.value = buildMergedMediaState()
        }
    }

    fun openNotificationAccessSettings() {
        val ok = MediaSessionBridge.openNotificationAccessSettings(getApplication())
        if (!ok) {
            launcherModeManager.openNativeAndroidSettings()
        }
    }

    // ---- Ambient Sound & Acoustic Cues (Section 21) ----
    fun setAmbientSoundEnvironment(env: AmbientSoundEnvironment) {
        cockpitAudio.setEnvironment(env)
        viewModelScope.launch {
            preferencesStore.setAmbientSoundEnvironment(env)
            localRepository.logAudit("AUDIO", "Ambient soundscape set to ${env.label}")
        }
    }

    fun setAmbientVolume(volume: Float) = cockpitAudio.setAmbientVolume(volume)
    fun setInteractionCuesVolume(volume: Float) = cockpitAudio.setInteractionCuesVolume(volume)
    fun setQuietDrivingMode(enabled: Boolean) = cockpitAudio.setQuietDrivingMode(enabled)

    // ---- Weather (Real Open-Meteo Sync, Zero Fabricated Data) ----
    fun refreshWeather() {
        viewModelScope.launch {
            _weatherState.value = _weatherState.value.copy(isLoading = true, errorNote = null)
            val snap = deviceTelemetry.value
            val weather = LiveWeatherRepository.fetchCurrentWeather(
                latitude = snap.latitude,
                longitude = snap.longitude
            )
            _weatherState.value = weather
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
            preferencesStore.moveHubPanelAtomic(panelId, moveUp)
        }
    }

    // ---- Battle AI Multi-Turn Chat, Action Router & Voice ----
    fun selectAiMode(mode: BattleAiMode) {
        _aiMode.value = mode
        viewModelScope.launch {
            preferencesStore.setAiUiPreferences(
                aiModeName = mode.name,
                ttsMuted = preferences.value.ttsMuted,
                voiceLocaleTag = preferences.value.voiceLocaleTag
            )
        }
    }

    fun setAudioMixing(ambientVol: Float, cuesVol: Float, quietDriving: Boolean) {
        cockpitAudio.setAmbientVolume(ambientVol)
        cockpitAudio.setInteractionCuesVolume(cuesVol)
        cockpitAudio.setQuietDrivingMode(quietDriving)
        viewModelScope.launch {
            preferencesStore.setAudioMixing(ambientVol, cuesVol, quietDriving)
        }
    }

    fun setVoiceTuning(rate: Float, pitch: Float, drivingSafeBrevity: Boolean) {
        viewModelScope.launch {
            preferencesStore.setVoiceTuning(rate, pitch, drivingSafeBrevity)
        }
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

        // Queue or execute concrete local cockpit intent cleanly
        val localIntent = OfflineLocalCommandEngine.detectActionIntent(cleaned)
        if (localIntent != null) {
            when (localIntent) {
                is BattleAiActionIntent.OpenApp,
                is BattleAiActionIntent.StartNavigation -> {
                    _pendingAiConfirmation.value = localIntent
                }
                else -> executeAiActionIntent(localIntent)
            }
        }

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

        val weather = weatherState.value
        val weatherSummary = weather.temperatureC?.let {
            "Weather: ${String.format(Locale.US, "%.1f", it)}°C ${weather.conditionLabel} (${weather.locationLabel})."
        } ?: "Weather: ${weather.conditionLabel}."
        val reminderCount = maintenanceReminders.value.count { it.enabled }
        val ownerName = preferences.value.ownerVehicleName.takeIf { it.isNotBlank() }
            ?: "2026 Geely Coolray Battle"
        val baseModeDesc = when (operatingMode.value) {
            OperatingMode.DEMO_SIMULATED -> "Demo Mode active (simulated telemetry only, NOT a physical vehicle)."
            OperatingMode.CONNECTED_VERIFIED -> "Verified OBD-II connected (RPM=${activeVehicleTelemetry.value?.engineRpm ?: "--"}, Coolant=${activeVehicleTelemetry.value?.coolantTempC ?: "--"}°C, StoredDTCs=${obdScannerState.value.storedDtcs.joinToString().ifEmpty { "None" }})."
            OperatingMode.UNIVERSAL_STANDALONE -> "Universal Standalone Mode — no physical vehicle or OBD-II adapter connected."
        }
        val vehicleContext = "$ownerName | $baseModeDesc | $weatherSummary | OpenReminders=$reminderCount | CareLogs=${verifiedRecordsCount.value}."
        val allowCloud = securityPinManager.isCloudPrivacyAllowed()
        if (localIntent != null || !allowCloud) {
            val offline = OfflineLocalCommandEngine.generateReply(cleaned, vehicleContext)
            updateAssistantMessage(
                id = assistantPlaceholderId,
                text = if (!allowCloud) "[Offline Privacy Mode Active]\n${offline.text}" else offline.text,
                modelUsed = offline.engineId,
                isError = false
            )
            _isAiStreaming.value = false
            if (fromVoice) {
                _lastVoiceReplyText.value = offline.text
            }
            return
        }

        val brevityHint = if (preferences.value.drivingSafeBrevity) " Keep spoken/driving reply brief (<= 3 short lines)." else ""
        val activeMode = if (fromVoice) BattleAiMode.FAST_COCKPIT else _aiMode.value

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            try {
                battleAiRepository.streamReply(
                    history = historySnapshot,
                    userPrompt = cleaned,
                    mode = activeMode,
                    overrides = preferences.value.aiModelOverrides,
                    vehicleContextNote = vehicleContext + brevityHint
                ).catch { err ->
                    updateAssistantMessage(
                        id = assistantPlaceholderId,
                        text = err.message ?: "AI stream interrupted.",
                        modelUsed = activeMode.subtitle,
                        isError = true
                    )
                }.collect { event ->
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
            } finally {
                _isAiStreaming.value = false
            }
        }
    }

    fun confirmPendingAiAction() {
        val pending = _pendingAiConfirmation.value ?: return
        _pendingAiConfirmation.value = null
        executeAiActionIntent(pending)
    }

    fun dismissPendingAiAction() {
        _pendingAiConfirmation.value = null
    }

    private fun executeAiActionIntent(intent: BattleAiActionIntent) {
        when (intent) {
            is BattleAiActionIntent.OpenApp -> {
                val match = _installedApps.value.firstOrNull {
                    it.label.contains(intent.appQuery, ignoreCase = true) ||
                        it.packageName.contains(intent.appQuery, ignoreCase = true)
                }
                if (match != null) {
                    launchInstalledApp(match.packageName)
                } else {
                    _statusBannerMessage.value = "App '${intent.appQuery}' not found in installed applications."
                }
            }
            is BattleAiActionIntent.SwitchProfile -> {
                val presetId = BattleAccentPreset.fromId(intent.profileId).id
                selectProfile(presetId)
                cockpitAudio.playConfirmedActionCue("Switched profile to $presetId")
            }
            is BattleAiActionIntent.NavigateRoute -> {
                _aiActionRouteRequest.value = intent.route
            }
            is BattleAiActionIntent.StartNavigation -> {
                navigateToDestination(intent.destination)
            }
            is BattleAiActionIntent.SearchCareRecords -> {
                _aiActionRouteRequest.value = "capabilities"
            }
        }
    }

    fun consumeAiRouteRequest() {
        _aiActionRouteRequest.value = null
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
            obdGateway.refreshPairedDevices()
            MediaSessionBridge.syncFromContext(getApplication())
            localRepository.logAudit("CAPABILITY", "Refreshed host device telemetry & 12-feature capability matrix.")
        }
    }

    // ---- BATTLE SCAN (Real Bluetooth ELM327 OBD-II + Room Scan History) ----
    fun refreshObdDevices() {
        obdGateway.refreshPairedDevices()
    }

    fun connectObdDevice(address: String) {
        obdGateway.connectToDevice(address)
        viewModelScope.launch {
            localRepository.logAudit("BATTLE_SCAN", "Initiated ELM327 RFCOMM connection ($address).")
        }
    }

    fun disconnectObdDevice() {
        obdGateway.disconnect()
        viewModelScope.launch {
            localRepository.logAudit("BATTLE_SCAN", "Disconnected ELM327 OBD-II adapter.")
        }
    }

    fun readObdDtcs() {
        viewModelScope.launch {
            val dtcs = obdGateway.readStoredDtcs()
            _statusBannerMessage.value = if (dtcs.isEmpty()) {
                "Mode 03 scan complete: 0 stored trouble codes."
            } else {
                "Mode 03 found ${dtcs.size} DTC(s): ${dtcs.joinToString(", ")}"
            }
        }
    }

    fun saveVerifiedScanSnapshot(scanType: String) {
        val scanner = obdScannerState.value
        val telemetry = activeVehicleTelemetry.value
        if (!scanner.isConnected || operatingMode.value == OperatingMode.DEMO_SIMULATED) {
            _statusBannerMessage.value = "Connect a real OBD-II adapter (outside Demo Mode) to save verified scan history."
            return
        }
        viewModelScope.launch {
            val dtcs = scanner.storedDtcs
            val entity = DiagnosticScanEntity(
                scanType = scanType,
                adapterName = scanner.connectedDeviceName ?: "Bluetooth ELM327",
                vin = scanner.vin,
                supportedPidCount = scanner.supportedPids.size,
                dtcsCsv = dtcs.joinToString(", "),
                freezeFrameSummary = if (dtcs.isEmpty()) "No active DTC freeze-frame required" else "Captured alongside ${dtcs.size} stored DTC(s)",
                readinessSummary = "${scanner.supportedPids.size} Mode 01 PIDs verified (${telemetry?.vehicleBatteryVolts ?: "--"} V bus)",
                rpm = telemetry?.engineRpm,
                coolantTempC = telemetry?.coolantTempC,
                batteryVolts = telemetry?.vehicleBatteryVolts
            )
            localRepository.saveDiagnosticScan(entity, fromDemoMode = false).onSuccess { id ->
                cockpitAudio.playConfirmedActionCue("Saved scan #$id")
                _statusBannerMessage.value = "Saved verified $scanType scan #$id locally."
            }
        }
    }

    fun linkScanToNewCareRecord(scan: DiagnosticScanEntity) {
        viewModelScope.launch {
            val title = if (scan.dtcsCsv.isBlank()) {
                "OBD-II Health Inspection (${scan.scanType})"
            } else {
                "Diagnostic Follow-up: ${scan.dtcsCsv}"
            }
            val careResult = localRepository.addVerifiedMaintenanceRecord(
                category = "Inspection",
                title = title,
                odometerKm = null,
                brand = scan.adapterName,
                specification = scan.vin,
                costDzd = null,
                notes = "Linked from BATTLE SCAN #${scan.id}. ${scan.readinessSummary}",
                inputOrigin = "SCAN_LINKED",
                fromDemoMode = false
            )
            careResult.onSuccess { careId ->
                localRepository.linkScanToCareRecord(scan.id, careId)
                _statusBannerMessage.value = "Linked Scan #${scan.id} into BATTLE CARE Record #$careId."
            }
        }
    }

    fun deleteDiagnosticScan(scanId: Long) {
        viewModelScope.launch {
            localRepository.deleteDiagnosticScan(scanId)
        }
    }

    fun saveScanAiExplanation(scanId: Long, explanation: String) {
        viewModelScope.launch {
            localRepository.updateScanAiExplanation(scanId, explanation)
            _statusBannerMessage.value = "Saved AI diagnostic analysis to scan #$scanId."
        }
    }

    fun clearObdDtcs(firstStepArmed: Boolean, secondStepConfirmed: Boolean) {
        viewModelScope.launch {
            val res = obdGateway.clearDtcsWithGuard(firstStepArmed, secondStepConfirmed)
            _statusBannerMessage.value = res.reason
            if (res.allowed) {
                cockpitAudio.playConfirmedActionCue("Mode 04 DTC clear confirmed")
                localRepository.logAudit("BATTLE_SCAN", "Mode 04 DTC clear executed with two-step safety guard.")
            }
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
        _customPaintHex.value = null
        _customPaintName.value = null
        viewModelScope.launch {
            val preset = BattleAccentPreset.fromId(profileId)
            preferencesStore.setCustomPaint(null, null)
            preferencesStore.setVisualTheme(
                theme = BattleVisualTheme.fromAccentPreset(preset),
                applyRecommendedGlass = false
            )
            preferencesStore.setActiveProfile(profileId)
            localRepository.logAudit("PROFILE", "Active profile switched to $profileId.")
        }
    }

    fun selectVisualTheme(theme: BattleVisualTheme, applyRecommendedGlass: Boolean = true) {
        viewModelScope.launch {
            preferencesStore.setVisualTheme(theme, applyRecommendedGlass)
            localRepository.logAudit("UI_STUDIO", "Visual theme switched to ${theme.displayName}.")
        }
    }

    fun updateLiquidGlassSettings(settings: LiquidGlassSettings) {
        viewModelScope.launch {
            preferencesStore.setLiquidGlassSettings(settings)
        }
    }

    fun setCornerRadiusStyle(style: CornerRadiusStyle) {
        viewModelScope.launch {
            preferencesStore.setCornerRadiusStyle(style)
        }
    }

    fun setUiDensityMode(mode: UiDensityMode) {
        viewModelScope.launch {
            preferencesStore.setUiDensityMode(mode)
        }
    }

    fun setUiFontScale(scale: Float) {
        viewModelScope.launch {
            preferencesStore.setUiFontScale(scale)
        }
    }

    fun setNavigationStyle(style: NavigationChromeStyle) {
        viewModelScope.launch {
            preferencesStore.setNavigationStyle(style)
        }
    }

    fun setAnimationIntensity(intensity: AnimationIntensity) {
        viewModelScope.launch {
            preferencesStore.setAnimationIntensity(intensity)
        }
    }

    fun setCustomSurfaceHex(hex: Long?) {
        viewModelScope.launch {
            preferencesStore.setCustomSurfaceHex(hex)
        }
    }

    fun applyStudioDesignPreset(preset: StudioDesignPreset) {
        viewModelScope.launch {
            preferencesStore.applyStudioPreset(preset)
            localRepository.logAudit("UI_STUDIO", "Applied Studio OS Profile '${preset.title}'.")
            _statusBannerMessage.value = "Applied '${preset.title}' OS visual profile."
        }
    }

    fun resetUiCustomizationDefaults() {
        viewModelScope.launch {
            preferencesStore.resetCustomizationToDefaults()
            localRepository.logAudit("UI_STUDIO", "Reset UI Customization Studio to defaults.")
            _statusBannerMessage.value = "Restored COOLRAY BATTLE default theme & layout."
        }
    }

    fun setCustomPaint(hex: Int?, name: String?) {
        val masked = hex?.let { it and 0xFFFFFF }
        val cleanName = name?.takeIf { it.isNotBlank() }
        _customPaintHex.value = masked
        _customPaintName.value = cleanName
        viewModelScope.launch {
            preferencesStore.setCustomPaint(masked, cleanName)
        }
    }

    fun saveCustomDesignProfile(name: String, accentHex: Long, envPreset: String) {
        val clean = name.trim().ifEmpty { "CUSTOM" }
        val id = "CUSTOM_${clean.uppercase().replace(Regex("[^A-Z0-9]+"), "_").take(18)}"
        viewModelScope.launch {
            localRepository.upsertCustomProfile(
                VehicleProfileEntity(
                    id = id,
                    name = clean,
                    accentPresetId = "BATTLE",
                    environmentPreset = envPreset,
                    wallpaperAccentHex = accentHex
                )
            )
            preferencesStore.setCustomAccentOverride(accentHex, locked = true)
            preferencesStore.setActiveProfile(id)
            _statusBannerMessage.value = "Saved & applied Design Studio profile '$clean'."
        }
    }

    fun setCustomAccentOverride(hex: Long?, locked: Boolean) {
        viewModelScope.launch {
            preferencesStore.setCustomAccentOverride(hex, locked)
        }
    }

    fun setGestureMapping(slot: LauncherGestureSlot, action: GestureTargetAction) {
        viewModelScope.launch {
            val current = GestureConfigEngine.parse(preferences.value.gestureMappingsRaw).toMutableMap()
            current[slot] = action
            preferencesStore.setGestureMappingsRaw(GestureConfigEngine.serialize(current))
        }
    }

    fun resetGestureMappings() {
        viewModelScope.launch {
            preferencesStore.setGestureMappingsRaw(
                GestureConfigEngine.serialize(GestureConfigEngine.defaultMappings)
            )
        }
    }

    fun setHomeWidgetHidden(widgetKey: String, hidden: Boolean) {
        viewModelScope.launch {
            val current = preferences.value.hiddenHomeWidgets.toMutableSet()
            if (hidden) current.add(widgetKey) else current.remove(widgetKey)
            preferencesStore.setHiddenHomeWidgets(current)
        }
    }

    fun setLockscreenOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setLockscreenOverlayEnabled(enabled)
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

    fun setHomeLayoutStyle(style: HomeLayoutStyle) {
        viewModelScope.launch {
            preferencesStore.setHomeLayoutStyle(style)
        }
    }

    fun setCockpitPersonality(personality: CockpitPersonality) {
        viewModelScope.launch {
            preferencesStore.setCockpitPersonality(personality)
        }
    }

    fun setDriveCockpitLayout(layout: DriveCockpitLayout) {
        viewModelScope.launch {
            preferencesStore.setDriveCockpitLayout(layout)
        }
    }

    fun setWheelFinishId(finishId: String) {
        viewModelScope.launch {
            preferencesStore.setWheelFinishId(finishId)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setHapticsEnabled(enabled)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setReducedMotion(enabled)
        }
    }

    fun setSimulateFlymeHu(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setSimulateFlymeHu(enabled)
        }
    }

    fun setDrawerColumns(columns: Int) {
        viewModelScope.launch {
            preferencesStore.setDrawerColumns(columns)
        }
    }

    fun togglePinnedApp(packageName: String) {
        viewModelScope.launch {
            val current = preferences.value.pinnedAppPackages.toMutableList()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            preferencesStore.setPinnedAppPackages(current)
        }
    }

    fun toggleHiddenApp(packageName: String) {
        viewModelScope.launch {
            val current = preferences.value.hiddenAppPackages.toMutableSet()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            preferencesStore.setHiddenAppPackages(current)
        }
    }

    fun setHomeWidgetOrder(order: List<String>) {
        viewModelScope.launch {
            preferencesStore.setHomeWidgetOrder(order)
        }
    }

    fun saveOwnerVehicleMetadata(
        name: String,
        vin: String,
        plate: String,
        odometerKm: Int?,
        notes: String
    ) {
        viewModelScope.launch {
            preferencesStore.saveOwnerVehicleMetadata(name, vin, plate, odometerKm ?: 0, notes)
            _statusBannerMessage.value = "Saved vehicle owner metadata."
        }
    }

    fun setMediaVolumePercent(percent: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            mediaController.setVolumePercent(percent)
            _mediaState.value = buildMergedMediaState()
        }
    }

    fun toggleMediaMute() {
        viewModelScope.launch(Dispatchers.IO) {
            mediaController.toggleMute()
            _mediaState.value = buildMergedMediaState()
        }
    }

    fun setAiVoicePreferences(voiceLocaleTag: String, ttsMuted: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAiUiPreferences(
                aiModeName = _aiMode.value.name,
                ttsMuted = ttsMuted,
                voiceLocaleTag = voiceLocaleTag
            )
        }
    }

    fun applySavedProfile(profile: VehicleProfileEntity) {
        viewModelScope.launch {
            val accentId = BattleAccentPreset.fromId(profile.accentPresetId).id
            preferencesStore.setActiveProfile(accentId)
            preferencesStore.setShowroomLighting(ShowroomLighting.fromName(profile.environmentPreset))
            if (profile.id.startsWith("CUSTOM_")) {
                preferencesStore.setCustomAccentOverride(profile.wallpaperAccentHex, locked = true)
            } else {
                preferencesStore.setCustomAccentOverride(null, locked = false)
            }
            _statusBannerMessage.value = "Applied profile '${profile.name}'."
        }
    }

    fun deleteCustomProfile(profileId: String) {
        viewModelScope.launch {
            localRepository.deleteCustomProfile(profileId)
            _statusBannerMessage.value = "Deleted custom profile."
        }
    }

    fun setControlTargetValue(target: VehicleControlTarget, value: Float) {
        gatewayCoordinator.setControlTargetValue(target, value)
    }

    fun toggleShowroomAutoOrbit() {
        val next = !_showroomAutoOrbit.value
        _showroomAutoOrbit.value = next
        viewModelScope.launch {
            preferencesStore.setShowroomAutoOrbit(next)
        }
    }

    fun selectCameraPreset(preset: CameraPreset) {
        _selectedCamera.value = preset
    }

    fun startControlHold(target: VehicleControlTarget, openDirection: Boolean) {
        gatewayCoordinator.startControlHold(target, openDirection)
        cockpitAudio.playVisualPreviewCue("${target.label} hold")
    }

    fun stopControlHold(target: VehicleControlTarget) {
        gatewayCoordinator.stopControlHold(target)
    }

    fun doubleTapControl(target: VehicleControlTarget) {
        gatewayCoordinator.doubleTapControl(target)
        cockpitAudio.playVisualPreviewCue("${target.label} double-tap")
    }

    fun toggleDoorOrLight(target: VehicleControlTarget) {
        gatewayCoordinator.toggleDoorOrLight(target)
        cockpitAudio.playVisualPreviewCue(target.label)
    }

    fun applyCabinPreset(preset: CabinQuickPreset) {
        gatewayCoordinator.applyCabinPreset(preset)
        cockpitAudio.playVisualPreviewCue(preset.name)
    }

    // ---- BATTLE AUTOMATIONS Execution & Persistence ----
    fun runAutomationRule(rule: AutomationRuleEntity, userConfirmed: Boolean) {
        val ctx = AutomationRuntimeContext(
            bluetoothConnected = obdScannerState.value.isConnected,
            isParked = activeVehicleTelemetry.value?.isParkedConfirmed ?: true,
            isDriving = (activeVehicleTelemetry.value?.isParkedConfirmed == false) || ((deviceTelemetry.value.gpsSpeedKmh ?: 0f) > 5f),
            isNetworkOnline = weatherState.value.isLive,
            hostBatteryPercent = deviceTelemetry.value.phoneBatteryPercent
        )
        val result = AutomationsEngine.evaluateExecution(
            rule = rule,
            runtimeContext = ctx,
            userConfirmed = userConfirmed,
            activeExecutionChainIds = emptySet()
        )
        viewModelScope.launch {
            when (result) {
                is AutomationEvalResult.Executed -> {
                    when (AutomationActionType.entries.firstOrNull { it.name == rule.actionType }) {
                        AutomationActionType.CHANGE_PROFILE -> selectProfile(rule.actionPayload.ifEmpty { "BATTLE" })
                        AutomationActionType.ACTIVATE_DRIVE_MODE -> _aiActionRouteRequest.value = "drive"
                        AutomationActionType.OPEN_NAVIGATION -> navigateToDestination(rule.actionPayload.ifEmpty { preferences.value.homeNavAddress })
                        AutomationActionType.SET_AMBIENT_AUDIO -> {
                            val env = AmbientSoundEnvironment.entries.firstOrNull { it.name == rule.actionPayload }
                                ?: AmbientSoundEnvironment.STUDIO
                            setAmbientSoundEnvironment(env)
                        }
                        AutomationActionType.RUN_QUICK_SCAN -> readObdDtcs()
                        AutomationActionType.SHOW_ALERT -> {
                            val msg = rule.actionPayload.ifBlank { "${rule.name} executed." }
                            _activeAutomationAlert.value = msg
                            notificationsHelper.postNotification(
                                id = rule.id.hashCode(),
                                title = "COOLRAY BATTLE • ${rule.name}",
                                body = msg
                            )
                        }
                        AutomationActionType.VEHICLE_PREVIEW_MACRO -> {
                            val preset = CabinQuickPreset.entries.firstOrNull {
                                it.name.equals(rule.actionPayload.trim(), ignoreCase = true)
                            } ?: CabinQuickPreset.CLOSE_ALL
                            gatewayCoordinator.applyCabinPreset(preset)
                        }
                        null -> Unit
                    }
                    cockpitAudio.playConfirmedActionCue(rule.name)
                    localRepository.recordAutomationExecution(rule, "EXECUTED", result.message)
                    _statusBannerMessage.value = result.message
                }
                is AutomationEvalResult.Blocked -> {
                    localRepository.recordAutomationExecution(rule, "BLOCKED", result.reason)
                    _statusBannerMessage.value = result.reason
                }
                is AutomationEvalResult.NeedsConfirmation -> {
                    localRepository.recordAutomationExecution(rule, "CONFIRM_REQUIRED", result.reason)
                    _statusBannerMessage.value = result.reason
                }
            }
        }
    }

    fun toggleAutomationRuleEnabled(rule: AutomationRuleEntity, enabled: Boolean) {
        viewModelScope.launch {
            localRepository.upsertAutomationRule(rule.copy(enabled = enabled))
        }
    }

    fun saveCustomAutomationRule(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            localRepository.upsertAutomationRule(rule)
            _statusBannerMessage.value = "Saved automation '${rule.name}'."
        }
    }

    fun deleteAutomationRule(ruleId: String) {
        viewModelScope.launch {
            localRepository.deleteAutomationRule(ruleId)
        }
    }

    fun clearAutomationLogs() {
        viewModelScope.launch {
            localRepository.clearAutomationLogs()
            _statusBannerMessage.value = "Automation execution logs cleared."
        }
    }

    fun dismissAutomationAlert() {
        _activeAutomationAlert.value = null
    }

    private fun isDeviceNetworkOnline(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun triggerMatchingAutomations(triggerType: AutomationTriggerType) {
        val matches = automationRules.value
            .filter { it.enabled && it.triggerType == triggerType.name }
            .sortedByDescending { it.priority }
        matches.take(3).forEach { rule ->
            // Background auto-triggers never silently auto-confirm safety-sensitive rules
            runAutomationRule(rule = rule, userConfirmed = false)
        }
    }

    // ---- Maintenance Reminders & Trip Recorder (Room DB v4) ----
    fun upsertMaintenanceReminder(
        id: Long = 0L,
        title: String,
        category: String,
        dueOdometerKm: Int?,
        dueDateMs: Long?,
        notes: String,
        completed: Boolean = false
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            localRepository.upsertMaintenanceReminder(
                MaintenanceReminderEntity(
                    id = id,
                    title = clean,
                    category = category.ifBlank { "Service" },
                    dueOdometerKm = dueOdometerKm,
                    dueAtMs = dueDateMs,
                    enabled = !completed
                )
            )
            _statusBannerMessage.value = "Saved reminder '$clean'."
        }
    }

    fun deleteMaintenanceReminder(id: Long) {
        viewModelScope.launch {
            localRepository.deleteMaintenanceReminder(id)
        }
    }

    fun startTripRecorder() {
        if (operatingMode.value == OperatingMode.DEMO_SIMULATED) {
            _statusBannerMessage.value = "Demo Mode active: trip persistence is paused. Switch to Universal or OBD-II mode to record real trips."
            return
        }
        tripTickerJob?.cancel()
        val domain = if (obdScannerState.value.isConnected) "OBD_SPEED" else "HOST_GPS"
        val startMs = System.currentTimeMillis()
        _activeTripState.value = ActiveTripRecorderState(
            isRecording = true,
            startTimeMs = startMs,
            sourceDomain = domain
        )
        tripTickerJob = viewModelScope.launch {
            var lastTickMs = System.currentTimeMillis()
            while (isActive && _activeTripState.value.isRecording) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val dtHours = (now - lastTickMs).coerceAtLeast(100L) / 3_600_000.0
                lastTickMs = now
                val obdSpeed = activeVehicleTelemetry.value?.takeIf { operatingMode.value == OperatingMode.CONNECTED_VERIFIED }?.speedKmh?.toDouble()
                val gpsSpeed = deviceTelemetry.value.gpsSpeedKmh?.toDouble()
                val speed = (obdSpeed ?: gpsSpeed ?: 0.0).coerceAtLeast(0.0)
                val prev = _activeTripState.value
                val newDist = prev.distanceKm + (speed * dtHours)
                val elapsedSec = ((now - prev.startTimeMs) / 1000L).coerceAtLeast(1L)
                val avg = if (elapsedSec > 0L) (newDist / (elapsedSec / 3600.0)) else 0.0
                _activeTripState.value = prev.copy(
                    distanceKm = newDist,
                    maxSpeedKmh = maxOf(prev.maxSpeedKmh, speed),
                    avgSpeedKmh = avg,
                    elapsedSec = elapsedSec,
                    sourceDomain = if (obdSpeed != null) "OBD_SPEED" else "HOST_GPS"
                )
            }
        }
    }

    fun stopAndSaveTripRecorder(label: String = "Geely Coolray Trip") {
        tripTickerJob?.cancel()
        tripTickerJob = null
        val snap = _activeTripState.value
        _activeTripState.value = ActiveTripRecorderState()
        if (!snap.isRecording) return
        val endMs = System.currentTimeMillis()
        viewModelScope.launch {
            localRepository.addVerifiedTripRecord(
                TripRecordEntity(
                    label = label.trim().ifEmpty { "Road Trip" },
                    startTimeMs = snap.startTimeMs,
                    endTimeMs = endMs,
                    distanceKm = snap.distanceKm.toFloat(),
                    maxSpeedKmh = snap.maxSpeedKmh.toFloat(),
                    avgSpeedKmh = snap.avgSpeedKmh.toFloat(),
                    sourceDomain = snap.sourceDomain,
                    notes = "Duration ${snap.elapsedSec}s"
                ),
                fromDemoMode = operatingMode.value == OperatingMode.DEMO_SIMULATED
            ).onSuccess {
                _statusBannerMessage.value = "Saved trip (${String.format(Locale.US, "%.2f", snap.distanceKm)} km • ${snap.sourceDomain})."
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "Trip rejected in Demo Mode."
            }
        }
    }

    fun deleteTripRecord(id: Long) {
        viewModelScope.launch {
            localRepository.deleteTripRecord(id)
        }
    }

    private data class QuadAutoSnapshot(
        val mode: OperatingMode,
        val obd: ObdScannerUiState,
        val dev: DeviceTelemetrySnapshot,
        val rules: List<AutomationRuleEntity>
    )

    // ---- BATTLE CARE Darija/FR/EN Draft & Receipt OCR Confirmation ----
    fun prepareCareDraftFromNaturalLanguage(rawInput: String) {
        val cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return
        _pendingCareDraft.value = CareDraftExtractor.extractFromNaturalLanguage(cleaned)
    }

    fun prepareCareDraftFromReceiptPhoto(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeSampledBitmapFromUri(uri) }
            if (bitmap != null && securityPinManager.isCloudPrivacyAllowed()) {
                val ocrResult = battleAiRepository.extractCareDraftFromReceiptBitmap(
                    bitmap = bitmap,
                    overrides = preferences.value.aiModelOverrides
                )
                val draft = ocrResult.getOrNull()
                if (draft != null) {
                    _pendingCareDraft.value = draft
                    return@launch
                }
            }
            _pendingCareDraft.value = CareEventDraft(
                category = "General",
                title = "Receipt Event (Verify Manually)",
                notes = "Receipt photo attached. Offline/OCR unavailable — confirm exact amounts before saving.",
                inputOrigin = "PHOTO_RECEIPT_MANUAL",
                missingFieldsNote = "Please enter exact category, DZD total, and odometer before saving."
            )
        }
    }

    fun dismissPendingCareDraft() {
        _pendingCareDraft.value = null
    }

    private fun decodeSampledBitmapFromUri(uri: Uri): Bitmap? {
        return runCatching {
            val resolver = getApplication<Application>().contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
                    if (maxDim > 1280) {
                        val scale = 1280f / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                resolver.openInputStream(uri)?.use { stream -> BitmapFactory.decodeStream(stream) }
            }
        }.getOrNull()
    }

    // ---- Security PIN & Privacy Controls ----
    fun isSecurityPinConfigured(): Boolean = securityPinManager.isPinConfigured()
    fun isCloudPrivacyAllowed(): Boolean = securityPinManager.isCloudPrivacyAllowed()

    fun setCloudPrivacyAllowed(allowed: Boolean) {
        _cloudPrivacyAllowed.value = allowed
        viewModelScope.launch(Dispatchers.IO) {
            securityPinManager.setCloudPrivacyAllowed(allowed)
            localRepository.logAudit("PRIVACY", "Cloud AI / BATTLE LINK access set to ${if (allowed) "OPT-IN" else "OFFLINE ONLY"}")
        }
        moduleRegistry.refreshStates(operatingMode.value, capabilities.value, cloudAiConfigured = allowed)
    }

    fun configureSecurityPin(pin: String): Boolean {
        val ok = securityPinManager.setPin(pin)
        _isSecurityPinConfigured.value = securityPinManager.isPinConfigured()
        if (ok) {
            viewModelScope.launch { localRepository.logAudit("SECURITY", "Configured 4-8 digit security PIN.") }
        }
        return ok
    }

    fun clearSecurityPin() {
        securityPinManager.clearPin()
        _isSecurityPinConfigured.value = securityPinManager.isPinConfigured()
        viewModelScope.launch { localRepository.logAudit("SECURITY", "Cleared protected settings PIN.") }
    }

    fun verifySecurityPin(pin: String): PinVerifyResult = securityPinManager.verifyPin(pin)

    // ---- BATTLE LINK Optional Cloud Companion Sync ----
    fun syncBattleLinkNow() {
        if (!securityPinManager.isCloudPrivacyAllowed()) {
            _statusBannerMessage.value = "Cloud uploads disabled in Privacy settings."
            return
        }
        viewModelScope.launch {
            val res = battleLinkRepository.syncBackupToCloud(
                activeProfileId = preferences.value.activeProfileId,
                records = verifiedMaintenanceRecords.value,
                scanCount = diagnosticScans.value.size
            )
            res.onSuccess { msg ->
                cockpitAudio.playConfirmedActionCue("Cloud backup complete")
                _statusBannerMessage.value = msg
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "BATTLE LINK unavailable offline."
            }
        }
    }

    fun signOutBattleLink() {
        battleLinkRepository.signOut()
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
        if (ok) {
            viewModelScope.launch { preferencesStore.recordRecentAppLaunch(packageName) }
        } else {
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
        notes: String,
        receiptPhotoUri: String? = null,
        inputOrigin: String = "MANUAL"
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
                receiptPhotoUri = receiptPhotoUri,
                inputOrigin = inputOrigin,
                fromDemoMode = false
            )
            result.onSuccess {
                _pendingCareDraft.value = null
                cockpitAudio.playConfirmedActionCue("Saved BATTLE CARE record")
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
        val records = verifiedMaintenanceRecords.value
        val reminders = maintenanceReminders.value
        val trips = tripRecords.value
        val rules = automationRules.value
        viewModelScope.launch(Dispatchers.Default) {
            val json = BattleLocalRepository.formatExportJson(
                activeProfileId = prefs.activeProfileId,
                renderMode = prefs.renderMode.name,
                lodTier = prefs.lodTier.name,
                records = records,
                reminders = reminders,
                trips = trips,
                rules = rules,
                visualExtras = mapOf(
                    "showroomLighting" to prefs.showroomLighting.name,
                    "wheelFinishId" to prefs.wheelFinishId,
                    "driveCockpitLayout" to prefs.driveCockpitLayout.name,
                    "cockpitPersonality" to prefs.cockpitPersonality.name
                )
            )
            _exportedConfigJson.value = json
            localRepository.logAudit("EXPORT", "Generated creator-attributed v2 configuration JSON backup.")
        }
    }

    fun saveBackupToUri(uri: Uri) {
        val prefs = preferences.value
        val records = verifiedMaintenanceRecords.value
        val reminders = maintenanceReminders.value
        val trips = tripRecords.value
        val rules = automationRules.value
        viewModelScope.launch(Dispatchers.IO) {
            val json = BattleLocalRepository.formatExportJson(
                activeProfileId = prefs.activeProfileId,
                renderMode = prefs.renderMode.name,
                lodTier = prefs.lodTier.name,
                records = records,
                reminders = reminders,
                trips = trips,
                rules = rules,
                visualExtras = mapOf(
                    "showroomLighting" to prefs.showroomLighting.name,
                    "wheelFinishId" to prefs.wheelFinishId,
                    "driveCockpitLayout" to prefs.driveCockpitLayout.name,
                    "cockpitPersonality" to prefs.cockpitPersonality.name
                )
            )
            val saved = runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            if (saved) {
                localRepository.logAudit("EXPORT", "Exported JSON v2 backup file via SAF.")
                _statusBannerMessage.value = "Backup saved cleanly (${records.size} logs, ${reminders.size} reminders, ${trips.size} trips)."
            } else {
                _statusBannerMessage.value = "Could not write backup file to selected destination."
            }
        }
    }

    fun importOwnershipBackupJson(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val rawJson = runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (rawJson.isNullOrBlank()) {
                _statusBannerMessage.value = "Could not read selected JSON backup file."
                return@launch
            }
            val result = localRepository.importBackupV2Json(rawJson)
            result.onSuccess { summary ->
                _statusBannerMessage.value = summary
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "Failed to import JSON backup."
            }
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
        moduleRegistry.refreshStates(operatingMode.value, capabilities.value, cloudAiConfigured = securityPinManager.isCloudPrivacyAllowed())
    }

    fun getFaultMessage(moduleId: String): String? = moduleRegistry.getFaultFor(moduleId)

    fun dismissStatusBanner() {
        _statusBannerMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        activeAiJob?.cancel()
        tripTickerJob?.cancel()
        deviceCollector.stopMonitoring()
        obdGateway.disconnect()
        cockpitAudio.release()
        gatewayCoordinator.shutdown()
    }
}
