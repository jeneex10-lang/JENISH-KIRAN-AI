package com.example.util

import kotlin.math.roundToLong

object MrpPriceExtractor {

    private val perUnitRegex = Regex(
        pattern = """(?i)(per\s*(g|gm|gram|kg|ml|l|ltr|litre|unit|pc|pcs|pack)|/\s*(g|gm|kg|ml|l|pc|pcs))"""
    )

    private val mrpLineRegex = Regex(
        pattern = """(?i)(?:m\s*\.?\s*r\s*\.?\s*p\s*\.?)\s*(?:rs\.?|inr|₹|r\$)?\s*[:=\-]?\s*(\d{1,5}(?:[.,]\d{1,2})?)\s*(?:/-)?"""
    )

    private val currencyRegex = Regex(
        pattern = """(?i)(?:₹|rs\.?|inr)\s*[:=\-]?\s*(\d{1,5}(?:[.,]\d{1,2})?)\s*(?:/-)?"""
    )

    private val standaloneAmountRegex = Regex(
        pattern = """\b(\d{1,5}(?:\.\d{1,2})?)\s*/-"""
    )

    /**
     * Extracts the most likely Indian printed MRP from OCR text captured from a product packet.
     * Prefers lines explicitly marked with "MRP" / "M.R.P.", ignores per-gram/unit-rate lines,
     * and filters out implausible numbers (like 0, years, phone numbers, or barcodes).
     */
    fun extractMrpFromText(rawText: String): Double? {
        if (rawText.isBlank()) return null

        val lines = rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        // Pass 1: Look for explicit "MRP ..." patterns on the same line
        for (line in lines) {
            if (perUnitRegex.containsMatchIn(line)) continue
            val match = mrpLineRegex.find(line) ?: continue
            val amount = parsePlausibleAmount(match.groupValues[1])
            if (amount != null) return amount
        }

        // Pass 2: Handle "MRP" label on one line and the price on the immediately following line
        for (i in 0 until lines.lastIndex) {
            val line = lines[i]
            if (line.contains("mrp", ignoreCase = true) ||
                Regex("""(?i)m\s*\.\s*r\s*\.\s*p""").containsMatchIn(line)
            ) {
                val nextLine = lines[i + 1]
                if (!perUnitRegex.containsMatchIn(nextLine)) {
                    val currencyMatch = currencyRegex.find(nextLine)
                    val slashMatch = standaloneAmountRegex.find(nextLine)
                    val amount = parsePlausibleAmount(
                        currencyMatch?.groupValues?.get(1)
                            ?: slashMatch?.groupValues?.get(1)
                    )
                    if (amount != null) return amount
                }
            }
        }

        // Pass 3: Look for standalone ₹ / Rs. / INR amounts (ignoring unit-price lines)
        for (line in lines) {
            if (perUnitRegex.containsMatchIn(line)) continue
            val match = currencyRegex.find(line) ?: continue
            val amount = parsePlausibleAmount(match.groupValues[1])
            if (amount != null) return amount
        }

        return null
    }

    private fun parsePlausibleAmount(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val normalized = raw.replace(',', '.')
        val value = normalized.toDoubleOrNull() ?: return null
        if (value < 1.0 || value > 20000.0) return null
        return (value * 100.0).roundToLong() / 100.0
    }
}
