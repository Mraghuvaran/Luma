package com.example.data.integration

import android.content.ContentResolver
import android.database.Cursor
import android.provider.CalendarContract
import com.example.data.ingestion.SignalIngestionEngine
import com.example.data.model.TimeActivityEntity

/**
 * Device Calendar reader.
 *
 * Reads the real device calendar (CalendarContract.Events) for a window of
 * 30 days past to 30 days future, keeps only non-deleted events on visible
 * calendars, and maps each event to a [TimeActivityEntity] for the Time lens.
 *
 * Provenance: the dedupe marker `Calendar:<eventId>` lives in the row's
 * `externalId` field; `connectedSource` stays the human label
 * ("Device Calendar"). Events whose marker already exists in the local
 * database are skipped on the next scan.
 *
 * The cursor -> entity mapping is a pure function ([mapCursor]) so it can be
 * exercised with a MatrixCursor without a live provider, and [read] wraps the
 * provider query so a mid-scan permission revoke becomes an honest failure
 * result instead of a crash.
 */
object DeviceCalendarReader {

    const val SOURCE_LABEL = "Device Calendar"
    const val MARKER_PREFIX = "Calendar"
    const val WINDOW_DAYS = 30

    private const val DAY_MS = 86_400_000L

    data class EventRow(
        val eventId: Long,
        val title: String,
        val dtStart: Long,
        val dtEnd: Long
    )

    /** Scan outcome: events to import, or an honest error when reading failed. */
    data class CalendarScan(
        val events: List<TimeActivityEntity>,
        val error: String? = null
    )

    fun markerFor(eventId: Long): String = "$MARKER_PREFIX:$eventId"

    /**
     * Pure single-row mapping. Returns null when the row cannot become a
     * meaningful activity (missing id/title) or when it is already imported.
     */
    fun mapRow(row: EventRow, existingMarkers: Set<String> = emptySet()): TimeActivityEntity? {
        if (row.eventId <= 0L) return null
        val title = row.title.trim()
        if (title.isEmpty()) return null

        val marker = markerFor(row.eventId)
        if (existingMarkers.contains(marker)) return null

        val durationMinutes = ((row.dtEnd - row.dtStart) / 60_000L).toInt().coerceAtLeast(1)

        // Reuse the shared classifier so activityType stays inside the vocabulary
        // the Time lens already understands (Meeting / Deep Work / Workout / ...).
        val classified = SignalIngestionEngine
            .parseCalendarEvent(title, durationMinutes, SOURCE_LABEL)
            .item
            ?: return null

        return classified.copy(
            durationMinutes = durationMinutes,
            timestamp = row.dtStart,
            // Marker dedupes via the unique externalId index; connectedSource
            // keeps the human provenance label from the classifier.
            externalId = marker
        )
    }

    /**
     * Pure cursor mapping. [visibleCalendarIds] filters events whose calendar is
     * hidden; pass null to skip the filter (useful in mapping tests).
     */
    fun mapCursor(
        cursor: Cursor,
        existingMarkers: Set<String> = emptySet(),
        visibleCalendarIds: Set<Long>? = null
    ): List<TimeActivityEntity> {
        if (cursor.count == 0) return emptyList()

        val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
        val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
        val startIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
        val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTEND)
        val calendarIdx = cursor.getColumnIndex(CalendarContract.Events.CALENDAR_ID)

        val activities = mutableListOf<TimeActivityEntity>()
        while (cursor.moveToNext()) {
            if (visibleCalendarIds != null && calendarIdx >= 0) {
                val calendarId = if (cursor.isNull(calendarIdx)) 0L else cursor.getLong(calendarIdx)
                if (!visibleCalendarIds.contains(calendarId)) continue
            }

            val row = EventRow(
                eventId = cursor.getLong(idIdx),
                title = cursor.getString(titleIdx) ?: "",
                dtStart = cursor.getLong(startIdx),
                dtEnd = if (cursor.isNull(endIdx)) cursor.getLong(startIdx) else cursor.getLong(endIdx)
            )
            mapRow(row, existingMarkers)?.let { activities.add(it) }
        }
        return activities
    }

    /**
     * Reads the device calendar and returns only events not already imported.
     * A revoked permission or provider failure is reported through
     * [CalendarScan.error] instead of crashing. Requires READ_CALENDAR;
     * callers must check the permission first.
     */
    fun read(
        contentResolver: ContentResolver,
        existingMarkers: Set<String>,
        now: Long = System.currentTimeMillis()
    ): CalendarScan {
        return try {
            val windowStart = now - WINDOW_DAYS * DAY_MS
            val windowEnd = now + WINDOW_DAYS * DAY_MS
            val visibleCalendars = queryVisibleCalendarIds(contentResolver)

            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.CALENDAR_ID
            )
            val selection = "${CalendarContract.Events.DELETED} = 0 " +
                "AND ${CalendarContract.Events.DTSTART} >= ? " +
                "AND ${CalendarContract.Events.DTSTART} <= ?"

            val events = contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                arrayOf(windowStart.toString(), windowEnd.toString()),
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                mapCursor(cursor, existingMarkers, visibleCalendars)
            } ?: emptyList()

            CalendarScan(events)
        } catch (e: SecurityException) {
            CalendarScan(emptyList(), "Calendar access was revoked — grant it again in Settings.")
        } catch (e: Exception) {
            CalendarScan(emptyList(), "Could not read the calendar — ${e.message ?: "unexpected error"}.")
        }
    }

    private fun queryVisibleCalendarIds(contentResolver: ContentResolver): Set<Long> {
        val ids = mutableSetOf<Long>()
        contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID),
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            while (cursor.moveToNext()) {
                ids.add(cursor.getLong(idIdx))
            }
        }
        return ids
    }
}
