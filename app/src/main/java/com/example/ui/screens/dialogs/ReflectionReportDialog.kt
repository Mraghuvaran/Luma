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
import com.example.ui.util.LumaFormatUtils
import androidx.compose.runtime.remember
import java.text.SimpleDateFormat
import java.util.Date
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
    val resolvedDecisions = uiState.decisions.filter { it.isResolved }

    // All figures below derive from real state over an explicit 30-day window.
    val monthLabel = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()) }
    val windowStart = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
    val periodExpenses = uiState.expenses.filter { it.timestamp >= windowStart }
    val totalSpent30 = periodExpenses.filter { !it.isIncome }.sumOf { it.amount }
    val totalIncome30 = periodExpenses.filter { it.isIncome }.sumOf { it.amount }
    val foodSpend30 = periodExpenses.filter { !it.isIncome && it.category.equals("Food", ignoreCase = true) }.sumOf { it.amount }
    val topCategories = periodExpenses.filter { !it.isIncome }
        .groupBy { it.category }
        .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        .entries.sortedByDescending { it.value }
        .take(2)
    val periodActivities = uiState.activities.filter { it.timestamp >= windowStart }
    val deepWorkMinutes = periodActivities.filter { it.activityType.equals("Deep Work", ignoreCase = true) }.sumOf { it.durationMinutes }
    val deepWorkHours = deepWorkMinutes / 60
    val meetingMinutes = periodActivities.filter { it.activityType.equals("Meeting", ignoreCase = true) }.sumOf { it.durationMinutes }
    val totalMinutes = periodActivities.sumOf { it.durationMinutes }
    val meetingPct = if (totalMinutes > 0) meetingMinutes * 100 / totalMinutes else 0
    val workouts30 = periodActivities.count { it.activityType.equals("Workout", ignoreCase = true) }
    val topTag = uiState.thoughts
        .flatMap { it.tags.split(",") }
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
    val activeChapter = uiState.chapters.maxByOrNull { it.startDate }
    val topCategoryLabel = topCategories.joinToString(", ") {
        "${it.key} ${LumaFormatUtils.formatRupees(it.value)}"
    }.ifBlank { "none recorded" }

    val reportText = buildString {
        appendLine("=== LUMA STATE OF LIFE REPORT ===")
        appendLine("Period: last 30 days (generated $monthLabel)")
        appendLine("Storage: on-device SQLite")
        appendLine()
        appendLine("[MONEY DOMAIN]")
        appendLine("• Outflow: ${LumaFormatUtils.formatRupees(totalSpent30)}")
        appendLine("• Inflow: ${LumaFormatUtils.formatRupees(totalIncome30)}")
        appendLine("• Top categories: $topCategoryLabel")
        appendLine()
        appendLine("[TIME DOMAIN]")
        appendLine("• Deep Work: $deepWorkHours hours")
        appendLine("• Meeting load: $meetingPct% of logged time")
        appendLine("• Workouts: $workouts30")
        appendLine()
        appendLine("[MIND & DECISIONS]")
        appendLine("• Thoughts logged: ${uiState.thoughts.size}" + (topTag?.let { " · top tag: ${it.key} (${it.value})" } ?: ""))
        appendLine("• Decisions: ${resolvedDecisions.size} of ${uiState.decisions.size} resolved")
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
                        PillarMetric("Capital", LumaFormatUtils.formatRupees(totalSpent30), LumaCyan)
                        PillarMetric("Deep Focus", "${deepWorkHours}h", LumaAmber)
                        PillarMetric("Decisions", "${resolvedDecisions.size}/${uiState.decisions.size}", LumaCoral)
                        PillarMetric("Thoughts", "${uiState.thoughts.size} logs", LumaViolet)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Cross-Domain Friction Analysis
            ReportSection(
                title = "Cross-Domain Friction Analysis",
                accent = LumaAmber,
                body = "Last 30 days: ${meetingMinutes / 60}h of meetings against ${deepWorkHours}h of deep work, with ${LumaFormatUtils.formatRupees(foodSpend30)} spent on food. Hypothesis to watch: weeks where meetings crowd out focus blocks are the weeks convenience spending tends to creep up — confirm it against your own upcoming weeks."
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Cognitive Retrospective
            ReportSection(
                title = "Cognitive & Open Thread Retrospective",
                accent = LumaViolet,
                body = "You have logged ${uiState.thoughts.size} thoughts" +
                    (topTag?.let { ", most often tagged “${it.key}” (${it.value})" } ?: "") +
                    " and resolved ${resolvedDecisions.size} of ${uiState.decisions.size} decisions. Each decision carries the confidence you stated at the time — resolve yours to compare that against what actually happened."
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Chapter Evaluation
            ReportSection(
                title = activeChapter?.let { "Active Chapter: ${it.title}" } ?: "No Active Chapter",
                accent = LumaMint,
                body = if (activeChapter != null) {
                    "Aligned with your chapter intention: $deepWorkHours hours of deep work logged in the last 30 days across ${periodActivities.size} recorded activities."
                } else {
                    "Start a life chapter from the Mirror lens to frame future syntheses around a longer arc."
                }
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
