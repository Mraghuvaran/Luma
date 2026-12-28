package com.example.service

import com.example.data.local.LumaDao
import com.example.data.model.ConnectedSourceEntity
import com.example.data.model.DailyPatternEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.GoalEntity
import com.example.data.model.LifeChapterEntity
import com.example.data.model.PatternInsightEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicLong

/**
 * End-to-End Test Suite for the Luma Agent Ecosystem and 5 Improvements:
 * 1. Multi-Step & Parallel Tool Execution Loop
 * 2. Unified AgentService & LumaAgentEngine integration
 * 3. Offline coverage for Goals, Life Chapters, Income, and Deletions
 * 4. Proactive Nudges & Decision Calibration Reminders
 * 5. Destructive Actions, Undo Stack, and Recovery
 */
class LumaAgentEcosystemTest {

    private lateinit var fakeDao: FakeLumaDao
    private lateinit var agentEngine: LumaAgentEngine

    @Before
    fun setUp() {
        fakeDao = FakeLumaDao()
        agentEngine = LumaAgentEngine(apiKeyProvider = { "" })
        AgentUndoRegistry.clear()
    }

    // =========================================================================
    // 1. OFFLINE COVERAGE TESTS (Goals, Chapters, Income, Activities, Thoughts)
    // =========================================================================

    @Test
    fun testOfflineAddAndQueryGoals() = runBlocking {
        // Test add goal
        val addTurn = agentEngine.processAgentTurn(
            userMessage = "Save for Emergency Fund $5000",
            dao = fakeDao
        )
        assertTrue(addTurn.actionsExecuted.any { it.toolName == "add_goal" })
        assertEquals(1, fakeDao.goalsList.size)
        assertEquals("Emergency Fund", fakeDao.goalsList.first().title)
        assertEquals(5000.0, fakeDao.goalsList.first().targetAmount, 0.01)

        // Test query goals
        val queryTurn = agentEngine.processAgentTurn(
            userMessage = "Show my goals",
            dao = fakeDao
        )
        assertTrue(queryTurn.actionsExecuted.any { it.toolName == "query_goals" })
        assertTrue(queryTurn.finalText.contains("Emergency Fund"))
    }

    @Test
    fun testOfflineAddAndQueryChapters() = runBlocking {
        // Test add chapter
        val addTurn = agentEngine.processAgentTurn(
            userMessage = "Start new chapter: Autonomous Life Systems",
            dao = fakeDao
        )
        assertTrue(addTurn.actionsExecuted.any { it.toolName == "add_chapter" })
        assertEquals(1, fakeDao.chaptersList.size)
        assertEquals("Autonomous Life Systems", fakeDao.chaptersList.first().title)

        // Test query chapters
        val queryTurn = agentEngine.processAgentTurn(
            userMessage = "Show life chapters",
            dao = fakeDao
        )
        assertTrue(queryTurn.actionsExecuted.any { it.toolName == "query_chapters" })
        assertTrue(queryTurn.finalText.contains("Autonomous Life Systems"))
    }

    @Test
    fun testOfflineIncomeLogging() = runBlocking {
        val turn = agentEngine.processAgentTurn(
            userMessage = "Received salary $4500",
            dao = fakeDao
        )
        assertTrue(turn.actionsExecuted.any { it.toolName == "add_expense" })
        assertEquals(1, fakeDao.expensesList.size)
        val record = fakeDao.expensesList.first()
        assertEquals(4500.0, record.amount, 0.01)
        assertTrue(record.isIncome)
        assertEquals("Income", record.category)
    }

    // =========================================================================
    // 2. DESTRUCTIVE ACTIONS & UNDO RECOVERY STACK TESTS
    // =========================================================================

    @Test
    fun testDeleteAndUndoExpenseRecovery() = runBlocking {
        // Seed expense
        val expId = fakeDao.insertExpense(
            ExpenseEntity(id = 10, amount = 85.0, category = "Learning", contextNote = "Books", timestamp = System.currentTimeMillis())
        )
        assertEquals(1, fakeDao.expensesList.size)

        // Delete expense via agent
        val deleteTurn = agentEngine.processAgentTurn(
            userMessage = "Delete expense #$expId",
            dao = fakeDao
        )
        assertTrue(deleteTurn.actionsExecuted.any { it.toolName == "delete_expense" })
        assertEquals(0, fakeDao.expensesList.size)
        assertTrue(AgentUndoRegistry.hasUndoableAction())

        // Undo deletion
        val undoTurn = agentEngine.processAgentTurn(
            userMessage = "Undo deletion",
            dao = fakeDao
        )
        assertTrue(undoTurn.actionsExecuted.any { it.toolName == "undo_last_action" })
        assertEquals(1, fakeDao.expensesList.size)
        assertEquals(85.0, fakeDao.expensesList.first().amount, 0.01)
        assertEquals("Learning", fakeDao.expensesList.first().category)
        assertFalse(AgentUndoRegistry.hasUndoableAction())
    }

