# COOLRAY BATTLE — Phase 0 & Phase 1 Discovery, Technical Feasibility & Codebase Audit

**Creator:** HAMMOUDA LOUAI  
**Application ID:** `com.hammoudalouai.coolraybattle`  
**Target Vehicle:** 2026 Geely Coolray Battle (Algeria / Coolray L — Binyue L facelift)  
**Document Standard:** Distinguishes **[VERIFIED]** measurements/observations from **[DOCUMENTED]** public specs and **[UNVERIFIED / REQUIRES VEHICLE CHECK]** OEM internals.

---

## 1. Phase 0 — Hardware, OS & Platform Discovery Report

### A. Observed Development Hardware vs. Target In-Vehicle Head Unit
| Property | Development Test Device (Observed via ADB) | Target Vehicle Cockpit (Documented 2026 Coolray Battle / L) | Confidence |
| :--- | :--- | :--- | :--- |
| **Model / Hardware** | Xiaomi `2311DRK48G` (Serial `HADYUGCMCAH6IZCE`) | Factory 14.6" Infotainment + 8.8" Instrument Cluster (**ECARX E02** cockpit platform) | **[VERIFIED Dev]** / **[DOCUMENTED Car]** |
| **Firmware / UI** | Android 16 (API 36); installed `app-debug.apk` cleanly at PID `20854` | **Flyme Auto** (Meizu/ECARX Android Automotive derivative; export trims vary with Carlink/CarPlay adapters; older E02 BMA builds run Android 9–10+ vendor builds) | **[VERIFIED Dev]** / **[DOCUMENTED Car]** |
| **Display & Preview** | `1220×2712` @ `480 dpi` physical (`arm64-v8a`); simulated inside `FlymeAutoHeadUnitViewport` (`14.6" • 1920×1080 16:9`) | Central **14.6" FHD (`1920×1080`)** + **8.8" LCD** cluster | **[VERIFIED Dev]** / **[DOCUMENTED Car]** |
| **CPU / GPU / Memory** | MediaTek `MT6897`, `11,595,328 kB` (~11.1 GB) RAM, `465G` `/data` (`171G` free) | Documented ECARX E02 baseline uses MediaTek Helio P60 (4×A73 + 4×A53) / Mali-G72 MP3, 4 GB LPDDR4, 64 GB eMMC, plus NPU (newer Flyme Auto variants may vary) | **[VERIFIED Dev]** / **[DOCUMENTED Car]** |
| **Graphics APIs** | OpenGL ES 3.0+ + Vulkan + Google Filament `1.69.5` + WebGL2 | OpenGL ES 3.0+ (`Mali-G72` class); **WebGL2** & HWUI budget must stay conservative | **[VERIFIED App]** / **[DOCUMENTED Car]** |
| **Connectivity** | Bluetooth Classic + BLE, Wi-Fi, GPS/Location, AudioManager | Dual-band Wi-Fi, Bluetooth, 4G T-Box, USB, internal BMA CAN/CAN-FD via ECARX HAL | **[DOCUMENTED]** |
| **ADB / Sideloading** | Standard USB ADB enabled; zero root required | **Locked down on production Flyme Auto**: Developer Options & ADB hidden; third-party APKs blocked without dealer/engineering mode or unauthorized hardware UART/board pin bypass (which we **explicitly do NOT perform**) | **[VERIFIED Dev]** / **[DOCUMENTED Car]** |
| **Launcher / Vehicle Privileges** | Standard unprivileged Android (`minSdk=24`, `targetSdk=36`) | ECARX `CarApi` & `android.car.permission.*` require **OEM platform signature keys** (`signature|privileged`); third-party APKs get `SecurityException` on body/ADAS APIs | **[VERIFIED App]** / **[DOCUMENTED Car]** |

### B. Platform Classification & Restrictions
1. **Production Head Unit Classification:** **Locked customized Android automotive environment (Flyme Auto / ECARX)** where core vehicle control (`CarApi`) and camera/ADAS HALs are guarded by manufacturer signing keys.
2. **Aftermarket Tablet / Owner Phone Classification:** **Standard Android device (`API 24+`)** with full Compose UI, Room SQLite, DataStore, OpenGL ES / Filament 3D, Camera/Photo Picker, GPS/Sensors, Google Maps Intents, and Bluetooth Classic RFCOMM (`ELM327`).
3. **Engineering Consequence:** COOLRAY BATTLE **must remain a universal unprivileged APK** as its core foundation — never assuming root, `android.car`, or undocumented Flyme exploits — while gating OEM body/ADAS feeds behind pluggable `VehicleGatewayProvider` contracts that stay `NOT_YET_TESTED` / `UNSUPPORTED` until an authorized bridge exists.

