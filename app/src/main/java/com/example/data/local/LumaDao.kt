package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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

@Dao
interface LumaDao {

    // === EXPENSES ===
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentExpenses(limit: Int = 10): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE timestamp >= :sinceTimestamp ORDER BY timestamp DESC")
    fun getExpensesSince(sinceTimestamp: Long): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllExpenses(expenses: List<ExpenseEntity>)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    // === TIME ACTIVITIES ===
    @Query("SELECT * FROM time_activities ORDER BY timestamp DESC")
    fun getAllActivities(): Flow<List<TimeActivityEntity>>

    @Query("SELECT * FROM time_activities ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentActivities(limit: Int = 10): Flow<List<TimeActivityEntity>>

    @Query("SELECT * FROM time_activities WHERE timestamp >= :sinceTimestamp ORDER BY timestamp DESC")
    fun getActivitiesSince(sinceTimestamp: Long): Flow<List<TimeActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: TimeActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllActivities(activities: List<TimeActivityEntity>)

    // === THOUGHTS ===
    @Query("SELECT * FROM thoughts ORDER BY timestamp DESC")
    fun getAllThoughts(): Flow<List<ThoughtEntity>>

    @Query("SELECT * FROM thoughts ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentThoughts(limit: Int = 10): Flow<List<ThoughtEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThought(thought: ThoughtEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllThoughts(thoughts: List<ThoughtEntity>)

    @Delete
    suspend fun deleteThought(thought: ThoughtEntity)

    // === GOALS ===
    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, targetDate ASC")
    fun getAllGoals(): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllGoals(goals: List<GoalEntity>)

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    // === DECISIONS ===
    @Query("SELECT * FROM decisions ORDER BY timestamp DESC")
    fun getAllDecisions(): Flow<List<DecisionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecision(decision: DecisionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDecisions(decisions: List<DecisionEntity>)

    @Update
    suspend fun updateDecision(decision: DecisionEntity)

    // === PATTERN INSIGHTS ("I Noticed Something") ===
    @Query("SELECT * FROM pattern_insights WHERE status != 'DISMISSED' ORDER BY timestamp DESC")
    fun getVisibleInsights(): Flow<List<PatternInsightEntity>>

    @Query("SELECT * FROM pattern_insights WHERE status = 'ACTIVE' ORDER BY timestamp DESC LIMIT :limit")
    fun getActiveInsightsFast(limit: Int = 5): Flow<List<PatternInsightEntity>>

    @Query("SELECT * FROM pattern_insights ORDER BY timestamp DESC")
    fun getAllInsights(): Flow<List<PatternInsightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInsight(insight: PatternInsightEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInsights(insights: List<PatternInsightEntity>)

    @Update
    suspend fun updateInsight(insight: PatternInsightEntity)

    @Query("UPDATE pattern_insights SET status = :newStatus WHERE id = :id")
    suspend fun updateInsightStatus(id: Long, newStatus: String)

    @Query("UPDATE pattern_insights SET status = 'CORRECTED', userCorrectionNote = :correctionNote WHERE id = :id")
    suspend fun correctInsight(id: Long, correctionNote: String)

    // === DAILY PATTERNS (High-Speed Dashboard Synthesis) ===
    @Query("SELECT * FROM daily_patterns ORDER BY timestamp DESC LIMIT 1")
    fun getLatestDailyPattern(): Flow<DailyPatternEntity?>

    @Query("SELECT * FROM daily_patterns ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentDailyPatterns(limit: Int = 7): Flow<List<DailyPatternEntity>>

    @Query("SELECT * FROM daily_patterns WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyPatternByDate(dateKey: String): DailyPatternEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyPattern(pattern: DailyPatternEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDailyPatterns(patterns: List<DailyPatternEntity>)

    // === CONNECTED SOURCES ===
    @Query("SELECT * FROM connected_sources")
    fun getAllSources(): Flow<List<ConnectedSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSources(sources: List<ConnectedSourceEntity>)

    @Update
    suspend fun updateSource(source: ConnectedSourceEntity)

    // === LIFE CHAPTERS ===
    @Query("SELECT * FROM life_chapters ORDER BY startDate DESC")
    fun getAllChapters(): Flow<List<LifeChapterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: LifeChapterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllChapters(chapters: List<LifeChapterEntity>)
}
