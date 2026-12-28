package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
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

    // === EXPENSES / MONEY ===
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentExpenses(limit: Int = 10): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE timestamp >= :sinceTimestamp ORDER BY timestamp DESC")
    fun getExpensesSince(sinceTimestamp: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE category = :category ORDER BY timestamp DESC")
    fun getExpensesByCategory(category: String): Flow<List<ExpenseEntity>>

    /**
     * Public search entry point: escapes SQL LIKE wildcards (% _ \) in [query]
     * so user input is matched literally, then delegates to [searchExpensesRaw].
     */
    fun searchExpenses(query: String): Flow<List<ExpenseEntity>> =
        searchExpensesRaw(escapeLikePattern(query))

    @Query("SELECT * FROM expenses WHERE contextNote LIKE '%' || :escapedQuery || '%' ESCAPE '\\' OR category LIKE '%' || :escapedQuery || '%' ESCAPE '\\' ORDER BY timestamp DESC")
    fun searchExpensesRaw(escapedQuery: String): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    /**
     * Conflict-safe import insert: returns -1 when a row with the same
     * externalId already exists (unique index), keeping the existing row.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExpenseIfNew(expense: ExpenseEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM expenses WHERE externalId = :externalId)")
    suspend fun existsExpenseByExternalId(externalId: String): Boolean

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

    @Query("SELECT * FROM time_activities WHERE activityType = :type ORDER BY timestamp DESC")
    fun getActivitiesByType(type: String): Flow<List<TimeActivityEntity>>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM time_activities")
    fun getTotalActivityMinutes(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: TimeActivityEntity): Long

    /**
     * Conflict-safe import insert: returns -1 when a row with the same
     * externalId already exists (unique index), keeping the existing row.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActivityIfNew(activity: TimeActivityEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM time_activities WHERE externalId = :externalId)")
    suspend fun existsActivityByExternalId(externalId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllActivities(activities: List<TimeActivityEntity>)

    // === THOUGHTS / MIND ===
    @Query("SELECT * FROM thoughts ORDER BY timestamp DESC")
    fun getAllThoughts(): Flow<List<ThoughtEntity>>

    @Query("SELECT * FROM thoughts ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentThoughts(limit: Int = 10): Flow<List<ThoughtEntity>>

    @Query("SELECT * FROM thoughts WHERE timestamp >= :sinceTimestamp ORDER BY timestamp DESC")
    fun getThoughtsSince(sinceTimestamp: Long): Flow<List<ThoughtEntity>>

    /** See [searchExpenses] — escapes LIKE wildcards before matching. */
    fun searchThoughts(query: String): Flow<List<ThoughtEntity>> =
        searchThoughtsRaw(escapeLikePattern(query))

    @Query("SELECT * FROM thoughts WHERE content LIKE '%' || :escapedQuery || '%' ESCAPE '\\' OR tags LIKE '%' || :escapedQuery || '%' ESCAPE '\\' ORDER BY timestamp DESC")
    fun searchThoughtsRaw(escapedQuery: String): Flow<List<ThoughtEntity>>

    @Query("SELECT * FROM thoughts WHERE thoughtType = :type ORDER BY timestamp DESC")
    fun getThoughtsByType(type: String): Flow<List<ThoughtEntity>>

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

    @Query("SELECT * FROM decisions WHERE timestamp >= :sinceTimestamp ORDER BY timestamp DESC")
    fun getDecisionsSince(sinceTimestamp: Long): Flow<List<DecisionEntity>>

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

    // @Upsert instead of REPLACE: dateKey is unique, so REPLACE deleted and
    // re-inserted the row (churn) on every daily refresh. Upsert updates in place.
    @Upsert
    suspend fun insertDailyPattern(pattern: DailyPatternEntity): Long

    @Upsert
    suspend fun insertAllDailyPatterns(patterns: List<DailyPatternEntity>)

    // === CONNECTED SOURCES ===
    @Query("SELECT * FROM connected_sources")
    fun getAllSources(): Flow<List<ConnectedSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSources(sources: List<ConnectedSourceEntity>)

    @Update
    suspend fun updateSource(source: ConnectedSourceEntity)

    @Query("DELETE FROM connected_sources")
    suspend fun clearAllSources()

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): ExpenseEntity?

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long): Int

    @Query("SELECT * FROM thoughts WHERE id = :id LIMIT 1")
    suspend fun getThoughtById(id: Long): ThoughtEntity?

    @Query("DELETE FROM thoughts WHERE id = :id")
    suspend fun deleteThoughtById(id: Long): Int

    @Query("SELECT * FROM decisions WHERE id = :id LIMIT 1")
    suspend fun getDecisionById(id: Long): DecisionEntity?

    @Query("DELETE FROM decisions WHERE id = :id")
    suspend fun deleteDecisionById(id: Long): Int

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): GoalEntity?

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long): Int

    // === LIFE CHAPTERS ===
    @Query("SELECT * FROM life_chapters ORDER BY startDate DESC")
    fun getAllChapters(): Flow<List<LifeChapterEntity>>

    @Query("SELECT * FROM life_chapters WHERE id = :id LIMIT 1")
    suspend fun getChapterById(id: Long): LifeChapterEntity?

    @Query("DELETE FROM life_chapters WHERE id = :id")
    suspend fun deleteChapterById(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: LifeChapterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllChapters(chapters: List<LifeChapterEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Update
    suspend fun updateActivity(activity: TimeActivityEntity)

    @Query("SELECT * FROM time_activities WHERE id = :id LIMIT 1")
    suspend fun getActivityById(id: Long): TimeActivityEntity?

    @Query("DELETE FROM time_activities WHERE id = :id")
    suspend fun deleteActivityById(id: Long): Int

    @Update
    suspend fun updateChapter(chapter: LifeChapterEntity)

    @Update
    suspend fun updateThought(thought: ThoughtEntity)

    // === CLEAR DATA / CLEAN APP ===
    /**
     * Deletes imported rows whose externalId starts with [prefix] — e.g.
     * "Calendar:" for calendar rows or "sms:" for imported bank-SMS rows.
     * Manual rows keep a NULL externalId and are never matched.
     */
    @Query("DELETE FROM expenses WHERE externalId LIKE :prefix || '%'")
    suspend fun deleteExpensesByExternalIdPrefix(prefix: String): Int

    /** See [deleteExpensesByExternalIdPrefix] — same contract for activities. */
    @Query("DELETE FROM time_activities WHERE externalId LIKE :prefix || '%'")
    suspend fun deleteTimeActivitiesByExternalIdPrefix(prefix: String): Int

    @Query("DELETE FROM expenses")
    suspend fun clearAllExpenses()

    @Query("DELETE FROM time_activities")
    suspend fun clearAllActivities()

    @Query("DELETE FROM thoughts")
    suspend fun clearAllThoughts()

    @Query("DELETE FROM goals")
    suspend fun clearAllGoals()

    @Query("DELETE FROM decisions")
    suspend fun clearAllDecisions()

    @Query("DELETE FROM pattern_insights")
    suspend fun clearAllInsights()

    @Query("DELETE FROM daily_patterns")
    suspend fun clearAllDailyPatterns()

    @Query("DELETE FROM life_chapters")
    suspend fun clearAllChapters()

    @Transaction
    suspend fun clearAllUserData() {
        clearAllExpenses()
        clearAllActivities()
        clearAllThoughts()
        clearAllGoals()
        clearAllDecisions()
        clearAllInsights()
        clearAllDailyPatterns()
        clearAllChapters()
    }
}

/**
 * Escapes the SQL LIKE wildcards `\`, `%` and `_` so user-entered search text
 * is matched literally. The backslash must be escaped first. Pair with the
 * `ESCAPE '\'` clause used in [LumaDao.searchExpensesRaw] / [LumaDao.searchThoughtsRaw].
 */
internal fun escapeLikePattern(input: String): String =
    input
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
