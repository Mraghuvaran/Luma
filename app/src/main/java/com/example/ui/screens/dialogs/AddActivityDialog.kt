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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LumaButton
import com.example.ui.theme.LumaAmber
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddActivityDialog(
    onDismiss: () -> Unit,
    onSaveActivity: (title: String, activityType: String, durationMinutes: Int, energyLevel: String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Deep Work") }
    var durationText by rememberSaveable { mutableStateOf("60") }
    var selectedEnergy by remember { mutableStateOf("High") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val activityTypes = listOf("Deep Work", "Meeting", "Workout", "Social", "Learning", "Rest")
    val energyLevels = listOf("High", "Neutral", "Low", "Restorative", "Draining")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumaSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(LumaAmber.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Log Time",
                            tint = LumaAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Log Time Block",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Record focus, meetings, workouts, or flow state",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumaTextMuted
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = LumaTextMuted)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Activity Title / Focus Description") },
                placeholder = { Text("e.g. Architecture Deep Work, Client Sprint Sync") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_activity_title_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaAmber,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedTextColor = LumaTextPrimary,
                    unfocusedTextColor = LumaTextPrimary,
                    focusedContainerColor = LumaDeepNavy,
                    unfocusedContainerColor = LumaDeepNavy
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Duration in minutes
            OutlinedTextField(
                value = durationText,
                onValueChange = { if (it.all { char -> char.isDigit() }) durationText = it },
                label = { Text("Duration (Minutes)") },
                placeholder = { Text("e.g. 60") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_activity_duration_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaAmber,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedTextColor = LumaTextPrimary,
                    unfocusedTextColor = LumaTextPrimary,
                    focusedContainerColor = LumaDeepNavy,
                    unfocusedContainerColor = LumaDeepNavy
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Activity Type Selector
            Text(
                text = "ACTIVITY DOMAIN",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activityTypes.take(3).forEach { type ->
                    val isSelected = selectedType == type
                    Surface(
                        onClick = { selectedType = type },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) LumaAmber.copy(alpha = 0.2f) else LumaSurfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) LumaAmber else LumaBorderSubtle
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = type,
                            color = if (isSelected) LumaAmber else LumaTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activityTypes.drop(3).forEach { type ->
                    val isSelected = selectedType == type
                    Surface(
                        onClick = { selectedType = type },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) LumaAmber.copy(alpha = 0.2f) else LumaSurfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) LumaAmber else LumaBorderSubtle
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = type,
                            color = if (isSelected) LumaAmber else LumaTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Energy Level
            Text(
                text = "ENERGY FLOW",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                energyLevels.forEach { energy ->
                    val isSelected = selectedEnergy == energy
                    Surface(
                        onClick = { selectedEnergy = energy },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) LumaCyan.copy(alpha = 0.2f) else LumaSurfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) LumaCyan else LumaBorderSubtle
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = energy,
                            color = if (isSelected) LumaCyan else LumaTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(vertical = 6.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Submit Button
            val durationInt = durationText.toIntOrNull() ?: 0
            val isValid = title.isNotBlank() && durationInt > 0

            LumaButton(
                text = "Save Time Block",
                onClick = {
                    if (isValid) {
                        onSaveActivity(title.trim(), selectedType, durationInt, selectedEnergy)
                    }
                },
                isPrimary = true,
                accentColor = LumaAmber,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_add_activity_button")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