### C. Selected Architecture, Performance Budget & Risks
- **Selected Stack (Verified in `gradle/libs.versions.toml`):** Kotlin `2.4.21`, Jetpack Compose BoM `2024.09.00`, Material 3, Room `2.7.0` (KSP), DataStore `1.1.7`, Google Filament `1.69.5` + OpenGL ES 3.0 (`CoolrayGLTextureView`) + WebView/Three.js pack viewer (`CoolrayThreeShowroomView`), Moshi `1.15.2`, OkHttp `4.10`, Firebase BoM `35.1.0` (`firebase-ai`, App Check, optional Firestore/Auth), `PerformanceManager` + `RenderQualityAdapter`.
- **Target Performance Budget (ECARX E02 / Midrange Android Class):**
  - UI frame budget: `<= 16.6 ms` (60 fps) in Everyday/Drive modes; throttle idle Home 3D rendering to avoid `EglManager::fenceWait` HWUI stalls and thermal throttling.
  - Peak Java/Native Heap target: `< 350 MB` when `.glb` / showroom assets are loaded; dispose textures cleanly when navigating away from Showroom.
- **Initial Risks:**
  1. Unprivileged APKs cannot invoke ECARX `CarApi` or bypass the BMA Central Gateway (`0x27` Security Access).
  2. External WebView CDN links (`Three.js`, `Draco`, `Basis`) in `assets/coolray_showroom_engine.html` fail completely when the tablet is offline unless bundled locally into APK `assets/`.
  3. On Algerian imports vs GCC/GCC-spec vs official Geely Algeria trims, ADAS L2 / BSD radar availability varies by sub-trim (GF / Battle / Battle Top).

---

## 2. Phase 1 — 2026 Algerian Geely Coolray Battle Vehicle & Interface Matrix

Trim baseline verified from Algerian / Coolray L documentation: **1.5L Turbo 4-cylinder (~181 hp, 290 Nm)**, **7-speed Wet DCT**, **4,380 × 1,810 × 1,615 mm**, white two-tone body with black roof/pillars/mirrors, Battle Axe 18" black alloys with red calipers, sporty rear wing, and quad exhausts (verified against the 5 owner studio photographs).

