package com.example.service

import com.example.data.model.ExpenseEntity
import com.example.data.model.ThoughtEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Safety-focused coverage for the AI/agent layer review findings:
 * undo stack depth with original ids, honest offline refusals (no invented amounts or ids),
 * destructive-action confirmation, declaration/executor parity, and honest transcription
 * failure (no fabricated speech).
 *
 * Every scenario runs with a blank API key so the deterministic offline path is exercised
 * and no network call is attempted.
 */
class LumaAgentSafetyTest {

    private lateinit var fakeDao: FakeLumaDao
    private lateinit var engine: LumaAgentEngine

    private val now: Long get() = System.currentTimeMillis()

    @Before
    fun setUp() {
        fakeDao = FakeLumaDao()
        engine = LumaAgentEngine(apiKeyProvider = { "" })
        AgentUndoRegistry.clear()
    }

    // =========================================================================
    // (a) Undo stack: depth, LIFO order, original ids
    // =========================================================================

    @Test
    fun undoStackRestoresSecondDeleteFirstAndKeepsOriginalIds() = runBlocking {
        val idA = fakeDao.insertExpense(
            ExpenseEntity(amount = 10.0, category = "Food", contextNote = "First", timestamp = now)
        )
        val idB = fakeDao.insertExpense(
            ExpenseEntity(amount = 20.0, category = "Transport", contextNote = "Second", timestamp = now)
        )

        assertTrue(engine.executeLocalTool("delete_expense", JSONObject().put("id", idA), fakeDao).success)
        assertTrue(engine.executeLocalTool("delete_expense", JSONObject().put("id", idB), fakeDao).success)
        assertEquals(0, fakeDao.expensesList.size)
        assertTrue(AgentUndoRegistry.hasUndoableAction())

        // First undo restores the SECOND-deleted row, with its original id.
        val undo1 = engine.executeLocalTool("undo_last_action", JSONObject(), fakeDao)
        assertTrue(undo1.success)
        assertEquals(1, fakeDao.expensesList.size)
        val restoredB = fakeDao.getExpenseById(idB)
        assertNotNull("second delete must come back with its original id", restoredB)
        assertEquals(20.0, restoredB!!.amount, 0.01)

        // Next undo restores the FIRST-deleted row, also with its original id.
        val undo2 = engine.executeLocalTool("undo_last_action", JSONObject(), fakeDao)
        assertTrue(undo2.success)
        val restoredA = fakeDao.getExpenseById(idA)
        assertNotNull("first delete must come back with its original id", restoredA)
        assertEquals(10.0, restoredA!!.amount, 0.01)
        assertEquals(2, fakeDao.expensesList.size)

        // A further undo is honestly empty.
        val undo3 = engine.executeLocalTool("undo_last_action", JSONObject(), fakeDao)
        assertFalse(undo3.success)
        assertTrue(undo3.summaryText.contains("No deleted items"))
        assertFalse(AgentUndoRegistry.hasUndoableAction())

        // Three deletes in a row: the third undo gets the first, in order.
        val idC = fakeDao.insertExpense(
            ExpenseEntity(amount = 30.0, category = "Learning", contextNote = "Third", timestamp = now)
        )
        val idD = fakeDao.insertExpense(
            ExpenseEntity(amount = 40.0, category = "Health", contextNote = "Fourth", timestamp = now)
        )
        val idE = fakeDao.insertExpense(
            ExpenseEntity(amount = 50.0, category = "SaaS", contextNote = "Fifth", timestamp = now)
        )
        assertTrue(engine.executeLocalTool("delete_expense", JSONObject().put("id", idC), fakeDao).success)
        assertTrue(engine.executeLocalTool("delete_expense", JSONObject().put("id", idD), fakeDao).success)
        assertTrue(engine.executeLocalTool("delete_expense", JSONObject().put("id", idE), fakeDao).success)
        assertEquals(2, fakeDao.expensesList.size) // A and B remain

        val stackUndo1 = engine.executeLocalTool("undo_last_action", JSONObject(), fakeDao)
        assertTrue(stackUndo1.success)
        assertEquals(idE, fakeDao.expensesList.first { it.contextNote == "Fifth" }.id)

        val stackUndo2 = engine.executeLocalTool("undo_last_action", JSONObject(), fakeDao)
        assertTrue(stackUndo2.success)
        assertNotNull(fakeDao.getExpenseById(idD))

        val stackUndo3 = engine.executeLocalTool("undo_last_action", JSONObject(), fakeDao)
        assertTrue(stackUndo3.success)
        assertNotNull("third undo must get the first deletion back", fakeDao.getExpenseById(idC))
        assertEquals(30.0, fakeDao.getExpenseById(idC)!!.amount, 0.01)
    }

