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
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/**
 * Phase 2 specialist identities for Luma's multi-agent council (AGENT.md §3.1).
 *
 * Each identity owns one domain. The offline path composes its section only from
 * data returned by the engine's real query tools and the Room DAO — never from invented
 * numbers — and says so plainly when a domain has no records.
 */
enum class CouncilSpecialist(
    val id: String,
    val title: String,
    val subtitle: String,
    val systemInstruction: String
) {
    WEALTH_ARCHITECT(
        id = "wealth_architect",
        title = "Wealth Architect",
        subtitle = "Budget trajectory, runway months, impulse flags",
        systemInstruction = "You are the Wealth Architect on Luma's council. You model budget trajectory, runway months, and impulse-spend flags strictly from the recorded ledger. Every figure is in Indian Rupees (₹). Never state a number that is not in the data; when the ledger is empty, say exactly that."
    ),
    COGNITIVE_PHILOSOPHER(
        id = "cognitive_philosopher",
        title = "Cognitive Philosopher",
        subtitle = "Decision review, possible biases, calibration",
        systemInstruction = "You are the Cognitive Philosopher on Luma's council. You revisit recorded decisions, name possible cognitive biases (planning fallacy, overconfidence, hindsight bias), and score calibration accuracy against stated conviction. You speak in possibilities rather than verdicts, and you cite the decisions you reviewed."
    ),
    CHRONOS_ENGINE(
        id = "chronos_engine",
        title = "Chronos Engine",
        subtitle = "Focus minutes by type against meeting load",
        systemInstruction = "You are the Chronos Engine on Luma's council. You compare focus minutes by activity type against meeting load and propose one concrete schedule change. You use only time that has been logged; if nothing has been logged, you say so."
    ),
    LIFE_BIOGRAPHER(
        id = "life_biographer",
        title = "Life Biographer",
        subtitle = "Narrative thread across chapters, thoughts, decisions",
        systemInstruction = "You are the Life Biographer on Luma's council. You trace the narrative thread running through recorded chapters, thoughts, and decisions and name the era the data describes. You quote real chapter titles and never invent a milestone."
    );

    fun toChatRole(model: String): GeminiChatRole = GeminiChatRole(
        id = id,
        title = title,
        subtitle = subtitle,
        defaultModel = model,
        systemInstruction = systemInstruction
    )
}

/**
 * One specialist's contribution to a council review. [toolsRun] is the ledger evidence
 * for the UI, and [tensionHook] lets the synthesis spot genuine cross-domain disagreement.
 */
data class CouncilSection(
    val specialistId: String,
    val specialistTitle: String,
    val text: String,
    val takeaway: String,
    val toolsRun: List<String>,
    val tensionHook: String? = null
)

/**
 * A complete council review: every section, the merged synthesis, any tension, one next step,
 * and the roll of specialists + tools that produced it.
 */
data class CouncilResponse(
    val query: String,
    val sections: List<CouncilSection>,
    val synthesis: String,
    val tensionNote: String?,
    val nextStep: String,
    val specialistsEngaged: List<String>,
    val toolsRun: List<String>,
    val modelUsed: String
) {
    /** Full, readable rendering for the agent ledger: synthesis first, then each section. */
    fun renderForLedger(): String = buildString {
        appendLine(synthesis)
        if (sections.isNotEmpty()) {
            appendLine()
            for (section in sections) {
                appendLine("${section.specialistTitle}: ${section.text}")
                appendLine()
            }
        }
    }.trim()
}

