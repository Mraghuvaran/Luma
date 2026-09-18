package com.example.ui.screens.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.RisoButton
import com.example.ui.components.RisoCard
import com.example.ui.components.RisoChip
import com.example.ui.components.RisoHalftoneScreen
import com.example.ui.components.RisoMisregisterCard
import com.example.ui.components.RisoRule
import com.example.ui.components.rememberLumaHaptics
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.RisoBlue
import com.example.ui.theme.RisoCard
import com.example.ui.theme.RisoExpense
import com.example.ui.theme.RisoGreen
import com.example.ui.theme.RisoIncome
import com.example.ui.theme.RisoInk
import com.example.ui.theme.RisoInkSoft
import com.example.ui.theme.RisoOrange
import com.example.ui.theme.RisoPaper
import com.example.ui.theme.RisoPaperLight
import com.example.ui.theme.RisoPaperNewsprint
import com.example.ui.theme.RisoPaperWarm
import com.example.ui.theme.RisoPink
import com.example.ui.theme.RisoSlate
import com.example.ui.theme.RisoTeal
import com.example.ui.theme.RisoViolet
import com.example.ui.theme.RisoYellow

/**
 * Interactive Riso Print Design Spec & Dial Studio
 * Displays the complete physical print design system, color swatches,
 * technique specimens, design rationale, and interactive tuning dials.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RisoDesignSpecDialog(
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val risoTheme = LocalRisoTheme.current
    val haptics = rememberLumaHaptics()
    var selectedTab by remember { mutableStateOf(0) } // 0 = Specimen & Spec, 1 = Live Dials, 2 = Philosophy

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = risoTheme.paperColor,
        contentColor = risoTheme.inkColor,
        dragHandle = null,
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .testTag("riso_design_spec_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(risoTheme.primaryAccent)
                                .border(1.5.dp, RisoInk)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "RISO PRINT",
                            style = TextStyle(
                                fontFamily = EditorialSansFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp,
                                color = risoTheme.inkColor
                            )
                        )
                    }
                    Text(
                        text = "DESIGN SYSTEM & DIALS SPEC",
                        style = TextStyle(
                            fontFamily = EditorialSansFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp,
                            color = risoTheme.inkSoftColor
                        )
                    )
                }

                IconButton(
                    onClick = {
                        haptics.tick()
                        onDismissRequest()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = risoTheme.inkColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            RisoRule()
            Spacer(modifier = Modifier.height(12.dp))

            // Navigation Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabButton(
                    label = "Specimen",
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                TabButton(
                    label = "Live Dials",
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                TabButton(
                    label = "Philosophy",
                    isSelected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            when (selectedTab) {
                0 -> SpecimenView()
                1 -> LiveDialsView()
                2 -> PhilosophyView()
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun TabButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val risoTheme = LocalRisoTheme.current
    val haptics = rememberLumaHaptics()
    val bg = if (isSelected) risoTheme.primaryAccent else risoTheme.cardColor
    val textCol = if (isSelected) RisoInk else risoTheme.inkSoftColor

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(2.dp, RisoInk, RoundedCornerShape(4.dp))
            .clickable {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                color = textCol
            )
        )
    }
}

/**
 * 1. Specimen View
 */