    @Test
    fun testDeleteAndUndoThoughtRecovery() = runBlocking {
        val thtId = fakeDao.insertThought(
            ThoughtEntity(id = 20, content = "Key reflection on AI architectures", tags = "#ai", timestamp = System.currentTimeMillis())
        )
        assertEquals(1, fakeDao.thoughtsList.size)

        // Delete thought via agent
        val deleteTurn = agentEngine.processAgentTurn(
            userMessage = "Delete thought #$thtId",
            dao = fakeDao
        )
        assertTrue(deleteTurn.actionsExecuted.any { it.toolName == "delete_thought" })
        assertEquals(0, fakeDao.thoughtsList.size)

        // Undo
        val undoTurn = agentEngine.processAgentTurn(
            userMessage = "Undo that",
            dao = fakeDao
        )
        assertTrue(undoTurn.actionsExecuted.any { it.toolName == "undo_last_action" })
        assertEquals(1, fakeDao.thoughtsList.size)
        assertTrue(fakeDao.thoughtsList.first().content.contains("Key reflection on AI architectures"))
    }

    // =========================================================================
    // 3. UNIFIED AGENTSERVICE & INMEMORYRUNNER TEST
    // =========================================================================

    @Test
    fun testUnifiedAgentServiceRunner() = runBlocking {
        val runner = AgentService.createRunner(fakeDao, agentEngine)
        val events = mutableListOf<AgentEvent>()

        runner.runAsync(
            userId = "test-user",
            sessionId = "test-session",
            newMessage = Content(role = Role.USER, parts = listOf(Part(text = "Add thought: Building sovereign AI agents #autonomous"))),
            dao = fakeDao
        ).collect { event ->
            events.add(event)
        }

        assertEquals(1, events.size)
        val event = events.first()
        assertTrue(event.isComplete)
        assertTrue(event.toolExecutions.any { it.toolName == "add_thought" })
        assertEquals(1, fakeDao.thoughtsList.size)
        assertTrue(fakeDao.thoughtsList.first().content.contains("Building sovereign AI agents"))
    }

    // =========================================================================
    // 4. DECISION CALIBRATION & RESOLUTION TEST
    // =========================================================================

    @Test
    fun testDecisionLoggingAndResolution() = runBlocking {
        // Add decision
        val addTurn = agentEngine.processAgentTurn(
            userMessage = "Decided to adopt Jetpack Compose for entire UI with 90% conviction",
            dao = fakeDao
        )
        assertTrue(addTurn.actionsExecuted.any { it.toolName == "add_decision" })
        assertEquals(1, fakeDao.decisionsList.size)
        val dec = fakeDao.decisionsList.first()
        assertEquals(90, dec.confidencePercent)
        assertFalse(dec.isResolved)

        // Resolve decision
        val resolveTurn = agentEngine.processAgentTurn(
            userMessage = "Resolve decision #${dec.id} outcome: Completed smoothly with 40% less code",
            dao = fakeDao
        )
        assertTrue(resolveTurn.actionsExecuted.any { it.toolName == "resolve_decision" })
        val resolved = fakeDao.getDecisionById(dec.id)
        assertNotNull(resolved)
        assertTrue(resolved!!.isResolved)
        assertTrue(resolved.actualOutcome.contains("Completed smoothly with 40% less code"))
    }
}

/**
 * In-memory Mock DAO for Unit Testing
 */
class FakeLumaDao : LumaDao {
    val expensesList = mutableListOf<ExpenseEntity>()
    val activitiesList = mutableListOf<TimeActivityEntity>()
    val thoughtsList = mutableListOf<ThoughtEntity>()
    val goalsList = mutableListOf<GoalEntity>()
    val decisionsList = mutableListOf<DecisionEntity>()
    val chaptersList = mutableListOf<LifeChapterEntity>()
    val insightsList = mutableListOf<PatternInsightEntity>()
    val dailyPatternsList = mutableListOf<DailyPatternEntity>()
    val sourcesList = mutableListOf<ConnectedSourceEntity>()

