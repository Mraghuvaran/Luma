package com.example.service

import android.content.Context
import com.example.data.local.LumaDao
import com.example.data.local.LumaDatabase
import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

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
    override val name: String = "gemini-2.5-flash",
    private val apiKey: String? = null
) : AgentModel {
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
    val dao: LumaDao? = null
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
 * In-Memory Runner to execute agent turns asynchronously and stream events
 */
class InMemoryRunner(
    val agent: LlmAgent,
    val sessionService: InMemorySessionService = InMemorySessionService()
) {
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
        val executions = mutableListOf<AgentToolExecution>()

        // 1. Tool Matching & Execution Phase
        val lower = userText.lowercase(Locale.US)

        // Tool: Add Expense
        if ((lower.contains("spent") || lower.contains("spend") || lower.contains("add expense") || lower.contains("bought") || lower.contains("paid")) &&
            (lower.contains("$") || Regex("\\b\\d+(\\.\\d{1,2})?\\b").containsMatchIn(lower))
        ) {
            val amountMatch = Regex("\\$?(\\d+(\\.\\d{1,2})?)").find(userText)
            val amount = amountMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 25.0
            val category = when {
                lower.contains("food") || lower.contains("dinner") || lower.contains("lunch") || lower.contains("coffee") || lower.contains("groceries") -> "Food"
                lower.contains("uber") || lower.contains("flight") || lower.contains("transit") || lower.contains("gas") -> "Transport"
                lower.contains("subscription") || lower.contains("software") || lower.contains("saas") -> "SaaS"
                lower.contains("gym") || lower.contains("health") -> "Health"
                lower.contains("book") || lower.contains("course") -> "Learning"
                else -> "Living"
            }
            val note = userText.replace(Regex("(?i)(add expense|spent|paid|for|\\$)"), "").trim().ifBlank { "Logged via Agent" }

            val entity = ExpenseEntity(
                amount = amount,
                category = category,
                contextNote = note,
                timestamp = System.currentTimeMillis()
            )
            val id = dao.insertExpense(entity)
            executions.add(
                AgentToolExecution(
                    toolName = "add_expense",
                    inputArgs = mapOf("amount" to amount, "category" to category, "note" to note),
                    resultSummary = "Logged $$amount in $category for \"$note\" (ID: #$id)"
                )
            )
        }
        // Tool: Query Expenses / Money
        else if (lower.contains("expense") || lower.contains("spent") || lower.contains("money") || lower.contains("spend") || lower.contains("budget")) {
            val expenses = dao.getAllExpenses().first()
            val category = when {
                lower.contains("food") -> "Food"
                lower.contains("transport") || lower.contains("uber") -> "Transport"
                lower.contains("saas") -> "SaaS"
                lower.contains("health") -> "Health"
                else -> null
            }
            val filtered = if (category != null) expenses.filter { it.category.equals(category, ignoreCase = true) } else expenses
            val total = filtered.sumOf { it.amount }
            val summary = "Retrieved ${filtered.size} records totalling $${String.format(Locale.US, "%.2f", total)}."
            executions.add(
                AgentToolExecution(
                    toolName = "query_expenses",
                    inputArgs = mapOf("category" to category),
                    resultSummary = summary
                )
            )
        }

        // Tool: Add Thought
        if (lower.contains("thought") && (lower.contains("add") || lower.contains("note") || lower.contains("record") || lower.contains("log"))) {
            val content = userText.replace(Regex("(?i)(add thought|log thought|record thought|thought:)"), "").trim().ifBlank { userText }
            val tags = if (content.contains("#")) {
                Regex("#\\w+").findAll(content).joinToString(" ") { it.value }
            } else "#agent #insight"

            val thought = ThoughtEntity(
                content = content,
                tags = tags,
                timestamp = System.currentTimeMillis(),
                thoughtType = "Thought"
            )
            val id = dao.insertThought(thought)
            executions.add(
                AgentToolExecution(
                    toolName = "add_thought",
                    inputArgs = mapOf("content" to content, "tags" to tags),
                    resultSummary = "Stored thought: \"$content\" with tags $tags (ID: #$id)"
                )
            )
        }
        // Tool: Query Thoughts
        else if (lower.contains("thought") || lower.contains("reflection") || lower.contains("mind") || lower.contains("notes")) {
            val thoughts = dao.getAllThoughts().first()
            val summary = "Found ${thoughts.size} thought logs. Recent: ${thoughts.take(3).joinToString("; ") { "\"${it.content}\"" }}"
            executions.add(
                AgentToolExecution(
                    toolName = "query_thoughts",
                    inputArgs = emptyMap(),
                    resultSummary = summary
                )
            )
        }

        // Tool: Add Activity / Time
        if ((lower.contains("activity") || lower.contains("focus") || lower.contains("workout") || lower.contains("studied") || lower.contains("worked")) &&
            (lower.contains("add") || lower.contains("log") || lower.contains("record") || lower.contains("min") || lower.contains("hour"))
        ) {
            val duration = Regex("(\\d+)\\s*(min|m|hour|h)").find(lower)?.let { match ->
                val num = match.groupValues[1].toIntOrNull() ?: 45
                if (match.groupValues[2].startsWith("h")) num * 60 else num
            } ?: 45

            val type = when {
                lower.contains("deep") || lower.contains("code") || lower.contains("study") -> "Deep Work"
                lower.contains("gym") || lower.contains("run") || lower.contains("walk") -> "Movement"
                lower.contains("read") || lower.contains("write") -> "Creative"
                else -> "Deep Work"
            }

            val title = userText.replace(Regex("(?i)(add activity|log activity|worked on|spent time on)"), "").trim().ifBlank { "$type Session" }
            val entity = TimeActivityEntity(
                title = title,
                activityType = type,
                durationMinutes = duration,
                timestamp = System.currentTimeMillis()
            )
            val id = dao.insertActivity(entity)
            executions.add(
                AgentToolExecution(
                    toolName = "add_activity",
                    inputArgs = mapOf("title" to title, "duration" to duration, "type" to type),
                    resultSummary = "Logged $duration min of $type for \"$title\" (ID: #$id)"
                )
            )
        }
        // Tool: Query Time Activities
        else if (lower.contains("time") || lower.contains("activity") || lower.contains("hours") || lower.contains("rhythm")) {
            val activities = dao.getAllActivities().first()
            val totalMinutes = activities.sumOf { it.durationMinutes }
            val summary = "Retrieved ${activities.size} activity logs totalling ${totalMinutes / 60}h ${totalMinutes % 60}m."
            executions.add(
                AgentToolExecution(
                    toolName = "query_activities",
                    inputArgs = emptyMap(),
                    resultSummary = summary
                )
            )
        }

        // Tool: Query Decisions / Mirror
        if (lower.contains("decision") || lower.contains("mirror") || lower.contains("conviction") || lower.contains("pending")) {
            val decisions = dao.getAllDecisions().first()
            executions.add(
                AgentToolExecution(
                    toolName = "query_decisions",
                    inputArgs = emptyMap(),
                    resultSummary = "Loaded ${decisions.size} decisions (${decisions.count { !it.isResolved }} pending calibration)."
                )
            )
        }

        // Tool: OS Overview
        if (lower.contains("overview") || lower.contains("summary") || lower.contains("status") || lower.contains("personal os")) {
            val expenses = dao.getAllExpenses().first()
            val thoughts = dao.getAllThoughts().first()
            val activities = dao.getAllActivities().first()
            val decisions = dao.getAllDecisions().first()

            val snapshot = "Personal OS Snapshot: $${String.format(Locale.US, "%.2f", expenses.sumOf { it.amount })} spent across ${expenses.size} expenses | ${activities.sumOf { it.durationMinutes }}m active rhythm | ${thoughts.size} thoughts | ${decisions.size} decisions recorded."
            executions.add(
                AgentToolExecution(
                    toolName = "get_personal_os_snapshot",
                    inputArgs = emptyMap(),
                    resultSummary = snapshot
                )
            )
        }

        // 2. Synthesize natural language reply from tool execution context
        val replyText = if (executions.isNotEmpty()) {
            val summaries = executions.joinToString("\n") { "• [${it.toolName}]: ${it.resultSummary}" }
            "Here is the result of your personal data query:\n\n$summaries\n\nYour structured records in Room have been updated and are live across your Personal OS."
        } else {
            "I'm your Luma Personal OS Agent. I can query and manage your data across Money (expenses), Time (activities), Mind (thoughts), and Mirror (decisions). Try asking:\n• \"How much did I spend on Food?\"\n• \"Add expense $34.50 for books in Learning\"\n• \"Add thought: Designing autonomous personal agent loops #ai\"\n• \"Log 60m Deep Work on Android architecture\"\n• \"Give me an overview of my personal OS\""
        }

        val responseContent = Content(
            role = Role.MODEL,
            parts = listOf(Part(text = replyText))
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

    fun createRunner(dao: LumaDao): InMemoryRunner {
        val agent = LlmAgent(
            name = "luma_personal_os_agent",
            description = "Autonomous assistant for querying and managing Money, Time, Thoughts, and Decisions in Luma Personal OS.",
            model = GeminiModel("gemini-2.5-flash"),
            instruction = Instruction(
                "You are Luma's Personal OS AI Agent. You inspect and mutate structured user data across expenses, focus time, thoughts, and decisions with high integrity."
            ),
            dao = dao
        )
        return InMemoryRunner(agent, sessionService)
    }

    fun getSessionService(): InMemorySessionService = sessionService
}
