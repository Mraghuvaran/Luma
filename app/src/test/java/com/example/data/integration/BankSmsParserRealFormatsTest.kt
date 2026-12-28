package com.example.data.integration

import com.example.data.ingestion.SignalIngestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * Bank SMS parser coverage against real Indian bank/bank-alert formats.
 * These run on a plain JVM — no Android runtime involved.
 */
class BankSmsParserRealFormatsTest {

    private fun parse(body: String, fallbackTimestamp: Long = System.currentTimeMillis()) =
        SignalIngestionEngine.parseBankSms(body, fallbackTimestamp)

    @Test
    fun `HDFC UPI debit parses as a food expense`() {
        val result = parse(
            "Rs.450.00 debited from A/c XX1234 on 18-09-26 to VPA swiggy@axl. UPI Ref No 429381."
        )
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(450.0, item.amount, 0.01)
        assertFalse(item.isIncome)
        assertEquals("Food", item.category)
    }

    @Test
    fun `SBI debit parses amount and food category`() {
        val result = parse(
            "INR 1,200 debited from A/c XXXX5678 on 18/09/26 to VPA zomato@axisbank. Ref No 987654."
        )
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(1200.0, item.amount, 0.01)
        assertFalse(item.isIncome)
        assertEquals("Food", item.category)
    }

    @Test
    fun `ICICI credit card spend parses as shopping`() {
        val result = parse(
            "ICICI Bank Credit Card XX9012 debited with Rs 3,499.00 on 18-Sep-26 at Amazon India. Avl Limit Rs 30,000."
        )
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(3499.0, item.amount, 0.01)
        assertFalse(item.isIncome)
        assertEquals("Shopping", item.category)
    }

    @Test
    fun `Axis debit to Spotify parses as entertainment`() {
        val result = parse(
            "Axis Bank: Rs.799.00 debited from A/c XX7788 on 18-09-26 to Spotify. UPI Ref 554433."
        )
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(799.0, item.amount, 0.01)
        assertFalse(item.isIncome)
        assertEquals("Entertainment", item.category)
    }

    @Test
    fun `Kotak card spend at Flipkart parses as shopping`() {
        val result = parse(
            "Kotak Bank: INR 2,499.00 debited from A/c XX3322 on 18-09-26 to Flipkart Internet. Ref 771122."
        )
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(2499.0, item.amount, 0.01)
        assertFalse(item.isIncome)
        assertEquals("Shopping", item.category)
    }

    @Test
    fun `NEFT salary credit parses as income`() {
        val result = parse(
            "NEFT: INR 95,000.00 credited to A/c XX4019 on 01-Sep-26 from Acme Corp. Ref N123456."
        )
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(95_000.0, item.amount, 0.01)
        assertTrue(item.isIncome)
        assertEquals("Income", item.category)
    }

    @Test
    fun `OTP message is rejected as a transaction`() {
        val result = parse("123456 is your OTP for HDFC Bank. Valid for 10 mins. Do not share.")
        assertFalse(result.success)
    }

    @Test
    fun `promotional message is rejected as a transaction`() {
        val result = parse("Get 50% off on Amazon. Use code SAVE50 by tonight.")
        assertFalse(result.success)
    }

    // =========================================================================
    // A. LAKH-GROUPED AMOUNTS (regression: Western-only grouping truncated these)
    // =========================================================================

    @Test
    fun `lakh grouped debit parses at full value`() {
        val result = parse("Rs 1,00,000 debited from A/c XX1234")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(100_000.0, item.amount, 0.0)
        assertFalse(item.isIncome)
    }

    @Test
    fun `lakh grouped transfer parses at full value`() {
        val result = parse("INR 2,50,000.00 transferred")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(250_000.0, item.amount, 0.0)
        assertFalse(item.isIncome)
    }

    @Test
    fun `NEFT lakh grouped credit parses at full value as income`() {
        val result = parse("NEFT: INR 1,25,000.00 credited to A/c XX4019")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(125_000.0, item.amount, 0.0)
        assertTrue(item.isIncome)
        assertEquals("Income", item.category)
    }