private val MONEY_INTENT = listOf(
    "money", "spend", "spending", "expense", "budget", "rupee", "₹", "salary",
    "income", "cost", "financial", "wealth", "afford", "runway", "saving", "cash", "bill"
)
private val DECISION_INTENT = listOf(
    "decision", "decide", "decided", "choice", "chose", "bias", "calibrat", "regret",
    "retrospect", "outcome", "judgment", "judgement", "past"
)
private val TIME_INTENT = listOf(
    "time", "focus", "schedule", "calendar", "meeting", "deep work", "productivity",
    "rhythm", "energy", "burnout", "hours"
)
private val LIFE_INTENT = listOf(
    "life", "chapter", "story", "narrative", "biograph", "journey", "era",
    "milestone", "identity", "meaning", "reflect"
)
private val BROAD_COUNCIL_INTENT = listOf(
    "council", "weekly review", "full review", "full council", "review everything",
    "whole picture", "second opinion", "360 review", "complete review", "overall review"
)

private val DISCRETIONARY_CATEGORIES = setOf("shopping", "food", "entertainment")
private val POSITIVE_OUTCOME = listOf(
    "success", "succeed", "completed", "worked", "smooth", "achieved", "delivered",
    "shipped", "growth", "good", "better", "thriving", "landed", "improved"
)
private val NEGATIVE_OUTCOME = listOf(
    "fail", "delay", "miss", "regret", "worse", "stall", "setback", "cancel", "drift", "abandon", "poor"
)

private val RUPEE_TOTAL_REGEX = Regex("totaling ₹([\\d,.]+)")
private val FOUND_EXPENSES_REGEX = Regex("Found (\\d+) expenses")

/**
 * Routes a query to the specialists who should speak. Broad reviews ("council", "weekly review",
 * "full review", "second opinion") convene all four; otherwise keyword intent picks 2–3 domains,
 * always guaranteeing at least two voices so a synthesis is possible.
 */
fun routeCouncil(query: String): List<CouncilSpecialist> {
    val lower = query.lowercase(Locale.US)
    if (BROAD_COUNCIL_INTENT.any { lower.contains(it) }) {
        return CouncilSpecialist.values().toList()
    }

    val picked = mutableListOf<CouncilSpecialist>()
    if (MONEY_INTENT.any { lower.contains(it) }) picked += CouncilSpecialist.WEALTH_ARCHITECT
    if (DECISION_INTENT.any { lower.contains(it) }) picked += CouncilSpecialist.COGNITIVE_PHILOSOPHER
    if (TIME_INTENT.any { lower.contains(it) }) picked += CouncilSpecialist.CHRONOS_ENGINE
    if (LIFE_INTENT.any { lower.contains(it) }) picked += CouncilSpecialist.LIFE_BIOGRAPHER

    if (picked.isEmpty()) {
        return listOf(CouncilSpecialist.WEALTH_ARCHITECT, CouncilSpecialist.LIFE_BIOGRAPHER)
    }
    if (picked.size == 1) {
        val only = picked.first()
        picked += if (only == CouncilSpecialist.LIFE_BIOGRAPHER) {
            CouncilSpecialist.WEALTH_ARCHITECT
        } else {
            CouncilSpecialist.LIFE_BIOGRAPHER
        }
    }
    return picked.distinct().take(3)
}

/**
 * The multi-agent council. It reads the user's real records through the engine's deterministic
 * query tools + DAO, has each specialist compose a grounded section, merges them, names any
 * tension, and closes on one concrete next step.
 *
 * Offline (blank API key): every section is built from real query-tool results and templates.
 * Online (key configured): each section is handed to Gemini through a `processAgentTurn`-style
 * delegation, with the offline text kept as the fallback.
 */
class AgentCouncil(private val engine: LumaAgentEngine) {

    private val delegating = AtomicBoolean(false)

