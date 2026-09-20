package com.example.ui.util

import java.text.NumberFormat
import java.util.Locale

/**
 * Robust, null-safe and NaN-safe formatting utilities for currency and numbers across Luma.
 * Prevents NumberFormatException, NullPointerException, or ArithmeticException.
 */
object LumaFormatUtils {
    private val indianLocale = Locale("en", "IN")

    private val numberFormatter: NumberFormat by lazy {
        try {
            NumberFormat.getNumberInstance(indianLocale)
        } catch (_: Exception) {
            NumberFormat.getNumberInstance(Locale.getDefault())
        }
    }

    /**
     * Safely formats an amount into Indian number format (e.g., 1,50,000)
     */
    fun formatIndianNumber(value: Number?): String {
        if (value == null) return "0"
        val d = value.toDouble()
        if (d.isNaN() || d.isInfinite()) return "0"
        return try {
            numberFormatter.format(d)
        } catch (_: Exception) {
            d.toLong().toString()
        }
    }

    /**
     * Safely formats an amount as Indian Rupee (e.g., ₹1,50,000)
     */
    fun formatRupees(value: Number?, includeSymbol: Boolean = true): String {
        val formatted = formatIndianNumber(value)
        return if (includeSymbol) "₹$formatted" else formatted
    }
}