    // =========================================================================
    // (b) Offline add_expense refuses without an amount; accepts ₹ amounts
    // =========================================================================

    @Test
    fun offlineAddExpenseRefusesWithoutAmountAndAcceptsRupeeAmount() = runBlocking {
        val refusalTurn = engine.processAgentTurn(userMessage = "spent on groceries", dao = fakeDao)

        assertTrue(refusalTurn.actionsExecuted.any { it.toolName == "add_expense" && !it.success })
        assertTrue(refusalTurn.finalText.contains("amount"))
        assertEquals("no row may be written without an amount", 0, fakeDao.expensesList.size)

        val okTurn = engine.processAgentTurn(userMessage = "spent ₹250 on groceries", dao = fakeDao)

        assertTrue(okTurn.actionsExecuted.any { it.toolName == "add_expense" && it.success })
        assertEquals(1, fakeDao.expensesList.size)
        assertEquals(250.0, fakeDao.expensesList.first().amount, 0.01)
        assertEquals("Food", fakeDao.expensesList.first().category)
    }

    // =========================================================================
    // (c) Offline delete requires an explicit id
    // =========================================================================

    @Test
    fun offlineDeleteRefusesWithoutExplicitId() = runBlocking {
        val id = fakeDao.insertExpense(
            ExpenseEntity(amount = 300.0, category = "Food", contextNote = "Two coffees", timestamp = now)
        )

        val turn = engine.processAgentTurn(
            userMessage = "delete expense for the 2 coffees",
            dao = fakeDao
        )

        val action = turn.actionsExecuted.first { it.toolName == "delete_expense" }
        assertFalse("a bare number must never be treated as an id", action.success)
        assertEquals("the row must survive the refused delete", 1, fakeDao.expensesList.size)
        assertNotNull(fakeDao.getExpenseById(id))
        assertTrue(turn.finalText.contains("Which one?"))
        assertTrue(turn.finalText.contains("delete expense #12"))

        // The explicit form still works.
        val okTurn = engine.processAgentTurn(userMessage = "delete expense #$id", dao = fakeDao)
        assertTrue(okTurn.actionsExecuted.any { it.toolName == "delete_expense" && it.success })
        assertEquals(0, fakeDao.expensesList.size)
    }

    // =========================================================================
    // (d) clear_all_data requires "confirm wipe"
    // =========================================================================

    @Test
    fun clearAllDataRequiresConfirmWipePhrase() = runBlocking {
        fakeDao.insertExpense(ExpenseEntity(amount = 99.0, category = "Food", contextNote = "Keep me", timestamp = now))
        fakeDao.insertThought(ThoughtEntity(content = "Keep this reflection", tags = "#keep", timestamp = now))

        val first = engine.processAgentTurn(userMessage = "clear all data", dao = fakeDao)

        assertTrue(first.actionsExecuted.any { it.toolName == "clear_all_data" && !it.success })
        assertTrue(first.finalText.contains("Tell me again exactly: \"confirm wipe\""))
        assertEquals(1, fakeDao.expensesList.size)
        assertEquals(1, fakeDao.thoughtsList.size)

        val second = engine.processAgentTurn(userMessage = "confirm wipe", dao = fakeDao)

        assertTrue(second.actionsExecuted.any { it.toolName == "clear_all_data" && it.success })
        assertEquals(0, fakeDao.expensesList.size)
        assertEquals(0, fakeDao.thoughtsList.size)
    }

    // =========================================================================
    // (e) Declaration / executor parity
    // =========================================================================

    /** Minimal honest args per tool so the executor branch is actually entered. */
    private fun argsFor(tool: String): JSONObject = when (tool) {
        "add_expense" -> JSONObject().put("amount", 1.0).put("category", "Test")
        "add_thought" -> JSONObject().put("content", "parity probe")
        "add_decision" -> JSONObject().put("decisionText", "parity probe").put("confidencePercent", 50)
        "add_activity" -> JSONObject().put("activityName", "parity probe").put("durationMinutes", 5)
        "add_goal" -> JSONObject().put("title", "parity probe").put("targetAmount", 10.0)
        "add_chapter" -> JSONObject().put("title", "parity probe")
        "clear_all_data" -> JSONObject().put("confirmation", "not the phrase")
        // delete/update/resolve without an id: the executor must refuse honestly, not fall through.
        else -> JSONObject()
    }

