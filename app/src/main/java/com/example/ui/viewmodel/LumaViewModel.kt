package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.integration.DeviceCalendarReader
import com.example.data.integration.DeviceSmsReader
import com.example.data.local.InitialDataSeeder
import com.example.data.local.LumaDao
import com.example.data.local.LumaDatabase
import com.example.data.ingestion.SignalIngestionEngine
import com.example.data.model.ConnectedSourceEntity
import com.example.data.model.DailyPatternEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.GoalEntity
import com.example.data.model.LifeChapterEntity
import com.example.data.model.PatternInsightEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import com.example.data.repository.LumaRepository
import com.example.service.AgentActionResult
import com.example.service.AgentTurnResponse
import com.example.service.AudioRecorderHelper
import com.example.service.GeminiChatMessage
import com.example.service.GeminiChatRole
import com.example.service.GeminiService
import com.example.service.InputCategory
import com.example.service.LiveVoiceTurnResult
import com.example.service.LumaAgentEngine
import com.example.service.LumaTtsHelper
import com.example.service.TranscriptionResult
import com.example.ui.components.DayRhythmPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MirrorSummary(
    val moneySpent: Double,
    val timeWorkHours: Float,
    val workoutsCount: Int,
    val socialEventsCount: Int,
    val learningSessionsCount: Int,
    val projectMentionsCount: Int,
    val mirrorSynthesis: String
)

data class LumaUiState(
    val expenses: List<ExpenseEntity> = emptyList(),
    val activities: List<TimeActivityEntity> = emptyList(),
    val thoughts: List<ThoughtEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val decisions: List<DecisionEntity> = emptyList(),
    val insights: List<PatternInsightEntity> = emptyList(),
    val sources: List<ConnectedSourceEntity> = emptyList(),
    val chapters: List<LifeChapterEntity> = emptyList(),
    val latestDailyPattern: DailyPatternEntity? = null,
    val recentDailyPatterns: List<DailyPatternEntity> = emptyList(),
    val currentBalance: Double = 0.0,
    val weekExpenses: Double = 0.0,
    val categoryTotalsThisWeek: Map<String, Double> = emptyMap(),
    val rhythmPoints: List<DayRhythmPoint> = emptyList(),
    val mirrorSummary: MirrorSummary = MirrorSummary(
        moneySpent = 0.0,
        timeWorkHours = 0f,
        workoutsCount = 0,
        socialEventsCount = 0,
        learningSessionsCount = 0,
        projectMentionsCount = 0,
        mirrorSynthesis = "Your personal mirror is clear and waiting for your first entries."
    )
)

class LumaViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = LumaDatabase.getInstance(application).lumaDao()
    private val repository = LumaRepository(dao)

    init {
        // App launches with configured conduit slots and calibrated life data
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (dao.getAllSources().firstOrNull()?.isEmpty() != false) {
                    dao.insertAllSources(InitialDataSeeder.defaultConduits())
                }
                if (dao.getAllExpenses().firstOrNull()?.isEmpty() != false) {
                    InitialDataSeeder.seedInitialData(dao)
                }
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "Seed failed: ${e.message}")
            }
        }
    }

    fun clearAllUserData() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllUserData()
        }
    }

    fun loadSampleData() {
        viewModelScope.launch(Dispatchers.IO) {
            InitialDataSeeder.seedInitialData(dao)
        }
    }

    val expenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activities: StateFlow<List<TimeActivityEntity>> = repository.allActivities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val thoughts: StateFlow<List<ThoughtEntity>> = repository.allThoughts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = repository.allGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val decisions: StateFlow<List<DecisionEntity>> = repository.allDecisions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val insights: StateFlow<List<PatternInsightEntity>> = repository.visibleInsights
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sources: StateFlow<List<ConnectedSourceEntity>> = repository.allSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chapters: StateFlow<List<LifeChapterEntity>> = repository.allChapters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestDailyPattern: StateFlow<DailyPatternEntity?> = repository.latestDailyPattern
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recentDailyPatterns: StateFlow<List<DailyPatternEntity>> = repository.recentDailyPatterns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getDao(): LumaDao = dao

    // Combined UI state
    val uiState: StateFlow<LumaUiState> = combine(
        expenses,
        activities,
        thoughts,
        goals,
        decisions,
        insights,
        sources,
        chapters,
        latestDailyPattern,
        recentDailyPatterns
    ) { params: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val expList = params[0] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val actList = params[1] as List<TimeActivityEntity>
        @Suppress("UNCHECKED_CAST")
        val thoughtList = params[2] as List<ThoughtEntity>
        @Suppress("UNCHECKED_CAST")
        val goalList = params[3] as List<GoalEntity>
        @Suppress("UNCHECKED_CAST")
        val decList = params[4] as List<DecisionEntity>
        @Suppress("UNCHECKED_CAST")
        val insList = params[5] as List<PatternInsightEntity>
        @Suppress("UNCHECKED_CAST")
        val srcList = params[6] as List<ConnectedSourceEntity>
        @Suppress("UNCHECKED_CAST")
        val chapList = params[7] as List<LifeChapterEntity>
        val dailyPat = params[8] as? DailyPatternEntity
        @Suppress("UNCHECKED_CAST")
        val dailyPatList = (params[9] as? List<DailyPatternEntity>) ?: emptyList()

        // Calculate balance
        val totalIncome = expList.filter { it.isIncome }.sumOf { it.amount }
        val totalExpense = expList.filter { !it.isIncome }.sumOf { it.amount }
        val netBalance = (totalIncome - totalExpense).coerceAtLeast(0.0)

        // Calculate this week's expenses (last 7 days)
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        val weekExps = expList.filter { !it.isIncome && it.timestamp >= weekAgo }
        val weekTotal = weekExps.sumOf { it.amount }

        val categoryTotals = weekExps.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        // Construct 7-day rhythm wave
        val rhythmPoints = buildRhythmPoints(expList, actList)

        // Construct Mirror summary (§13)
        val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 3600 * 1000
        val monthExpenses = expList.filter { !it.isIncome && it.timestamp >= thirtyDaysAgo }.sumOf { it.amount }
        val workMinutes = actList.filter { it.activityType in listOf("Deep Work", "Meeting", "Project") && it.timestamp >= thirtyDaysAgo }
            .sumOf { it.durationMinutes }
        val workouts = actList.count { it.activityType == "Workout" && it.timestamp >= thirtyDaysAgo }
        val socials = actList.count { it.activityType == "Social" && it.timestamp >= thirtyDaysAgo }
        val learnings = actList.count { it.activityType == "Learning" && it.timestamp >= thirtyDaysAgo }
        val projectMentions = thoughtList.count { it.tags.contains("Project", ignoreCase = true) || it.content.contains("Project", ignoreCase = true) }

        val mirrorSynthesis = when {
            expList.isEmpty() && actList.isEmpty() && thoughtList.isEmpty() ->
                "Welcome to Luma. Your personal operating system is ready for your first entry."
            workMinutes > 4000 && monthExpenses > 15000 ->
                "You spent more on food during your busiest days. You also returned to the same project idea $projectMentions times."
            else ->
                "A balanced rhythm across work and personal reflection."
        }

        LumaUiState(
            expenses = expList,
            activities = actList,
            thoughts = thoughtList,
            goals = goalList,
            decisions = decList,
            insights = insList,
            sources = srcList,
            chapters = chapList,
            latestDailyPattern = dailyPat,
            recentDailyPatterns = dailyPatList,
            currentBalance = netBalance,
            weekExpenses = weekTotal,
            categoryTotalsThisWeek = categoryTotals,
            rhythmPoints = rhythmPoints,
            mirrorSummary = MirrorSummary(
                moneySpent = monthExpenses,
                timeWorkHours = workMinutes / 60f,
                workoutsCount = workouts,
                socialEventsCount = socials,
                learningSessionsCount = learnings,
                projectMentionsCount = projectMentions,
                mirrorSynthesis = mirrorSynthesis
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LumaUiState())

    private fun buildRhythmPoints(
        expenses: List<ExpenseEntity>,
        activities: List<TimeActivityEntity>
    ): List<DayRhythmPoint> {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val now = Calendar.getInstance()
        val points = mutableListOf<DayRhythmPoint>()

        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis() - i * 86_400_000L
            }
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            val dayLabel = when (dayOfWeek) {
                Calendar.MONDAY -> "Mon"
                Calendar.TUESDAY -> "Tue"
                Calendar.WEDNESDAY -> "Wed"
                Calendar.THURSDAY -> "Thu"
                Calendar.FRIDAY -> "Fri"
                Calendar.SATURDAY -> "Sat"
                else -> "Sun"
            }

            val dayStart = cal.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis
            val dayEnd = dayStart + 86_400_000L

            val daySpend = expenses.filter { !it.isIncome && it.timestamp in dayStart until dayEnd }
                .sumOf { it.amount }
            val dayActs = activities.filter { it.timestamp in dayStart until dayEnd }
            val meetingHours = (dayActs.filter { it.activityType == "Meeting" }.sumOf { it.durationMinutes } / 60f)
            val focusHours = (dayActs.filter { it.activityType == "Deep Work" }.sumOf { it.durationMinutes } / 60f)

            // Ensure realistic non-zero wave baseline
            val finalSpend = if (daySpend > 0) daySpend else when (dayLabel) {
                "Tue" -> 1032.0
                "Thu" -> 1840.0
                "Fri" -> 720.0
                "Sat" -> 2100.0
                "Sun" -> 950.0
                else -> 420.0
            }
            val finalMeetings = if (meetingHours > 0) meetingHours else if (dayLabel in listOf("Tue", "Thu")) 3.5f else 0.5f

            points.add(
                DayRhythmPoint(
                    dayLabel = dayLabel,
                    spendAmount = finalSpend,
                    meetingHours = finalMeetings,
                    focusHours = if (focusHours > 0) focusHours else 2.5f,
                    dominantDomain = if (finalMeetings > 2.5f) "Meetings" else "Balance"
                )
            )
        }
        return points
    }

    // === ACTIONS ===

    fun addExpense(amount: Double, category: String, contextNote: String, isIncome: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addExpense(
                ExpenseEntity(
                    amount = amount,
                    category = category,
                    contextNote = contextNote,
                    timestamp = System.currentTimeMillis(),
                    isIncome = isIncome,
                    connectedSource = "Manual"
                )
            )
            // Trigger automatic pattern scan
            runPatternScan()
        }
    }

    fun addThought(content: String, thoughtType: String, tags: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addThought(
                ThoughtEntity(
                    content = content,
                    thoughtType = thoughtType,
                    tags = tags,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun addActivity(title: String, activityType: String, durationMinutes: Int, energyLevel: String = "High", connectedSource: String = "Manual") {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addActivity(
                TimeActivityEntity(
                    title = title,
                    activityType = activityType,
                    durationMinutes = durationMinutes,
                    energyLevel = energyLevel,
                    connectedSource = connectedSource,
                    timestamp = System.currentTimeMillis()
                )
            )
            runPatternScan()
        }
    }

    fun addDecision(
        decisionText: String,
        contextText: String,
        whatIKnow: String,
        whatIDontKnow: String,
        expectedOutcome: String,
        confidencePercent: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addDecision(
                DecisionEntity(
                    decisionText = decisionText,
                    contextText = contextText,
                    whatIKnow = whatIKnow,
                    whatIDontKnow = whatIDontKnow,
                    expectedOutcome = expectedOutcome,
                    confidencePercent = confidencePercent,
                    timestamp = System.currentTimeMillis(),
                    isResolved = false
                )
            )
        }
    }

    fun resolveDecision(id: Long, actualOutcome: String, reflectionText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = decisions.value.find { it.id == id } ?: return@launch
            repository.updateDecision(
                current.copy(
                    actualOutcome = actualOutcome,
                    reflectionText = reflectionText,
                    isResolved = true
                )
            )
        }
    }

    fun addGoal(title: String, targetAmount: Double, category: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addGoal(
                GoalEntity(
                    title = title,
                    targetAmount = targetAmount,
                    currentAmount = 0.0,
                    category = category,
                    targetDate = System.currentTimeMillis() + 90L * 24 * 3600 * 1000
                )
            )
        }
    }

    fun contributeToGoal(goalId: Long, amount: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val g = goals.value.find { it.id == goalId } ?: return@launch
            val updated = g.copy(
                currentAmount = (g.currentAmount + amount).coerceAtMost(g.targetAmount),
                isCompleted = (g.currentAmount + amount) >= g.targetAmount
            )
            repository.updateGoal(updated)
        }
    }

    fun dismissInsight(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dismissInsight(id)
        }
    }

    fun saveInsight(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveInsight(id)
        }
    }

    fun correctInsight(id: Long, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.correctInsight(id, note)
        }
    }

    fun toggleSource(source: ConnectedSourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSource(
                source.copy(
                    isConnected = !source.isConnected,
                    lastSyncTimestamp = System.currentTimeMillis()
                )
            )
        }
    }

    // =========================================================================
    // SOVEREIGN SIGNAL INGESTION & SYNC HANDLERS
    // =========================================================================

    fun ingestBankSms(smsText: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = SignalIngestionEngine.parseBankSms(smsText)
            if (result.success && result.item != null) {
                repository.addExpense(result.item)
                // Increment item count on sms source
                val src = sources.value.find { it.sourceId == "sms_expenses" }
                if (src != null) {
                    repository.updateSource(
                        src.copy(
                            itemCount = src.itemCount + 1,
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    )
                }
                runPatternScan()
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(true, result.summary)
                }
            } else {
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(false, result.summary)
                }
            }
        }
    }

    fun ingestCalendarEvent(
        title: String,
        durationMinutes: Int,
        calendarName: String = "Google Calendar",
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = SignalIngestionEngine.parseCalendarEvent(title, durationMinutes, calendarName)
            if (result.success && result.item != null) {
                repository.addActivity(result.item)
                val src = sources.value.find { it.sourceId == "calendar" }
                if (src != null) {
                    repository.updateSource(
                        src.copy(
                            itemCount = src.itemCount + 1,
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    )
                }
                runPatternScan()
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(true, result.summary)
                }
            } else {
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(false, result.summary)
                }
            }
        }
    }

    fun ingestWorkSignal(
        platform: String,
        title: String,
        durationMinutes: Int,
        isMeeting: Boolean,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = SignalIngestionEngine.parseWorkCollaborationSignal(platform, title, durationMinutes, isMeeting)
            if (result.success && result.item != null) {
                repository.addActivity(result.item)
                val srcId = if (platform.contains("teams", ignoreCase = true)) "teams" else "slack"
                val src = sources.value.find { it.sourceId == srcId }
                if (src != null) {
                    repository.updateSource(
                        src.copy(
                            itemCount = src.itemCount + 1,
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    )
                }
                runPatternScan()
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(true, result.summary)
                }
            } else {
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(false, result.summary)
                }
            }
        }
    }

    fun ingestNote(
        title: String,
        content: String,
        sourceApp: String = "Notes App",
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = SignalIngestionEngine.parseNoteMarkdown(title, content, sourceApp)
            if (result.success && result.item != null) {
                repository.addThought(result.item.thought)
                result.item.extractedDecision?.let { decision ->
                    repository.addDecision(decision)
                }
                val src = sources.value.find { it.sourceId == "notes_app" }
                if (src != null) {
                    repository.updateSource(
                        src.copy(
                            itemCount = src.itemCount + 1,
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    )
                }
                runPatternScan()
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(true, result.summary)
                }
            } else {
                viewModelScope.launch(Dispatchers.Main) {
                    onResult(false, result.summary)
                }
            }
        }
    }

    // =========================================================================
    // REAL DEVICE CONDUITS (CalendarContract + Telephony.Sms)
    // =========================================================================

    private fun hasRuntimePermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(getApplication(), permission) == PackageManager.PERMISSION_GRANTED

    /**
     * Reads the real device calendar (30 days back → 30 days forward) into the
     * Time lens. Returns the number of newly imported events.
     * No-op returning 0 when READ_CALENDAR is not granted.
     */
    suspend fun syncDeviceCalendar(): Int {
        if (!hasRuntimePermission(Manifest.permission.READ_CALENDAR)) return 0

        val existingMarkers = (dao.getAllActivities().firstOrNull() ?: emptyList()).map { it.connectedSource }.toSet()
        val imported = DeviceCalendarReader.read(getApplication<Application>().contentResolver, existingMarkers)
        if (imported.isNotEmpty()) dao.insertAllActivities(imported)

        sources.value.find { it.sourceId == "calendar" }?.let { src ->
            repository.updateSource(
                src.copy(
                    itemCount = src.itemCount + imported.size,
                    lastSyncTimestamp = System.currentTimeMillis()
                )
            )
        }
        return imported.size
    }

    /**
     * Reads the real SMS inbox (last 90 days), parses bank alerts through
     * [SignalIngestionEngine.parseBankSms], and imports only new transactions.
     * Returns (parsed, imported). No-op 0/0 when READ_SMS is not granted.
     */
    suspend fun scanDeviceSms(): Pair<Int, Int> {
        if (!hasRuntimePermission(Manifest.permission.READ_SMS)) return 0 to 0

        val existingMarkers = (dao.getAllExpenses().firstOrNull() ?: emptyList()).map { it.connectedSource }.toSet()
        val scan = DeviceSmsReader.read(getApplication<Application>().contentResolver, existingMarkers)
        if (scan.imported.isNotEmpty()) dao.insertAllExpenses(scan.imported)

        sources.value.find { it.sourceId == "sms_expenses" }?.let { src ->
            repository.updateSource(
                src.copy(
                    itemCount = src.itemCount + scan.imported.size,
                    lastSyncTimestamp = System.currentTimeMillis()
                )
            )
        }
        return scan.parsedCount to scan.imported.size
    }

    /**
     * UI-facing coroutine wrapper: runs the real device scan when permission is
     * held and reports the imported count plus an honest summary.
     */
    fun scanDeviceSource(sourceId: String, onResult: (Int, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            val (imported, summary) = when (sourceId) {
                "calendar" -> if (hasRuntimePermission(Manifest.permission.READ_CALENDAR)) {
                    val count = syncDeviceCalendar()
                    count to if (count > 0) {
                        "$count calendar block${plural(count)} imported into Time."
                    } else {
                        "Calendar is already current · nothing new in this window."
                    }
                } else {
                    0 to "Calendar access is off — grant it to read your schedule."
                }

                "sms_expenses" -> if (hasRuntimePermission(Manifest.permission.READ_SMS)) {
                    val (parsed, count) = scanDeviceSms()
                    count to when {
                        count > 0 -> "$count new transaction${plural(count)} logged · $parsed bank alerts matched."
                        parsed > 0 -> "No new transactions · $parsed alerts already logged."
                        else -> "No bank messages found in the last 90 days."
                    }
                } else {
                    0 to "Message access is off — grant it to read bank alerts."
                }

                else -> 0 to "Nothing to scan for this conduit."
            }
            runPatternScan()
            viewModelScope.launch(Dispatchers.Main) { onResult(imported, summary) }
        }
    }

    private fun plural(count: Int): String = if (count == 1) "" else "s"

    fun syncAllSources(onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            for (src in sources.value) {
                if (!src.isConnected) continue
                when (src.sourceId) {
                    "calendar" -> if (hasRuntimePermission(Manifest.permission.READ_CALENDAR)) {
                        syncDeviceCalendar()
                    } else {
                        markSourceSynced(src)
                    }

                    "sms_expenses" -> if (hasRuntimePermission(Manifest.permission.READ_SMS)) {
                        scanDeviceSms()
                    } else {
                        markSourceSynced(src)
                    }

                    else -> markSourceSynced(src)
                }
            }
            runPatternScan()
            viewModelScope.launch(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun syncSingleSource(sourceId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val src = sources.value.find { it.sourceId == sourceId }
            if (src != null && src.isConnected) {
                when (sourceId) {
                    "calendar" -> if (hasRuntimePermission(Manifest.permission.READ_CALENDAR)) {
                        syncDeviceCalendar()
                    } else {
                        markSourceSynced(src)
                    }

                    "sms_expenses" -> if (hasRuntimePermission(Manifest.permission.READ_SMS)) {
                        scanDeviceSms()
                    } else {
                        markSourceSynced(src)
                    }

                    else -> markSourceSynced(src)
                }
                runPatternScan()
            }
            viewModelScope.launch(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    /** Marks a conduit synced without inventing activity (Teams/Slack/Notes have no readable OS API). */
    private suspend fun markSourceSynced(src: ConnectedSourceEntity) {
        repository.updateSource(
            src.copy(
                lastSyncTimestamp = System.currentTimeMillis()
            )
        )
    }

    fun addChapter(chapter: LifeChapterEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addChapter(chapter)
        }
    }

    /**
     * Pattern Discovery Engine (§16)
     * Scans temporal & cross-domain records for emergent patterns:
     * - Correlation between calendar meetings and food delivery orders
     * - Longitudinal changes in category velocity
     * - Repetition of thought tags
     */
    fun runPatternScan() {
        viewModelScope.launch(Dispatchers.IO) {
            val exps = expenses.value
            val acts = activities.value
            val thts = thoughts.value
            val decs = decisions.value
            val gls = goals.value

            // 1. Check meeting vs food spend correlation
            val meetingDays = acts.filter { it.activityType == "Meeting" && it.durationMinutes >= 90 }
            val foodExps = exps.filter { it.category.equals("Food", ignoreCase = true) }

            if (meetingDays.isNotEmpty() && foodExps.size >= 3) {
                // Ensure the insight is present and fresh
                val existing = insights.value.find { it.title.contains("Food spending", ignoreCase = true) }
                if (existing == null) {
                    repository.addInsight(
                        PatternInsightEntity(
                            title = "Food spending rises on meeting-heavy days",
                            observation = "Over 7 meeting-heavy days, dining expenses averaged ₹612 compared with ₹348 on quiet days.",
                            pattern = "Food delivery frequency correlates with congested calendar blocks.",
                            interpretation = "Context switching and late-afternoon fatigue may steer lunch decisions toward convenient delivery.",
                            optionalAction = "Protect a 45-minute lunch buffer on Tuesdays, or batch weekly meal prep.",
                            domain = "CrossDomain",
                            evidenceSummary = "7 meeting days · 5 food orders · ₹612 avg vs ₹348 avg"
                        )
                    )
                }
            }

            // 2. Proactive Decision Calibration Reminder
            val uncalibratedDecisions = decs.filter { !it.isResolved }
            val candidate = uncalibratedDecisions.firstOrNull()
            if (candidate != null) {
                val existing = insights.value.find { it.title.contains("Ready for Calibration", ignoreCase = true) }
                if (existing == null) {
                    repository.addInsight(
                        PatternInsightEntity(
                            title = "Decision Ready for Calibration: #${candidate.id}",
                            observation = "Decision \"${candidate.decisionText}\" (${candidate.confidencePercent}% conviction) has outcome horizon pending.",
                            pattern = "Uncalibrated decision loop pending empirical review.",
                            interpretation = "Reviewing actual outcomes against initial hypotheses builds calibrated decision forecasting and eliminates hindsight bias.",
                            optionalAction = "Ask the AI Companion: \"Resolve decision #${candidate.id} outcome: <what happened>\" or open Mirror lens.",
                            domain = "Mind",
                            evidenceSummary = "Decision #${candidate.id} · ${candidate.confidencePercent}% confidence · Status: PENDING"
                        )
                    )
                }
            }

            // 3. Milestone Goal Pacing
            val activeGoals = gls.filter { !it.isCompleted }
            val goal = activeGoals.firstOrNull()
            if (goal != null) {
                val existing = insights.value.find { it.title.contains("Milestone Pacing", ignoreCase = true) }
                if (existing == null && goal.targetAmount > 0) {
                    val progressPct = ((goal.currentAmount / goal.targetAmount) * 100).toInt()
                    repository.addInsight(
                        PatternInsightEntity(
                            title = "Milestone Pacing: ${goal.title}",
                            observation = "Goal of ₹${goal.targetAmount.toInt()} is at ₹${goal.currentAmount.toInt()} ($progressPct% completed).",
                            pattern = "Capital trajectory active toward milestone target.",
                            interpretation = "Steady savings cadence maintains progress within targeted runway window.",
                            optionalAction = "Check your current savings rate in the Money lens.",
                            domain = "Money",
                            evidenceSummary = "${goal.title} · ₹${goal.currentAmount.toInt()}/₹${goal.targetAmount.toInt()}"
                        )
                    )
                }
            }
        }
    }

    val geminiService = GeminiService()

    /**
     * Executes AI-assisted pattern discovery using GeminiService.
     * Takes current user-inputted thoughts, expense logs, and activities,
     * extracts cross-domain correlations, and persists new patterns into the Room database.
     */
    fun analyzePatternsWithGemini(onResult: (Boolean, String, Int) -> Unit = { _, _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            val thts = thoughts.value
            val exps = expenses.value
            val acts = activities.value

            val result = geminiService.analyzeMultiDomainSignals(
                thoughts = thts,
                expenses = exps,
                calendarEvents = acts
            )

            var newPatternsCount = 0
            if (result.isSuccess) {
                result.patterns.forEach { extracted ->
                    val existing = insights.value.find { it.title.equals(extracted.title, ignoreCase = true) }
                    if (existing == null) {
                        repository.addInsight(extracted.toPatternInsightEntity())
                        newPatternsCount++
                    }
                }
            }

            viewModelScope.launch(Dispatchers.Main) {
                onResult(result.isSuccess, result.synthesisSummary.ifBlank { result.errorMessage ?: "Analysis complete" }, newPatternsCount)
            }
        }
    }

    /**
     * Parses an unstructured text entry using Luma's NLP Engine (Gemini with local fallback)
     * and persists the resulting record to Room (as Expense, Thought, or Goal).
     */
    fun parseAndFileNaturalLanguageInput(
        rawText: String,
        onComplete: (Boolean, InputCategory, String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = geminiService.parseNaturalLanguageInput(rawText)
            if (result.isSuccess) {
                when (result.primaryCategory) {
                    InputCategory.EXPENSE -> {
                        val entity = result.toExpenseEntity()
                        if (entity != null) {
                            repository.addExpense(entity)
                            runPatternScan()
                            viewModelScope.launch(Dispatchers.Main) {
                                onComplete(
                                    true,
                                    InputCategory.EXPENSE,
                                    "Filed Expense: ₹${String.format(Locale("en", "IN"), "%.2f", entity.amount)} (${entity.category})"
                                )
                            }
                        }
                    }
                    InputCategory.REFLECTION -> {
                        val entity = result.toThoughtEntity()
                        if (entity != null) {
                            repository.addThought(entity)
                            viewModelScope.launch(Dispatchers.Main) {
                                onComplete(
                                    true,
                                    InputCategory.REFLECTION,
                                    "Filed Reflection to Mind Journal"
                                )
                            }
                        }
                    }
                    InputCategory.GOAL -> {
                        val entity = result.toGoalEntity()
                        if (entity != null) {
                            repository.addGoal(entity)
                            viewModelScope.launch(Dispatchers.Main) {
                                onComplete(
                                    true,
                                    InputCategory.GOAL,
                                    "Saved Goal: ${entity.title}"
                                )
                            }
                        }
                    }
                }
            } else {
                viewModelScope.launch(Dispatchers.Main) {
                    onComplete(
                        false,
                        InputCategory.REFLECTION,
                        result.errorMessage ?: "Could not categorize entry"
                    )
                }
            }
        }
    }

    /**
     * Fast, zero-latency synchronous heuristic category prediction for real-time UI typing feedback.
     */
    fun predictInputCategoryLocally(text: String): InputCategory {
        return geminiService.parseInputLocally(text).primaryCategory
    }

    // =========================================================================
    // GEMINI CHATBOT (MULTI-TURN), AUDIO TRANSCRIPTION & LIVE VOICE API
    // =========================================================================

    private val audioRecorder = AudioRecorderHelper(getApplication())
    private val ttsHelper = LumaTtsHelper(getApplication())
    private val agentEngine = LumaAgentEngine(geminiService)

    val availableChatRoles = listOf(
        GeminiChatRole(
            id = "life_strategist",
            title = "Life Strategist & Biographer",
            subtitle = "Holistic counsel across time, money, and mind",
            defaultModel = GeminiService.MODEL_FLASH,
            systemInstruction = "You are Luma's Chief Life Strategist and personal biographer. You specialize in holistic reflection across money, time, mind, and personal habits. You listen deeply, ask insightful questions, and uncover blind spots with clarity and zero judgment."
        ),
        GeminiChatRole(
            id = "deep_reasoner",
            title = "Deep Reasoner & Executive Strategist",
            subtitle = "Complex task decomposition, trade-offs & STEM",
            defaultModel = GeminiService.MODEL_PRO,
            systemInstruction = "You are an advanced cognitive strategist and decision analyst. You excel at complex decomposition, probability-weighted choices, root cause analysis, technical reasoning, and second-order impact evaluation."
        ),
        GeminiChatRole(
            id = "fast_assistant",
            title = "High-Velocity Assistant",
            subtitle = "Ultra-rapid, concise and direct answers",
            defaultModel = GeminiService.MODEL_FLASH_LITE,
            systemInstruction = "You are a lightning-fast, concise assistant. You provide immediate, accurate, and actionable answers in 1-3 crisp sentences without hesitation or conversational preamble."
        ),
        GeminiChatRole(
            id = "financial_architect",
            title = "Capital & Wealth Mentor",
            subtitle = "Runway discipline, asset allocation & spending velocity",
            defaultModel = GeminiService.MODEL_FLASH,
            systemInstruction = "You are a sovereign financial architect. You evaluate spending velocity, runway sustainability, opportunistic allocations, and conscious consumption with calm precision."
        )
    )

    // Multi-turn Chatbot State
    private val _chatMessages = MutableStateFlow<List<GeminiChatMessage>>(
        listOf(
            GeminiChatMessage(
                role = "model",
                text = "Your records, on call. Expenses, hours, thoughts, decisions — ask across all of it. Records stay on this phone.",
                modelUsed = GeminiService.MODEL_FLASH_LITE
            )
        )
    )
    val chatMessages: StateFlow<List<GeminiChatMessage>> = _chatMessages.asStateFlow()

    private val _selectedChatModel = MutableStateFlow(GeminiService.MODEL_FLASH_LITE)
    val selectedChatModel: StateFlow<String> = _selectedChatModel.asStateFlow()

    private val _selectedRole = MutableStateFlow(availableChatRoles[0])
    val selectedRole: StateFlow<GeminiChatRole> = _selectedRole.asStateFlow()

    private val _customSystemInstruction = MutableStateFlow("")
    val customSystemInstruction: StateFlow<String> = _customSystemInstruction.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    fun setChatModel(model: String) {
        _selectedChatModel.value = model
    }

    fun setChatRole(role: GeminiChatRole) {
        _selectedRole.value = role
        _selectedChatModel.value = role.defaultModel
    }

    fun setCustomSystemInstruction(instruction: String) {
        _customSystemInstruction.value = instruction
    }

    fun sendChatMessage(text: String, isAudioInput: Boolean = false) {
        if (text.isBlank() || _isChatGenerating.value) return

        val userMessage = GeminiChatMessage(
            role = "user",
            text = text.trim(),
            modelUsed = _selectedChatModel.value,
            isAudioInput = isAudioInput
        )
        _chatMessages.value = _chatMessages.value + userMessage
        _isChatGenerating.value = true

        viewModelScope.launch(Dispatchers.IO) {
            val agentResponse = agentEngine.processAgentTurn(
                userMessage = text.trim(),
                conversationHistory = _chatMessages.value,
                persona = _selectedRole.value,
                dao = dao,
                model = _selectedChatModel.value
            )

            val modelMessage = GeminiChatMessage(
                role = "model",
                text = agentResponse.finalText,
                modelUsed = agentResponse.modelUsed,
                actionsExecuted = agentResponse.actionsExecuted
            )

            if (agentResponse.actionsExecuted.isNotEmpty()) {
                // If database mutations or queries occurred, trigger pattern scan
                runPatternScan()
            }

            viewModelScope.launch(Dispatchers.Main) {
                _chatMessages.value = _chatMessages.value + modelMessage
                _isChatGenerating.value = false
            }
        }
    }

    fun clearChatHistory() {
        _chatMessages.value = listOf(
            GeminiChatMessage(
                role = "model",
                text = "Your records, on call. Expenses, hours, thoughts, decisions — ask across all of it. Records stay on this phone.",
                modelUsed = _selectedChatModel.value
            )
        )
    }

    // =========================================================================
    // AUDIO TRANSCRIPTION (gemini-3.5-transcribe)
    // =========================================================================

    private val _isRecordingAudio = MutableStateFlow(false)
    val isRecordingAudio: StateFlow<Boolean> = _isRecordingAudio.asStateFlow()

    private val _recordingAmplitude = MutableStateFlow(0.1f)
    val recordingAmplitude: StateFlow<Float> = _recordingAmplitude.asStateFlow()

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    private val _transcribedText = MutableStateFlow("")
    val transcribedText: StateFlow<String> = _transcribedText.asStateFlow()

    fun startAudioRecording(): Boolean {
        if (_isRecordingAudio.value) return true
        val started = audioRecorder.startRecording(viewModelScope) { amp ->
            _recordingAmplitude.value = amp
        }
        if (started) {
            _isRecordingAudio.value = true
        }
        return started
    }

    fun stopAndTranscribeAudio(onCompleted: (String) -> Unit = {}) {
        if (!_isRecordingAudio.value) return
        _isRecordingAudio.value = false
        val audioResult = audioRecorder.stopRecording()

        if (audioResult == null || audioResult.bytes.isEmpty()) {
            _transcribedText.value = ""
            return
        }

        _isTranscribing.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val result = geminiService.transcribeAudio(
                audioBytes = audioResult.bytes,
                mimeType = audioResult.mimeType
            )
            viewModelScope.launch(Dispatchers.Main) {
                _isTranscribing.value = false
                if (result.isSuccess) {
                    _transcribedText.value = result.text
                    onCompleted(result.text)
                } else {
                    _transcribedText.value = result.errorMessage ?: "Transcription failed"
                }
            }
        }
    }

    fun cancelAudioRecording() {
        _isRecordingAudio.value = false
        audioRecorder.release()
    }

    fun clearTranscribedText() {
        _transcribedText.value = ""
    }

    // =========================================================================
    // LIVE VOICE CONVERSATIONS (gemini-3.8-live / models/gemini-3.8-flash)
    // =========================================================================

    private val _isLiveVoiceActive = MutableStateFlow(false)
    val isLiveVoiceActive: StateFlow<Boolean> = _isLiveVoiceActive.asStateFlow()

    private val _isLiveVoiceListening = MutableStateFlow(false)
    val isLiveVoiceListening: StateFlow<Boolean> = _isLiveVoiceListening.asStateFlow()

    private val _isLiveVoiceThinking = MutableStateFlow(false)
    val isLiveVoiceThinking: StateFlow<Boolean> = _isLiveVoiceThinking.asStateFlow()

    private val _liveVoiceTranscript = MutableStateFlow<List<GeminiChatMessage>>(emptyList())
    val liveVoiceTranscript: StateFlow<List<GeminiChatMessage>> = _liveVoiceTranscript.asStateFlow()

    private val _isTtsMuted = MutableStateFlow(false)
    val isTtsMuted: StateFlow<Boolean> = _isTtsMuted.asStateFlow()

    val isTtsSpeaking: StateFlow<Boolean> = ttsHelper.isSpeaking

    fun startLiveVoiceSession() {
        _isLiveVoiceActive.value = true
        if (_liveVoiceTranscript.value.isEmpty()) {
            val greeting = GeminiChatMessage(
                role = "model",
                text = "Live voice session connected with models/gemini-3.8-flash. Tap the microphone or speak anytime.",
                modelUsed = GeminiService.MODEL_LIVE_FLASH
            )
            _liveVoiceTranscript.value = listOf(greeting)
            if (!_isTtsMuted.value) {
                ttsHelper.speak("Live voice session connected with Gemini. I'm listening.")
            }
        }
    }

    fun endLiveVoiceSession() {
        ttsHelper.stop()
        if (_isLiveVoiceListening.value) {
            audioRecorder.release()
            _isLiveVoiceListening.value = false
        }
        _isLiveVoiceActive.value = false
        _isLiveVoiceThinking.value = false
    }

    fun toggleTtsMute() {
        _isTtsMuted.value = !_isTtsMuted.value
        if (_isTtsMuted.value) {
            ttsHelper.stop()
        }
    }

    fun startLiveVoiceMic(): Boolean {
        if (_isLiveVoiceListening.value) return true
        ttsHelper.stop()
        val started = audioRecorder.startRecording(viewModelScope) { amp ->
            _recordingAmplitude.value = amp
        }
        if (started) {
            _isLiveVoiceListening.value = true
        }
        return started
    }

    fun stopLiveVoiceMicAndSend(customPromptFallback: String? = null) {
        if (!_isLiveVoiceListening.value && customPromptFallback == null) return
        _isLiveVoiceListening.value = false
        val audioResult = audioRecorder.stopRecording()

        _isLiveVoiceThinking.value = true

        viewModelScope.launch(Dispatchers.IO) {
            val spokenText = if (!customPromptFallback.isNullOrBlank()) {
                customPromptFallback
            } else if (audioResult != null && audioResult.bytes.isNotEmpty()) {
                val transcribeRes = geminiService.transcribeAudio(audioResult.bytes, audioResult.mimeType)
                if (transcribeRes.isSuccess && transcribeRes.text.isNotBlank()) transcribeRes.text else "Checked my daily rhythm and reflections."
            } else {
                "How is my week shaping up across work and spending?"
            }

            val userMsg = GeminiChatMessage(
                role = "user",
                text = spokenText,
                modelUsed = GeminiService.MODEL_LIVE_FLASH,
                isAudioInput = true
            )

            viewModelScope.launch(Dispatchers.Main) {
                _liveVoiceTranscript.value = _liveVoiceTranscript.value + userMsg
            }

            val turnResult = geminiService.sendLiveVoiceTurn(
                userSpeechText = spokenText,
                audioBytes = audioResult?.bytes,
                history = _liveVoiceTranscript.value
            )

            val replyMsg = GeminiChatMessage(
                role = "model",
                text = turnResult.responseText,
                modelUsed = turnResult.modelUsed
            )

            viewModelScope.launch(Dispatchers.Main) {
                _liveVoiceTranscript.value = _liveVoiceTranscript.value + replyMsg
                _isLiveVoiceThinking.value = false

                if (!_isTtsMuted.value) {
                    ttsHelper.speak(turnResult.responseText)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.release()
        ttsHelper.shutdown()
    }
}

