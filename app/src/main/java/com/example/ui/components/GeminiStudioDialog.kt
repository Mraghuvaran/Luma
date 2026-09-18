package com.example.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.service.GeminiChatMessage
import com.example.service.GeminiChatRole
import com.example.service.GeminiService
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaObsidian
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaSurfaceGlow
import com.example.ui.theme.LumaSurfaceHighlight
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import com.example.ui.viewmodel.LumaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Gemini Intelligence Studio
 * Unified flagship interface providing:
 * 1. Multi-turn Chatbot (gemini-3.1-pro-preview, gemini-3.5-flash, gemini-3.1-flash-lite) with System Roles
 * 2. Audio Transcription (gemini-3.5-transcribe) using live microphone input
 * 3. Voice Conversations (models/gemini-3.8-flash / gemini-3.8-live) with real-time audio synthesis
 */
@Composable
fun GeminiStudioDialog(
    viewModel: LumaViewModel,
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    // Permission launcher for microphone recording
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasMicPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Microphone permission is needed for voice and audio features.", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = {
            viewModel.endLiveVoiceSession()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LumaObsidian.copy(alpha = 0.96f))
                .padding(horizontal = 12.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.96f)
                    .widthIn(max = 760.dp)
                    .testTag("gemini_studio_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = LumaDeepNavy,
                border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderGlowing),
                shadowElevation = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Bar
                    GeminiStudioHeader(
                        activeTab = selectedTab,
                        onClose = {
                            viewModel.endLiveVoiceSession()
                            onDismiss()
                        }
                    )

                    // Navigation Tabs (Chat, Transcribe, Voice Live)
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = LumaSurface,
                        contentColor = LumaTextPrimary,
                        edgePadding = 12.dp,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = when (selectedTab) {
                                    0 -> LumaCyan
                                    1 -> LumaMint
                                    else -> LumaViolet
                                },
                                height = 3.dp
                            )
                        },
                        divider = {
                            HorizontalDivider(color = LumaBorderSubtle)
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.SmartToy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedTab == 0) LumaCyan else LumaTextMuted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Multi-turn Chat",
                                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        )

                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedTab == 1) LumaMint else LumaTextMuted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Transcribe Audio",
                                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        )

                        Tab(
                            selected = selectedTab == 2,
                            onClick = {
                                selectedTab = 2
                                viewModel.startLiveVoiceSession()
                            },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.RecordVoiceOver,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedTab == 2) LumaViolet else LumaTextMuted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Voice Live API",
                                        fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        )
                    }

                    // Content Area per Tab
                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            0 -> GeminiChatTab(
                                viewModel = viewModel,
                                hasMicPermission = hasMicPermission,
                                onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                            )
                            1 -> GeminiTranscribeTab(
                                viewModel = viewModel,
                                hasMicPermission = hasMicPermission,
                                onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onSendToChat = { text ->
                                    viewModel.sendChatMessage(text, isAudioInput = true)
                                    selectedTab = 0
                                }
                            )
                            2 -> GeminiVoiceLiveTab(
                                viewModel = viewModel,
                                hasMicPermission = hasMicPermission,
                                onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiStudioHeader(
    activeTab: Int,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LumaSurfaceElevated)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                LumaCyan.copy(alpha = 0.8f),
                                LumaViolet.copy(alpha = 0.8f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = "Gemini",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Gemini Intelligence Studio",
                    color = LumaTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when (activeTab) {
                        0 -> "Multi-turn Chatbot • Roles & Adaptive Routing"
                        1 -> "Microphone Audio Transcription • gemini-3.5-transcribe"
                        else -> "Real-time Voice Conversation • gemini-3.8-live"
                    },
                    color = LumaTextMuted,
                    fontSize = 11.sp
                )
            }
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Close",
                tint = LumaTextSecondary
            )
        }
    }
}

// =============================================================================
// TAB 0: MULTI-TURN CHATBOT
// =============================================================================

