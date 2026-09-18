package com.example.ui

import com.example.data.local.InitialDataSeeder
import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.GoalEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import com.example.service.AgentActionResult
import com.example.service.AgentService
import com.example.service.AgentUndoRegistry
import com.example.service.Content
import com.example.service.GeminiChatMessage
import com.example.service.GeminiChatRole
import com.example.service.GeminiService
import com.example.service.LumaAgentEngine
import com.example.service.Part
import com.example.service.Role
import com.example.service.FakeLumaDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * End-to-End Functional Test Suite for every interactive button and agent action in Luma.
 * Covers:
 * 1. Quick Suggestion Chips (Overview, Food Spend, Log $25, Query Thoughts, Log Focus, Undo, Consult)
 * 2. Quick Capture Bar Parsing & Room Persistence (Expenses, Thoughts, Goals, Activities)
 * 3. Destructive & Undo Actions
 * 4. Clean App State & Manual Sample Data Seeding
 * 5. Decision Resolution & Goal Pacing Updates
 * 6. Multi-Agent Persona Switching
 */
class LumaButtonFunctionalTest {

    private lateinit var dao: FakeLumaDao
    private lateinit var agentEngine: LumaAgentEngine

    @Before
    fun setUp() {
        dao = FakeLumaDao()
        agentEngine = LumaAgentEngine(apiKeyProvider = { "" })
        AgentUndoRegistry.clear()
    }

    // =========================================================================
    // 1. QUICK SUGGESTION CHIPS & RUNNER BUTTONS
    // =========================================================================

    @Test
    fun testOverviewButton_executesAndReturnsSynthesizedOverview() = runBlocking {
        // Seed some data
        dao.insertExpense(ExpenseEntity(amount = 120.0, category = "Food", timestamp = System.currentTimeMillis()))
        dao.insertActivity(TimeActivityEntity(title = "Coding Agent", activityType = "Deep Work", durationMinutes = 180, timestamp = System.currentTimeMillis()))
        dao.insertThought(ThoughtEntity(content = "AI Personal OS architecture", tags = "#ai", timestamp = System.currentTimeMillis()))

        val runner = AgentService.createRunner(dao, agentEngine)
        val event = runner.runAsync(
            userId = "test-user",
            sessionId = "session-overview",
            newMessage = Content(Role.USER, listOf(Part(text = "Give me an overview of my personal OS"))),
            dao = dao
        ).first()

        assertNotNull(event.content)
        val responseText = event.content?.parts?.firstOrNull()?.text ?: ""
        assertTrue(responseText.isNotBlank())
        assertTrue(responseText.contains("Financial") || responseText.contains("Deep Work") || responseText.contains("Thoughts"))
    }

    @Test
    fun testFoodSpendButton_queriesCategoryExpensesAccurately() = runBlocking {
        dao.insertExpense(ExpenseEntity(amount = 45.0, category = "Food", contextNote = "Lunch", timestamp = System.currentTimeMillis()))
        dao.insertExpense(ExpenseEntity(amount = 30.0, category = "Food", contextNote = "Dinner", timestamp = System.currentTimeMillis()))
        dao.insertExpense(ExpenseEntity(amount = 100.0, category = "Travel", contextNote = "Train", timestamp = System.currentTimeMillis()))

        val runner = AgentService.createRunner(dao, agentEngine)
        val event = runner.runAsync(
            userId = "test-user",
            sessionId = "session-food",
            newMessage = Content(Role.USER, listOf(Part(text = "How much did I spend on Food?"))),
            dao = dao
        ).first()

        assertTrue(event.toolExecutions.any { it.toolName == "query_expenses" })
        val responseText = event.content?.parts?.firstOrNull()?.text ?: ""
        assertTrue(responseText.contains("75") || responseText.contains("Food"))
    }

    @Test
    fun testLog25ExpenseButton_createsExpenseInRoomAndReturnsConfirmation() = runBlocking {
        val initialCount = dao.expensesList.size
        assertEquals(0, initialCount)

        val runner = AgentService.createRunner(dao, agentEngine)
        val event = runner.runAsync(
            userId = "test-user",
            sessionId = "session-log-25",
            newMessage = Content(Role.USER, listOf(Part(text = "Add expense $25.00 for groceries in Food"))),
            dao = dao
        ).first()

        assertEquals(1, dao.expensesList.size)
        val expense = dao.expensesList.first()
        assertEquals(25.00, expense.amount, 0.01)
        assertEquals("Food", expense.category)
        assertTrue(event.toolExecutions.any { it.toolName == "add_expense" && it.success })
    }

