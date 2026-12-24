package com.example.util

import kotlin.math.roundToLong

object MrpPriceExtractor {

    data class ExtractedMrp(
        val amount: Double,
        val hasExplicitDecimal: Boolean,
        val fromMrpLabel: Boolean,
        val verifiedByUnitPrice: Boolean = false
    ) {
        /**
         * Returns true only when the extracted MRP is safe to auto-save without prompting.
         * Un-dotted integers >= 500 (e.g. "1000" from a dropped dot on "10.00") require confirmation
         * unless verified by unit sale price and pack weight.
         */
        val isSafeForAutoSave: Boolean
            get() = fromMrpLabel && (hasExplicitDecimal || verifiedByUnitPrice || amount < 500.0)
    }

    private data class UnitSalePrice(
        val ratePerBaseUnit: Double,
        val baseUnit: String
    )

    private data class ParsedCandidate(
        val amount: Double,
        val hasExplicitDecimal: Boolean
    )

    private val perUnitRegex = Regex(
        pattern = """(?i)(per\s*(g|gm|gms|gram|grams|kg|ml|l|ltr|litre|litres|unit|pc|pcs|pack)|/\s*(g|gm|kg|ml|l|pc|pcs)\b)"""
    )

    private val unitSalePriceRegex = Regex(
        pattern = """(?i)(?:unit\s*sale\s*price|usp|sale\s*price|₹|rs\.?|inr)\s*[:=\-]?\s*(?:₹|rs\.?|inr)?\s*(\d{1,4}(?:[.,]\d{1,3})?)\s*(?:per|/)\s*(g|gm|gms|gram|grams|kg|ml|l|ltr|litre|litres|unit|pc|pcs)\b"""
    )

    private val servingSizeRegex = Regex(
        pattern = """(?i)serving\s*size"""
    )

    private val netQtyLabelRegex = Regex(
        pattern = """(?i)(?:net\s*(?:wt\.?|weight|qty\.?|quantity|vol\.?|volume|content[s]?))\s*[:=\-]?\s*(\d{1,5}(?:[.,]\d{1,3})?)\s*(g|gm|gms|gram|grams|kg|ml|l|ltr|litre|litres|pc|pcs)\b"""
    )

    private val simpleQtyRegex = Regex(
        pattern = """(?i)\b(\d{1,5}(?:[.,]\d{1,3})?)\s*(g|gm|gms|gram|grams|kg|ml|l|ltr|litre|litres|pc|pcs)\b"""
    )

    // Matches optional colon/separator both BEFORE and AFTER currency symbol (e.g., "MRP : ₹ 10.00", "M.R.P. Rs. 55.00")
    private val amountPattern =
        """(\d{1,2},\d{3}(?:[.,][\dOo]{1,2})?|\d{1,5}(?:[.,]\s*[\dOo]{1,2}|\s+[\dOo]{2})?)"""

    private val mrpLineRegex = Regex(
        pattern = """(?i)(?:m\s*\.?\s*r\s*\.?\s*p\s*\.?)\s*[:=\-]?\s*(?:\(?\s*incl\.?\s*(?:of\s*)?(?:all\s*)?taxes\s*\)?)?\s*[:=\-]?\s*(?:rs\.?|inr|₹|r\$)?\s*[:=\-]?\s*$amountPattern\s*(?:/-)?"""
    )

    private val mrpLabelOnlyRegex = Regex(
        pattern = """(?i)\bm\s*\.?\s*r\s*\.?\s*p\s*\.?\b"""
    )

    private val currencyRegex = Regex(
        pattern = """(?i)(?:₹|rs\.?|inr)\s*[:=\-]?\s*$amountPattern\s*(?:/-)?"""
    )

    private val standaloneSlashAmountRegex = Regex(
        pattern = """\b$amountPattern\s*/-"""
    )

    private val inclTaxesOnlyRegex = Regex(
        pattern = """(?i)^\(?\s*incl\.?\s*(?:of\s*)?(?:all\s*)?taxes\s*\)?\.?$"""
    )

    /**
     * Convenience wrapper returning the extracted MRP price value, or null when none is found.
     */
    fun extractMrpFromText(rawText: String, productUnitHint: String? = null): Double? {
        return extractMrpResult(rawText, productUnitHint)?.amount
    }

