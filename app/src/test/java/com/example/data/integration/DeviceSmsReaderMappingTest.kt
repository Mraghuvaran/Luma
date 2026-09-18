package com.example.data.integration

import com.example.data.ingestion.SignalIngestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM coverage for [DeviceSmsReader] row mapping: parsing, marker
 * construction, and dedupe behaviour without touching Android cursors.
 */
class DeviceSmsReaderMappingTest {

    private val body =
        "Rs.450.00 debited from A/c XX1234 on 18-09-26 to VPA swiggy@axl. UPI Ref No 429381."
    private val address = "VM-HDFCBK"
    private val date = 1_760_000_000_000L

    private fun markerForHdfc(): String = DeviceSmsReader.markerFor(
        SignalIngestionEngine.parseBankSms(body).item!!.connectedSource,
        address,
        date
    )

    @Test
    fun `maps a real bank sms and embeds the dedupe marker`() {
        val scan = DeviceSmsReader.mapRows(listOf(DeviceSmsReader.SmsRow(address, body, date)))

        assertEquals(1, scan.parsedCount)
        assertEquals(1, scan.imported.size)

        val entity = scan.imported.first()
        assertEquals(450.0, entity.amount, 0.01)
        assertEquals(date, entity.timestamp)
        assertTrue(entity.connectedSource.startsWith("Bank SMS (UPI)"))
        assertTrue(entity.connectedSource.endsWith("sms:$address:$date"))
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