@Composable
private fun GeminiChatTab(
    viewModel: LumaViewModel,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit
) {
    val messages by viewModel.chatMessages.collectAsState()
    val selectedModel by viewModel.selectedChatModel.collectAsState()
    val selectedRole by viewModel.selectedRole.collectAsState()
    val isGenerating by viewModel.isChatGenerating.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var showRolePicker by remember { mutableStateOf(false) }

    // Scroll to bottom on new messages
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Model Selection & Role Switcher Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(LumaSurface)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Model Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Model:",
                    color = LumaTextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                // gemini-3.1-pro-preview for complex tasks
                ChatModelChip(
                    modelId = GeminiService.MODEL_PRO,
                    displayName = "gemini-3.1-pro-preview",
                    badge = "Complex Tasks",
                    isSelected = selectedModel == GeminiService.MODEL_PRO,
                    accentColor = LumaViolet,
                    onClick = { viewModel.setChatModel(GeminiService.MODEL_PRO) }
                )

                // gemini-3.5-flash for general tasks
                ChatModelChip(
                    modelId = GeminiService.MODEL_FLASH,
                    displayName = "gemini-3.5-flash",
                    badge = "General Tasks",
                    isSelected = selectedModel == GeminiService.MODEL_FLASH,
                    accentColor = LumaCyan,
                    onClick = { viewModel.setChatModel(GeminiService.MODEL_FLASH) }
                )

                // gemini-3.1-flash-lite for fast tasks
                ChatModelChip(
                    modelId = GeminiService.MODEL_FLASH_LITE,
                    displayName = "gemini-3.1-flash-lite",
                    badge = "Fastest",
                    isSelected = selectedModel == GeminiService.MODEL_FLASH_LITE,
                    accentColor = LumaMint,
                    onClick = { viewModel.setChatModel(GeminiService.MODEL_FLASH_LITE) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // System Role Selector Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LumaCyan)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "System Role: ",
                        color = LumaTextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = selectedRole.title,
                        color = LumaTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { showRolePicker = !showRolePicker },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (showRolePicker) "Hide Roles" else "Change Role",
                            color = LumaCyan,
                            fontSize = 11.sp
                        )
                    }

                    IconButton(
                        onClick = { viewModel.clearChatHistory() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Clear Chat",
                            tint = LumaTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Expandable Roles Picker
            AnimatedVisibility(visible = showRolePicker) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .background(LumaSurfaceElevated, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Select a Chatbot Persona & System Instruction:",
                        color = LumaTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    viewModel.availableChatRoles.forEach { role ->
                        val isCurrent = role.id == selectedRole.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurrent) LumaSurfaceHighlight else Color.Transparent)
                                .clickable {
                                    viewModel.setChatRole(role)
                                    showRolePicker = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (role.id) {
                                    "deep_reasoner" -> Icons.Default.Psychology
                                    "fast_assistant" -> Icons.Default.Speed
                                    else -> Icons.Default.AutoAwesome
                                },
                                contentDescription = null,
                                tint = if (isCurrent) LumaCyan else LumaTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = role.title,
                                    color = if (isCurrent) LumaTextPrimary else LumaTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = role.subtitle,
                                    color = LumaTextMuted,
                                    fontSize = 10.sp
                                )
                            }
                            Text(
                                text = role.defaultModel.replace("gemini-", ""),
                                color = LumaTextMuted,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = LumaBorderSubtle)

        // Scrollable Messages Thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(message = msg)
            }

            if (isGenerating) {
                item {
                    GeneratingIndicatorBubble(modelName = selectedModel)
                }
            }
        }

        // Quick Agent Action Suggestions Row
        HorizontalDivider(color = LumaBorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LumaDeepNavy)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Agent Tools:",
                color = LumaTextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            val prompts = listOf(
                "📊 Overview" to "Give me an overview of my personal OS",
                "💰 Food Spend" to "How much did I spend on Food?",
                "➕ Log Expense" to "Add expense $42.50 for dinner at Olive Garden in Food",
                "🧠 Add Thought" to "Add thought: High mental clarity and flow state on system design #focus",
                "⚖️ Decisions" to "Show all my pending decisions",
                "🎯 Log Decision" to "Add decision: Deploy agent companion architecture with 90% conviction",
                "🌱 Chapters" to "Show all my life chapters"
            )

            prompts.forEach { (label, promptText) ->
                Surface(
                    onClick = {
                        inputText = promptText
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = LumaSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle)
                ) {
                    Text(
                        text = label,
                        color = LumaCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Chat Input Bar
        HorizontalDivider(color = LumaBorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LumaSurfaceElevated)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Direct mic button to dictate into chat
            IconButton(
                onClick = {
                    if (!hasMicPermission) {
                        onRequestMicPermission()
                    } else {
                        viewModel.startAudioRecording()
                    }
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(LumaSurfaceHighlight)
            ) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = "Voice Input",
                    tint = LumaMint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                placeholder = {
                    Text(
                        "Ask anything or discuss dilemmas...",
                        color = LumaTextMuted,
                        fontSize = 13.sp
                    )
                },
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = LumaDeepNavy,
                    unfocusedContainerColor = LumaDeepNavy,
                    focusedBorderColor = LumaCyan,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedTextColor = LumaTextPrimary,
                    unfocusedTextColor = LumaTextPrimary
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendChatMessage(inputText)
                        inputText = ""
                    }
                },
                enabled = inputText.isNotBlank() && !isGenerating,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (inputText.isNotBlank() && !isGenerating) LumaCyan else LumaSurfaceHighlight)
                    .testTag("chat_send_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (inputText.isNotBlank() && !isGenerating) Color.White else LumaTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatModelChip(
    modelId: String,
    displayName: String,
    badge: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.2f) else LumaSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) accentColor else LumaBorderSubtle
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) accentColor else LumaTextMuted)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = displayName,
                    color = if (isSelected) LumaTextPrimary else LumaTextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    text = badge,
                    color = if (isSelected) accentColor else LumaTextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(message: GeminiChatMessage) {
    val isUser = message.role == "user"
    val context = LocalContext.current
    val timeStr = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(if (isUser) LumaSurfaceHighlight else LumaSurface)
                .border(
                    1.dp,
                    if (isUser) LumaBorderGlowing else LumaBorderSubtle,
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .padding(12.dp)
        ) {
            // Bubble Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isUser) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(LumaCyan)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = message.modelUsed.replace("models/", ""),
                            color = LumaCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = if (message.isAudioInput) "You (Dictated)" else "You",
                            color = LumaTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeStr,
                        color = LumaTextMuted,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Chat message", message.text)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Copy",
                            tint = LumaTextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            SelectionContainer {
                Text(
                    text = message.text,
                    color = LumaTextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            if (message.actionsExecuted.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(LumaDeepNavy)
                        .border(1.dp, LumaCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = LumaCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Agent Autonomous Actions (${message.actionsExecuted.size}):",
                            color = LumaCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    message.actionsExecuted.forEach { action ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (action.success) LumaMint else LumaAmber)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tool: ${action.toolName}",
                                color = LumaTextPrimary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = action.summaryText,
                            color = LumaTextSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneratingIndicatorBubble(modelName: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
            color = LumaCyan
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Generating with $modelName...",
            color = LumaTextSecondary.copy(alpha = alpha),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

// =============================================================================
// TAB 1: AUDIO TRANSCRIPTION (gemini-3.5-transcribe)
// =============================================================================

@Composable
private fun GeminiTranscribeTab(
    viewModel: LumaViewModel,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onSendToChat: (String) -> Unit
) {
    val isRecording by viewModel.isRecordingAudio.collectAsState()
    val isTranscribing by viewModel.isTranscribing.collectAsState()
    val transcribedText by viewModel.transcribedText.collectAsState()
    val amplitude by viewModel.recordingAmplitude.collectAsState()
    val context = LocalContext.current

    var recordDurationSeconds by remember { mutableIntStateOf(0) }

    // Recording duration timer
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordDurationSeconds = 0
            while (isRecording) {
                delay(1000)
                recordDurationSeconds++
            }
        } else {
            recordDurationSeconds = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Model Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = LumaSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, LumaMint.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LumaMint.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = LumaMint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Model: gemini-3.5-transcribe",
                        color = LumaMint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "High-precision speech transcription directly from device microphone",
                        color = LumaTextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Recording Visualizer Container
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            shape = RoundedCornerShape(20.dp),
            color = LumaSurfaceElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, if (isRecording) LumaMint else LumaBorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Audio Waveform Animation
                AudioWaveformDisplay(
                    isRecording = isRecording,
                    amplitude = amplitude,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Big Record / Stop Button
                val infiniteTransition = rememberInfiniteTransition(label = "recordingGlow")
                val glowRadius by infiniteTransition.animateFloat(
                    initialValue = 48f,
                    targetValue = 68f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "glow"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(90.dp)
                ) {
                    if (isRecording) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = LumaMint.copy(alpha = 0.25f),
                                radius = glowRadius
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (!hasMicPermission) {
                                onRequestMicPermission()
                            } else {
                                if (isRecording) {
                                    viewModel.stopAndTranscribeAudio()
                                } else {
                                    viewModel.startAudioRecording()
                                }
                            }
                        },
                        shape = CircleShape,
                        color = if (isRecording) LumaMint else LumaSurfaceHighlight,
                        border = androidx.compose.foundation.BorderStroke(
                            2.dp,
                            if (isRecording) Color.White else LumaMint
                        ),
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("audio_record_toggle_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
                                tint = if (isRecording) LumaObsidian else LumaMint,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Timer or Status
                Text(
                    text = when {
                        isTranscribing -> "Transcribing with gemini-3.5-transcribe..."
                        isRecording -> "Recording... (${String.format(Locale.US, "%02d:%02d", recordDurationSeconds / 60, recordDurationSeconds % 60)})"
                        else -> "Tap microphone to record"
                    },
                    color = if (isRecording) LumaMint else LumaTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                if (isTranscribing) {
                    Spacer(modifier = Modifier.height(10.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = LumaMint
                    )
                }
            }
        }

        // Transcribed Result Card
        if (transcribedText.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transcription_result_card"),
                shape = RoundedCornerShape(16.dp),
                color = LumaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderGlowing)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Transcribed Speech",
                            color = LumaMint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Transcribed Speech", transcribedText)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Copied transcription", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = LumaTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.clearTranscribedText() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Clear",
                                    tint = LumaTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    SelectionContainer {
                        Text(
                            text = transcribedText,
                            color = LumaTextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSendToChat(transcribedText) },
                            colors = ButtonDefaults.buttonColors(containerColor = LumaCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Send to Chat", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.addThought(
                                    content = transcribedText,
                                    thoughtType = "Voice Note",
                                    tags = "Audio,Transcription"
                                )
                                Toast.makeText(context, "Saved to Reflections", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LumaTextPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Thought", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioWaveformDisplay(
    isRecording: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val barCount = 28
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val barWidth = (width / barCount) * 0.55f
        val spacing = width / barCount

        for (i in 0 until barCount) {
            val normalizedI = i.toFloat() / barCount
            val wave = if (isRecording) {
                val sinVal = kotlin.math.sin(normalizedI * 4 * Math.PI + phase).toFloat()
                (amplitude * 0.7f + (sinVal + 1f) * 0.15f).coerceIn(0.1f, 1f)
            } else {
                0.12f
            }

            val barHeight = (height * wave).coerceAtLeast(4f)
            val left = i * spacing + (spacing - barWidth) / 2
            val top = (height - barHeight) / 2

            drawRoundRect(
                color = if (isRecording) LumaMint else LumaBorderSubtle,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
            )
        }
    }
}

// =============================================================================
// TAB 2: LIVE VOICE CONVERSATIONS (gemini-3.8-live / models/gemini-3.8-flash)
// =============================================================================

@Composable
private fun GeminiVoiceLiveTab(
    viewModel: LumaViewModel,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit
) {
    val isListening by viewModel.isLiveVoiceListening.collectAsState()
    val isThinking by viewModel.isLiveVoiceThinking.collectAsState()
    val isSpeaking by viewModel.isTtsSpeaking.collectAsState()
    val isMuted by viewModel.isTtsMuted.collectAsState()
    val transcript by viewModel.liveVoiceTranscript.collectAsState()
    val amplitude by viewModel.recordingAmplitude.collectAsState()

    val transcriptListState = rememberLazyListState()

    LaunchedEffect(transcript.size) {
        if (transcript.isNotEmpty()) {
            transcriptListState.animateScrollToItem(transcript.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Status & Model Badge
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LumaSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, LumaViolet.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isListening) LumaMint else if (isThinking || isSpeaking) LumaViolet else LumaTextMuted)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Live API: models/gemini-3.8-flash",
                    color = LumaViolet,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Glowing Pulsing Live Voice Holographic Orb
        HolographicVoiceOrb(
            isListening = isListening,
            isThinking = isThinking,
            isSpeaking = isSpeaking,
            amplitude = amplitude,
            modifier = Modifier
                .size(160.dp)
                .testTag("live_voice_orb")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // State description
        Text(
            text = when {
                isListening -> "Listening to your voice..."
                isThinking -> "Gemini Live API thinking..."
                isSpeaking -> "Speaking response..."
                else -> "Hold or tap mic below to speak"
            },
            color = when {
                isListening -> LumaMint
                isThinking || isSpeaking -> LumaViolet
                else -> LumaTextSecondary
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Live Transcript Container
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = LumaSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle)
        ) {
            LazyColumn(
                state = transcriptListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transcript) { item ->
                    val isUser = item.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isUser) LumaSurfaceHighlight else LumaDeepNavy,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isUser) LumaBorderGlowing else LumaViolet.copy(alpha = 0.3f)
                            )
                        ) {
                            Text(
                                text = item.text,
                                color = LumaTextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Bottom Voice Control Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mute / Unmute TTS Speaker
            IconButton(
                onClick = { viewModel.toggleTtsMute() },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, CircleShape)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = "Toggle Speaker",
                    tint = if (isMuted) LumaTextMuted else LumaCyan
                )
            }

            // Primary Mic Speak Button
            Surface(
                onClick = {
                    if (!hasMicPermission) {
                        onRequestMicPermission()
                    } else {
                        if (isListening) {
                            viewModel.stopLiveVoiceMicAndSend()
                        } else {
                            viewModel.startLiveVoiceMic()
                        }
                    }
                },
                shape = CircleShape,
                color = if (isListening) LumaMint else LumaViolet,
                modifier = Modifier
                    .size(68.dp)
                    .testTag("live_voice_mic_button"),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color.White.copy(alpha = 0.8f))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Speak",
                        tint = if (isListening) LumaObsidian else Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Quick Prompt Fallback
            IconButton(
                onClick = {
                    viewModel.stopLiveVoiceMicAndSend("Give me a strategic overview of my week's rhythm.")
                },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, CircleShape)
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = "Quick Query",
                    tint = LumaViolet
                )
            }
        }
    }
}

@Composable
private fun HolographicVoiceOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val baseColor = when {
        isListening -> LumaMint
        isSpeaking -> LumaViolet
        isThinking -> LumaCyan
        else -> LumaTextMuted
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val maxRadius = (size.minDimension / 2) * 0.9f
        val dynamicScale = if (isListening) (0.9f + amplitude * 0.4f) else pulseScale

        // Outer Glow Rings
        drawCircle(
            color = baseColor.copy(alpha = 0.12f),
            radius = maxRadius * dynamicScale,
            center = center
        )

        drawCircle(
            color = baseColor.copy(alpha = 0.25f),
            radius = maxRadius * 0.75f * dynamicScale,
            center = center
        )

        // Core Gradient Orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseColor.copy(alpha = 0.9f),
                    baseColor.copy(alpha = 0.4f),
                    Color.Transparent
                ),
                center = center,
                radius = maxRadius * 0.6f * dynamicScale
            ),
            radius = maxRadius * 0.6f * dynamicScale,
            center = center
        )

        // Geometric Orbital Ring
        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = maxRadius * 0.45f,
            center = center,
            style = Stroke(width = 2f)
        )
    }
}