    /**
     * Extracts the most likely Indian printed MRP from OCR text captured from a product packet.
     * - Handles colons/separators both before and after "₹" / "Rs." (e.g. "MRP : ₹ 10.00").
     * - Repairs common glossy-packet OCR typos ("10 00" -> "10.00", "10.0O" -> "10.00").
     * - Cross-checks un-dotted integers like "1000" against "UNIT SALE PRICE ₹ 0.33 per g" and pack weight.
     */
    fun extractMrpResult(rawText: String, productUnitHint: String? = null): ExtractedMrp? {
        if (rawText.isBlank()) return null

        val lines = rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val unitSalePrice = extractUnitSalePrice(lines)
        val netQtyBase = extractQuantityBaseUnit(productUnitHint, lines, unitSalePrice?.baseUnit)

        // Pass 1: Explicit "MRP ..." on the same line
        for (line in lines) {
            if (perUnitRegex.containsMatchIn(line)) continue
            val match = mrpLineRegex.find(line) ?: continue
            val candidate = parseCandidate(match.groupValues[1]) ?: continue
            return reconcileWithUnitPrice(
                candidate = candidate,
                fromMrpLabel = true,
                unitSalePrice = unitSalePrice,
                netQtyBase = netQtyBase
            ) ?: continue
        }

        // Pass 2: "MRP" label on one line, price on the next 1-2 non-filler lines
        for (i in lines.indices) {
            if (!mrpLabelOnlyRegex.containsMatchIn(lines[i])) continue
            var checked = 0
            for (j in (i + 1) until lines.size) {
                if (checked >= 2) break
                val nextLine = lines[j]
                if (inclTaxesOnlyRegex.matches(nextLine)) continue
                checked++
                if (perUnitRegex.containsMatchIn(nextLine)) continue
                val rawAmount = currencyRegex.find(nextLine)?.groupValues?.get(1)
                    ?: standaloneSlashAmountRegex.find(nextLine)?.groupValues?.get(1)
                val candidate = parseCandidate(rawAmount) ?: continue
                return reconcileWithUnitPrice(
                    candidate = candidate,
                    fromMrpLabel = true,
                    unitSalePrice = unitSalePrice,
                    netQtyBase = netQtyBase
                ) ?: continue
            }
        }

        // Pass 3: Standalone ₹ / Rs. / INR amounts (ignoring unit-price lines)
        for (line in lines) {
            if (perUnitRegex.containsMatchIn(line)) continue
            val match = currencyRegex.find(line) ?: continue
            val candidate = parseCandidate(match.groupValues[1]) ?: continue
            return reconcileWithUnitPrice(
                candidate = candidate,
                fromMrpLabel = false,
                unitSalePrice = unitSalePrice,
                netQtyBase = netQtyBase
            ) ?: continue
        }

        return null
    }

    private fun reconcileWithUnitPrice(
        candidate: ParsedCandidate,
        fromMrpLabel: Boolean,
        unitSalePrice: UnitSalePrice?,
        netQtyBase: Pair<Double, String>?
    ): ExtractedMrp? {
        var amount = candidate.amount
        var verifiedByUnitPrice = false

        // Cross-check against "UNIT SALE PRICE ₹ X per g/ml" when OCR may have dropped the decimal point
        if (unitSalePrice != null && netQtyBase != null && unitSalePrice.baseUnit == netQtyBase.second) {
            val expected = unitSalePrice.ratePerBaseUnit * netQtyBase.first
            if (expected >= 1.0 && !candidate.hasExplicitDecimal && amount >= 100.0 && amount % 100.0 == 0.0) {
                val div100 = round2(amount / 100.0)
                if (isCloseRatio(div100, expected, low = 0.65, high = 1.45) && !isCloseRatio(amount, expected, 0.65, 1.45)) {
                    amount = div100
                    verifiedByUnitPrice = true
                }
            } else if (expected >= 1.0 && isCloseRatio(amount, expected, low = 0.70, high = 1.40)) {
                verifiedByUnitPrice = true
            }
        } else if (
            unitSalePrice != null &&
            !candidate.hasExplicitDecimal &&
            amount >= 500.0 &&
            amount % 100.0 == 0.0 &&
            unitSalePrice.baseUnit in setOf("g", "ml")
        ) {
            // Without pack weight: if raw integer implies an absurd multi-kg pack (e.g., 1000 / 0.33 = 3030g),
            // reject it rather than saving a corrupt ₹1,000 MRP.
            val impliedQty = amount / unitSalePrice.ratePerBaseUnit
            if (impliedQty > 2000.0) {
                return null
            }
        }

        if (amount < 1.0 || amount > 20000.0) return null
        return ExtractedMrp(
            amount = round2(amount),
            hasExplicitDecimal = candidate.hasExplicitDecimal,
            fromMrpLabel = fromMrpLabel,
            verifiedByUnitPrice = verifiedByUnitPrice
        )
    }

