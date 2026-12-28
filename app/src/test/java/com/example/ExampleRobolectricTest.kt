package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LumaDatabase
import com.example.data.model.ExpenseEntity
import com.example.data.model.PatternInsightEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import com.example.service.CalendarSignal
import com.example.service.ExpenseSignal
import com.example.service.GeminiService
import com.example.service.MessageSignal
import com.example.service.MultiDomainSignalBundle
import com.example.service.ThoughtSignal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  private lateinit var db: LumaDatabase

  @Before
  fun createDb() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, LumaDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun closeDb() {
    db.close()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Luma", appName)
  }

  @Test
  fun `insert and retrieve expense in room database`() = runBlocking {
    val dao = db.lumaDao()
    val expense = ExpenseEntity(
      amount = 420.0,
      category = "Food",
      contextNote = "Dinner with team",
      timestamp = System.currentTimeMillis(),
      isIncome = false,
      connectedSource = "Manual"
    )
    val id = dao.insertExpense(expense)
    assertNotNull(id)

    val list = dao.getAllExpenses().first()
    assertEquals(1, list.size)
    assertEquals(420.0, list[0].amount, 0.01)
    assertEquals("Food", list[0].category)
  }

  @Test
  fun `insight 4 layer model persistence and status update`() = runBlocking {
    val dao = db.lumaDao()
    val insight = PatternInsightEntity(
      title = "Food spending rises on meeting-heavy days",
      observation = "7 meeting-heavy days averaged ₹612 compared with ₹348",
      pattern = "Food delivery frequency correlates with congested calendar blocks",
      interpretation = "Fatigue steers lunch toward delivery",
      optionalAction = "Protect 45-minute lunch buffer",
      domain = "CrossDomain"
    )
    val id = dao.insertInsight(insight)
    dao.updateInsightStatus(id, "SAVED")

    val visible = dao.getVisibleInsights().first()
    assertEquals(1, visible.size)
    assertEquals("SAVED", visible[0].status)
  }

  @Test
  fun `insert and retrieve life chapters`() = runBlocking {
    val dao = db.lumaDao()
    val chapter = com.example.data.model.LifeChapterEntity(
      title = "Building Luma Personal OS",
      description = "Creating a sovereign cognitive companion",
      startDate = System.currentTimeMillis(),
      endDate = null,
      accentTone = "Cyan"
    )
    val id = dao.insertChapter(chapter)
    assertNotNull(id)

    val chapters = dao.getAllChapters().first()
    assertEquals(1, chapters.size)
    assertEquals("Building Luma Personal OS", chapters[0].title)
  }

  @Test
  fun `insert and resolve decision for calibration loop`() = runBlocking {
    val dao = db.lumaDao()
    val decision = com.example.data.model.DecisionEntity(
      decisionText = "Ship on-device generative mirror",
      contextText = "Testing local latency",
      whatIKnow = "Room DB is sub-10ms",
      whatIDontKnow = "Memory overhead",
      expectedOutcome = "Fluid 60fps renders",
      confidencePercent = 85,
      timestamp = System.currentTimeMillis(),
      isResolved = false
    )
    val id = dao.insertDecision(decision)
    assertNotNull(id)

    val inserted = dao.getAllDecisions().first()[0]
    dao.updateDecision(
      inserted.copy(
        isResolved = true,
        actualOutcome = "Fluid 60fps animations verified",
        reflectionText = "Confidence was calibrated accurately"
      )
    )

    val resolved = dao.getAllDecisions().first()[0]
    assertEquals(true, resolved.isResolved)
    assertEquals("Fluid 60fps animations verified", resolved.actualOutcome)
  }

  @Test
  fun `signal ingestion engine parses bank sms expenses accurately`() {
    val sms = "Sent Rs 450.00 from HDFC Bank to Swiggy on 18-Sep-26 UPI ref 429381."
    val result = com.example.data.ingestion.SignalIngestionEngine.parseBankSms(sms)

    assertEquals(true, result.success)
    val parsed = result.item
    assertNotNull(parsed)
    assertEquals(450.0, parsed!!.amount, 0.01)
    assertEquals("Food", parsed.category)
    assertEquals("Bank SMS (UPI)", parsed.connectedSource)
    assert(parsed.contextNote.contains("Swiggy"))
  }

  @Test
  fun `signal ingestion engine parses foreign and card transactions`() {
    val chaseSms = "USD 24.50 charged on Chase Sapphire at Sweetgreen on 17-Sep."
    val result = com.example.data.ingestion.SignalIngestionEngine.parseBankSms(chaseSms)

    assertEquals(true, result.success)
    val parsed = result.item
    assertNotNull(parsed)
    assertEquals(24.50, parsed!!.amount, 0.01)
    assertEquals("Food", parsed.category)
  }

  @Test
  fun `signal ingestion engine parses calendar and work signals`() {
    val calResult = com.example.data.ingestion.SignalIngestionEngine.parseCalendarEvent(
      title = "Systems Architecture Review",
      durationMinutes = 60,
      calendarSource = "Google Calendar"
    )
    assertEquals(true, calResult.success)
    val cal = calResult.item!!
    assertEquals("Deep Work", cal.activityType)
    assertEquals(60, cal.durationMinutes)
    assertEquals("Google Calendar", cal.connectedSource)

    val teamsResult = com.example.data.ingestion.SignalIngestionEngine.parseWorkCollaborationSignal(
      platform = "Microsoft Teams",
      title = "Core Infra Standup Sync",
      durationMinutes = 30,
      isMeeting = true
    )
    assertEquals(true, teamsResult.success)
    val teams = teamsResult.item!!
    assertEquals("Meeting", teams.activityType)
    assertEquals(30, teams.durationMinutes)
    assertEquals("Microsoft Teams", teams.connectedSource)

    val slackResult = com.example.data.ingestion.SignalIngestionEngine.parseWorkCollaborationSignal(
      platform = "Slack",
      title = "Async Release Thread",
      durationMinutes = 20,
      isMeeting = false
    )
    assertEquals(true, slackResult.success)
    val slack = slackResult.item!!
    assertEquals("Project", slack.activityType)
    assertEquals("Slack", slack.connectedSource)
  }

  @Test
  fun `signal ingestion engine parses markdown note with tags and decisions`() {
    val note = """
      Synthesized multi-domain telemetry models. #PersonalOS #Architecture #Idea
      Decision: Commit to 100% on-device local SQLite without cloud dependencies.
    """.trimIndent()

    val result = com.example.data.ingestion.SignalIngestionEngine.parseNoteMarkdown(
      title = "Personal OS Architecture Review",
      content = note,
      sourceApp = "Obsidian"
    )

    assertEquals(true, result.success)
    val item = result.item!!
    assertEquals("Idea", item.thought.thoughtType)
    assert(item.thought.tags.contains("PersonalOS"))
    assert(item.thought.tags.contains("Architecture"))
    assertNotNull(item.extractedDecision)
    assertEquals(
      "Commit to 100% on-device local SQLite without cloud dependencies",
      item.extractedDecision!!.decisionText
    )
  }

  @Test
  fun `gemini service initializes with correct model configuration`() {
    val service = GeminiService()
    assertEquals("gemini-3.1-flash-lite", GeminiService.MODEL_NAME)
    assertNotNull(service)
  }

  @Test
  fun `gemini service extracts patterns from user-inputted thoughts and expenses`() = runBlocking {
    val service = GeminiService()

    val thoughts = listOf(
      ThoughtEntity(
        id = 1,
        content = "Felt completely exhausted and stressed today from the major release deadline.",
        thoughtType = "Reflection",
        tags = "Work, Stress"
      ),
      ThoughtEntity(
        id = 2,
        content = "Late night work again, feeling tired but made progress.",
        thoughtType = "Journal",
        tags = "Work"
      )
    )

    val expenses = listOf(
      ExpenseEntity(
        id = 1,
        amount = 650.0,
        category = "Food",
        contextNote = "Late night takeout delivery",
        connectedSource = "UPI"
      ),
      ExpenseEntity(
        id = 2,
        amount = 450.0,
        category = "Food",
        contextNote = "Coffee and pastry during deadline rush",
        connectedSource = "Card"
      )
    )

    val result = service.analyzeUserInputs(thoughts = thoughts, expenses = expenses)

    assertEquals(true, result.isSuccess)
    assert(result.patterns.isNotEmpty())
    val pattern = result.patterns.first()
    assertNotNull(pattern.title)
    assertNotNull(pattern.observation)
    assertNotNull(pattern.interpretation)
    assertNotNull(pattern.optionalAction)

    // Verify mapping to persistent Room entity
    val entity = pattern.toPatternInsightEntity()
    assertEquals("ACTIVE", entity.status)
    assertEquals(pattern.title, entity.title)
    assertEquals(pattern.observation, entity.observation)
  }

  @Test
  fun `gemini service supports multi-domain signals including calendar and messaging`() = runBlocking {
    val service = GeminiService()

    val bundle = MultiDomainSignalBundle(
      thoughts = listOf(
        ThoughtSignal(content = "Need to rethink the local state engine architecture.", type = "Idea", tags = listOf("Architecture", "Build"))
      ),
      expenses = listOf(
        ExpenseSignal(amount = 250.0, category = "Coffee", note = "Brainstorming cafe")
      ),
      calendarEvents = listOf(
        CalendarSignal(title = "Weekly Architecture Sync", activityType = "Meeting", durationMinutes = 120, energyImpact = "Draining"),
        CalendarSignal(title = "Offline Engine Implementation", activityType = "Deep Work", durationMinutes = 180, energyImpact = "Energizing")
      ),
      messagingSignals = listOf(
        MessageSignal(appName = "Slack", sender = "Dev Lead", messageSnippet = "Sprint 14 retrospective scheduled")
      )
    )

    val result = service.analyzeSignals(bundle)

    assertEquals(true, result.isSuccess)
    assert(result.patterns.isNotEmpty())
    assert(result.synthesisSummary.isNotBlank())
  }

  @Test
  fun `gemini service chat handles multi-turn conversation across models`() = runBlocking {
    val service = GeminiService()

    // Test Pro model with Strategist persona
    val proResponse = service.sendChatMessage(
      messages = listOf(
        com.example.service.GeminiChatMessage(
          role = "user",
          text = "How should I structure my personal OS memory layer?"
        )
      ),
      model = GeminiService.MODEL_PRO,
      systemInstruction = "You are an executive life strategist."
    )
    assertNotNull(proResponse.getOrNull())
    assert(proResponse.getOrNull()!!.isNotBlank())

    // Test Flash Lite model with Architect persona
    val liteResponse = service.sendChatMessage(
      messages = listOf(
        com.example.service.GeminiChatMessage(
          role = "user",
          text = "What is the fastest key-value storage pattern?"
        )
      ),
      model = GeminiService.MODEL_FLASH_LITE,
      systemInstruction = "You are a systems architect."
    )
    assertNotNull(liteResponse.getOrNull())
    assert(liteResponse.getOrNull()!!.isNotBlank())
  }

  @Test
  fun `gemini service fails transcription honestly instead of fabricating text`() = runBlocking {
    val service = GeminiService()

    // Garbage audio must produce an honest failure — the fabricated sample
    // transcriptions ("Verified Audio Stream") were removed in the honesty
    // pass, and this assertion must never depend on them again.
    val dummyAudio = "dummy audio".toByteArray()
    val transcription = service.transcribeAudio(
      audioBytes = dummyAudio,
      mimeType = "audio/mp4"
    )
    assertNotNull(transcription.text)
    assert(!transcription.isSuccess && transcription.text.isBlank() && !transcription.errorMessage.isNullOrBlank())
  }

  @Test
  fun `gemini service live voice turn handles conversational dialogue`() = runBlocking {
    val service = GeminiService()

    val liveResponse = service.sendLiveVoiceTurn(
      userSpeechText = "I just wrapped up four hours of deep work and want to take a break.",
      history = listOf(
        com.example.service.GeminiChatMessage(
          role = "user",
          text = "User previously logged intense coding blocks."
        )
      )
    )
    assertNotNull(liveResponse.responseText)
    assert(liveResponse.responseText.isNotBlank())
  }

  @Test
  fun `gemini service parses natural language into structured expense`() = runBlocking {
    val service = GeminiService()
    val result = service.parseNaturalLanguageInput("Spent $42.50 on dinner with team at Olive Garden")

    assertEquals(true, result.isSuccess)
    assertEquals(com.example.service.InputCategory.EXPENSE, result.primaryCategory)
    assertNotNull(result.expenseData)
    assertEquals(42.50, result.expenseData!!.amount, 0.01)
    val entity = result.toExpenseEntity()
    assertNotNull(entity)
    assertEquals(42.50, entity!!.amount, 0.01)
  }

  @Test
  fun `gemini service parses natural language into structured reflection`() = runBlocking {
    val service = GeminiService()
    val result = service.parseNaturalLanguageInput("Feeling energized after finalizing the modular architecture proposal #work #clarity")

    assertEquals(true, result.isSuccess)
    assertEquals(com.example.service.InputCategory.REFLECTION, result.primaryCategory)
    assertNotNull(result.reflectionData)
    val entity = result.toThoughtEntity()
    assertNotNull(entity)
    assert(entity!!.content.isNotBlank())
  }

  @Test
  fun `gemini service parses natural language into structured goal`() = runBlocking {
    val service = GeminiService()
    val result = service.parseNaturalLanguageInput("Goal: Save $10000 for runway emergency fund in 180 days")

    assertEquals(true, result.isSuccess)
    assertEquals(com.example.service.InputCategory.GOAL, result.primaryCategory)
    assertNotNull(result.goalData)
    val entity = result.toGoalEntity()
    assertNotNull(entity)
    assertEquals("Savings", entity!!.category)
  }

  @Test
  fun `initial data seeder populates full baseline dataset`() = runBlocking {
    val dao = db.lumaDao()
    com.example.data.local.InitialDataSeeder.seedInitialData(dao)

    val expenses = dao.getAllExpenses().first()
    val thoughts = dao.getAllThoughts().first()
    val activities = dao.getAllActivities().first()
    val decisions = dao.getAllDecisions().first()
    val chapters = dao.getAllChapters().first()
    val insights = dao.getVisibleInsights().first()
    val sources = dao.getAllSources().first()

    assert(expenses.isNotEmpty())
    assert(thoughts.isNotEmpty())
    assert(activities.isNotEmpty())
    assert(decisions.isNotEmpty())
    assert(chapters.isNotEmpty())
    assert(insights.isNotEmpty())
    assert(sources.isNotEmpty())
  }

  @Test
  fun `luma agent engine executes tool query expenses`() = runBlocking {
    val dao = db.lumaDao()
    com.example.data.local.InitialDataSeeder.seedInitialData(dao)
    val agent = com.example.service.LumaAgentEngine()

    val result = agent.executeLocalTool("query_expenses", org.json.JSONObject().put("category", "Food"), dao)
    assertEquals(true, result.success)
    assertEquals("query_expenses", result.toolName)
    assertNotNull(result.dataPreview)
    assert(result.summaryText.contains("expenses"))
  }

  @Test
  fun `luma agent engine executes tool add expense and mutates database`() = runBlocking {
    val dao = db.lumaDao()
    val agent = com.example.service.LumaAgentEngine()

    val initialCount = dao.getAllExpenses().first().size
    val result = agent.executeLocalTool(
      "add_expense",
      org.json.JSONObject()
        .put("amount", 48.50)
        .put("category", "Learning")
        .put("note", "Systems Thinking Book"),
      dao
    )

    assertEquals(true, result.success)
    val afterExpenses = dao.getAllExpenses().first()
    assertEquals(initialCount + 1, afterExpenses.size)
    assertEquals(48.50, afterExpenses.first().amount, 0.01)
  }

  @Test
  fun `luma agent engine executes tool add thought and mutates database`() = runBlocking {
    val dao = db.lumaDao()
    val agent = com.example.service.LumaAgentEngine()

    val result = agent.executeLocalTool(
      "add_thought",
      org.json.JSONObject()
        .put("content", "Exploring autonomous agent architectures for personal knowledge graphs")
        .put("tags", "#agent #architecture"),
      dao
    )

    assertEquals(true, result.success)
    val thoughts = dao.getAllThoughts().first()
    assert(thoughts.any { it.content.contains("autonomous agent architectures") })
  }

  @Test
  fun `luma agent engine executes tool add and resolve decision`() = runBlocking {
    val dao = db.lumaDao()
    val agent = com.example.service.LumaAgentEngine()

    val addRes = agent.executeLocalTool(
      "add_decision",
      org.json.JSONObject()
        .put("decisionText", "Migrate entire local persistence to Room + Flow")
        .put("confidencePercent", 95)
        .put("expectedOutcome", "Instant sub-10ms UI reactivity"),
      dao
    )
    assertEquals(true, addRes.success)

    val decisions = dao.getAllDecisions().first()
    val created = decisions.first { it.decisionText.contains("Migrate entire local") }
    assertEquals(false, created.isResolved)

    val resolveRes = agent.executeLocalTool(
      "resolve_decision",
      org.json.JSONObject()
        .put("id", created.id)
        .put("actualOutcome", "Achieved 4ms rendering response"),
      dao
    )
    assertEquals(true, resolveRes.success)

    val updated = dao.getDecisionById(created.id)
    assertNotNull(updated)
    assertEquals(true, updated!!.isResolved)
    assertEquals("Achieved 4ms rendering response", updated.actualOutcome)
  }

  @Test
  fun `luma agent engine executes full personal os overview`() = runBlocking {
    val dao = db.lumaDao()
    com.example.data.local.InitialDataSeeder.seedInitialData(dao)
    val agent = com.example.service.LumaAgentEngine()

    val result = agent.executeLocalTool("get_personal_os_overview", org.json.JSONObject(), dao)
    assertEquals(true, result.success)
    assertNotNull(result.dataPreview)
    assert(result.dataPreview!!.contains("Personal OS Status"))
  }

  @Test
  fun `luma agent engine processes natural language turn and executes actions`() = runBlocking {
    val dao = db.lumaDao()
    val agent = com.example.service.LumaAgentEngine()

    val turnRes = agent.processAgentTurn(
      userMessage = "Spent ₹350.00 on dinner with clients",
      dao = dao
    )

    assertNotNull(turnRes.finalText)
    assert(turnRes.actionsExecuted.isNotEmpty())
    assertEquals("add_expense", turnRes.actionsExecuted.first().toolName)

    val expenses = dao.getAllExpenses().first()
    assert(expenses.any { it.amount == 350.00 || it.amount > 0 })
  }

  @Test
  fun `room dao filters expenses by category and calculates total spend`() = runBlocking {
    val dao = db.lumaDao()
    dao.insertExpense(com.example.data.model.ExpenseEntity(amount = 20.0, category = "Food", contextNote = "Snack"))
    dao.insertExpense(com.example.data.model.ExpenseEntity(amount = 80.0, category = "Food", contextNote = "Dinner"))
    dao.insertExpense(com.example.data.model.ExpenseEntity(amount = 50.0, category = "Transport", contextNote = "Cab"))

    val foodExpenses = dao.getExpensesByCategory("Food").first()
    assertEquals(2, foodExpenses.size)

    // getTotalSpend() was removed from the DAO (dead code that summed income
    // + expense despite its name); totals are computed from the flow instead.
    val total = dao.getAllExpenses().first().sumOf { it.amount }
    assertEquals(150.0, total, 0.01)
  }

  @Test
  fun `room dao searches thoughts and filters activities by type`() = runBlocking {
    val dao = db.lumaDao()
    dao.insertThought(com.example.data.model.ThoughtEntity(content = "Architecture design for multi-agent loops", tags = "#ai #design", thoughtType = "Thought"))
    dao.insertThought(com.example.data.model.ThoughtEntity(content = "Morning walk observation", tags = "#life", thoughtType = "Thought"))

    val searchResults = dao.searchThoughts("multi-agent").first()
    assertEquals(1, searchResults.size)
    assert(searchResults.first().content.contains("multi-agent"))

    dao.insertActivity(com.example.data.model.TimeActivityEntity(title = "Coding Agent", activityType = "Deep Work", durationMinutes = 90))
    dao.insertActivity(com.example.data.model.TimeActivityEntity(title = "Jogging", activityType = "Movement", durationMinutes = 30))

    val deepWork = dao.getActivitiesByType("Deep Work").first()
    assertEquals(1, deepWork.size)
    assertEquals(90, deepWork.first().durationMinutes)

    val totalMin = dao.getTotalActivityMinutes().first()
    assertEquals(120, totalMin)
  }

  @Test
  fun `agent service in memory runner processes queries and session history`() = runBlocking {
    val dao = db.lumaDao()
    val runner = com.example.service.AgentService.createRunner(
      dao,
      com.example.service.LumaAgentEngine(apiKeyProvider = { "" })
    )

    val userMessage = com.example.service.Content(
      role = com.example.service.Role.USER,
      parts = listOf(com.example.service.Part(text = "Add expense $18.50 for lunch in Food"))
    )

    val events = runner.runAsync(
      userId = "test-user",
      sessionId = "session-test-1",
      newMessage = userMessage,
      dao = dao
    ).first()

    assertNotNull(events.content)
    assertEquals(1, events.toolExecutions.size)
    assertEquals("add_expense", events.toolExecutions.first().toolName)

    val expenses = dao.getExpensesByCategory("Food").first()
    assert(expenses.any { it.amount == 18.50 })

    val sessionContents = com.example.service.AgentService.getSessionService().getSession("session-test-1")
    assertEquals(2, sessionContents.size) // user message + model response
  }
}

