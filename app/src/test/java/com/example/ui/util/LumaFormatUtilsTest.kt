package com.example.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Formatting contract for Luma's money and number display helpers.
 * Covers Indian grouping, paise preservation, sign handling, and the
 * null/NaN/∞ guards that keep user-facing values honest.
 */
class LumaFormatUtilsTest {

    // =========================================================================
    // Indian grouping
    // =========================================================================

    @Test
    fun formatIndianNumber_groupsInLakhCroreSystem() {
        assertEquals("12,34,567.89", LumaFormatUtils.formatIndianNumber(1234567.89))
    }

    @Test
    fun formatIndianNumber_groupsLakh() {
        assertEquals("1,50,000", LumaFormatUtils.formatIndianNumber(150000))
    }

    @Test
    fun formatIndianNumber_smallValueUnchanged() {
        assertEquals("999", LumaFormatUtils.formatIndianNumber(999))
    }

    // =========================================================================
    // formatRupees: 2dp + symbol
    // =========================================================================

    @Test
    fun formatRupees_wholeNumberAlwaysShowsTwoDecimals() {
        assertEquals("₹420.00", LumaFormatUtils.formatRupees(420.0))
    }

    @Test
    fun formatRupees_preservesPaise() {
        assertEquals("₹1,234.99", LumaFormatUtils.formatRupees(1234.99))
    }

    @Test
    fun formatRupees_negativeKeepsSignOutsideSymbol() {
        assertEquals("-₹50,000.00", LumaFormatUtils.formatRupees(-50000))
    }

    @Test
    fun formatRupees_nullRendersZero() {
        assertEquals("₹0.00", LumaFormatUtils.formatRupees(null))
    }

    @Test
    fun formatRupees_nanRendersZero() {
        assertEquals("₹0.00", LumaFormatUtils.formatRupees(Double.NaN))
    }

    @Test
    fun formatRupees_infinityRendersZero() {
        assertEquals("₹0.00", LumaFormatUtils.formatRupees(Double.POSITIVE_INFINITY))
        assertEquals("₹0.00", LumaFormatUtils.formatRupees(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun formatRupees_includeSymbolFalseOmitsSymbol() {
        assertEquals("1,50,000.00", LumaFormatUtils.formatRupees(150000.0, includeSymbol = false))
        // The sign is part of the value, not the symbol — a negative amount
        // must never render as a positive one, symbol or no symbol.
        assertEquals("-50,000.00", LumaFormatUtils.formatRupees(-50000.0, includeSymbol = false))
    }

    @Test
    fun formatRupees_largeValueDoesNotOverflowInt() {
        // 3_000_000_000 exceeds Int range; must not truncate or wrap.
        assertEquals("₹3,00,00,00,000.00", LumaFormatUtils.formatRupees(3000000000.0))
    }

    @Test
    fun formatRupees_zeroRendersRupeeZero() {
        assertEquals("₹0.00", LumaFormatUtils.formatRupees(0.0))
    }

    @Test
    fun formatRupees_integerInputViaIntDoesNotOverflowDisplay() {
        assertEquals("₹0.00", LumaFormatUtils.formatRupees(0))
    }
}
