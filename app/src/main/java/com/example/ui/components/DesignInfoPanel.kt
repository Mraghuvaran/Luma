package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.RisoCard
import com.example.ui.theme.RisoColorTokens
import com.example.ui.theme.RisoDesignPrinciples
import com.example.ui.theme.RisoDimensionTokens
import com.example.ui.theme.RisoInk
import com.example.ui.theme.RisoInkSoft
import com.example.ui.theme.RisoPaper
import com.example.ui.theme.RisoPink
import com.example.ui.theme.RisoThemeController
import com.example.ui.theme.RisoYellow
import com.example.ui.theme.ThemeMode

/**
 * DesignInfoPanel
 * Left Sidebar / Drawer Documentation Component that showcases the Riso Print
 * Design System tokens, the 5 Non-Negotiable Rules, the 4 Physical Traditions,
 * interactive halftone modifiers, typography specimens, and real-time print dials.
 */
@Composable
fun DesignInfoPanel(
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    val risoTheme = LocalRisoTheme.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Rules, 1: Palette, 2: Typography, 3: Dials

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(risoTheme.paperColor)
            .testTag("design_info_panel")
    ) {
        // Top Header
        RisoPanelHeader(
            onClose = onClose,
            onReset = { risoTheme.resetToDefaults() }
        )

        // Navigation Tabs for Specimen Categories
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(risoTheme.cardColor)
                .border(width = 1.dp, color = risoTheme.inkColor)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpecimenTab(
                label = "RULES & PHILOSOPHY",
                isSelected = selectedTab == 0,
                onClick = { selectedTab = 0 }
            )
            SpecimenTab(
                label = "INK PALETTE",
                isSelected = selectedTab == 1,
                onClick = { selectedTab = 1 }
            )
            SpecimenTab(
                label = "TYPE & NUMS",
                isSelected = selectedTab == 2,
                onClick = { selectedTab = 2 }
            )
            SpecimenTab(
                label = "TUNING DIALS",
                isSelected = selectedTab == 3,
                onClick = { selectedTab = 3 }
            )
        }

        // Content Body
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Section 1: The 5 Non-Negotiable Rules
                    item {
                        RisoSectionHeader(
                            kicker = "Manifesto",
                            title = "5 Non-Negotiable Rules",
                            accentColor = RisoColorTokens.FluorescentPink
                        )
                    }

                    items(RisoDesignPrinciples.Rules) { rule ->
                        RisoCard(
                            backgroundColor = RisoColorTokens.CardStock,
                            borderColor = RisoColorTokens.CarbonInk,
                            borderWidth = 2.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    RisoChip(
                                        text = "RULE #0${rule.number}",
                                        backgroundColor = if (rule.number % 2 == 0) RisoColorTokens.SunflowerYellow else RisoColorTokens.FluorescentPink,
                                        inkColor = RisoColorTokens.CarbonInk
                                    )
                                    RisoLabel(
                                        text = "SPEC-V2",
                                        color = RisoColorTokens.DilutedInk,
                                        fontSize = 9.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = rule.title,
                                    style = TextStyle(
                                        fontFamily = EditorialSerifFontFamily,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RisoColorTokens.CarbonInk
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = rule.rule,
                                    style = TextStyle(
                                        fontFamily = EditorialSansFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RisoColorTokens.CarbonInk
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = rule.rationale,
                                    style = TextStyle(
                                        fontFamily = EditorialSansFontFamily,
                                        fontSize = 11.5.sp,
                                        color = RisoColorTokens.DilutedInk
                                    )
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        RisoSectionHeader(
                            kicker = "Foundations",
                            title = "4 Physical Traditions",
                            accentColor = RisoColorTokens.FederalBlue
                        )
                    }

                    items(RisoDesignPrinciples.PhysicalTraditions) { (tradition, desc) ->
                        RisoCard(
                            backgroundColor = if (tradition.contains("Selected")) RisoColorTokens.SunflowerYellow.copy(alpha = 0.25f) else RisoColorTokens.CardStock,
                            borderWidth = 1.5.dp
                        ) {
                            Column {
                                RisoLabel(
                                    text = tradition,
                                    color = RisoColorTokens.CarbonInk,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.4.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = desc,
                                    style = TextStyle(
                                        fontFamily = EditorialSansFontFamily,
                                        fontSize = 12.sp,
                                        color = RisoColorTokens.DilutedInk
                                    )
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // Ink Palette & Substrates
                    item {
                        RisoSectionHeader(
                            kicker = "Physical Palette",
                            title = "8 Flat Fluorescent Inks",
                            accentColor = RisoColorTokens.SunflowerYellow
                        )
                    }

                    item {
                        Text(
                            text = "Zero RGB gradients. Pure spot inks printed on cream paper stock.",
                            style = TextStyle(
                                fontFamily = EditorialSansFontFamily,
                                fontSize = 12.sp,
                                color = RisoColorTokens.DilutedInk
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            InkSwatchRow("Fluorescent Pink", "#FF48B0", RisoColorTokens.FluorescentPink, "Pass 01 / Spot")
                            InkSwatchRow("Federal Blue", "#2E5BFF", RisoColorTokens.FederalBlue, "Pass 02 / Primary")
                            InkSwatchRow("Sunflower Yellow", "#FFC800", RisoColorTokens.SunflowerYellow, "Pass 03 / Accent")
                            InkSwatchRow("Kelly Green", "#00A95C", RisoColorTokens.KellyGreen, "Pass 04 / Inflow")
                            InkSwatchRow("Bright Orange", "#FF6B35", RisoColorTokens.BrightOrange, "Pass 05 / Highlight")
                            InkSwatchRow("Deep Violet", "#7B4DFF", RisoColorTokens.DeepViolet, "Pass 06 / Depth")
                            InkSwatchRow("Seafoam Teal", "#00B4A6", RisoColorTokens.SeafoamTeal, "Pass 07 / Mind")
                            InkSwatchRow("Warm Slate", "#8A8578", RisoColorTokens.WarmSlate, "Pass 08 / Neutral")
                            InkSwatchRow("Carbon Ink", "#1C1A17", RisoColorTokens.CarbonInk, "Text & 2px Borders")
                            InkSwatchRow("Cream Paper", "#F5F1E8", RisoColorTokens.PaperStock, "Base Substrate")
                        }
                    }
                }

                2 -> {
                    // Typography & Components specimen
                    item {
                        RisoSectionHeader(
                            kicker = "Specimen",
                            title = "Chunky Structural Type",
                            accentColor = RisoColorTokens.FederalBlue
                        )
                    }

                    item {
                        RisoCard(backgroundColor = RisoColorTokens.CardStock) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                RisoLabel(text = "MICRO-LABEL TOKENS (0.14EM TRACKING)")
                                Text(
                                    text = "Editorial Serif Monograph",
                                    style = TextStyle(
                                        fontFamily = EditorialSerifFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RisoColorTokens.CarbonInk
                                    )
                                )
                                Text(
                                    text = "Plus Jakarta Sans body copy set on cream paper stock with 2px borders.",
                                    style = TextStyle(
                                        fontFamily = EditorialSansFontFamily,
                                        fontSize = 13.5.sp,
                                        color = RisoColorTokens.CarbonInk
                                    )
                                )

                                RisoRule()

                                RisoLabel(text = "TABULAR NUMERALS (RISONUM)")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RisoNum(value = "4,820.50", prefix = "$", fontSize = 24.sp)
                                    RisoChip(text = "+18.4%", backgroundColor = RisoColorTokens.KellyGreen.copy(alpha = 0.2f), inkColor = RisoColorTokens.LedgerIncome)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RisoNum(value = "1,290.00", prefix = "$", fontSize = 20.sp, color = RisoColorTokens.LedgerExpense)
                                    RisoChip(text = "OUTFLOW", backgroundColor = RisoColorTokens.LedgerExpense.copy(alpha = 0.2f), inkColor = RisoColorTokens.LedgerExpense)
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        RisoLabel(text = "HALFTONE MODIFIER PREVIEW (RADIAL & GRID)")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(90.dp)
                                    .background(RisoColorTokens.SunflowerYellow)
                                    .border(2.dp, RisoColorTokens.CarbonInk)
                                    .halftoneModifier(
                                        dotColor = RisoColorTokens.CarbonInk.copy(alpha = 0.25f),
                                        spacingDp = 5f,
                                        patternType = HalftonePatternType.RADIAL_DENSITY
                                    )
                                    .padding(8.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                RisoLabel(text = "RADIAL SCREEN", fontSize = 8.5.sp)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(90.dp)
                                    .background(RisoColorTokens.FluorescentPink)
                                    .border(2.dp, RisoColorTokens.CarbonInk)
                                    .halftoneModifier(
                                        dotColor = RisoColorTokens.CarbonInk.copy(alpha = 0.25f),
                                        spacingDp = 5f,
                                        patternType = HalftonePatternType.UNIFORM_GRID
                                    )
                                    .padding(8.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                RisoLabel(text = "UNIFORM GRID", fontSize = 8.5.sp)
                            }
                        }
                    }
                }

                3 -> {
                    // Real-Time Design Dials
                    item {
                        RisoSectionHeader(
                            kicker = "Calibration",
                            title = "Real-Time Print Dials",
                            accentColor = RisoColorTokens.BrightOrange
                        )
                    }

                    item {
                        RisoCard(backgroundColor = risoTheme.cardColor) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                RisoLabel(text = "PRINT STOCK SUBSTRATE / THEME MODE")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isLight = !risoTheme.isDark
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (isLight) risoTheme.primaryAccent else risoTheme.paperColor)
                                            .border(2.dp, risoTheme.inkColor, RoundedCornerShape(3.dp))
                                            .clickable { risoTheme.setTheme(ThemeMode.LIGHT) }
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "☀️ LIGHT (CREAM)",
                                            style = TextStyle(
                                                fontFamily = EditorialSansFontFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.8.sp,
                                                color = if (isLight) Color(0xFF1C1A17) else risoTheme.inkColor
                                            )
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (!isLight) risoTheme.primaryAccent else risoTheme.paperColor)
                                            .border(2.dp, risoTheme.inkColor, RoundedCornerShape(3.dp))
                                            .clickable { risoTheme.setTheme(ThemeMode.DARK) }
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "🌙 DARK (CARBON)",
                                            style = TextStyle(
                                                fontFamily = EditorialSansFontFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.8.sp,
                                                color = if (!isLight) Color(0xFF1C1A17) else risoTheme.inkColor
                                            )
                                        )
                                    }
                                }

                                RisoRule()

                                DialSlider(
                                    title = "Misregistration Offset",
                                    value = risoTheme.misregisterOffset,
                                    range = 0f..10f,
                                    unit = "dp",
                                    onValueChange = { risoTheme.misregisterOffset = it }
                                )

                                DialSlider(
                                    title = "Halftone Screen Spacing",
                                    value = risoTheme.halftoneDensity,
                                    range = 3f..12f,
                                    unit = "dp",
                                    onValueChange = { risoTheme.halftoneDensity = it }
                                )

                                DialSlider(
                                    title = "Solid Offset Shadow Depth",
                                    value = risoTheme.shadowOffset,
                                    range = 0f..8f,
                                    unit = "dp",
                                    onValueChange = { risoTheme.shadowOffset = it }
                                )

                                RisoRule()

                                RisoLabel(text = "PRIMARY ACCENT INK PLATE")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val inks = listOf(
                                        "Pink" to RisoColorTokens.FluorescentPink,
                                        "Blue" to RisoColorTokens.FederalBlue,
                                        "Yellow" to RisoColorTokens.SunflowerYellow,
                                        "Green" to RisoColorTokens.KellyGreen,
                                        "Orange" to RisoColorTokens.BrightOrange,
                                        "Violet" to RisoColorTokens.DeepViolet,
                                        "Teal" to RisoColorTokens.SeafoamTeal
                                    )
                                    inks.forEach { (name, color) ->
                                        val isSelected = risoTheme.primaryAccent == color
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(color)
                                                .border(
                                                    width = if (isSelected) 3.dp else 1.5.dp,
                                                    color = if (isSelected) risoTheme.inkColor else risoTheme.inkSoftColor
                                                )
                                                .clickable { risoTheme.primaryAccent = color }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RisoPanelHeader(
    onClose: (() -> Unit)?,
    onReset: () -> Unit
) {
    val risoTheme = LocalRisoTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(risoTheme.inkColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(risoTheme.primaryAccent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "RISO PRINT DESIGN SYSTEM",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp,
                        color = risoTheme.paperColor
                    )
                )
                Text(
                    text = "SPEC-2026 // PHYSICAL PRINT CONSTRAINTS",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 9.sp,
                        color = risoTheme.tertiaryAccent
                    )
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { risoTheme.toggleTheme() },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (risoTheme.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Light/Dark Theme",
                    tint = risoTheme.paperColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(
                onClick = onReset,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Dials",
                    tint = risoTheme.paperColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Spec Panel",
                        tint = risoTheme.paperColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecimenTab(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val risoTheme = LocalRisoTheme.current
    Box(
        modifier = Modifier
            .background(if (isSelected) risoTheme.inkColor else risoTheme.paperColor)
            .border(1.5.dp, risoTheme.inkColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                color = if (isSelected) risoTheme.paperColor else risoTheme.inkColor
            )
        )
    }
}

@Composable
private fun InkSwatchRow(
    name: String,
    hex: String,
    color: Color,
    description: String
) {
    val risoTheme = LocalRisoTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(risoTheme.cardColor)
            .border(1.5.dp, risoTheme.inkColor)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(color)
                .border(1.5.dp, RisoColorTokens.CarbonInk)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = name,
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RisoColorTokens.CarbonInk
                    )
                )
                Text(
                    text = hex,
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RisoColorTokens.CarbonInk
                    )
                )
            }
            Text(
                text = description,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 10.sp,
                    color = RisoColorTokens.DilutedInk
                )
            )
        }
    }
}

@Composable
private fun DialSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RisoLabel(text = title)
            RisoNum(
                value = String.format("%.1f", value),
                suffix = unit,
                fontSize = 12.sp
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = RisoColorTokens.CarbonInk,
                activeTrackColor = RisoColorTokens.CarbonInk,
                inactiveTrackColor = RisoColorTokens.DilutedInk.copy(alpha = 0.3f)
            )
        )
    }
}
