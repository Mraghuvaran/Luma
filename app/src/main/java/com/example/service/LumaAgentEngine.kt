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
 * Agentic AI Engine for Luma Personal OS.
 * Powered by Google Gemini Function Calling & Tool Execution.
 * Allows the AI Companion to autonomously query, add, update, and manage all life domain records.
 */
class LumaAgentEngine(
    private val geminiService: GeminiService = GeminiService(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Executes an agentic conversation turn with full tool calling capabilities across the Room database.
     */
    suspend fun processAgentTurn(
        userMessage: String,
        conversationHistory: List<GeminiChatMessage> = emptyList(),
        persona: GeminiChatRole? = null,
        dao: LumaDao,
        model: String = GeminiService.MODEL_FLASH
    ): AgentTurnResponse = withContext(Dispatchers.IO) {
        val executedActions = mutableListOf<AgentActionResult>()

        val apiKey = com.example.BuildConfig.GEMINI_API_KEY
        val hasKey = apiKey.isNotBlank() && !apiKey.startsWith("MY_GEMINI", ignoreCase = true) && apiKey != "null"

        if (hasKey) {
            try {
                val resolvedModel = when {
                    model.contains("pro", ignoreCase = true) -> GeminiService.MODEL_PRO
                    model.contains("lite", ignoreCase = true) -> GeminiService.MODEL_FLASH_LITE
                    else -> GeminiService.MODEL_FLASH
                }

                val systemPrompt = buildSystemInstruction(persona)
                val toolsJson = buildToolDeclarations()

                // Initial Request Body
                val requestPayload = JSONObject()
                val contentsArray = JSONArray()

                // Add past conversation turns
                val recent = conversationHistory.takeLast(10)
                for (msg in recent) {
                    val turnObj = JSONObject()
                    turnObj.put("role", if (msg.role == "user") "user" else "model")
                    val parts = JSONArray()
                    val p = JSONObject()
                    p.put("text", msg.text)
                    parts.put(p)
                    turnObj.put("parts", parts)
                    contentsArray.put(turnObj)
                }

                // Add current user turn
                val userTurn = JSONObject()
                userTurn.put("role", "user")
                val userParts = JSONArray()
                val textPart = JSONObject()
                textPart.put("text", userMessage)
                userParts.put(textPart)
                userTurn.put("parts", userParts)
                contentsArray.put(userTurn)

                requestPayload.put("contents", contentsArray)

                // Add System Instruction
                val sysObj = JSONObject()
                val sysParts = JSONArray()
                val sp = JSONObject()
                sp.put("text", systemPrompt)
                sysParts.put(sp)
                sysObj.put("parts", sysParts)
                requestPayload.put("systemInstruction", sysObj)

                // Add Tools
                requestPayload.put("tools", toolsJson)

                // Add Generation Config
                val genConfig = JSONObject()
                genConfig.put("temperature", 0.4)
                requestPayload.put("generationConfig", genConfig)

                // First Turn Call
                val url = "https://generativelanguage.googleapis.com/v1beta/$resolvedModel:generateContent?key=$apiKey"
                val request = Request.Builder()
                    .url(url)
                    .post(requestPayload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string()
                    if (response.isSuccessful && !responseBody.isNullOrBlank()) {
                        val root = JSONObject(responseBody)
                        val candidates = root.optJSONArray("candidates")
                        if (candidates != null && candidates.length() > 0) {
                            val candidate = candidates.getJSONObject(0)
                            val content = candidate.optJSONObject("content")
                            val parts = content?.optJSONArray("parts")

                            if (parts != null && parts.length() > 0) {
                                var functionCallObj: JSONObject? = null
                                var textContent = ""

                                for (i in 0 until parts.length()) {
                                    val part = parts.getJSONObject(i)
                                    if (part.has("functionCall")) {
                                        functionCallObj = part.getJSONObject("functionCall")
                                    }
                                    if (part.has("text")) {
                                        textContent += part.optString("text")
                                    }
                                }

                                if (functionCallObj != null) {
                                    val functionName = functionCallObj.optString("name")
                                    val args = functionCallObj.optJSONObject("args") ?: JSONObject()

                                    // Execute local tool on Room DAO
                                    val toolResult = executeLocalTool(functionName, args, dao)
                                    executedActions.add(toolResult)

                                    // Follow-up call to Gemini providing the function response
                                    val followUpPayload = JSONObject()
                                    val followUpContents = JSONArray()

                                    // Clone prior turns
                                    for (j in 0 until contentsArray.length()) {
                                        followUpContents.put(contentsArray.getJSONObject(j))
                                    }

                                    // Model function call turn
                                    val modelFuncTurn = JSONObject()
                                    modelFuncTurn.put("role", "model")
                                    val mParts = JSONArray()
                                    val fcPart = JSONObject()
                                    fcPart.put("functionCall", functionCallObj)
                                    mParts.put(fcPart)
                                    modelFuncTurn.put("parts", mParts)
                                    followUpContents.put(modelFuncTurn)

                                    // Function execution response turn
                                    val funcRespTurn = JSONObject()
                                    funcRespTurn.put("role", "user") // or function role in v1beta
                                    val frParts = JSONArray()
                                    val frPart = JSONObject()
                                    val frInner = JSONObject()
                                    frInner.put("name", functionName)
                                    val respObj = JSONObject()
                                    respObj.put("result", toolResult.dataPreview ?: toolResult.summaryText)
                                    respObj.put("success", toolResult.success)
                                    frInner.put("response", respObj)
                                    frPart.put("functionResponse", frInner)
                                    frParts.put(frPart)
                                    funcRespTurn.put("parts", frParts)
                                    followUpContents.put(funcRespTurn)

                                    followUpPayload.put("contents", followUpContents)
                                    followUpPayload.put("systemInstruction", sysObj)
                                    followUpPayload.put("generationConfig", genConfig)

                                    val followUpReq = Request.Builder()
                                        .url(url)
                                        .post(followUpPayload.toString().toRequestBody(jsonMediaType))
                                        .build()

                                    client.newCall(followUpReq).execute().use { followUpRes ->
                                        val fuBody = followUpRes.body?.string()
                                        if (followUpRes.isSuccessful && !fuBody.isNullOrBlank()) {
                                            val fuRoot = JSONObject(fuBody)
                                            val fuCand = fuRoot.optJSONArray("candidates")?.optJSONObject(0)
                                            val fuParts = fuCand?.optJSONObject("content")?.optJSONArray("parts")
                                            val finalAnswer = fuParts?.optJSONObject(0)?.optString("text")
                                            if (!finalAnswer.isNullOrBlank()) {
                                                return@withContext AgentTurnResponse(
                                                    finalText = finalAnswer,
                                                    actionsExecuted = executedActions,
                                                    modelUsed = resolvedModel
                                                )
                                            }
                                        }
                                    }

                                    // If follow up did not return text, return structured tool outcome
                                    return@withContext AgentTurnResponse(
                                        finalText = "I have executed the requested operation: ${toolResult.summaryText}",
                                        actionsExecuted = executedActions,
                                        modelUsed = resolvedModel
                                    )
                                } else if (textContent.isNotBlank()) {
                                    return@withContext AgentTurnResponse(
                                        finalText = textContent,
                                        actionsExecuted = emptyList(),
                                        modelUsed = resolvedModel
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // Fall back to autonomous deterministic engine
            }
        }

        // Deterministic Autonomous Engine (Zero-Latency Local Fallback & Prototyping)
        executeLocalAutonomousTurn(userMessage, persona, dao, model)
    }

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

                    val all = dao.getAllExpenses().first()
                    var filtered = all.filter { !it.isIncome }
                    if (category != null) {
                        filtered = filtered.filter { it.category.contains(category, ignoreCase = true) }
                    }
                    if (merchant != null) {
                        filtered = filtered.filter { it.contextNote.contains(merchant, ignoreCase = true) }
                    }
                    filtered = filtered.filter { it.amount in minAmount..maxAmount }.take(limit)

                    val totalSum = filtered.sumOf { it.amount }
                    val preview = filtered.joinToString("\n") { "• $${String.format(Locale.US, "%.2f", it.amount)} | ${it.category} | ${it.contextNote}" }

                    AgentActionResult(
                        toolName = "query_expenses",
                        summaryText = "Found ${filtered.size} expenses totaling $${String.format(Locale.US, "%.2f", totalSum)}",
                        success = true,
                        dataPreview = "Total: $${String.format(Locale.US, "%.2f", totalSum)}\n$preview"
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
                        summaryText = "Added ${if (isIncome) "income" else "expense"} of $${String.format(Locale.US, "%.2f", amount)} ($category)",
                        success = true,
                        dataPreview = "Created record ID #$id: $${String.format(Locale.US, "%.2f", amount)} in $category [Note: $note]"
                    )
                }

                "delete_expense" -> {
                    val id = args.optLong("id", -1L)
                    val count = if (id > 0) dao.deleteExpenseById(id) else 0
                    AgentActionResult(
                        toolName = "delete_expense",
                        summaryText = if (count > 0) "Deleted expense record #$id" else "Expense record #$id not found",
                        success = count > 0,
                        dataPreview = "Deleted rows: $count"
                    )
                }

                "query_thoughts" -> {
                    val query = args.optString("query").takeIf { it.isNotBlank() }
                    val tag = args.optString("tag").takeIf { it.isNotBlank() }
                    val limit = args.optInt("limit", 10)

                    val all = dao.getAllThoughts().first()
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
                    val count = if (id > 0) dao.deleteThoughtById(id) else 0
                    AgentActionResult(
                        toolName = "delete_thought",
                        summaryText = if (count > 0) "Deleted thought #$id" else "Thought #$id not found",
                        success = count > 0,
                        dataPreview = "Deleted rows: $count"
                    )
                }

                "query_decisions" -> {
                    val status = args.optString("status", "ALL")
                    val all = dao.getAllDecisions().first()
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

                "query_activities" -> {
                    val type = args.optString("activityType").takeIf { it.isNotBlank() }
                    val all = dao.getAllActivities().first()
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

                "query_goals" -> {
                    val all = dao.getAllGoals().first()
                    val preview = all.joinToString("\n") {
                        "• Goal #${it.id}: ${it.title} - $${it.currentAmount}/$${it.targetAmount} (${if (it.isCompleted) "Completed" else "In Progress"})"
                    }
                    AgentActionResult(
                        toolName = "query_goals",
                        summaryText = "Retrieved ${all.size} goals (${all.count { it.isCompleted }} completed)",
                        success = true,
                        dataPreview = preview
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
                        summaryText = "Created new goal: $title ($${String.format(Locale.US, "%.0f", targetAmount)})",
                        success = true,
                        dataPreview = "Goal ID #$id created"
                    )
                }

                "query_chapters" -> {
                    val chapters = dao.getAllChapters().first()
                    val preview = chapters.joinToString("\n") { "• Chapter #${it.id}: \"${it.title}\" | Started: ${formatDate(it.startDate)}" }
                    AgentActionResult(
                        toolName = "query_chapters",
                        summaryText = "Retrieved ${chapters.size} life chapters",
                        success = true,
                        dataPreview = preview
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
                        dataPreview = "Chapter ID #$id created"
                    )
                }

                "get_personal_os_overview" -> {
                    val expenses = dao.getAllExpenses().first()
                    val thoughts = dao.getAllThoughts().first()
                    val decisions = dao.getAllDecisions().first()
                    val activities = dao.getAllActivities().first()
                    val chapters = dao.getAllChapters().first()
                    val insights = dao.getVisibleInsights().first()

                    val totalSpent = expenses.filter { !it.isIncome }.sumOf { it.amount }
                    val focusMins = activities.filter { it.activityType == "Deep Work" }.sumOf { it.durationMinutes }
                    val pendingDecisions = decisions.count { !it.isResolved }

                    val summary = """
                        Personal OS Status:
                        • Expenses: ${expenses.size} items (Total spent: $${String.format(Locale.US, "%.2f", totalSpent)})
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
    private suspend fun executeLocalAutonomousTurn(
        userMessage: String,
        persona: GeminiChatRole?,
        dao: LumaDao,
        model: String
    ): AgentTurnResponse = withContext(Dispatchers.IO) {
        val lower = userMessage.lowercase(Locale.US)
        val actions = mutableListOf<AgentActionResult>()

        // 1. ADD EXPENSE INTENT
        if ((lower.contains("spent") || lower.contains("spend") || lower.contains("add expense") || lower.contains("bought") || lower.contains("paid")) &&
            (lower.contains("$") || lower.contains("dollars") || Regex("\\b\\d+(\\.\\d{1,2})?\\b").containsMatchIn(lower))
        ) {
            val amountMatch = Regex("\\$?(\\d+(\\.\\d{1,2})?)").find(userMessage)
            val amount = amountMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 25.0

            val category = when {
                lower.contains("food") || lower.contains("dinner") || lower.contains("lunch") || lower.contains("coffee") || lower.contains("grocery") -> "Food"
                lower.contains("uber") || lower.contains("flight") || lower.contains("transit") || lower.contains("gas") -> "Transport"
                lower.contains("software") || lower.contains("subscription") || lower.contains("saas") || lower.contains("aws") -> "SaaS"
                lower.contains("gym") || lower.contains("health") || lower.contains("doctor") -> "Health"
                lower.contains("book") || lower.contains("course") -> "Learning"
                else -> "Shopping"
            }

            val note = userMessage.replace(Regex("(?i)(add expense|spent|paid|for|\\$)"), "").trim()
            val result = executeLocalTool(
                "add_expense",
                JSONObject().put("amount", amount).put("category", category).put("note", note.ifBlank { "Logged via Assistant" }),
                dao
            )
            actions.add(result)

            val personaTone = when (persona?.id) {
                "deep_reasoner" -> "Logged $${String.format(Locale.US, "%.2f", amount)} under $category. I'll monitor this against your runway projections."
                "life_strategist" -> "Recorded $${String.format(Locale.US, "%.2f", amount)} for $category. Reflecting on whether this investment served your core intention."
                else -> "Added $${String.format(Locale.US, "%.2f", amount)} to $category ($note). Database record updated."
            }

            return@withContext AgentTurnResponse(finalText = personaTone, actionsExecuted = actions, modelUsed = model)
        }

        // 2. QUERY EXPENSES INTENT
        if (lower.contains("how much") || lower.contains("show expense") || lower.contains("query expense") || lower.contains("spending on") || lower.contains("what did i spend")) {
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

        // 4. QUERY THOUGHTS INTENT
        if (lower.contains("show thoughts") || lower.contains("query thoughts") || lower.contains("find thought") || lower.contains("search thought") || lower.contains("reflections on")) {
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
                Regex("(\\d+)\\s*(min|m)").find(userMessage)?.groupValues?.get(1)?.toIntOrNull() ?: 60
            }

            val result = executeLocalTool(
                "add_activity",
                JSONObject()
                    .put("activityName", userMessage.replace(Regex("(?i)(add activity:?|worked on|for|\\d+.*)"), "").trim().ifBlank { "Deep Work Session" })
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

        // 9. FULL OVERVIEW INTENT
        if (lower.contains("overview") || lower.contains("status") || lower.contains("summary") || lower.contains("how am i doing") || lower.contains("personal os")) {
            val result = executeLocalTool("get_personal_os_overview", JSONObject(), dao)
            actions.add(result)

            val synthesis = when (persona?.id) {
                "deep_reasoner" -> "Here is your operational snapshot. Your balance and focus allocation remain balanced. Let's maintain high leverage in this chapter."
                "life_strategist" -> "Your personal OS reflects meaningful balance across creative focus, resources, and intentional reflection."
                else -> "Personal OS overview synchronized across all local domains."
            }

            return@withContext AgentTurnResponse(
                finalText = "$synthesis\n\n${result.dataPreview}",
                actionsExecuted = actions,
                modelUsed = model
            )
        }

        // General conversational response with prompt suggestions
        val defaultResponse = when (persona?.id) {
            "deep_reasoner" -> "I am connected to your Personal OS. You can ask me to analyze expenses, query past thoughts, log new decisions with conviction ratings, or calibrate outcomes."
            "life_strategist" -> "I am here to help you reflect on the patterns across your time, money, and mind. Tell me what is on your mind or ask me to review your life chapters."
            else -> "Luma Agent Engine active. I can query and update your expenses, activities, thoughts, goals, and decisions."
        }

        AgentTurnResponse(
            finalText = defaultResponse,
            actionsExecuted = emptyList(),
            modelUsed = model
        )
    }

    private fun buildSystemInstruction(persona: GeminiChatRole?): String {
        val roleDesc = when (persona?.id) {
            "deep_reasoner" -> "You are an Executive Life Strategist. You help the user maximize leverage, protect focus blocks, optimize burn rate, and calibrate high-stakes decisions."
            "life_strategist" -> "You are a Philosophical Scribe. You help the user identify deep patterns, align actions with values, and understand emotional undercurrents."
            "financial_architect" -> "You are a Systems Architect. You view the user's life as interconnected feedback loops between financial runway, cognitive load, and deliberate milestones."
            else -> persona?.systemInstruction ?: "You are Luma's Personal OS AI Companion."
        }

        return """
            $roleDesc
            
            You have full tool access to query, filter, add, delete, and update the user's Personal OS records across:
            1. Expenses & Money (query_expenses, add_expense, delete_expense)
            2. Mind Journal & Thoughts (query_thoughts, add_thought, delete_thought)
            3. Decisions & Calibration (query_decisions, add_decision, resolve_decision)
            4. Time & Focus Activities (query_activities, add_activity)
            5. Goals & Milestones (query_goals, add_goal)
            6. Life Chapters (query_chapters, add_chapter)
            7. Full OS Metrics (get_personal_os_overview)
            
            Always use tools whenever the user asks to read, search, log, update, or resolve data. Provide a warm, concise, and structured answer explaining what you did or retrieved.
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
                desc = "Delete an expense record by its ID",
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
                desc = "Delete a thought record by its ID",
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

        // 10. query_activities
        funcArray.put(
            createFunctionDef(
                name = "query_activities",
                desc = "Query logged focus blocks and time activities",
                properties = mapOf(
                    "activityType" to ("STRING" to "Filter by type (Deep Work, Meeting, Workout, Learning, Social)")
                )
            )
        )

        // 11. add_activity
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

        // 12. query_goals
        funcArray.put(
            createFunctionDef(
                name = "query_goals",
                desc = "Query financial and personal milestone goals",
                properties = emptyMap()
            )
        )

        // 13. add_goal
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

        // 14. query_chapters
        funcArray.put(
            createFunctionDef(
                name = "query_chapters",
                desc = "Query life chapters and major milestone timelines",
                properties = emptyMap()
            )
        )

        // 15. add_chapter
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

        // 16. get_personal_os_overview
        funcArray.put(
            createFunctionDef(
                name = "get_personal_os_overview",
                desc = "Fetch complete real-time overview metrics across money, time, thoughts, and decisions",
                properties = emptyMap()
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
