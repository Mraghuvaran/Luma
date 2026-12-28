package com.example.ui.screens.dialogs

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LumaButton
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet

/**
 * Custom Product Pattern — Decision Journal Entry (§15)
 * Prediction → Outcome → Learning loop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDecisionDialog(
    onDismiss: () -> Unit,
    onSaveDecision: (
        decision: String,
        context: String,
        whatIKnow: String,
        whatIDontKnow: String,
        expectedOutcome: String,
        confidencePercent: Int
    ) -> Unit
) {
    var decisionText by rememberSaveable { mutableStateOf("") }
    var contextText by rememberSaveable { mutableStateOf("") }
    var whatIKnow by rememberSaveable { mutableStateOf("") }
    var whatIDontKnow by rememberSaveable { mutableStateOf("") }
    var expectedOutcome by rememberSaveable { mutableStateOf("") }
    var confidence by remember { mutableFloatStateOf(75f) }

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
                .testTag("add_decision_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DECISION JOURNAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumaCoral,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Calibrate Your Prediction",
                        style = MaterialTheme.typography.titleLarge,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_add_decision")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Field: Decision
            FieldLabel(title = "THE DECISION", subtitle = "What choice are you making right now?")
            OutlinedTextField(
                value = decisionText,
                onValueChange = { decisionText = it },
                placeholder = { Text("e.g. Relocating primary focus hours to 7 AM - 11 AM", color = LumaTextMuted, fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("decision_text_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Field: Context
            FieldLabel(title = "CONTEXT", subtitle = "What pressures or environment trigger this?")
            OutlinedTextField(
                value = contextText,
                onValueChange = { contextText = it },
                placeholder = { Text("e.g. Afternoon energy drops when context-switching after calls", color = LumaTextMuted, fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Field: What I Know vs What I Don't Know
            FieldLabel(title = "WHAT I KNOW (FACTS)", subtitle = "Observable evidence currently in hand")
            OutlinedTextField(
                value = whatIKnow,
                onValueChange = { whatIKnow = it },
                placeholder = { Text("e.g. Morning blocks produce 3x higher code output", color = LumaTextMuted, fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            FieldLabel(title = "WHAT I DON'T KNOW (UNCERTAINTIES)", subtitle = "Unknowns and blindspots")
            OutlinedTextField(
                value = whatIDontKnow,
                onValueChange = { whatIDontKnow = it },
                placeholder = { Text("e.g. How team members across other timezones will adapt", color = LumaTextMuted, fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Field: Expected Outcome
            FieldLabel(title = "EXPECTED OUTCOME", subtitle = "What measurable change do you predict?")
            OutlinedTextField(
                value = expectedOutcome,
                onValueChange = { expectedOutcome = it },
                placeholder = { Text("e.g. Complete module 2 weeks early with zero evening burnout", color = LumaTextMuted, fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Confidence Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CONFIDENCE LEVEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = LumaCoral,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "${confidence.toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = confidence,
                onValueChange = { confidence = it },
                valueRange = 10f..100f,
                steps = 17,
                colors = SliderDefaults.colors(
                    thumbColor = LumaCoral,
                    activeTrackColor = LumaCoral,
                    inactiveTrackColor = LumaSurface
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            val canSave = decisionText.isNotBlank()
            LumaButton(
                text = if (canSave) "Record Decision (Calibrate)" else "Describe Decision",
                onClick = {
                    if (canSave) {
                        onSaveDecision(
                            decisionText.trim(),
                            contextText.trim(),
                            whatIKnow.trim(),
                            whatIDontKnow.trim(),
                            expectedOutcome.trim(),
                            confidence.toInt()
                        )
                    }
                },
                isPrimary = canSave,
                accentColor = LumaCoral,
                modifier = Modifier.fillMaxWidth().testTag("save_decision_button")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FieldLabel(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = LumaTextSecondary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = LumaTextMuted,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LumaCoral,
    unfocusedBorderColor = LumaBorderSubtle,
    focusedContainerColor = LumaSurface,
    unfocusedContainerColor = LumaSurface
)
