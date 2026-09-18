package com.example.data.integration

import android.content.ContentResolver
import android.database.Cursor
import android.provider.Telephony
import com.example.data.ingestion.SignalIngestionEngine
import com.example.data.model.ExpenseEntity

/**
 * Device SMS reader.
 *
 * Reads the real SMS inbox (Telephony.Sms.Inbox) for the last 90 days, runs
 * every body through [SignalIngestionEngine.parseBankSms], and keeps only the
 * messages that parse as real financial transactions. Non-bank messages are
 * ignored entirely.
 *
 * Dedupe marker: `connectedSource = "<parser source> · sms:<address>:<date>"`.
 * Rows whose marker already exists in the local database are skipped.
 *
 * The row -> entity mapping ([mapRow] / [mapRows]) is pure Kotlin so it can be
 * unit tested on a plain JVM; [mapCursor] only adds cursor decoding on top.
 */
object DeviceSmsReader {

    const val WINDOW_DAYS = 90
    private const val DAY_MS = 86_400_000L
    private const val MARKER_JOIN = " · sms:"

    data class SmsRow(
        val address: String,
        val body: String,
        val date: Long
    )

    data class ScanResult(
        val parsedCount: Int,
        val imported: List<ExpenseEntity>
    )

    fun markerFor(parserSource: String, address: String, date: Long): String =
        "$parserSource$MARKER_JOIN$address:$date"

    private fun parse(row: SmsRow): Pair<String, ExpenseEntity>? {
        val result = SignalIngestionEngine.parseBankSms(row.body)
        val parsed = result.item
        if (!result.success || parsed == null) return null

        val marker = markerFor(parsed.connectedSource, row.address, row.date)
        return marker to parsed.copy(
            connectedSource = marker,
            timestamp = row.date
        )
    }

    /** Pure single-row mapping, returning null for non-transactions and duplicates. */
    fun mapRow(row: SmsRow, existingMarkers: Set<String> = emptySet()): ExpenseEntity? {
        val (marker, entity) = parse(row) ?: return null
        return if (existingMarkers.contains(marker)) null else entity
    }

    /**
     * Pure batch mapping. [ScanResult.parsedCount] counts every successful parse
     * in the window; [ScanResult.imported] holds only the new, deduped rows.
     */
    fun mapRows(rows: List<SmsRow>, existingMarkers: Set<String> = emptySet()): ScanResult {
        var parsedCount = 0
        val imported = mutableListOf<ExpenseEntity>()
        val seen = existingMarkers.toMutableSet()

        for (row in rows) {
            val (marker, entity) = parse(row) ?: continue
            parsedCount++
            if (seen.add(marker)) {
                imported.add(entity)
            }
        }
        return ScanResult(parsedCount, imported)
    }

    /** Decodes the inbox projection into rows (no parsing). */
    fun readRows(cursor: Cursor): List<SmsRow> {
        if (cursor.count == 0) return emptyList()

        val addressIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
        val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)

        val rows = mutableListOf<SmsRow>()
        while (cursor.moveToNext()) {
            rows.add(
                SmsRow(
                    address = if (cursor.isNull(addressIdx)) "" else cursor.getString(addressIdx) ?: "",
                    body = if (cursor.isNull(bodyIdx)) "" else cursor.getString(bodyIdx) ?: "",
                    date = if (cursor.isNull(dateIdx)) 0L else cursor.getLong(dateIdx)
                )
            )
        }
        return rows
    }

    /** Pure-ish cursor mapping: decode rows, then run the pure batch mapper. */
    fun mapCursor(cursor: Cursor, existingMarkers: Set<String> = emptySet()): ScanResult =
        mapRows(readRows(cursor), existingMarkers)

    /**
     * Reads the inbox for the last 90 days and returns parsed/imported counts.
     * Requires READ_SMS; callers must check the permission first.
     */
    fun read(
        contentResolver: ContentResolver,
        existingMarkers: Set<String>,
        now: Long = System.currentTimeMillis()
    ): ScanResult {
        val since = now - WINDOW_DAYS * DAY_MS
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.DATE,
            Telephony.Sms.BODY
        )
        return contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(since.toString()),
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            mapCursor(cursor, existingMarkers)
        } ?: ScanResult(0, emptyList())
    }
}