| Feature | Hardware / Module | Interface | Accessibility (Unprivileged Tablet) | Update Rate | Accuracy / Limitations | Permissions Required | Safety & Restrictions | Confidence |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Powertrain Speed / RPM / Coolant / Intake / Load / Throttle** | EMS / TCM | ISO 15765-4 OBD-II (`ELM327` BT RFCOMM) | **Accessible** via external BT/Wi-Fi OBD-II dongle | ~2–10 Hz (PID polling cycle) | Real-time SAE J1979 values; depends on dongle chip & ECU PID bitmask `0100/0120` | `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` | Read-only PID polling safe while driving | **Verified Protocol** |
| **Diagnostic Trouble Codes (DTCs Mode 03) & Clear (Mode 04)** | EMS / Gateway | ISO 15765-4 OBD-II (`03` / `04` / `09` VIN) | **Accessible** (Powertrain generic `P0xxx` & VIN guaranteed; manufacturer `U/B/C` ECUs vary) | On demand | Does **not** scan proprietary BCM/SRS/ADAS modules without OEM UDS DIDs | `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` | Mode 04 **strictly gated by two-step parked confirmation** | **Verified Protocol** |
| **Doors Open/Closed State** | BCM (Body Control Module) | Internal BMA Comfort CAN / ECARX `CarApi` | **Blocked on standard OBD-II**; requires Flyme signature `CarApi` or verified passive CAN tap | Event-driven (~10–50 ms on bus) | Not readable via standard Mode 01 PIDs | OEM Signature (`CarApi`) or passive gateway | Read-only safe; never spoof open/closed state | **Partially Verified (Gateway-Gated)** |
| **Windows (4× incl. Front-Right)** | BCM / Door Modules | UDS `0x2F` (`0x27` Seed-Key) or ECARX `CarApi` | **Inaccessible without OEM keys / verified UDS `0x27` unlock** | Command/status feedback | Must verify pinch/anti-trap & live hall-sensor % before trusting position | OEM Signature / Security Access `0x27` | Hold-to-move / release-to-stop FSM required; anti-pinch risk if bypassed | **Unavailable without OEM Access** |
| **Panoramic Sunroof (*Toit ouvrant*)** | Overhead Roof Module / BCM | UDS `0x2F` / Comfort CAN / `CarApi` | **Inaccessible without OEM keys / verified UDS `0x27` unlock** | Command/status feedback | Stages (Closed / Tilt / Vent / Full) require verified position feedback | OEM Signature / Security Access `0x27` | Must stop immediately on finger release; zero blind writes | **Unavailable without OEM Access** |
| **Exterior Lighting Control** | BCM / LED Controllers | Comfort CAN / ECARX `CarApi` | **Inaccessible without OEM authorization** | On command + state broadcast | Read-back state only reliable via authorized CAN/CarApi | OEM Signature | **Hard safety interlock: ONLY permitted when Gear == P and Speed == 0** | **Unavailable without OEM Access** |
| **Front & Rear Parking Radar** | PDC Ultrasonic ECU | Chassis CAN / ECARX `CarApi` | **Blocked on standard OBD-II**; filtered by BMA Central Gateway | ~10–20 Hz when R/Low speed active | Zone/distance values only valid from genuine PDC frames | OEM Signature or direct Chassis CAN tap | Informational only; must never mute factory beeps | **Requires Manufacturer / Gateway Tap** |
| **BSD / RCTA / DOW Warnings** | Rear Corner Millimeter-Wave Radars | Chassis/ADAS CAN / `CarApi` | **Inaccessible via standard OBD-II**; trim-dependent on Algerian imports | Event-driven warnings | **Warning flags only** (no reliable raw radar coordinates over OBD) | OEM Signature | Never infer object distance/X-Y from a Boolean BSD lamp | **Requires Manufacturer / Gateway Tap** |
| **360° / 540° Surround Camera** | 4× LVDS/AHD Cameras -> IHU SoC | Analog/MIPI/LVDS directly into ECARX Video HAL | **Inaccessible to third-party Android apps** (direct hardware pipeline to Flyme camera app) | 30 fps hardware overlay | Android `Camera2` on phone/tablet cannot see factory car exterior cameras | Privileged Camera/EVS HAL | Never block or replace factory Reverse Gear (`R`) camera overlay | **Currently Inaccessible** |
| **ADAS Forward Object Tracks (ACC/LKA/FCW)** | Forward Mono Camera / Front Radar | Private ADAS CAN-FD / ECARX internal bus | **Currently inaccessible** on external tablet or unprivileged APK | Sensor rate (if OEM exposed) | **Zero fabrication rule:** do not simulate nearby cars outside Demo Mode | Manufacturer / ADAS Vendor Access | Safety-critical; informational display only | **Currently Inaccessible** |

---

## 3. Feature Technical Feasibility Matrix (Master Brief Section 32)

### 1) Fully Achievable (Universal Standalone Android — Works Now)
- Native Android launcher (`Home`, Search-first `App Drawer`, `Quick Panel`, opt-in `HOME` alias + Android Settings recovery).
- Fluid Graphite/Obsidian automotive **Design System** (`Theme.kt`, `LiquidGlass.kt`) with dynamic profile accent locking (`ORIGINAL`, `BATTLE`, `PURE`, `NIGHT`, `CUSTOM`).
- **3D Digital Twin Showcase & Configurator**: Local Khronos `.glb` importer (Filament) + `.zip`/`.basis` showroom pack + 2026 Coolray Battle photoreal studio stages + adaptive `PerformanceManager` thermal/FPS governor.
- **BATTLE CARE**: Local-first Room SQLite maintenance & DZD expense ledger, category filtering, Photo Picker receipts, JSON backup export/import.
- **BATTLE DRIVE / NAV / HUB**: Host GPS speed & compass (`HOST DEVICE`), `AudioManager` media transport, Google Maps/Waze intents + POIs, customizable panel Hub.
- **BATTLE AI**: Local-first `OfflineLocalCommandEngine` + optional cloud Gemini models (`AiModelRegistry`) + TTS voice with `AudioFocus`.

