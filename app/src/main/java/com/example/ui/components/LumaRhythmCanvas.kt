package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import com.example.ui.util.LumaFormatUtils

data class DayRhythmPoint(
    val dayLabel: String, // Mon, Tue, Wed, Thu, Fri, Sat, Sun
    val spendAmount: Double,
    val meetingHours: Float,
    val focusHours: Float,
    val dominantDomain: String
)

/**
 * Custom Product Pattern — Luma Life & Financial Rhythm
 * Generative visual timeline representing life as a continuous rhythm rather than rigid grids.
 */
@Composable
fun LumaRhythmCanvas(
    points: List<DayRhythmPoint>,
    modifier: Modifier = Modifier
) {
    // Keyed on size so a fresh install (points arriving after the first
    // composition) highlights the last day instead of index -1.
    var selectedIndex by remember(points.size) { mutableIntStateOf(points.size - 1) }
    val activePoint = points.getOrNull(selectedIndex) ?: points.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(20.dp))
            .padding(16.dp)
            .semantics {
                contentDescription = "Seven day chart: spend and meeting hours per day"
                if (activePoint != null) {
                    stateDescription =
                        "${activePoint.dayLabel}: ${LumaFormatUtils.formatRupees(activePoint.spendAmount)} spend, ${activePoint.meetingHours} hours in meetings"
                }
            }
            .testTag("luma_rhythm_canvas_container")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily Rhythm",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = "Activity & spend (Past 7 days)",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextSecondary,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (activePoint != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${activePoint.dayLabel}: ${LumaFormatUtils.formatRupees(activePoint.spendAmount)} · ${activePoint.meetingHours}h",
                        color = LumaTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive Canvas
        val textMutedColor = LumaTextMuted
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .pointerInput(points, isRtl) {
                    detectTapGestures { offset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val maxIndex = points.size - 1
                        if (maxIndex <= 0) {
                            selectedIndex = 0
                            return@detectTapGestures
                        }
                        val tapX = if (isRtl) size.width - offset.x else offset.x
                        val stepX = size.width / maxIndex.toFloat().coerceAtLeast(1f)
                        val index = (tapX / stepX).toInt().coerceIn(0, maxIndex)
                        selectedIndex = index
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                if (points.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas

                val rtl = layoutDirection == LayoutDirection.Rtl
                val maxSpend = points.maxOfOrNull { it.spendAmount }?.coerceAtLeast(1000.0) ?: 1000.0
                val width = size.width
                val height = size.height
                val pointCount = points.size
                val stepX = if (pointCount > 1) width / (pointCount - 1).toFloat() else 0f
                fun xAt(i: Int): Float {
                    val raw = if (pointCount > 1) i * stepX else width / 2f
                    return if (rtl) width - raw else raw
                }

                val rhythmPath = Path()
                val fillPath = Path()

                points.forEachIndexed { i, p ->
                    val x = xAt(i)
                    // Invert y: higher spend = wave peak near top
                    val normY = (p.spendAmount / maxSpend).toFloat().coerceIn(0.1f, 0.9f)
                    val y = height - (normY * (height - 30.dp.toPx())) - 15.dp.toPx()

                    if (i == 0) {
                        rhythmPath.moveTo(x, y)
                        fillPath.moveTo(x, height)
                        fillPath.lineTo(x, y)
                    } else {
                        val prevX = xAt(i - 1)
                        val prevP = points[i - 1]
                        val prevNormY = (prevP.spendAmount / maxSpend).toFloat().coerceIn(0.1f, 0.9f)
                        val prevY = height - (prevNormY * (height - 30.dp.toPx())) - 15.dp.toPx()

                        // Cubic bezier for organic fluidity
                        val cX1 = prevX + (x - prevX) / 2f
                        val cY1 = prevY
                        val cX2 = prevX + (x - prevX) / 2f
                        val cY2 = y

                        rhythmPath.cubicTo(cX1, cY1, cX2, cY2, x, y)
                        fillPath.cubicTo(cX1, cY1, cX2, cY2, x, y)
                    }
                }

                fillPath.lineTo(xAt(pointCount - 1), height)
                fillPath.close()

                // Draw subtle gradient under wave
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            LumaCyan.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                )

                // Draw wave stroke
                drawPath(
                    path = rhythmPath,
                    color = LumaCyan,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Draw node indicators
                points.forEachIndexed { i, p ->
                    val x = xAt(i)
                    val normY = (p.spendAmount / maxSpend).toFloat().coerceIn(0.1f, 0.9f)
                    val y = height - (normY * (height - 30.dp.toPx())) - 15.dp.toPx()

                    val isSelected = i == selectedIndex
                    val nodeRadius = if (isSelected) 6.dp.toPx() else 3.5.dp.toPx()
                    val nodeColor = if (isSelected) LumaCyan else textMutedColor

                    // Meeting density halo if meeting hours > 2.5h
                    if (p.meetingHours >= 2.5f) {
                        drawCircle(
                            color = LumaAmber.copy(alpha = 0.35f),
                            radius = nodeRadius * 2.2f,
                            center = Offset(x, y)
                        )
                    }

                    drawCircle(
                        color = nodeColor,
                        radius = nodeRadius,
                        center = Offset(x, y)
                    )

                    if (isSelected) {
                        drawCircle(
                            color = Color.White,
                            radius = 2.5.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Days of week selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { index, p ->
                val isSelected = index == selectedIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .pointerInput(index) {
                            detectTapGestures { selectedIndex = index }
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = p.dayLabel,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) LumaCyan else LumaTextMuted
                    )
                    if (p.meetingHours >= 2.5f) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(LumaAmber)
                        )
                    }
                }
            }
        }
    }
}
