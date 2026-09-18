package com.example.service

import android.content.Context
import com.example.data.local.LumaDao
import com.example.data.local.LumaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * ADK-compatible Agent Models & Types for Mobile Environment
 */
enum class Role {
    USER, MODEL, SYSTEM
}

data class Part(
    val text: String? = null,
    val functionCall: FunctionCall? = null,
    val functionResponse: FunctionResponse? = null
)

data class FunctionCall(
    val name: String,
    val args: Map<String, Any?> = emptyMap()
)

data class FunctionResponse(
    val name: String,
    val response: Map<String, Any?> = emptyMap()
)

data class Content(
    val role: Role = Role.USER,
    val parts: List<Part> = emptyList()
)

data class AgentEvent(
    val content: Content? = null,
    val toolExecutions: List<AgentToolExecution> = emptyList(),
    val isComplete: Boolean = true
)

data class AgentToolExecution(
    val toolName: String,
    val inputArgs: Map<String, Any?>,
    val resultSummary: String,
    val success: Boolean = true
)

data class Instruction(
    val text: String
)

interface AgentModel {
    val name: String
    suspend fun generateContent(contents: List<Content>, systemInstruction: Instruction?): Content
}

class GeminiModel(
    override val name: String = GeminiService.MODEL_FLASH,
    private val apiKey: String? = null
) : AgentModel {
    private val agentEngine = LumaAgentEngine()

    override suspend fun generateContent(contents: List<Content>, systemInstruction: Instruction?): Content {
        val userPrompt = contents.lastOrNull { it.role == Role.USER }?.parts?.firstOrNull()?.text ?: ""
        return Content(
            role = Role.MODEL,
            parts = listOf(Part(text = "Processed: $userPrompt"))
        )
    }
}

/**
 * Tool Definition Annotation & Structure
 */
data class AgentToolDefinition(
    val name: String,
    val description: String,
    val execute: suspend (args: Map<String, Any?>, dao: LumaDao) -> AgentToolExecution
)

/**
 * LlmAgent implementation for Personal OS
 */
class LlmAgent(
    val name: String,
    val description: String,
    val model: AgentModel,
    val instruction: Instruction,
    val tools: List<AgentToolDefinition> = emptyList(),
    val dao: LumaDao? = null,
    val agentEngine: LumaAgentEngine = LumaAgentEngine()
)

/**
 * In-Memory Session Storage
 */
class InMemorySessionService {
    private val sessions = mutableMapOf<String, MutableList<Content>>()

    fun getSession(sessionId: String): List<Content> {
        return sessions[sessionId]?.toList() ?: emptyList()
    }

    fun appendContent(sessionId: String, content: Content) {
        val list = sessions.getOrPut(sessionId) { mutableListOf() }
        list.add(content)
    }

    fun clearSession(sessionId: String) {
        sessions.remove(sessionId)
    }
}

/**
 * In-Memory Runner to execute agent turns asynchronously and stream events,
 * unified directly with LumaAgentEngine for full Gemini tool calling, offline fallback, and multi-agent coordination.
 */
class InMemoryRunner(
    val agent: LlmAgent,
    val sessionService: InMemorySessionService = InMemorySessionService()
) {
    private val agentEngine = agent.agentEngine

    /**
     * Runs agent async turn and streams back content events to the UI
     */
    fun runAsync(
        userId: String,
        sessionId: String,
        newMessage: Content,
        dao: LumaDao
    ): Flow<AgentEvent> = flow {
        // Record user message in session
        sessionService.appendContent(sessionId, newMessage)

        val userText = newMessage.parts.firstOrNull { it.text != null }?.text.orEmpty()

        // Map session history into GeminiChatMessage list
        val priorSession = sessionService.getSession(sessionId)
        val conversationHistory = priorSession.map { content ->
            GeminiChatMessage(
                role = if (content.role == Role.USER) "user" else "model",
                text = content.parts.firstOrNull { it.text != null }?.text.orEmpty(),
                modelUsed = agent.model.name
            )
        }

        val defaultPersona = GeminiChatRole(
            id = "life_strategist",
            title = "Life Strategist & Biographer",
            subtitle = "Holistic counsel across time, money, and mind",
            defaultModel = agent.model.name,
            systemInstruction = agent.instruction.text
        )

        // Execute turn via unified LumaAgentEngine
        val agentTurnResponse = agentEngine.processAgentTurn(
            userMessage = userText,
            conversationHistory = conversationHistory,
            persona = defaultPersona,
            dao = dao,
            model = agent.model.name
        )

        val executions = agentTurnResponse.actionsExecuted.map { action ->
            AgentToolExecution(
                toolName = action.toolName,
                inputArgs = emptyMap(),
                resultSummary = action.summaryText,
                success = action.success
            )
        }

        val responseContent = Content(
            role = Role.MODEL,
            parts = listOf(Part(text = agentTurnResponse.finalText))
        )

        // Append response to session history
        sessionService.appendContent(sessionId, responseContent)

        // Emit streamed event
        emit(
            AgentEvent(
                content = responseContent,
                toolExecutions = executions,
                isComplete = true
            )
        )
    }.flowOn(Dispatchers.IO)
}

/**
 * AgentService Singleton Factory for application-wide access
 */
object AgentService {

    private val sessionService = InMemorySessionService()
    private val sharedAgentEngine = LumaAgentEngine()

    fun createRunner(dao: LumaDao, agentEngine: LumaAgentEngine = sharedAgentEngine): InMemoryRunner {
        val agent = LlmAgent(
            name = "luma_personal_os_agent",
            description = "Autonomous assistant for querying and managing Money, Time, Thoughts, Goals, Chapters, and Decisions in Luma Personal OS.",
            model = GeminiModel(GeminiService.MODEL_FLASH),
            instruction = Instruction(
                "You are Luma's Personal OS AI Agent. You inspect and mutate structured user data across expenses, focus time, thoughts, and decisions with high integrity."
            ),
            dao = dao,
            agentEngine = agentEngine
        )
        return InMemoryRunner(agent, sessionService)
    }

    fun getSessionService(): InMemorySessionService = sessionService
    fun getAgentEngine(): LumaAgentEngine = sharedAgentEngine
}
