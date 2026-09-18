package com.example.data.local

import com.example.data.model.ConnectedSourceEntity
import com.example.data.model.DailyPatternEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.GoalEntity
import com.example.data.model.LifeChapterEntity
import com.example.data.model.PatternInsightEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity

object InitialDataSeeder {

    /**
     * The five device conduits every install knows about. Inert slots —
     * disconnected, zero counts — until the user explicitly enables one.
     * Seeded on first launch so the Integrations Hub always has
     * something honest to show; this is configuration, not journal data.
     */
    fun defaultConduits(now: Long = System.currentTimeMillis()): List<ConnectedSourceEntity> =
        listOf(
            ConnectedSourceEntity(
                sourceId = "calendar",
                displayName = "Device Calendar",
                description = "Reads events already on this device and logs them into your time stream. Nothing leaves the phone.",
                isConnected = false,
                lastSyncTimestamp = now,
                itemCount = 0,
                permissionsGranted = "Needs calendar access",
                leavesDevice = false
            ),
            ConnectedSourceEntity(
                sourceId = "teams",
                displayName = "Microsoft Teams",
                description = "No system API on Android. Paste meeting notes to log the time manually.",
                isConnected = false,
                lastSyncTimestamp = now,
                itemCount = 0,
                permissionsGranted = "Manual paste-in only",
                leavesDevice = false
            ),
            ConnectedSourceEntity(
                sourceId = "slack",
                displayName = "Slack Collaboration",
                description = "No system API on Android. Paste threads or huddle notes to log the time manually.",
                isConnected = false,
                lastSyncTimestamp = now,
                itemCount = 0,
                permissionsGranted = "Manual paste-in only",
                leavesDevice = false
            ),
            ConnectedSourceEntity(
                sourceId = "sms_expenses",
                displayName = "Messages & Bank SMS",
                description = "Reads transaction alerts already in your inbox and parses them into expenses on-device.",
                isConnected = false,
                lastSyncTimestamp = now,
                itemCount = 0,
                permissionsGranted = "Needs SMS access",
                leavesDevice = false
            ),
            ConnectedSourceEntity(
                sourceId = "notes_app",
                displayName = "Notes App & Obsidian",
                description = "No system API on Android. Paste note text to capture thoughts, hashtags, and decisions.",
                isConnected = false,
                lastSyncTimestamp = now,
                itemCount = 0,
                permissionsGranted = "Manual paste-in only",
                leavesDevice = false
            )
        )

