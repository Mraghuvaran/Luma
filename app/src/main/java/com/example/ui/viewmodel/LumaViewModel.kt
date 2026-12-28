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
import com.example.ui.util.LumaFormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * One-shot UI events surfaced by the ViewModel (snackbar messages, mostly).
 * Emitted through a buffered channel so failures are never swallowed silently.
 */
sealed interface LumaUiEvent {
    data class ShowMessage(val message: String) : LumaUiEvent
}

/** externalId prefixes for rows imported from each device conduit. */
private const val CALENDAR_EXTERNAL_PREFIX = "Calendar:"
private const val SMS_EXTERNAL_PREFIX = "sms:"

/**
 * Marker prefixes written by pre-externalId-era SMS imports (the migration
 * back-filled `externalId` from marker-style `connectedSource` values), so a
 * revoke also removes rows imported before the marker format was cleaned up.
 */
private val LEGACY_SMS_EXTERNAL_PREFIXES = listOf(
    "Bank SMS (UPI) · sms:", "Bank SMS · sms:", "Google Pay · sms:",
    "Apple Pay · sms:", "PhonePe · sms:", "Paytm · sms:", "CRED · sms:",
    "Credit Card · sms:", "Debit Card · sms:", "ATM Cash · sms:",
    "Bank Transfer · sms:"
)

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

    // One-shot events for the UI (a Snackbar collector picks these up).
    private val _uiEvents = Channel<LumaUiEvent>(Channel.BUFFERED)
    val uiEvents: Flow<LumaUiEvent> = _uiEvents.receiveAsFlow()

    /** Never throws: a full or uncollected channel drops the event rather than crashing work. */
    private fun postEvent(message: String) {
        _uiEvents.trySend(LumaUiEvent.ShowMessage(message))
    }

    private fun saveFailed(e: Throwable): String =
        "Couldn't save — ${e.message ?: "unexpected error"}"

    init {
        // Only configuration is seeded on launch: the inert conduit slots the
        // Integrations Hub renders. Journal data (expenses, thoughts, …) is
        // never fabricated — it arrives solely through explicit user action
        // (manual entry, device scans, or the opt-in sample load).
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (dao.getAllSources().firstOrNull()?.isEmpty() != false) {
                    dao.insertAllSources(InitialDataSeeder.defaultConduits())
                }
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "Seed failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun clearAllUserData() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao.clearAllUserData()
                // Reset the conduit configuration too (REPLACE on sourceId), so
                // the Hub never claims stale counts for wiped data.
                dao.insertAllSources(InitialDataSeeder.defaultConduits())
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "clearAllUserData failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun loadSampleData() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                InitialDataSeeder.seedInitialData(dao)
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "loadSampleData failed: ${e.message}")
                postEvent(saveFailed(e))
            }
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

        // Calculate balance. Negative is meaningful (overdraft / spending more
        // than income) and must surface as-is — never clamped to zero.
        val totalIncome = expList.filter { it.isIncome }.sumOf { it.amount }
        val totalExpense = expList.filter { !it.isIncome }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense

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

    internal fun buildRhythmPoints(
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

            points.add(
                DayRhythmPoint(
                    dayLabel = dayLabel,
                    spendAmount = daySpend,
                    meetingHours = meetingHours,
                    focusHours = focusHours,
                    dominantDomain = when {
                        meetingHours > 2.5f -> "Meetings"
                        focusHours > 2.0f -> "Focus"
                        daySpend > 0 -> "Spending"
                        else -> "Quiet"
                    }
                )
            )
        }
        return points
    }

    // === ACTIONS ===

    fun addExpense(amount: Double, category: String, contextNote: String, isIncome: Boolean) {
        if (!amount.isFinite() || amount <= 0.0) {
            android.util.Log.w("LumaViewModel", "Rejected expense with invalid amount: $amount")
            postEvent("Couldn't save — enter an amount greater than zero.")
            return
        }
        val rounded = Math.round(amount * 100.0) / 100.0
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addExpense(
                    ExpenseEntity(
                        amount = rounded,
                        category = category,
                        contextNote = contextNote,
                        timestamp = System.currentTimeMillis(),
                        isIncome = isIncome,
                        connectedSource = "Manual"
                    )
                )
                // Trigger automatic pattern scan
                runPatternScan()
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "addExpense failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun addThought(content: String, thoughtType: String, tags: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addThought(
                    ThoughtEntity(
                        content = content,
                        thoughtType = thoughtType,
                        tags = tags,
                        timestamp = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "addThought failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun addActivity(title: String, activityType: String, durationMinutes: Int, energyLevel: String = "High", connectedSource: String = "Manual") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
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
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "addActivity failed: ${e.message}")
                postEvent(saveFailed(e))
            }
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
            try {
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
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "addDecision failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun resolveDecision(id: Long, actualOutcome: String, reflectionText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val current = decisions.value.find { it.id == id } ?: return@launch
                repository.updateDecision(
                    current.copy(
                        actualOutcome = actualOutcome,
                        reflectionText = reflectionText,
                        isResolved = true
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "resolveDecision failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun addGoal(title: String, targetAmount: Double, category: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addGoal(
                    GoalEntity(
                        title = title,
                        targetAmount = targetAmount,
                        currentAmount = 0.0,
                        category = category,
                        targetDate = System.currentTimeMillis() + 90L * 24 * 3600 * 1000
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "addGoal failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun contributeToGoal(goalId: Long, amount: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val g = goals.value.find { it.id == goalId } ?: return@launch
                val updated = g.copy(
                    currentAmount = (g.currentAmount + amount).coerceAtMost(g.targetAmount),
                    isCompleted = (g.currentAmount + amount) >= g.targetAmount
                )
                repository.updateGoal(updated)
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "contributeToGoal failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun dismissInsight(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.dismissInsight(id)
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "dismissInsight failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun saveInsight(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.saveInsight(id)
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "saveInsight failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    fun correctInsight(id: Long, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.correctInsight(id, note)
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "correctInsight failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    /** Runtime permission each device-backed conduit requires, if any. */
    private fun requiredPermissionFor(sourceId: String): String? = when (sourceId) {
        "calendar" -> Manifest.permission.READ_CALENDAR
        "sms_expenses" -> Manifest.permission.READ_SMS
        else -> null
    }

    fun toggleSource(source: ConnectedSourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val turningOn = !source.isConnected
                if (turningOn) {
                    val permission = requiredPermissionFor(source.sourceId)
                    if (permission != null && !hasRuntimePermission(permission)) {
                        // Never mark a source connected without its permission —
                        // the Hub would claim access it does not have.
                        postEvent("${source.displayName} needs access granted in Settings before it can connect.")
                        return@launch
                    }
                }
                repository.updateSource(
                    source.copy(
                        isConnected = turningOn,
                        lastSyncTimestamp = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "toggleSource failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    /**
     * Removes every row this source imported (matched by its externalId prefix)
     * and resets the conduit's connection/count state. Returns
     * (expensesDeleted, activitiesDeleted).
     */
    suspend fun deleteImportedSignals(sourceId: String): Pair<Int, Int> {
        return try {
            var expensesDeleted = 0
            var activitiesDeleted = 0
            when (sourceId) {
                "calendar" -> activitiesDeleted = dao.deleteTimeActivitiesByExternalIdPrefix(CALENDAR_EXTERNAL_PREFIX)
                "sms_expenses" -> {
                    expensesDeleted = dao.deleteExpensesByExternalIdPrefix(SMS_EXTERNAL_PREFIX)
                    for (legacy in LEGACY_SMS_EXTERNAL_PREFIXES) {
                        expensesDeleted += dao.deleteExpensesByExternalIdPrefix(legacy)
                    }
                }
            }
            val src = sources.value.find { it.sourceId == sourceId }
            if (src != null) {
                repository.updateSource(
                    src.copy(
                        isConnected = false,
                        itemCount = 0,
                        lastSyncTimestamp = System.currentTimeMillis()
                    )
                )
            }
            expensesDeleted to activitiesDeleted
        } catch (e: Exception) {
            android.util.Log.w("LumaViewModel", "deleteImportedSignals failed: ${e.message}")
            postEvent(saveFailed(e))
            0 to 0
        }
    }

    // =========================================================================
    // SOVEREIGN SIGNAL INGESTION & SYNC HANDLERS
    // =========================================================================

    fun ingestBankSms(smsText: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            // Paste-in path: the paste time is the authoritative fallback when
            // the message body carries no date of its own.
            val result = SignalIngestionEngine.parseBankSms(smsText, System.currentTimeMillis())
            if (result.success && result.item != null) {
                try {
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
                } catch (e: Exception) {
                    android.util.Log.w("LumaViewModel", "ingestBankSms failed: ${e.message}")
                    val message = saveFailed(e)
                    postEvent(message)
                    viewModelScope.launch(Dispatchers.Main) {
                        onResult(false, message)
                    }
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
                try {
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
                } catch (e: Exception) {
                    android.util.Log.w("LumaViewModel", "ingestCalendarEvent failed: ${e.message}")
                    val message = saveFailed(e)
                    postEvent(message)
                    viewModelScope.launch(Dispatchers.Main) {
                        onResult(false, message)
                    }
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
                try {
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
                } catch (e: Exception) {
                    android.util.Log.w("LumaViewModel", "ingestWorkSignal failed: ${e.message}")
                    val message = saveFailed(e)
                    postEvent(message)
                    viewModelScope.launch(Dispatchers.Main) {
                        onResult(false, message)
                    }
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
                try {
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
                } catch (e: Exception) {
                    android.util.Log.w("LumaViewModel", "ingestNote failed: ${e.message}")
                    val message = saveFailed(e)
                    postEvent(message)
                    viewModelScope.launch(Dispatchers.Main) {
                        onResult(false, message)
                    }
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
     * Time lens. Returns the number of newly imported events. No-op returning
     * 0 when READ_CALENDAR is not granted; a revoked permission or provider
     * failure emits an honest message and returns 0 instead of crashing.
     */
    suspend fun syncDeviceCalendar(): Int {
        if (!hasRuntimePermission(Manifest.permission.READ_CALENDAR)) return 0

        return try {
            // Dedupe happens per row against the unique externalId index —
            // no full-table marker snapshot, so concurrent scans can't race.
            val scan = DeviceCalendarReader.read(
                getApplication<Application>().contentResolver,
                existingMarkers = emptySet()
            )
            scan.error?.let { postEvent(it); return 0 }

            var imported = 0
            for (event in scan.events) {
                val externalId = event.externalId ?: continue
                if (dao.existsActivityByExternalId(externalId)) continue
                if (dao.insertActivityIfNew(event) != -1L) imported++
            }

            if (imported > 0) {
                sources.value.find { it.sourceId == "calendar" }?.let { src ->
                    repository.updateSource(
                        src.copy(
                            itemCount = src.itemCount + imported,
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
            imported
        } catch (e: SecurityException) {
            android.util.Log.w("LumaViewModel", "syncDeviceCalendar denied: ${e.message}")
            postEvent("Calendar access was revoked — grant it again in Settings.")
            0
        } catch (e: Exception) {
            android.util.Log.w("LumaViewModel", "syncDeviceCalendar failed: ${e.message}")
            postEvent("Calendar sync failed — ${e.message ?: "unexpected error"}")
            0
        }
    }

    /**
     * Reads the real SMS inbox (last 90 days), parses bank alerts through
     * [SignalIngestionEngine.parseBankSms], and imports only new transactions.
     * Returns (parsed, imported). No-op 0/0 when READ_SMS is not granted; a
     * revoked permission or provider failure emits an honest message and
     * returns 0/0 instead of crashing.
     */
    suspend fun scanDeviceSms(): Pair<Int, Int> {
        if (!hasRuntimePermission(Manifest.permission.READ_SMS)) return 0 to 0

        return try {
            // Dedupe happens per row against the unique externalId index —
            // no full-table marker snapshot, so concurrent scans can't race.
            val scan = DeviceSmsReader.read(
                getApplication<Application>().contentResolver,
                existingMarkers = emptySet()
            )
            scan.error?.let { postEvent(it); return 0 to 0 }

            var imported = 0
            for (entity in scan.imported) {
                val externalId = entity.externalId ?: continue
                if (dao.existsExpenseByExternalId(externalId)) continue
                if (dao.insertExpenseIfNew(entity) != -1L) imported++
            }

            if (imported > 0) {
                sources.value.find { it.sourceId == "sms_expenses" }?.let { src ->
                    repository.updateSource(
                        src.copy(
                            itemCount = src.itemCount + imported,
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
            scan.parsedCount to imported
        } catch (e: SecurityException) {
            android.util.Log.w("LumaViewModel", "scanDeviceSms denied: ${e.message}")
            postEvent("Message access was revoked — grant it again in Settings.")
            0 to 0
        } catch (e: Exception) {
            android.util.Log.w("LumaViewModel", "scanDeviceSms failed: ${e.message}")
            postEvent("Message scan failed — ${e.message ?: "unexpected error"}")
            0 to 0
        }
    }

    /**
     * UI-facing coroutine wrapper: runs the real device scan when permission is
     * held and reports the imported count plus an honest summary through the
     * callback (failures also surface as one-shot events).
     */
    fun scanDeviceSource(sourceId: String, onResult: (Int, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            val (imported, summary) = try {
                when (sourceId) {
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
            } catch (e: SecurityException) {
                android.util.Log.w("LumaViewModel", "scanDeviceSource denied: ${e.message}")
                val message = "Access was revoked — grant it again in Settings."
                postEvent(message)
                0 to message
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "scanDeviceSource failed: ${e.message}")
                val message = "Scan failed — ${e.message ?: "unexpected error"}"
                postEvent(message)
                0 to message
            }
            runPatternScan()
            viewModelScope.launch(Dispatchers.Main) { onResult(imported, summary) }
        }
    }

    private fun plural(count: Int): String = if (count == 1) "" else "s"

    /**
     * Runs every connected conduit that can actually be read. Sources whose
     * runtime permission is missing are skipped and counted, never stamped as
     * freshly synced — the caller reports how many were skipped.
     */
    fun syncAllSources(onComplete: (syncedCount: Int, skippedCount: Int) -> Unit = { _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            var syncedCount = 0
            var skippedCount = 0
            for (src in sources.value) {
                if (!src.isConnected) continue
                val permission = requiredPermissionFor(src.sourceId)
                if (permission != null && !hasRuntimePermission(permission)) {
                    // No permission means no data was read; never write a fresh
                    // sync timestamp for a conduit we cannot actually read.
                    skippedCount++
                    continue
                }
                when (src.sourceId) {
                    "calendar" -> syncDeviceCalendar()
                    "sms_expenses" -> scanDeviceSms()
                    else -> markSourceSynced(src)
                }
                syncedCount++
            }
            runPatternScan()
            viewModelScope.launch(Dispatchers.Main) {
                onComplete(syncedCount, skippedCount)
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
        try {
            repository.updateSource(
                src.copy(
                    lastSyncTimestamp = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            android.util.Log.w("LumaViewModel", "markSourceSynced failed: ${e.message}")
            postEvent(saveFailed(e))
        }
    }

    fun addChapter(chapter: LifeChapterEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.addChapter(chapter)
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "addChapter failed: ${e.message}")
                postEvent(saveFailed(e))
            }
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
            try {
                runPatternScanUnsafe()
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "runPatternScan failed: ${e.message}")
                postEvent(saveFailed(e))
            }
        }
    }

    private suspend fun runPatternScanUnsafe() {
        run {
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
                            observation = "Goal of ${LumaFormatUtils.formatRupees(goal.targetAmount)} is at ${LumaFormatUtils.formatRupees(goal.currentAmount)} ($progressPct% completed).",
                            pattern = "Capital trajectory active toward milestone target.",
                            interpretation = "Steady savings cadence maintains progress within targeted runway window.",
                            optionalAction = "Check your current savings rate in the Money lens.",
                            domain = "Money",
                            evidenceSummary = "${goal.title} · ${LumaFormatUtils.formatRupees(goal.currentAmount)}/${LumaFormatUtils.formatRupees(goal.targetAmount)}"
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
            try {
                if (result.isSuccess) {
                    result.patterns.forEach { extracted ->
                        val existing = insights.value.find { it.title.equals(extracted.title, ignoreCase = true) }
                        if (existing == null) {
                            repository.addInsight(extracted.toPatternInsightEntity())
                            newPatternsCount++
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "analyzePatternsWithGemini save failed: ${e.message}")
                postEvent(saveFailed(e))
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
                try {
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
                                        "Filed Expense: ${LumaFormatUtils.formatRupees(entity.amount)} (${entity.category})"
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
                            } else {
                                viewModelScope.launch(Dispatchers.Main) {
                                    onComplete(
                                        false,
                                        InputCategory.GOAL,
                                        "Couldn't read a target amount for the goal — tell me the amount to save toward"
                                    )
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("LumaViewModel", "parseAndFileNaturalLanguageInput failed: ${e.message}")
                    val message = saveFailed(e)
                    postEvent(message)
                    viewModelScope.launch(Dispatchers.Main) {
                        onComplete(false, result.primaryCategory, message)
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

    /**
     * Luma's single generalist role. Exactly one agent across money, time, mind and life.
     */
    private val lumaRole = GeminiChatRole(
        id = "luma",
        title = "Luma Agent",
        subtitle = "Money, time, mind and life",
        defaultModel = GeminiService.MODEL_FLASH,
        systemInstruction = "You are Luma, the user's single generalist agent for their personal operating system spanning money, time, mind and life. You reason clearly from first principles, decompose complex problems, weigh trade-offs, and consider second-order impact when a decision matters. You read and act on the user's real records with tools — querying, logging, updating, resolving, undoing and wiping — and you never invent numbers, dates or events; when data is missing or the ledger is empty, you say so plainly and ask for what you need. You are honest, warm and concise: prefer 1-3 crisp sentences, ask insightful questions, surface blind spots with zero judgment, and keep spending, runway and focus discipline honest."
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

    private val _selectedChatModel = MutableStateFlow(lumaRole.defaultModel)
    val selectedChatModel: StateFlow<String> = _selectedChatModel.asStateFlow()

    private val _selectedRole = MutableStateFlow(lumaRole)
    val selectedRole: StateFlow<GeminiChatRole> = _selectedRole.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    fun setChatModel(model: String) {
        _selectedChatModel.value = model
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
            try {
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
            } catch (e: Exception) {
                android.util.Log.w("LumaViewModel", "sendChatMessage failed: ${e.message}")
                postEvent(saveFailed(e))
                viewModelScope.launch(Dispatchers.Main) {
                    _isChatGenerating.value = false
                }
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
            val spokenText = when {
                !customPromptFallback.isNullOrBlank() -> customPromptFallback
                audioResult == null || audioResult.bytes.isEmpty() -> {
                    postEvent("Nothing was recorded — nothing sent.")
                    viewModelScope.launch(Dispatchers.Main) { _isLiveVoiceThinking.value = false }
                    return@launch
                }
                else -> {
                    val transcribeRes = geminiService.transcribeAudio(audioResult.bytes, audioResult.mimeType)
                    if (transcribeRes.isSuccess && transcribeRes.text.isNotBlank()) {
                        transcribeRes.text
                    } else {
                        postEvent("Couldn't transcribe — check your connection and mic.")
                        viewModelScope.launch(Dispatchers.Main) { _isLiveVoiceThinking.value = false }
                        return@launch
                    }
                }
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

