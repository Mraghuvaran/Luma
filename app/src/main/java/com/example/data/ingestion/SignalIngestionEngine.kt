package com.example.data.ingestion

import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import java.util.regex.Pattern

/**
 * Luma Sovereign Signal Ingestion Engine
 * 100% on-device parsing of:
 * 1. Bank SMS & Transactional Messages (UPI, Card, Bank debits/credits)
 * 2. Calendar Events (Google Calendar, Outlook)
 * 3. Work Collaboration Signals (Microsoft Teams, Slack)
 * 4. Notes & Markdown Journals (Apple Notes, Obsidian, Google Keep)
 */
object SignalIngestionEngine {

    data class ParseResult<T>(
        val success: Boolean,
        val item: T?,
        val summary: String,
        val detectedTags: List<String> = emptyList()
    )

    // =========================================================================
    // 1. BANK SMS & TRANSACTION PARSER
    // =========================================================================

    /**
     * Parses unstructured bank/UPI SMS strings into structured ExpenseEntity.
     * Examples handled:
     * - "Sent Rs 450.00 from HDFC Bank to Swiggy on 18-Sep-26 UPI ref 429381..."
     * - "USD 24.50 charged on Chase Sapphire at Sweetgreen on 17-Sep..."
     * - "Acct XX1092 debited INR 1,250.00 for Starbucks UPI:9384920..."
     * - "Paid Rs 3,499 for Ergonomic Chair on Amazon UPI ref 1092..."
     * - "Debited EUR 14.80 at Monoprix Paris via Apple Pay..."
     * - "Salary of INR 95,000.00 credited to A/c XX4019..."
     */
    fun parseBankSms(smsText: String): ParseResult<ExpenseEntity> {
        val cleanText = smsText.trim()
        if (cleanText.isEmpty()) {
            return ParseResult(false, null, "Message is empty.")
        }

        val lower = cleanText.lowercase()

        // 1. Detect Income vs Expense
        val isIncome = lower.contains("credited") || lower.contains("received") || lower.contains("salary") || lower.contains("refund")

        // 2. Extract Amount
        // Look for: (?:rs\.?|inr|usd|\$|eur|€)\s*([\d,]+(?:\.\d{1,2})?) or ([\d,]+(?:\.\d{1,2})?)\s*(?:inr|rs)
        val amountRegex = Pattern.compile(
            "(?:rs\\.?|inr|usd|\\$|eur|€)\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
        )
        val fallbackAmountRegex = Pattern.compile("([0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:inr|rs|usd|eur)", Pattern.CASE_INSENSITIVE)

        var extractedAmount: Double? = null

        val matcher1 = amountRegex.matcher(cleanText)
        if (matcher1.find()) {
            val numStr = matcher1.group(1)?.replace(",", "")
            extractedAmount = numStr?.toDoubleOrNull()
        } else {
            val matcher2 = fallbackAmountRegex.matcher(cleanText)
            if (matcher2.find()) {
                val numStr = matcher2.group(1)?.replace(",", "")
                extractedAmount = numStr?.toDoubleOrNull()
            }
        }

        if (extractedAmount == null || extractedAmount <= 0.0) {
            return ParseResult(false, null, "Could not extract a valid financial transaction amount from text.")
        }

        // 3. Extract Merchant / Recipient
        val merchant = extractMerchant(cleanText)

        // 4. Determine Category from Merchant & Keywords
        val category = categorizeMerchant(merchant, cleanText, isIncome)

        // 5. Determine Payment Source
        val source = when {
            lower.contains("upi") -> "Bank SMS (UPI)"
            lower.contains("apple pay") -> "Apple Pay"
            lower.contains("google pay") || lower.contains("gpay") -> "Google Pay"
            lower.contains("credit card") || lower.contains("card") || lower.contains("sapphire") -> "Card"
            lower.contains("neft") || lower.contains("rtgs") || lower.contains("transfer") -> "Bank Transfer"
            else -> "Bank SMS"
        }

        val expense = ExpenseEntity(
            amount = extractedAmount,
            category = category,
            contextNote = if (isIncome) "Inflow from $merchant" else "Local signal parsed: $merchant",
            timestamp = System.currentTimeMillis(),
            isIncome = isIncome,
            connectedSource = source,
            location = merchant
        )

        return ParseResult(
            success = true,
            item = expense,
            summary = "${if (isIncome) "Income" else "Expense"} of ₹${extractedAmount.toInt()} at $merchant parsed locally."
        )
    }