    suspend fun conveneCouncil(
        query: String,
        dao: LumaDao,
        model: String = GeminiService.MODEL_FLASH
    ): CouncilResponse = withContext(Dispatchers.IO) {
        val specialists = routeCouncil(query)
        val evidence = readEvidence(dao)

        val built = specialists.map { specialist -> specialist to buildSection(specialist, evidence, dao) }

        val allowGemini = engine.hasConfiguredApiKey() && delegating.compareAndSet(false, true)
        val sections = try {
            built.map { (specialist, offline) ->
                val aiText = if (allowGemini) {
                    runCatching { delegateToGemini(specialist, query, offline, dao, model) }.getOrNull()
                } else {
                    null
                }
                if (!aiText.isNullOrBlank()) offline.copy(text = aiText) else offline
            }
        } finally {
            if (allowGemini) delegating.set(false)
        }

        val tension = detectTension(sections)
        val nextStep = chooseNextStep(sections, evidence)
        val synthesis = composeSynthesis(query, sections, tension, nextStep)

        CouncilResponse(
            query = query,
            sections = sections,
            synthesis = synthesis,
            tensionNote = tension,
            nextStep = nextStep,
            specialistsEngaged = sections.map { it.specialistId },
            toolsRun = sections.flatMap { it.toolsRun }.distinct(),
            modelUsed = model
        )
    }

    private suspend fun buildSection(
        specialist: CouncilSpecialist,
        evidence: CouncilEvidence,
        dao: LumaDao
    ): CouncilSection = when (specialist) {
        CouncilSpecialist.WEALTH_ARCHITECT -> buildWealthSection(evidence, dao)
        CouncilSpecialist.COGNITIVE_PHILOSOPHER -> buildPhilosopherSection(evidence, dao)
        CouncilSpecialist.CHRONOS_ENGINE -> buildChronosSection(evidence, dao)
        CouncilSpecialist.LIFE_BIOGRAPHER -> buildBiographerSection(evidence, dao)
    }

    // ---------------------------------------------------------------------------------------
    // Specialist sections (offline deterministic composition from real tool + DAO data)
    // ---------------------------------------------------------------------------------------

    private suspend fun buildWealthSection(evidence: CouncilEvidence, dao: LumaDao): CouncilSection {
        // Ledger evidence: the canonical spend total comes from the real query tool.
        val expenseResult = engine.executeLocalTool("query_expenses", JSONObject().put("limit", 1000), dao)
        engine.executeLocalTool("query_goals", JSONObject(), dao)
        val tools = listOf("query_expenses", "query_goals")

        val outflows = evidence.expenses.filter { !it.isIncome }
        val incomes = evidence.expenses.filter { it.isIncome }
        if (outflows.isEmpty()) {
            return CouncilSection(
                specialistId = CouncilSpecialist.WEALTH_ARCHITECT.id,
                specialistTitle = CouncilSpecialist.WEALTH_ARCHITECT.title,
                text = "The money ledger is empty — there are no outflows to model, so budget trajectory, runway months, and impulse flags cannot be computed.",
                takeaway = "the money ledger is empty, so there is no budget trajectory or impulse pattern yet.",
                toolsRun = tools
            )
        }

        val total = parseRupeeTotal(expenseResult.summaryText) ?: outflows.sumOf { it.amount }
        val count = parseFoundExpenseCount(expenseResult.summaryText) ?: outflows.size

        val runwayText = if (incomes.isEmpty()) {
            "income is not recorded, so runway cannot be projected from spend alone"
        } else {
            val monthlyBurn = total / monthsSpanned(outflows)
            val reserve = (incomes.sumOf { it.amount } - total).coerceAtLeast(0.0) +
                evidence.goals.sumOf { it.currentAmount }
            val runwayMonths = if (monthlyBurn > 0.0) reserve / monthlyBurn else 0.0
            "runway is ${String.format(Locale.US, "%.1f", runwayMonths)} months at a ${inr(monthlyBurn)} monthly burn against a ${inr(reserve)} reserve"
        }

        val goalText = if (evidence.goals.isEmpty()) {
            "no saving target is on record"
        } else {
            "${plural(evidence.goals.size, "saving target")} on record (${inr(evidence.goals.sumOf { it.currentAmount })} of ${inr(evidence.goals.sumOf { it.targetAmount })})"
        }

        val discretionary = outflows.filter {
            it.category.lowercase(Locale.US) in DISCRETIONARY_CATEGORIES && it.amount <= 1000.0
        }
        val impulseText = if (discretionary.isEmpty()) {
            "no discretionary cluster in Shopping, Food, or Entertainment"
        } else {
            val breakdown = discretionary.groupingBy { it.category }.eachCount()
                .entries.joinToString(", ") { "${it.key} ${it.value}" }
            "${plural(discretionary.size, "discretionary outflow")} totalling ${inr(discretionary.sumOf { it.amount })} ($breakdown)"
        }

        val text = "Budget trajectory: ${inr(total)} across ${plural(count, "outflow")}. " +
            "Runway: $runwayText. Saving anchor: $goalText. Impulse-spend flags: $impulseText."
        val takeaway = if (discretionary.isNotEmpty()) {
            "the ledger shows ${inr(total)} across ${plural(count, "outflow")}, with discretionary pressure in ${discretionary.map { it.category }.distinct().joinToString(", ")}."
        } else {
            "the ledger shows ${inr(total)} across ${plural(count, "outflow")} with no discretionary cluster to flag."
        }

        return CouncilSection(
            specialistId = CouncilSpecialist.WEALTH_ARCHITECT.id,
            specialistTitle = CouncilSpecialist.WEALTH_ARCHITECT.title,
            text = text,
            takeaway = takeaway,
            toolsRun = tools,
            tensionHook = if (discretionary.isNotEmpty()) "discretionary spend" else null
        )
    }

