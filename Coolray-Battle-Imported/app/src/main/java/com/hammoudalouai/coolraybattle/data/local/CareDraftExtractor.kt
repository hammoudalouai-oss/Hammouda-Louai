package com.hammoudalouai.coolraybattle.data.local

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * Structured ownership event draft produced from Algerian Darija / French / English text
 * or an optional receipt OCR response. Any missing field remains null so the owner reviews
 * and confirms before saving — never fabricated.
 */
data class CareEventDraft(
    val category: String,
    val title: String,
    val odometerKm: Int? = null,
    val brand: String? = null,
    val specification: String? = null,
    val costDzd: Int? = null,
    val notes: String = "",
    val inputOrigin: String = "DARIJA_FR_EN_DRAFT",
    val missingFieldsNote: String = ""
)

data class MaintenanceIntelligenceSummary(
    val washCount: Int,
    val averageWashIntervalDays: Int?,
    val oilChangeCount: Int,
    val lastOilKm: Int?,
    val recommendedNextOilKm: Int?,
    val lastOilBrandSpec: String?,
    val warrantyAndInspectionCount: Int,
    val totalVerifiedEvents: Int
)

/**
 * Local-first multilingual extractor for BATTLE CARE (Algerian Darija, French, English)
 * and verified-only maintenance intelligence computation.
 */
object CareDraftExtractor {

    private val moshi = Moshi.Builder().build()

    private val knownBrands = listOf(
        "Castrol", "Motul", "Total", "TotalEnergies", "Shell", "Mobil", "Liqui Moly",
        "Elf", "Petronas", "Geely", "Bosch", "Mann", "Mahle", "Valeo", "Brembo",
        "Michelin", "Pirelli", "Continental", "Bridgestone", "Hankook", "Giti",
        "Varta", "Tudor", "NGK", "Denso"
    )

