package com.example.ui.screens.dialogs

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PatternInsightEntity
import com.example.ui.components.DomainBadge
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

/**
 * Custom Product Pattern — Insight Deep Dive & Provenance Inspector (§36, §37)
 * Gives user complete transparent evidence and correction agency.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightDetailDialog(
    insight: PatternInsightEntity,
    onDismiss: () -> Unit,
    onSaveInsight: (Long) -> Unit,
    onDismissInsight: (Long) -> Unit,
    onCorrectInsight: (id: Long, note: String) -> Unit
) {
    var showCorrectionInput by remember { mutableStateOf(false) }
    var correctionNote by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .testTag("insight_detail_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DomainBadge(domain = insight.domain)

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_insight_detail")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = insight.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )

            Spacer(modifier = Modifier.height(20.dp))

            // The 4-Layer Decomposition Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "THE 4-LAYER INSIGHT MODEL (§12)",
                    style = MaterialTheme.typography.labelSmall,
                    color = LumaCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                LayerSection(
                    layerNumber = "LAYER 1",
                    layerType = "OBSERVED FACT",
                    description = insight.observation,
                    accent = LumaCyan,
                    badge = "Evidence"
                )

                Spacer(modifier = Modifier.height(14.dp))

                LayerSection(
                    layerNumber = "LAYER 2",
                    layerType = "DETECTED PATTERN",
                    description = insight.pattern,
                    accent = LumaMint,
                    badge = "Correlation"
                )

                Spacer(modifier = Modifier.height(14.dp))

                LayerSection(
                    layerNumber = "LAYER 3",
                    layerType = "POSSIBLE INTERPRETATION",
                    description = insight.interpretation,
                    accent = LumaViolet,
                    badge = "Hypothesis (Not Fact)"
                )

                Spacer(modifier = Modifier.height(14.dp))

                LayerSection(
                    layerNumber = "LAYER 4",
                    layerType = "OPTIONAL ACTION",
                    description = insight.optionalAction,
                    accent = LumaAmber,
                    badge = "User Agency"
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Provenance: Why am I seeing this? (§36)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurfaceElevated)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = null,
                        tint = LumaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "WHY AM I SEEING THIS? (DATA PROVENANCE)",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (insight.evidenceSummary.isNotBlank()) insight.evidenceSummary else "Calculated from authorized local cross-domain logs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LumaTextSecondary,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "• Processed strictly on-device\n• Zero data shared with third parties\n• Hypotheses are never treated as facts",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextMuted,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Correction Area (§37)
            if (!showCorrectionInput) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LumaButton(
                        text = "Save to Reflections",
                        onClick = {
                            onSaveInsight(insight.id)
                            onDismiss()
                        },
                        isPrimary = true,
                        accentColor = LumaMint,
                        modifier = Modifier.weight(1f)
                    )

                    LumaButton(
                        text = "Correct Pattern",
                        onClick = { showCorrectionInput = true },
                        isPrimary = false,
                        modifier = Modifier.weight(1f).testTag("trigger_correction_button")
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(LumaSurface)
                        .border(1.dp, LumaCoral.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Rule,
                            contentDescription = null,
                            tint = LumaCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TEACH LUMA (CORRECTION SYSTEM)",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumaCoral,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tell Luma why this pattern is inaccurate or not relevant to you. Luma will remember and calibrate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextSecondary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick correction chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickCorrectionChip("Those events are unrelated") { correctionNote = it }
                        QuickCorrectionChip("Don't show this") { correctionNote = it }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = correctionNote,
                        onValueChange = { correctionNote = it },
                        placeholder = { Text("e.g. That was an exceptional team dinner, not a recurring habit", color = LumaTextMuted, fontSize = 13.sp) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LumaCoral,
                            unfocusedBorderColor = LumaBorderSubtle,
                            focusedContainerColor = LumaDeepNavy,
                            unfocusedContainerColor = LumaDeepNavy
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("correction_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LumaButton(
                        text = "Submit Correction",
                        onClick = {
                            if (correctionNote.isNotBlank()) {
                                onCorrectInsight(insight.id, correctionNote)
                                onDismiss()
                            }
                        },
                        isPrimary = correctionNote.isNotBlank(),
                        accentColor = LumaCoral,
                        modifier = Modifier.fillMaxWidth().testTag("submit_correction_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickCorrectionChip(text: String, onSelect: (String) -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LumaSurfaceElevated)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
            .clickable { onSelect(text) }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = text, color = LumaTextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun LayerSection(
    layerNumber: String,
    layerType: String,
    description: String,
    accent: Color,
    badge: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = layerNumber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "· $layerType",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LumaTextPrimary
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(text = badge, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = LumaTextSecondary,
            lineHeight = 20.sp
        )
    }
}