    private suspend fun buildChronosSection(evidence: CouncilEvidence, dao: LumaDao): CouncilSection {
        engine.executeLocalTool("query_activities", JSONObject().put("activityType", "Deep Work"), dao)
        engine.executeLocalTool("query_activities", JSONObject().put("activityType", "Meeting"), dao)
        engine.executeLocalTool("query_activities", JSONObject(), dao)
        val tools = listOf("query_activities")

        val activities = evidence.activities
        if (activities.isEmpty()) {
            return CouncilSection(
                specialistId = CouncilSpecialist.CHRONOS_ENGINE.id,
                specialistTitle = CouncilSpecialist.CHRONOS_ENGINE.title,
                text = "No focus or meeting time has been logged, so there is no rhythm to optimise yet.",
                takeaway = "no time has been logged, so there is no focus-versus-meeting ratio yet.",
                toolsRun = tools
            )
        }

        val deepMinutes = activities.filter { it.activityType.equals("Deep Work", ignoreCase = true) }
            .sumOf { it.durationMinutes }
        val meetingMinutes = activities.filter { it.activityType.equals("Meeting", ignoreCase = true) }
            .sumOf { it.durationMinutes }
        val totalMinutes = activities.sumOf { it.durationMinutes }
        val typeLine = activities.groupBy { it.activityType }
            .mapValues { entry -> entry.value.sumOf { it.durationMinutes } }
            .entries.sortedByDescending { it.value }
            .take(3)
            .joinToString(", ") { "${it.key} ${it.value} min" }

        if (deepMinutes == 0 && meetingMinutes == 0) {
            return CouncilSection(
                specialistId = CouncilSpecialist.CHRONOS_ENGINE.id,
                specialistTitle = CouncilSpecialist.CHRONOS_ENGINE.title,
                text = "Focus by type: $typeLine. Nothing is tagged as Deep Work or Meeting. " +
                    "Label one block as Deep Work so the ratio has something to measure.",
                takeaway = "$totalMinutes min are logged but none as focus or meetings; the first move is to label one block.",
                toolsRun = tools
            )
        }

        val suggestion: String
        val takeaway: String
        if (meetingMinutes > deepMinutes) {
            suggestion = "Block a protected 90-minute deep-work window before your first meeting tomorrow and decline any overlap."
            takeaway = "meetings (${meetingMinutes} min) outweigh focus (${deepMinutes} min); the concrete move is a 90-minute block ahead of the calendar."
        } else {
            suggestion = "Keep the lead by adding one more 90-minute block at your peak hour and leaving the rest of the day open."
            takeaway = "focus (${deepMinutes} min) leads meetings (${meetingMinutes} min); protect the rhythm with one more 90-minute block."
        }

        return CouncilSection(
            specialistId = CouncilSpecialist.CHRONOS_ENGINE.id,
            specialistTitle = CouncilSpecialist.CHRONOS_ENGINE.title,
            text = "Focus by type: $typeLine. Deep Work $deepMinutes min against Meetings $meetingMinutes min " +
                "out of $totalMinutes min logged. $suggestion",
            takeaway = takeaway,
            toolsRun = tools,
            tensionHook = if (meetingMinutes > deepMinutes) "meeting-heavy" else null
        )
    }

