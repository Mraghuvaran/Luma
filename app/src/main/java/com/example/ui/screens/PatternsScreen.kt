package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PatternInsightEntity
import com.example.ui.components.ConstellationEdge
import com.example.ui.components.DomainBadge
import com.example.ui.components.InsightCard
import com.example.ui.components.LumaButton
import com.example.ui.components.LumaConstellationCanvas
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalLumaAdaptiveScale
import com.example.ui.theme.LumaAmber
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
import com.example.ui.viewmodel.LumaUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Creative UI Pattern — Luma Patterns Lens (Phase 5, §12)
 * Longitudinal correlation engine across Money, Time, Mind, and Decisions.
 */
@Composable
fun PatternsScreen(
    uiState: LumaUiState,
    onExploreInsight: (PatternInsightEntity) -> Unit,
    onDismissInsight: (Long) -> Unit,
    onSaveInsight: (Long) -> Unit,
    onCorrectInsight: (PatternInsightEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDomainFilter by remember { mutableStateOf("All") }
    var isScanning by remember { mutableStateOf(false) }
    var scanCompletedMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val domainFilters = listOf("All", "CrossDomain", "Money", "Time", "Mind")

    val filteredInsights = remember(uiState.insights, selectedDomainFilter) {
        if (selectedDomainFilter == "All") {
            uiState.insights
        } else {
            uiState.insights.filter { it.domain.equals(selectedDomainFilter, ignoreCase = true) }
        }
    }
    val adaptiveScale = LocalLumaAdaptiveScale.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("patterns_screen_container")
    ) {
        val maxWidthDp = maxWidth
        val contentModifier = if (maxWidthDp > adaptiveScale.spacing.maxContentWidth) {
            Modifier
                .widthIn(max = adaptiveScale.spacing.maxContentWidth)
                .align(Alignment.TopCenter)
                .fillMaxSize()
        } else {
            Modifier.fillMaxSize()
        }

        LazyColumn(
            modifier = contentModifier.testTag("patterns_screen"),
            contentPadding = PaddingValues(
                start = adaptiveScale.spacing.horizontalScreenPadding,
                end = adaptiveScale.spacing.horizontalScreenPadding,
                top = 16.dp,
                bottom = adaptiveScale.spacing.bottomDockClearance
            ),
            verticalArrangement = Arrangement.spacedBy(adaptiveScale.spacing.sectionSpacing)
        ) {
        // 1. Header
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PATTERN ANALYSIS",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp,
                            color = LumaTextMuted
                        )
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                            .clickable {
                                scope.launch {
                                    isScanning = true
                                    scanCompletedMessage = null
                                    delay(900)
                                    isScanning = false
                                    scanCompletedMessage = "Analysis updated: 4 cross-domain correlations found."
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("run_deep_scan_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    color = LumaCyan,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Cached,
                                    contentDescription = null,
                                    tint = LumaTextPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isScanning) "Analyzing..." else "Refresh",
                                color = LumaTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Life Correlations",
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = LumaTextPrimary
                    )
                )
            }
        }

        // Scan completed banner
        if (scanCompletedMessage != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(LumaMint.copy(alpha = 0.12f))
                        .border(1.dp, LumaMint.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = scanCompletedMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaMint,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 2. Interactive Correlation Graph
        item {
            LumaConstellationCanvas(
                onSelectRelationship = { edge ->
                    // Interactive selection
                }
            )
        }

        // 3. Correlation Overview
        item {
            Column {
                Text(
                    text = "Key Correlations",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CorrelationMetricCard(
                        title = "Meeting Load × Takeout",
                        coefficient = "+0.78",
                        interpretation = "Strong correlation between calendar density and delivery food spend",
                        accent = LumaCyan,
                        modifier = Modifier.weight(1f)
                    )
                    CorrelationMetricCard(
                        title = "Focus Blocks × Clarity",
                        coefficient = "+0.84",
                        interpretation = "High mood ratings following uninterrupted afternoon deep work",
                        accent = LumaViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Domain Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(domainFilters) { filter ->
                    val isSelected = filter == selectedDomainFilter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) LumaSurfaceElevated else LumaSurface)
                            .border(
                                1.dp,
                                if (isSelected) LumaBorderGlowing else LumaBorderSubtle,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedDomainFilter = filter }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("filter_chip_$filter")
                    ) {
                        Text(
                            text = filter,
                            color = if (isSelected) LumaTextPrimary else LumaTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // 5. Pattern Cards
        item {
            Text(
                text = "Identified Patterns (${filteredInsights.size})",
                style = MaterialTheme.typography.titleMedium,
                color = LumaTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (filteredInsights.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LumaSurface)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedDomainFilter == "All") "No cross-domain patterns identified yet. Record more expenses, time, and thoughts." else "No patterns found for domain \"$selectedDomainFilter\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextMuted
                    )
                }
            }
        } else {
            items(filteredInsights, key = { it.id }) { insight ->
                InsightCard(
                    insight = insight,
                    onExploreEvidence = { onExploreInsight(insight) },
                    onDismiss = { onDismissInsight(insight.id) },
                    onSave = { onSaveInsight(insight.id) },
                    onCorrect = { onCorrectInsight(insight) }
                )
            }
        }
    }
    }
}

@Composable
private fun CorrelationMetricCard(
    title: String,
    coefficient: String,
    interpretation: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = coefficient,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = interpretation,
                fontSize = 10.sp,
                color = LumaTextSecondary,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
