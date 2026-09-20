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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.example.ui.components.rememberLumaHaptics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet

/**
 * Creative UI Pattern — Central Quick Action Menu (§6)
 * Multi-action sheet offering access to captures and autonomous tools.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureMenuDialog(
    onDismiss: () -> Unit,
    onSelectExpense: () -> Unit,
    onSelectThought: () -> Unit,
    onSelectActivity: () -> Unit = {},
    onSelectDecision: () -> Unit,
    onSelectChapter: () -> Unit,
    onSelectReport: () -> Unit,
    onSelectVault: () -> Unit,
    onSelectIntegrations: () -> Unit,
    onSelectAgentChat: () -> Unit = {}
) {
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
                .testTag("quick_action_menu_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LUMA PERSONAL OS",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumaCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Quick Actions & Creation",
                        style = MaterialTheme.typography.titleMedium,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_quick_action_menu")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Grid/List Actions
            QuickActionTile(
                title = "Ask the agent",
                subtitle = "Questions, lookups and changes across all your records",
                icon = Icons.Default.SmartToy,
                accent = LumaCyan,
                onClick = {
                    onDismiss()
                    onSelectAgentChat()
                },
                tag = "quick_tile_agent"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Log expense",
                subtitle = "Amount, category, note — done in seconds",
                icon = Icons.Default.AccountBalanceWallet,
                accent = LumaCyan,
                onClick = {
                    onDismiss()
                    onSelectExpense()
                },
                tag = "quick_tile_expense"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Log time",
                subtitle = "Focus blocks, meetings, workouts",
                icon = Icons.Default.Schedule,
                accent = LumaAmber,
                onClick = {
                    onDismiss()
                    onSelectActivity()
                },
                tag = "quick_tile_activity"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Write a thought",
                subtitle = "Ideas, reflections, memos",
                icon = Icons.Default.Psychology,
                accent = LumaViolet,
                onClick = {
                    onDismiss()
                    onSelectThought()
                },
                tag = "quick_tile_thought"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Record a decision",
                subtitle = "The call, your conviction, and what happened",
                icon = Icons.Default.QueryStats,
                accent = LumaCoral,
                onClick = {
                    onDismiss()
                    onSelectDecision()
                },
                tag = "quick_tile_decision"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Start a chapter",
                subtitle = "Mark a new era and what it means",
                icon = Icons.Default.Flag,
                accent = LumaAmber,
                onClick = {
                    onDismiss()
                    onSelectChapter()
                },
                tag = "quick_tile_chapter"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Monthly review",
                subtitle = "Thirty days across money, time and mind",
                icon = Icons.Default.AutoAwesome,
                accent = LumaCyan,
                onClick = {
                    onDismiss()
                    onSelectReport()
                },
                tag = "quick_tile_report"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Connections",
                subtitle = "Calendar, messages, notes and work apps",
                icon = Icons.Default.Hub,
                accent = LumaCyan,
                onClick = {
                    onDismiss()
                    onSelectIntegrations()
                },
                tag = "quick_tile_integrations"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Vault & export",
                subtitle = "Your data, backed up as portable JSON",
                icon = Icons.Default.Shield,
                accent = LumaMint,
                onClick = {
                    onDismiss()
                    onSelectVault()
                },
                tag = "quick_tile_vault"
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    val haptics = rememberLumaHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .clickable(
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = {
                    haptics.confirm()
                    onClick()
                }
            )
            .padding(14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LumaTextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}
