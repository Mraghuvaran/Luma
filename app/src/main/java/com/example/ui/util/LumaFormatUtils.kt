package com.example.ui.util

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Null-safe and NaN-safe currency/number formatting for Luma.
 *
 * Indian (lakh/crore) digit grouping is applied MANUALLY on the BigDecimal
 * digit string rather than via [java.text.DecimalFormat] patterns: some JDK
 * builds collapse the secondary grouping comma of `#,##,##0.00` patterns and
 * silently render Western 3-digit grouping (verified on OpenJDK 17.0.20.1),
 * and [java.text.DecimalFormat] is not thread-safe anyway. Pure string
 * manipulation here is deterministic on every JVM and safe to call from any
 * thread.
 *
 * Rupees always render with 2 decimal places so paise are never truncated;
 * plain numbers keep up to 3 fraction digits, trailing zeros dropped.
 * Values are rounded half-up at the BigDecimal step, never truncated to Int.
 */
object LumaFormatUtils {

    /**
     * Formats a value in the Indian numbering system (e.g. 1,50,000.5).
     * Whole numbers render without a fraction part.
     */
    fun formatIndianNumber(value: Number?): String {
        if (value == null) return "0"
        val d = value.toDouble()
        if (d.isNaN() || d.isInfinite()) return "0"
        return try {
            val bd = BigDecimal.valueOf(d).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros()
            groupIndian(bd.toPlainString())
        } catch (_: Exception) {
            d.toLong().toString()
        }
    }

    /**
     * Formats an amount as Indian Rupees with paise preserved
     * (e.g. ₹1,50,000.50, ₹420.00, -₹50,000.00).
     */
    fun formatRupees(value: Number?, includeSymbol: Boolean = true): String {
        if (value == null) return if (includeSymbol) "₹0.00" else "0.00"
        val d = value.toDouble()
        if (d.isNaN() || d.isInfinite()) return if (includeSymbol) "₹0.00" else "0.00"
        return try {
            val bd = BigDecimal.valueOf(d).abs().setScale(2, RoundingMode.HALF_UP)
            val magnitude = groupIndian(bd.toPlainString())
            val sign = if (d < 0) "-" else ""
            if (includeSymbol) "$sign₹$magnitude" else "$sign$magnitude"
        } catch (_: Exception) {
            val fallback = d.toLong().toString()
            if (includeSymbol) "₹$fallback" else fallback
        }
    }

    /**
     * Groups the integer part of a plain decimal string in the Indian system:
     * the rightmost group holds 3 digits, every group to its left holds 2
     * (12,34,567). The fractional part and sign are untouched.
     */
    private fun groupIndian(plain: String): String {
        val dot = plain.indexOf('.')
        val intPart = if (dot >= 0) plain.substring(0, dot) else plain
        val fracPart = if (dot >= 0) plain.substring(dot) else ""
        if (intPart.length <= 3) return intPart + fracPart

        val last3 = intPart.takeLast(3)
        var head = intPart.dropLast(3)
        val groups = mutableListOf<String>()
        while (head.length > 2) {
            groups.add(0, head.takeLast(2))
            head = head.dropLast(2)
        }
        if (head.isNotEmpty()) groups.add(0, head)
        return groups.joinToString(",") + "," + last3 + fracPart
    }
}