    private suspend fun buildPhilosopherSection(evidence: CouncilEvidence, dao: LumaDao): CouncilSection {
        engine.executeLocalTool("query_decisions", JSONObject().put("status", "ALL"), dao)
        val tools = listOf("query_decisions")

        val decisions = evidence.decisions
        if (decisions.isEmpty()) {
            return CouncilSection(
                specialistId = CouncilSpecialist.COGNITIVE_PHILOSOPHER.id,
                specialistTitle = CouncilSpecialist.COGNITIVE_PHILOSOPHER.title,
                text = "No decisions are on record, so there is nothing to revisit and no calibration accuracy to score.",
                takeaway = "there are no recorded decisions to review yet.",
                toolsRun = tools
            )
        }

        val pending = decisions.count { !it.isResolved }
        val closed = decisions.filter { it.isResolved }
        val averageConviction = decisions.map { it.confidencePercent }.average().roundToInt()

        var wins = 0
        var losses = 0
        for (decision in closed) {
            val outcome = (decision.actualOutcome + " " + decision.reflectionText).lowercase(Locale.US)
            if (POSITIVE_OUTCOME.any { outcome.contains(it) }) wins++
            if (NEGATIVE_OUTCOME.any { outcome.contains(it) }) losses++
        }
        val scored = wins + losses
        val hitRate = if (scored > 0) (wins * 100.0 / scored).roundToInt() else null

        val biases = mutableListOf<String>()
        if (pending > closed.size) biases += "planning fallacy — more decisions are still open than closed"
        if (averageConviction >= 80 && hitRate != null && hitRate < 60) {
            biases += "overconfidence — $averageConviction% average conviction against a $hitRate% win rate"
        }
        if (closed.isNotEmpty() && losses == 0 && wins > 0) {
            biases += "hindsight bias — every closed decision reads as a win"
        }
        if (biases.isEmpty()) biases += "no strong bias signature in the current sample"

        val calibration = if (hitRate != null) {
            "calibration reads $wins of $scored closed decisions as wins ($hitRate%)"
        } else {
            "closed decisions carry no written outcome, so calibration cannot be scored"
        }

        val text = "Reviewed ${plural(decisions.size, "decision")} " +
            "(${plural(pending, "open decision", "open decisions")}, ${plural(closed.size, "closed decision", "closed decisions")}) " +
            "at $averageConviction% average conviction. Possible biases: ${biases.joinToString("; ")}. Recorded $calibration."
        val takeaway = if (pending > 0) {
            "you are carrying ${plural(pending, "open decision")} at $averageConviction% average conviction, so the loop is not yet closed."
        } else {
            "your decision ledger is fully closed at $averageConviction% average conviction."
        }

        return CouncilSection(
            specialistId = CouncilSpecialist.COGNITIVE_PHILOSOPHER.id,
            specialistTitle = CouncilSpecialist.COGNITIVE_PHILOSOPHER.title,
            text = text,
            takeaway = takeaway,
            toolsRun = tools,
            tensionHook = if (pending > 0) "open decisions" else null
        )
    }

