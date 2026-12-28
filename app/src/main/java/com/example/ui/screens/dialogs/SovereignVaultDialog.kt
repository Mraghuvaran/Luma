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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LumaButton
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.viewmodel.LumaUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Creative UI Pattern — Sovereign Vault & Data Portability (Phase 8, §16)
 * Demonstrates total user ownership of all data via on-device metrics and JSON export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SovereignVaultDialog(
    uiState: LumaUiState,
    onDismiss: () -> Unit,
    onClearData: () -> Unit = {},
    onLoadSampleData: () -> Unit = {}
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val totalRecords = uiState.expenses.size +
            uiState.activities.size +
            uiState.thoughts.size +
            uiState.decisions.size +
            uiState.goals.size +
            uiState.insights.size +
            uiState.chapters.size

    var showWipeConfirm by remember { mutableStateOf(false) }

    val exportedAt = remember {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())
    }

    // Full record-level export — every row in uiState, escaped and JSON-valid.
    val jsonExportFull = remember(
        uiState.expenses, uiState.activities, uiState.thoughts, uiState.decisions,
        uiState.goals, uiState.insights, uiState.chapters
    ) {
        fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "\\r")
        buildString {
            appendLine("{")
            appendLine("""  "luma_export_version": 1,""")
            appendLine("""  "exported_at": "$exportedAt",""")
            appendLine("""  "storage": "on-device SQLite",""")
            appendLine("""  "ai_disclosure": "Agent chat and pattern analysis send the relevant records to Google's Gemini API when you use those features. The rest never leaves the device.",""")
            appendLine("""  "record_counts": {""")
            appendLine("""    "expenses": ${uiState.expenses.size},""")
            appendLine("""    "activities": ${uiState.activities.size},""")
            appendLine("""    "thoughts": ${uiState.thoughts.size},""")
            appendLine("""    "decisions": ${uiState.decisions.size},""")
            appendLine("""    "goals": ${uiState.goals.size},""")
            appendLine("""    "insights": ${uiState.insights.size},""")
            appendLine("""    "chapters": ${uiState.chapters.size}""")
            appendLine("  },")
            appendLine("""  "expenses": [""")
            uiState.expenses.forEachIndexed { i, e ->
                append("""    {"id": ${e.id}, "amount": ${e.amount}, "category": "${esc(e.category)}", "note": "${esc(e.contextNote)}", "timestamp": ${e.timestamp}, "is_income": ${e.isIncome}, "source": "${esc(e.connectedSource)}"}""")
                appendLine(if (i < uiState.expenses.lastIndex) "," else "")
            }
            appendLine("  ],")
            appendLine("""  "activities": [""")
            uiState.activities.forEachIndexed { i, a ->
                append("""    {"id": ${a.id}, "title": "${esc(a.title)}", "type": "${esc(a.activityType)}", "duration_minutes": ${a.durationMinutes}, "timestamp": ${a.timestamp}, "source": "${esc(a.connectedSource)}", "energy": "${esc(a.energyLevel)}"}""")
                appendLine(if (i < uiState.activities.lastIndex) "," else "")
            }
            appendLine("  ],")
            appendLine("""  "thoughts": [""")
            uiState.thoughts.forEachIndexed { i, t ->
                append("""    {"id": ${t.id}, "content": "${esc(t.content)}", "type": "${esc(t.thoughtType)}", "tags": "${esc(t.tags)}", "timestamp": ${t.timestamp}, "pinned": ${t.isPinned}}""")
                appendLine(if (i < uiState.thoughts.lastIndex) "," else "")
            }
            appendLine("  ],")
            appendLine("""  "decisions": [""")
            uiState.decisions.forEachIndexed { i, d ->
                append("""    {"id": ${d.id}, "decision": "${esc(d.decisionText)}", "context": "${esc(d.contextText)}", "what_i_know": "${esc(d.whatIKnow)}", "what_i_dont_know": "${esc(d.whatIDontKnow)}", "expected_outcome": "${esc(d.expectedOutcome)}", "confidence_percent": ${d.confidencePercent}, "actual_outcome": "${esc(d.actualOutcome)}", "reflection": "${esc(d.reflectionText)}", "timestamp": ${d.timestamp}, "resolved": ${d.isResolved}}""")
                appendLine(if (i < uiState.decisions.lastIndex) "," else "")
            }
            appendLine("  ],")
            appendLine("""  "goals": [""")
            uiState.goals.forEachIndexed { i, g ->
                append("""    {"id": ${g.id}, "title": "${esc(g.title)}", "target_amount": ${g.targetAmount}, "current_amount": ${g.currentAmount}, "category": "${esc(g.category)}", "target_date": ${g.targetDate}, "completed": ${g.isCompleted}}""")
                appendLine(if (i < uiState.goals.lastIndex) "," else "")
            }
            appendLine("  ],")
            appendLine("""  "chapters": [""")
            uiState.chapters.forEachIndexed { i, c ->
                append("""    {"id": ${c.id}, "title": "${esc(c.title)}", "description": "${esc(c.description)}", "start_date": ${c.startDate}, "end_date": ${c.endDate ?: "null"}, "accent": "${esc(c.accentTone)}"}""")
                appendLine(if (i < uiState.chapters.lastIndex) "," else "")
            }
            appendLine("  ],")
            appendLine("""  "insights": [""")
            uiState.insights.forEachIndexed { i, n ->
                append("""    {"id": ${n.id}, "title": "${esc(n.title)}", "observation": "${esc(n.observation)}", "pattern": "${esc(n.pattern)}", "interpretation": "${esc(n.interpretation)}", "action": "${esc(n.optionalAction)}", "domain": "${esc(n.domain)}", "status": "${esc(n.status)}", "correction": "${esc(n.userCorrectionNote)}", "timestamp": ${n.timestamp}}""")
                appendLine(if (i < uiState.insights.lastIndex) "," else "")
            }
            appendLine("  ]")
            appendLine("}")
        }
    }

    val jsonPreview = remember(jsonExportFull) {
        jsonExportFull.lineSequence().take(30).joinToString("\n") +
            "\n… preview truncated — Copy exports every record."
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            containerColor = LumaSurfaceElevated,
            title = {
                Text(text = "Wipe all data?", color = LumaTextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "This permanently deletes every expense, thought, decision, activity, goal, chapter and insight stored on this phone. There is no undo. Copy your JSON export first if you want to keep a record.",
                    color = LumaTextSecondary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showWipeConfirm = false
                    onClearData()
                    Toast.makeText(context, "All data wiped from this device", Toast.LENGTH_SHORT).show()
                }) {
                    Text(text = "Wipe everything", color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) {
                    Text(text = "Cancel", color = LumaCyan)
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumaSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
                .testTag("sovereign_vault_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(LumaMint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Sovereign Vault",
                            tint = LumaMint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Sovereign Data Vault",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Every record stored on this device",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumaTextMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_sovereign_vault")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Stats Summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LumaSurfaceElevated)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                VaultStatItem(label = "Expenses", count = "${uiState.expenses.size}")
                VaultStatItem(label = "Activities", count = "${uiState.activities.size}")
                VaultStatItem(label = "Thoughts", count = "${uiState.thoughts.size}")
                VaultStatItem(label = "Decisions", count = "${uiState.decisions.size}")
                VaultStatItem(label = "Goals", count = "${uiState.goals.size}")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Data Management / Reset Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { showWipeConfirm = true },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF2A1518),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.weight(1f).testTag("vault_wipe_data_button")
                ) {
                    Text(
                        text = "Wipe Data",
                        color = Color(0xFFFF8A80),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    onClick = {
                        onLoadSampleData()
                        Toast.makeText(context, "Sample data loaded — you can wipe it any time", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = LumaDeepNavy,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).testTag("vault_load_sample_button")
                ) {
                    Text(
                        text = "Load Demo Data",
                        color = LumaCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Zero-Leakage Guarantee Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurfaceElevated)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = LumaMint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Zero Telemetry Guarantee",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = LumaTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Luma contains no tracking pixels, analytics SDKs, advertising IDs, or background sync workers, and your records live in an on-device database. One honest exception: when you use the agent chat or pattern analysis, the relevant records are sent to Google's Gemini API for processing. Nothing else leaves the phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextSecondary,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // JSON Portability Preview
            Text(
                text = "FULL JSON EXPORT (PREVIEW)",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF070B12))
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = jsonPreview,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = LumaCyan,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LumaButton(
                    text = "Copy JSON Export",
                    onClick = {
                        clipboardManager.setText(AnnotatedString(jsonExportFull))
                        Toast.makeText(context, "Full JSON export (${totalRecords} records) copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    isPrimary = true,
                    accentColor = LumaMint,
                    modifier = Modifier.weight(1f).testTag("copy_json_export")
                )

                LumaButton(
                    text = "Done",
                    onClick = onDismiss,
                    isPrimary = false,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VaultStatItem(label: String, count: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 10.sp, color = LumaTextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = count, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LumaTextPrimary)
    }
}
