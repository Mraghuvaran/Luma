package com.example.data.integration

import android.content.ContentResolver
import android.database.Cursor
import android.provider.Telephony
import com.example.data.ingestion.SignalIngestionEngine
import com.example.data.model.ExpenseEntity
import java.util.Locale

/**
 * Device SMS reader.
 *
 * Reads the real SMS inbox (Telephony.Sms.Inbox) for the last 90 days, runs
 * every body through [SignalIngestionEngine.parseBankSms], and keeps only the
 * messages that parse as real financial transactions. Non-bank messages are
 * ignored entirely.
 *
 * Sender filtering: only DLT/bank sender-ID prefixes (VM-, AX-, AD-, JM-, HD-,
 * TD-, BP-, IB-, SM-) are read at all — personal numeric senders are never
 * treated as transactions. The filter is applied both in the content-resolver
 * selection and per row, so a fixture-level skip can never regress into a
 * ledger row.
 *
 * Provenance: the dedupe marker `sms:<address>:<date>` lives in the row's
 * `externalId` field; `connectedSource` keeps the human parser source label
 * ("Bank SMS (UPI)", "Bank SMS", …).
 *
 * The row -> entity mapping ([mapRow] / [mapRows]) is pure Kotlin so it can be
 * unit tested on a plain JVM; [mapCursor] only adds cursor decoding on top,
 * and [read] adds the guarded provider query.
 */
object DeviceSmsReader {

    const val WINDOW_DAYS = 90
    private const val DAY_MS = 86_400_000L
    private const val MARKER_PREFIX = "sms"

    /** DLT/bank sender-ID prefixes used by transactional senders in India. */
    private val SENDER_ID_PREFIXES = listOf(
        "VM-", "AX-", "AD-", "JM-", "HD-", "TD-", "BP-", "IB-", "SM-"
    )

    data class SmsRow(
        val address: String,
        val body: String,
        val date: Long
    )

    data class ScanResult(
        val parsedCount: Int,
        val imported: List<ExpenseEntity>,
        /** Non-null when the inbox could not be read (e.g. permission revoked). */
        val error: String? = null
    )

    fun markerFor(address: String, date: Long): String =
        "$MARKER_PREFIX:$address:$date"

    /**
     * Row-level sender filter mirroring the selection-level LIKE prefixes:
     * true only for DLT/bank sender IDs, false for personal/unknown senders.
     */
    fun isTransactionSender(address: String): Boolean {
        val normalized = address.trim().uppercase(Locale.ROOT)
        return SENDER_ID_PREFIXES.any { normalized.startsWith(it) }
    }

    private fun parse(row: SmsRow): Pair<String, ExpenseEntity>? {
        if (!isTransactionSender(row.address)) return null

        // The SMS timestamp is the authoritative fallback for the parse; a date
        // embedded in the body wins inside the parser, and the reader then
        // stamps the row with the message date below.
        val result = SignalIngestionEngine.parseBankSms(row.body, row.date)
        val parsed = result.item
        if (!result.success || parsed == null) return null

        val marker = markerFor(row.address, row.date)
        return marker to parsed.copy(
            externalId = marker,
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
     * Reads the inbox for the last 90 days (bank sender IDs only) and returns
     * parsed/imported counts, or an honest error result when the provider
     * cannot be read (a mid-scan permission revoke surfaces as [ScanResult.error]
     * instead of crashing the app). Requires READ_SMS; callers must check the
     * permission first.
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
        val senderSelection = SENDER_ID_PREFIXES.joinToString(" OR ") {
            "${Telephony.Sms.ADDRESS} LIKE ?"
        }
        val selection = "${Telephony.Sms.DATE} >= ? AND ($senderSelection)"
        val selectionArgs = (listOf(since.toString()) + SENDER_ID_PREFIXES.map { "$it%" }).toTypedArray()

        return try {
            contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                mapCursor(cursor, existingMarkers)
            } ?: ScanResult(0, emptyList())
        } catch (e: SecurityException) {
            ScanResult(0, emptyList(), "Message access was revoked — grant it again in Settings.")
        } catch (e: Exception) {
            ScanResult(0, emptyList(), "Could not read messages — ${e.message ?: "unexpected error"}.")
        }
    }
}
