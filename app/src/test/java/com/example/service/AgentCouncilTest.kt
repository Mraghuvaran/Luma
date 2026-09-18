package com.example.service

import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.LifeChapterEntity
import com.example.data.model.TimeActivityEntity
// FakeLumaDao lives in LumaAgentEcosystemTest.kt (same package) and is reused, never duplicated.
import com.example.service.FakeLumaDao
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Phase 2 multi-agent council tests (TODO item 5 / AGENT.md §3.1).
 *
 * Every scenario runs with a blank API key, so it exercises the deterministic offline path
 * that must compose sections only from real query-tool results and Room DAO data.
 */
class AgentCouncilTest {

    private lateinit var fakeDao: FakeLumaDao
    private lateinit var agentEngine: LumaAgentEngine

    private val now: Long get() = System.currentTimeMillis()

    @Before
    fun setUp() {
        fakeDao = FakeLumaDao()
        agentEngine = LumaAgentEngine(apiKeyProvider = { "" })
        AgentUndoRegistry.clear()
    }

    // =========================================================================
    // Routing
    // =========================================================================

    @Test
    fun routeCouncilPicksDomainsByIntentAndBroadReviewConvenesAllFour() {
        assertEquals(
            listOf("chronos_engine", "life_biographer"),
            routeCouncil("help me protect focus time").map { it.id }
        )
        assertTrue(routeCouncil("how is my money looking").any { it.id == "wealth_architect" })
        assertTrue(routeCouncil("review my past decisions").any { it.id == "cognitive_philosopher" })
        assertTrue(routeCouncil("what does my life chapter say").any { it.id == "life_biographer" })
        assertEquals(4, routeCouncil("full council review").size)
    }

    // =========================================================================
    // Council flow
    // =========================================================================

    @Test
    fun councilConvenesAtLeastTwoSpecialistsAndSynthesisNamesEachSpeaker() = runBlocking {
        fakeDao.insertExpense(ExpenseEntity(amount = 100.0, category = "Food", timestamp = now))
        fakeDao.insertActivity(
            TimeActivityEntity(title = "Deep Work", activityType = "Deep Work", durationMinutes = 120, timestamp = now)
        )

        val council = agentEngine.conveneCouncil("weekly review", fakeDao, GeminiService.MODEL_FLASH)

        assertTrue(council.sections.size >= 2)
        assertEquals(4, council.sections.size)
        for (section in council.sections) {
            assertTrue(council.synthesis.contains(section.specialistTitle))
        }
        assertEquals(council.sections.map { it.specialistId }, council.specialistsEngaged)
        assertTrue(council.synthesis.contains("Next step:"))
        assertTrue(council.synthesis.endsWith(council.nextStep))
        assertTrue(council.toolsRun.contains("query_expenses"))
        assertTrue(council.toolsRun.contains("query_activities"))
        assertTrue(council.toolsRun.contains("query_decisions"))
        assertTrue(council.toolsRun.contains("query_chapters"))
    }

    @Test
    fun wealthSectionMatchesSeededLedgerTotals() = runBlocking {
        fakeDao.insertExpense(ExpenseEntity(amount = 100.0, category = "Food", contextNote = "Lunch", timestamp = now))
        fakeDao.insertExpense(ExpenseEntity(amount = 400.0, category = "Shopping", contextNote = "Headphones", timestamp = now))

        val council = agentEngine.conveneCouncil("How is my money looking?", fakeDao, GeminiService.MODEL_FLASH)
        val wealth = council.sections.firstOrNull { it.specialistId == "wealth_architect" }
        assertNotNull(wealth)
        assertTrue(wealth!!.text.contains("₹500.00"))
        assertTrue(wealth.text.contains("2 outflows"))
        // income is genuinely absent from the seeded ledger, so runway must say so rather than guess
        assertTrue(wealth.text.contains("income is not recorded"))
        // a single-domain query still guarantees a second voice for synthesis
        assertTrue(council.sections.size >= 2)
        assertTrue(council.toolsRun.contains("query_expenses"))
    }

    @Test
    fun chronosSectionMatchesSeededFocusAndMeetingLoad() = runBlocking {
        fakeDao.insertActivity(
            TimeActivityEntity(title = "Deep Work", activityType = "Deep Work", durationMinutes = 120, timestamp = now)
        )
        fakeDao.insertActivity(
            TimeActivityEntity(title = "Standup", activityType = "Meeting", durationMinutes = 60, timestamp = now)
        )

        val council = agentEngine.conveneCouncil("Help me with my focus time", fakeDao, GeminiService.MODEL_FLASH)
        val chronos = council.sections.firstOrNull { it.specialistId == "chronos_engine" }
        assertNotNull(chronos)
        assertTrue(chronos!!.text.contains("Deep Work 120 min"))
        assertTrue(chronos.text.contains("Meetings 60 min"))
        // focus leads meetings here, so the concrete suggestion is to protect the lead
        assertTrue(chronos.text.contains("one more 90-minute block"))
        assertTrue(council.toolsRun.contains("query_activities"))
    }