    private fun extractMerchant(text: String): String {
        // Look for common merchant prefixes: "to <merchant>", "at <merchant>", "for <merchant>"
        val pattern = Pattern.compile(
            "(?:to|at|for|vpa)\\s+([A-Za-z0-9&'._\\- ]+?)(?:\\s+on|\\s+via|\\s+using|\\s+ref|\\s+upi|\\s+balance|\\s+avl|\\.|,|$)",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            val raw = matcher.group(1)?.trim() ?: ""
            if (raw.length in 2..35 && !raw.equals("account", ignoreCase = true) && !raw.equals("your", ignoreCase = true)) {
                return raw.capitalizeWords()
            }
        }

        // Common known merchants fallback
        val knownMerchants = listOf(
            "Swiggy", "Zomato", "Starbucks", "Blue Tokai", "Sweetgreen", "Whole Foods",
            "Uber", "Ola", "Metro", "Transit", "Lyft", "Shell",
            "Amazon", "Flipkart", "Apple", "Nike", "Zara", "IKEA",
            "Netflix", "Spotify", "Steam", "Cinema", "BookMyShow",
            "Gym", "Boulder Lab", "Apollo Pharmacy", "Cult.fit"
        )
        for (km in knownMerchants) {
            if (text.contains(km, ignoreCase = true)) {
                return km
            }
        }

        return "Merchant"
    }

    private fun categorizeMerchant(merchant: String, fullText: String, isIncome: Boolean): String {
        if (isIncome) return "Income"

        val combined = "$merchant $fullText".lowercase()

        return when {
            combined.contains("swiggy") || combined.contains("zomato") || combined.contains("starbucks") ||
            combined.contains("coffee") || combined.contains("cafe") || combined.contains("bistro") ||
            combined.contains("sweetgreen") || combined.contains("food") || combined.contains("restaurant") ||
            combined.contains("dining") || combined.contains("grocery") || combined.contains("market") ||
            combined.contains("deli") || combined.contains("bakery") || combined.contains("kitchen") -> "Food"

            combined.contains("uber") || combined.contains("ola") || combined.contains("metro") ||
            combined.contains("lyft") || combined.contains("transit") || combined.contains("fuel") ||
            combined.contains("petrol") || combined.contains("flight") || combined.contains("airline") ||
            combined.contains("cab") || combined.contains("train") -> "Travel"

            combined.contains("amazon") || combined.contains("flipkart") || combined.contains("store") ||
            combined.contains("shop") || combined.contains("apple") || combined.contains("zara") ||
            combined.contains("nike") || combined.contains("ikea") || combined.contains("clothing") ||
            combined.contains("hardware") || combined.contains("supplies") -> "Shopping"

            combined.contains("gym") || combined.contains("fitness") || combined.contains("pharmacy") ||
            combined.contains("apollo") || combined.contains("clinic") || combined.contains("doctor") ||
            combined.contains("hospital") || combined.contains("climbing") || combined.contains("health") -> "Health"

            combined.contains("book") || combined.contains("course") || combined.contains("coursera") ||
            combined.contains("udemy") || combined.contains("workshop") || combined.contains("seminar") ||
            combined.contains("substack") || combined.contains("learning") -> "Learning"

            combined.contains("netflix") || combined.contains("spotify") || combined.contains("cinema") ||
            combined.contains("steam") || combined.contains("movie") || combined.contains("ticket") -> "Entertainment"

            combined.contains("electricity") || combined.contains("water") || combined.contains("wifi") ||
            combined.contains("broadband") || combined.contains("utility") || combined.contains("recharge") -> "Utilities"

            else -> "Other"
        }
    }

    // =========================================================================
    // 2. CALENDAR EVENT INGESTION (Google Calendar & Outlook)
    // =========================================================================

