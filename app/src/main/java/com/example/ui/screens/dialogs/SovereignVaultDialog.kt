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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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

/**
 * Creative UI Pattern — Sovereign Vault & Data Portability (Phase 8, §16)
 * Demonstrates total user ownership of all data via on-device metrics and JSON export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SovereignVaultDialog(
    uiState: LumaUiState,
    onDismiss: () -> Unit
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

    val jsonExportSnippet = buildString {
        appendLine("{")
        appendLine("  \"luma_version\": \"1.0.0\",")
        appendLine("  \"exported_at\": ${System.currentTimeMillis()},")
        appendLine("  \"data_sovereignty\": \"100% On-Device SQLite\",")
        appendLine("  \"database_metrics\": {")
        appendLine("    \"expenses_count\": ${uiState.expenses.size},")
        appendLine("    \"activities_count\": ${uiState.activities.size},")
        appendLine("    \"thoughts_count\": ${uiState.thoughts.size},")
        appendLine("    \"decisions_count\": ${uiState.decisions.size},")
        appendLine("    \"goals_count\": ${uiState.goals.size},")
        appendLine("    \"insights_count\": ${uiState.insights.size},")
        appendLine("    \"chapters_count\": ${uiState.chapters.size}")
        appendLine("  }")
        appendLine("}")
    }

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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(LumaMint.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = LumaMint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PHASE 8 — DATA SOVEREIGNTY",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumaMint,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Sovereign Vault & Portability",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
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

            Spacer(modifier = Modifier.height(18.dp))

            // Storage & Metrics Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderGlowing.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ON-DEVICE SQLITE FOOTPRINT",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LumaCyan,
                            letterSpacing = 1.sp
                        )

                        Text(
                            text = "$totalRecords Total Records",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = LumaMint
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        VaultStatItem("Expenses", "${uiState.expenses.size}")
                        VaultStatItem("Time Blocks", "${uiState.activities.size}")
                        VaultStatItem("Thoughts", "${uiState.thoughts.size}")
                        VaultStatItem("Decisions", "${uiState.decisions.size}")
                        VaultStatItem("Chapters", "${uiState.chapters.size}")
                    }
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
                            text = "Luma contains no tracking pixels, analytics SDKs, advertising IDs, or background sync workers. All calculations occur inside the local Android process.",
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
                text = "PORTABLE JSON EXPORT SCHEMA",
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
                    text = jsonExportSnippet,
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
                        clipboardManager.setText(AnnotatedString(jsonExportSnippet))
                        Toast.makeText(context, "Portable JSON export copied to clipboard", Toast.LENGTH_SHORT).show()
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
