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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LifeChapterEntity
import com.example.ui.components.LumaButton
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

/**
 * Creative UI Pattern — Add Life Chapter (Phase 7, §14)
 * Allows users to delineate meaningful life chapters, themes, and intentions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddChapterDialog(
    onDismiss: () -> Unit,
    onSaveChapter: (LifeChapterEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf("Cyan") }

    val tones = listOf("Cyan", "Violet", "Mint", "Amber", "Coral")
    val toneColors = mapOf(
        "Cyan" to LumaCyan,
        "Violet" to LumaViolet,
        "Mint" to LumaMint,
        "Amber" to LumaAmber,
        "Coral" to LumaCoral
    )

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
                .testTag("add_chapter_sheet")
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(LumaMint.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            tint = LumaMint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "LIFE CHAPTERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumaMint,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Begin New Life Chapter",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_add_chapter")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Title Field
            Text(
                text = "CHAPTER TITLE",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("e.g. The Deep Craft Era, The Nomad Odyssey", color = LumaTextMuted) },
                modifier = Modifier.fillMaxWidth().testTag("chapter_title_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaMint,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedTextColor = LumaTextPrimary,
                    unfocusedTextColor = LumaTextPrimary,
                    focusedContainerColor = LumaSurface,
                    unfocusedContainerColor = LumaSurface
                ),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Description / Intent
            Text(
                text = "ERA INTENTION & GUIDING THEME",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("What is this season of life fundamentally about?", color = LumaTextMuted) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("chapter_description_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaMint,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedTextColor = LumaTextPrimary,
                    unfocusedTextColor = LumaTextPrimary,
                    focusedContainerColor = LumaSurface,
                    unfocusedContainerColor = LumaSurface
                ),
                shape = RoundedCornerShape(12.dp),
                maxLines = 4
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Tone Selector
            Text(
                text = "CHAPTER AURA",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tones.forEach { tone ->
                    val color = toneColors[tone] ?: LumaCyan
                    val isSelected = tone == selectedTone
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) color.copy(alpha = 0.2f) else LumaSurface)
                            .border(
                                1.5.dp,
                                if (isSelected) color else LumaBorderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedTone = tone }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tone,
                            color = if (isSelected) color else LumaTextMuted,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Save Button
            LumaButton(
                text = "Activate New Chapter",
                onClick = {
                    if (title.isNotBlank()) {
                        onSaveChapter(
                            LifeChapterEntity(
                                title = title.trim(),
                                description = description.trim(),
                                startDate = System.currentTimeMillis(),
                                endDate = null,
                                accentTone = selectedTone
                            )
                        )
                    }
                },
                isEnabled = title.isNotBlank(),
                accentColor = LumaMint,
                modifier = Modifier.testTag("save_chapter_button")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