    private suspend fun buildBiographerSection(evidence: CouncilEvidence, dao: LumaDao): CouncilSection {
        engine.executeLocalTool("query_chapters", JSONObject(), dao)
        engine.executeLocalTool("query_thoughts", JSONObject().put("limit", 50), dao)
        engine.executeLocalTool("query_decisions", JSONObject().put("status", "ALL"), dao)
        val tools = listOf("query_chapters", "query_thoughts", "query_decisions")

        val chapters = evidence.chapters
        val thoughts = evidence.thoughts
        val decisions = evidence.decisions
        if (chapters.isEmpty() && thoughts.isEmpty() && decisions.isEmpty()) {
            return CouncilSection(
                specialistId = CouncilSpecialist.LIFE_BIOGRAPHER.id,
                specialistTitle = CouncilSpecialist.LIFE_BIOGRAPHER.title,
                text = "No life chapters, reflections, or decisions are recorded, so there is no narrative thread to trace yet.",
                takeaway = "there is no recorded material for a biography yet.",
                toolsRun = tools
            )
        }

        val orderedTitles = chapters.sortedBy { it.startDate }.map { it.title }
        val thread = if (orderedTitles.isEmpty()) {
            "no chapter headings frame the record"
        } else {
            val quoted = orderedTitles.take(3).joinToString(" then ") { "\"$it\"" }
            val remaining = if (orderedTitles.size > 3) " with ${orderedTitles.size - 3} later chapter(s)" else ""
            "the thread runs through $quoted$remaining"
        }
        val text = "The record holds ${plural(chapters.size, "chapter")}, ${plural(thoughts.size, "reflection")}, " +
            "and ${plural(decisions.size, "decision")}. Narratively, $thread."
        val takeaway = if (orderedTitles.isNotEmpty()) {
            "the biography is framed by ${plural(chapters.size, "chapter")}, most recently \"${orderedTitles.last()}\"."
        } else {
            "the record has ${plural(thoughts.size, "reflection")} and ${plural(decisions.size, "decision")} but no chapter headings."
        }

        return CouncilSection(
            specialistId = CouncilSpecialist.LIFE_BIOGRAPHER.id,
            specialistTitle = CouncilSpecialist.LIFE_BIOGRAPHER.title,
            text = text,
            takeaway = takeaway,
            toolsRun = tools,
            tensionHook = if (chapters.isNotEmpty()) "chapter narrative" else null
        )
    }

    // ---------------------------------------------------------------------------------------
    // Synthesis
    // ---------------------------------------------------------------------------------------

    private fun composeSynthesis(
        query: String,
        sections: List<CouncilSection>,
        tension: String?,
        nextStep: String
    ): String = buildString {
        append("Council on \"")
        append(query)
        append("\" — ${plural(sections.size, "specialist")}: ")
        append(sections.joinToString(", ") { it.specialistTitle })
        append(". ")
        append(sections.joinToString(" ") { "${it.specialistTitle}: ${it.takeaway}" })
        if (!tension.isNullOrBlank()) {
            append(" Tension: ")
            append(tension)
        }
        append(" Next step: ")
        append(nextStep)
    }

    private fun detectTension(sections: List<CouncilSection>): String? {
        val hooks = sections.mapNotNull { it.tensionHook }.toSet()
        return when {
            "discretionary spend" in hooks && "chapter narrative" in hooks ->
                "Wealth wants discretionary outflow frozen, while the Biographer reads the same period as the chapter it funded — the question is whether that spend bought the era or delayed it."
            "meeting-heavy" in hooks ->
                "Chronos is asking for protected focus while the calendar is meeting-heavy; something scheduled has to give."
            else -> null
        }
    }