    fun extractFromNaturalLanguage(rawInput: String): CareEventDraft {
        val text = rawInput.trim()
        val lower = text.lowercase()

        val category = when {
            containsAny(lower, "ghselt", "laver", "lavage", "wash", "nettoyage", "detailing", "interior clean") -> "Wash"
            containsAny(lower, "huile", "vidange", "oil", "zit", "zayt") -> "Oil Change"
            containsAny(lower, "pneu", "tire", "roue", "wheel", "rotation") -> "Tires"
            containsAny(lower, "frein", "brake", "plaquette", "disque") -> "Brakes"
            containsAny(lower, "filtre", "filter", "habitacle", "cabin") -> "Filter"
            containsAny(lower, "batterie", "battery", "varta", "12v") -> "Battery"
            containsAny(lower, "bougie", "spark", "suspension", "amortisseur") -> "Repair"
            containsAny(lower, "garantie", "warranty", "controle", "inspection", "scanner") -> "Inspection"
            else -> "General"
        }

        val kmMatch = Regex("""(\d{3,7})\s*(km|kilom|kms?)\b""", RegexOption.IGNORE_CASE).find(text)
        val odometerKm = kmMatch?.groupValues?.getOrNull(1)?.toIntOrNull()

        val dzdMatch = Regex("""(\d[\d\s,.]{1,9})\s*(da|dzd|dinars?)\b""", RegexOption.IGNORE_CASE).find(text)
        val costDzd = dzdMatch?.groupValues?.getOrNull(1)
            ?.replace(" ", "")
            ?.replace(",", "")
            ?.replace(".", "")
            ?.toIntOrNull()

        val specMatch = Regex("""\b(\d{1,2}w[-]?\d{2}|\d{3}/\d{2}\s*r\d{2}|euro\s*v?i?)\b""", RegexOption.IGNORE_CASE).find(text)
        val specification = specMatch?.groupValues?.getOrNull(1)?.uppercase()?.replace(" ", "")

        val brand = knownBrands.firstOrNull { candidate ->
            Regex("""\b${Regex.escape(candidate)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)
        }

        val title = when (category) {
            "Wash" -> if (containsAny(lower, "interieur", "interior", "salon")) "Interior & Exterior Clean" else "Car Wash"
            "Oil Change" -> buildString {
                append("Engine Oil Change")
                if (containsAny(lower, "filtre", "filter")) append(" + Filter")
            }
            "Tires" -> if (containsAny(lower, "rotation", "permutation")) "Tire Rotation" else "Tire Service"
            "Brakes" -> "Brake Service"
            "Filter" -> if (containsAny(lower, "habitacle", "cabin")) "Cabin Filter Replacement" else "Filter Replacement"
            "Battery" -> "12V Battery Replacement"
            "Inspection" -> "Inspection / Warranty Check"
            else -> text.take(48).ifEmpty { "Maintenance Event" }
        }

        val missing = buildList {
            if (odometerKm == null) add("odometer km")
            if (costDzd == null) add("DZD cost")
            if (brand == null && category in setOf("Oil Change", "Tires", "Battery")) add("brand")
        }
        val missingNote = if (missing.isEmpty()) {
            "All key fields extracted from note. Verify before saving."
        } else {
            "Not specified in note (${missing.joinToString(", ")}) — left blank so nothing is invented."
        }

        return CareEventDraft(
            category = category,
            title = title,
            odometerKm = odometerKm,
            brand = brand,
            specification = specification,
            costDzd = costDzd,
            notes = text,
            inputOrigin = "DARIJA_FR_EN_DRAFT",
            missingFieldsNote = missingNote
        )
    }

    fun parseJsonOcrDraft(rawJson: String, fallbackNotes: String): CareEventDraft? {
        return runCatching {
            val cleaned = rawJson.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val map = moshi.adapter<Map<String, Any>>(
                Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            ).fromJson(cleaned) ?: return null
            val category = (map["category"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "General"
            val title = (map["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "Receipt Draft"
            val km = (map["odometerKm"] as? Number)?.toInt()
            val cost = (map["costDzd"] as? Number)?.toInt()
            val brand = (map["brand"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            val spec = (map["specification"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            val notes = (map["notes"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackNotes
            CareEventDraft(
                category = category,
                title = title,
                odometerKm = km,
                brand = brand,
                specification = spec,
                costDzd = cost,
                notes = notes,
                inputOrigin = "OCR_RECEIPT_DRAFT",
                missingFieldsNote = "Extracted from receipt photo. Review & confirm all values before saving."
            )
        }.getOrNull()
    }

    fun computeMaintenanceIntelligence(records: List<VerifiedMaintenanceEntity>): MaintenanceIntelligenceSummary {
        val washes = records
            .filter { it.category.equals("Wash", ignoreCase = true) }
            .sortedBy { it.createdAtMs }
        val avgWashDays = if (washes.size >= 2) {
            val spanMs = (washes.last().createdAtMs - washes.first().createdAtMs).coerceAtLeast(0L)
            val days = (spanMs / (1000L * 60L * 60L * 24L)).toInt()
            (days / (washes.size - 1)).coerceAtLeast(1)
        } else {
            null
        }

        val oilChanges = records
            .filter {
                it.category.equals("Oil Change", ignoreCase = true) ||
                    it.title.contains("oil", ignoreCase = true) ||
                    it.title.contains("vidange", ignoreCase = true)
            }
            .sortedByDescending { it.odometerKm ?: 0 }

        val lastOil = oilChanges.firstOrNull()
        val lastOilKm = lastOil?.odometerKm
        val nextOilKm = lastOilKm?.plus(10_000)
        val lastBrandSpec = listOfNotNull(lastOil?.brand, lastOil?.specification)
            .joinToString(" ")
            .takeIf { it.isNotBlank() }

        val warrantyOrInspect = records.count {
            it.category.equals("Inspection", ignoreCase = true) ||
                it.notes.contains("warranty", ignoreCase = true) ||
                it.notes.contains("garantie", ignoreCase = true)
        }

        return MaintenanceIntelligenceSummary(
            washCount = washes.size,
            averageWashIntervalDays = avgWashDays,
            oilChangeCount = oilChanges.size,
            lastOilKm = lastOilKm,
            recommendedNextOilKm = nextOilKm,
            lastOilBrandSpec = lastBrandSpec,
            warrantyAndInspectionCount = warrantyOrInspect,
            totalVerifiedEvents = records.size
        )
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
