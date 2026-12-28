package com.example.data.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM coverage for [DeviceSmsReader] row mapping: parsing, sender
 * filtering, marker construction, and provenance without touching Android
 * cursors.
 */
class DeviceSmsReaderMappingTest {

    private val body =
        "Rs.450.00 debited from A/c XX1234 on 18-09-26 to VPA swiggy@axl. UPI Ref No 429381."
    private val address = "VM-HDFCBK"
    private val date = 1_760_000_000_000L

    private fun markerForHdfc(): String = DeviceSmsReader.markerFor(address, date)

    @Test
    fun `maps a real bank sms with marker in externalId and clean connectedSource`() {
        val scan = DeviceSmsReader.mapRows(listOf(DeviceSmsReader.SmsRow(address, body, date)))

        assertEquals(1, scan.parsedCount)
        assertEquals(1, scan.imported.size)

        val entity = scan.imported.first()
        assertEquals(450.0, entity.amount, 0.01)
        assertEquals(date, entity.timestamp)

        // The dedupe marker lives in externalId…
        assertEquals(markerForHdfc(), entity.externalId)
        assertTrue(entity.externalId!!.startsWith("sms:"))
        assertTrue(entity.externalId!!.endsWith("sms:$address:$date"))

        // …while connectedSource stays the human provenance label.
        assertEquals("Bank SMS (UPI)", entity.connectedSource)
        assertFalse(entity.connectedSource.contains("·"))
        assertFalse(entity.connectedSource.contains(address))
    }

    @Test
    fun `personal senders are never imported even with transaction wording`() {
        val scan = DeviceSmsReader.mapRows(
            listOf(
                DeviceSmsReader.SmsRow("+919876543210", "Paid Rs 500 for the cab, will settle later.", date),
                DeviceSmsReader.SmsRow("Mom", "Rs 500 debited for groceries?", date)
            )
        )
        assertEquals(0, scan.parsedCount)
        assertTrue(scan.imported.isEmpty())
    }

    @Test
    fun `sender filter accepts dlt sender ids and rejects personal senders`() {
        assertTrue(DeviceSmsReader.isTransactionSender("VM-HDFCBK"))
        assertTrue(DeviceSmsReader.isTransactionSender("AX-ICICIB"))
        assertTrue(DeviceSmsReader.isTransactionSender("sm-sbiinb")) // case-insensitive
        assertFalse(DeviceSmsReader.isTransactionSender("+919876543210"))
        assertFalse(DeviceSmsReader.isTransactionSender("9876543210"))
        assertFalse(DeviceSmsReader.isTransactionSender("Mom"))
    }

    @Test
    fun `ignores non-transactional messages`() {
        val scan = DeviceSmsReader.mapRows(
            listOf(DeviceSmsReader.SmsRow(address, "123456 is your OTP for HDFC Bank.", date))
        )
        assertEquals(0, scan.parsedCount)
        assertEquals(0, scan.imported.size)
    }

    @Test
    fun `skips rows whose marker already exists`() {
        val scan = DeviceSmsReader.mapRows(
            rows = listOf(DeviceSmsReader.SmsRow(address, body, date)),
            existingMarkers = setOf(markerForHdfc())
        )
        assertEquals(1, scan.parsedCount)
        assertEquals(0, scan.imported.size)
    }

    @Test
    fun `dedupes identical messages inside one scan`() {
        val scan = DeviceSmsReader.mapRows(
            listOf(
                DeviceSmsReader.SmsRow(address, body, date),
                DeviceSmsReader.SmsRow(address, body, date)
            )
        )
        assertEquals(2, scan.parsedCount)
        assertEquals(1, scan.imported.size)
    }

    @Test
    fun `mapRow returns null for spam and for duplicates`() {
        assertNull(DeviceSmsReader.mapRow(DeviceSmsReader.SmsRow(address, "Hello there", date)))
        assertNull(
            DeviceSmsReader.mapRow(
                DeviceSmsReader.SmsRow(address, body, date),
                setOf(markerForHdfc())
            )
        )
    }
}
