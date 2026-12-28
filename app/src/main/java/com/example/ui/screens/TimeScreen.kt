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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimeActivityEntity
import com.example.ui.components.DomainBadge
import com.example.ui.components.LumaButton
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalLumaAdaptiveScale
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Luma Time Experience (§7 Stage 2, §15)
 * Represents time as a continuous river rather than rigid hour slots.
 * Connects meeting load to energy and personal rhythm.
 */
@Composable
fun TimeScreen(
    uiState: LumaUiState,
    onOpenSourceSettings: () -> Unit,
    onOpenAddActivity: (() -> Unit)? = null,
    onInspectActivity: ((TimeActivityEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val totalMinutes = uiState.activities.sumOf { it.durationMinutes }
    val meetingMinutes = uiState.activities.filter { it.activityType == "Meeting" }.sumOf { it.durationMinutes }
    val focusMinutes = uiState.activities.filter { it.activityType == "Deep Work" }.sumOf { it.durationMinutes }
    val workoutMinutes = uiState.activities.filter { it.activityType == "Workout" }.sumOf { it.durationMinutes }
    val adaptiveScale = LocalLumaAdaptiveScale.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("luma_time_screen_container")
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
            modifier = contentModifier.testTag("luma_time_screen"),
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
                        text = "SCHEDULE & RHYTHM",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp,
                            color = LumaTextMuted
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Calendar source sync status pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurfaceElevated)
                                .border(1.dp, LumaAmber.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenSourceSettings)
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = LumaAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Calendar: manual scan",
                                    color = LumaTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (onOpenAddActivity != null) {
                            LumaButton(
                                text = "+ Log",
                                onClick = onOpenAddActivity,
                                isPrimary = true,
                                accentColor = LumaAmber,
                                modifier = Modifier.testTag("time_add_button")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Time Architecture",
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = LumaTextPrimary
                    )
                )
            }
        }

        // 2. Time Allocation Breakdown Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeMetricPill(
                    label = "Deep Focus",
                    hours = String.format(Locale.getDefault(), "%.1fh", focusMinutes / 60f),
                    color = LumaCyan,
                    modifier = Modifier.weight(1f)
                )

                TimeMetricPill(
                    label = "Meetings",
                    hours = String.format(Locale.getDefault(), "%.1fh", meetingMinutes / 60f),
                    color = LumaAmber,
                    modifier = Modifier.weight(1f)
                )

                TimeMetricPill(
                    label = "Movement",
                    hours = String.format(Locale.getDefault(), "%.1fh", workoutMinutes / 60f),
                    color = LumaMint,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Meeting Load & Rhythm Analysis
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Energy & Schedule Density",
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(LumaAmber.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Context Factor", color = LumaAmber, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Context factor weighs your meeting load against focus time, computed from the activities you log.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LumaTextSecondary,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val focusRatio = if (totalMinutes > 0) (focusMinutes.toFloat() / totalMinutes).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { if (focusRatio.isNaN()) 0f else focusRatio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = LumaCyan,
                        trackColor = LumaAmber
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val hasTimeData = totalMinutes > 0
                        val focusLabel = if (hasTimeData) "${(focusRatio * 100).toInt()}%" else "—%"
                        val meetingLabel = if (hasTimeData) "${100 - (focusRatio * 100).toInt()}%" else "—%"
                        Text(
                            text = "● Focus Hours ($focusLabel)",
                            fontSize = 11.sp,
                            color = LumaCyan
                        )
                        Text(
                            text = "● Meeting Hours ($meetingLabel)",
                            fontSize = 11.sp,
                            color = LumaAmber
                        )
                    }
                }
            }
        }

        // 4. Activity River Stream
        item {
            Text(
                text = "Chronological Stream",
                style = MaterialTheme.typography.titleMedium,
                color = LumaTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (uiState.activities.isEmpty()) {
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
                        text = "No focus blocks or events recorded yet. Sync your device calendar or tap + Log to track deep work.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextMuted
                    )
                }
            }
        } else {
            items(uiState.activities, key = { it.id }) { activity ->
                ActivityStreamItem(
                    activity = activity,
                    onClick = { onInspectActivity?.invoke(activity) }
                )
            }
        }
    }
    }
}

@Composable
private fun TimeMetricPill(
    label: String,
    hours: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextMuted,
                fontSize = 9.sp,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = hours,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivityStreamItem(
    activity: TimeActivityEntity,
    onClick: (() -> Unit)? = null
) {
    val dateFormat = SimpleDateFormat("h:mm a · EEE", Locale.getDefault())
    val formattedTime = dateFormat.format(Date(activity.timestamp))

    val color = when (activity.activityType) {
        "Meeting" -> LumaAmber
        "Deep Work" -> LumaCyan
        "Workout" -> LumaMint
        "Social" -> LumaViolet
        else -> LumaCoral
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .then(clickMod)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$formattedTime · ${activity.durationMinutes} minutes",
                style = MaterialTheme.typography.bodySmall,
                color = LumaTextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(LumaSurfaceElevated)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = activity.activityType,
                    fontSize = 10.sp,
                    color = color,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = activity.connectedSource,
                fontSize = 10.sp,
                color = LumaTextMuted
            )
        }
    }
}
