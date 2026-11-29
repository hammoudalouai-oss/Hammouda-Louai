package com.hammoudalouai.coolraybattle.vehicle.obd

import java.util.Locale

/**
 * Pure Kotlin SAE J1979 / ELM327 AT & OBD-II protocol parser and safety validator.
 * Zero Android framework dependencies so every decoder is deterministically testable on JVM.
 */
object Elm327Protocol {

    val AT_INIT_COMMANDS: List<String> = listOf(
        "ATZ",   // Reset adapter
        "ATE0",  // Echo off
        "ATL0",  // Linefeeds off
        "ATS0",  // Spaces off (normalized)
        "ATH0",  // Headers off for single-frame Mode 01/03 parsing
        "ATSP0"  // Auto-detect vehicle CAN protocol (ISO 15765-4)
    )

    data class ParsedObdLiveSnapshot(
        val speedKmh: Float? = null,
        val engineRpm: Int? = null,
        val coolantTempC: Int? = null,
        val boostKpa: Float? = null,
        val fuelLevelPercent: Int? = null,
        val batteryVolts: Float? = null
    )

    data class ClearDtcGuardResult(
        val allowed: Boolean,
        val reason: String
    )

    /**
     * Normalizes raw ELM327 output (removes CR/LF, prompt '>', whitespace, uppercase hex).
     */
    fun normalizeResponse(raw: String): String {
        return raw
            .replace(">", "")
            .replace("\r", " ")
            .replace("\n", " ")
            .trim()
            .uppercase()
    }

    fun hasObdErrorOrNoData(raw: String): Boolean {
        val norm = normalizeResponse(raw)
        return norm.isEmpty() ||
            "NO DATA" in norm ||
            "UNABLE TO CONNECT" in norm ||
            "BUS INIT" in norm && "ERROR" in norm ||
            "CAN ERROR" in norm ||
            norm == "?" ||
            norm == "STOPPED"
    }

    /**
     * Extracts clean hex bytes after a matching response prefix (e.g. "410C" for Mode 01 PID 0C).
     */
    fun extractPayloadBytesAfterHeader(raw: String, expectedHeaderHex: String): List<Int>? {
        if (hasObdErrorOrNoData(raw)) return null
        val compact = normalizeResponse(raw).replace(" ", "")
        val idx = compact.indexOf(expectedHeaderHex.uppercase())
        if (idx < 0) return null
        val hexPart = compact.substring(idx + expectedHeaderHex.length)
        if (hexPart.length < 2) return null
        val out = mutableListOf<Int>()
        var i = 0
        while (i + 1 < hexPart.length) {
            val byteVal = hexPart.substring(i, i + 2).toIntOrNull(16) ?: break
            out.add(byteVal)
            i += 2
        }
        return out
    }

    /**
     * Decodes Mode 01 Supported PID bitmask ("41 00 AA BB CC DD" or "41 20 AA BB CC DD").
     * Returns set of supported PID hex strings (e.g. "0C", "0D", "05").
     */
    fun decodeSupportedPids(raw: String, rangeBasePid: Int = 0x00): Set<String> {
        val header = String.format(Locale.US, "41%02X", rangeBasePid and 0xFF)
        val bytes = extractPayloadBytesAfterHeader(raw, header) ?: return emptySet()
        if (bytes.size < 4) return emptySet()
        val supported = linkedSetOf<String>()
        for (byteIndex in 0 until 4) {
            val b = bytes[byteIndex]
            for (bit in 0 until 8) {
                if ((b and (1 shl (7 - bit))) != 0) {
                    val pidNum = rangeBasePid + (byteIndex * 8) + bit + 1
                    supported.add(String.format(Locale.US, "%02X", pidNum))
                }
            }
        }
        return supported
    }

