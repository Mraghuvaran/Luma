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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaObsidian
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaViolet

enum class LumaLens(val label: String) {
    SNAPSHOT("Snapshot"),
    MONEY("Money"),
    TIME("Time"),
    MIND("Mind"),
    PATTERNS("Patterns"),
    MIRROR("Mirror")
}

/**
 * Custom Product Pattern — Luma Lens Dock (Navigation)
 * Atmospheric floating bar providing access to all 6 life domains.
 * Adaptive expanding pill navigation designed for physical high-DPI devices like Galaxy S24 Ultra.
 * Fully compliant with WindowInsets.navigationBars padding and touch target ergonomics.
 */
@Composable
fun LumaNavigationDock(
    currentLens: LumaLens,
    onLensSelect: (LumaLens) -> Unit,
    onQuickActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberLumaHaptics()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(LumaSurface)
                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(22.dp))
                .padding(horizontal = 4.dp, vertical = 5.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Snapshot
            val isSnapshot = currentLens == LumaLens.SNAPSHOT
            LensTab(
                label = "Snapshot",
                activeIcon = Icons.Filled.SpaceDashboard,
                inactiveIcon = Icons.Outlined.SpaceDashboard,
                isSelected = isSnapshot,
                accentColor = LumaCyan,
                onClick = { onLensSelect(LumaLens.SNAPSHOT) },
                tag = "nav_snapshot",
                modifier = Modifier.weight(if (isSnapshot) 1.4f else 1f)
            )

            // 2. Money
            val isMoney = currentLens == LumaLens.MONEY
            LensTab(
                label = "Money",
                activeIcon = Icons.Filled.AccountBalanceWallet,
                inactiveIcon = Icons.Outlined.AccountBalanceWallet,
                isSelected = isMoney,
                accentColor = LumaMint,
                onClick = { onLensSelect(LumaLens.MONEY) },
                tag = "nav_money",
                modifier = Modifier.weight(if (isMoney) 1.4f else 1f)
            )

            // 3. Time
            val isTime = currentLens == LumaLens.TIME
            LensTab(
                label = "Time",
                activeIcon = Icons.Filled.Schedule,
                inactiveIcon = Icons.Outlined.Schedule,
                isSelected = isTime,
                accentColor = LumaAmber,
                onClick = { onLensSelect(LumaLens.TIME) },
                tag = "nav_time",
                modifier = Modifier.weight(if (isTime) 1.4f else 1f)
            )

            // Central Tactile Quick Add Action Button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(LumaCyan)
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            haptics.confirm()
                            onQuickActionClick()
                        }
                    )
                    .testTag("nav_quick_capture"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New entry",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            // 4. Mind
            val isMind = currentLens == LumaLens.MIND
            LensTab(
                label = "Mind",
                activeIcon = Icons.Filled.Psychology,
                inactiveIcon = Icons.Outlined.Psychology,
                isSelected = isMind,
                accentColor = LumaViolet,
                onClick = { onLensSelect(LumaLens.MIND) },
                tag = "nav_mind",
                modifier = Modifier.weight(if (isMind) 1.4f else 1f)
            )

            // 5. Patterns
            val isPatterns = currentLens == LumaLens.PATTERNS
            LensTab(
                label = "Patterns",
                activeIcon = Icons.Filled.Hub,
                inactiveIcon = Icons.Outlined.Hub,
                isSelected = isPatterns,
                accentColor = LumaCyan,
                onClick = { onLensSelect(LumaLens.PATTERNS) },
                tag = "nav_patterns",
                modifier = Modifier.weight(if (isPatterns) 1.4f else 1f)
            )

            // 6. Profile / Mirror
            val isMirror = currentLens == LumaLens.MIRROR
            LensTab(
                label = "Mirror",
                activeIcon = Icons.Filled.AutoAwesome,
                inactiveIcon = Icons.Outlined.AutoAwesome,
                isSelected = isMirror,
                accentColor = LumaCyan,
                onClick = { onLensSelect(LumaLens.MIRROR) },
                tag = "nav_mirror",
                modifier = Modifier.weight(if (isMirror) 1.4f else 1f)
            )
        }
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

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                role = Role.Tab,
                onClick = {
                    haptics.tick()
                    onClick()
                }
            )
            .padding(vertical = 4.dp, horizontal = 1.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = activeIcon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LumaTextPrimary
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
                    .clip(RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = inactiveIcon,
                    contentDescription = label,
                    tint = LumaTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
