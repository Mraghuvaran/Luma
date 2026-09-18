package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.RisoCard
import com.example.ui.theme.RisoColorTokens
import com.example.ui.theme.RisoDimensionTokens
import com.example.ui.theme.RisoInk
import com.example.ui.theme.RisoInkSoft
import com.example.ui.theme.RisoPink
import com.example.ui.theme.RisoTypeTokens
import com.example.ui.theme.RisoYellow

/**
 * ============================================================================
 * RISO PRINT REUSABLE UI COMPONENTS
 * ============================================================================
 */

/**
 * 1. RisoCard
 * Flat print stock background, crisp 2px solid ink border, sharp print edges.
 * By default provides pure flat print plate without blur or default shadow,
 * with optional offset shadow support.
 */
@Composable
fun RisoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = RisoDimensionTokens.BorderInkWidth,
    shape: Shape = RoundedCornerShape(RisoDimensionTokens.CornerRadiusTight),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    shadowOffset: Dp = 0.dp,
    shadowColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val risoTheme = LocalRisoTheme.current
    val actualBg = backgroundColor ?: risoTheme.cardColor
    val actualBorder = borderColor ?: risoTheme.inkColor
    val actualShadow = shadowColor ?: if (risoTheme.isDark) Color(0xFF000000) else risoTheme.inkColor
    val haptics = rememberLumaHaptics()

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = {
                haptics.tick()
                onClick()
            }
        )
    } else {
        Modifier
    }

    Box(modifier = modifier) {
        // Optional Solid Hard Offset Shadow (zero-blur)
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(actualShadow, shape)
                    .border(borderWidth, actualBorder, shape)
            )
        }

        // Crisp flat card plate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(actualBg, shape)
                .border(borderWidth, actualBorder, shape)
                .then(clickableMod)
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

/**
 * 2. RisoLabel
 * Uppercase 800/900-weight micro-text with wide 0.14em letter-spacing.
 * Standard structural label across the print design system.
 */
@Composable
fun RisoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    fontSize: TextUnit = 10.5.sp,
    fontWeight: FontWeight = FontWeight.Black,
    letterSpacing: TextUnit = 1.6.sp,
    maxLines: Int = 1,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    val risoTheme = LocalRisoTheme.current
    val actualColor = color ?: risoTheme.inkColor
    Text(
        text = text.uppercase(),
        modifier = modifier,
        textAlign = textAlign,
        style = TextStyle(
            fontFamily = EditorialSansFontFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            color = actualColor
        ),
        maxLines = maxLines,
        overflow = overflow
    )
}

/**
 * 3. RisoNum
 * Monospaced tabular numerals for ledger columns, metrics, balances, and timestamps.
 * Ensures numbers align vertically in columns without proportional width jitter.
 */
@Composable
fun RisoNum(
    value: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    fontSize: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    prefix: String? = null,
    suffix: String? = null,
    letterSpacing: TextUnit = (-0.5).sp,
    textAlign: TextAlign? = null
) {
    val risoTheme = LocalRisoTheme.current
    val actualColor = color ?: risoTheme.inkColor
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix != null) {
            Text(
                text = prefix,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = (fontSize.value * 0.75f).sp,
                    fontWeight = FontWeight.Black,
                    color = actualColor.copy(alpha = 0.8f)
                ),
                modifier = Modifier.padding(end = 2.dp)
            )
        }

        Text(
            text = value,
            textAlign = textAlign,
            style = TextStyle(
                fontFamily = EditorialMonoFontFamily,
                fontSize = fontSize,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                color = actualColor
            )
        )

        if (suffix != null) {
            Text(
                text = suffix,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = (fontSize.value * 0.7f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = actualColor.copy(alpha = 0.75f)
                ),
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

/**
 * Standalone Riso Halftone Canvas Element
 */
@Composable
fun RisoHalftoneScreen(
    modifier: Modifier = Modifier,
    backgroundColor: Color = RisoColorTokens.SunflowerYellow,
    dotColor: Color = RisoColorTokens.CarbonInk.copy(alpha = 0.25f),
    dotRadiusDp: Float = 1.3f,
    spacingDp: Float = 5.0f,
    borderColor: Color = RisoColorTokens.CarbonInk,
    shape: Shape = RoundedCornerShape(RisoDimensionTokens.CornerRadiusTight)
) {
    val risoTheme = LocalRisoTheme.current
    val actualSpacing = if (spacingDp == 5.0f) risoTheme.halftoneDensity else spacingDp

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .halftoneModifier(
                dotColor = dotColor,
                minDotRadiusDp = dotRadiusDp,
                maxDotRadiusDp = dotRadiusDp * 1.8f,
                spacingDp = actualSpacing,
                patternType = HalftonePatternType.RADIAL_DENSITY
            )
            .border(2.dp, borderColor, shape)
    )
}

/**
 * Riso Misregistered Pass Card
 * Deliberate 2-pass screenprint misregistration where a fluorescent ink plate
 * peeks from underneath the crisp inked foreground plate.
 */
@Composable
fun RisoMisregisterCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    offsetDp: Dp? = null,
    cornerRadius: Dp = 2.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val risoTheme = LocalRisoTheme.current
    val actualAccent = accentColor ?: risoTheme.primaryAccent
    val actualBg = backgroundColor ?: risoTheme.cardColor
    val actualBorder = borderColor ?: risoTheme.inkColor
    val actualOffset = offsetDp ?: risoTheme.misregisterOffset.dp
    val shape = RoundedCornerShape(cornerRadius)
    val haptics = rememberLumaHaptics()

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = {
                haptics.tick()
                onClick()
            }
        )
    } else {
        Modifier
    }

    Box(modifier = modifier) {
        // Misregistered fluorescent ink backing plate
        if (actualOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = actualOffset, y = actualOffset)
                    .background(actualAccent, shape)
                    .border(2.dp, actualBorder, shape)
            )
        }

        // Crisp foreground card plate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(actualBg, shape)
                .border(2.dp, actualBorder, shape)
                .then(clickableMod)
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

