# COOLRAY BATTLE

**DESIGNED & DEVELOPED BY HAMMOUDA LOUAI**

Native Android automotive digital cockpit, interactive sculpted 3D Showroom, driving workspace, configurable cockpit hub, Firebase AI Logic voice & chat co-pilot, independent capability detection system, and local-first vehicle ownership platform architected for the **2026 Geely Coolray Battle (Algeria / Flyme Auto)** — engineered as a universal, hardware-independent Android APK that installs and runs seamlessly on ordinary Android phones, tablets, and Android Studio emulators.

---

## Official Application Identity
- **Product Name:** COOLRAY BATTLE
- **Original Creator & Developer:** **HAMMOUDA LOUAI**
- **Attribution:** `DESIGNED & DEVELOPED BY HAMMOUDA LOUAI`
- **Android Namespace & Application ID:** `com.hammoudalouai.coolraybattle`
- **Architecture:** Kotlin + Jetpack Compose (Material 3) + MVVM + Room + DataStore + OpenGL ES 2.0/3.0 + Firebase AI Logic (Gemini)

---

## Flagship Cockpit Workspaces & Architecture
1. **HOME COMMAND CENTER:**
   - Full-bleed interactive sculpted 3D **2026 Geely Coolray Battle** stage (free 360° touch orbit, pinch zoom, clearcoat Blinn-Phong lighting, floating gloss-black roof, circular multi-spoke black alloy wheels with red calipers, split Battle rear spoiler, full-width crimson lightbar, quad chrome exhausts).
   - Live clock/date/profile header, real Open-Meteo weather sync (zero fabricated numbers), real Android `AudioManager` media transport controls, Google Maps Home/Work/POI quick launch, honest vehicle status cluster (`--` / `NO VEHICLE LINKED` outside Demo Mode), and 6-module command dock (**Showroom, Drive, Hub, Scan, Care, Battle AI**).
2. **DEDICATED 3D SHOWROOM & CONFIGURATOR:**
   - Dedicated full-screen / landscape split-screen 3D studio with 6 smoothly interpolated camera presets (`3/4 Hero`, `Front Grille`, `Rear Wing`, `Side Profile`, `Top Studio`, `Wheel Detail`), paint & caliper finish presets (`BATTLE`, `ORIGINAL`, `PURE`, `NIGHT`), 3 studio lighting rigs (`Obsidian Studio`, `Night Garage`, `Crimson Track`), Auto-Orbit toggle, adaptive Home vs. Showroom LOD, Khronos glTF 2.0 / `.glb` binary asset importer, and honest visual-preview / Demo Mode aperture controls.
3. **DEDICATED DRIVE WORKSPACE:**
   - Google Maps turn-by-turn navigation launcher with customizable Home/Work shortcuts and quick POI search (`Fuel`, `Parking`, `Service`, `Wash`), high-legibility speed & tactical compass cluster strictly separated under `HOST DEVICE GPS` vs. `DEMO SIMULATED`, and glove-friendly media & volume controls.
4. **CONFIGURABLE COCKPIT HUB & APP DRAWER:**
   - User-reordered and toggleable functional cockpit panels persisted in DataStore, quick-launch installed apps strip, and full searchable Android App Drawer.
5. **BATTLE AI (GEMINI CHAT + VOICE CO-PILOT):**
   - Multi-turn streaming **Gemini** chat powered by **Firebase AI Logic** (`Firebase.ai`) and Firebase App Check with selectable execution tiers (`Fast Cockpit`, `Balanced`, `Deep Diagnostics`) and hands-free **Voice Co-Pilot** (`SpeechRecognizer` + Gemini + `TextToSpeech`).
6. **FIVE-LAYER SAFETY & HONESTY ARCHITECTURE:**
   - **Universal Core** (offline-capable, hardware-independent), **Optional Vehicle Integration**, **Quarantined Demo Mode** (`DEMO MODE • SIMULATED`, immediate stop on disable, blocked from verified Room storage), **Verified Connected Mode**, and **Independent 12-Feature Capability Detection** (`Scan` & `Care & System`).
   - Supports **Standalone App Mode** (default) + opt-in **Android Default Launcher Mode** with 1-tap native Android Settings fallback.

---

## Build & Verification
```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest --tests "com.hammoudalouai.coolraybattle.CoolrayBattleFoundationTest" --tests "com.hammoudalouai.coolraybattle.ExampleUnitTest"
```
- Install the generated debug APK onto any Android 7.0+ (API 24+) phone or Android Studio emulator.
- By default, **COOLRAY BATTLE** opens in **Standalone App Mode** and does not alter your stock launcher.

---

## Project Tracking
See [`PROJECT_STATUS.md`](PROJECT_STATUS.md) for current milestone progress, verified build/test outcomes vs. tests required on physical phone/emulator hardware, known boundaries, and next steps.
