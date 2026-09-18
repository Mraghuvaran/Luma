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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LumaDao
import com.example.data.model.PatternInsightEntity
import com.example.service.InputCategory
import com.example.ui.components.AgentQuerySection
import com.example.ui.components.EditorialHairline
import com.example.ui.components.EditorialLedgerRow
import com.example.ui.components.EditorialNaturalLanguageBar
import com.example.ui.components.EditorialPatternCallout
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.EditorialStatDisplay
import com.example.ui.components.EditorialThoughtItem
import com.example.ui.components.LumaRhythmCanvas
import com.example.ui.components.rememberLumaHaptics
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalLumaAdaptiveScale
import com.example.ui.theme.LumaAmber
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
import com.example.ui.theme.LumaViolet
import com.example.ui.viewmodel.LumaUiState
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Minimalist, Editorial Dashboard for Luma OS.
 * High-typography focus, literary monospace and serif typography,
 * zero elevated plastic cards, real-time natural language filing,
 * and satisfying tactile haptic feedback.
 */
@Composable
fun HomeScreen(
    uiState: LumaUiState,
    onExploreInsight: (PatternInsightEntity) -> Unit,
    onDismissInsight: (Long) -> Unit,
    onSaveInsight: (Long) -> Unit,
    onCorrectInsight: (PatternInsightEntity) -> Unit,
    onOpenAddExpense: () -> Unit,
    onNavigateToMirror: () -> Unit,
    modifier: Modifier = Modifier,
    dao: LumaDao? = null,
    onFileNaturalLanguageInput: ((String, (Boolean, InputCategory, String) -> Unit) -> Unit)? = null,
    onPredictCategory: ((String) -> InputCategory)? = null,
    onOpenGeminiStudio: ((Int) -> Unit)? = null
) {
    val adaptiveScale = LocalLumaAdaptiveScale.current
    val haptics = rememberLumaHaptics()
    var naturalLanguageQuery by remember { mutableStateOf("") }
    var isSubmittingQuery by remember { mutableStateOf(false) }
    var userStatusMessage by remember { mutableStateOf<String?>(null) }

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Morning"
        hour < 17 -> "Afternoon"
        else -> "Evening"
    }

    val todayFormatted = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }

    val currencyFormat = remember {
        val f = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        f.maximumFractionDigits = 0
        f
    }

    val predictedCategory = remember(naturalLanguageQuery) {
        if (naturalLanguageQuery.isNotBlank() && onPredictCategory != null) {
            onPredictCategory(naturalLanguageQuery)
        } else {
            null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("luma_home_screen_container")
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
            modifier = contentModifier.testTag("luma_home_screen"),
            contentPadding = PaddingValues(
                start = adaptiveScale.spacing.horizontalScreenPadding,
                end = adaptiveScale.spacing.horizontalScreenPadding,
                top = 16.dp,
                bottom = adaptiveScale.spacing.bottomDockClearance
            ),
            verticalArrangement = Arrangement.spacedBy(adaptiveScale.spacing.sectionSpacing)
        ) {
            // 1. Editorial Header Banner
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = todayFormatted.uppercase(),
                                style = TextStyle(
                                    fontFamily = EditorialMonoFontFamily,
                                    fontSize = adaptiveScale.typography.statLabel,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.1.sp,
                                    color = LumaTextMuted
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Luma Monograph",
                                style = TextStyle(
                                    fontFamily = EditorialSerifFontFamily,
                                    fontSize = adaptiveScale.typography.displayHero,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LumaTextPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Good $greeting · Sovereign OS",
                                style = TextStyle(
                                    fontFamily = EditorialSansFontFamily,
                                    fontSize = adaptiveScale.typography.bodyRegular,
                                    color = LumaTextSecondary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                    Spacer(modifier = Modifier.width(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Gemini Intelligence Studio Pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaCyan.copy(alpha = 0.15f))
                                .border(1.dp, LumaCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptics.tick()
                                        onOpenGeminiStudio?.invoke(0)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("home_open_gemini_studio_pill"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Gemini Studio",
                                tint = LumaCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Gemini Studio",
                                style = TextStyle(
                                    fontFamily = EditorialMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LumaCyan
                                ),
                                maxLines = 1
                            )
                        }

                        // Private On-device Pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurfaceElevated)
                                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptics.tick()
                                        onNavigateToMirror()
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "On-device security",
                                tint = LumaMint,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Vault",
                                style = TextStyle(
                                    fontFamily = EditorialMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = LumaTextSecondary
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                EditorialHairline()
            }
        }

        // 2. Natural Language Parsing Command Bar
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                EditorialNaturalLanguageBar(
                    query = naturalLanguageQuery,
                    onQueryChange = { naturalLanguageQuery = it },
                    onCategorizeAndSubmit = { rawInput ->
                        if (onFileNaturalLanguageInput != null) {
                            isSubmittingQuery = true
                            onFileNaturalLanguageInput(rawInput) { success, category, message ->
                                isSubmittingQuery = false
                                if (success) {
                                    naturalLanguageQuery = ""
                                    userStatusMessage = message
                                } else {
                                    userStatusMessage = message
                                }
                            }
                        }
                    },
                    isSubmitting = isSubmittingQuery,
                    predictedCategory = predictedCategory
                )

                // Feedback message toast
                AnimatedVisibility(visible = userStatusMessage != null) {
                    userStatusMessage?.let { msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "✓ $msg",
                                style = TextStyle(
                                    fontFamily = EditorialMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = LumaMint
                                )
                            )
                            Text(
                                text = "✕",
                                style = TextStyle(
                                    fontFamily = EditorialMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = LumaTextMuted
                                ),
                                modifier = Modifier.clickable {
                                    haptics.tick()
                                    userStatusMessage = null
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Autonomous ADK Agent Interactive Section
        if (dao != null) {
            item {
                AgentQuerySection(
                    dao = dao,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Section 01: Daily Synthesis (from Room DailyPatternEntity)
        item {
            val pattern = uiState.latestDailyPattern
            EditorialSectionHeader(
                number = "01",
                title = "Daily Synthesis",
                subtitle = "Algorithmic correlation across financial, cognitive, and temporal signals"
            )

            if (pattern != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = "“${pattern.narrativeSynthesis.ifBlank { "Balanced cadence across domain flows." }}”",
                        style = TextStyle(
                            fontFamily = EditorialSerifFontFamily,
                            fontSize = 20.sp,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 27.sp,
                            color = LumaTextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(adaptiveScale.spacing.statGap)
                    ) {
                        EditorialStatDisplay(
                            label = "Financial Delta",
                            value = "${if (pattern.netFinancialDelta >= 0) "+" else ""}₹${String.format(Locale.US, "%.0f", pattern.netFinancialDelta)}",
                            accentColor = if (pattern.netFinancialDelta < -3000) LumaAmber else LumaMint,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        EditorialStatDisplay(
                            label = "Deep Work",
                            value = "${pattern.deepWorkMinutes}m",
                            accentColor = LumaCyan,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        EditorialStatDisplay(
                            label = "Energy Flow",
                            value = pattern.predominantEnergy,
                            accentColor = LumaViolet,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    EditorialHairline(color = LumaBorderSubtle.copy(alpha = 0.5f))
                }
            } else {
                Text(
                    text = "Awaiting evening signal ingestion to synthesize daily cross-domain rhythms.",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = adaptiveScale.typography.bodyRegular,
                        color = LumaTextMuted
                    )
                )
            }
        }

        // 4. Section 02: Financial Environment
        item {
            EditorialSectionHeader(
                number = "02",
                title = "Financial Environment",
                subtitle = "Tabular liquidity and weekly burn velocity",
                action = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    haptics.tick()
                                    onOpenAddExpense()
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+ Log Line Item",
                            style = TextStyle(
                                fontFamily = EditorialMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = LumaCyan
                            )
                        )
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(adaptiveScale.spacing.statGap)
            ) {
                EditorialStatDisplay(
                    label = "Net Liquidity",
                    value = currencyFormat.format(uiState.currentBalance.toInt()),
                    deltaNote = "State: Calm / Predictable",
                    accentColor = LumaTextPrimary,
                    valueFontSize = adaptiveScale.typography.statFigure,
                    modifier = Modifier.weight(1f)
                )
                EditorialStatDisplay(
                    label = "7-Day Velocity",
                    value = currencyFormat.format(uiState.weekExpenses.toInt()),
                    deltaNote = "Across Food, Transit, Work",
                    accentColor = LumaMint,
                    valueFontSize = adaptiveScale.typography.statFigure,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Section 03: Noticed Patterns & Hypotheses
        item {
            EditorialSectionHeader(
                number = "03",
                title = "Noticed Patterns",
                subtitle = "${uiState.insights.size} active hypotheses awaiting confirmation"
            )
        }

        if (uiState.insights.isEmpty()) {
            item {
                Text(
                    text = "No anomalous cross-domain patterns identified in this cycle.",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 13.sp,
                        color = LumaTextMuted
                    ),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(uiState.insights.take(3), key = { it.id }) { insight ->
                EditorialPatternCallout(
                    title = insight.title,
                    observation = insight.observation,
                    hypothesis = insight.interpretation,
                    domain = insight.domain,
                    confidenceScore = 0.89f,
                    onExploreAction = { onExploreInsight(insight) }
                )
            }
        }

        // 6. Section 04: Temporal Rhythm
        item {
            EditorialSectionHeader(
                number = "04",
                title = "Temporal Rhythm",
                subtitle = "Energy and spending frequency over seven days"
            )
            Spacer(modifier = Modifier.height(6.dp))
            LumaRhythmCanvas(points = uiState.rhythmPoints)
        }

        // 7. Section 05: The Ledger (Recent Line Items)
        item {
            EditorialSectionHeader(
                number = "05",
                title = "Recent Ledger",
                subtitle = "Direct chronological transactions without card packaging"
            )
        }

        items(uiState.expenses.take(4), key = { "ledger_${it.id}" }) { exp ->
            EditorialLedgerRow(
                amount = exp.amount,
                isIncome = exp.isIncome,
                title = exp.contextNote.ifBlank { exp.category },
                subtitle = exp.connectedSource,
                timestamp = exp.timestamp,
                category = exp.category
            )
        }

        // 8. Section 06: Cognitive Reflections (Thoughts)
        if (uiState.thoughts.isNotEmpty()) {
            item {
                EditorialSectionHeader(
                    number = "06",
                    title = "Reflective Notes",
                    subtitle = "Literary pull-quotes captured from the thought garden"
                )
            }

            items(uiState.thoughts.take(2), key = { "thought_${it.id}" }) { tht ->
                EditorialThoughtItem(thought = tht)
            }
        }
    }
    }
}
