package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * Grounded Solid Canvas Background
 * Pure, calm dark graphite aesthetic without synthetic gradients.
 */
@Composable
fun LumaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumaObsidian)
    ) {
        content()
    }
}

/**
 * Clean Card Surface
 * Human-designed tactile card with crisp hairline border and subtle elevation.
 */
@Composable
fun LumaGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LumaBorderSubtle,
    backgroundColor: Color = LumaSurface,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val clickableModifier = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(clickableModifier)
            .background(backgroundColor, shape)
            .border(1.dp, borderColor, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

/**
 * Minimalist Domain Pill
 * Restrained indicator for Money, Time, Mind, Decisions, and CrossDomain.
 */
@Composable
fun DomainBadge(
    domain: String,
    modifier: Modifier = Modifier
) {
    val (domainColor, domainLabel) = when (domain.lowercase()) {
        "money" -> LumaMint to "Money"
        "time" -> LumaAmber to "Time"
        "mind", "thought", "thoughts" -> LumaViolet to "Mind"
        "decisions", "decision" -> LumaCoral to "Decisions"
        else -> LumaCyan to "Cross-Domain"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(domainColor.copy(alpha = 0.12f))
            .border(1.dp, domainColor.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(domainColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = domainLabel,
            color = domainColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Solid Tactile Action Button
 * Touch target >= 48dp, high-contrast, no neon party gradients.
 */
@Composable
fun LumaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    isEnabled: Boolean = true,
    accentColor: Color = LumaCyan
) {
    val haptics = rememberLumaHaptics()
    val backgroundColor = when {
        !isEnabled -> LumaSurfaceElevated.copy(alpha = 0.6f)
        isPrimary -> accentColor
        else -> LumaSurfaceElevated
    }
    val textColor = when {
        !isEnabled -> LumaTextMuted
        isPrimary -> Color.White
        else -> LumaTextPrimary
    }
    val borderColor = if (isPrimary && isEnabled) Color.Transparent else LumaBorderSubtle

    val clickableMod = if (isEnabled) {
        Modifier.clickable(
            role = Role.Button,
            onClick = {
                if (isPrimary) haptics.confirm() else haptics.tick()
                onClick()
            }
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .then(clickableMod)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}