    suspend fun seedInitialData(dao: LumaDao) {
        val now = System.currentTimeMillis()
        val day = 86_400_000L

        // 1. Seed Connected Sources
        dao.insertAllSources(
            listOf(
                ConnectedSourceEntity(
                    sourceId = "calendar",
                    displayName = "Google Calendar & Outlook",
                    description = "Syncs meeting density, focus blocks, and scheduled events into time context.",
                    isConnected = true,
                    lastSyncTimestamp = now - 15 * 60 * 1000L,
                    itemCount = 38,
                    permissionsGranted = "Read calendar event metadata",
                    leavesDevice = false
                ),
                ConnectedSourceEntity(
                    sourceId = "teams",
                    displayName = "Microsoft Teams",
                    description = "No system API on Android. Paste meeting notes to log the time manually.",
                    isConnected = true,
                    lastSyncTimestamp = now - 25 * 60 * 1000L,
                    itemCount = 19,
                    permissionsGranted = "Manual paste-in only",
                    leavesDevice = false
                ),
                ConnectedSourceEntity(
                    sourceId = "slack",
                    displayName = "Slack Collaboration",
                    description = "No system API on Android. Paste threads or huddle notes to log the time manually.",
                    isConnected = true,
                    lastSyncTimestamp = now - 45 * 60 * 1000L,
                    itemCount = 31,
                    permissionsGranted = "Manual paste-in only",
                    leavesDevice = false
                ),
                ConnectedSourceEntity(
                    sourceId = "sms_expenses",
                    displayName = "Messages & Bank SMS",
                    description = "On-device parsing of banking, card, and UPI transaction alerts into expense ledger.",
                    isConnected = true,
                    lastSyncTimestamp = now - 10 * 60 * 1000L,
                    itemCount = 52,
                    permissionsGranted = "On-device local SMS pattern matching",
                    leavesDevice = false
                ),
                ConnectedSourceEntity(
                    sourceId = "notes_app",
                    displayName = "Notes App & Obsidian",
                    description = "No system API on Android. Paste note text to capture thoughts, hashtags, and decisions.",
                    isConnected = true,
                    lastSyncTimestamp = now - 60 * 60 * 1000L,
                    itemCount = 44,
                    permissionsGranted = "Manual paste-in only",
                    leavesDevice = false
                )
            )
        )

        // 2. Seed Expenses
        dao.insertAllExpenses(
            listOf(
                ExpenseEntity(
                    amount = 420.0,
                    category = "Food",
                    contextNote = "Dinner after 4 consecutive design reviews",
                    timestamp = now - 2 * 3600 * 1000L,
                    isIncome = false,
                    connectedSource = "UPI",
                    location = "Local Bistro"
                ),
                ExpenseEntity(
                    amount = 2840.0,
                    category = "Food",
                    contextNote = "Weekly groceries & workday lunches",
                    timestamp = now - 1 * day,
                    isIncome = false,
                    connectedSource = "Card",
                    location = "Organic Market"
                ),
                ExpenseEntity(
                    amount = 1420.0,
                    category = "Travel",
                    contextNote = "Metro pass & occasional evening cab",
                    timestamp = now - 2 * day,
                    isIncome = false,
                    connectedSource = "Metro Card",
                    location = "City Transit"
                ),
                ExpenseEntity(
                    amount = 3180.0,
                    category = "Shopping",
                    contextNote = "Ergonomic keyboard wrist rest & notebook",
                    timestamp = now - 3 * day,
                    isIncome = false,
                    connectedSource = "UPI",
                    location = "Studio Supplies"
                ),
                ExpenseEntity(
                    amount = 612.0,
                    category = "Food",
                    contextNote = "Quick delivery on marathon meeting Tuesday",
                    timestamp = now - 4 * day,
                    isIncome = false,
                    connectedSource = "UPI",
                    location = "Express Deli"
                ),
                ExpenseEntity(
                    amount = 590.0,
                    category = "Food",
                    contextNote = "Late dinner delivery after backlog grooming",
                    timestamp = now - 6 * day,
                    isIncome = false,
                    connectedSource = "UPI",
                    location = "Bowl House"
                ),
                ExpenseEntity(
                    amount = 320.0,
                    category = "Food",
                    contextNote = "Fresh home-cooked ingredients, quiet day",
                    timestamp = now - 5 * day,
                    isIncome = false,
                    connectedSource = "UPI",
                    location = "Local Market"
                ),
                ExpenseEntity(
                    amount = 95000.0,
                    category = "Income",
                    contextNote = "Consulting retainer & product engineering stipend",
                    timestamp = now - 12 * day,
                    isIncome = true,
                    connectedSource = "Bank Transfer",
                    location = "Primary Account"
                ),
                ExpenseEntity(
                    amount = 1850.0,
                    category = "Learning",
                    contextNote = "Cognitive science book & architecture monographs",
                    timestamp = now - 8 * day,
                    isIncome = false,
                    connectedSource = "Card",
                    location = "Bookstore"
                ),
                ExpenseEntity(
                    amount = 2500.0,
                    category = "Health",
                    contextNote = "Monthly climbing gym membership",
                    timestamp = now - 14 * day,
                    isIncome = false,
                    connectedSource = "UPI",
                    location = "Boulder Lab"
                )
            )
        )

        // 3. Seed Time Activities
        dao.insertAllActivities(
            listOf(
                TimeActivityEntity(
                    title = "Architecture & Systems Design Sync",
                    activityType = "Meeting",
                    durationMinutes = 90,
                    timestamp = now - 3 * 3600 * 1000L,
                    connectedSource = "Google Calendar",
                    energyLevel = "Low"
                ),
                TimeActivityEntity(
                    title = "Deep Work: Core Context Graph & Pattern Engine",
                    activityType = "Deep Work",
                    durationMinutes = 180,
                    timestamp = now - 1 * day,
                    connectedSource = "Manual",
                    energyLevel = "High"
                ),
                TimeActivityEntity(
                    title = "Client Roadmapping & Backlog Triage",
                    activityType = "Meeting",
                    durationMinutes = 120,
                    timestamp = now - 2 * day,
                    connectedSource = "Google Calendar",
                    energyLevel = "Low"
                ),
                TimeActivityEntity(
                    title = "Bouldering & Aerobic Movement",
                    activityType = "Workout",
                    durationMinutes = 60,
                    timestamp = now - 3 * day,
                    connectedSource = "Manual",
                    energyLevel = "High"
                ),
                TimeActivityEntity(
                    title = "Cross-Team All Hands & Sprint Review",
                    activityType = "Meeting",
                    durationMinutes = 110,
                    timestamp = now - 4 * day,
                    connectedSource = "Slack / Teams",
                    energyLevel = "Low"
                ),
                TimeActivityEntity(
                    title = "Reading: Longitudinal Memory in Personal Software",
                    activityType = "Learning",
                    durationMinutes = 75,
                    timestamp = now - 5 * day,
                    connectedSource = "Manual",
                    energyLevel = "High"
                ),
                TimeActivityEntity(
                    title = "Evening Catchup with Former Colleague",
                    activityType = "Social",
                    durationMinutes = 90,
                    timestamp = now - 6 * day,
                    connectedSource = "Google Calendar",
                    energyLevel = "High"
                )
            )
        )

        // 4. Seed Thoughts
        dao.insertAllThoughts(
            listOf(
                ThoughtEntity(
                    content = "The core breakthrough of a Personal OS isn't tracking more data, but creating a quiet mirror that reflects patterns back without judging or prescribing.",
                    thoughtType = "Idea",
                    tags = "Personal OS, Philosophy",
                    timestamp = now - 4 * 3600 * 1000L,
                    isPinned = true
                ),
                ThoughtEntity(
                    content = "Notice how on days with over 3 hours of back-to-back meetings, mental bandwidth drops and I default to delivery apps instead of cooking.",
                    thoughtType = "Reflection",
                    tags = "Habits, Energy, Food",
                    timestamp = now - 2 * day,
                    isPinned = false
                ),
                ThoughtEntity(
                    content = "Exploring time navigation as a continuous river rather than rigid 30-minute calendar boxes. Flow states have their own rhythm.",
                    thoughtType = "Note",
                    tags = "Interface, Time River",
                    timestamp = now - 5 * day,
                    isPinned = false
                ),
                ThoughtEntity(
                    content = "Voice memo draft: Need to carve out uninterrupted Friday mornings for generative design experiments.",
                    thoughtType = "Voice",
                    tags = "Creative, Open Thread",
                    timestamp = now - 7 * day,
                    isPinned = false
                )
            )
        )

        // 5. Seed Goals
        dao.insertAllGoals(
            listOf(
                GoalEntity(
                    title = "Himalayan High-Altitude Solo Expedition",
                    targetAmount = 65000.0,
                    currentAmount = 48500.0,
                    category = "Milestone",
                    targetDate = now + 75 * day,
                    isCompleted = false
                ),
                GoalEntity(
                    title = "Independent Studio Acoustic & Light Setup",
                    targetAmount = 30000.0,
                    currentAmount = 24000.0,
                    category = "Project",
                    targetDate = now + 40 * day,
                    isCompleted = false
                ),
                GoalEntity(
                    title = "6-Month Personal Runway Reserve",
                    targetAmount = 250000.0,
                    currentAmount = 185000.0,
                    category = "Savings",
                    targetDate = now + 180 * day,
                    isCompleted = false
                )
            )
        )

        // 6. Seed Decisions
        dao.insertAllDecisions(
            listOf(
                DecisionEntity(
                    decisionText = "Build Luma with local-first Room database instead of cloud backend",
                    contextText = "Evaluating user trust, latency, and privacy requirements for a true Personal OS.",
                    whatIKnow = "Personal life context is deeply sensitive; users will hesitate to share thoughts and calendar data if synced to third-party cloud servers.",
                    whatIDontKnow = "Multi-device sync will need local encrypted export instead of real-time cloud websockets.",
                    expectedOutcome = "Zero latency, complete offline privacy, high user trust, and immediate responsiveness.",
                    confidencePercent = 90,
                    actualOutcome = "Instantaneous UI interactions and high peace-of-mind. Users feel complete sovereignty over their data.",
                    reflectionText = "Local-first architecture proved to be the foundational design pillar that makes the product feel like a private journal rather than an ad-tech sensor.",
                    timestamp = now - 15 * day,
                    isResolved = true
                ),
                DecisionEntity(
                    decisionText = "Transitioning to batch meetings only on Tuesdays & Thursdays",
                    contextText = "Frequent calendar fragmentation is disrupting 3-hour deep work focus blocks.",
                    whatIKnow = "Context switching between coding and calls takes at least 25 minutes of recovery time.",
                    whatIDontKnow = "Whether external clients will accept asynchronous updates on Monday, Wednesday, and Friday.",
                    expectedOutcome = "At least 12 uninterrupted focus hours per week for core systems engineering.",
                    confidencePercent = 75,
                    actualOutcome = "",
                    reflectionText = "",
                    timestamp = now - 3 * day,
                    isResolved = false
                )
            )
        )

        // 7. Seed "I Noticed Something" Pattern Insights
        dao.insertAllInsights(
            listOf(
                PatternInsightEntity(
                    title = "Food spending rises on meeting-heavy days",
                    observation = "Across the last 30 days, on days with 3+ hours of scheduled meetings (7 days), you recorded 5 food delivery transactions averaging ₹612, compared to ₹348 on quiet days.",
                    pattern = "Food spending increases by 76% on days with congested meeting blocks.",
                    interpretation = "Compressed lunch breaks and late-afternoon cognitive fatigue may steer dining decisions toward convenient express deliveries.",
                    optionalAction = "You could explore blocking a protected 45-minute lunch buffer on Tuesdays, or batching two meals on Sunday.",
                    domain = "CrossDomain",
                    status = "ACTIVE",
                    evidenceSummary = "7 meeting days · 5 food orders · ₹612 avg vs ₹348 avg",
                    timestamp = now - 3 * 3600 * 1000L
                ),
                PatternInsightEntity(
                    title = "Transport spending has decreased for three weeks",
                    observation = "Transport expenses settled at ₹890 this week, down from ₹1,420 and ₹2,100 in previous weeks.",
                    pattern = "A consistent 28% week-over-week reduction in ride-share and transit spending.",
                    interpretation = "More remote focus sessions and walking to neighborhood spots have reduced transit demand.",
                    optionalAction = "Consider routing the ~₹2,400 monthly transit surplus toward your Himalayan Expedition goal.",
                    domain = "Money",
                    status = "ACTIVE",
                    evidenceSummary = "3 consecutive weeks · ₹2,100 → ₹1,420 → ₹890",
                    timestamp = now - 1 * day
                ),
                PatternInsightEntity(
                    title = "This keeps appearing: Personal OS mentions",
                    observation = "You recorded 4 thoughts, 1 decision journal entry, and 2 weekend focus sessions tagged with 'Personal OS'.",
                    pattern = "Creative momentum peaks on Sunday evenings and Friday afternoons.",
                    interpretation = "This idea is occupying sustained cognitive attention and seeking a structured creative outlet.",
                    optionalAction = "Open a dedicated Life Chapter or convert this thread into a quarterly milestone.",
                    domain = "Mind",
                    status = "ACTIVE",
                    evidenceSummary = "4 notes logged · 2 focus blocks · 1 active decision",
                    timestamp = now - 2 * day
                )
            )
        )

        // 8. Seed Life Chapter
        dao.insertAllChapters(
            listOf(
                LifeChapterEntity(
                    title = "The Sovereign Builder & Studio Chapter",
                    description = "Focusing on personal intellectual independence, intentional routines, and deep craftsmanship.",
                    startDate = now - 120 * day,
                    endDate = null,
                    accentTone = "Cyan"
                )
            )
        )

        // 9. Seed Daily Patterns (High-speed dashboard synthesis)
        dao.insertAllDailyPatterns(
            listOf(
                DailyPatternEntity(
                    dateKey = "2026-09-18",
                    netFinancialDelta = -1180.0,
                    deepWorkMinutes = 240,
                    meetingMinutes = 60,
                    predominantEnergy = "Restorative",
                    thoughtCount = 4,
                    dominantTheme = "Architecture & Deep Craft",
                    crossDomainCorrelationScore = 0.94f,
                    narrativeSynthesis = "Exceptional high-focus day with 4 hours of protected deep work. Cognitive fatigue remained low despite sprint deliverables.",
                    timestamp = now
                ),
                DailyPatternEntity(
                    dateKey = "2026-09-17",
                    netFinancialDelta = -2340.0,
                    deepWorkMinutes = 90,
                    meetingMinutes = 180,
                    predominantEnergy = "Draining",
                    thoughtCount = 2,
                    dominantTheme = "Meeting Density & Context Switching",
                    crossDomainCorrelationScore = 0.88f,
                    narrativeSynthesis = "High communication load with 3 hours across Teams and Slack. Food delivery spending rose correspondingly.",
                    timestamp = now - 1 * day
                ),
                DailyPatternEntity(
                    dateKey = "2026-09-16",
                    netFinancialDelta = 32000.0,
                    deepWorkMinutes = 310,
                    meetingMinutes = 30,
                    predominantEnergy = "Restorative",
                    thoughtCount = 5,
                    dominantTheme = "Cashflow Inflow & Creative Synthesis",
                    crossDomainCorrelationScore = 0.91f,
                    narrativeSynthesis = "Monthly client retainer received. Heavy creative ideation and 5 recorded journal thoughts.",
                    timestamp = now - 2 * day
                )
            )
        )
    }
}