    // =========================================================================
    // B. BALANCE FIGURES ARE NEVER BOOKED AS SPEND
    // =========================================================================

    @Test
    fun `balance window is skipped and the debited amount is booked`() {
        val result = parse(
            "Dear Customer, Avl Bal Rs 45,231.00. Your A/c XX1234 is debited by Rs 500.00 " +
                "on 18-09-26 to Zomato. Avl Limit Rs 30,000."
        )
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(500.0, item.amount, 0.0)
        assertFalse(item.isIncome)
        assertEquals("Food", item.category)
    }

    // =========================================================================
    // C. MARKETING IS NEVER BOOKED AS MONEY
    // =========================================================================

    @Test
    fun `cashback promo is rejected not booked as income`() {
        val result = parse("Flat Rs 500 cashback on your next Zomato order. Use code YUM500.")
        assertFalse(result.success)
    }

    @Test
    fun `EMI conversion offer is rejected not booked as spend`() {
        val result = parse("Convert your Rs 25,000 purchase into easy EMI at 0% for 3 months.")
        assertFalse(result.success)
    }

    // =========================================================================
    // D. OTP GUARD ONLY REJECTS OTP-ONLY ALERTS
    // =========================================================================

    @Test
    fun `real debit carrying an otp note still parses the transaction`() {
        val result = parse("Rs 500 debited. OTP 123456 is your OTP. Do not share.")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(500.0, item.amount, 0.0)
        assertFalse(item.isIncome)
    }

    @Test
    fun `pure otp message without an amount is rejected`() {
        val result = parse("OTP 123456 is your OTP for login")
        assertFalse(result.success)
    }

    // =========================================================================
    // E. CATEGORY SUBSTRING COLLISIONS (word-boundary + merchant-token first)
    // =========================================================================

    @Test
    fun `steam classifies as entertainment not food`() {
        val result = parse("paid rs 799 to steam via card")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(799.0, item.amount, 0.0)
        assertEquals("Entertainment", item.category)
    }

    @Test
    fun `amazon marketplace classifies as shopping not food`() {
        val result = parse("rs 499 debited to amazon marketplace")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(499.0, item.amount, 0.0)
        assertEquals("Shopping", item.category)
    }

    @Test
    fun `parental care does not match rent and stays unclassified`() {
        val result = parse("paid rs 500 to parental care")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(500.0, item.amount, 0.0)
        assertEquals("Other", item.category)
    }

    @Test
    fun `public transport classifies as travel not investment`() {
        val result = parse("rs 1500 debited to public transport")
        assertTrue(result.success)
        val item = result.item!!
        assertEquals(1500.0, item.amount, 0.0)
        assertEquals("Travel", item.category)
    }

    // =========================================================================
    // F. DATE PARSING
    // =========================================================================

    // Fixed fallback (2023-11-14T22:13:20Z) so assertions are deterministic.
    private val fixedFallback = 1_700_000_000_000L

    @Test
    fun `dash numeric date in body resolves to its exact calendar day`() {
        val result = parse(
            "Rs.450.00 debited from A/c XX1234 on 18-09-26 to VPA swiggy@axl.",
            fixedFallback
        )
        assertTrue(result.success)
        val cal = Calendar.getInstance().apply { timeInMillis = result.item!!.timestamp }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.SEPTEMBER, cal.get(Calendar.MONTH))
        assertEquals(18, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `two digit year pivots to the 1900s not the 2090s`() {
        val result = parse(
            "NEFT: INR 95,000.00 credited to A/c XX4019 on 01-Sep-99 from Acme Corp.",
            fixedFallback
        )
        assertTrue(result.success)
        val cal = Calendar.getInstance().apply { timeInMillis = result.item!!.timestamp }
        assertEquals(1999, cal.get(Calendar.YEAR))
        assertEquals(Calendar.SEPTEMBER, cal.get(Calendar.MONTH))
        assertEquals(1, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `fallback timestamp is used when the body carries no date`() {
        val result = parse("Rs 250 spent at the cafe", fixedFallback)
        assertTrue(result.success)
        assertEquals(fixedFallback, result.item!!.timestamp)
    }
}