    private val idCounter = AtomicLong(100)

    override fun getAllExpenses(): Flow<List<ExpenseEntity>> = flowOf(expensesList)
    override fun getRecentExpenses(limit: Int): Flow<List<ExpenseEntity>> = flowOf(expensesList.take(limit))
    override fun getExpensesSince(sinceTimestamp: Long): Flow<List<ExpenseEntity>> = flowOf(expensesList.filter { it.timestamp >= sinceTimestamp })
    override fun getExpensesByCategory(category: String): Flow<List<ExpenseEntity>> = flowOf(expensesList.filter { it.category.equals(category, ignoreCase = true) })
    override fun searchExpenses(query: String): Flow<List<ExpenseEntity>> = flowOf(expensesList.filter { it.contextNote.contains(query, ignoreCase = true) })
    override fun searchExpensesRaw(escapedQuery: String): Flow<List<ExpenseEntity>> = flowOf(expensesList.filter { it.contextNote.contains(escapedQuery, ignoreCase = true) })
    override suspend fun insertExpenseIfNew(expense: ExpenseEntity): Long {
        val duplicate = expense.externalId != null && expensesList.any { it.externalId == expense.externalId }
        return if (duplicate) -1L else insertExpense(expense)
    }
    override suspend fun existsExpenseByExternalId(externalId: String): Boolean = expensesList.any { it.externalId == externalId }
    override suspend fun updateExpense(expense: ExpenseEntity) {
        expensesList.removeIf { it.id == expense.id }
        expensesList.add(expense)
    }
    override suspend fun insertExpense(expense: ExpenseEntity): Long {
        val id = if (expense.id == 0L) idCounter.incrementAndGet() else expense.id
        val entity = expense.copy(id = id)
        expensesList.removeAll { it.id == id }
        expensesList.add(entity)
        return id
    }
    override suspend fun insertAllExpenses(expenses: List<ExpenseEntity>) { expensesList.addAll(expenses) }
    override suspend fun deleteExpense(expense: ExpenseEntity) { expensesList.removeIf { it.id == expense.id } }
    override suspend fun getExpenseById(id: Long): ExpenseEntity? = expensesList.find { it.id == id }
    override suspend fun deleteExpenseById(id: Long): Int {
        val removed = expensesList.removeIf { it.id == id }
        return if (removed) 1 else 0
    }

    override fun getAllActivities(): Flow<List<TimeActivityEntity>> = flowOf(activitiesList)
    override fun getRecentActivities(limit: Int): Flow<List<TimeActivityEntity>> = flowOf(activitiesList.take(limit))
    override fun getActivitiesSince(sinceTimestamp: Long): Flow<List<TimeActivityEntity>> = flowOf(activitiesList.filter { it.timestamp >= sinceTimestamp })
    override fun getActivitiesByType(type: String): Flow<List<TimeActivityEntity>> = flowOf(activitiesList.filter { it.activityType.equals(type, ignoreCase = true) })
    override fun getTotalActivityMinutes(): Flow<Int> = flowOf(activitiesList.sumOf { it.durationMinutes })
    override suspend fun insertActivity(activity: TimeActivityEntity): Long {
        val id = if (activity.id == 0L) idCounter.incrementAndGet() else activity.id
        activitiesList.add(activity.copy(id = id))
        return id
    }
    override suspend fun insertActivityIfNew(activity: TimeActivityEntity): Long {
        val duplicate = activity.externalId != null && activitiesList.any { it.externalId == activity.externalId }
        return if (duplicate) -1L else insertActivity(activity)
    }
    override suspend fun existsActivityByExternalId(externalId: String): Boolean = activitiesList.any { it.externalId == externalId }
    override suspend fun insertAllActivities(activities: List<TimeActivityEntity>) { activitiesList.addAll(activities) }
    override suspend fun updateActivity(activity: TimeActivityEntity) {
        activitiesList.removeIf { it.id == activity.id }
        activitiesList.add(activity)
    }
    override suspend fun getActivityById(id: Long): TimeActivityEntity? = activitiesList.find { it.id == id }
    override suspend fun deleteActivityById(id: Long): Int {
        val removed = activitiesList.removeIf { it.id == id }
        return if (removed) 1 else 0
    }