    fun parseCalendarEvent(
        title: String,
        durationMinutes: Int,
        calendarSource: String = "Google Calendar"
    ): ParseResult<TimeActivityEntity> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return ParseResult(false, null, "Calendar title is empty.")
        }

        val lower = cleanTitle.lowercase()

        val (activityType, energyLevel) = when {
            lower.contains("deep work") || lower.contains("focus") || lower.contains("architecture") ||
            lower.contains("coding") || lower.contains("writing") || lower.contains("build") -> {
                Pair("Deep Work", "High")
            }
            lower.contains("gym") || lower.contains("run") || lower.contains("workout") ||
            lower.contains("climb") || lower.contains("yoga") -> {
                Pair("Workout", "High")
            }
            lower.contains("coffee") || lower.contains("dinner") || lower.contains("lunch") ||
            lower.contains("social") || lower.contains("hangout") || lower.contains("drinks") -> {
                Pair("Social", "Neutral")
            }
            lower.contains("study") || lower.contains("reading") || lower.contains("research") ||
            lower.contains("course") || lower.contains("lecture") -> {
                Pair("Learning", "High")
            }
            lower.contains("commute") || lower.contains("travel") || lower.contains("flight") -> {
                Pair("Commute", "Low")
            }
            else -> {
                // Default calendar meeting
                Pair("Meeting", if (durationMinutes > 60) "Low" else "Neutral")
            }
        }

        val activity = TimeActivityEntity(
            title = cleanTitle.capitalizeWords(),
            activityType = activityType,
            durationMinutes = durationMinutes.coerceAtLeast(15),
            timestamp = System.currentTimeMillis(),
            connectedSource = calendarSource,
            energyLevel = energyLevel
        )

        return ParseResult(
            success = true,
            item = activity,
            summary = "Synced from $calendarSource: $cleanTitle ($durationMinutes min, $activityType)"
        )
    }

    // =========================================================================
    // 3. WORK COLLABORATION (Microsoft Teams & Slack)
    // =========================================================================

    fun parseWorkCollaborationSignal(
        platform: String, // "Microsoft Teams" or "Slack"
        title: String,
        durationMinutes: Int,
        isMeeting: Boolean
    ): ParseResult<TimeActivityEntity> {
        val cleanTitle = title.trim()
        val activity = TimeActivityEntity(
            title = cleanTitle,
            activityType = if (isMeeting) "Meeting" else "Project",
            durationMinutes = durationMinutes,
            timestamp = System.currentTimeMillis(),
            connectedSource = platform,
            energyLevel = if (isMeeting && durationMinutes > 45) "Low" else "Neutral"
        )

        return ParseResult(
            success = true,
            item = activity,
            summary = "Logged $platform event: $cleanTitle ($durationMinutes min)"
        )
    }

    // =========================================================================
    // 4. NOTES & MARKDOWN JOURNAL PARSER (Apple Notes, Obsidian, Keep)
    // =========================================================================

    data class NoteIngestionResult(
        val thought: ThoughtEntity,
        val extractedDecision: DecisionEntity?,
        val extractedTags: List<String>
    )

    fun parseNoteMarkdown(
        title: String,
        content: String,
        sourceApp: String = "Notes App"
    ): ParseResult<NoteIngestionResult> {
        val cleanContent = content.trim()
        if (cleanContent.isEmpty()) {
            return ParseResult(false, null, "Note content is empty.")
        }

        // 1. Extract hashtags #Project, #Runway, #Idea, etc.
        val tagPattern = Pattern.compile("#([A-Za-z0-9_-]+)")
        val matcher = tagPattern.matcher("$title $cleanContent")
        val tagsList = mutableListOf<String>()
        while (matcher.find()) {
            matcher.group(1)?.let { tag ->
                if (!tagsList.contains(tag)) tagsList.add(tag)
            }
        }
        if (tagsList.isEmpty()) {
            tagsList.add("Note")
        }

        // 2. Determine Thought Type
        val lower = "$title $cleanContent".lowercase()
        val thoughtType = when {
            tagsList.any { it.equals("idea", ignoreCase = true) } || lower.contains("idea:") || lower.contains("concept:") -> "Idea"
            tagsList.any { it.equals("journal", ignoreCase = true) } || lower.contains("journal") || lower.contains("today i") || lower.contains("feeling") -> "Journal"
            tagsList.any { it.equals("reflection", ignoreCase = true) } || lower.contains("reflection") || lower.contains("retrospective") -> "Reflection"
            else -> "Thought"
        }

        val thought = ThoughtEntity(
            content = if (title.isNotBlank()) "$title\n\n$cleanContent" else cleanContent,
            thoughtType = thoughtType,
            tags = tagsList.joinToString(", "),
            timestamp = System.currentTimeMillis(),
            isPinned = false
        )

        // 3. Check for Decision Markers (e.g. "Decision:", "Decide:", "Choice:")
        var extractedDecision: DecisionEntity? = null
        val decisionPattern = Pattern.compile(
            "(?:decision|decide|choice|choosing):\\s*(.+?)(?:\\n|\\.|;|$)",
            Pattern.CASE_INSENSITIVE
        )
        val decisionMatcher = decisionPattern.matcher(cleanContent)
        if (decisionMatcher.find()) {
            val decisionText = decisionMatcher.group(1)?.trim() ?: ""
            if (decisionText.length >= 6) {
                extractedDecision = DecisionEntity(
                    decisionText = decisionText.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                    contextText = "Extracted automatically from $sourceApp: ${title.ifBlank { "Journal note" }}",
                    whatIKnow = "Context recorded in note ($sourceApp).",
                    whatIDontKnow = "Impact pending observation.",
                    expectedOutcome = "Targeted alignment with life goals.",
                    confidencePercent = 75,
                    timestamp = System.currentTimeMillis(),
                    isResolved = false
                )
            }
        }

        return ParseResult(
            success = true,
            item = NoteIngestionResult(
                thought = thought,
                extractedDecision = extractedDecision,
                extractedTags = tagsList
            ),
            summary = "Ingested from $sourceApp. Tags: ${tagsList.joinToString(", ")}${if (extractedDecision != null) " · Extracted Decision detected" else ""}",
            detectedTags = tagsList
        )
    }

    private fun String.capitalizeWords(): String {
        return this.split(" ")
            .filter { it.isNotEmpty() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
    }
}
