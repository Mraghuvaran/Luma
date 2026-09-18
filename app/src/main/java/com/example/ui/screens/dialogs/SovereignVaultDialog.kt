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
import androidx.compose.material3.Surface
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
                            text = "Local-first on-device privacy guarantee",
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
                    onClick = {
                        onClearData()
                        Toast.makeText(context, "All user data cleared from on-device database", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF2A1518),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.weight(1f).testTag("vault_wipe_data_button")
                ) {
                    Text(
                        text = "🗑️ Wipe Data (Clean App)",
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
                        Toast.makeText(context, "Sample authentic demo data loaded", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = LumaDeepNavy,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).testTag("vault_load_sample_button")
                ) {
                    Text(
                        text = "✨ Load Demo Data",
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