    private fun extractUnitSalePrice(lines: List<String>): UnitSalePrice? {
        for (line in lines) {
            val match = unitSalePriceRegex.find(line) ?: continue
            val rawRate = match.groupValues[1].replace(',', '.')
            val rate = rawRate.toDoubleOrNull() ?: continue
            if (rate <= 0.0) continue
            val unitToken = match.groupValues[2].lowercase()
            return when (unitToken) {
                "g", "gm", "gms", "gram", "grams" -> UnitSalePrice(rate, "g")
                "kg" -> UnitSalePrice(rate / 1000.0, "g")
                "ml" -> UnitSalePrice(rate, "ml")
                "l", "ltr", "litre", "litres" -> UnitSalePrice(rate / 1000.0, "ml")
                "unit", "pc", "pcs" -> UnitSalePrice(rate, "pc")
                else -> null
            }
        }
        return null
    }

    private fun extractQuantityBaseUnit(
        productUnitHint: String?,
        lines: List<String>,
        expectedBaseUnit: String?
    ): Pair<Double, String>? {
        if (!productUnitHint.isNullOrBlank()) {
            simpleQtyRegex.find(productUnitHint)?.let { match ->
                val converted = toBaseQuantity(match.groupValues[1], match.groupValues[2])
                if (converted != null && (expectedBaseUnit == null || converted.second == expectedBaseUnit)) {
                    return converted
                }
            }
        }
        for (line in lines) {
            if (servingSizeRegex.containsMatchIn(line) || perUnitRegex.containsMatchIn(line)) continue
            val match = netQtyLabelRegex.find(line) ?: continue
            val converted = toBaseQuantity(match.groupValues[1], match.groupValues[2])
            if (converted != null && (expectedBaseUnit == null || converted.second == expectedBaseUnit)) {
                return converted
            }
        }
        return null
    }

    private fun toBaseQuantity(rawNum: String, rawUnit: String): Pair<Double, String>? {
        val qty = rawNum.replace(',', '.').toDoubleOrNull() ?: return null
        if (qty <= 0.0) return null
        return when (rawUnit.lowercase()) {
            "g", "gm", "gms", "gram", "grams" -> qty to "g"
            "kg" -> (qty * 1000.0) to "g"
            "ml" -> qty to "ml"
            "l", "ltr", "litre", "litres" -> (qty * 1000.0) to "ml"
            "pc", "pcs" -> qty to "pc"
            else -> null
        }
    }

    private fun parseCandidate(raw: String?): ParsedCandidate? {
        if (raw.isNullOrBlank()) return null
        var cleaned = raw.trim()

        // Normalize OCR letter O/o inside decimal paise (e.g., "10.0O" -> "10.00")
        cleaned = cleaned.replace(Regex("""([.,]\s*)([\dOo]{1,2})$""")) { mr ->
            mr.groupValues[1] + mr.groupValues[2].replace('O', '0').replace('o', '0')
        }
        cleaned = cleaned.replace(Regex("""(\s+)([\dOo]{2})$""")) { mr ->
            "." + mr.groupValues[2].replace('O', '0').replace('o', '0')
        }

        // Handle explicit thousands separator like "1,000" or "1,250.50"
        val hasExplicitDecimal: Boolean
        val numericStr: String
        when {
            Regex("""^\d{1,2},\d{3}[.,]\d{1,2}$""").matches(cleaned) -> {
                hasExplicitDecimal = true
                val compact = cleaned.replace(Regex("""\s+"""), "")
                val decSepIndex = maxOf(compact.lastIndexOf('.'), compact.lastIndexOf(','))
                val intPart = compact.substring(0, decSepIndex).replace(",", "")
                val fracPart = compact.substring(decSepIndex + 1)
                numericStr = "$intPart.$fracPart"
            }
            Regex("""^\d{1,2},\d{3}$""").matches(cleaned) -> {
                hasExplicitDecimal = false
                numericStr = cleaned.replace(",", "")
            }
            Regex("""^\d{1,5}[.,]\s*\d{1,2}$""").matches(cleaned) -> {
                hasExplicitDecimal = true
                numericStr = cleaned.replace(Regex("""\s+"""), "").replace(',', '.')
            }
            else -> {
                hasExplicitDecimal = cleaned.contains('.')
                numericStr = cleaned.replace(Regex("""\s+"""), "").replace(',', '.')
            }
        }

        val value = numericStr.toDoubleOrNull() ?: return null
        if (value < 1.0 || value > 20000.0) return null
        return ParsedCandidate(amount = round2(value), hasExplicitDecimal = hasExplicitDecimal)
    }

    private fun isCloseRatio(actual: Double, expected: Double, low: Double, high: Double): Boolean {
        if (expected <= 0.0) return false
        val ratio = actual / expected
        return ratio in low..high
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}
