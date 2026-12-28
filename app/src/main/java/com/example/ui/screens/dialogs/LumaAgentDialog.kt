package com.example.ui.screens.dialogs

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.service.AgentActionResult
import com.example.service.GeminiChatMessage
import com.example.service.GeminiChatRole
import com.example.ui.components.LumaMarkdownRenderer
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.viewmodel.LumaViewModel
import kotlinx.coroutines.launch

/**
 * The single agent surface for Luma.
 *
 * One ultramarine accent, Newsreader voice, mono ledger data and tool names,
 * hairline rules over boxed cards. Conversation, tool execution and voice
 * dictation all run through [LumaViewModel] backed by the LumaAgentEngine —
 * history is persistent for the session and every mutation lands on this device.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumaAgentDialog(
    viewModel: LumaViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isChatGenerating.collectAsStateWithLifecycle()
    val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedChatModel.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val isTranscribing by viewModel.isTranscribing.collectAsStateWithLifecycle()
    val amplitude by viewModel.recordingAmplitude.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var awaitingTranscription by remember { mutableStateOf(false) }
    var transcriptionCallbackFired by remember { mutableStateOf(false) }
    var transcriptionNotice by remember { mutableStateOf<String?>(null) }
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
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            Toast.makeText(
                context,
                "Microphone access is needed for voice input.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun submit(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || isGenerating) return
        keyboardController?.hide()
        inputText = ""
        transcriptionNotice = null
        viewModel.sendChatMessage(trimmed)
    }

    fun toggleVoiceInput() {
        if (!hasMicPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (isRecording) {
            transcriptionNotice = null
            transcriptionCallbackFired = false
            awaitingTranscription = true
            viewModel.stopAndTranscribeAudio { text ->
                // The callback only fires on a successful transcription; a failure is detected
                // below and surfaced as an honest system line instead of fabricated text.
                transcriptionCallbackFired = true
                if (text.isNotBlank()) {
                    viewModel.sendChatMessage(text, isAudioInput = true)
                }
            }
        } else {
            transcriptionNotice = null
            viewModel.startAudioRecording()
        }
    }

    // When transcription ends without the success callback, show an honest inline failure line.
    LaunchedEffect(isTranscribing, isRecording) {
        if (awaitingTranscription && !isRecording && !isTranscribing) {
            awaitingTranscription = false
            if (!transcriptionCallbackFired) {
                transcriptionNotice = "Couldn't transcribe — check your connection and mic"
            }
        }
    }

    LaunchedEffect(messages.size, isGenerating) {
        // Always target the last index that actually exists (messages plus the optional
        // generating row) — never an index beyond the end of the list.
        val itemCount = messages.size + (if (isGenerating) 1 else 0)
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumaDeepNavy,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            AgentHeader(
                selectedModel = selectedModel,
                selectedRole = selectedRole,
                canClear = messages.size > 1,
                onClear = { viewModel.clearChatHistory() },
                onDismiss = onDismiss
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = LumaBorderSubtle)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 12.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    if (message.role == "user") {
                        UserTurn(message = message)
                    } else {
                        AgentTurn(message = message)
                    }
                }

                transcriptionNotice?.let { notice ->
                    item(key = "transcription_notice") {
                        SystemNoticeLine(text = notice)
                    }
                }

                if (isGenerating) {
                    item(key = "agent_generating") {
                        GeneratingTurn(agentLabel = "Luma")
                    }
                }
            }

            if (messages.none { it.role == "user" }) {
                Suggestions(
                    onSelect = { submit(it) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            InputBar(
                value = inputText,
                onValueChange = { inputText = it },
                onSend = { submit(inputText) },
                onVoice = { toggleVoiceInput() },
                isGenerating = isGenerating,
                isRecording = isRecording,
                isTranscribing = isTranscribing,
                amplitude = amplitude
            )
        }
    }
}

// =============================================================================
// Header
// =============================================================================

@Composable
private fun AgentHeader(
    selectedModel: String,
    selectedRole: GeminiChatRole,
    canClear: Boolean,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "LUMA AGENT",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.8.sp,
                    color = LumaTextMuted
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ask across everything.",
                style = TextStyle(
                    fontFamily = EditorialSerifFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    color = LumaTextPrimary
                )
            )
            Spacer(modifier = Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(LumaCyan)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = selectedModel.replace("models/", ""),
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = LumaCyan
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = selectedRole.subtitle,
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 11.sp,
                        color = LumaTextMuted
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canClear) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("agent_dialog_clear")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Clear conversation",
                        tint = LumaTextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("agent_dialog_close")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = LumaTextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

// =============================================================================
// Conversation turns
// =============================================================================

@Composable
private fun UserTurn(message: GeminiChatMessage) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 56.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = if (message.isAudioInput) "You · dictated" else "You",
            style = TextStyle(
                fontFamily = EditorialMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                color = LumaTextMuted
            )
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = message.text,
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = LumaTextPrimary
            ),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun AgentTurn(message: GeminiChatMessage) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(LumaCyan)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "AGENT",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        color = LumaCyan
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message.modelUsed.replace("models/", ""),
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 10.sp,
                        color = LumaTextMuted
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(9.dp))

            LumaMarkdownRenderer(
                markdown = message.text,
                textColor = LumaTextPrimary,
                accentColor = LumaCyan
            )

            if (message.actionsExecuted.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = LumaBorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "TOOLS RUN",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp,
                        color = LumaTextMuted
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                message.actionsExecuted.forEachIndexed { index, action ->
                    ToolLedgerRow(action = action)
                    if (index != message.actionsExecuted.lastIndex) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolLedgerRow(action: AgentActionResult) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (action.success) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = LumaMint,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Text(
                    text = "—",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 12.sp,
                        color = LumaAmber
                    )
                )
            }
        }
        Spacer(modifier = Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = action.toolName,
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = LumaTextPrimary
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = action.summaryText,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = LumaTextSecondary
                )
            )
            action.dataPreview
                ?.takeIf { it.isNotBlank() }
                ?.let { preview ->
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = preview,
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            color = LumaTextMuted
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
        }
    }
}

/**
 * A quiet system line in the transcript (e.g. an honest transcription failure notice).
 */
