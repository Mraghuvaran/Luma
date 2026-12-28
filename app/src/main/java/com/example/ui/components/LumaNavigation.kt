package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.RisoBlue
import com.example.ui.theme.RisoIncome
import com.example.ui.theme.RisoOrange
import com.example.ui.theme.RisoTeal
import com.example.ui.theme.RisoViolet
import com.example.ui.theme.RisoYellow

enum class LumaLens(val label: String, val route: String) {
    MONEY("Money", "money"),
    TIME("Time", "time"),
    MIND("Thoughts", "thoughts"),
    LIFE("Life", "life");

    companion object {
        fun fromRoute(route: String?): LumaLens = when (route) {
            MONEY.route -> MONEY
            TIME.route -> TIME
            MIND.route -> MIND
            LIFE.route -> LIFE
            else -> MONEY
        }
    }
}

/**
 * Full-Width Tactile Bottom Navigation Dock
 * Sits solidly at the bottom of the display, completely filling the navigation bars area
 * with a 2dp top ink border and tactile Riso domain lenses.
 */
@Composable
fun LumaNavigationDock(
    currentLens: LumaLens,
    onLensSelect: (LumaLens) -> Unit,
    onAgentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val risoTheme = LocalRisoTheme.current
    val haptics = rememberLumaHaptics()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(risoTheme.cardColor)
            .testTag("luma_navigation_dock")
    ) {
        // Solid 2.dp Top Ink Border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(risoTheme.borderInkColor)
        )

        // Dock Item Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Money
            val isMoney = currentLens == LumaLens.MONEY
            LensTab(
                label = "Money",
                activeIcon = Icons.Filled.AccountBalanceWallet,
                inactiveIcon = Icons.Outlined.AccountBalanceWallet,
                isSelected = isMoney,
                accentColor = RisoIncome,
                onClick = { onLensSelect(LumaLens.MONEY) },
                tag = "nav_money",
                modifier = Modifier.weight(if (isMoney) 1.4f else 1f)
            )

            // 2. Time
            val isTime = currentLens == LumaLens.TIME
            LensTab(
                label = "Time",
                activeIcon = Icons.Filled.Schedule,
                inactiveIcon = Icons.Outlined.Schedule,
                isSelected = isTime,
                accentColor = RisoOrange,
                onClick = { onLensSelect(LumaLens.TIME) },
                tag = "nav_time",
                modifier = Modifier.weight(if (isTime) 1.4f else 1f)
            )

            // Central Agent Entry Point — the single Luma agent surface
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(RisoBlue)
                    .border(2.dp, risoTheme.borderInkColor, RoundedCornerShape(4.dp))
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            haptics.agentPulse()
                            onAgentClick()
                        }
                    )
                    .testTag("nav_agent"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = "Luma agent",
                    tint = if (risoTheme.isDark) Color(0xFF1C1A17) else Color(0xFFFDFBF6),
                    modifier = Modifier.size(24.dp)
                )
            }

            // 3. Mind
            val isMind = currentLens == LumaLens.MIND
            LensTab(
                label = "Mind",
                activeIcon = Icons.Filled.Psychology,
                inactiveIcon = Icons.Outlined.Psychology,
                isSelected = isMind,
                accentColor = RisoViolet,
                onClick = { onLensSelect(LumaLens.MIND) },
                tag = "nav_mind",
                modifier = Modifier.weight(if (isMind) 1.4f else 1f)
            )

            // 4. Life
            val isLife = currentLens == LumaLens.LIFE
            LensTab(
                label = "Life",
                activeIcon = Icons.Filled.AutoStories,
                inactiveIcon = Icons.Outlined.AutoStories,
                isSelected = isLife,
                accentColor = RisoTeal,
                onClick = { onLensSelect(LumaLens.LIFE) },
                tag = "nav_life",
                modifier = Modifier.weight(if (isLife) 1.4f else 1f)
            )
        }

        // Fills the system navigation bar insets cleanly with zero bottom gap
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars)
        )
    }
}

@Composable
private fun LensTab(
    label: String,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val haptics = rememberLumaHaptics()
    val shape = RoundedCornerShape(4.dp)
    val risoTheme = LocalRisoTheme.current
    val isLightAccent = accentColor == RisoYellow || accentColor == RisoTeal
    val contentColor = if (isLightAccent) Color(0xFF1C1A17) else Color(0xFFFDFBF6)

    Box(
        modifier = modifier
            .clip(shape)
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                onClick = {
                    haptics.lensSwitch()
                    onClick()
                }
            )
            .padding(vertical = 2.dp, horizontal = 1.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(accentColor)
                    .border(1.5.dp, risoTheme.inkColor, shape)
                    .padding(horizontal = 5.dp, vertical = 4.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Text label below already names this tab; null description
                // avoids a duplicated TalkBack announcement.
                Icon(
                    imageVector = activeIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = label.uppercase(),
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                        color = contentColor
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(shape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = inactiveIcon,
                    contentDescription = label,
                    tint = risoTheme.inkSoftColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
