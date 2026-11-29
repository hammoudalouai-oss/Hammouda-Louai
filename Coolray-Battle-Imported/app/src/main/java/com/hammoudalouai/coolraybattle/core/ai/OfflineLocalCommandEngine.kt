package com.hammoudalouai.coolraybattle.core.ai

/**
 * Executable launcher/cockpit action intents parsed cleanly from natural-language user prompts
 * (English, French, Algerian Darija) without inventing unverified vehicle commands.
 */
sealed interface BattleAiActionIntent {
    data class OpenApp(val appQuery: String) : BattleAiActionIntent
    data class SwitchProfile(val profileId: String) : BattleAiActionIntent
    data class NavigateRoute(val route: String, val label: String) : BattleAiActionIntent
    data class StartNavigation(val destination: String) : BattleAiActionIntent
    data class SearchCareRecords(val keyword: String) : BattleAiActionIntent
}

/**
 * 100% offline-capable deterministic command engine and OBD-II DTC reference table
 * for the 2026 Geely Coolray Battle (1.5TD + 7DCT).
 *
 * Guarantees BATTLE AI remains helpful and honest even with zero internet connection
 * or when cloud AI quota/network is unavailable.
 */
object OfflineLocalCommandEngine {

    data class OfflineReply(
        val text: String,
        val engineId: String,
        val actionIntent: BattleAiActionIntent? = null
    )

    private val dtcTable: Map<String, String> = mapOf(
        "P0171" to "P0171 — System Too Lean (Bank 1). On a 1.5TD direct-injection engine, inspect boost/intake hoses, PCV diaphragm, MAF/MAP sensor cleanliness, and fuel rail pressure.",
        "P0172" to "P0172 — System Too Rich (Bank 1). Check air filter restriction, high-pressure fuel injector seal, or leaky purge valve.",
        "P0128" to "P0128 — Coolant Thermostat Below Regulating Temperature. Engine takes too long to warm up; verify coolant temp sensor and thermostat housing.",
        "P0118" to "P0118 — Engine Coolant Temperature Circuit High. Check ECT sensor connector and harness.",
        "P0299" to "P0299 — Turbocharger Underboost. Inspect intercooler piping clamps, blow-off/recirculation valve, and electronic wastegate actuator.",
        "P0300" to "P0300 — Random/Multiple Cylinder Misfire Detected. Check spark plug gap/fouling, ignition coils, and fuel quality (use 95 RON / verified station fuel in Algeria).",
        "P0301" to "P0301 — Cylinder 1 Misfire Detected. Inspect Cylinder 1 ignition coil & spark plug.",
        "P0302" to "P0302 — Cylinder 2 Misfire Detected. Inspect Cylinder 2 ignition coil & spark plug.",
        "P0303" to "P0303 — Cylinder 3 Misfire Detected. Inspect Cylinder 3 ignition coil & spark plug.",
        "P0304" to "P0304 — Cylinder 4 Misfire Detected. Inspect Cylinder 4 ignition coil & spark plug.",
        "P0420" to "P0420 — Catalyst System Efficiency Below Threshold (Bank 1). Verify downstream O2 sensor readings and exhaust manifold leaks before replacing catalytic converter.",
        "P0505" to "P0505 — Idle Air Control / Throttle Body System. Clean electronic throttle bore and check battery voltage.",
        "U0100" to "U0100 — Lost Communication with ECM/PCM. Check 12V battery state, OBD-II connector seating, and CAN bus fuses."
    )

    private val dtcRegex = Regex("""\b([PCBU][0-3][0-9A-F]{3})\b""", RegexOption.IGNORE_CASE)

    fun lookupDtc(code: String): String? = dtcTable[code.uppercase().trim()]

    fun detectActionIntent(userPrompt: String): BattleAiActionIntent? {
        val trimmed = userPrompt.trim()
        val lower = trimmed.lowercase()

        Regex("""^(?:navigate\s+to|route\s+to|go\s+to|aller\s+à|dirige\s+vers)\s+(.+)$""", RegexOption.IGNORE_CASE)
            .find(trimmed)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { dest ->
                return BattleAiActionIntent.StartNavigation(dest)
            }

        when {
            listOf("obsidian profile", "obsidian theme", "night profile", "profil night", "mode nuit", "switch to night", "switch to obsidian").any { it in lower } ->
                return BattleAiActionIntent.SwitchProfile("OBSIDIAN")
            listOf("battle profile", "battle theme", "profil battle", "switch to battle").any { it in lower } ->
                return BattleAiActionIntent.SwitchProfile("BATTLE")
            listOf("sport profile", "sport theme", "switch to sport").any { it in lower } ->
                return BattleAiActionIntent.SwitchProfile("SPORT")
            listOf("touring profile", "touring theme", "switch to touring").any { it in lower } ->
                return BattleAiActionIntent.SwitchProfile("TOURING")
            listOf("oem profile", "oem theme", "original profile", "profil original", "switch to original", "switch to oem").any { it in lower } ->
                return BattleAiActionIntent.SwitchProfile("OEM")
            listOf("pure profile", "profil pure", "switch to pure").any { it in lower } ->
                return BattleAiActionIntent.SwitchProfile("OBSIDIAN")
            listOf("open scanner", "open battle scan", "ouvrir scan", "open intelligence", "vehicle intelligence", "diagnostics").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("capabilities", "VEHICLE INTELLIGENCE")
            listOf("open cockpit", "battle drive", "drive mode", "open drive").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("drive", "COCKPIT 2.0")
            listOf("open inspect", "inspect vehicle", "vehicle inspector").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("inspect", "VEHICLE INSPECT")
            listOf("open drawer", "open apps", "all apps").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("apps", "APP DRAWER")
            listOf("open quick panel", "quick controls", "control center").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("quick_panel", "QUICK PANEL")
            listOf("open vision", "open battle vision", "open park", "parking view").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("vision", "BATTLE VISION")
            listOf("open automations", "open routines", "automations").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("automations", "BATTLE AUTOMATIONS")
            listOf("open showroom", "open 3d garage", "3d showroom").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("showroom", "3D SHOWROOM")
            listOf("open settings", "open care", "system settings", "preferences").any { it in lower } ->
                return BattleAiActionIntent.NavigateRoute("settings", "CARE & SYSTEM")
            listOf("search care", "maintenance history", "oil history", "historique vidange").any { it in lower } -> {
                val kw = lower.substringAfter("care", "").ifEmpty { if ("oil" in lower || "vidange" in lower) "oil" else "" }.trim()
                return BattleAiActionIntent.SearchCareRecords(kw)
            }
        }

        Regex("""^(?:open|launch|ouvre|lancer)\s+(.+)$""", RegexOption.IGNORE_CASE)
            .find(trimmed)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { target ->
                return BattleAiActionIntent.OpenApp(target)
            }

        return null
    }