/**
 * Chunky Structural Riso Button
 * Bold, 2dp bordered print button with zero-blur tactile shadow.
 */
@Composable
fun RisoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    textColor: Color? = null,
    borderColor: Color? = null,
    isPrimary: Boolean = true,
    isEnabled: Boolean = true,
    testTag: String = "riso_button"
) {
    val risoTheme = LocalRisoTheme.current
    val haptics = rememberLumaHaptics()
    val shape = RoundedCornerShape(2.dp)
    val shadowOffset = if (isEnabled) 3.dp else 0.dp
    val actualBorder = borderColor ?: risoTheme.inkColor

    val actualBgColor = when {
        !isEnabled -> risoTheme.cardColor.copy(alpha = 0.5f)
        accentColor != null -> accentColor
        isPrimary -> risoTheme.primaryAccent
        else -> risoTheme.cardColor
    }

    val actualTextColor = when {
        !isEnabled -> risoTheme.inkSoftColor
        textColor != null -> textColor
        isPrimary -> if (risoTheme.isDark && (risoTheme.primaryAccent == RisoColorTokens.FederalBlue || risoTheme.primaryAccent == RisoColorTokens.DeepViolet)) Color.White else RisoColorTokens.CarbonInk
        else -> risoTheme.inkColor
    }

    Box(modifier = modifier.testTag(testTag)) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(if (risoTheme.isDark) Color.Black else risoTheme.inkColor, shape)
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .clip(shape)
                .background(actualBgColor, shape)
                .border(2.dp, actualBorder, shape)
                .clickable(
                    enabled = isEnabled,
                    role = Role.Button,
                    onClick = {
                        haptics.confirm()
                        onClick()
                    }
                )
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text.uppercase(),
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp,
                    color = actualTextColor
                )
            )
        }
    }
}

/**
 * Riso Chip / Badge with heavy uppercase typography and sharp ink border.
 */
@Composable
fun RisoChip(
    text: String,
    modifier: Modifier = Modifier,
    inkColor: Color? = null,
    backgroundColor: Color? = null,
    borderColor: Color? = null
) {
    val risoTheme = LocalRisoTheme.current
    val actualInk = inkColor ?: risoTheme.inkColor
    val actualBg = backgroundColor ?: risoTheme.tertiaryAccent
    val actualBorder = borderColor ?: risoTheme.inkColor

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(actualBg)
            .border(1.5.dp, actualBorder, RoundedCornerShape(2.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        RisoLabel(
            text = text,
            color = actualInk,
            fontSize = 9.sp,
            letterSpacing = 1.1.sp
        )
    }
}

/**
 * 2px Solid Ink Print Rule
 */
@Composable
fun RisoRule(
    modifier: Modifier = Modifier,
    color: Color? = null,
    thickness: Dp = 2.dp
) {
    val risoTheme = LocalRisoTheme.current
    val actualColor = color ?: risoTheme.inkColor
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(actualColor)
    )
}

/**
 * Structural Riso Section Header
 */
@Composable
fun RisoSectionHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    action: (@Composable () -> Unit)? = null
) {
    val risoTheme = LocalRisoTheme.current
    val actualAccent = accentColor ?: risoTheme.primaryAccent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(actualAccent)
                            .border(1.dp, risoTheme.inkColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    RisoLabel(
                        text = kicker,
                        color = risoTheme.inkSoftColor,
                        fontSize = 10.sp,
                        letterSpacing = 1.8.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = risoTheme.inkColor
                    )
                )
            }
            if (action != null) {
                Box(modifier = Modifier.padding(start = 12.dp)) {
                    action()
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        RisoRule()
    }
}