    override fun getAllThoughts(): Flow<List<ThoughtEntity>> = flowOf(thoughtsList)
    override fun getRecentThoughts(limit: Int): Flow<List<ThoughtEntity>> = flowOf(thoughtsList.take(limit))
    override fun getThoughtsSince(sinceTimestamp: Long): Flow<List<ThoughtEntity>> = flowOf(thoughtsList.filter { it.timestamp >= sinceTimestamp })
    override fun searchThoughts(query: String): Flow<List<ThoughtEntity>> = flowOf(thoughtsList.filter { it.content.contains(query, ignoreCase = true) })
    override fun searchThoughtsRaw(escapedQuery: String): Flow<List<ThoughtEntity>> = flowOf(thoughtsList.filter { it.content.contains(escapedQuery, ignoreCase = true) })
    override fun getThoughtsByType(type: String): Flow<List<ThoughtEntity>> = flowOf(thoughtsList.filter { it.thoughtType.equals(type, ignoreCase = true) })
    override suspend fun insertThought(thought: ThoughtEntity): Long {
        val id = if (thought.id == 0L) idCounter.incrementAndGet() else thought.id
        val entity = thought.copy(id = id)
        thoughtsList.removeAll { it.id == id }
        thoughtsList.add(entity)
        return id
    }
    override suspend fun insertAllThoughts(thoughts: List<ThoughtEntity>) { thoughtsList.addAll(thoughts) }
    override suspend fun deleteThought(thought: ThoughtEntity) { thoughtsList.removeIf { it.id == thought.id } }
    override suspend fun getThoughtById(id: Long): ThoughtEntity? = thoughtsList.find { it.id == id }
    override suspend fun deleteThoughtById(id: Long): Int {
        val removed = thoughtsList.removeIf { it.id == id }
        return if (removed) 1 else 0
    }
    override suspend fun updateThought(thought: ThoughtEntity) {
        thoughtsList.removeIf { it.id == thought.id }
        thoughtsList.add(thought)
    }

    override fun getAllGoals(): Flow<List<GoalEntity>> = flowOf(goalsList)
    override suspend fun insertGoal(goal: GoalEntity): Long {
        val id = if (goal.id == 0L) idCounter.incrementAndGet() else goal.id
        val entity = goal.copy(id = id)
        goalsList.removeAll { it.id == id }
        goalsList.add(entity)
        return id
    }
    override suspend fun insertAllGoals(goals: List<GoalEntity>) { goalsList.addAll(goals) }
    override suspend fun updateGoal(goal: GoalEntity) {
        goalsList.removeIf { it.id == goal.id }
        goalsList.add(goal)
    }
    override suspend fun getGoalById(id: Long): GoalEntity? = goalsList.find { it.id == id }
    override suspend fun deleteGoalById(id: Long): Int {
        val removed = goalsList.removeIf { it.id == id }
        return if (removed) 1 else 0
    }

    override fun getAllDecisions(): Flow<List<DecisionEntity>> = flowOf(decisionsList)
    override fun getDecisionsSince(sinceTimestamp: Long): Flow<List<DecisionEntity>> = flowOf(decisionsList.filter { it.timestamp >= sinceTimestamp })
    override suspend fun insertDecision(decision: DecisionEntity): Long {
        val id = if (decision.id == 0L) idCounter.incrementAndGet() else decision.id
        val entity = decision.copy(id = id)
        decisionsList.removeAll { it.id == id }
        decisionsList.add(entity)
        return id
    }
    override suspend fun insertAllDecisions(decisions: List<DecisionEntity>) { decisionsList.addAll(decisions) }
    override suspend fun updateDecision(decision: DecisionEntity) {
        decisionsList.removeIf { it.id == decision.id }
        decisionsList.add(decision)
    }
    override suspend fun getDecisionById(id: Long): DecisionEntity? = decisionsList.find { it.id == id }
    override suspend fun deleteDecisionById(id: Long): Int {
        val removed = decisionsList.removeIf { it.id == id }
        return if (removed) 1 else 0
    }

