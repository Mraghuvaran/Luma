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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DecisionEntity
import com.example.data.model.ThoughtEntity
import com.example.ui.components.DecisionCalibrationCanvas
import com.example.ui.components.LumaButton
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalLumaAdaptiveScale
import com.example.ui.theme.LumaAmber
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Luma Mind Experience (§7 Stage 3 & 6, §15)
 * Combines the Thought Garden and Decision Journal (Prediction → Outcome → Learning loop).
 */
@Composable
fun MindScreen(
    uiState: LumaUiState,
    onOpenAddThought: () -> Unit,
    onOpenAddDecision: () -> Unit,
    onResolveDecision: (id: Long, actualOutcome: String, reflectionText: String) -> Unit,
    onOpenIntegrationsHub: () -> Unit = {},
    onInspectThought: ((ThoughtEntity) -> Unit)? = null,
    onInspectDecision: ((DecisionEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedMindTab by remember { mutableIntStateOf(0) } // 0 = Thoughts, 1 = Decisions
    var decisionToResolve by remember { mutableStateOf<DecisionEntity?>(null) }
    val adaptiveScale = LocalLumaAdaptiveScale.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("luma_mind_screen_container")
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
            modifier = contentModifier.testTag("luma_mind_screen"),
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
                        text = "INTROSPECTION",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp,
                            color = LumaTextMuted
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurfaceElevated)
                                .border(1.dp, LumaViolet.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenIntegrationsHub)
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("mind_notes_conduit_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = LumaViolet,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Notes Ingest",
                                    color = LumaViolet,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LumaButton(
                            text = if (selectedMindTab == 0) "+ Log" else "+ New",
                            onClick = if (selectedMindTab == 0) onOpenAddThought else onOpenAddDecision,
                            isPrimary = true,
                            accentColor = if (selectedMindTab == 0) LumaViolet else LumaCoral,
                            modifier = Modifier.testTag("mind_add_button")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Mind & Decisions",
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = LumaTextPrimary
                    )
                )
            }
        }

        // 2. Tab Selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(4.dp)
            ) {
                MindTabPill(
                    title = "Thoughts (${uiState.thoughts.size})",
                    isSelected = selectedMindTab == 0,
                    onClick = { selectedMindTab = 0 },
                    activeColor = LumaViolet,
                    modifier = Modifier.weight(1f)
                )

                MindTabPill(
                    title = "Decisions (${uiState.decisions.size})",
                    isSelected = selectedMindTab == 1,
                    onClick = { selectedMindTab = 1 },
                    activeColor = LumaCoral,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (selectedMindTab == 0) {
            // === THOUGHT GARDEN ===
            item {
                Text(
                    text = "Recurring Themes",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(LumaSurface)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = LumaViolet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Active Theme",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = LumaTextPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Themes cluster around the tags you attach to your thoughts — tag consistently and the recurring threads become visible here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LumaTextSecondary,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            item {
                Text(
                    text = "All Thoughts",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (uiState.thoughts.isEmpty()) {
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
                            text = "No thoughts captured in this garden yet. Tap + Log to record an observation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextMuted
                        )
                    }
                }
            } else {
                items(uiState.thoughts, key = { it.id }) { thought ->
                    ThoughtCard(
                        thought = thought,
                        onClick = { onInspectThought?.invoke(thought) }
                    )
                }
            }

        } else {
            // === DECISION JOURNAL ===
            item {
                DecisionCalibrationCanvas(decisions = uiState.decisions)
            }

            item {
                Text(
                    text = "Decision Journal",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (uiState.decisions.isEmpty()) {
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
                            text = "No calibration decisions logged yet. Tap + New to log a predictive fork.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextMuted
                        )
                    }
                }
            } else {
                items(uiState.decisions, key = { it.id }) { decision ->
                    DecisionCard(
                        decision = decision,
                        onResolveClick = { decisionToResolve = decision },
                        onCardClick = { onInspectDecision?.invoke(decision) }
                    )
                }
            }
        }
    }
    }

    // Resolve Decision Dialog
    decisionToResolve?.let { decision ->
        ResolveDecisionDialog(
            decision = decision,
            onDismiss = { decisionToResolve = null },
            onConfirmResolve = { outcome, reflection ->
                onResolveDecision(decision.id, outcome, reflection)
                decisionToResolve = null
            }
        )
    }
}