    private fun chooseNextStep(sections: List<CouncilSection>, evidence: CouncilEvidence): String {
        val hooks = sections.mapNotNull { it.tensionHook }.toSet()
        val firstOpen = evidence.decisions.firstOrNull { !it.isResolved }
        if ("open decisions" in hooks && firstOpen != null) {
            return "Close the loop on decision #${firstOpen.id} by recording its actual outcome, then review the calibration."
        }
        if ("meeting-heavy" in hooks) {
            return "Block 90 minutes of deep work before your first meeting tomorrow and protect the block."
        }
        if ("discretionary spend" in hooks) {
            val goal = evidence.goals.firstOrNull { !it.isCompleted }
            return if (goal != null) {
                "Pause discretionary spend for seven days and route the difference toward \"${goal.title}\"."
            } else {
                "Pause discretionary spend for seven days and open a savings target for the difference."
            }
        }
        if ("chapter narrative" in hooks) {
            return "Write the next chapter milestone while the current one is still live."
        }
        val hasLedger = evidence.expenses.isNotEmpty() || evidence.activities.isNotEmpty()
        return if (hasLedger) {
            "Keep the ledger warm: log one expense and one focus block this week so the next council has a baseline."
        } else {
            "Log one expense, one focus block, and one thought this week so the council has something to read."
        }
    }

    // ---------------------------------------------------------------------------------------
    // Evidence + formatting helpers
    // ---------------------------------------------------------------------------------------

    private suspend fun readEvidence(dao: LumaDao): CouncilEvidence = CouncilEvidence(
        expenses = dao.getAllExpenses().firstOrNull() ?: emptyList(),
        goals = dao.getAllGoals().firstOrNull() ?: emptyList(),
        decisions = dao.getAllDecisions().firstOrNull() ?: emptyList(),
        activities = dao.getAllActivities().firstOrNull() ?: emptyList(),
        thoughts = dao.getAllThoughts().firstOrNull() ?: emptyList(),
        chapters = dao.getAllChapters().firstOrNull() ?: emptyList()
    )

    private suspend fun delegateToGemini(
        specialist: CouncilSpecialist,
        query: String,
        offline: CouncilSection,
        dao: LumaDao,
        model: String
    ): String? {
        val prompt = buildString {
            appendLine("Council query: $query")
            appendLine()
            appendLine("Verified local data for your domain:")
            appendLine(offline.text)
            appendLine()
            appendLine("Write your council section in 2 to 4 sentences, grounded strictly in the data above. Do not invent numbers. If the domain is empty, say so plainly. Use ₹ for money.")
        }
        return engine.processAgentTurn(
            userMessage = prompt,
            conversationHistory = emptyList(),
            persona = specialist.toChatRole(model),
            dao = dao,
            model = model
        ).finalText
    }

    private data class CouncilEvidence(
        val expenses: List<ExpenseEntity>,
        val goals: List<GoalEntity>,
        val decisions: List<DecisionEntity>,
        val activities: List<TimeActivityEntity>,
        val thoughts: List<ThoughtEntity>,
        val chapters: List<LifeChapterEntity>
    )

    private fun inr(amount: Double): String =
        "₹" + String.format(Locale("en", "IN"), "%.2f", amount)

    private fun plural(count: Int, singular: String, pluralForm: String = singular + "s"): String =
        "$count ${if (count == 1) singular else pluralForm}"

    private fun monthsSpanned(expenses: List<ExpenseEntity>): Double {
        val minTs = expenses.minOf { it.timestamp }
        val maxTs = expenses.maxOf { it.timestamp }
        val days = ((maxTs - minTs) / 86_400_000.0).coerceAtLeast(1.0)
        return (days / 30.44).coerceAtLeast(1.0)
    }

    private fun parseRupeeTotal(summary: String): Double? =
        RUPEE_TOTAL_REGEX.find(summary)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()

    private fun parseFoundExpenseCount(summary: String): Int? =
        FOUND_EXPENSES_REGEX.find(summary)?.groupValues?.get(1)?.toIntOrNull()
}
