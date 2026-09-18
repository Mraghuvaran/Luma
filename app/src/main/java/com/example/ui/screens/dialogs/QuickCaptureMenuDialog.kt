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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.RecordVoiceOver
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
import com.example.ui.theme.LumaBorderGlowing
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
 * Creative UI Pattern — Central Quick Action Menu (§6)
 * Multi-action sheet offering access to captures and autonomous tools.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureMenuDialog(
    onDismiss: () -> Unit,
    onSelectExpense: () -> Unit,
    onSelectThought: () -> Unit,
    onSelectDecision: () -> Unit,
    onSelectChapter: () -> Unit,
    onSelectReport: () -> Unit,
    onSelectVault: () -> Unit,
    onSelectIntegrations: () -> Unit,
    onSelectGeminiStudio: (Int) -> Unit = {}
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
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Quick Action & Lens Tools",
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

            // 6 Grid/List Actions
            QuickActionTile(
                title = "Log Expense",
                subtitle = "Signature fast capture (Amount → Category → Note)",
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
                title = "Plant Thought",
                subtitle = "Seed ideas, reflections, and audio memos",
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
                title = "Record Decision",
                subtitle = "Bet prediction, confidence calibration, and outcome review",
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
                title = "Begin Life Chapter",
                subtitle = "Delineate transitions, themes, and life eras",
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
                title = "Autonomous State of Life Report",
                subtitle = "Executive 30-day cross-domain reflection synthesis",
                icon = Icons.Default.AutoAwesome,
                accent = LumaCyan,
                onClick = {
                    onDismiss()
                    onSelectReport()
                },
                tag = "quick_tile_report"
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Gemini Intelligence Studio Flagship Actions
            QuickActionTile(
                title = "Gemini Multi-turn Chatbot",
                subtitle = "Pro, Flash & Flash-Lite models with custom persona roles",
                icon = Icons.Default.SmartToy,
                accent = LumaCyan,
                onClick = {
                    onDismiss()
                    onSelectGeminiStudio(0)
                },
                tag = "quick_tile_gemini_chat"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Transcribe Audio (gemini-3.5-transcribe)",
                subtitle = "Microphone speech transcription into thoughts & expenses",
                icon = Icons.Default.GraphicEq,
                accent = LumaMint,
                onClick = {
                    onDismiss()
                    onSelectGeminiStudio(1)
                },
                tag = "quick_tile_gemini_transcribe"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Live Voice Conversation (gemini-3.8-live)",
                subtitle = "Real-time speech dialogue with Live API and voice response",
                icon = Icons.Default.RecordVoiceOver,
                accent = LumaViolet,
                onClick = {
                    onDismiss()
                    onSelectGeminiStudio(2)
                },
                tag = "quick_tile_gemini_live"
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuickActionTile(
                title = "Integrations & Data Conduits",
                subtitle = "Calendars, Teams, Slack, SMS expenses, and Notes app",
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
                title = "Sovereign Vault & JSON Export",
                subtitle = "100% on-device database metrics and portable backup",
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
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
