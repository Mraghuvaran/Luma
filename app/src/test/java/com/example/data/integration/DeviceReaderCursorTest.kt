package com.example.data.integration

import android.database.MatrixCursor
import android.provider.CalendarContract
import android.provider.Telephony
import com.example.data.model.ExpenseEntity
import com.example.data.model.TimeActivityEntity
import com.example.service.FakeLumaDao
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Cursor -> entity mapping for both device readers, exercised with MatrixCursor
 * under Robolectric, including dedupe against FakeLumaDao-style persisted lists.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeviceReaderCursorTest {

    // =========================================================================
    // CALENDAR
    // =========================================================================

    private val start1 = 1_760_000_000_000L
    private val start2 = start1 + 3_600_000L
    private val start3 = start2 + 3_600_000L

    private fun calendarCursor(): MatrixCursor {
        val cursor = MatrixCursor(
            arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.CALENDAR_ID
            )
        )
        cursor.addRow(arrayOf<Any>(1L, "Systems Architecture Review", start1, start1 + 3_600_000L, 10L))
        cursor.addRow(arrayOf<Any>(2L, "Team Standup", start2, start2 + 1_800_000L, 10L))
        cursor.addRow(arrayOf<Any>(3L, "Hidden Personal Event", start3, start3 + 600_000L, 99L))
        return cursor
    }

    @Test
    fun `maps visible calendar events with duration marker and provenance label`() {
        val activities = DeviceCalendarReader.mapCursor(
            cursor = calendarCursor(),
            existingMarkers = emptySet(),
            visibleCalendarIds = setOf(10L)
        )

        assertEquals(2, activities.size)

        val first = activities[0]
        assertEquals("Systems Architecture Review", first.title)
        assertEquals("Deep Work", first.activityType)
        assertEquals(60, first.durationMinutes)
        assertEquals(start1, first.timestamp)
        // Marker dedupes through externalId; connectedSource stays the label.
        assertEquals("Calendar:1", first.externalId)
        assertEquals("Device Calendar", first.connectedSource)

        val second = activities[1]
        assertEquals("Meeting", second.activityType)
        assertEquals(30, second.durationMinutes)
        assertEquals("Calendar:2", second.externalId)
        assertEquals("Device Calendar", second.connectedSource)
    }

    @Test
    fun `hidden calendars are filtered out`() {
        val activities = DeviceCalendarReader.mapCursor(
            cursor = calendarCursor(),
            existingMarkers = emptySet(),
            visibleCalendarIds = setOf(10L)
        )
        assertTrue(activities.none { it.externalId == "Calendar:3" })
    }

    @Test
    fun `null visible filter keeps every calendar`() {
        val activities = DeviceCalendarReader.mapCursor(
            cursor = calendarCursor(),
            existingMarkers = emptySet(),
            visibleCalendarIds = null
        )
        assertEquals(3, activities.size)
    }

    @Test
    fun `calendar dedupe skips events returned by FakeLumaDao-style list`() = runBlocking {
        val dao = FakeLumaDao()
        dao.insertActivity(
            TimeActivityEntity(
                title = "Team Standup",
                activityType = "Meeting",
                durationMinutes = 30,
                externalId = "Calendar:2"
            )
        )
        val existingMarkers = dao.activitiesList.mapNotNull { it.externalId }.toSet()

        val activities = DeviceCalendarReader.mapCursor(
            cursor = calendarCursor(),
            existingMarkers = existingMarkers,
            visibleCalendarIds = setOf(10L)
        )

        assertEquals(1, activities.size)
        assertEquals("Calendar:1", activities.first().externalId)
    }

    // =========================================================================
    // SMS
    // =========================================================================

    private val hdfcBody =
        "Rs.450.00 debited from A/c XX1234 on 18-09-26 to VPA swiggy@axl. UPI Ref No 429381."
    private val smsAddress = "VM-HDFCBK"
    private val smsDate = 1_760_000_000_000L
    private val smsDate2 = smsDate + 60_000L

    private fun smsCursor(): MatrixCursor {
        val cursor = MatrixCursor(
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.BODY)
        )
        cursor.addRow(arrayOf<Any>(smsAddress, smsDate, hdfcBody))
        cursor.addRow(arrayOf<Any>(smsAddress, smsDate2, "123456 is your OTP for HDFC Bank."))
        return cursor
    }

    private fun hdfcMarker(): String = DeviceSmsReader.markerFor(smsAddress, smsDate)

    @Test
    fun `maps only transactional rows from the sms cursor`() {
        val scan = DeviceSmsReader.mapCursor(smsCursor(), emptySet())

        assertEquals(1, scan.parsedCount)
        assertEquals(1, scan.imported.size)

        val entity = scan.imported.first()
        assertEquals(450.0, entity.amount, 0.01)
        assertEquals(smsDate, entity.timestamp)
        assertEquals(hdfcMarker(), entity.externalId)
        assertEquals("Bank SMS (UPI)", entity.connectedSource)
        assertTrue(!entity.connectedSource.contains("sms:$smsAddress"))
    }

    @Test
    fun `sms dedupe skips rows already stored in FakeLumaDao-style list`() = runBlocking {
        val dao = FakeLumaDao()
        dao.insertExpense(
            ExpenseEntity(
                amount = 450.0,
                category = "Food",
                externalId = hdfcMarker()
            )
        )
        val existingMarkers = dao.expensesList.mapNotNull { it.externalId }.toSet()

        val scan = DeviceSmsReader.mapCursor(smsCursor(), existingMarkers)

        assertEquals(1, scan.parsedCount)
        assertEquals(0, scan.imported.size)
    }
}