    @Test
    fun toolDeclarationsMatchExecutorBranches() = runBlocking {
        val expected = setOf(
            "query_expenses", "add_expense", "delete_expense", "update_expense",
            "query_thoughts", "add_thought", "delete_thought", "update_thought",
            "query_decisions", "add_decision", "resolve_decision", "delete_decision",
            "query_activities", "add_activity", "delete_activity", "update_activity",
            "query_goals", "add_goal", "delete_goal", "update_goal",
            "query_chapters", "add_chapter", "delete_chapter", "update_chapter",
            "get_personal_os_overview", "undo_last_action", "clear_all_data"
        )

        val declared = engine.declaredToolNames().toSet()
        assertEquals("declaration set drifted from the reviewed tool surface", expected, declared)

        // Every declared tool must have a real executor branch: call it on a throwaway DAO and
        // confirm the tool name round-trips without hitting the "Unknown tool" fall-through.
        for (name in expected.sorted()) {
            val result = engine.executeLocalTool(name, argsFor(name), fakeDao)
            assertEquals(name, result.toolName)
            assertFalse(
                "executor has no branch for declared tool $name",
                result.summaryText.startsWith("Unknown tool")
            )
        }

        // Every mutating executor branch must be declared too (the model has to be able to call it).
        val mutating = setOf(
            "add_expense", "update_expense", "delete_expense",
            "add_thought", "update_thought", "delete_thought",
            "add_decision", "resolve_decision", "delete_decision",
            "add_activity", "update_activity", "delete_activity",
            "add_goal", "update_goal", "delete_goal",
            "add_chapter", "update_chapter", "delete_chapter",
            "undo_last_action", "clear_all_data"
        )
        val missing = mutating.filterNot { it in declared }
        assertTrue("mutating branches without a declaration: $missing", missing.isEmpty())

        // Parameters the executor reads must be declared; unread parameters must not be.
        val addExpenseParams = engine.declaredParameterNames("add_expense")
        assertTrue("amount" in addExpenseParams)
        assertTrue("category" in addExpenseParams)
        assertFalse("notes" in engine.declaredParameterNames("add_activity"))
        val decisionParams = engine.declaredParameterNames("add_decision")
        assertTrue("whatIKnow" in decisionParams)
        assertTrue("whatIDontKnow" in decisionParams)
    }

    // =========================================================================
    // (f) Transcription / live voice fail honestly with no API key
    // =========================================================================

    @Test
    fun transcriptionFailsHonestlyWithoutApiKey() = runBlocking {
        val service = GeminiService(apiKey = "")

        val result = service.transcribeAudio("dummy audio".toByteArray(), "audio/mp4")

        assertFalse("an unconfigured key must never look like success", result.isSuccess)
        assertTrue("no fabricated transcription text", result.text.isBlank())
        assertNotNull(result.errorMessage)

        val live = service.sendLiveVoiceTurn("hello there")

        assertFalse(live.isSuccess)
        assertFalse("an offline reply must not claim the live model", live.isLiveApiUsed)
        assertTrue("the offline reply itself must be non-blank", live.responseText.isNotBlank())
    }

    // =========================================================================
    // Depth guard: nested turns are read-only
    // =========================================================================

    @Test
    fun nestedDepthTurnsRejectMutatingToolsButAllowQueries() = runBlocking {
        val id = fakeDao.insertExpense(
            ExpenseEntity(amount = 75.0, category = "Food", contextNote = "Protected", timestamp = now)
        )

        val rejected = engine.executeLocalTool(
            "delete_expense",
            JSONObject().put("id", id),
            fakeDao,
            depth = 1
        )
        assertFalse(rejected.success)
        assertTrue(rejected.summaryText.contains("read-only"))
        assertNotNull("the row must survive a nested delete attempt", fakeDao.getExpenseById(id))

        val query = engine.executeLocalTool("query_expenses", JSONObject(), fakeDao, depth = 1)
        assertTrue(query.success)
    }
}