    fun generateReply(userPrompt: String, vehicleContextNote: String): OfflineReply {
        val trimmed = userPrompt.trim()
        val lower = trimmed.lowercase()
        val actionIntent = detectActionIntent(trimmed)

        val matchedDtc = dtcRegex.find(trimmed)?.groupValues?.getOrNull(1)?.uppercase()
        if (matchedDtc != null) {
            val detail = dtcTable[matchedDtc]
            val body = if (detail != null) {
                "$detail\n\nSafety note: Verify live freeze-frame data via BATTLE SCAN (ELM327) before clearing any code."
            } else {
                "DTC $matchedDtc detected in your query (offline fallback table). Generic OBD-II codes require live freeze-frame inspection via BATTLE SCAN once connected to an ELM327 adapter."
            }
            return OfflineReply(
                text = "[Offline DTC Reference]\n$body",
                engineId = "offline_dtc_reference_table",
                actionIntent = actionIntent
            )
        }

        if (actionIntent != null) {
            val desc = when (actionIntent) {
                is BattleAiActionIntent.OpenApp -> "Executing offline command: opening '${actionIntent.appQuery}'."
                is BattleAiActionIntent.SwitchProfile -> "Switching active cockpit profile to ${actionIntent.profileId}."
                is BattleAiActionIntent.NavigateRoute -> "Opening ${actionIntent.label} workspace."
                is BattleAiActionIntent.StartNavigation -> "Launching navigation route to '${actionIntent.destination}'."
                is BattleAiActionIntent.SearchCareRecords -> "Opening BATTLE CARE maintenance history (${actionIntent.keyword.ifEmpty { "all records" }})."
            }
            return OfflineReply(
                text = desc,
                engineId = "offline_action_router",
                actionIntent = actionIntent
            )
        }

        val replyText = when {
            listOf("oil", "huile", "vidange", "7dct", "gearbox", "boite", "service", "maintenance").any { it in lower } ->
                "2026 Geely Coolray Battle (1.5TD + 7DCT) Service Guidance:\n" +
                    "• Engine oil: Full-synthetic 0W-20 or 5W-30 meeting API SP / ILSAC GF-6A (every 7,500–10,000 km in hot/dusty Algeria conditions).\n" +
                    "• 7DCT wet dual-clutch: Avoid creeping on steep hills using the throttle; hold firmly on brake in traffic and service DCT fluid at ~60,000 km.\n" +
                    "• Log exact odometer, oil brand, and DZD receipts inside Care & System."

            listOf("tire", "pneu", "pressure", "pression", "bar", "psi").any { it in lower } ->
                "Coolray Battle Cold Tire Pressure Reference:\n" +
                    "• Standard load: ~2.3–2.4 bar (33–35 PSI) front & rear when tires are cold.\n" +
                    "• Highway / full load: follow the driver B-pillar placard.\n" +
                    "• Note: Live TPMS values are shown ONLY if an OEM/TPMS interface is verified — never estimated."

            listOf("highway", "autoroute", "trip", "oran", "algiers", "setif", "checklist", "pre-drive").any { it in lower } ->
                "Pre-Drive Highway Checklist:\n" +
                    "1. Check cold tire pressures & visually inspect sidewalls.\n" +
                    "2. Confirm coolant level, wiper fluid, and clean front/rear LED lenses.\n" +
                    "3. Verify fuel range before long stretches on the East-West Highway.\n" +
                    "4. Note: Current status — $vehicleContextNote"

            listOf("obd", "scan", "elm327", "bluetooth", "fault", "code", "dtc").any { it in lower } ->
                "BATTLE SCAN (ELM327 OBD-II) Guide:\n" +
                    "• Pair a Bluetooth ELM327 adapter in Android Settings first, grant Bluetooth permission in Scan, then connect in BATTLE SCAN.\n" +
                    "• Generic ELM327 supports SAE J1979 powertrain PIDs & Mode 03 DTCs, while OEM windows/sunroof/ADAS remain marked UNSUPPORTED unless an OEM gateway is present."

            else ->
                "Offline Command Engine active.\n" +
                    "Current cockpit state: $vehicleContextNote\n\n" +
                    "Try offline commands like: \"switch to Night profile\", \"open Waze\", \"navigate to Oran\", \"open scanner\", or ask about 1.5TD maintenance and DTC codes (e.g., P0171, P0299)."
        }

        return OfflineReply(
            text = replyText,
            engineId = "offline_local_command_engine",
            actionIntent = null
        )
    }
}
