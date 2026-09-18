package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LumaDao
import com.example.service.AgentEvent
import com.example.service.AgentService
import com.example.service.AgentToolExecution
import com.example.service.Content
import com.example.service.Part
import com.example.service.Role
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
import com.example.ui.theme.LumaViolet
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Composable UI component with a text input field and send button,
 * connected directly to the InMemoryRunner Agent to query personal OS data.
 */
@Composable
fun AgentQuerySection(
    dao: LumaDao,
    modifier: Modifier = Modifier,
    userId: String = "local-user",
    sessionId: String = remember { UUID.randomUUID().toString() }
) {
    var queryText by remember { mutableStateOf("") }
    var isExecuting by remember { mutableStateOf(false) }
    var latestResponse by remember { mutableStateOf<String?>(null) }
    val executedTools = remember { mutableStateListOf<AgentToolExecution>() }

    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val runner = remember(dao) { AgentService.createRunner(dao) }

    fun sendQuery(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || isExecuting) return

        keyboardController?.hide()
        isExecuting = true
        latestResponse = null
        executedTools.clear()

        coroutineScope.launch {
            try {
                val message = Content(
                    role = Role.USER,
                    parts = listOf(Part(text = trimmed))
                )

                runner.runAsync(
                    userId = userId,
                    sessionId = sessionId,
                    newMessage = message,
                    dao = dao
                ).collect { event: AgentEvent ->
                    latestResponse = event.content?.parts?.firstOrNull()?.text
                    executedTools.clear()
                    executedTools.addAll(event.toolExecutions)
                }
            } catch (e: Exception) {
                latestResponse = "Agent encountered an error: ${e.message}"
            } finally {
                isExecuting = false
                queryText = ""
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(LumaCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = "Agent",
                    tint = LumaCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ADK Agent Runner",
                    color = LumaTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Query and mutate Money, Time, and Thoughts locally",
                    color = LumaTextMuted,
                    fontSize = 10.sp
                )
            }

            if (latestResponse != null) {
                IconButton(
                    onClick = {
                        latestResponse = null
                        executedTools.clear()
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear",
                        tint = LumaTextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Suggestion Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val suggestions = listOf(
                "📊 Overview" to "Give me an overview of my personal OS",
                "💰 Food Spend" to "How much did I spend on Food?",
                "➕ Log $25" to "Add expense $25.00 for groceries in Food",
                "🧠 Query Thoughts" to "Show my recent thoughts",
                "⏱️ Log Focus" to "Add activity 60 min Deep Work on Kotlin Agent architecture"
            )

            suggestions.forEach { (label, prompt) ->
                Surface(
                    onClick = {
                        queryText = prompt
                        sendQuery(prompt)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = LumaSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle)
                ) {
                    Text(
                        text = label,
                        color = LumaCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Input Field and Send Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                placeholder = {
                    Text(
                        text = "Ask agent to query money, time, thoughts...",
                        color = LumaTextMuted,
                        fontSize = 12.sp
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("agent_query_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaCyan,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedTextColor = LumaTextPrimary,
                    unfocusedTextColor = LumaTextPrimary,
                    cursorColor = LumaCyan,
                    focusedContainerColor = LumaDeepNavy,
                    unfocusedContainerColor = LumaDeepNavy
                ),
                maxLines = 2,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendQuery(queryText) })
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                onClick = { sendQuery(queryText) },
                enabled = queryText.isNotBlank() && !isExecuting,
                shape = RoundedCornerShape(12.dp),
                color = if (queryText.isNotBlank() && !isExecuting) LumaCyan else LumaBorderSubtle,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("agent_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isExecuting) {
                        CircularProgressIndicator(
                            color = LumaDeepNavy,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Query",
                            tint = if (queryText.isNotBlank()) LumaDeepNavy else LumaTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Animated Response Section
        AnimatedVisibility(
            visible = latestResponse != null || executedTools.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LumaDeepNavy)
                    .border(1.dp, LumaCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                if (executedTools.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = LumaMint,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Agent Autonomous Actions (${executedTools.size}):",
                            color = LumaMint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    executedTools.forEach { action ->
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (action.success) LumaMint else LumaAmber)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = action.toolName,
                                    color = LumaCyan,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = action.resultSummary,
                                color = LumaTextSecondary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                latestResponse?.let { text ->
                    Text(
                        text = text,
                        color = LumaTextPrimary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
