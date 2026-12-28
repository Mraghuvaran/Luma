package com.example.ui.screens.dialogs

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.ConnectedSourceEntity
import com.example.ui.components.LumaButton
import com.example.ui.theme.EditorialMonoNumberStyle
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
import com.example.ui.viewmodel.LumaUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Editorial Integrations Hub Dialog
 * High-precision on-device telemetry hub managing:
 * - Calendars (Google Calendar & Outlook)
 * - Work Collaboration (Microsoft Teams & Slack)
 * - Transactional Messages & Bank SMS for instant expense ingestion
 * - Notes Apps & Obsidian Markdown Journal
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrationsHubDialog(
    uiState: LumaUiState,
    onDismiss: () -> Unit,
    onToggleSource: (ConnectedSourceEntity) -> Unit,
    onOpenConsentDetail: (ConnectedSourceEntity) -> Unit,
    onSyncAll: (onComplete: (syncedCount: Int, skippedCount: Int) -> Unit) -> Unit,
    onSyncSingle: (String) -> Unit,
    onScanDevice: (String, (Int, String) -> Unit) -> Unit,
    onIngestBankSms: (String, (Boolean, String) -> Unit) -> Unit,
    onIngestCalendarEvent: (String, Int, String, (Boolean, String) -> Unit) -> Unit,
    onIngestWorkSignal: (String, String, Int, Boolean, (Boolean, String) -> Unit) -> Unit,
    onIngestNote: (String, String, String, (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isSyncingAll by remember { mutableStateOf(false) }

    // Active sandbox tab: 0 = SMS Expenses, 1 = Notes & Journal, 2 = Calendar & Teams/Slack
    var activeSandboxTab by remember { mutableStateOf(0) }

    // Sandbox Inputs
    var smsInputText by remember {
        mutableStateOf("Sent Rs 450.00 from HDFC Bank to Swiggy on 18-Sep-26 UPI ref 429381.")
    }
    var noteTitle by remember { mutableStateOf("Personal OS Architecture Review") }
    var noteBody by remember {
        mutableStateOf("Synthesized multi-domain telemetry models. #PersonalOS #Architecture\nDecision: Commit to 100% on-device local SQLite without cloud dependencies.")
    }
    var calEventTitle by remember { mutableStateOf("Systems Architecture Design Sync") }
    var calDurationMinutes by remember { mutableStateOf(60) }
    var calPlatform by remember { mutableStateOf("Google Calendar") }

    var lastActionResult by remember { mutableStateOf<String?>(null) }
    // true = ingested, false = failed, null = informational device-scan notice.
    var lastActionWasSuccess by remember { mutableStateOf<Boolean?>(null) }
    var deviceScanNotices by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val handleScanResult: (String, Int, String) -> Unit = { sourceId, imported, message ->
        deviceScanNotices = deviceScanNotices + (sourceId to message)
        lastActionResult = message
        lastActionWasSuccess = null
        Toast.makeText(
            context,
            if (imported > 0) "$imported imported from device" else message,
            Toast.LENGTH_SHORT
        ).show()
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onScanDevice("calendar") { imported, message -> handleScanResult("calendar", imported, message) }
        } else {
            Toast.makeText(
                context,
                "Calendar access stays off — paste events manually instead.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onScanDevice("sms_expenses") { imported, message -> handleScanResult("sms_expenses", imported, message) }
        } else {
            Toast.makeText(
                context,
                "Message access stays off — paste bank alerts manually instead.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Honest permission flow: scan immediately if already granted, otherwise ask first.
    val requestDeviceScan: (String) -> Unit = { sourceId ->
        val permission =
            if (sourceId == "calendar") Manifest.permission.READ_CALENDAR else Manifest.permission.READ_SMS
        val launcher =
            if (sourceId == "calendar") calendarPermissionLauncher else smsPermissionLauncher
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            onScanDevice(sourceId) { imported, message -> handleScanResult(sourceId, imported, message) }
        } else {
            launcher.launch(permission)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumaDeepNavy,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
                .testTag("integrations_hub_sheet")
        ) {
            // Top Navigation & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ON-DEVICE CONDUITS",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumaCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Integrations & Signals",
                        style = MaterialTheme.typography.headlineSmall,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).testTag("close_integrations_hub")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Overview Status & Sync All Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val activeCount = uiState.sources.count { it.isConnected }
                        val totalSignals = uiState.sources.sumOf { it.itemCount }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = LumaMint,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Local Telemetry Active",
                                color = LumaMint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$activeCount connected conduits · $totalSignals signals ingested",
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaTextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderGlowing, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isSyncingAll) {
                                isSyncingAll = true
                                onSyncAll { syncedCount, skippedCount ->
                                    isSyncingAll = false
                                    val message = when {
                                        syncedCount > 0 && skippedCount > 0 ->
                                            "Synced $syncedCount source${if (syncedCount == 1) "" else "s"} · skipped $skippedCount needing permissions"
                                        syncedCount > 0 ->
                                            "Synced $syncedCount source${if (syncedCount == 1) "" else "s"}"
                                        skippedCount > 0 ->
                                            "Skipped $skippedCount source${if (skippedCount == 1) "" else "s"} needing permissions"
                                        else ->
                                            "Nothing to sync — no connected conduits."
                                    }
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("sync_all_sources_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSyncingAll) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp,
                                    color = LumaCyan
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = LumaCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sync All",
                                color = LumaTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 1: Active Conduits
            Text(
                text = "Connected Conduits",
                style = MaterialTheme.typography.titleSmall,
                color = LumaTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.sources.forEach { source ->
                    val supportsDeviceScan =
                        source.sourceId == "calendar" || source.sourceId == "sms_expenses"
                    ConduitCard(
                        source = source,
                        scanNotice = deviceScanNotices[source.sourceId],
                        onToggle = { onToggleSource(source) },
                        onConfigure = { onOpenConsentDetail(source) },
                        onSync = {
                            onSyncSingle(source.sourceId)
                            Toast.makeText(context, "${source.displayName} refreshed", Toast.LENGTH_SHORT).show()
                        },
                        onScanDevice = if (supportsDeviceScan) {
                            { requestDeviceScan(source.sourceId) }
                        } else {
                            null
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 2: Interactive Sovereign Ingestion Sandbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Signal Ingestion Sandbox",
                        style = MaterialTheme.typography.titleSmall,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Simulate and test real local parsers on your device",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextMuted,
                        fontSize = 11.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = LumaMint,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "100% Local",
                        color = LumaMint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Sandbox Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(4.dp)
            ) {
                SandboxTabButton(
                    label = "Bank SMS",
                    icon = Icons.Default.Sms,
                    isSelected = activeSandboxTab == 0,
                    onClick = { activeSandboxTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                SandboxTabButton(
                    label = "Notes App",
                    icon = Icons.Default.Description,
                    isSelected = activeSandboxTab == 1,
                    onClick = { activeSandboxTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                SandboxTabButton(
                    label = "Calendar & Work",
                    icon = Icons.Default.CalendarMonth,
                    isSelected = activeSandboxTab == 2,
                    onClick = { activeSandboxTab = 2 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sandbox Form Containers
            when (activeSandboxTab) {
                // Tab 0: Bank SMS & Transactional Ingestor
                0 -> {
                    SandboxSmsSection(
                        smsText = smsInputText,
                        onSmsChange = { smsInputText = it },
                        onSelectPreset = { smsInputText = it },
                        onIngest = {
                            onIngestBankSms(smsInputText) { success, msg ->
                                lastActionResult = msg
                                lastActionWasSuccess = success
                                if (success) {
                                    Toast.makeText(context, "Expense parsed and logged!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }

                // Tab 1: Notes & Markdown Journal Ingestor
                1 -> {
                    SandboxNotesSection(
                        title = noteTitle,
                        content = noteBody,
                        onTitleChange = { noteTitle = it },
                        onContentChange = { noteBody = it },
                        onSelectPreset = { t, c ->
                            noteTitle = t
                            noteBody = c
                        },
                        onIngest = {
                            onIngestNote(noteTitle, noteBody, "Obsidian") { success, msg ->
                                lastActionResult = msg
                                lastActionWasSuccess = success
                                if (success) {
                                    Toast.makeText(context, "Note & thoughts ingested!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }

                // Tab 2: Calendar, Teams, Slack Ingestor
                2 -> {
                    SandboxCalendarWorkSection(
                        title = calEventTitle,
                        onTitleChange = { calEventTitle = it },
                        duration = calDurationMinutes,
                        onDurationChange = { calDurationMinutes = it },
                        platform = calPlatform,
                        onPlatformChange = { calPlatform = it },
                        onIngest = {
                            if (calPlatform.contains("Calendar", ignoreCase = true) || calPlatform.contains("Outlook", ignoreCase = true)) {
                                onIngestCalendarEvent(calEventTitle, calDurationMinutes, calPlatform) { success, msg ->
                                    lastActionResult = msg
                                    lastActionWasSuccess = success
                                    if (success) {
                                        Toast.makeText(context, "Event added to Time stream", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                onIngestWorkSignal(calPlatform, calEventTitle, calDurationMinutes, true) { success, msg ->
                                    lastActionResult = msg
                                    lastActionWasSuccess = success
                                    if (success) {
                                        Toast.makeText(context, "Work activity logged", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // Feedback Banner — success, failure, or neutral device-scan notice.
            AnimatedVisibility(visible = lastActionResult != null) {
                lastActionResult?.let { msg ->
                    val bannerAccent = when (lastActionWasSuccess) {
                        true -> LumaMint
                        false -> LumaCoral
                        null -> LumaCyan
                    }
                    val bannerIcon = when (lastActionWasSuccess) {
                        true -> Icons.Default.CheckCircle
                        false -> Icons.Default.ErrorOutline
                        null -> Icons.Default.Info
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, bannerAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = bannerIcon,
                                contentDescription = null,
                                tint = bannerAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = LumaTextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// =========================================================================
// CONDUIT ITEM CARD
// =========================================================================

@Composable
private fun ConduitCard(
    source: ConnectedSourceEntity,
    scanNotice: String?,
    onToggle: () -> Unit,
    onConfigure: () -> Unit,
    onSync: () -> Unit,
    onScanDevice: (() -> Unit)?
) {
    val icon = when (source.sourceId) {
        "calendar" -> Icons.Default.CalendarMonth
        "teams" -> Icons.Default.Groups
        "slack" -> Icons.Default.Chat
        "sms_expenses" -> Icons.Default.Sms
        "notes_app" -> Icons.Default.Description
        else -> Icons.Default.Link
    }

    val accent = when (source.sourceId) {
        "calendar" -> LumaAmber
        "teams" -> LumaCyan
        "slack" -> LumaViolet
        "sms_expenses" -> LumaMint
        "notes_app" -> LumaCoral
        else -> LumaCyan
    }

    val timeFormatted = remember(source.lastSyncTimestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(source.lastSyncTimestamp))
    }

    val description = conduitDescription(source)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
            .padding(14.dp)
            .testTag("conduit_card_${source.sourceId}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = source.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = LumaTextPrimary
                        )
                        Text(
                            text = if (source.isConnected) "${source.itemCount} signals · Synced at $timeFormatted" else "Disconnected",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (source.isConnected) LumaMint else LumaTextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Switch(
                    checked = source.isConnected,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LumaDeepNavy,
                        checkedTrackColor = LumaMint,
                        uncheckedThumbColor = LumaTextMuted,
                        uncheckedTrackColor = LumaSurfaceElevated
                    ),
                    modifier = Modifier.testTag("toggle_conduit_${source.sourceId}")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = LumaTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            if (scanNotice != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = LumaMint,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = scanNotice,
                        fontSize = 10.sp,
                        color = LumaMint,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = source.permissionsGranted,
                    fontSize = 10.sp,
                    color = LumaTextMuted
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onScanDevice != null && source.isConnected) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(LumaSurfaceElevated)
                                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(6.dp))
                                .clickable(onClick = onScanDevice)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("scan_device_${source.sourceId}")
                        ) {
                            Text(text = "Scan device now", fontSize = 11.sp, color = LumaCyan, fontWeight = FontWeight.Medium)
                        }
                    } else if (source.isConnected) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(LumaSurfaceElevated)
                                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(6.dp))
                                .clickable(onClick = onSync)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(text = "Sync Now", fontSize = 11.sp, color = LumaCyan, fontWeight = FontWeight.Medium)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable(onClick = onConfigure)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(text = "Details & Consent", fontSize = 11.sp, color = LumaTextSecondary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private fun conduitDescription(source: ConnectedSourceEntity): String = when (source.sourceId) {
    "teams" -> "No system API on Android. Paste meeting notes below to record the time."
    "slack" -> "No system API on Android. Paste threads or huddle notes below to record the time."
    "notes_app" -> "No system API on Android. Paste note text below to capture thoughts and decisions."
    else -> source.description
}

// =========================================================================
// SANDBOX SUB-SECTIONS
// =========================================================================

@Composable
private fun SandboxTabButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) LumaSurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) LumaCyan else LumaTextMuted,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) LumaTextPrimary else LumaTextMuted
            )
        }
    }
}

@Composable
private fun SandboxSmsSection(
    smsText: String,
    onSmsChange: (String) -> Unit,
    onSelectPreset: (String) -> Unit,
    onIngest: () -> Unit
) {
    Column {
        Text(
            text = "Quick Presets:",
            fontSize = 11.sp,
            color = LumaTextMuted,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PresetChip("Swiggy ₹450 (UPI)") {
                onSelectPreset("Sent Rs 450.00 from HDFC Bank to Swiggy on 18-Sep-26 UPI ref 429381.")
            }
            PresetChip("Starbucks ₹1,200 (UPI)") {
                onSelectPreset("Acct XX1092 debited INR 1,200.00 for Starbucks UPI:9384920 on 18-Sep.")
            }
            PresetChip("Zomato ₹320 (GPay)") {
                onSelectPreset("Paid Rs 320.00 to Zomato via GPay ref 91823.")
            }
            PresetChip("Amazon ₹3,499 (Card)") {
                onSelectPreset("Paid Rs 3,499 for Ergonomic Supplies on Amazon via Card ref 1092.")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = smsText,
            onValueChange = onSmsChange,
            modifier = Modifier.fillMaxWidth().testTag("sms_input_field"),
            minLines = 3,
            maxLines = 4,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = LumaTextPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LumaSurface,
                unfocusedContainerColor = LumaSurface,
                focusedBorderColor = LumaCyan,
                unfocusedBorderColor = LumaBorderSubtle
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        LumaButton(
            text = "Parse & Ingest into Expenses",
            onClick = onIngest,
            isPrimary = true,
            accentColor = LumaMint,
            modifier = Modifier.fillMaxWidth().testTag("ingest_sms_button")
        )
    }
}

@Composable
private fun SandboxNotesSection(
    title: String,
    content: String,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onSelectPreset: (String, String) -> Unit,
    onIngest: () -> Unit
) {
    Column {
        Text(
            text = "Quick Markdown Presets:",
            fontSize = 11.sp,
            color = LumaTextMuted,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PresetChip("Obsidian Architecture Note") {
                onSelectPreset(
                    "Personal OS Architecture",
                    "Synthesized multi-domain telemetry models. #PersonalOS #Architecture\nDecision: Commit to 100% on-device local SQLite without cloud dependencies."
                )
            }
            PresetChip("Weekly Strategy & Runway") {
                onSelectPreset(
                    "Runway & Product Thesis",
                    "Financial discipline directly fuels sovereign engineering speed. #Runway #Product\nDecision: Hold consulting hours to under 12 hours weekly to preserve deep work."
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier.fillMaxWidth().testTag("note_title_field"),
            label = { Text("Note Title", fontSize = 11.sp) },
            textStyle = MaterialTheme.typography.bodySmall.copy(color = LumaTextPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LumaSurface,
                unfocusedContainerColor = LumaSurface,
                focusedBorderColor = LumaViolet,
                unfocusedBorderColor = LumaBorderSubtle
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = content,
            onValueChange = onContentChange,
            modifier = Modifier.fillMaxWidth().testTag("note_content_field"),
            label = { Text("Markdown Body with #tags and Decisions", fontSize = 11.sp) },
            minLines = 3,
            maxLines = 5,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = LumaTextPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LumaSurface,
                unfocusedContainerColor = LumaSurface,
                focusedBorderColor = LumaViolet,
                unfocusedBorderColor = LumaBorderSubtle
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        LumaButton(
            text = "Ingest Note, Tags & Decisions",
            onClick = onIngest,
            isPrimary = true,
            accentColor = LumaViolet,
            modifier = Modifier.fillMaxWidth().testTag("ingest_note_button")
        )
    }
}

@Composable
private fun SandboxCalendarWorkSection(
    title: String,
    onTitleChange: (String) -> Unit,
    duration: Int,
    onDurationChange: (Int) -> Unit,
    platform: String,
    onPlatformChange: (String) -> Unit,
    onIngest: () -> Unit
) {
    Column {
        Text(
            text = "Conduit Platform:",
            fontSize = 11.sp,
            color = LumaTextMuted,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Google Calendar", "Microsoft Teams", "Slack", "Outlook").forEach { p ->
                val isSel = platform == p
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSel) LumaAmber.copy(alpha = 0.15f) else LumaSurface)
                        .border(1.dp, if (isSel) LumaAmber else LumaBorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { onPlatformChange(p) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = p,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSel) LumaAmber else LumaTextSecondary
                    )
                }
            }
        }

        if (platform == "Microsoft Teams" || platform == "Slack") {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No system API on Android — this logs a manual entry. Paste the call title and choose its duration.",
                fontSize = 10.sp,
                color = LumaTextMuted,
                lineHeight = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier.fillMaxWidth().testTag("cal_title_field"),
            label = { Text("Event / Call Title", fontSize = 11.sp) },
            textStyle = MaterialTheme.typography.bodySmall.copy(color = LumaTextPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LumaSurface,
                unfocusedContainerColor = LumaSurface,
                focusedBorderColor = LumaAmber,
                unfocusedBorderColor = LumaBorderSubtle
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Duration:", fontSize = 11.sp, color = LumaTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30, 45, 60, 90).forEach { mins ->
                    val isSel = duration == mins
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) LumaAmber.copy(alpha = 0.2f) else LumaSurface)
                            .border(1.dp, if (isSel) LumaAmber else LumaBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable { onDurationChange(mins) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${mins}m",
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) LumaAmber else LumaTextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LumaButton(
            text = "Ingest into Time & Activity Stream",
            onClick = onIngest,
            isPrimary = true,
            accentColor = LumaAmber,
            modifier = Modifier.fillMaxWidth().testTag("ingest_calendar_button")
        )
    }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(LumaSurfaceElevated)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = LumaTextSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}
