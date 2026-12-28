package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Luma Data Models
 * Supporting: Money, Time, Thoughts, Goals, Decisions, Patterns, Connected Sources, Chapters, and Daily Patterns.
 */

@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["category"]),
        // Dedupe key for rows imported from the same external event (SMS/UPI/Calendar).
        // Nullable + unique: SQLite allows many NULLs, so manual rows are unaffected.
        Index(value = ["externalId"], unique = true)
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val category: String, // Food, Travel, Shopping, Work, Health, Entertainment, Utilities, Learning
    val contextNote: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isIncome: Boolean = false,
    val connectedSource: String = "Manual", // Manual, Bank SMS, UPI, Card
    val location: String = "",
    // Stable identifier of the upstream record this row was imported from.
    val externalId: String? = null
)

@Entity(
    tableName = "time_activities",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["activityType"]),
        // See ExpenseEntity.externalId — dedupe key for imported calendar events.
        Index(value = ["externalId"], unique = true)
    ]
)
data class TimeActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val activityType: String, // Meeting, Deep Work, Workout, Social, Learning, Project, Commute
    val durationMinutes: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val connectedSource: String = "Google Calendar", // Google Calendar, Slack, Teams, Manual
    val energyLevel: String = "Neutral", // Low, Neutral, High
    // Stable identifier of the upstream record this row was imported from.
    val externalId: String? = null
)

@Entity(
    tableName = "thoughts",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["thoughtType"])
    ]
)
data class ThoughtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val thoughtType: String = "Thought", // Thought, Idea, Journal, Reflection, Voice
    val tags: String = "", // Comma separated tags e.g. "Personal Project, Creative"
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val category: String = "Savings", // Savings, Project, Life Milestone
    val targetDate: Long = System.currentTimeMillis() + 90L * 24 * 3600 * 1000,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "decisions",
    indices = [
        // Time-range queries on the decision feed scan by timestamp.
        Index(value = ["timestamp"])
    ]
)
data class DecisionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val decisionText: String,
    val contextText: String,
    val whatIKnow: String,
    val whatIDontKnow: String,
    val expectedOutcome: String,
    val confidencePercent: Int = 70, // 0 - 100%
    val actualOutcome: String = "",
    val reflectionText: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isResolved: Boolean = false
)

@Entity(
    tableName = "pattern_insights",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["status"]),
        Index(value = ["domain"])
    ]
)
data class PatternInsightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val observation: String, // Fact: What happened?
    val pattern: String,     // Relationship detected
    val interpretation: String, // Possible meaning (hypothetical)
    val optionalAction: String, // Optional user exploration
    val domain: String = "CrossDomain", // Money, Time, CrossDomain, Mind, Decisions
    val status: String = "ACTIVE", // ACTIVE, SAVED, DISMISSED, CORRECTED
    val userCorrectionNote: String = "",
    val evidenceSummary: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_patterns",
    indices = [
        Index(value = ["dateKey"], unique = true),
        Index(value = ["timestamp"])
    ]
)
data class DailyPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String, // e.g. "2026-09-18"
    val netFinancialDelta: Double = 0.0,
    val deepWorkMinutes: Int = 0,
    val meetingMinutes: Int = 0,
    val predominantEnergy: String = "Neutral",
    val thoughtCount: Int = 0,
    val dominantTheme: String = "Focus",
    val crossDomainCorrelationScore: Float = 0.85f,
    val narrativeSynthesis: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "connected_sources")
data class ConnectedSourceEntity(
    @PrimaryKey val sourceId: String, // "calendar", "slack", "teams", "sms"
    val displayName: String,
    val description: String,
    val isConnected: Boolean,
    val lastSyncTimestamp: Long = System.currentTimeMillis(),
    val itemCount: Int = 0,
    val permissionsGranted: String = "Read-only access",
    val leavesDevice: Boolean = false // Always false in Luma - local context only
)

@Entity(tableName = "life_chapters")
data class LifeChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val startDate: Long,
    val endDate: Long? = null,
    val accentTone: String = "Cyan"
)