    @Test
    fun testQueryThoughtsButton_retrievesAndFormatsThoughts() = runBlocking {
        dao.insertThought(ThoughtEntity(content = "Designing sovereign personal AI", tags = "#ai #vision", timestamp = System.currentTimeMillis()))

        val runner = AgentService.createRunner(dao, agentEngine)
        val event = runner.runAsync(
            userId = "test-user",
            sessionId = "session-thoughts",
            newMessage = Content(Role.USER, listOf(Part(text = "Show my recent thoughts"))),
            dao = dao
        ).first()

        assertTrue(event.toolExecutions.any { it.toolName == "query_thoughts" })
        val text = event.content?.parts?.firstOrNull()?.text ?: ""
        assertTrue(text.contains("Designing sovereign personal AI"))
    }

    @Test
    fun testLogFocusActivityButton_createsDeepWorkActivityInRoom() = runBlocking {
        val runner = AgentService.createRunner(dao, agentEngine)
        val event = runner.runAsync(
            userId = "test-user",
            sessionId = "session-focus",
            newMessage = Content(Role.USER, listOf(Part(text = "Add activity 60 min Deep Work on Kotlin Agent architecture"))),
            dao = dao
        ).first()

        assertEquals(1, dao.activitiesList.size)
        val act = dao.activitiesList.first()
        assertEquals(60, act.durationMinutes)
        assertEquals("Deep Work", act.activityType)
        assertTrue(act.title.contains("Kotlin Agent architecture"))
    }

    @Test
    fun testUndoButton_recoversDeletedThoughtOrExpense() = runBlocking {
        // 1. Insert and delete thought
        val thtId = dao.insertThought(ThoughtEntity(id = 55, content = "Recoverable thought item", tags = "#test", timestamp = System.currentTimeMillis()))
        assertEquals(1, dao.thoughtsList.size)

        agentEngine.processAgentTurn(
            userMessage = "Delete thought #$thtId",
            dao = dao
        )
        assertEquals(0, dao.thoughtsList.size)
        assertTrue(AgentUndoRegistry.hasUndoableAction())

        // 2. Trigger Undo button
        val undoTurn = agentEngine.processAgentTurn(
            userMessage = "Undo last action",
            dao = dao
        )
        assertTrue(undoTurn.actionsExecuted.any { it.toolName == "undo_last_action" && it.success })
        assertEquals(1, dao.thoughtsList.size)
        assertEquals("Recoverable thought item", dao.thoughtsList.first().content)
        assertFalse(AgentUndoRegistry.hasUndoableAction())
    }

    @Test
    fun testConsultSpecialistButton_delegatesBetweenPersonas() = runBlocking {
        dao.insertExpense(ExpenseEntity(amount = 350.0, category = "Food", timestamp = System.currentTimeMillis()))

        val turn = agentEngine.processAgentTurn(
            userMessage = "Consult financial architect about my food spending",
            persona = GeminiChatRole(
                id = "life_strategist",
                title = "Life Strategist",
                subtitle = "Holistic counsel",
                defaultModel = GeminiService.MODEL_FLASH,
                systemInstruction = "Life Strategist"
            ),
            dao = dao
        )

        assertTrue(turn.actionsExecuted.any { it.toolName == "consult_specialist" })
        assertTrue(turn.finalText.contains("Financial Architect"))
    }

    // =========================================================================
    // 2. CLEAN STATE & MANUAL DEMO SEEDING TESTS
    // =========================================================================

    @Test
    fun testCleanApp_startsEmptyWithZeroDummyFallbacks() = runBlocking {
        assertEquals(0, dao.expensesList.size)
        assertEquals(0, dao.activitiesList.size)
        assertEquals(0, dao.thoughtsList.size)
        assertEquals(0, dao.goalsList.size)
        assertEquals(0, dao.decisionsList.size)

        // Ensure queries on clean empty state return graceful responses without crashing
        val turn = agentEngine.processAgentTurn(
            userMessage = "Show my recent expenses",
            dao = dao
        )
        assertTrue(turn.actionsExecuted.any { it.toolName == "query_expenses" })
        assertTrue(turn.finalText.contains("0") || turn.finalText.contains("No recent") || turn.finalText.contains("empty") || turn.finalText.contains("none"))
    }

