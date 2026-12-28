package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConnectedSourceEntity
import com.example.data.model.LifeChapterEntity
import com.example.data.model.PatternInsightEntity
import com.example.ui.components.InsightCard
import com.example.ui.components.rememberLumaHaptics
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalLumaAdaptiveScale
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import com.example.ui.viewmodel.LumaUiState
import com.example.ui.util.LumaFormatUtils

/**
 * Luma Life & Personal OS Experience (§7 Stage 4, 7, 8 & §13, §35)
 * The grand synthesis of cross-domain life reality, connected sources, and life chapters.
 */
@Composable
fun LifeScreen(
    uiState: LumaUiState,
    onOpenSourceConsent: (ConnectedSourceEntity) -> Unit,
    onOpenReflectionReport: () -> Unit = {},
    onOpenSovereignVault: () -> Unit = {},
    onOpenAddChapter: () -> Unit = {},
    onOpenIntegrationsHub: () -> Unit = {},
    onInspectChapter: ((LifeChapterEntity) -> Unit)? = null,
    onOpenInsight: (PatternInsightEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val mirror = uiState.mirrorSummary
    val adaptiveScale = LocalLumaAdaptiveScale.current
    val risoTheme = LocalRisoTheme.current
    val haptics = rememberLumaHaptics()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("luma_mirror_screen_container")
    ) {
        val maxWidthDp = maxWidth
        val contentModifier = if (maxWidthDp > adaptiveScale.spacing.maxContentWidth) {
            Modifier
                .widthIn(max = adaptiveScale.spacing.maxContentWidth)
                .align(Alignment.TopCenter)
                .fillMaxSize()
        } else {
            Modifier.fillMaxSize()
        }

        LazyColumn(
            modifier = contentModifier.testTag("luma_mirror_screen"),
            contentPadding = PaddingValues(
                start = adaptiveScale.spacing.horizontalScreenPadding,
                end = adaptiveScale.spacing.horizontalScreenPadding,
                top = 16.dp,
                bottom = adaptiveScale.spacing.bottomDockClearance
            ),
            verticalArrangement = Arrangement.spacedBy(adaptiveScale.spacing.sectionSpacing)
        ) {
        // 1. Header
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SYNTHESIS & GOVERNANCE",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp,
                            color = LumaTextMuted
                        )
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Light / Dark Theme Mode Toggle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(risoTheme.cardColor)
                                .border(1.2.dp, risoTheme.inkColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptics.confirm()
                                        risoTheme.toggleTheme()
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("life_toggle_theme_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (risoTheme.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (risoTheme.isDark) "Switch to Light Theme" else "Switch to Dark Theme",
                                tint = risoTheme.inkColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurfaceElevated)
                                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenReflectionReport)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("open_reflection_report_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = LumaCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Life Report",
                                    color = LumaTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Life",
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = LumaTextPrimary
                    )
                )
            }
        }

        // 2. The 30-Day Mirror Canvas
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monthly Reflection",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()) },
                            color = LumaTextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 6 Domain Stat Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DomainTile("Money", LumaFormatUtils.formatRupees(mirror.moneySpent.toInt()), LumaCyan, modifier = Modifier.weight(1f))
                        DomainTile("Work", "${mirror.timeWorkHours.toInt()}h", LumaAmber, modifier = Modifier.weight(1f))
                        DomainTile("Workout", "${mirror.workoutsCount}", LumaMint, modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DomainTile("Social", "${mirror.socialEventsCount}", LumaViolet, modifier = Modifier.weight(1f))
                        DomainTile("Learning", "${mirror.learningSessionsCount}", LumaCoral, modifier = Modifier.weight(1f))
                        DomainTile("Projects", "${mirror.projectMentionsCount}", LumaCyan, modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Synthesis Quote Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "“${mirror.mirrorSynthesis}”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LumaTextPrimary,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 22.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "— Synthesis Summary",
                                style = MaterialTheme.typography.labelSmall,
                                color = LumaTextMuted
                            )
                        }
                    }
                }
            }
        }

        // 2b. Noticed Patterns — compact cross-domain hypotheses (up to 3)
        if (uiState.insights.isNotEmpty()) {
            item {
                Text(
                    text = "Noticed Patterns",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(uiState.insights.take(3), key = { "insight_${it.id}" }) { insight ->
                InsightCard(
                    insight = insight,
                    onExploreEvidence = { onOpenInsight(insight) },
                    onDismiss = {},
                    onSave = {},
                    onCorrect = { onOpenInsight(insight) }
                )
            }
        }

        // 3. Life Chapters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Life Chapters",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAddChapter)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("open_add_chapter_button")
                ) {
                    Text(
                        text = "+ New Chapter",
                        color = LumaTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (uiState.chapters.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LumaSurface)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No life chapters recorded yet. Tap + New Chapter to mark key epochs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextMuted
                    )
                }
            }
        } else {
            items(uiState.chapters, key = { "chapter_${it.id}" }) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    onClick = { onInspectChapter?.invoke(chapter) }
                )
            }
        }

        // 4. Connected Sources & Sovereign Data Governance
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Data Sources",
                        style = MaterialTheme.typography.titleMedium,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "On-device storage · No background sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenIntegrationsHub)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("open_integrations_hub_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = null,
                                tint = LumaCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Hub",
                                color = LumaCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenSovereignVault)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("open_sovereign_vault_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = LumaMint,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Vault",
                                color = LumaTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Integrations Callout Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenIntegrationsHub)
                    .padding(14.dp)
                    .testTag("integrations_hub_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Local Signals & Conduits",
                            style = MaterialTheme.typography.titleSmall,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Calendar events, Microsoft Teams calls, Slack channels, bank SMS debits, and Notes app markdown parsed 100% on-device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextSecondary,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaCyan.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(text = "Manage & Test", color = LumaCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        items(uiState.sources, key = { it.sourceId }) { source ->
            SourceItemRow(
                source = source,
                onClick = { onOpenSourceConsent(source) }
            )
        }

        // 5. System Trust & Provenance Guarantee Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = LumaMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Privacy & Local Guarantee",
                            style = MaterialTheme.typography.titleSmall,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Your financial signals, time calendars, and thought journals live in your local on-device database. No telemetry and no analytics. The one exception: when you use the agent chat or pattern analysis, the relevant records are sent to Google's Gemini API for processing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun DomainTile(domain: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LumaSurface)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = domain,
            fontSize = 11.sp,
            color = LumaTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChapterCard(
    chapter: LifeChapterEntity,
    onClick: (() -> Unit)? = null
) {
    val isCurrent = chapter.endDate == null
    val dateFormat = java.text.SimpleDateFormat("MMM yyyy", java.util.Locale.getDefault())
    val startStr = dateFormat.format(java.util.Date(chapter.startDate))
    val endStr = chapter.endDate?.let { dateFormat.format(java.util.Date(it)) } ?: "Present"

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LumaSurface)
            .border(
                1.dp,
                if (isCurrent) LumaAmber.copy(alpha = 0.4f) else LumaBorderSubtle,
                RoundedCornerShape(18.dp)
            )
            .then(clickMod)
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isCurrent) LumaAmber.copy(alpha = 0.15f) else LumaSurfaceElevated)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isCurrent) "ACTIVE CHAPTER" else "PAST CHAPTER",
                        color = if (isCurrent) LumaAmber else LumaTextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Text(
                    text = "$startStr → $endStr",
                    fontSize = 11.sp,
                    color = LumaTextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = chapter.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = chapter.description,
                style = MaterialTheme.typography.bodyMedium,
                color = LumaTextSecondary,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun SourceItemRow(
    source: ConnectedSourceEntity,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("source_row_${source.sourceId}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (source.isConnected) LumaMint.copy(alpha = 0.15f) else LumaSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (source.isConnected) Icons.Default.CheckCircle else Icons.Default.Link,
                contentDescription = null,
                tint = if (source.isConnected) LumaMint else LumaTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = source.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )
            Text(
                text = if (source.isConnected) "${source.itemCount} signals locally ingested · Active" else "Disconnected",
                style = MaterialTheme.typography.bodySmall,
                color = if (source.isConnected) LumaMint else LumaTextMuted,
                fontSize = 12.sp
            )
        }

        Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = "Configure consent",
            tint = LumaTextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
