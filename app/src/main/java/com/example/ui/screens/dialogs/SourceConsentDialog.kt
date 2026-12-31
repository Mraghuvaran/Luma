package com.example.ui.screens.dialogs

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.data.model.ConnectedSourceEntity
import com.example.ui.components.LumaButton
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary

/**
 * Custom Product Pattern — Plain-Language Consent & Source Controls (§35, §62)
 * Ensures user agency, privacy sovereignty, and full provenance transparency.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceConsentDialog(
    source: ConnectedSourceEntity,
    onDismiss: () -> Unit,
    onToggleConnection: (ConnectedSourceEntity) -> Unit,
    onDeleteImported: (suspend () -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumaDeepNavy,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
                .testTag("source_consent_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CONNECTED SOURCES",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumaCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = source.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_source_consent")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Active Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (source.isConnected) "Status: Actively Connected" else "Status: Disconnected",
                        fontWeight = FontWeight.SemiBold,
                        color = if (source.isConnected) LumaMint else LumaTextMuted,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (source.isConnected) "${source.itemCount} signals locally ingested" else "No signals are synced",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextSecondary
                    )
                }

                Switch(
                    checked = source.isConnected,
                    onCheckedChange = { onToggleConnection(source) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LumaDeepNavy,
                        checkedTrackColor = LumaMint,
                        uncheckedThumbColor = LumaTextMuted,
                        uncheckedTrackColor = LumaSurfaceElevated
                    ),
                    modifier = Modifier.testTag("toggle_source_switch")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            val isSms = source.sourceId.contains("sms", ignoreCase = true)
            val isCalendar = source.sourceId.contains("calendar", ignoreCase = true)
            val accessCopy = when {
                isSms -> "Read-only bank transaction alert SMS messages on this device. OTPs and personal chats are ignored and never uploaded."
                isCalendar -> "Read-only calendar event times, meeting density duration, and high-level categorization. Never event attachments or attendee emails."
                else -> "Read-only metadata and records you explicitly choose to connect from ${source.displayName}. Nothing beyond this source is read."
            }
            val whyCopy = when {
                isSms -> "To build your Money context layer automatically from debit/credit alerts without manual logging."
                isCalendar -> "To build your Time context layer and discover cross-domain relationships (e.g. food spending rises on meeting-heavy days)."
                else -> "To enrich your local context timeline and surface relevant cross-domain patterns."
            }
            val storeCopy = when {
                isSms -> "Parsed expense amounts, merchant names, timestamps, and categories in your private SQLite database on this device."
                isCalendar -> "Event titles, times, durations, and parsed transactions in your private SQLite database on this device."
                else -> "Parsed local records from ${source.displayName} in your private SQLite database on this device."
            }

            // The Plain-Language Explanations (§35)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                ConsentItem(
                    heading = "WHAT WE ACCESS",
                    body = accessCopy
                )

                Spacer(modifier = Modifier.height(14.dp))

                ConsentItem(
                    heading = "WHY WE ACCESS IT",
                    body = whyCopy
                )

                Spacer(modifier = Modifier.height(14.dp))

                ConsentItem(
                    heading = "WHAT WE CALCULATE",
                    body = "Daily patterns, category summaries, and temporal correlations against your local records."
                )

                Spacer(modifier = Modifier.height(14.dp))

                ConsentItem(
                    heading = "WHAT WE STORE",
                    body = storeCopy
                )

                Spacer(modifier = Modifier.height(14.dp))

                ConsentItem(
                    heading = "WHAT LEAVES THE DEVICE",
                    body = "Reading and parsing happen on this device. One honest exception: when you use the agent chat or pattern analysis, the relevant records are sent to Google's Gemini API for processing. No telemetry, no analytics, nothing else.",
                    highlight = true
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Disconnect & Delete
            LumaButton(
                text = if (source.isConnected) "Disconnect Source" else "Connect Source",
                onClick = {
                    onToggleConnection(source)
                    onDismiss()
                },
                isPrimary = !source.isConnected,
                accentColor = if (source.isConnected) LumaCoral else LumaCyan,
                modifier = Modifier.fillMaxWidth()
            )

            if (source.isConnected && onDeleteImported != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val deleteScope = rememberCoroutineScope()
                val dialogContext = LocalContext.current
                LumaButton(
                    text = "Disconnect & delete imported signals",
                    onClick = {
                        deleteScope.launch {
                            onDeleteImported()
                            Toast.makeText(
                                dialogContext,
                                "Imported records removed — nothing was uploaded anywhere",
                                Toast.LENGTH_SHORT
                            ).show()
                            onDismiss()
                        }
                    },
                    isPrimary = false,
                    accentColor = LumaCoral,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ConsentItem(heading: String, body: String, highlight: Boolean = false) {
    Column {
        Text(
            text = heading,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) LumaMint else LumaCyan,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = LumaTextPrimary,
            lineHeight = 18.sp
        )
    }
}
