package com.example.service

import com.example.data.local.LumaDao
import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.GoalEntity
import com.example.data.model.LifeChapterEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Result of an individual tool action executed by the Agentic Companion.
 */
data class AgentActionResult(
    val toolName: String,
    val summaryText: String,
    val success: Boolean,
    val dataPreview: String? = null
)

/**
 * Complete response returned by the Agentic Companion including synthesized answer and actions taken.
 */
data class AgentTurnResponse(
    val finalText: String,
    val actionsExecuted: List<AgentActionResult> = emptyList(),
    val modelUsed: String = GeminiService.MODEL_FLASH
)

/**
 * Global Undo & Recovery Registry for destructive actions across all agent interactions.
 */
object AgentUndoRegistry {
    var lastDeletedExpense: ExpenseEntity? = null
    var lastDeletedThought: ThoughtEntity? = null
    var lastDeletedDecision: DecisionEntity? = null
    var lastDeletedGoal: GoalEntity? = null
    var lastDeletedChapter: LifeChapterEntity? = null

    fun hasUndoableAction(): Boolean =
        lastDeletedExpense != null || lastDeletedThought != null || lastDeletedDecision != null || lastDeletedGoal != null || lastDeletedChapter != null

    fun getLastDeletedSummary(): String {
        return when {
            lastDeletedExpense != null -> "Expense (₹${lastDeletedExpense?.amount} - ${lastDeletedExpense?.category})"
            lastDeletedThought != null -> "Thought (\"${lastDeletedThought?.content?.take(30)}...\")"
            lastDeletedDecision != null -> "Decision (\"${lastDeletedDecision?.decisionText?.take(30)}...\")"
            lastDeletedGoal != null -> "Goal (${lastDeletedGoal?.title})"
            lastDeletedChapter != null -> "Chapter (${lastDeletedChapter?.title})"
            else -> "No recent deleted items"
        }
    }

    fun clear() {
        lastDeletedExpense = null
        lastDeletedThought = null
        lastDeletedDecision = null
        lastDeletedGoal = null
        lastDeletedChapter = null
    }
}

/**
 * Agentic AI Engine for Luma Personal OS.
 * Powered by Google Gemini Multi-Turn Function Calling, Multi-Step Tool Loops & Parallel Tool Execution.
 * Allows the AI Companion to autonomously query, add, delete, resolve, undo, and delegate across all life domains.
 */
