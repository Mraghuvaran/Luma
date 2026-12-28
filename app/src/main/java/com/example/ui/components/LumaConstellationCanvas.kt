package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaSurfaceHighlight
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import com.example.ui.util.LumaFormatUtils
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class ConstellationNode(
    val id: String,
    val name: String,
    val color: Color,
    val statValue: String,
    val normalizedAngle: Float, // in radians
    val radiusFactor: Float = 0.65f
)

data class ConstellationEdge(
    val fromId: String,
    val toId: String,
    val correlation: Float, // -1.0 to 1.0
    val label: String
)

/**
 * Clean Domain Correlation Architecture
 * Grounded data visualization showing statistical relationships between life domains.
 * Node values are derived from real records; edges are passed in only when a
 * real correlation has been computed, so the graph never invents a relationship.
 */
@Composable
fun LumaConstellationCanvas(
    modifier: Modifier = Modifier,
    totalSpend: Double = 0.0,
    deepWorkHours: Float = 0f,
    thoughtCount: Int = 0,
    decisionCount: Int = 0,
    activeChapterCount: Int = 0,
    edges: List<ConstellationEdge> = emptyList(),
    onSelectRelationship: (ConstellationEdge) -> Unit = {}
) {
    val nodes = remember(totalSpend, deepWorkHours, thoughtCount, decisionCount, activeChapterCount) {
        listOf(
            ConstellationNode("money", "Money", LumaMint, LumaFormatUtils.formatRupees(totalSpend), (3.14159f * 0.1f)),
            ConstellationNode("time", "Time", LumaAmber, "%.1fh focus".format(deepWorkHours), (3.14159f * 0.55f)),
            ConstellationNode("mind", "Mind", LumaViolet, "$thoughtCount thoughts", (3.14159f * 0.95f)),
            ConstellationNode("decisions", "Decisions", LumaCoral, "$decisionCount decisions", (3.14159f * 1.4f)),
            ConstellationNode("chapters", "Chapters", LumaCyan, "$activeChapterCount active", (3.14159f * 1.8f))
        )
    }

    var selectedEdge by remember(edges) { mutableStateOf(edges.firstOrNull()) }
    val haptics = rememberLumaHaptics()
    val risoTheme = LocalRisoTheme.current
    val textMeasurer = rememberTextMeasurer()
    val nodeLabelStyle = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = risoTheme.inkColor)
    val nodeValueStyle = TextStyle(fontSize = 8.sp, color = risoTheme.inkSoftColor)

    val currentEdge = selectedEdge?.let { sel -> edges.find { it.fromId == sel.fromId && it.toId == sel.toId } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(18.dp))
            .padding(18.dp)
            .semantics {
                contentDescription = "Domain graph: five life domains ($totalSpend rupees spend, $thoughtCount thoughts) with ${edges.size} computed links"
                stateDescription = currentEdge?.label ?: "No links computed yet"
            }
            .testTag("luma_constellation_card")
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
                            .background(LumaCyan.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = LumaCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Domain Correlations",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Interactive cross-domain relationships",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "5 Domains · ${edges.size} Link${if (edges.size == 1) "" else "s"}",
                        color = LumaTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // The Clean Graph Canvas
            val borderSubtleColor = LumaBorderSubtle
            val surfaceHighlightColor = LumaSurfaceHighlight
            val surfaceElevatedColor = LumaSurfaceElevated
            val deepNavyColor = LumaDeepNavy

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(deepNavyColor)
                    .border(1.dp, borderSubtleColor, RoundedCornerShape(12.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .pointerInput(edges) {
                            detectTapGestures { offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val radius = (size.width.coerceAtMost(size.height) / 2f) * 0.70f
                                val nodePositions = nodes.associate { node ->
                                    val nx = center.x + radius * node.radiusFactor * cos(node.normalizedAngle)
                                    val ny = center.y + radius * node.radiusFactor * sin(node.normalizedAngle)
                                    node.id to Offset(nx, ny)
                                }

                                // 1. Node hit-testing: tap a domain node to inspect
                                //    its first computed link (if it has one).
                                val tappedNode = nodes.minByOrNull { node ->
                                    val pos = nodePositions[node.id] ?: center
                                    sqrt((offset.x - pos.x) * (offset.x - pos.x) + (offset.y - pos.y) * (offset.y - pos.y))
                                }
                                if (tappedNode != null) {
                                    val pos = nodePositions[tappedNode.id] ?: center
                                    val nodeDist = sqrt((offset.x - pos.x) * (offset.x - pos.x) + (offset.y - pos.y) * (offset.y - pos.y))
                                    if (nodeDist <= 28.dp.toPx()) {
                                        val incident = edges.find {
                                            it.fromId == tappedNode.id || it.toId == tappedNode.id
                                        }
                                        if (incident != null) {
                                            haptics.resonancePulse()
                                            selectedEdge = incident
                                            onSelectRelationship(incident)
                                        }
                                        return@detectTapGestures
                                    }
                                }

                                // 2. Edge midpoint hit-testing
                                var closestEdge = selectedEdge
                                var minDist = Float.MAX_VALUE

                                edges.forEach { edge ->
                                    val p1 = nodePositions[edge.fromId] ?: center
                                    val p2 = nodePositions[edge.toId] ?: center
                                    val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                                    val dist = sqrt((offset.x - mid.x) * (offset.x - mid.x) + (offset.y - mid.y) * (offset.y - mid.y))
                                    if (dist < minDist) {
                                        minDist = dist
                                        closestEdge = edge
                                    }
                                }

                                if (minDist < 120f) {
                                    haptics.resonancePulse()
                                    selectedEdge = closestEdge
                                    closestEdge?.let { onSelectRelationship(it) }
                                }
                            }
                        }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.width.coerceAtMost(size.height) / 2f) * 0.70f

                    // Subtle geometric reference guide rings
                    drawCircle(
                        color = borderSubtleColor.copy(alpha = 0.5f),
                        radius = maxRadius * 0.85f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f))
                    )

                    // Compute node positions
                    val nodePositions = nodes.associate { node ->
                        val angle = node.normalizedAngle
                        val r = maxRadius * node.radiusFactor
                        val x = center.x + r * cos(angle)
                        val y = center.y + r * sin(angle)
                        node.id to Offset(x, y)
                    }

                    // Draw connecting edges (only real, computed correlations)
                    edges.forEach { edge ->
                        val p1 = nodePositions[edge.fromId] ?: center
                        val p2 = nodePositions[edge.toId] ?: center
                        val isSelected = edge == currentEdge

                        val strokeWidth = if (isSelected) 2.5.dp.toPx() else 1.2.dp.toPx()
                        val edgeColor = if (isSelected) LumaCyan else borderSubtleColor.copy(alpha = 0.8f)

                        drawLine(
                            color = edgeColor,
                            start = p1,
                            end = p2,
                            strokeWidth = strokeWidth
                        )
                    }

                    // Center subtle anchor point
                    drawCircle(
                        color = surfaceHighlightColor,
                        radius = 4.dp.toPx(),
                        center = center
                    )

                    // Draw domain nodes + honest labels derived from real records
                    nodes.forEach { node ->
                        val pos = nodePositions[node.id] ?: center
                        val isConnectedToSelected = currentEdge?.let { edge ->
                            edge.fromId == node.id || edge.toId == node.id
                        } ?: false

                        // Outer ring if selected
                        if (isConnectedToSelected) {
                            drawCircle(
                                color = node.color.copy(alpha = 0.2f),
                                radius = 16.dp.toPx(),
                                center = pos
                            )
                        }

                        // Node disc
                        drawCircle(
                            color = surfaceElevatedColor,
                            radius = 10.dp.toPx(),
                            center = pos
                        )
                        drawCircle(
                            color = node.color,
                            radius = 10.dp.toPx(),
                            center = pos,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = node.color,
                            radius = 4.dp.toPx(),
                            center = pos
                        )

                        // Name + value label under the node
                        val nameLayout = textMeasurer.measure(node.name, nodeLabelStyle)
                        drawText(
                            nameLayout,
                            topLeft = Offset(pos.x - nameLayout.size.width / 2f, pos.y + 14.dp.toPx())
                        )
                        val valueLayout = textMeasurer.measure(node.statValue, nodeValueStyle)
                        drawText(
                            valueLayout,
                            topLeft = Offset(pos.x - valueLayout.size.width / 2f, pos.y + 25.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active Relationship Detail Card
            if (currentEdge != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.dp, LumaCyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ACTIVE RESONANCE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LumaCyan,
                                letterSpacing = 1.sp
                            )

                            Text(
                                text = "Correlation: ${(currentEdge.correlation * 100).toInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (currentEdge.correlation > 0.7f) LumaMint else LumaAmber
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = currentEdge.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = LumaTextPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Tap a node or the line between two domains. Correlations are computed on-device from your recent records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                // Honest empty state: no relationship is claimed until one is computed.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "No cross-domain links computed yet. A link appears once at least 4 recent days hold both sides of a relationship — correlations are calculated on-device from your own records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