@Composable
private fun MindTabPill(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) activeColor.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) activeColor else LumaTextMuted
        )
    }
}

@Composable
private fun ThoughtCard(
    thought: ThoughtEntity,
    onClick: (() -> Unit)? = null
) {
    val dateFormat = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
    val formattedDate = dateFormat.format(Date(thought.timestamp))

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(18.dp))
            .then(clickMod)
            .padding(16.dp)
            .testTag("thought_card_${thought.id}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LumaViolet.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = thought.thoughtType.uppercase(),
                        color = LumaViolet,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextMuted,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = thought.content,
                style = MaterialTheme.typography.bodyLarge,
                color = LumaTextPrimary,
                lineHeight = 22.sp
            )

            if (thought.tags.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Tags: ${thought.tags}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun DecisionCard(
    decision: DecisionEntity,
    onResolveClick: () -> Unit,
    onCardClick: (() -> Unit)? = null
) {
    val clickMod = if (onCardClick != null) {
        Modifier.clickable(onClick = onCardClick)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LumaSurface)
            .border(
                1.dp,
                if (decision.isResolved) LumaMint.copy(alpha = 0.35f) else LumaCoral.copy(alpha = 0.35f),
                RoundedCornerShape(20.dp)
            )
            .then(clickMod)
            .padding(18.dp)
            .testTag("decision_card_${decision.id}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (decision.isResolved) LumaMint.copy(alpha = 0.15f) else LumaCoral.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (decision.isResolved) "RESOLVED & LEARNED" else "PREDICTION PENDING",
                        color = if (decision.isResolved) LumaMint else LumaCoral,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Text(
                    text = "Confidence: ${decision.confidencePercent}%",
                    color = LumaTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = decision.decisionText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (decision.contextText.isNotBlank()) {
                Text(
                    text = "Context: ${decision.contextText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = "Predicted: ${decision.expectedOutcome}",
                style = MaterialTheme.typography.bodySmall,
                color = LumaCyan,
                fontWeight = FontWeight.Medium
            )

            // Resolved outcome & reflection
            if (decision.isResolved) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumaSurfaceElevated)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "ACTUAL OUTCOME:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LumaMint
                    )
                    Text(
                        text = decision.actualOutcome,
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextPrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "LEARNING REFLECTION:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LumaViolet
                    )
                    Text(
                        text = decision.reflectionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextSecondary
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaCoral.copy(alpha = 0.15f))
                            .border(1.dp, LumaCoral.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = onResolveClick
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Record Outcome & Learning →",
                            color = LumaCoral,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResolveDecisionDialog(
    decision: DecisionEntity,
    onDismiss: () -> Unit,
    onConfirmResolve: (actualOutcome: String, reflectionText: String) -> Unit
) {
    var actualOutcome by remember { mutableStateOf("") }
    var reflectionText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LumaDeepNavy,
        title = {
            Text(
                text = "Record Decision Learning",
                color = LumaTextPrimary,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column {
                Text(
                    text = "Decision: ${decision.decisionText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = actualOutcome,
                    onValueChange = { actualOutcome = it },
                    placeholder = { Text("What actually happened?", color = LumaTextMuted, fontSize = 13.sp) },
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = LumaTextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumaMint,
                        unfocusedBorderColor = LumaBorderSubtle,
                        focusedContainerColor = LumaSurface,
                        unfocusedContainerColor = LumaSurface
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("actual_outcome_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = reflectionText,
                    onValueChange = { reflectionText = it },
                    placeholder = { Text("What did you learn about your prediction?", color = LumaTextMuted, fontSize = 13.sp) },
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = LumaTextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumaMint,
                        unfocusedBorderColor = LumaBorderSubtle,
                        focusedContainerColor = LumaSurface,
                        unfocusedContainerColor = LumaSurface
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("reflection_text_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (actualOutcome.isNotBlank()) {
                        onConfirmResolve(actualOutcome.trim(), reflectionText.trim())
                    }
                }
            ) {
                Text("Complete Loop", color = LumaMint, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LumaTextMuted)
            }
        }
    )
}