@Composable
private fun SystemNoticeLine(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(LumaAmber)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "SYSTEM",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = LumaAmber
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontStyle = FontStyle.Italic,
                    color = LumaTextMuted
                )
            )
        }
    }
}

@Composable
private fun GeneratingTurn(agentLabel: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(LumaCyan.copy(alpha = 0.4f))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                color = LumaCyan,
                strokeWidth = 1.5.dp,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = "$agentLabel is reading your records…",
                style = TextStyle(
                    fontFamily = EditorialSerifFontFamily,
                    fontSize = 13.5.sp,
                    fontStyle = FontStyle.Italic,
                    color = LumaTextMuted
                )
            )
        }
    }
}

// =============================================================================
// Quiet "try" suggestions
// =============================================================================

@Composable
private fun Suggestions(onSelect: (String) -> Unit) {
    val suggestions = listOf(
        "an overview of this week" to "Give me an overview of my personal OS",
        "what I spent on food" to "How much did I spend on Food?",
        "log ₹250 for groceries" to "Add expense ₹250.00 for groceries in Food",
        "my recent thoughts" to "Show my recent thoughts",
        "an hour of deep work" to "Add activity 60 min Deep Work on Kotlin Agent architecture",
        "undo the last change" to "Undo last action"
    )

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        suggestions.forEach { (label, prompt) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onSelect(prompt) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "try",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp,
                        color = LumaTextMuted
                    )
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 13.5.sp,
                        fontStyle = FontStyle.Italic,
                        color = LumaTextSecondary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =============================================================================
// Input + live voice
// =============================================================================

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onVoice: () -> Unit,
    isGenerating: Boolean,
    isRecording: Boolean,
    isTranscribing: Boolean,
    amplitude: Float
) {
    HorizontalDivider(color = LumaBorderSubtle)

    if (isTranscribing) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                color = LumaCyan,
                strokeWidth = 1.5.dp,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "transcribing…",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 10.5.sp,
                    color = LumaTextMuted
                )
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isRecording) {
            AmplitudeBars(
                amplitude = amplitude,
                color = LumaCyan,
                modifier = Modifier
                    .width(26.dp)
                    .height(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }

        IconButton(
            onClick = onVoice,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (isRecording) LumaCyan.copy(alpha = 0.16f) else Color.Transparent)
                .testTag("agent_dialog_mic")
        ) {
            Icon(
                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = if (isRecording) "Stop and transcribe" else "Voice input",
                tint = if (isRecording) LumaCyan else LumaTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = if (isRecording) "Listening…" else "Ask about money, time, thoughts…",
                    color = LumaTextMuted,
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 13.sp
                    )
                )
            },
            modifier = Modifier
                .weight(1f)
                .testTag("agent_dialog_input"),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LumaCyan,
                unfocusedBorderColor = LumaBorderSubtle,
                focusedTextColor = LumaTextPrimary,
                unfocusedTextColor = LumaTextPrimary,
                cursorColor = LumaCyan,
                focusedContainerColor = LumaSurface,
                unfocusedContainerColor = LumaSurface
            ),
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() })
        )

        Spacer(modifier = Modifier.width(8.dp))

        val sendEnabled = value.isNotBlank() && !isGenerating
        Surface(
            onClick = onSend,
            enabled = sendEnabled,
            shape = RoundedCornerShape(10.dp),
            color = if (sendEnabled) LumaCyan else LumaSurfaceElevated,
            modifier = Modifier
                .size(46.dp)
                .testTag("agent_dialog_send")
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        color = LumaDeepNavy,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(17.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (sendEnabled) LumaDeepNavy else LumaTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AmplitudeBars(
    amplitude: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 5
        val gap = size.width * 0.13f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val floor = 0.2f
        for (index in 0 until barCount) {
            val variance = when (index % 3) {
                0 -> 0.55f
                1 -> 1f
                else -> 0.78f
            }
            val factor = (floor + (amplitude.coerceIn(0f, 1f) - floor).coerceAtLeast(0f) * variance)
                .coerceIn(floor, 1f)
            val barHeight = size.height * factor
            drawRoundRect(
                color = color,
                topLeft = Offset(index * (barWidth + gap), (size.height - barHeight) / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
