# COOLRAY BATTLE — User, Installation, Testing & Recovery Guide

**Creator:** HAMMOUDA LOUAI  
**Package ID:** `com.hammoudalouai.coolraybattle`  
**Minimum Android:** Android 7.0 (API 24) · **Target SDK:** 36

---

## 1. Building & Installing From Source
1. Ensure JDK 17+ (e.g. Android Studio JBR) and Android SDK (`platform-tools`, API 36) are installed.
2. Place `debug.keystore` at project root (excluded from Git; standard `androiddebugkey` alias / `android` password).
3. Run:
   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
   ```
4. Install onto an attached USB/Wi-Fi Android device (`<serial>`):
   ```powershell
   android run --apks=app\build\outputs\apk\debug\app-debug.apk --device <serial>
   ```
   *(If upgrading over an APK signed with a different keystore such as Google AI Studio, uninstall the previous package first after exporting any JSON backups in `Care & System`.)*

---

## 2. Everyday Usage & Key Features
- **Home 3D Digital Garage:**
  - Tap **`3D TWIN` / `STUDIO`** to toggle between high-res 2026 Coolray Battle reference photography and the native interactive Filament renderer.
  - Tap **`GLB`** to import any standalone `.glb` 3D file into local app storage, or **`ZIP`** to load a full Three.js `.zip`/`.basis`/`.glb` showroom pack (**100% offline** via bundled `assets/vendor/`).
  - Tap **`STATS`** for Telemetry / Specs / Controls inspector drawer.
- **Media Track Titles & Notifications:**
  - Open **Quick Panel** -> tap **`ENABLE MEDIA TRACKS & NOTIFICATION FEED`** once to grant optional Notification Listener access so Spotify/YouTube Music track titles and priority driving alerts appear on Home and Quick Panel.
- **BATTLE SCAN (Real Bluetooth ELM327 OBD-II):**
  - Pair your ELM327 Bluetooth OBD-II adapter in Android Bluetooth settings.
  - Open **Scan** -> tap **`SCAN BT`** -> **`CONNECT`**.
  - Read SAE J1979 Mode 01 live PIDs, Mode 09 VIN, Mode 03 DTCs, save snapshots to **Verified Scan History**, and link scans directly into **`BATTLE CARE`**. Clearing codes (Mode 04) requires two-step confirmation while safely parked.
- **BATTLE CARE (Darija / French / English + Receipt OCR):**
  - Open **Care & System**, type naturally (e.g., `"lyom ghselt tomobil"` or `"bdelt l'huile Castrol 5W-30 w 156000 km 9500 da"`), tap **`PREPARE DRAFT`**, or tap **`SCAN RECEIPT OCR`** to extract fields from a photo. Review and confirm before saving.
  - Tap **`EXPORT JSON`** / **`IMPORT JSON`** at any time for full local backup & restore.
- **BATTLE VISION / SENSE / PARK & AUTOMATIONS:**
  - Accessible from **Apps Hub** (`VISION & PARK`, `AUTOMATIONS`), **Quick Panel**, or **`BATTLE AI`** voice/text commands (`"open vision"`, `"switch to Night profile"`, `"navigate to Oran"`).

---

## 3. Recovery & Safety (Non-Destructive Guarantee)
COOLRAY BATTLE installs in **Standalone App Mode** by default and never alters system files or stock car infotainment firmware.
- If you enabled optional **Default Launcher Mode** in `Care & System`, revert immediately via:
  1. **Quick Panel -> `NATIVE ANDROID SETTINGS FALLBACK`**, or
  2. **Care & System -> Toggle `Standalone App Mode` off**, or
  3. **Care & System -> `HOME CHOOSER`** -> choose your stock phone/tablet launcher, or
  4. Standard `adb shell pm uninstall com.hammoudalouai.coolraybattle` / Android Settings → Apps → Uninstall.

---

## 4. Documented Hardware Limitations
- On stock unprivileged phones, tablets, and locked production Flyme Auto head units without OEM keys, physical window/sunroof/light relays, factory LVDS 360° cameras, and ADAS millimeter-wave object tracks remain **`UNSUPPORTED` / `NOT_YET_TESTED`** outside Quarantined Demo Mode. Nothing is ever fabricated as genuine vehicle telemetry.