    override fun getVisibleInsights(): Flow<List<PatternInsightEntity>> = flowOf(insightsList)
    override fun getActiveInsightsFast(limit: Int): Flow<List<PatternInsightEntity>> = flowOf(insightsList.take(limit))
    override fun getAllInsights(): Flow<List<PatternInsightEntity>> = flowOf(insightsList)
    override suspend fun insertInsight(insight: PatternInsightEntity): Long {
        val id = idCounter.incrementAndGet()
        insightsList.add(insight.copy(id = id))
        return id
    }
    override suspend fun insertAllInsights(insights: List<PatternInsightEntity>) { insightsList.addAll(insights) }
    override suspend fun updateInsight(insight: PatternInsightEntity) {
        insightsList.removeIf { it.id == insight.id }
        insightsList.add(insight)
    }
    override suspend fun updateInsightStatus(id: Long, newStatus: String) {
        val found = insightsList.find { it.id == id }
        if (found != null) {
            insightsList.remove(found)
            insightsList.add(found.copy(status = newStatus))
        }
    }
    override suspend fun correctInsight(id: Long, correctionNote: String) {
        val found = insightsList.find { it.id == id }
        if (found != null) {
            insightsList.remove(found)
            insightsList.add(found.copy(status = "CORRECTED", userCorrectionNote = correctionNote))
        }
    }

    override fun getLatestDailyPattern(): Flow<DailyPatternEntity?> = flowOf(dailyPatternsList.lastOrNull())
    override fun getRecentDailyPatterns(limit: Int): Flow<List<DailyPatternEntity>> = flowOf(dailyPatternsList.takeLast(limit))
    override suspend fun getDailyPatternByDate(dateKey: String): DailyPatternEntity? = dailyPatternsList.find { it.dateKey == dateKey }
    override suspend fun insertDailyPattern(pattern: DailyPatternEntity): Long {
        dailyPatternsList.add(pattern)
        return idCounter.incrementAndGet()
    }
    override suspend fun insertAllDailyPatterns(patterns: List<DailyPatternEntity>) { dailyPatternsList.addAll(patterns) }

    override fun getAllSources(): Flow<List<ConnectedSourceEntity>> = flowOf(sourcesList)
    override suspend fun insertAllSources(sources: List<ConnectedSourceEntity>) { sourcesList.addAll(sources) }
    override suspend fun clearAllSources() { sourcesList.clear() }
    override suspend fun updateSource(source: ConnectedSourceEntity) {
        sourcesList.removeIf { it.sourceId == source.sourceId }
        sourcesList.add(source)
    }

    override fun getAllChapters(): Flow<List<LifeChapterEntity>> = flowOf(chaptersList)
    override suspend fun getChapterById(id: Long): LifeChapterEntity? = chaptersList.find { it.id == id }
    override suspend fun deleteChapterById(id: Long): Int {
        val removed = chaptersList.removeIf { it.id == id }
        return if (removed) 1 else 0
    }
    override suspend fun updateChapter(chapter: LifeChapterEntity) {
        chaptersList.removeIf { it.id == chapter.id }
        chaptersList.add(chapter)
    }
    override suspend fun insertChapter(chapter: LifeChapterEntity): Long {
        val id = if (chapter.id == 0L) idCounter.incrementAndGet() else chapter.id
        val entity = chapter.copy(id = id)
        chaptersList.removeAll { it.id == id }
        chaptersList.add(entity)
        return id
    }
    override suspend fun insertAllChapters(chapters: List<LifeChapterEntity>) { chaptersList.addAll(chapters) }

    override suspend fun clearAllExpenses() { expensesList.clear() }
    override suspend fun clearAllActivities() { activitiesList.clear() }
    override suspend fun clearAllThoughts() { thoughtsList.clear() }
    override suspend fun clearAllGoals() { goalsList.clear() }
    override suspend fun clearAllDecisions() { decisionsList.clear() }
    override suspend fun clearAllInsights() { insightsList.clear() }
    override suspend fun clearAllDailyPatterns() { dailyPatternsList.clear() }
    override suspend fun clearAllChapters() { chaptersList.clear() }

    override suspend fun deleteExpensesByExternalIdPrefix(prefix: String): Int {
        val before = expensesList.size
        expensesList.removeIf { it.externalId?.startsWith(prefix) == true }
        return before - expensesList.size
    }

    override suspend fun deleteTimeActivitiesByExternalIdPrefix(prefix: String): Int {
        val before = activitiesList.size
        activitiesList.removeIf { it.externalId?.startsWith(prefix) == true }
        return before - activitiesList.size
    }
}