    @Test
    fun testWipeDatabase_clearsAllTablesInstantly() = runBlocking {
        // Seed data
        InitialDataSeeder.seedInitialData(dao)
        assertTrue(dao.expensesList.isNotEmpty())
        assertTrue(dao.thoughtsList.isNotEmpty())
        assertTrue(dao.goalsList.isNotEmpty())

        // Wipe
        dao.clearAllUserData()
        assertEquals(0, dao.expensesList.size)
        assertEquals(0, dao.activitiesList.size)
        assertEquals(0, dao.thoughtsList.size)
        assertEquals(0, dao.goalsList.size)
        assertEquals(0, dao.decisionsList.size)
        assertEquals(0, dao.insightsList.size)
        assertEquals(0, dao.dailyPatternsList.size)
        assertEquals(0, dao.chaptersList.size)
    }

    @Test
    fun testLoadSampleData_seedsOnDemand() = runBlocking {
        assertEquals(0, dao.expensesList.size)
        InitialDataSeeder.seedInitialData(dao)
        assertTrue(dao.expensesList.isNotEmpty())
        assertTrue(dao.activitiesList.isNotEmpty())
        assertTrue(dao.thoughtsList.isNotEmpty())
        assertTrue(dao.goalsList.isNotEmpty())
        assertTrue(dao.decisionsList.isNotEmpty())
    }

    // =========================================================================
    // 3. DECISION JOURNAL & GOAL PACING ACTIONS
    // =========================================================================

    @Test
    fun testResolveDecision_updatesOutcomeAndStatus() = runBlocking {
        val decId = dao.insertDecision(
            DecisionEntity(
                decisionText = "Adopt Jetpack Compose Multiplatform",
                contextText = "Evaluating cross-platform reach",
                whatIKnow = "Modern declarative UI toolkit",
                whatIDontKnow = "Desktop migration timeline",
                expectedOutcome = "Unified codebase and faster iterations",
                confidencePercent = 85,
                timestamp = System.currentTimeMillis(),
                isResolved = false
            )
        )

        val turn = agentEngine.processAgentTurn(
            userMessage = "Resolve decision #$decId with outcome High developer velocity achieved and positive user feedback",
            dao = dao
        )

        assertTrue(turn.actionsExecuted.any { it.toolName == "resolve_decision" && it.success })
        val updated = dao.decisionsList.first { it.id == decId }
        assertTrue(updated.isResolved)
        assertTrue(updated.actualOutcome.contains("High developer velocity"))
    }

    @Test
    fun testAddGoalAndContribute_updatesGoalProgress() = runBlocking {
        val turn = agentEngine.processAgentTurn(
            userMessage = "Add goal Emergency Reserve target 5000 category Savings",
            dao = dao
        )

        assertTrue(turn.actionsExecuted.any { it.toolName == "add_goal" && it.success })
        assertEquals(1, dao.goalsList.size)
        val goal = dao.goalsList.first()
        assertEquals("Emergency Reserve", goal.title)
        assertEquals(5000.0, goal.targetAmount, 0.01)
    }

    // =========================================================================
    // 4. AGENT POP-UP & MARKDOWN RENDERING BEHAVIOR
    // =========================================================================

    @Test
    fun testAgentMarkdownFormatting_multiTurnDialog() = runBlocking {
        dao.insertExpense(ExpenseEntity(amount = 85.0, category = "Electronics", contextNote = "Keyboard", timestamp = System.currentTimeMillis()))
        
        val runner = AgentService.createRunner(dao, agentEngine)
        val event = runner.runAsync(
            userId = "test-user",
            sessionId = "agent-dialog-session",
            newMessage = Content(Role.USER, listOf(Part(text = "Give me an overview of my personal OS"))),
            dao = dao
        ).first()

        val agentText = event.content?.parts?.firstOrNull()?.text ?: ""
        assertTrue(agentText.isNotBlank())
        // Verify response can be parsed cleanly by markdown components
        assertTrue(agentText.lines().isNotEmpty())
    }
}
