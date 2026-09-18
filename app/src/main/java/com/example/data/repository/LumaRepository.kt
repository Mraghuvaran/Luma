package com.example.data.repository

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

class LumaRepository(private val dao: LumaDao) {

    // Expenses
    val allExpenses: Flow<List<ExpenseEntity>> = dao.getAllExpenses()
    fun getRecentExpenses(limit: Int = 10): Flow<List<ExpenseEntity>> = dao.getRecentExpenses(limit)
    suspend fun getExpenseById(id: Long) = dao.getExpenseById(id)
    suspend fun addExpense(expense: ExpenseEntity) = dao.insertExpense(expense)
    suspend fun deleteExpense(expense: ExpenseEntity) = dao.deleteExpense(expense)
    suspend fun deleteExpenseById(id: Long) = dao.deleteExpenseById(id)

    // Time Activities
    val allActivities: Flow<List<TimeActivityEntity>> = dao.getAllActivities()
    fun getRecentActivities(limit: Int = 10): Flow<List<TimeActivityEntity>> = dao.getRecentActivities(limit)
    suspend fun addActivity(activity: TimeActivityEntity) = dao.insertActivity(activity)

    // Thoughts
    val allThoughts: Flow<List<ThoughtEntity>> = dao.getAllThoughts()
    fun getRecentThoughts(limit: Int = 10): Flow<List<ThoughtEntity>> = dao.getRecentThoughts(limit)
    suspend fun getThoughtById(id: Long) = dao.getThoughtById(id)
    suspend fun addThought(thought: ThoughtEntity) = dao.insertThought(thought)
    suspend fun deleteThought(thought: ThoughtEntity) = dao.deleteThought(thought)
    suspend fun deleteThoughtById(id: Long) = dao.deleteThoughtById(id)

    // Goals
    val allGoals: Flow<List<GoalEntity>> = dao.getAllGoals()
    suspend fun getGoalById(id: Long) = dao.getGoalById(id)
    suspend fun addGoal(goal: GoalEntity) = dao.insertGoal(goal)
    suspend fun updateGoal(goal: GoalEntity) = dao.updateGoal(goal)
    suspend fun deleteGoalById(id: Long) = dao.deleteGoalById(id)

    // Decisions
    val allDecisions: Flow<List<DecisionEntity>> = dao.getAllDecisions()
    suspend fun getDecisionById(id: Long) = dao.getDecisionById(id)
    suspend fun addDecision(decision: DecisionEntity) = dao.insertDecision(decision)
    suspend fun updateDecision(decision: DecisionEntity) = dao.updateDecision(decision)
    suspend fun deleteDecisionById(id: Long) = dao.deleteDecisionById(id)

    // Pattern Insights
    val visibleInsights: Flow<List<PatternInsightEntity>> = dao.getVisibleInsights()
    val allInsights: Flow<List<PatternInsightEntity>> = dao.getAllInsights()
    fun getActiveInsightsFast(limit: Int = 5): Flow<List<PatternInsightEntity>> = dao.getActiveInsightsFast(limit)
    suspend fun addInsight(insight: PatternInsightEntity) = dao.insertInsight(insight)
    suspend fun dismissInsight(id: Long) = dao.updateInsightStatus(id, "DISMISSED")
    suspend fun saveInsight(id: Long) = dao.updateInsightStatus(id, "SAVED")
    suspend fun correctInsight(id: Long, note: String) = dao.correctInsight(id, note)

    // Daily Patterns (High-speed dashboard retrieval)
    val latestDailyPattern: Flow<DailyPatternEntity?> = dao.getLatestDailyPattern()
    val recentDailyPatterns: Flow<List<DailyPatternEntity>> = dao.getRecentDailyPatterns(7)
    fun getRecentDailyPatterns(limit: Int = 7): Flow<List<DailyPatternEntity>> = dao.getRecentDailyPatterns(limit)
    suspend fun getDailyPatternByDate(dateKey: String): DailyPatternEntity? = dao.getDailyPatternByDate(dateKey)
    suspend fun saveDailyPattern(pattern: DailyPatternEntity) = dao.insertDailyPattern(pattern)

    // Connected Sources
    val allSources: Flow<List<ConnectedSourceEntity>> = dao.getAllSources()
    suspend fun updateSource(source: ConnectedSourceEntity) = dao.updateSource(source)

    // Chapters
    val allChapters: Flow<List<LifeChapterEntity>> = dao.getAllChapters()
    suspend fun getChapterById(id: Long) = dao.getChapterById(id)
    suspend fun addChapter(chapter: LifeChapterEntity) = dao.insertChapter(chapter)
    suspend fun deleteChapterById(id: Long) = dao.deleteChapterById(id)
}
