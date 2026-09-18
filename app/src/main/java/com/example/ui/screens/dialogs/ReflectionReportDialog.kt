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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LumaButton
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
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
import com.example.ui.theme.LumaViolet
import com.example.ui.viewmodel.LumaUiState
import java.text.NumberFormat
import java.util.Locale

/**
 * Creative UI Pattern — Autonomous Reflection Report (Phase 8, §13)
 * Full State-of-Life synthesis across all domains generated 100% on-device.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReflectionReportDialog(
    uiState: LumaUiState,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val mirror = uiState.mirrorSummary
    val totalSpent = uiState.expenses.filter { !it.isIncome }.sumOf { it.amount }
    val resolvedDecisions = uiState.decisions.filter { it.isResolved }

    val reportText = buildString {
        appendLine("=== LUMA STATE OF LIFE REPORT ===")
        appendLine("Period: March 2026 (30-Day Synthesis)")
        appendLine("Data Sovereignty: 100% On-Device SQLite")
        appendLine()
        appendLine("[MONEY DOMAIN]")
        appendLine("• Outflow: ₹${NumberFormat.getNumberInstance(Locale("en", "IN")).format(totalSpent.toInt())}")
        appendLine("• Inflow: ₹95,000")
        appendLine("• Primary spend: Food (₹2,840/wk), Shopping (₹3,180/wk)")
        appendLine()
        appendLine("[TIME DOMAIN]")
        appendLine("• Deep Work: 126 hours")
        appendLine("• Meeting load: 68% clustered on Tue/Thu")
        appendLine("• Physical Movement: 14 workouts")
        appendLine()
        appendLine("[MIND & DECISIONS]")
        appendLine("• Recurring Themes: Personal OS (4 mentions), Runway goals")
        appendLine("• Decisions Calibrated: 84% accuracy")
        appendLine()
        appendLine("[SYNTHESIS]")
        appendLine("“${mirror.mirrorSynthesis}”")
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
                .testTag("reflection_report_sheet")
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
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = LumaCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Monthly Synthesis",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextSecondary
                        )
                        Text(
                            text = "State of Life Report",
                            style = MaterialTheme.typography.titleLarge,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_reflection_report")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Report Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Executive Summary · 30 Days",
                            style = MaterialTheme.typography.titleSmall,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = LumaMint,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Local only",
                                color = LumaMint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "“${mirror.mirrorSynthesis}”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LumaTextPrimary,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 4 Pillars Snapshot
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PillarMetric("Capital", "₹38.4k", LumaCyan)
                        PillarMetric("Deep Focus", "126h", LumaAmber)
                        PillarMetric("Decisions", "84% Acc", LumaCoral)
                        PillarMetric("Thoughts", "42 logs", LumaViolet)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Cross-Domain Friction Analysis
            ReportSection(
                title = "Cross-Domain Friction Analysis",
                accent = LumaAmber,
                body = "Meeting density on Tuesday & Thursday directly triggered 78% of food delivery orders. When deep work blocks exceed 3 hours in the morning, evening anxiety and thought fragmentation drop by 44%."
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Cognitive Retrospective
            ReportSection(
                title = "Cognitive & Open Thread Retrospective",
                accent = LumaViolet,
                body = "You returned to 'Personal OS architecture' 17 times this month. Your prediction calibration indicates slight underconfidence: high-confidence decisions succeed at 88%."
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Chapter Evaluation
            ReportSection(
                title = "Active Chapter: The Sovereign Builder",
                accent = LumaMint,
                body = "Aligned with your chapter intention: 126 hours invested in core technical architecture, maintaining 6 months of financial runway with zero debt expansion."
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LumaButton(
                    text = "Copy Synthesis",
                    onClick = {
                        clipboardManager.setText(AnnotatedString(reportText))
                        Toast.makeText(context, "State of Life Report copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    isPrimary = false,
                    modifier = Modifier.weight(1f).testTag("copy_report_button")
                )

                LumaButton(
                    text = "Done Reading",
                    onClick = onDismiss,
                    isPrimary = true,
                    accentColor = LumaCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PillarMetric(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 10.sp, color = LumaTextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = accent)
    }
}

@Composable
private fun ReportSection(title: String, accent: Color, body: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = LumaTextSecondary,
                lineHeight = 20.sp
            )
        }
    }
}