### 2) Achievable with Limitations
- **On-screen 3D Vehicle Controls (Windows / Sunroof / Doors / Lights)**: Full hold/release/double-tap FSM + Parked safety interlock work in **Visual Preview** and **Quarantined Demo Mode**; live state feedback requires an external vehicle bridge.
- **Live Weather & Location-aware Scene Sync**: Works online via Open-Meteo using host GPS (`ACCESS_FINE_LOCATION`), degrades cleanly to cached/manual override offline.
- **Now-Playing Track Metadata**: `AudioManager` transport works universally; reading active song title/artist requires optional `MediaSessionManager` (`NotificationListenerService` opt-in).
- **Receipt OCR (`BATTLE CARE`)**: Photo attachment works zero-permission today; automated Darija/French/English OCR field extraction requires wiring Google ML Kit Text Recognition (offline) or Gemini Vision (online) into a draft confirmation sheet.

### 3) Requires Additional Authorized Hardware
- **`BATTLE SCAN` Live Powertrain Telemetry & DTCs**: Requires a paired Bluetooth Classic / BLE **ELM327 / STN OBD-II adapter** (genuine `STN1170`/`OBDLink` recommended over cheap clone chips to avoid CAN drops).
- **Read-Only Passive CAN Telemetry (Doors, PDC Radar, Gear, Fuel)**: Requires an authorized read-only CAN-to-USB/BT bridge connected on the diagnostic side **only if** the BMA Central Gateway routes those frames or via an authorized diagnostic tap (still subject to gateway filtering).

