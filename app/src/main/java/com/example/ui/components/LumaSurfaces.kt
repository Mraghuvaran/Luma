package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaObsidian
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import com.example.ui.theme.RisoBlue
import com.example.ui.theme.RisoCard
import com.example.ui.theme.RisoExpense
import com.example.ui.theme.RisoIncome
import com.example.ui.theme.RisoInk
import com.example.ui.theme.RisoInkSoft
import com.example.ui.theme.RisoOrange
import com.example.ui.theme.RisoPaper
import com.example.ui.theme.RisoPink
import com.example.ui.theme.RisoTeal
import com.example.ui.theme.RisoViolet
import com.example.ui.theme.RisoYellow

/**
 * Grounded Riso Paper Canvas Background
 * Pure, warm print stock without synthetic glowing gradients.
 */
@Composable
fun LumaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val risoTheme = LocalRisoTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(risoTheme.paperColor)
    ) {
        content()
    }
}

/**
 * Riso Print Card Surface
 * Tactile card with 2dp solid ink border and optional hard offset shadow.
 */
@Composable
fun LumaGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    shadowColor: Color? = null,
    shape: Shape = RoundedCornerShape(4.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val risoTheme = LocalRisoTheme.current
    val haptics = rememberLumaHaptics()
    val shadowOffset = risoTheme.shadowOffset.dp
    val actualBorder = borderColor ?: risoTheme.inkColor
    val actualBg = backgroundColor ?: risoTheme.cardColor
    val actualShadow = shadowColor ?: if (risoTheme.isDark) Color(0xFF000000) else risoTheme.inkColor

    val clickableModifier = if (onClick != null) {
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
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(actualShadow, shape)
                    .border(2.dp, actualBorder, shape)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(actualBg, shape)
                .border(2.dp, actualBorder, shape)
                .then(clickableModifier)
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

/**
 * Structural Domain Pill
 * Uppercase 800-weight tracked badge with 1.5dp ink border and flat fluorescent ink tint.
 */
@Composable
fun DomainBadge(
    domain: String,
    modifier: Modifier = Modifier
) {
    val risoTheme = LocalRisoTheme.current
    val (domainBg, domainInk, domainLabel) = when (domain.lowercase()) {
        "money" -> Triple(RisoIncome, if (risoTheme.isDark) Color(0xFF141311) else Color.White, "Money")
        "time" -> Triple(RisoOrange, if (risoTheme.isDark) Color(0xFF141311) else Color.White, "Time")
        "mind", "thought", "thoughts" -> Triple(RisoViolet, Color.White, "Mind")
        "decisions", "decision" -> Triple(RisoExpense, Color.White, "Decisions")
        "patterns", "pattern" -> Triple(RisoPink, Color(0xFF1C1A17), "Patterns")
        "mirror" -> Triple(RisoTeal, Color(0xFF1C1A17), "Mirror")
        else -> Triple(RisoBlue, Color.White, "System")
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(domainBg)
            .border(1.5.dp, risoTheme.inkColor, RoundedCornerShape(3.dp))
            .padding(horizontal = 7.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(domainInk, RoundedCornerShape(1.dp))
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = domainLabel.uppercase(),
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                color = domainInk
            )
        )
    }
}

/**
 * Solid Tactile Riso Button
 * Touch target >= 48dp, 2dp solid ink border, zero blur offset shadow.
 */
@Composable
fun LumaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    isEnabled: Boolean = true,
    accentColor: Color? = null
) {
    val risoTheme = LocalRisoTheme.current
    val actualAccent = accentColor ?: risoTheme.secondaryAccent
    val haptics = rememberLumaHaptics()
    val shape = RoundedCornerShape(4.dp)
    val shadowOffset = if (isEnabled) 3.dp else 0.dp

    val backgroundColor = when {
        !isEnabled -> risoTheme.cardColor.copy(alpha = 0.6f)
        isPrimary -> actualAccent
        else -> risoTheme.cardColor
    }
    val textColor = when {
        !isEnabled -> risoTheme.inkSoftColor
        isPrimary -> if (actualAccent == RisoYellow || actualAccent == RisoPink) Color(0xFF1C1A17) else Color.White
        else -> risoTheme.inkColor
    }

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset),
        propagateMinConstraints = true
    ) {
        if (shadowOffset > 0.dp && isEnabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(if (risoTheme.isDark) Color(0xFF000000) else risoTheme.inkColor, shape)
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .clip(shape)
                .background(backgroundColor, shape)
                .border(2.dp, risoTheme.inkColor, shape)
                .clickable(
                    enabled = isEnabled,
                    role = Role.Button,
                    onClick = {
                        if (isPrimary) haptics.confirm() else haptics.tick()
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
                    letterSpacing = 1.3.sp,
                    color = textColor
                )
            )
        }
    }
}