@Composable
private fun SpecimenView() {
    val risoTheme = LocalRisoTheme.current

    Column(modifier = Modifier.fillMaxWidth()) {
        // Paper & Ink Swatches
        SpecHeader("Stock & Ink")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorSwatchCard("Paper", RisoPaper, "#F5F1E8", Modifier.weight(1f))
            ColorSwatchCard("Card", RisoCard, "#FDFBF6", Modifier.weight(1f))
            ColorSwatchCard("Ink", RisoInk, "#1C1A17", Modifier.weight(1f))
            ColorSwatchCard("Ink Soft", RisoInkSoft, "#6B6459", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 8 Fluorescent Inks
        SpecHeader("Fluorescent Inks")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorSwatchCard("Pink", RisoPink, "#FF48B0", Modifier.weight(1f))
                ColorSwatchCard("Blue", RisoBlue, "#2E5BFF", Modifier.weight(1f))
                ColorSwatchCard("Yellow", RisoYellow, "#FFC800", Modifier.weight(1f))
                ColorSwatchCard("Green", RisoGreen, "#00A95C", Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorSwatchCard("Orange", RisoOrange, "#FF6B35", Modifier.weight(1f))
                ColorSwatchCard("Violet", RisoViolet, "#7B4DFF", Modifier.weight(1f))
                ColorSwatchCard("Teal", RisoTeal, "#00B4A6", Modifier.weight(1f))
                ColorSwatchCard("Slate", RisoSlate, "#8A8578", Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Semantic
        SpecHeader("Semantic")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorSwatchCard("Income", RisoIncome, "#00874A", Modifier.weight(1f))
            ColorSwatchCard("Expense", RisoExpense, "#D63A1E", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Print Techniques
        SpecHeader("Print Techniques")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Halftone
            Column(modifier = Modifier.weight(1f)) {
                RisoHalftoneScreen(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    backgroundColor = RisoYellow,
                    dotColor = RisoInk.copy(alpha = 0.45f),
                    spacingDp = risoTheme.halftoneDensity
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "HALFTONE",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = RisoInk
                    )
                )
            }

            // Misregister
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .background(RisoPink, RoundedCornerShape(4.dp))
                            .border(2.dp, RisoInk, RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(RisoBlue, RoundedCornerShape(4.dp))
                            .border(2.dp, RisoInk, RoundedCornerShape(4.dp))
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MISREGISTER",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = RisoInk
                    )
                )
            }

            // Hard Shadow
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .background(RisoInk, RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(RisoCard, RoundedCornerShape(4.dp))
                            .border(2.dp, RisoInk, RoundedCornerShape(4.dp))
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "HARD SHADOW",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = RisoInk
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Type Specimen
        SpecHeader("Type")
        RisoCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = RisoCard
        ) {
            Column {
                Text(
                    text = "MONTHLY BALANCE",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.8.sp,
                        color = RisoInkSoft
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$1,240.50",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp,
                        color = RisoInk
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RisoChip("Home", backgroundColor = RisoYellow)
                    RisoChip("Food", backgroundColor = RisoPink)
                    RisoChip("Travel", backgroundColor = RisoTeal)
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchCard(
    label: String,
    color: Color,
    hex: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(color, RoundedCornerShape(3.dp))
                .border(2.dp, RisoInk, RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label.uppercase(),
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = RisoInk
            )
        )
        Text(
            text = hex,
            style = TextStyle(
                fontFamily = EditorialMonoFontFamily,
                fontSize = 8.5.sp,
                color = RisoInkSoft
            )
        )
    }
}

@Composable
private fun SpecHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = TextStyle(
            fontFamily = EditorialSansFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.6.sp,
            color = RisoInkSoft
        ),
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

/**
 * 2. Live Dials Studio
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveDialsView() {
    val risoTheme = LocalRisoTheme.current
    val haptics = rememberLumaHaptics()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "INTERACTIVE DIALS",
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp,
                    color = RisoInk
                )
            )

            RisoButton(
                text = "Reset Defaults",
                onClick = {
                    haptics.confirm()
                    risoTheme.resetToDefaults()
                },
                isPrimary = false
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Dial 1: Paper Tone
        SpecHeader("Paper Stock Tone")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PaperOptionButton("Cream Stock", RisoPaperLight, risoTheme.paperColor == RisoPaperLight) {
                risoTheme.paperColor = RisoPaperLight
            }
            PaperOptionButton("Warm Light", RisoPaperWarm, risoTheme.paperColor == RisoPaperWarm) {
                risoTheme.paperColor = RisoPaperWarm
            }
            PaperOptionButton("Newsprint", RisoPaperNewsprint, risoTheme.paperColor == RisoPaperNewsprint) {
                risoTheme.paperColor = RisoPaperNewsprint
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Dial 2: Primary Accent Ink
        SpecHeader("Primary Accent Ink")
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val inks = listOf(
                "Pink" to RisoPink,
                "Blue" to RisoBlue,
                "Yellow" to RisoYellow,
                "Green" to RisoGreen,
                "Orange" to RisoOrange,
                "Violet" to RisoViolet,
                "Teal" to RisoTeal,
                "Slate" to RisoSlate
            )
            inks.forEach { (name, color) ->
                InkSelectButton(
                    name = name,
                    color = color,
                    isSelected = risoTheme.primaryAccent == color
                ) {
                    haptics.tick()
                    risoTheme.primaryAccent = color
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Dial 3: Misregistration Offset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SpecHeader("Misregistration Offset")
            Text(
                text = "${risoTheme.misregisterOffset.toInt()} dp",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RisoInk
                )
            )
        }
        Slider(
            value = risoTheme.misregisterOffset,
            onValueChange = { risoTheme.misregisterOffset = it },
            valueRange = 0f..8f,
            steps = 7,
            colors = SliderDefaults.colors(
                thumbColor = risoTheme.primaryAccent,
                activeTrackColor = RisoInk,
                inactiveTrackColor = RisoInk.copy(alpha = 0.2f)
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Dial 4: Halftone Screen Density
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SpecHeader("Halftone Dot Spacing")
            Text(
                text = "${risoTheme.halftoneDensity.toInt()} dp",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RisoInk
                )
            )
        }
        Slider(
            value = risoTheme.halftoneDensity,
            onValueChange = { risoTheme.halftoneDensity = it },
            valueRange = 3f..10f,
            steps = 6,
            colors = SliderDefaults.colors(
                thumbColor = risoTheme.primaryAccent,
                activeTrackColor = RisoInk,
                inactiveTrackColor = RisoInk.copy(alpha = 0.2f)
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Dial 5: Solid Shadow Depth
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SpecHeader("Hard Shadow Offset")
            Text(
                text = "${risoTheme.shadowOffset.toInt()} dp",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RisoInk
                )
            )
        }
        Slider(
            value = risoTheme.shadowOffset,
            onValueChange = { risoTheme.shadowOffset = it },
            valueRange = 0f..8f,
            steps = 7,
            colors = SliderDefaults.colors(
                thumbColor = risoTheme.primaryAccent,
                activeTrackColor = RisoInk,
                inactiveTrackColor = RisoInk.copy(alpha = 0.2f)
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Live Preview Card
        SpecHeader("Live Dial Preview")
        RisoMisregisterCard(
            modifier = Modifier.fillMaxWidth(),
            accentColor = risoTheme.primaryAccent
        ) {
            Column {
                Text(
                    text = "ACTIVE PRESS TEST",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp,
                        color = risoTheme.primaryAccent
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Realtime Risograph Calibration",
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RisoInk
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Offset: ${risoTheme.misregisterOffset.toInt()}dp · Dot Grid: ${risoTheme.halftoneDensity.toInt()}dp · Shadow: ${risoTheme.shadowOffset.toInt()}dp",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 11.sp,
                        color = RisoInkSoft
                    )
                )
            }
        }
    }
}

@Composable
private fun PaperOptionButton(
    name: String,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val haptics = rememberLumaHaptics()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color)
            .border(if (isSelected) 3.dp else 1.5.dp, if (isSelected) RisoPink else RisoInk, RoundedCornerShape(4.dp))
            .clickable {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = name.uppercase(),
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = RisoInk
            )
        )
    }
}

@Composable
private fun InkSelectButton(
    name: String,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (isSelected) RisoInk else RisoCard)
            .border(2.dp, RisoInk, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp))
                .border(1.dp, if (isSelected) RisoCard else RisoInk)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = name.uppercase(),
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = if (isSelected) RisoCard else RisoInk
            )
        )
    }
}

/**
 * 3. Philosophy & 4 Design Traditions
 */
@Composable
private fun PhilosophyView() {
    Column(modifier = Modifier.fillMaxWidth()) {
        SpecHeader("The 5 Non-Negotiable Riso Rules")

        val rules = listOf(
            "1. No Gradients, Ever" to "Shading is done with halftone dot screens (.riso-halftone), never a gradient stop. That is the single biggest distinction between real print and generic app templates.",
            "2. Ink, Not Light" to "Shadows are solid offset blocks — 3–4dp, zero blur, using the ink color. Nothing glows or floats.",
            "3. Flat Ink Overprint" to "One ink per element. Where two overlap they multiply and produce a third color, exactly like physical screen printing.",
            "4. 2px Ink Borders" to "2dp ink borders on anything discrete, radius capped at 4-6dp. Print has sharp corners; soft radii read as generic mobile UI.",
            "5. Chunky Structural Type" to "Micro-labels are uppercase 800-weight at 0.14em tracking; all figures are tabular monospaced so numbers align in columns."
        )

        rules.forEach { (title, desc) ->
            RisoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                backgroundColor = RisoCard
            ) {
                Column {
                    Text(
                        text = title.uppercase(),
                        style = TextStyle(
                            fontFamily = EditorialSansFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            color = RisoPink
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = desc,
                        style = TextStyle(
                            fontFamily = EditorialSansFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = RisoInk
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        SpecHeader("The Four Physical Traditions")

        val traditions = listOf(
            "1. Editorial Brutalist" to "From Swiss editorial design and financial print: broadsheets, Bloomberg terminals. Constraint: typography is the interface, numbers are the hero, zero illustration.",
            "2. Riso Print (Selected)" to "From actual riso screen-printing with real mechanical rules: flat fluorescent inks, halftone dot screens, deliberate off-register passes. Forbids gradients by nature.",
            "3. Modern Ledger" to "From the accountant's paper ledger: cream ruled paper, red and black ink, receipts with torn edges.",
            "4. Liquid Data" to "From generative art and data physicalisation. Constraint: nothing static — budgets drain like fluid, spending becomes moving form."
        )

        traditions.forEach { (title, desc) ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(RisoCard)
                    .border(1.5.dp, RisoInk, RoundedCornerShape(4.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = EditorialSansFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = RisoInk
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = desc,
                        style = TextStyle(
                            fontFamily = EditorialSansFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = RisoInkSoft
                        )
                    )
                }
            }
        }
    }
}
