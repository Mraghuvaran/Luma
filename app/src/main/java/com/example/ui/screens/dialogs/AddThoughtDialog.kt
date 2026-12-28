package com.example.ui.screens.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LumaButton
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet

/**
 * Custom Product Pattern — Thought Garden Capture
 * Rapid thought, reflection, idea, or voice note entry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddThoughtDialog(
    onDismiss: () -> Unit,
    onSaveThought: (content: String, thoughtType: String, tags: String) -> Unit
) {
    var content by rememberSaveable { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Idea") }
    var tagsInput by rememberSaveable { mutableStateOf("") }

    val types = listOf("Idea", "Reflection", "Note", "Voice Memo")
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
                .navigationBarsPadding()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
                .testTag("add_thought_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "THOUGHT GARDEN",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumaViolet,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Plant a Thought or Idea",
                        style = MaterialTheme.typography.titleLarge,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_add_thought")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Type selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                types.forEach { type ->
                    val isSelected = type == selectedType
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) LumaViolet.copy(alpha = 0.2f) else LumaSurface)
                            .border(
                                1.dp,
                                if (isSelected) LumaViolet else LumaBorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedType = type }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = type,
                            color = if (isSelected) LumaViolet else LumaTextPrimary,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main input
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = {
                    Text(
                        "What is occupying your mind? Unpack the observation, connection, or concept...",
                        color = LumaTextMuted,
                        fontSize = 14.sp
                    )
                },
                minLines = 4,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaViolet,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedContainerColor = LumaSurface,
                    unfocusedContainerColor = LumaSurface
                ),
                modifier = Modifier.fillMaxWidth().testTag("thought_content_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Tags input
            OutlinedTextField(
                value = tagsInput,
                onValueChange = { tagsInput = it },
                placeholder = {
                    Text("Tags (e.g. Personal Project, Architecture, Health)", color = LumaTextMuted, fontSize = 13.sp)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaViolet,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedContainerColor = LumaSurface,
                    unfocusedContainerColor = LumaSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            val canSave = content.isNotBlank()
            LumaButton(
                text = if (canSave) "Save Thought" else "Write Something",
                onClick = {
                    if (canSave) {
                        onSaveThought(content.trim(), selectedType, tagsInput.trim())
                    }
                },
                isPrimary = canSave,
                accentColor = LumaViolet,
                modifier = Modifier.fillMaxWidth().testTag("save_thought_button")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
