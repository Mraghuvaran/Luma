package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PatternInsightEntity
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet

/**
 * Custom Product Pattern — "I Noticed Something" Insight Card
 * Adheres strictly to the 4-layer model (§12):
 * 1. Observation (Fact)
 * 2. Pattern (Detected relationship)
 * 3. Interpretation (Possible hypothesis)
 * 4. Optional Action (User exploration)
 */
@Composable
fun InsightCard(
    insight: PatternInsightEntity,
    onExploreEvidence: (PatternInsightEntity) -> Unit,
    onDismiss: (Long) -> Unit,
    onSave: (Long) -> Unit,
    onCorrect: (PatternInsightEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .padding(16.dp)
            .testTag("insight_card_${insight.id}")
    ) {
        Column {
            // Header Row: Badge & Domain & Dismiss
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(LumaCyan, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pattern Insight",
                        style = MaterialTheme.typography.labelMedium,
                        color = LumaCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    DomainBadge(domain = insight.domain)
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { onDismiss(insight.id) },
                        modifier = Modifier.size(44.dp).testTag("dismiss_insight_${insight.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss insight",
                            tint = LumaTextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Insight Title (Pattern / Core observation)
            Text(
                text = insight.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Observation preview (Observed Fact)
            Text(
                text = insight.pattern,
                style = MaterialTheme.typography.bodyMedium,
                color = LumaTextSecondary,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Progressive disclosure: 4-layer inspection
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    // Layer 1: Observation (Fact)
                    LayerItem(
                        label = "1. Observed fact",
                        content = insight.observation,
                        accent = LumaCyan
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Layer 2: Pattern (Relationship)
                    LayerItem(
                        label = "2. Detected pattern",
                        content = insight.pattern,
                        accent = LumaMint
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Layer 3: Possible Interpretation (Hypothesis)
                    LayerItem(
                        label = "3. Possible interpretation",
                        content = insight.interpretation,
                        accent = LumaViolet
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Layer 4: Optional Action (User Exploration)
                    LayerItem(
                        label = "4. Suggested step",
                        content = insight.optionalAction,
                        accent = LumaAmber
                    )

                    if (insight.evidenceSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurfaceElevated)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = LumaCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Evidence: ${insight.evidenceSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LumaTextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Row: Expand / Explore / Save / Correct
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Toggle layers
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isExpanded = !isExpanded }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isExpanded) "Hide 4 Layers" else "Inspect 4 Layers",
                        style = MaterialTheme.typography.labelMedium,
                        color = LumaCyan,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = LumaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Correct button (§37)
                    IconButton(
                        onClick = { onCorrect(insight) },
                        modifier = Modifier.size(44.dp).testTag("correct_insight_${insight.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Correct pattern",
                            tint = LumaTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Save button
                    IconButton(
                        onClick = { onSave(insight.id) },
                        modifier = Modifier.size(44.dp).testTag("save_insight_${insight.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "Save to reflection",
                            tint = if (insight.status == "SAVED") LumaMint else LumaTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Explore button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable { onExploreEvidence(insight) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("explore_insight_${insight.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Explore",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = LumaTextPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = LumaCyan,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerItem(
    label: String,
    content: String,
    accent: Color
) {
    Column {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = content,
            fontSize = 12.sp,
            color = LumaTextPrimary,
            lineHeight = 17.sp
        )
    }
}