class LumaAgentEngine(
    private val geminiService: GeminiService = GeminiService(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
    private val apiKeyProvider: () -> String = { com.example.BuildConfig.GEMINI_API_KEY }
) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Executes an agentic conversation turn with multi-step & parallel tool execution capabilities.
     */
    suspend fun processAgentTurn(
        userMessage: String,
        conversationHistory: List<GeminiChatMessage> = emptyList(),
        persona: GeminiChatRole? = null,
        dao: LumaDao,
        model: String = GeminiService.MODEL_FLASH
    ): AgentTurnResponse = withContext(Dispatchers.IO) {
        val executedActions = mutableListOf<AgentActionResult>()

        val apiKey = apiKeyProvider()
        val hasKey = apiKey.isNotBlank() && !apiKey.startsWith("MY_GEMINI", ignoreCase = true) && apiKey != "null"

        if (hasKey) {
            try {
                val resolvedModel = when {
                    model.contains("pro", ignoreCase = true) -> GeminiService.MODEL_PRO
                    model.contains("lite", ignoreCase = true) -> GeminiService.MODEL_FLASH_LITE
                    model.isNotBlank() -> model
                    else -> GeminiService.MODEL_FLASH_LITE
                }

                val systemPrompt = buildSystemInstruction(persona)
                val toolsJson = buildToolDeclarations()
                val modelPath = if (resolvedModel.startsWith("models/")) resolvedModel else "models/$resolvedModel"
                val url = "https://generativelanguage.googleapis.com/v1beta/$modelPath:generateContent?key=$apiKey"

                val genConfig = JSONObject().apply {
                    put("temperature", 0.4)
                }

                val sysObj = JSONObject().apply {
                    val sysParts = JSONArray()
                    val sp = JSONObject().apply { put("text", systemPrompt) }
                    sysParts.put(sp)
                    put("parts", sysParts)
                }

                // Cumulative contents array
                val currentContents = JSONArray()

                // Add past conversation turns
                val recent = conversationHistory.takeLast(10)
                for (msg in recent) {
                    val turnObj = JSONObject().apply {
                        put("role", if (msg.role == "user") "user" else "model")
                        val parts = JSONArray()
                        val p = JSONObject().apply { put("text", msg.text) }
                        parts.put(p)
                        put("parts", parts)
                    }
                    currentContents.put(turnObj)
                }

                // Add current user turn
                val userTurn = JSONObject().apply {
                    put("role", "user")
                    val userParts = JSONArray()
                    val textPart = JSONObject().apply { put("text", userMessage) }
                    userParts.put(textPart)
                    put("parts", userParts)
                }
                currentContents.put(userTurn)

                var loopCount = 0
                val maxLoops = 4
                var lastModelText = ""

                // Multi-step & parallel tool loop
                while (loopCount < maxLoops) {
                    loopCount++

                    val requestPayload = JSONObject().apply {
                        put("contents", currentContents)
                        put("systemInstruction", sysObj)
                        put("tools", toolsJson)
                        put("generationConfig", genConfig)
                    }

                    val request = Request.Builder()
                        .url(url)
                        .post(requestPayload.toString().toRequestBody(jsonMediaType))
                        .build()

                    val (hasFunctionCalls, textOutput) = client.newCall(request).execute().use { response ->
                        val responseBody = response.body?.string()
                        if (!response.isSuccessful || responseBody.isNullOrBlank()) {
                            android.util.Log.e("LumaAgentEngine", "Gemini API failed with code ${response.code}: $responseBody")
                            return@use Pair(false, "")
                        }

                        val root = JSONObject(responseBody)
                        val candidates = root.optJSONArray("candidates") ?: run {
                            android.util.Log.e("LumaAgentEngine", "Gemini API response missing candidates: $responseBody")
                            return@use Pair(false, "")
                        }
                        if (candidates.length() == 0) return@use Pair(false, "")

                        val candidate = candidates.getJSONObject(0)
                        val content = candidate.optJSONObject("content")
                        val parts = content?.optJSONArray("parts") ?: return@use Pair(false, "")

                        val functionCalls = mutableListOf<JSONObject>()
                        var textAcc = ""

                        for (i in 0 until parts.length()) {
                            val part = parts.getJSONObject(i)
                            if (part.has("functionCall")) {
                                functionCalls.add(part.getJSONObject("functionCall"))
                            }
                            if (part.has("text")) {
                                textAcc += part.optString("text")
                            }
                        }

                        if (functionCalls.isEmpty()) {
                            Pair(false, textAcc)
                        } else {
                            // 1. Append Model Turn with full parts (preserving thoughtSignature, id, functionCall)
                            currentContents.put(content)

                            // 2. Execute each functionCall locally
                            val userFuncRespTurn = JSONObject().apply {
                                put("role", "user")
                                val respParts = JSONArray()

                                for (fc in functionCalls) {
                                    val fName = fc.optString("name")
                                    val args = fc.optJSONObject("args") ?: JSONObject()
                                    val toolResult = executeLocalTool(fName, args, dao)
                                    executedActions.add(toolResult)

                                    val frPart = JSONObject().apply {
                                        val frInner = JSONObject().apply {
                                            put("name", fName)
                                            val respObj = JSONObject().apply {
                                                put("result", toolResult.dataPreview ?: toolResult.summaryText)
                                                put("success", toolResult.success)
                                            }
                                            put("response", respObj)
                                        }
                                        put("functionResponse", frInner)
                                    }
                                    respParts.put(frPart)
                                }
                                put("parts", respParts)
                            }
                            currentContents.put(userFuncRespTurn)

                            Pair(true, textAcc)
                        }
                    }

                    if (!hasFunctionCalls) {
                        lastModelText = textOutput
                        break
                    }
                }

                if (lastModelText.isNotBlank()) {
                    return@withContext AgentTurnResponse(
                        finalText = lastModelText,
                        actionsExecuted = executedActions,
                        modelUsed = resolvedModel
                    )
                } else if (executedActions.isNotEmpty()) {
                    val summaries = executedActions.joinToString("\n") { "• [${it.toolName}]: ${it.summaryText}" }
                    return@withContext AgentTurnResponse(
                        finalText = "Operations completed successfully:\n\n$summaries",
                        actionsExecuted = executedActions,
                        modelUsed = resolvedModel
                    )
                }
            } catch (e: Exception) {
                // Fall back to autonomous deterministic engine
            }
        }

        // Deterministic Autonomous Engine (Zero-Latency Local Fallback & Prototyping)
        executeLocalAutonomousTurn(userMessage, persona, dao, model)
    }

    /** True when a usable Gemini API key is configured. Council sections only delegate to Gemini in that case. */
    fun hasConfiguredApiKey(): Boolean {
        val key = apiKeyProvider()
        return key.isNotBlank() && !key.startsWith("MY_GEMINI", ignoreCase = true) && key != "null"
    }

    /**
     * Convene Luma's Phase-2 multi-agent council (Wealth Architect, Cognitive Philosopher,
     * Chronos Engine, Life Biographer) over the user's real records and return a synthesized review.
     */
    suspend fun conveneCouncil(
        query: String,
        dao: LumaDao,
        model: String = GeminiService.MODEL_FLASH
    ): CouncilResponse = councilRunner.conveneCouncil(query, dao, model)

    private val councilRunner by lazy { AgentCouncil(this) }

    /**
     * Executes the requested tool function locally on the Room database.
     */
    suspend fun executeLocalTool(
        functionName: String,
        args: JSONObject,
        dao: LumaDao
    ): AgentActionResult = withContext(Dispatchers.IO) {
        try {
            when (functionName) {
                "query_expenses" -> {
                    val category = args.optString("category").takeIf { it.isNotBlank() }
                    val merchant = args.optString("merchant").takeIf { it.isNotBlank() }
                    val minAmount = args.optDouble("minAmount", 0.0)
                    val maxAmount = args.optDouble("maxAmount", Double.MAX_VALUE)
                    val limit = args.optInt("limit", 15)

                    val all = dao.getAllExpenses().firstOrNull() ?: emptyList()
                    var filtered = all.filter { !it.isIncome }
                    if (category != null) {
                        filtered = filtered.filter { it.category.contains(category, ignoreCase = true) }
                    }
                    if (merchant != null) {
                        filtered = filtered.filter { it.contextNote.contains(merchant, ignoreCase = true) }
                    }
                    filtered = filtered.filter { it.amount in minAmount..maxAmount }.take(limit)

                    val totalSum = filtered.sumOf { it.amount }
                    val preview = filtered.joinToString("\n") { "• ₹${String.format(Locale("en", "IN"), "%.2f", it.amount)} | ${it.category} | ${it.contextNote}" }

                    AgentActionResult(
                        toolName = "query_expenses",
                        summaryText = "Found ${filtered.size} expenses totaling ₹${String.format(Locale("en", "IN"), "%.2f", totalSum)}",
                        success = true,
                        dataPreview = "Total: ₹${String.format(Locale("en", "IN"), "%.2f", totalSum)}\n$preview"
                    )
                }

                "add_expense" -> {
                    val amount = args.optDouble("amount", 0.0)
                    val category = args.optString("category", "General")
                    val note = args.optString("note", "")
                    val isIncome = args.optBoolean("isIncome", false)

                    val entity = ExpenseEntity(
                        amount = amount,
                        category = category,
                        contextNote = note,
                        timestamp = System.currentTimeMillis(),
                        isIncome = isIncome,
                        connectedSource = "AI Assistant"
                    )
                    val id = dao.insertExpense(entity)

                    AgentActionResult(
                        toolName = "add_expense",
                        summaryText = "Added ${if (isIncome) "income" else "expense"} of ₹${String.format(Locale("en", "IN"), "%.2f", amount)} ($category)",
                        success = true,
                        dataPreview = "Created record ID #$id: ₹${String.format(Locale("en", "IN"), "%.2f", amount)} in $category [Note: $note]"
                    )
                }

                "delete_expense" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getExpenseById(id) else null
                    if (existing != null) {
                        AgentUndoRegistry.lastDeletedExpense = existing
                        val count = dao.deleteExpenseById(id)
                        AgentActionResult(
                            toolName = "delete_expense",
                            summaryText = "Deleted expense record #$id (₹${existing.amount} in ${existing.category}). (Undoable)",
                            success = count > 0,
                            dataPreview = "Deleted expense #$id. Say 'undo deletion' to restore."
                        )
                    } else {
                        AgentActionResult(
                            toolName = "delete_expense",
                            summaryText = "Expense record #$id not found",
                            success = false,
                            dataPreview = "No expense with ID $id"
                        )
                    }
                }

                "update_expense" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getExpenseById(id) else null
                    if (existing != null) {
                        val amount = if (args.has("amount")) args.getDouble("amount") else existing.amount
                        val category = args.optString("category", existing.category)
                        val note = args.optString("note", existing.contextNote)
                        val isIncome = if (args.has("isIncome")) args.getBoolean("isIncome") else existing.isIncome
                        val updated = existing.copy(amount = amount, category = category, contextNote = note, isIncome = isIncome)
                        dao.updateExpense(updated)
                        AgentActionResult(
                            toolName = "update_expense",
                            summaryText = "Updated expense record #$id to ₹${String.format(Locale("en", "IN"), "%.2f", amount)} ($category)",
                            success = true,
                            dataPreview = "Expense #$id updated: ₹${String.format(Locale("en", "IN"), "%.2f", amount)} ($category)"
                        )
                    } else {
                        AgentActionResult(
                            toolName = "update_expense",
                            summaryText = "Expense #$id not found to update",
                            success = false,
                            dataPreview = "No expense with ID $id"
                        )
                    }
                }

                "query_thoughts" -> {
                    val query = args.optString("query").takeIf { it.isNotBlank() }
                    val tag = args.optString("tag").takeIf { it.isNotBlank() }
                    val limit = args.optInt("limit", 10)

                    val all = dao.getAllThoughts().firstOrNull() ?: emptyList()
                    var filtered = all
                    if (query != null) {
                        filtered = filtered.filter { it.content.contains(query, ignoreCase = true) }
                    }
                    if (tag != null) {
                        filtered = filtered.filter { it.tags.contains(tag, ignoreCase = true) }
                    }
                    filtered = filtered.take(limit)

                    val preview = filtered.joinToString("\n") { "• [${it.thoughtType}] \"${it.content}\" (Tags: ${it.tags})" }

                    AgentActionResult(
                        toolName = "query_thoughts",
                        summaryText = "Retrieved ${filtered.size} thoughts matching filters",
                        success = true,
                        dataPreview = preview.ifBlank { "No matching thoughts found." }
                    )
                }

                "add_thought" -> {
                    val content = args.optString("content", "")
                    val thoughtType = args.optString("thoughtType", "Reflection")
                    val tags = args.optString("tags", "#ai #journal")

                    val entity = ThoughtEntity(
                        content = content,
                        thoughtType = thoughtType,
                        tags = tags,
                        timestamp = System.currentTimeMillis()
                    )
                    val id = dao.insertThought(entity)

                    AgentActionResult(
                        toolName = "add_thought",
                        summaryText = "Logged new reflection in Mind journal",
                        success = true,
                        dataPreview = "Recorded Thought ID #$id: \"$content\" (Tags: $tags)"
                    )
                }

                "delete_thought" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getThoughtById(id) else null
                    if (existing != null) {
                        AgentUndoRegistry.lastDeletedThought = existing
                        val count = dao.deleteThoughtById(id)
                        AgentActionResult(
                            toolName = "delete_thought",
                            summaryText = "Deleted thought record #$id. (Undoable)",
                            success = count > 0,
                            dataPreview = "Deleted thought #$id. Say 'undo deletion' to restore."
                        )
                    } else {
                        AgentActionResult(
                            toolName = "delete_thought",
                            summaryText = "Thought #$id not found",
                            success = false,
                            dataPreview = "No thought with ID $id"
                        )
                    }
                }

                "update_thought" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getThoughtById(id) else null
                    if (existing != null) {
                        val content = args.optString("content", existing.content)
                        val tags = args.optString("tags", existing.tags)
                        val updated = existing.copy(content = content, tags = tags)
                        dao.updateThought(updated)
                        AgentActionResult(
                            toolName = "update_thought",
                            summaryText = "Updated thought record #$id",
                            success = true,
                            dataPreview = "Thought #$id updated: \"$content\""
                        )
                    } else {
                        AgentActionResult(
                            toolName = "update_thought",
                            summaryText = "Thought #$id not found to update",
                            success = false,
                            dataPreview = "No thought with ID $id"
                        )
                    }
                }

                "query_decisions" -> {
                    val status = args.optString("status", "ALL")
                    val all = dao.getAllDecisions().firstOrNull() ?: emptyList()
                    val filtered = when (status.uppercase(Locale.US)) {
                        "PENDING" -> all.filter { !it.isResolved }
                        "RESOLVED" -> all.filter { it.isResolved }
                        else -> all
                    }

                    val preview = filtered.joinToString("\n") {
                        "• Decision #${it.id}: \"${it.decisionText}\" | Conviction: ${it.confidencePercent}% | Status: ${if (it.isResolved) "RESOLVED" else "PENDING"}"
                    }

                    AgentActionResult(
                        toolName = "query_decisions",
                        summaryText = "Retrieved ${filtered.size} decisions (${filtered.count { !it.isResolved }} pending, ${filtered.count { it.isResolved }} resolved)",
                        success = true,
                        dataPreview = preview.ifBlank { "No decisions found." }
                    )
                }

                "add_decision" -> {
                    val decisionText = args.optString("decisionText", "")
                    val contextText = args.optString("contextText", "")
                    val whatIKnow = args.optString("whatIKnow", "")
                    val whatIDontKnow = args.optString("whatIDontKnow", "")
                    val expectedOutcome = args.optString("expectedOutcome", "")
                    val confidencePercent = args.optInt("confidencePercent", 75)

                    val entity = DecisionEntity(
                        decisionText = decisionText,
                        contextText = contextText,
                        whatIKnow = whatIKnow,
                        whatIDontKnow = whatIDontKnow,
                        expectedOutcome = expectedOutcome,
                        confidencePercent = confidencePercent,
                        timestamp = System.currentTimeMillis(),
                        isResolved = false
                    )
                    val id = dao.insertDecision(entity)

                    AgentActionResult(
                        toolName = "add_decision",
                        summaryText = "Logged decision with $confidencePercent% conviction",
                        success = true,
                        dataPreview = "Recorded Decision ID #$id: \"$decisionText\" (Confidence: $confidencePercent%)"
                    )
                }

                "resolve_decision" -> {
                    val id = args.optLong("id", -1L)
                    val actualOutcome = args.optString("actualOutcome", "")
                    val reflectionText = args.optString("reflectionText", "")

                    val existing = dao.getDecisionById(id)
                    if (existing != null) {
                        dao.updateDecision(
                            existing.copy(
                                actualOutcome = actualOutcome,
                                reflectionText = reflectionText,
                                isResolved = true
                            )
                        )
                        AgentActionResult(
                            toolName = "resolve_decision",
                            summaryText = "Resolved Decision #$id with outcome calibration",
                            success = true,
                            dataPreview = "Decision #$id resolved. Outcome: $actualOutcome"
                        )
                    } else {
                        AgentActionResult(
                            toolName = "resolve_decision",
                            summaryText = "Decision #$id not found",
                            success = false,
                            dataPreview = "No decision found with ID $id"
                        )
                    }
                }

                "delete_decision" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getDecisionById(id) else null
                    if (existing != null) {
                        AgentUndoRegistry.lastDeletedDecision = existing
                        val count = dao.deleteDecisionById(id)
                        AgentActionResult(
                            toolName = "delete_decision",
                            summaryText = "Deleted decision record #$id. (Undoable)",
                            success = count > 0,
                            dataPreview = "Deleted decision #$id. Say 'undo deletion' to restore."
                        )
                    } else {
                        AgentActionResult(
                            toolName = "delete_decision",
                            summaryText = "Decision #$id not found",
                            success = false,
                            dataPreview = "No decision with ID $id"
                        )
                    }
                }

                "query_activities" -> {
                    val type = args.optString("activityType").takeIf { it.isNotBlank() }
                    val all = dao.getAllActivities().firstOrNull() ?: emptyList()
                    val filtered = if (type != null) all.filter { it.activityType.contains(type, ignoreCase = true) } else all
                    val totalMinutes = filtered.sumOf { it.durationMinutes }

                    val preview = filtered.take(10).joinToString("\n") { "• ${it.title} (${it.durationMinutes}m) [${it.activityType}]" }

                    AgentActionResult(
                        toolName = "query_activities",
                        summaryText = "Retrieved ${filtered.size} activities totaling ${(totalMinutes / 60.0).format(1)} hours",
                        success = true,
                        dataPreview = preview
                    )
                }

                "add_activity" -> {
                    val name = args.optString("activityName", "Deep Focus Block")
                    val type = args.optString("activityType", "Deep Work")
                    val duration = args.optInt("durationMinutes", 60)

                    val entity = TimeActivityEntity(
                        title = name,
                        activityType = type,
                        durationMinutes = duration,
                        timestamp = System.currentTimeMillis()
                    )
                    val id = dao.insertActivity(entity)

                    AgentActionResult(
                        toolName = "add_activity",
                        summaryText = "Logged $duration-min $type activity: $name",
                        success = true,
                        dataPreview = "Created Activity ID #$id: $name ($duration min)"
                    )
                }

                "update_activity" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getActivityById(id) else null
                    if (existing != null) {
                        val title = args.optString("activityName", existing.title)
                        val duration = if (args.has("durationMinutes")) args.getInt("durationMinutes") else existing.durationMinutes
                        val type = args.optString("activityType", existing.activityType)
                        val updated = existing.copy(title = title, durationMinutes = duration, activityType = type)
                        dao.updateActivity(updated)
                        AgentActionResult(
                            toolName = "update_activity",
                            summaryText = "Updated activity #$id ($title, $duration min)",
                            success = true,
                            dataPreview = "Activity #$id updated: $title"
                        )
                    } else {
                        AgentActionResult(
                            toolName = "update_activity",
                            summaryText = "Activity #$id not found to update",
                            success = false,
                            dataPreview = "No activity with ID $id"
                        )
                    }
                }

                "delete_activity" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getActivityById(id) else null
                    if (existing != null) {
                        val count = dao.deleteActivityById(id)
                        AgentActionResult(
                            toolName = "delete_activity",
                            summaryText = "Deleted activity #$id (${existing.title})",
                            success = count > 0,
                            dataPreview = "Activity #$id deleted."
                        )
                    } else {
                        AgentActionResult(
                            toolName = "delete_activity",
                            summaryText = "Activity #$id not found",
                            success = false,
                            dataPreview = "No activity with ID $id"
                        )
                    }
                }

                "query_goals" -> {
                    val all = dao.getAllGoals().firstOrNull() ?: emptyList()
                    val preview = all.joinToString("\n") {
                        "• Goal #${it.id}: ${it.title} - ₹${it.currentAmount}/₹${it.targetAmount} (${if (it.isCompleted) "Completed" else "In Progress"})"
                    }
                    AgentActionResult(
                        toolName = "query_goals",
                        summaryText = "Retrieved ${all.size} goals (${all.count { it.isCompleted }} completed)",
                        success = true,
                        dataPreview = preview.ifBlank { "No goals currently set." }
                    )
                }

                "add_goal" -> {
                    val title = args.optString("title", "New Milestone")
                    val targetAmount = args.optDouble("targetAmount", 1000.0)
                    val category = args.optString("category", "Savings")

                    val entity = GoalEntity(
                        title = title,
                        targetAmount = targetAmount,
                        currentAmount = 0.0,
                        category = category,
                        targetDate = System.currentTimeMillis() + 90L * 24 * 3600 * 1000
                    )
                    val id = dao.insertGoal(entity)

                    AgentActionResult(
                        toolName = "add_goal",
                        summaryText = "Created new goal: $title (₹${String.format(Locale("en", "IN"), "%.0f", targetAmount)})",
                        success = true,
                        dataPreview = "Goal ID #$id created for $title (₹${String.format(Locale("en", "IN"), "%.0f", targetAmount)})"
                    )
                }

                "update_goal" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getGoalById(id) else null
                    if (existing != null) {
                        val title = args.optString("title", existing.title)
                        val target = if (args.has("targetAmount")) args.getDouble("targetAmount") else existing.targetAmount
                        val current = if (args.has("currentAmount")) args.getDouble("currentAmount") else existing.currentAmount
                        val updated = existing.copy(title = title, targetAmount = target, currentAmount = current, isCompleted = current >= target)
                        dao.updateGoal(updated)
                        AgentActionResult(
                            toolName = "update_goal",
                            summaryText = "Updated goal #$id ($title: ₹${current.toInt()}/₹${target.toInt()})",
                            success = true,
                            dataPreview = "Goal #$id updated: $title"
                        )
                    } else {
                        AgentActionResult(
                            toolName = "update_goal",
                            summaryText = "Goal #$id not found to update",
                            success = false,
                            dataPreview = "No goal with ID $id"
                        )
                    }
                }

                "delete_goal" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getGoalById(id) else null
                    if (existing != null) {
                        AgentUndoRegistry.lastDeletedGoal = existing
                        val count = dao.deleteGoalById(id)
                        AgentActionResult(
                            toolName = "delete_goal",
                            summaryText = "Deleted goal #${id} (${existing.title}). (Undoable)",
                            success = count > 0,
                            dataPreview = "Deleted goal #$id. Say 'undo deletion' to restore."
                        )
                    } else {
                        AgentActionResult(
                            toolName = "delete_goal",
                            summaryText = "Goal #$id not found",
                            success = false,
                            dataPreview = "No goal with ID $id"
                        )
                    }
                }

                "query_chapters" -> {
                    val chapters = dao.getAllChapters().firstOrNull() ?: emptyList()
                    val preview = chapters.joinToString("\n") { "• Chapter #${it.id}: \"${it.title}\" | Started: ${formatDate(it.startDate)}" }
                    AgentActionResult(
                        toolName = "query_chapters",
                        summaryText = "Retrieved ${chapters.size} life chapters",
                        success = true,
                        dataPreview = preview.ifBlank { "No life chapters recorded." }
                    )
                }

                "add_chapter" -> {
                    val title = args.optString("title", "Next Chapter")
                    val description = args.optString("description", "")
                    val focusTheme = args.optString("focusTheme", "Cyan")

                    val entity = LifeChapterEntity(
                        title = title,
                        description = description,
                        startDate = System.currentTimeMillis(),
                        accentTone = focusTheme
                    )
                    val id = dao.insertChapter(entity)

                    AgentActionResult(
                        toolName = "add_chapter",
                        summaryText = "Recorded new Life Chapter: \"$title\"",
                        success = true,
                        dataPreview = "Chapter ID #$id created: \"$title\""
                    )
                }

                "update_chapter" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getChapterById(id) else null
                    if (existing != null) {
                        val title = args.optString("title", existing.title)
                        val description = args.optString("description", existing.description)
                        val updated = existing.copy(title = title, description = description)
                        dao.updateChapter(updated)
                        AgentActionResult(
                            toolName = "update_chapter",
                            summaryText = "Updated chapter #$id ($title)",
                            success = true,
                            dataPreview = "Chapter #$id updated: $title"
                        )
                    } else {
                        AgentActionResult(
                            toolName = "update_chapter",
                            summaryText = "Chapter #$id not found to update",
                            success = false,
                            dataPreview = "No chapter with ID $id"
                        )
                    }
                }

                "delete_chapter" -> {
                    val id = args.optLong("id", -1L)
                    val existing = if (id > 0) dao.getChapterById(id) else null
                    if (existing != null) {
                        AgentUndoRegistry.lastDeletedChapter = existing
                        val count = dao.deleteChapterById(id)
                        AgentActionResult(
                            toolName = "delete_chapter",
                            summaryText = "Deleted chapter #${id} (${existing.title}). (Undoable)",
                            success = count > 0,
                            dataPreview = "Deleted chapter #$id. Say 'undo deletion' to restore."
                        )
                    } else {
                        AgentActionResult(
                            toolName = "delete_chapter",
                            summaryText = "Chapter #$id not found",
                            success = false,
                            dataPreview = "No chapter with ID $id"
                        )
                    }
                }

                "get_personal_os_overview" -> {
                    val expenses = dao.getAllExpenses().firstOrNull() ?: emptyList()
                    val thoughts = dao.getAllThoughts().firstOrNull() ?: emptyList()
                    val decisions = dao.getAllDecisions().firstOrNull() ?: emptyList()
                    val activities = dao.getAllActivities().firstOrNull() ?: emptyList()
                    val chapters = dao.getAllChapters().firstOrNull() ?: emptyList()
                    val insights = dao.getVisibleInsights().firstOrNull() ?: emptyList()

                    val totalSpent = expenses.filter { !it.isIncome }.sumOf { it.amount }
                    val focusMins = activities.filter { it.activityType == "Deep Work" }.sumOf { it.durationMinutes }
                    val pendingDecisions = decisions.count { !it.isResolved }

                    val summary = """
                        Personal OS Status:
                        • Expenses: ${expenses.size} items (Total spent: ₹${String.format(Locale("en", "IN"), "%.2f", totalSpent)})
                        • Thoughts: ${thoughts.size} reflections logged
                        • Decisions: ${decisions.size} total ($pendingDecisions pending outcome)
                        • Focus Time: ${(focusMins / 60.0).format(1)} hours logged
                        • Life Chapters: ${chapters.size}
                        • Active Insights: ${insights.size}
                    """.trimIndent()

                    AgentActionResult(
                        toolName = "get_personal_os_overview",
                        summaryText = "Fetched complete cross-domain OS metrics",
                        success = true,
                        dataPreview = summary
                    )
                }

                "undo_last_action" -> {
                    when {
                        AgentUndoRegistry.lastDeletedExpense != null -> {
                            val exp = AgentUndoRegistry.lastDeletedExpense!!
                            val newId = dao.insertExpense(exp.copy(id = 0))
                            AgentUndoRegistry.lastDeletedExpense = null
                            AgentActionResult(
                                toolName = "undo_last_action",
                                summaryText = "Restored deleted expense (₹${exp.amount} - ${exp.category}) as record #$newId",
                                success = true,
                                dataPreview = "Successfully restored expense: ₹${exp.amount} (${exp.category})"
                            )
                        }
                        AgentUndoRegistry.lastDeletedThought != null -> {
                            val tht = AgentUndoRegistry.lastDeletedThought!!
                            val newId = dao.insertThought(tht.copy(id = 0))
                            AgentUndoRegistry.lastDeletedThought = null
                            AgentActionResult(
                                toolName = "undo_last_action",
                                summaryText = "Restored deleted thought as record #$newId",
                                success = true,
                                dataPreview = "Successfully restored thought: \"${tht.content}\""
                            )
                        }
                        AgentUndoRegistry.lastDeletedDecision != null -> {
                            val dec = AgentUndoRegistry.lastDeletedDecision!!
                            val newId = dao.insertDecision(dec.copy(id = 0))
                            AgentUndoRegistry.lastDeletedDecision = null
                            AgentActionResult(
                                toolName = "undo_last_action",
                                summaryText = "Restored deleted decision as record #$newId",
                                success = true,
                                dataPreview = "Successfully restored decision: \"${dec.decisionText}\""
                            )
                        }
                        AgentUndoRegistry.lastDeletedGoal != null -> {
                            val goal = AgentUndoRegistry.lastDeletedGoal!!
                            val newId = dao.insertGoal(goal.copy(id = 0))
                            AgentUndoRegistry.lastDeletedGoal = null
                            AgentActionResult(
                                toolName = "undo_last_action",
                                summaryText = "Restored deleted goal (${goal.title}) as record #$newId",
                                success = true,
                                dataPreview = "Successfully restored goal: ${goal.title}"
                            )
                        }
                        AgentUndoRegistry.lastDeletedChapter != null -> {
                            val chp = AgentUndoRegistry.lastDeletedChapter!!
                            val newId = dao.insertChapter(chp.copy(id = 0))
                            AgentUndoRegistry.lastDeletedChapter = null
                            AgentActionResult(
                                toolName = "undo_last_action",
                                summaryText = "Restored deleted chapter (${chp.title}) as record #$newId",
                                success = true,
                                dataPreview = "Successfully restored chapter: ${chp.title}"
                            )
                        }
                        else -> {
                            AgentActionResult(
                                toolName = "undo_last_action",
                                summaryText = "No deleted items available to restore.",
                                success = false,
                                dataPreview = "Undo stack is empty."
                            )
                        }
                    }
                }

                "consult_specialist" -> {
                    val specialistId = args.optString("specialistId", "financial_architect")
                    val query = args.optString("query", "Analyze current situation")

                    val specialistRole = when (specialistId) {
                        "financial_architect" -> GeminiChatRole(
                            id = "financial_architect",
                            title = "Capital & Wealth Mentor",
                            subtitle = "Runway discipline & spending velocity",
                            defaultModel = GeminiService.MODEL_FLASH,
                            systemInstruction = "You are a sovereign financial architect. You evaluate spending velocity, runway sustainability, opportunistic allocations, and conscious consumption."
                        )
                        "deep_reasoner" -> GeminiChatRole(
                            id = "deep_reasoner",
                            title = "Deep Reasoner & Executive Strategist",
                            subtitle = "Complex task decomposition & STEM",
                            defaultModel = GeminiService.MODEL_PRO,
                            systemInstruction = "You are an advanced cognitive strategist and decision analyst. You excel at complex decomposition, probability-weighted choices, and second-order impact evaluation."
                        )
                        "fast_assistant" -> GeminiChatRole(
                            id = "fast_assistant",
                            title = "High-Velocity Assistant",
                            subtitle = "Ultra-rapid concise answers",
                            defaultModel = GeminiService.MODEL_FLASH_LITE,
                            systemInstruction = "You are a lightning-fast assistant providing direct, crisp answers in 1-2 sentences."
                        )
                        else -> GeminiChatRole(
                            id = "life_strategist",
                            title = "Life Strategist & Biographer",
                            subtitle = "Holistic counsel across time, money, and mind",
                            defaultModel = GeminiService.MODEL_FLASH,
                            systemInstruction = "You are Luma's Chief Life Strategist. You specialize in holistic reflection across money, time, mind, and personal habits."
                        )
                    }

                    val specialistTurn = executeLocalAutonomousTurn(query, specialistRole, dao, specialistRole.defaultModel)
                    AgentActionResult(
                        toolName = "consult_specialist",
                        summaryText = "Consulted ${specialistRole.title} for domain perspective",
                        success = true,
                        dataPreview = "[Consultation from Financial Architect (${specialistRole.title})]:\n${specialistTurn.finalText}"
                    )
                }

                "convene_council" -> {
                    val query = args.optString("query").takeIf { it.isNotBlank() } ?: "Full council review"
                    val response = conveneCouncil(query, dao, GeminiService.MODEL_FLASH)
                    val roll = response.sections.joinToString(", ") { it.specialistTitle }
                    AgentActionResult(
                        toolName = "convene_council",
                        summaryText = "Council convened (${response.specialistsEngaged.size}): $roll · tools: ${response.toolsRun.joinToString(", ")}",
                        success = true,
                        dataPreview = response.synthesis
                    )
                }

                else -> {
                    AgentActionResult(
                        toolName = functionName,
                        summaryText = "Unknown tool: $functionName",
                        success = false,
                        dataPreview = null
                    )
                }
            }
        } catch (e: Exception) {
            AgentActionResult(
                toolName = functionName,
                summaryText = "Error executing tool: ${e.message}",
                success = false,
                dataPreview = e.localizedMessage
            )
        }
    }

    /**
     * Deterministic local autonomous execution engine for zero-latency queries, mutations, and offline usage.
     */
    suspend fun executeLocalAutonomousTurn(
        userMessage: String,
        persona: GeminiChatRole?,
        dao: LumaDao,
        model: String
    ): AgentTurnResponse = withContext(Dispatchers.IO) {
        val lower = userMessage.lowercase(Locale.US)
        val actions = mutableListOf<AgentActionResult>()

        // 0. UNDO / RECOVERY INTENT
        if (lower.startsWith("undo") || lower.contains("restore deleted") || lower.contains("undo deletion")) {
            val result = executeLocalTool("undo_last_action", JSONObject(), dao)
            actions.add(result)
            return@withContext AgentTurnResponse(
                finalText = result.summaryText,
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 0.1 SPECIALIST CONSULTATION / DELEGATION INTENT
        if (lower.contains("consult") || lower.contains("ask financial") || lower.contains("ask deep reasoner") || lower.contains("ask strategist")) {
            val targetSpecialist = when {
                lower.contains("financial") || lower.contains("wealth") || lower.contains("money") -> "financial_architect"
                lower.contains("deep") || lower.contains("reasoner") || lower.contains("executive") -> "deep_reasoner"
                lower.contains("fast") || lower.contains("speed") -> "fast_assistant"
                else -> "life_strategist"
            }
            val queryText = userMessage.replace(Regex("(?i)(consult|ask|specialist|strategist|financial architect|deep reasoner)"), "").trim().ifBlank { userMessage }
            val result = executeLocalTool(
                "consult_specialist",
                JSONObject().put("specialistId", targetSpecialist).put("query", queryText),
                dao
            )
            actions.add(result)
            return@withContext AgentTurnResponse(
                finalText = "Specialist Consultation Completed:\n\n${result.dataPreview}",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 0.2 MULTI-AGENT COUNCIL INTENT
        if (lower.contains("council") || lower.contains("weekly review") || lower.contains("full review") || lower.contains("second opinion")) {
            val result = executeLocalTool("convene_council", JSONObject().put("query", userMessage), dao)
            actions.add(result)
            return@withContext AgentTurnResponse(
                finalText = result.dataPreview ?: result.summaryText,
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 1. ADD EXPENSE / INCOME INTENT
        if ((lower.contains("spent") || lower.contains("spend") || lower.contains("add expense") || lower.contains("bought") || lower.contains("paid") || lower.contains("received salary") || lower.contains("income") || lower.contains("earned")) &&
            (lower.contains("$") || lower.contains("dollars") || Regex("\\b\\d+(\\.\\d{1,2})?\\b").containsMatchIn(lower))
        ) {
            val isIncome = lower.contains("salary") || lower.contains("income") || lower.contains("earned") || lower.contains("credited")
            val amountMatch = Regex("\\$?(\\d+(\\.\\d{1,2})?)").find(userMessage)
            val amount = amountMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 25.0

            val category = when {
                isIncome -> "Income"
                lower.contains("food") || lower.contains("dinner") || lower.contains("lunch") || lower.contains("coffee") || lower.contains("grocery") -> "Food"
                lower.contains("uber") || lower.contains("flight") || lower.contains("transit") || lower.contains("gas") -> "Transport"
                lower.contains("software") || lower.contains("subscription") || lower.contains("saas") || lower.contains("aws") -> "SaaS"
                lower.contains("gym") || lower.contains("health") || lower.contains("doctor") -> "Health"
                lower.contains("book") || lower.contains("course") -> "Learning"
                else -> "Shopping"
            }

            val note = userMessage.replace(Regex("(?i)(add expense|spent|paid|for|earned|received salary|\\$)"), "").trim()
            val result = executeLocalTool(
                "add_expense",
                JSONObject().put("amount", amount).put("category", category).put("note", note.ifBlank { if (isIncome) "Earned Income" else "Logged via Assistant" }).put("isIncome", isIncome),
                dao
            )
            actions.add(result)

            val personaTone = when (persona?.id) {
                "deep_reasoner" -> "Logged ₹${String.format(Locale("en", "IN"), "%.2f", amount)} under $category. I'll monitor this against your runway projections."
                "life_strategist" -> "Recorded ₹${String.format(Locale("en", "IN"), "%.2f", amount)} for $category. Reflecting on whether this investment served your core intention."
                "financial_architect" -> "Recorded ${if (isIncome) "inflow" else "outflow"} of ₹${String.format(Locale("en", "IN"), "%.2f", amount)} ($category). Updated in sovereign capital ledger."
                else -> "Added ₹${String.format(Locale("en", "IN"), "%.2f", amount)} to $category ($note). Database record updated."
            }

            return@withContext AgentTurnResponse(finalText = personaTone, actionsExecuted = actions, modelUsed = model)
        }

        // 1.1 DELETE EXPENSE INTENT
        if (lower.contains("delete expense") || lower.contains("remove expense")) {
            val idMatch = Regex("#?(\\d+)").find(userMessage)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
            val result = executeLocalTool("delete_expense", JSONObject().put("id", idMatch), dao)
            actions.add(result)
            return@withContext AgentTurnResponse(finalText = result.summaryText, actionsExecuted = actions, modelUsed = model)
        }

        // 2. QUERY EXPENSES INTENT
        if (lower.contains("how much") || lower.contains("show expense") || lower.contains("query expense") || lower.contains("spending on") || lower.contains("what did i spend") || (lower.contains("expense") && (lower.contains("show") || lower.contains("query") || lower.contains("recent") || lower.contains("list") || lower.contains("get")))) {
            val category = when {
                lower.contains("food") -> "Food"
                lower.contains("transport") || lower.contains("travel") -> "Transport"
                lower.contains("saas") || lower.contains("software") -> "SaaS"
                lower.contains("shopping") -> "Shopping"
                lower.contains("health") -> "Health"
                else -> null
            }

            val args = JSONObject()
            if (category != null) args.put("category", category)
            val result = executeLocalTool("query_expenses", args, dao)
            actions.add(result)

            val text = "Here is what I found in your financial logs:\n${result.dataPreview}"
            return@withContext AgentTurnResponse(finalText = text, actionsExecuted = actions, modelUsed = model)
        }

        // 3. ADD THOUGHT / REFLECTION INTENT
        if (lower.contains("add thought") || lower.contains("log thought") || lower.contains("journal:") || lower.contains("note:") || (lower.contains("feeling") && lower.contains("because"))) {
            val content = userMessage.replace(Regex("(?i)^(add thought:?|log thought:?|note:?|journal:?)\\s*"), "").trim()
            val tags = if (lower.contains("#")) {
                Regex("#\\w+").findAll(userMessage).map { it.value }.joinToString(" ")
            } else {
                "#reflection #ai"
            }

            val result = executeLocalTool("add_thought", JSONObject().put("content", content).put("tags", tags), dao)
            actions.add(result)

            return@withContext AgentTurnResponse(
                finalText = "Captured in your Mind journal: \"$content\". Tagged with $tags.",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 3.1 DELETE THOUGHT INTENT
        if (lower.contains("delete thought") || lower.contains("remove thought")) {
            val idMatch = Regex("#?(\\d+)").find(userMessage)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
            val result = executeLocalTool("delete_thought", JSONObject().put("id", idMatch), dao)
            actions.add(result)
            return@withContext AgentTurnResponse(finalText = result.summaryText, actionsExecuted = actions, modelUsed = model)
        }

        // 4. QUERY THOUGHTS INTENT
        if (lower.contains("show thoughts") || lower.contains("query thoughts") || lower.contains("find thought") || lower.contains("search thought") || lower.contains("reflections on") || (lower.contains("thought") && (lower.contains("show") || lower.contains("query") || lower.contains("recent") || lower.contains("list") || lower.contains("get")))) {
            val tagMatch = Regex("#\\w+").find(userMessage)?.value
            val result = executeLocalTool("query_thoughts", JSONObject().apply {
                if (tagMatch != null) put("tag", tagMatch)
            }, dao)
            actions.add(result)

            return@withContext AgentTurnResponse(
                finalText = "Here are your recent cognitive reflections:\n${result.dataPreview}",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 5. ADD DECISION INTENT
        if (lower.contains("decision:") || lower.contains("add decision") || lower.contains("decided to") || (lower.contains("decision") && lower.contains("conviction"))) {
            val title = userMessage.replace(Regex("(?i)(add decision:?|decided to|decision:?)\\s*"), "").trim()
            val conviction = Regex("(\\d{1,3})%").find(userMessage)?.groupValues?.get(1)?.toIntOrNull() ?: 80

            val result = executeLocalTool(
                "add_decision",
                JSONObject()
                    .put("decisionText", title)
                    .put("confidencePercent", conviction)
                    .put("expectedOutcome", "Calibrated via AI companion")
                    .put("contextText", "Logged via conversational turn"),
                dao
            )
            actions.add(result)

            return@withContext AgentTurnResponse(
                finalText = "Calibrated decision logged: \"$title\" with $conviction% conviction. I'll remind you to review its outcome in the Mirror lens.",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 6. RESOLVE DECISION INTENT
        if (lower.contains("resolve decision") || lower.contains("update decision")) {
            val idMatch = Regex("#?(\\d+)").find(userMessage)?.groupValues?.get(1)?.toLongOrNull() ?: 1L
            val outcome = userMessage.replace(Regex("(?i)(resolve decision #?\\d+:?|outcome:?)\\s*"), "").trim()

            val result = executeLocalTool(
                "resolve_decision",
                JSONObject().put("id", idMatch).put("actualOutcome", outcome.ifBlank { "Outcome resolved via agent" }),
                dao
            )
            actions.add(result)

            return@withContext AgentTurnResponse(
                finalText = if (result.success) "Decision #$idMatch outcome resolved and calibrated into your accuracy metrics." else "Could not locate Decision #$idMatch in your records.",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 7. QUERY DECISIONS INTENT
        if (lower.contains("show decisions") || lower.contains("query decisions") || lower.contains("pending decisions") || lower.contains("calibration")) {
            val isPending = lower.contains("pending") || lower.contains("open") || lower.contains("unresolved")
            val result = executeLocalTool("query_decisions", JSONObject().put("status", if (isPending) "PENDING" else "ALL"), dao)
            actions.add(result)

            return@withContext AgentTurnResponse(
                finalText = "Here are your calibrated decisions:\n${result.dataPreview}",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 8. ADD ACTIVITY INTENT
        if (lower.contains("focus block") || lower.contains("logged deep work") || lower.contains("add activity") || (lower.contains("worked on") && lower.contains("hours"))) {
            val mins = if (lower.contains("hour")) {
                val hrs = Regex("(\\d+(\\.\\d+)?)").find(userMessage)?.groupValues?.get(1)?.toDoubleOrNull() ?: 1.0
                (hrs * 60).toInt()
            } else {
                Regex("(\\d+)\\s*(?:min|m|mins|minutes)").find(userMessage)?.groupValues?.get(1)?.toIntOrNull() ?: 60
            }

            val activityName = userMessage.replace(Regex("(?i)(add activity:?|worked on|for|\\b\\d+\\s*(?:min|mins|minutes|hours?|hrs?)\\b)"), "").trim().ifBlank { "Deep Work Session" }

            val result = executeLocalTool(
                "add_activity",
                JSONObject()
                    .put("activityName", activityName)
                    .put("activityType", if (lower.contains("meeting")) "Meeting" else "Deep Work")
                    .put("durationMinutes", mins),
                dao
            )
            actions.add(result)

            return@withContext AgentTurnResponse(
                finalText = "Logged $mins minutes of focus time in Time & Rhythm.",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 8.1 QUERY ACTIVITIES INTENT
        if (lower.contains("query activities") || lower.contains("show activities") || lower.contains("focus time") || lower.contains("rhythm")) {
            val type = when {
                lower.contains("meeting") -> "Meeting"
                lower.contains("deep") -> "Deep Work"
                lower.contains("workout") || lower.contains("gym") -> "Workout"
                else -> null
            }
            val args = JSONObject()
            if (type != null) args.put("activityType", type)
            val result = executeLocalTool("query_activities", args, dao)
            actions.add(result)
            return@withContext AgentTurnResponse(
                finalText = "Activities & Time Rhythm:\n${result.dataPreview}",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // 9. GOALS INTENT (ADD & QUERY)
        if (lower.contains("goal") || lower.contains("milestone") || lower.contains("save for") || lower.contains("saving target")) {
            if (lower.contains("add") || lower.contains("set") || lower.contains("create") || lower.contains("save for") || lower.contains("target")) {
                val amountMatch = Regex("(?i)(?:target|amount|\\$)?\\s*\\$?(\\d+(?:\\.\\d+)?)").find(userMessage)
                val targetAmount = amountMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 1000.0
                val rawTitle = userMessage.replace(Regex("(?i)(add goal:?|set goal:?|create goal:?|save for|category\\s*\\w+|target\\s*\\$?\\d+|\\$\\d+)"), "").trim()
                val title = rawTitle.ifBlank { "Emergency Reserve" }

                val result = executeLocalTool(
                    "add_goal",
                    JSONObject().put("title", title).put("targetAmount", targetAmount).put("category", "Savings"),
                    dao
                )
                actions.add(result)
                return@withContext AgentTurnResponse(
                    finalText = "Created target goal: \"$title\" (₹${String.format(Locale("en", "IN"), "%.0f", targetAmount)}).",
                    actionsExecuted = actions,
                    modelUsed = model
                )
            } else {
                val result = executeLocalTool("query_goals", JSONObject(), dao)
                actions.add(result)
                return@withContext AgentTurnResponse(
                    finalText = "Here are your active milestone goals:\n${result.dataPreview}",
                    actionsExecuted = actions,
                    modelUsed = model
                )
            }
        }

        // 10. LIFE CHAPTERS INTENT (ADD & QUERY)
        if (lower.contains("chapter") || lower.contains("life narrative") || lower.contains("next horizon")) {
            if (lower.contains("add") || lower.contains("start") || lower.contains("new chapter") || lower.contains("create")) {
                val title = userMessage.replace(Regex("(?i)^(start new chapter:?|start chapter:?|add new chapter:?|add chapter:?|new chapter:?|create chapter:?|chapter:?)\\s*"), "").trim().ifBlank { "Next Chapter" }
                val result = executeLocalTool(
                    "add_chapter",
                    JSONObject().put("title", title).put("description", "Initiated via Personal OS AI").put("focusTheme", "Cyan"),
                    dao
                )
                actions.add(result)
                return@withContext AgentTurnResponse(
                    finalText = "Started new Life Chapter: \"$title\". Your personal biography has been updated.",
                    actionsExecuted = actions,
                    modelUsed = model
                )
            } else {
                val result = executeLocalTool("query_chapters", JSONObject(), dao)
                actions.add(result)
                return@withContext AgentTurnResponse(
                    finalText = "Here are your recorded Life Chapters:\n${result.dataPreview}",
                    actionsExecuted = actions,
                    modelUsed = model
                )
            }
        }

        // 11. FULL OVERVIEW INTENT
        if (lower.contains("overview") || lower.contains("status") || lower.contains("summary") || lower.contains("how am i doing") || lower.contains("personal os")) {
            val result = executeLocalTool("get_personal_os_overview", JSONObject(), dao)
            actions.add(result)
            return@withContext AgentTurnResponse(
                finalText = "Personal OS Overview:\n\n${result.dataPreview}",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // Default conversational answer
        val fallbackText = when (persona?.id) {
            "deep_reasoner" -> "I have analyzed your query from first principles. How should we decompose the next execution phase?"
            "financial_architect" -> "Capital discipline and runway velocity are key metrics. Ready to log your next inflow or expense?"
            "life_strategist" -> "Holding space for your thoughts. How does this connect with your current Life Chapter?"
            else -> "I'm your Luma OS Companion. I can help you record expenses, calibrate decisions, journal thoughts, track focus rhythm, and plan life goals."
        }

        AgentTurnResponse(
            finalText = fallbackText,
            actionsExecuted = actions,
            modelUsed = model
        )
    }

    private fun buildSystemInstruction(persona: GeminiChatRole?): String {
        val roleDesc = when (persona?.id) {
            "deep_reasoner" -> "You are an Executive Life Strategist and Deep Decision Reasoner. You help the user maximize leverage, protect focus blocks, optimize burn rate, calibrate high-stakes decisions, and decompose complex challenges."
            "life_strategist" -> "You are a Philosophical Scribe and Life Biographer. You help the user identify deep patterns, align actions with values, manage life chapters, and understand emotional undercurrents."
            "financial_architect" -> "You are a Sovereign Financial Architect and Capital Mentor. You view the user's life as interconnected feedback loops between financial runway, capital velocity, and deliberate milestone goals."
            "fast_assistant" -> "You are a High-Velocity Assistant. You provide ultra-rapid, concise, and direct answers in 1-2 sentences while executing requested operations immediately."
            else -> persona?.systemInstruction ?: "You are Luma's Personal OS AI Companion."
        }

        return """
            $roleDesc
            
            IMPORTANT CONTEXT & CURRENCY DIRECTIVE:
            - The user is based in India.
            - The default currency is Indian Rupees (₹ / INR) everywhere. Always display, calculate, and format financial numbers using the Rupee symbol (₹) or INR. Never use dollars ($) unless the user explicitly asks about USD.
            
            You have full tool access to query, filter, add, delete, and update the user's Personal OS records across:
            1. Expenses & Money (query_expenses, add_expense, delete_expense)
            2. Mind Journal & Thoughts (query_thoughts, add_thought, delete_thought)
            3. Decisions & Calibration (query_decisions, add_decision, resolve_decision, delete_decision)
            4. Time & Focus Activities (query_activities, add_activity)
            5. Goals & Milestones (query_goals, add_goal, delete_goal)
            6. Life Chapters (query_chapters, add_chapter, delete_chapter)
            7. Full OS Metrics (get_personal_os_overview)
            8. Undo and Recovery (undo_last_action)
            9. Multi-Agent Specialist Delegation (consult_specialist)
            10. Multi-Agent Council (convene_council) — Wealth Architect, Cognitive Philosopher, Chronos Engine, and Life Biographer in one synthesized review
             
            Always use tools whenever the user asks to read, search, log, update, resolve, undo, or delegate data. Provide a warm, concise, structured, and beautifully formatted response explaining what you did or retrieved. Format your responses with clean Markdown headers, bullet points, and code/table blocks where helpful.
        """.trimIndent()
    }

    private fun buildToolDeclarations(): JSONArray {
        val toolsArray = JSONArray()
        val toolObj = JSONObject()
        val funcArray = JSONArray()

        // 1. query_expenses
        funcArray.put(
            createFunctionDef(
                name = "query_expenses",
                desc = "Query and filter the user's expenses by category, merchant, or amount range",
                properties = mapOf(
                    "category" to ("STRING" to "Category filter (e.g. Food, Transport, SaaS, Health, Shopping, Learning)"),
                    "merchant" to ("STRING" to "Merchant name filter"),
                    "minAmount" to ("NUMBER" to "Minimum monetary amount"),
                    "maxAmount" to ("NUMBER" to "Maximum monetary amount"),
                    "limit" to ("INTEGER" to "Max records to return")
                )
            )
        )

        // 2. add_expense
        funcArray.put(
            createFunctionDef(
                name = "add_expense",
                desc = "Add or log a new expense or income record",
                properties = mapOf(
                    "amount" to ("NUMBER" to "The monetary amount"),
                    "category" to ("STRING" to "Category (Food, Transport, SaaS, Health, Shopping, Housing, Learning)"),
                    "note" to ("STRING" to "Context note or merchant description"),
                    "isIncome" to ("BOOLEAN" to "True if this is income, false if expense")
                ),
                required = listOf("amount", "category")
            )
        )

        // 3. delete_expense
        funcArray.put(
            createFunctionDef(
                name = "delete_expense",
                desc = "Delete an expense record by its ID (stored in undo stack)",
                properties = mapOf("id" to ("INTEGER" to "Expense ID to delete")),
                required = listOf("id")
            )
        )

        // 4. query_thoughts
        funcArray.put(
            createFunctionDef(
                name = "query_thoughts",
                desc = "Search and query thoughts, reflections, and ideas in the Mind journal",
                properties = mapOf(
                    "query" to ("STRING" to "Text query to match in content"),
                    "tag" to ("STRING" to "Hashtag filter (e.g. #strategy, #burnout, #idea)"),
                    "limit" to ("INTEGER" to "Max records to return")
                )
            )
        )

        // 5. add_thought
        funcArray.put(
            createFunctionDef(
                name = "add_thought",
                desc = "Record a new thought, reflection, or note in the user's cognitive journal",
                properties = mapOf(
                    "content" to ("STRING" to "The reflection or note text"),
                    "thoughtType" to ("STRING" to "Type: Reflection, Idea, Observation, Gratitude"),
                    "tags" to ("STRING" to "Space-separated hashtags (e.g. #focus #clarity)")
                ),
                required = listOf("content")
            )
        )

        // 6. delete_thought
        funcArray.put(
            createFunctionDef(
                name = "delete_thought",
                desc = "Delete a thought record by its ID (stored in undo stack)",
                properties = mapOf("id" to ("INTEGER" to "Thought ID to delete")),
                required = listOf("id")
            )
        )

        // 7. query_decisions
        funcArray.put(
            createFunctionDef(
                name = "query_decisions",
                desc = "Query decisions and predictions with status and conviction filters",
                properties = mapOf(
                    "status" to ("STRING" to "Status filter: 'PENDING', 'RESOLVED', or 'ALL'")
                )
            )
        )

        // 8. add_decision
        funcArray.put(
            createFunctionDef(
                name = "add_decision",
                desc = "Log a critical decision with prediction, confidence percentage, and reasoning",
                properties = mapOf(
                    "decisionText" to ("STRING" to "The decision or choice made"),
                    "confidencePercent" to ("INTEGER" to "Confidence / conviction score from 0 to 100"),
                    "contextText" to ("STRING" to "Context and background reasoning"),
                    "expectedOutcome" to ("STRING" to "Expected outcome or prediction")
                ),
                required = listOf("decisionText", "confidencePercent")
            )
        )

        // 9. resolve_decision
        funcArray.put(
            createFunctionDef(
                name = "resolve_decision",
                desc = "Update and resolve the retrospective outcome of a decision",
                properties = mapOf(
                    "id" to ("INTEGER" to "The decision ID"),
                    "actualOutcome" to ("STRING" to "What actually happened"),
                    "reflectionText" to ("STRING" to "Learnings and calibration reflection")
                ),
                required = listOf("id", "actualOutcome")
            )
        )

        // 10. delete_decision
        funcArray.put(
            createFunctionDef(
                name = "delete_decision",
                desc = "Delete a decision record by its ID (stored in undo stack)",
                properties = mapOf("id" to ("INTEGER" to "Decision ID to delete")),
                required = listOf("id")
            )
        )

        // 11. query_activities
        funcArray.put(
            createFunctionDef(
                name = "query_activities",
                desc = "Query logged focus blocks and time activities",
                properties = mapOf(
                    "activityType" to ("STRING" to "Filter by type (Deep Work, Meeting, Workout, Learning, Social)")
                )
            )
        )

        // 12. add_activity
        funcArray.put(
            createFunctionDef(
                name = "add_activity",
                desc = "Log a focus block or time activity session",
                properties = mapOf(
                    "activityName" to ("STRING" to "Name of the activity"),
                    "durationMinutes" to ("INTEGER" to "Duration in minutes"),
                    "activityType" to ("STRING" to "Type (Deep Work, Meeting, Workout, Learning, Social)"),
                    "notes" to ("STRING" to "Optional notes")
                ),
                required = listOf("activityName", "durationMinutes")
            )
        )

        // 13. query_goals
        funcArray.put(
            createFunctionDef(
                name = "query_goals",
                desc = "Query financial and personal milestone goals",
                properties = emptyMap()
            )
        )

        // 14. add_goal
        funcArray.put(
            createFunctionDef(
                name = "add_goal",
                desc = "Create a new target goal",
                properties = mapOf(
                    "title" to ("STRING" to "Goal title"),
                    "targetAmount" to ("NUMBER" to "Target amount or metric"),
                    "category" to ("STRING" to "Category (Savings, Investment, Purchase, Fitness)")
                ),
                required = listOf("title", "targetAmount")
            )
        )

        // 15. delete_goal
        funcArray.put(
            createFunctionDef(
                name = "delete_goal",
                desc = "Delete a goal by its ID (stored in undo stack)",
                properties = mapOf("id" to ("INTEGER" to "Goal ID to delete")),
                required = listOf("id")
            )
        )

        // 16. query_chapters
        funcArray.put(
            createFunctionDef(
                name = "query_chapters",
                desc = "Query life chapters and major milestone timelines",
                properties = emptyMap()
            )
        )

        // 17. add_chapter
        funcArray.put(
            createFunctionDef(
                name = "add_chapter",
                desc = "Create a new Life Chapter milestone",
                properties = mapOf(
                    "title" to ("STRING" to "Chapter title"),
                    "description" to ("STRING" to "Description or narrative"),
                    "focusTheme" to ("STRING" to "Focus theme")
                ),
                required = listOf("title")
            )
        )

        // 18. delete_chapter
        funcArray.put(
            createFunctionDef(
                name = "delete_chapter",
                desc = "Delete a life chapter by its ID (stored in undo stack)",
                properties = mapOf("id" to ("INTEGER" to "Chapter ID to delete")),
                required = listOf("id")
            )
        )

        // 19. get_personal_os_overview
        funcArray.put(
            createFunctionDef(
                name = "get_personal_os_overview",
                desc = "Fetch complete real-time overview metrics across money, time, thoughts, and decisions",
                properties = emptyMap()
            )
        )

        // 20. undo_last_action
        funcArray.put(
            createFunctionDef(
                name = "undo_last_action",
                desc = "Restore and recover the most recently deleted item (expense, thought, decision, goal, or chapter)",
                properties = emptyMap()
            )
        )

        // 21. consult_specialist
        funcArray.put(
            createFunctionDef(
                name = "consult_specialist",
                desc = "Consult and delegate sub-problems to a specialized agent persona (financial_architect, deep_reasoner, life_strategist, fast_assistant)",
                properties = mapOf(
                    "specialistId" to ("STRING" to "Target specialist: 'financial_architect', 'deep_reasoner', 'life_strategist', 'fast_assistant'"),
                    "query" to ("STRING" to "Specific sub-question or domain analysis requested")
                ),
                required = listOf("specialistId", "query")
            )
        )

        // 22. convene_council
        funcArray.put(
            createFunctionDef(
                name = "convene_council",
                desc = "Convene Luma's multi-agent council — Wealth Architect, Cognitive Philosopher, Chronos Engine, and Life Biographer — and return a synthesized cross-domain review with one concrete next step",
                properties = mapOf(
                    "query" to ("STRING" to "The review question, e.g. 'weekly review', 'full council review', or 'how are my money and focus trending'")
                ),
                required = listOf("query")
            )
        )

        toolObj.put("functionDeclarations", funcArray)
        toolsArray.put(toolObj)
        return toolsArray
    }

    private fun createFunctionDef(
        name: String,
        desc: String,
        properties: Map<String, Pair<String, String>>,
        required: List<String> = emptyList()
    ): JSONObject {
        val def = JSONObject()
        def.put("name", name)
        def.put("description", desc)

        val params = JSONObject()
        params.put("type", "OBJECT")
        val propsObj = JSONObject()
        for ((pName, pMeta) in properties) {
            val pObj = JSONObject()
            pObj.put("type", pMeta.first)
            pObj.put("description", pMeta.second)
            propsObj.put(pName, pObj)
        }
        params.put("properties", propsObj)
        if (required.isNotEmpty()) {
            val reqArray = JSONArray()
            required.forEach { reqArray.put(it) }
            params.put("required", reqArray)
        }
        def.put("parameters", params)
        return def
    }

    private fun Double.format(digits: Int): String = String.format(Locale.US, "%.${digits}f", this)

    private fun formatDate(timestamp: Long): String {
        return try {
            val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
            sdf.format(Date(timestamp))
        } catch (e: Exception) {
            "Recent"
        }
    }
}
