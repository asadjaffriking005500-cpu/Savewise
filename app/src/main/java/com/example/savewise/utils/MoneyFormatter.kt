package com.example.savewise.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyFormatter {
    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    private val wholeFormat = DecimalFormat("#,##0", symbols)
    private val decimalFormat = DecimalFormat("#,##0.00", symbols)

    fun formatPkr(amountPaisa: Long, showDecimalsIfNonZero: Boolean = true): String {
        val negative = amountPaisa < 0
        val absPaisa = kotlin.math.abs(amountPaisa)
        val rupees = BigDecimal.valueOf(absPaisa).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val hasFractional = absPaisa % 100L != 0L
        val numberStr = if (showDecimalsIfNonZero && hasFractional) {
            decimalFormat.format(rupees)
        } else {
            wholeFormat.format(rupees.setScale(0, RoundingMode.HALF_UP))
        }
        return if (negative) "-Rs. $numberStr" else "Rs. $numberStr"
    }

    fun formatCompactPkr(amountPaisa: Long): String {
        val absRupees = kotlin.math.abs(amountPaisa) / 100.0
        val prefix = if (amountPaisa < 0) "-Rs. " else "Rs. "
        return when {
            absRupees >= 10_000_000 -> "${prefix}${String.format(Locale.US, "%.1fCr", absRupees / 10_000_000)}"
            absRupees >= 100_000 -> "${prefix}${String.format(Locale.US, "%.1fL", absRupees / 100_000)}"
            absRupees >= 1_000 -> "${prefix}${String.format(Locale.US, "%.1fK", absRupees / 1_000)}"
            else -> formatPkr(amountPaisa, showDecimalsIfNonZero = false)
        }
    }

    fun parseRupeesToPaisa(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("Rs.", "", ignoreCase = true).trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun paisaToInputString(amountPaisa: Long): String {
        if (amountPaisa <= 0L) return ""
        return if (amountPaisa % 100L == 0L) {
            (amountPaisa / 100L).toString()
        } else {
            BigDecimal.valueOf(amountPaisa).divide(BigDecimal(100), 2, RoundingMode.HALF_UP).toPlainString()
        }
    }
}