    /** Mode 01 PID 0C — Engine RPM: ((A * 256) + B) / 4 */
    fun decodeRpm(raw: String): Int? {
        val bytes = extractPayloadBytesAfterHeader(raw, "410C") ?: return null
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    /** Mode 01 PID 0D — Vehicle Speed: A (km/h) */
    fun decodeSpeedKmh(raw: String): Float? {
        val bytes = extractPayloadBytesAfterHeader(raw, "410D") ?: return null
        if (bytes.isEmpty()) return null
        return bytes[0].toFloat()
    }

    /** Mode 01 PID 05 — Engine Coolant Temperature: A - 40 (°C) */
    fun decodeCoolantTempC(raw: String): Int? {
        val bytes = extractPayloadBytesAfterHeader(raw, "4105") ?: return null
        if (bytes.isEmpty()) return null
        return bytes[0] - 40
    }

    /** Mode 01 PID 0B — Intake Manifold Absolute Pressure: A (kPa) */
    fun decodeMapPressureKpa(raw: String): Float? {
        val bytes = extractPayloadBytesAfterHeader(raw, "410B") ?: return null
        if (bytes.isEmpty()) return null
        return bytes[0].toFloat()
    }

    /** Mode 01 PID 2F — Fuel Tank Level Input: (100 / 255) * A */
    fun decodeFuelLevelPercent(raw: String): Int? {
        val bytes = extractPayloadBytesAfterHeader(raw, "412F") ?: return null
        if (bytes.isEmpty()) return null
        return ((bytes[0] * 100f) / 255f).toInt().coerceIn(0, 100)
    }

    /** ELM327 ATRV — Adapter Supply / 12V Battery Voltage (e.g. "14.2V" -> 14.2f) */
    fun decodeBatteryVolts(raw: String): Float? {
        if (hasObdErrorOrNoData(raw)) return null
        val match = Regex("""(\d{1,2}\.\d{1,2})\s*V?""").find(normalizeResponse(raw)) ?: return null
        return match.groupValues[1].toFloatOrNull()
    }

    /**
     * Decodes SAE J1979 Mode 03 Stored Diagnostic Trouble Codes (e.g., "43 01 71 03 00").
     */
    fun decodeStoredDtcs(raw: String): List<String> = decodeDtcsWithHeader(raw, "43")

    /**
     * Decodes SAE J1979 Mode 07 Pending Diagnostic Trouble Codes (e.g., "47 02 99").
     */
    fun decodePendingDtcs(raw: String): List<String> = decodeDtcsWithHeader(raw, "47")

    private fun decodeDtcsWithHeader(raw: String, headerHex: String): List<String> {
        if (hasObdErrorOrNoData(raw)) return emptyList()
        val compact = normalizeResponse(raw).replace(" ", "")
        val idx = compact.indexOf(headerHex)
        if (idx < 0) return emptyList()
        val hexPart = compact.substring(idx + headerHex.length)
        val dtcs = linkedSetOf<String>()
        var i = 0
        while (i + 3 < hexPart.length) {
            val high = hexPart.substring(i, i + 2).toIntOrNull(16) ?: break
            val low = hexPart.substring(i + 2, i + 4).toIntOrNull(16) ?: break
            i += 4
            if (high == 0 && low == 0) continue // zero padding
            val systemChar = when ((high shr 6) and 0x03) {
                0 -> 'P'
                1 -> 'C'
                2 -> 'B'
                else -> 'U'
            }
            val secondDigit = (high shr 4) and 0x03
            val thirdDigit = high and 0x0F
            val fourthFifth = String.format(Locale.US, "%02X", low)
            dtcs.add("$systemChar$secondDigit${String.format(Locale.US, "%X", thirdDigit)}$fourthFifth")
        }
        return dtcs.toList()
    }

    /**
     * Decodes Mode 09 PID 02 VIN response ASCII bytes (handles stripped spaces / multi-line frames).
     */
    fun decodeVin(raw: String): String? {
        if (hasObdErrorOrNoData(raw)) return null
        val compact = normalizeResponse(raw).replace(" ", "")
        val marker = compact.indexOf("4902")
        if (marker < 0) return null
        var cursor = marker + 4
        // Optional frame count byte 01 before VIN ASCII payload
        if (cursor + 2 <= compact.length && compact.substring(cursor, cursor + 2) == "01") {
            cursor += 2
        }
        val sb = StringBuilder()
        while (cursor + 1 < compact.length && sb.length < 17) {
            val byteVal = compact.substring(cursor, cursor + 2).toIntOrNull(16)
            cursor += 2
            if (byteVal != null && byteVal in 0x30..0x5A) {
                sb.append(byteVal.toChar())
            }
        }
        val vin = sb.toString()
        return vin.takeIf { it.length == 17 }
    }

    /**
     * Mandatory two-step safety guard before issuing OBD-II Mode 04 (Clear DTCs).
     */
    fun validateClearDtcsRequest(
        adapterConnected: Boolean,
        speedKmh: Float?,
        firstConfirmationArmed: Boolean,
        secondConfirmationPressed: Boolean
    ): ClearDtcGuardResult {
        if (!adapterConnected) {
            return ClearDtcGuardResult(false, "Cannot clear DTCs: no verified ELM327 adapter connected.")
        }
        if ((speedKmh ?: 0f) > 2f) {
            return ClearDtcGuardResult(false, "Safety lock: bring the vehicle to a complete stop (0 km/h) before clearing DTCs.")
        }
        if (!firstConfirmationArmed || !secondConfirmationPressed) {
            return ClearDtcGuardResult(false, "Two-step confirmation required before transmitting Mode 04.")
        }
        return ClearDtcGuardResult(true, "Mode 04 command cleared safely.")
    }
}