### 4) Requires Manufacturer Access (ECARX / Flyme Auto Keys)
- **Live Physical Window, Sunroof & Exterior Light Actuation** via Flyme Auto UI (`ECARX CarApi` + platform signing certificate or Geely-supplied UDS `0x27` seed-key).
- **Factory BSD / RCTA / DOW Alert Subscription** from the head-unit Vehicle HAL.
- **System Default Launcher Override on Locked Flyme Auto Firmware** (ADB/system whitelist required on the car's stock IHU).

### 5) Currently Inaccessible (Without Invasive Hardware Mods)
- **Raw 360° / 540° Exterior LVDS/AHD Camera Streams** into an unprivileged third-party app.
- **Genuine ADAS Object Tracks** (lane geometry, nearby car bounding boxes/velocities from the forward radar/camera) for Level 3 `BATTLE VISION`.
- **Direct ADB Sideloading on Production Locked Flyme Auto** without engineering access.

### 6) Requires Further Investigation (On-Owner-Car Verification Checklist)
- Confirm exact ADB / third-party APK installation policy on the owner's actual **2026 Algerian Coolray Battle** head unit UI settings.
- Probe connected ELM327 PIDs (`0100`, `0120`, `0140`, `0902`, voltage `ATRV`) against the owner's actual **1.5TD ECU** to list exact supported PIDs vs unsupported ones.
- Inspect whether **MediaSession `NotificationListenerService`**, **ML Kit on-device OCR**, and **offline bundled Three.js** meet ECARX E02 memory/CPU targets.

---

## 4. Current Codebase Audit vs. Master Brief (Sections 1–32)

| Brief Area | Current Implementation in Repo | Honest Status | Concrete Missing Work |
| :--- | :--- | :--- | :--- |
| **Core Launcher / Drawer / Quick Panel (Secs 6, 19)** | `HomeScreen`, `AppsDrawerScreen`, `QuickPanelSheet`, `LauncherCore` | **Implemented (Core)** | Gesture conflict detector/remapper UI; movable/resizable Home widgets; priority Android notification shade listener (`NotificationListenerService`) & brightness slider |
| **3D Digital Twin & Studio (Sec 7)** | `CoolrayPhotorealStudioStage`, `VehicleHeroViewport`, `CoolrayThreeShowroomView`, `ShowroomScreen` | **Implemented (Adaptive)** | Bundle Three.js/Draco/Basis JS locally in `assets/` for offline `.zip` packs; saved custom build comparison profiles |
| **Direct 3D Vehicle Controls (Sec 8)** | `CoolrayVehicleInterfaceSpec`, `VehicleGatewayCoordinator` FSM | **Implemented (Preview/Demo)** | Remains in `Visual Preview` / `Demo` until verified vehicle bridge attached (honest by design) |
| **BATTLE VISION / SENSE / PARK (Secs 9–11)** | Capability enums exist in `CapabilityModels.kt` & `CapabilityDetector.kt` | **Missing UI & Coordinator (`implementedNow = false`)** | Build capability-gated Level 1/2/3 `BattleVisionScreen` / sensor health card + `BATTLE PARK` preview/demo mode with strict anti-fabrication banners |
| **BATTLE DRIVE / NAV / HUB (Secs 12–13, 18)** | `DriveScreen`, `HubScreen`, `NavigationShortcutsHelper` | **Implemented (Core)** | Driving-state auto-switch hysteresis; Hub `NAV DRIVE` / `MEDIA` / `DIAGNOSTICS` one-tap presets; split-screen drag/resize UX |
| **BATTLE SCAN (Sec 14)** | `Elm327Protocol`, `BluetoothElm327Gateway`, `CapabilitiesScreen` | **Implemented (OBD-II Core)** | Persist scan history & DTC snapshots into Room database; exportable diagnostic report + link to `BATTLE CARE` repair logs; freeze-frame Mode `02` UI |
| **BATTLE CARE (Sec 15)** | `BattleEntities` (`VerifiedMaintenanceEntity`), `BattleDatabase` v2, `SystemSettingsScreen` | **Implemented (Ledger Core)** | Natural-language **Darija/FR/EN event draft parser** + **Photo Receipt OCR** confirmation flow; mileage/date reminder notifications; audit trail editor |
| **BATTLE AI (Sec 16)** | `BattleAiRepository`, `OfflineLocalCommandEngine`, `AiModelRegistry`, `BattleAiScreen` | **Implemented (Chat/Voice)** | Action execution router (`open app`, `change profile`, `start nav`, `search CARE records` from AI intents) |
| **BATTLE AUTOMATIONS (Sec 17)** | Registry entry only (`implementedNow = false`) | **Not Implemented** | Build 3-tier `AutomationsEngine` (6 Simple routines, Custom builder, Advanced multi-trigger/cooldown/loop guard + Room audit history) |
| **Personalization, Audio & Lockscreen (Secs 20–22)** | `BattleAccentPreset`, `StartupBrandReveal`, `ShowroomScreen` | **Partial** | `Design Studio` full custom profile creator (`CUSTOM` unlimited saves, color picker, font/widget lock); ambient environmental soundscapes + Android-focus interaction sounds; optional Lockscreen overlay screen |
| **BATTLE LINK & Security (Secs 23, 25)** | Registry entry (`implementedNow = false`); `AuditLogEntity`; App Check | **Partial** | PIN/Biometric lock for protected diagnostic/Mode 04 settings; opt-in `BATTLE LINK` Google Sign-In + Firestore sync |
| **Phase 9–10 Verification (Secs 26, 29, 31)** | `:app:assembleDebug` + 24 JVM unit tests + `HADYUGCMCAH6IZCE` launch verified | **Partial** | Real-device sustained thermal/memory benchmark log, `Robolectric` / Compose UI instrumentation tests, User Guide & Recovery manual |

---

## 5. Immediate Next Engineering Decision (Technical Lead Plan)

Instead of leaving missing core systems unbuilt, execute in strict vertical slices with compile + test gates after every slice:
1. **Slice A — Offline Resilience & Audio/Media Polish:** Bundle `Three.js` / `Draco` / `Basis` assets locally so multi-file `.zip` 3D packs work offline; add optional `NotificationListenerService` `MediaSession` bridge (track title/artist) + ambient sound & confirmation-distinct interaction audio engine.
2. **Slice B — `BATTLE SCAN` Persistence + `BATTLE CARE` Darija/OCR Draft Engine:** Save real OBD-II scan sessions to Room, connect `BATTLE SCAN` findings to `BATTLE CARE` repairs, and add Darija/French/English structured draft extraction + OCR confirmation UI.
3. **Slice C — `BATTLE VISION / SENSE / PARK` + `BATTLE AUTOMATIONS`:** Ship capability-gated Level 1–3 Vision/Sensor/Park UI (strictly zero fabricated objects outside Demo) and offline loop-guarded `AutomationsEngine` (Simple/Custom/Advanced).
4. **Slice D — Launcher Polish, Security Lock, `BATTLE LINK` & Phase 10 Release Package:** Gesture remapper, protected-settings PIN gate, opt-in Firestore companion sync, sustained FPS/thermal benchmarking, and complete documentation.
