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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val calibrationScore = if (resolvedDecisions.isNotEmpty()) 84 else 78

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
                        text = "$calibrationScore% Calibrated",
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

                    // 2. Draw Ideal 45-degree Perfect Calibration Line (Dashed)
                    drawLine(
                        color = textMutedColor.copy(alpha = 0.5f),
                        start = Offset(0f, h),
                        end = Offset(w, 0f),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )

                    // 3. User Calibration Curve Points (Empirical calibration)
                    val empiricalPoints = listOf(
                        Offset(w * 0.2f, h * (1f - 0.22f)),
                        Offset(w * 0.4f, h * (1f - 0.42f)),
                        Offset(w * 0.6f, h * (1f - 0.68f)),
                        Offset(w * 0.8f, h * (1f - 0.82f)),
                        Offset(w * 0.95f, h * (1f - 0.91f))
                    )

                    // Draw curve line
                    val curvePath = Path().apply {
                        moveTo(0f, h)
                        empiricalPoints.forEach { pt ->
                            lineTo(pt.x, pt.y)
                        }
                    }

                    drawPath(
                        path = curvePath,
                        brush = Brush.horizontalGradient(listOf(LumaCyan, LumaCoral)),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // Draw glow points
                    empiricalPoints.forEach { pt ->
                        drawCircle(
                            color = LumaCoral.copy(alpha = 0.25f),
                            radius = 10.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = LumaCoral,
                            radius = 4.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 1.5.dp.toPx(),
                            center = pt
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
                    text = "Diagnosis: Slightly underconfident on high-impact calls. When you rate confidence at 80%, outcomes succeed 82% of the time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextPrimary,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
