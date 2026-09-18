package com.example.data.integration

import com.example.data.ingestion.SignalIngestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bank SMS parser coverage against real Indian bank/bank-alert formats.
 * These run on a plain JVM — no Android runtime involved.
 */
class BankSmsParserRealFormatsTest {

    private fun parse(body: String) = SignalIngestionEngine.parseBankSms(body)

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
}