    @Test
    fun philosopherSectionScoresSeededDecisions() = runBlocking {
        fakeDao.insertDecision(
            DecisionEntity(
                decisionText = "Adopt Compose",
                contextText = "",
                whatIKnow = "",
                whatIDontKnow = "",
                expectedOutcome = "",
                confidencePercent = 90,
                isResolved = true,
                actualOutcome = "Completed smoothly"
            )
        )
        fakeDao.insertDecision(
            DecisionEntity(
                decisionText = "Hire now",
                contextText = "",
                whatIKnow = "",
                whatIDontKnow = "",
                expectedOutcome = "",
                confidencePercent = 70,
                isResolved = false
            )
        )

        val council = agentEngine.conveneCouncil("review my past decisions", fakeDao, GeminiService.MODEL_FLASH)
        val philosopher = council.sections.first { it.specialistId == "cognitive_philosopher" }
        assertTrue(philosopher.text.contains("2 decisions"))
        assertTrue(philosopher.text.contains("80% average conviction"))
        assertTrue(philosopher.text.contains("1 open decision"))
        assertTrue(philosopher.text.contains("1 closed decision"))
        assertTrue(council.toolsRun.contains("query_decisions"))
    }

    @Test
    fun councilNotesTensionBetweenWealthAndBiographer() = runBlocking {
        fakeDao.insertExpense(ExpenseEntity(amount = 800.0, category = "Shopping", contextNote = "Studio gear", timestamp = now))
        fakeDao.insertChapter(LifeChapterEntity(title = "The Build", description = "Making things", startDate = now))

        val council = agentEngine.conveneCouncil("full council review", fakeDao, GeminiService.MODEL_FLASH)

        assertNotNull(council.tensionNote)
        assertTrue(council.tensionNote!!.contains("Wealth"))
        assertTrue(council.synthesis.contains("Tension:"))
    }

    // =========================================================================
    // Empty ledger honesty
    // =========================================================================

    @Test
    fun emptyCouncilSaysDomainsAreEmptyInsteadOfInventingNumbers() = runBlocking {
        val council = agentEngine.conveneCouncil("full council review", fakeDao, GeminiService.MODEL_FLASH)

        assertEquals(4, council.sections.size)
        val byId = council.sections.associateBy { it.specialistId }
        assertTrue(byId.getValue("wealth_architect").text.contains("empty"))
        assertFalse(byId.getValue("wealth_architect").text.contains("₹"))
        assertTrue(byId.getValue("cognitive_philosopher").text.contains("No decisions are on record"))
        assertTrue(byId.getValue("chronos_engine").text.contains("No focus or meeting time has been logged"))
        assertTrue(byId.getValue("life_biographer").text.contains("No life chapters"))
        assertTrue(council.nextStep.contains("so the council has something to read"))
    }

    // =========================================================================
    // Tool + offline intent integration
    // =========================================================================

    @Test
    fun conveneCouncilToolExecutesViaExecuteLocalTool() = runBlocking {
        fakeDao.insertExpense(ExpenseEntity(amount = 250.0, category = "Transport", timestamp = now))

        val result = agentEngine.executeLocalTool(
            "convene_council",
            JSONObject().put("query", "weekly review"),
            fakeDao
        )

        assertTrue(result.success)
        assertEquals("convene_council", result.toolName)
        assertTrue(result.dataPreview!!.contains("Council on"))
        assertTrue(result.summaryText.contains("Wealth Architect"))
        assertTrue(result.summaryText.contains("query_expenses"))
    }

    @Test
    fun offlineIntentRoutesToCouncilWithoutApiKey() = runBlocking {
        fakeDao.insertExpense(ExpenseEntity(amount = 90.0, category = "Food", timestamp = now))

        val turn = agentEngine.processAgentTurn(
            userMessage = "give me a weekly council review",
            dao = fakeDao
        )

        assertTrue(turn.actionsExecuted.any { it.toolName == "convene_council" })
        assertTrue(turn.finalText.contains("Council on"))
        assertTrue(turn.finalText.contains("Wealth Architect"))
    }
}
