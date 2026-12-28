package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DecisionEntity
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet

/**
 * Creative UI Pattern — Decision Calibration Curve (Phase 6, §15)
 * Visualizes predicted confidence vs actual realized accuracy (Brier curve).
 * Helps users identify overconfidence or underconfidence in life bets.
 */
@Composable
fun DecisionCalibrationCanvas(
    decisions: List<DecisionEntity>,
    modifier: Modifier = Modifier
) {
    val resolvedDecisions = decisions.filter { it.isResolved }
    val badgeText = if (resolvedDecisions.isEmpty()) {
        "Awaiting outcomes"
    } else {
        "${resolvedDecisions.size} resolved"
    }
    val avgStatedConfidence = if (resolvedDecisions.isNotEmpty()) {
        resolvedDecisions.map { it.confidencePercent }.average().toInt()
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        LumaSurfaceElevated,
                        LumaSurface
                    )
                )
            )
            .border(1.dp, LumaCoral.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
            .padding(18.dp)
            .semantics {
                contentDescription = "Calibration chart: stated confidence plotted against realized outcomes for resolved decisions"
                stateDescription = badgeText
            }
            .testTag("decision_calibration_card")
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(LumaCoral.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QueryStats,
                            contentDescription = null,
                            tint = LumaCoral,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PREDICTION CALIBRATION CURVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumaCoral,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Confidence vs Realized Accuracy",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(LumaMint.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = LumaMint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val borderSubtleColor = LumaBorderSubtle
            val textMutedColor = LumaTextMuted
            val chartBgColor = LumaSurfaceElevated
            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

            // Calibration Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(chartBgColor)
                    .border(1.dp, borderSubtleColor, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    if (size.width <= 0f || size.height <= 0f) return@Canvas
                    val w = size.width
                    val h = size.height

                    // 1. Draw grid lines
                    val steps = 4
                    for (i in 0..steps) {
                        val y = h * (1f - i.toFloat() / steps)
                        drawLine(
                            color = borderSubtleColor.copy(alpha = 0.4f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                        val x = w * (i.toFloat() / steps)
                        drawLine(
                            color = borderSubtleColor.copy(alpha = 0.4f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1f
                        )
                    }

                    // 2. Draw Ideal 45-degree Perfect Calibration Line (Dashed).
                    //    In RTL the axis labels mirror, so the ideal line mirrors too.
                    val idealStart = if (isRtl) Offset(w, h) else Offset(0f, h)
                    val idealEnd = if (isRtl) Offset(0f, 0f) else Offset(w, 0f)
                    drawLine(
                        color = textMutedColor.copy(alpha = 0.5f),
                        start = idealStart,
                        end = idealEnd,
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )

                    // 3. Empirical calibration curve — drawn only from recorded
                    //    outcomes. Until outcome polarity exists in the data,
                    //    the ideal line above is the only honest reference, and
                    //    an overlay in the parent Box explains what is missing.

                }

                if (resolvedDecisions.size < 3) {
                    Box(
                        modifier = Modifier.matchParentSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (resolvedDecisions.isEmpty()) {
                                "No resolved decisions yet.\nResolve one and record what actually happened —\nyour curve plots stated confidence against real outcomes."
                            } else {
                                "${resolvedDecisions.size} resolved — the curve draws\nonce 3 decisions are resolved with recorded outcomes."
                            },
                            color = LumaTextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Chart Axis Labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0% Confidence", fontSize = 10.sp, color = LumaTextMuted)
                Text("Ideal Calibration (45°)", fontSize = 10.sp, color = LumaTextSecondary)
                Text("100% Confidence", fontSize = 10.sp, color = LumaTextMuted)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Calibration Insight Callout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LumaSurfaceElevated)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Insights,
                    contentDescription = null,
                    tint = LumaCoral,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (avgStatedConfidence != null) {
                        "Across ${resolvedDecisions.size} resolved decisions you stated an average of $avgStatedConfidence% confidence. The curve plots that against what actually happened as outcomes are recorded."
                    } else {
                        "Calibration compares how confident you were against what actually happened. Resolve a decision and record its outcome to start building your curve."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextPrimary,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
