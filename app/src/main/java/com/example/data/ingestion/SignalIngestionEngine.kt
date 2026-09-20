package com.example.data.ingestion

import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.regex.Pattern

/**
 * Luma Sovereign Signal Ingestion Engine
 * 100% on-device parsing and synchronization of:
 * 1. Bank SMS & Transactional Messages (UPI, Debit/Credit Card, Bank debits/credits, Subscriptions)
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

    data class ParsedNote(
        val thought: ThoughtEntity,
        val extractedDecision: DecisionEntity? = null
    )

    // =========================================================================
    // 1. BANK SMS & TRANSACTION PARSER
    // =========================================================================

    /**
     * Parses unstructured bank/UPI/Card SMS strings into structured ExpenseEntity.
     * Rejects non-transactional messages (OTPs, promotional spam, loan offers).
     */
    fun parseBankSms(smsText: String): ParseResult<ExpenseEntity> {
        val cleanText = smsText.trim()
        if (cleanText.isEmpty()) {
            return ParseResult(false, null, "Message is empty.")
        }

        val lower = cleanText.lowercase(Locale.ROOT)

        // 1. Strict Non-Transaction & OTP Rejection Filter
        if (isOtpOrNonTransaction(lower)) {
            return ParseResult(false, null, "Ignored: OTP / Non-transaction authorization message.")
        }

        // 2. Detect Debit / Outflow vs Credit / Inflow
        val isCredit = isCreditTransaction(lower)
        val isDebit = isDebitTransaction(lower)

        // If neither debit nor credit is explicitly signaled, reject as non-financial text
        if (!isCredit && !isDebit) {
            return ParseResult(false, null, "Ignored: No financial transaction action verb detected.")
        }

        val isIncome = isCredit && !isDebit

        // 3. Extract Amount with Multi-Currency Support
        val extractedAmount = extractAmount(cleanText)
        if (extractedAmount == null || extractedAmount <= 0.0) {
            return ParseResult(false, null, "Could not extract a valid financial transaction amount from text.")
        }

        // 4. Extract Account / Card Identifier
        val accountMask = extractAccountOrCard(cleanText)

        // 5. Extract Merchant / Recipient
        val merchant = extractMerchant(cleanText)

        // 6. Extract Embedded Date (if specified in message)
        val parsedTimestamp = extractDateFromText(cleanText) ?: System.currentTimeMillis()

        // 7. Determine Category from Merchant & Contextual Keywords
        val category = categorizeMerchant(merchant, cleanText, isIncome)

        // 8. Determine Payment Source
        val source = detectPaymentSource(cleanText, lower)

        // 9. Build Descriptive Context Note
        val note = buildString {
            if (isIncome) {
                append("Inflow: $merchant")
            } else {
                append("Paid: $merchant")
            }
            if (accountMask.isNotBlank()) {
                append(" via $accountMask")
            }
        }

        val expense = ExpenseEntity(
            amount = extractedAmount,
            category = category,
            contextNote = note,
            timestamp = parsedTimestamp,
            isIncome = isIncome,
            connectedSource = source,
            location = merchant
        )

        val formattedAmount = if (extractedAmount % 1.0 == 0.0) {
            extractedAmount.toLong().toString()
        } else {
            String.format(Locale.ROOT, "%.2f", extractedAmount)
        }

        return ParseResult(
            success = true,
            item = expense,
            summary = "${if (isIncome) "Income" else "Expense"} of ₹$formattedAmount at $merchant parsed locally."
        )
    }

    private fun isOtpOrNonTransaction(lower: String): Boolean {
        // OTP codes and authorization checks
        if (lower.contains("is your otp") ||
            lower.contains("otp is") ||
            lower.contains("one time password") ||
            lower.contains("verification code") ||
            lower.contains("secret code") ||
            lower.contains("use this code") ||
            lower.contains("do not share") ||
            lower.contains("never share") ||
            lower.contains("valid for ") ||
            lower.contains("valid till ") ||
            lower.contains("to approve request") ||
            lower.contains("mandate request")
        ) {
            // Only consider it an OTP if it doesn't explicitly confirm a completed debit
            if (!lower.contains("has been debited") && !lower.contains("successfully debited") && !lower.contains("paid successfully")) {
                return true
            }
        }

        // Promotional / marketing spam without transaction execution
        if ((lower.contains("loan") || lower.contains("credit card offer") || lower.contains("pre-approved") ||
                lower.contains("congratulations") || lower.contains("apply now") || lower.contains("claim now") ||
                lower.contains("get extra") || lower.contains("special offer") || lower.contains("win up to")) &&
            !lower.contains("debited") && !lower.contains("credited") && !lower.contains("paid")
        ) {
            return true
        }

        return false
    }

    private fun isCreditTransaction(lower: String): Boolean {
        return lower.contains("credited") ||
                lower.contains("received") ||
                lower.contains("salary") ||
                lower.contains("refund") ||
                lower.contains("cashback") ||
                lower.contains("deposited") ||
                lower.contains("reversal") ||
                lower.contains("credit of") ||
                lower.contains("transferred from") ||
                lower.contains("dividend")
    }

    private fun isDebitTransaction(lower: String): Boolean {
        return lower.contains("debited") ||
                lower.contains("paid") ||
                lower.contains("spent") ||
                lower.contains("sent") ||
                lower.contains("charged") ||
                lower.contains("deducted") ||
                lower.contains("withdrawn") ||
                lower.contains("purchase") ||
                lower.contains("autopay") ||
                lower.contains("payment of") ||
                lower.contains("debit of") ||
                lower.contains("transferred to") ||
                lower.contains("vpa") ||
                lower.contains("txn of") ||
                lower.contains("transaction of") ||
                lower.contains("ordered")
    }

    private fun extractAmount(text: String): Double? {
        val patterns = listOf(
            Pattern.compile("(?:rs\\.?|inr|₹|usd|\\$|eur|€|gbp|£|aed|sgd|cad|aud)\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:debited|credited|paid|spent|charged|sent|withdrawn|refund of|cashback of)\\s+(?:for|with|by|of)?\\s*(?:rs\\.?|inr|₹|usd|\\$|eur|€|gbp|£)?\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:inr|rs\\.?|usd|eur|gbp|sgd)", Pattern.CASE_INSENSITIVE)
        )

        for (pat in patterns) {
            val m = pat.matcher(text)
            if (m.find()) {
                val group = m.group(1)?.replace(",", "")?.trim()
                val parsed = group?.toDoubleOrNull()
                if (parsed != null && parsed > 0.0 && parsed < 100_000_000.0) {
                    return parsed
                }
            }
        }
        return null
    }

    private fun extractAccountOrCard(text: String): String {
        val pattern = Pattern.compile(
            "(?:a/c|acct|acc|account|card|credit card|debit card)(?:\\s+no\\.?)?\\s*(?:ending\\s*(?:with|in)?\\s*|\\s+)?([xX*]*[0-9]{3,4})",
            Pattern.CASE_INSENSITIVE
        )
        val m = pattern.matcher(text)
        if (m.find()) {
            val digits = m.group(1)?.trim() ?: ""
            if (digits.isNotEmpty()) {
                val cleanDigits = digits.replace("*", "").replace("x", "").replace("X", "")
                return if (text.contains("card", ignoreCase = true)) "Card **$cleanDigits" else "A/c **$cleanDigits"
            }
        }
        return ""
    }

    private fun extractMerchant(text: String): String {
        // 1. UPI VPA format
        val vpaPattern = Pattern.compile(
            "(?:vpa|upi[:\\s]+|to\\s+)([a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+)",
            Pattern.CASE_INSENSITIVE
        )
        val vpaMatcher = vpaPattern.matcher(text)
        if (vpaMatcher.find()) {
            val vpa = vpaMatcher.group(1)?.trim() ?: ""
            val brand = extractBrandFromVpa(vpa)
            if (brand.isNotBlank() && brand.length > 2) {
                return brand
            }
        }

        // 2. Prefix-based extraction
        val pattern = Pattern.compile(
            "(?:to|at|for|towards|info:|merchant:)\\s+([A-Za-z0-9&'._\\- ]+?)(?:\\s+on|\\s+via|\\s+using|\\s+ref|\\s+upi|\\s+balance|\\s+bal|\\s+avl|\\s+lmt|\\s+txn|\\s+acct|\\s+a/c|\\s+effective|\\.|,|$|\\n)",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            var raw = matcher.group(1)?.trim() ?: ""
            raw = raw.replace(Regex("(?i)\\s+(pvt\\.?|ltd\\.?|llp|inc\\.?|llc|store|retail|india|mumbai|delhi|bangalore)"), "")
            raw = raw.trim()

            if (raw.length in 2..32 && !isGenericNoiseWord(raw)) {
                return raw.capitalizeWords()
            }
        }

        // 3. Known merchant dictionary
        val knownMerchants = listOf(
            "Swiggy", "Zomato", "Starbucks", "Blue Tokai", "Third Wave Coffee", "Sweetgreen", "Whole Foods",
            "Blinkit", "Zepto", "Instamart", "BigBasket", "Trader Joe's", "McDonald's", "KFC", "Subway", "Domino's",
            "Uber", "Ola", "Rapido", "Metro", "Transit", "Lyft", "Shell", "HPCL", "IOCL", "Fastag", "IRCTC", "MakeMyTrip",
            "Amazon", "Flipkart", "Myntra", "Apple", "Nike", "Zara", "IKEA", "Uniqlo", "H&M", "Decathlon", "Adidas",
            "Netflix", "Spotify", "YouTube", "Hotstar", "Prime Video", "Steam", "Cinema", "BookMyShow", "PVR", "Inox",
            "Gym", "Cult.fit", "Boulder Lab", "Apollo Pharmacy", "MedPlus", "1mg", "PharmEasy",
            "Coursera", "Udemy", "Kindle", "Books", "Audible", "Substack",
            "Airtel", "Jio", "Vodafone", "BESCOM", "Tata Power", "Electricity", "Water Bill", "Broadband",
            "CRED", "Zerodha", "Groww", "Kuvera", "INDmoney", "Google Play"
        )
        for (km in knownMerchants) {
            if (text.contains(km, ignoreCase = true)) {
                return km
            }
        }

        return if (text.contains("credit card", ignoreCase = true) || text.contains("card", ignoreCase = true)) {
            "Card Merchant"
        } else if (text.contains("upi", ignoreCase = true)) {
            "UPI Transfer"
        } else {
            "Merchant"
        }
    }

    private fun extractBrandFromVpa(vpa: String): String {
        val handle = vpa.substringBefore("@").lowercase(Locale.ROOT)
        return when {
            handle.contains("swiggy") -> "Swiggy"
            handle.contains("zomato") -> "Zomato"
            handle.contains("uber") -> "Uber"
            handle.contains("ola") -> "Ola"
            handle.contains("rapido") -> "Rapido"
            handle.contains("blinkit") -> "Blinkit"
            handle.contains("zepto") -> "Zepto"
            handle.contains("amazon") -> "Amazon"
            handle.contains("flipkart") -> "Flipkart"
            handle.contains("netflix") -> "Netflix"
            handle.contains("spotify") -> "Spotify"
            handle.contains("cred") -> "CRED"
            handle.contains("cult") -> "Cult.fit"
            handle.contains("apollo") -> "Apollo Pharmacy"
            handle.contains("starbucks") -> "Starbucks"
            handle.contains("airtel") -> "Airtel"
            handle.contains("jio") -> "Jio"
            handle.contains("googleplay") || handle.contains("playstore") -> "Google Play"
            else -> {
                val cleaned = handle.replace(Regex("[-._](pay|rzp|upi|ib|axis|icici|hdfc|sbi|kotak|[0-9]+)"), " ")
                    .replace(".", " ")
                    .trim()
                if (cleaned.length in 3..25) cleaned.capitalizeWords() else ""
            }
        }
    }

    private fun isGenericNoiseWord(word: String): Boolean {
        val w = word.lowercase(Locale.ROOT)
        return w in listOf(
            "account", "your", "bank", "vpa", "upi", "card", "credit", "debit",
            "transfer", "transaction", "payment", "alert", "user", "customer",
            "dear", "info", "ref", "balance", "total", "amount", "request", "bill"
        )
    }

    private fun extractDateFromText(text: String): Long? {
        val formats = listOf(
            SimpleDateFormat("dd-MMM-yy", Locale.US),
            SimpleDateFormat("dd-MMM-yyyy", Locale.US),
            SimpleDateFormat("dd/MM/yyyy", Locale.US),
            SimpleDateFormat("dd/MM/yy", Locale.US),
            SimpleDateFormat("yyyy-MM-dd", Locale.US),
            SimpleDateFormat("MMM dd, yyyy", Locale.US)
        )

        val dateRegex = Pattern.compile(
            "([0-9]{1,2}[-/][A-Za-z]{3,}[-/][0-9]{2,4}|[0-9]{1,2}/[0-9]{1,2}/[0-9]{2,4}|[0-9]{4}-[0-9]{2}-[0-9]{2}|[A-Za-z]{3,}\\s+[0-9]{1,2},\\s+[0-9]{4})",
            Pattern.CASE_INSENSITIVE
        )
        val m = dateRegex.matcher(text)
        if (m.find()) {
            val dateStr = m.group(1)?.trim() ?: ""
            for (fmt in formats) {
                try {
                    val parsed = fmt.parse(dateStr)
                    if (parsed != null) {
                        val cal = Calendar.getInstance()
                        cal.time = parsed
                        if (cal.get(Calendar.YEAR) < 2000) {
                            cal.add(Calendar.YEAR, 100)
                        }
                        return cal.timeInMillis
                    }
                } catch (_: Exception) {}
            }
        }
        return null
    }

    private fun detectPaymentSource(cleanText: String, lower: String): String {
        return when {
            lower.contains("upi") -> "Bank SMS (UPI)"
            lower.contains("apple pay") -> "Apple Pay"
            lower.contains("google pay") || lower.contains("gpay") -> "Google Pay"
            lower.contains("phonepe") -> "PhonePe"
            lower.contains("paytm") -> "Paytm"
            lower.contains("cred") -> "CRED"
            lower.contains("credit card") || lower.contains("sapphire") || lower.contains("amex") -> "Credit Card"
            lower.contains("debit card") || lower.contains("card ending") -> "Debit Card"
            lower.contains("atm") || lower.contains("withdrawn") -> "ATM Cash"
            lower.contains("neft") || lower.contains("rtgs") || lower.contains("imps") || lower.contains("netbanking") -> "Bank Transfer"
            else -> "Bank SMS"
        }
    }

    private fun categorizeMerchant(merchant: String, fullText: String, isIncome: Boolean): String {
        if (isIncome) return "Income"

        val combined = "$merchant $fullText".lowercase(Locale.ROOT)

        return when {
            combined.contains("swiggy") || combined.contains("zomato") || combined.contains("starbucks") ||
            combined.contains("coffee") || combined.contains("cafe") || combined.contains("bistro") ||
            combined.contains("sweetgreen") || combined.contains("food") || combined.contains("restaurant") ||
            combined.contains("dining") || combined.contains("grocery") || combined.contains("market") ||
            combined.contains("blinkit") || combined.contains("zepto") || combined.contains("instamart") ||
            combined.contains("bigbasket") || combined.contains("mcdonald") || combined.contains("kfc") ||
            combined.contains("subway") || combined.contains("domino") || combined.contains("whole foods") ||
            combined.contains("trader joe") || combined.contains("deli") || combined.contains("bakery") ||
            combined.contains("kitchen") || combined.contains("snack") || combined.contains("tea") -> "Food"

            combined.contains("uber") || combined.contains("ola") || combined.contains("rapido") ||
            combined.contains("metro") || combined.contains("lyft") || combined.contains("transit") ||
            combined.contains("fuel") || combined.contains("petrol") || combined.contains("diesel") ||
            combined.contains("shell") || combined.contains("hpcl") || combined.contains("iocl") ||
            combined.contains("flight") || combined.contains("airline") || combined.contains("cab") ||
            combined.contains("train") || combined.contains("irctc") || combined.contains("makemytrip") ||
            combined.contains("fastag") || combined.contains("toll") || combined.contains("parking") ||
            combined.contains("tfl") || combined.contains("travel") -> "Travel"

            combined.contains("amazon") || combined.contains("flipkart") || combined.contains("myntra") ||
            combined.contains("store") || combined.contains("shop") || combined.contains("apple") ||
            combined.contains("zara") || combined.contains("nike") || combined.contains("ikea") ||
            combined.contains("uniqlo") || combined.contains("h&m") || combined.contains("decathlon") ||
            combined.contains("adidas") || combined.contains("clothing") || combined.contains("hardware") ||
            combined.contains("supplies") || combined.contains("target") || combined.contains("electronics") -> "Shopping"

            combined.contains("gym") || combined.contains("fitness") || combined.contains("cult.fit") ||
            combined.contains("pharmacy") || combined.contains("apollo") || combined.contains("medplus") ||
            combined.contains("1mg") || combined.contains("pharmeasy") || combined.contains("clinic") ||
            combined.contains("doctor") || combined.contains("hospital") || combined.contains("climbing") ||
            combined.contains("health") || combined.contains("dental") || combined.contains("medical") -> "Health"

            combined.contains("book") || combined.contains("course") || combined.contains("coursera") ||
            combined.contains("udemy") || combined.contains("workshop") || combined.contains("seminar") ||
            combined.contains("kindle") || combined.contains("audible") || combined.contains("learning") ||
            combined.contains("education") || combined.contains("tuition") || combined.contains("substack") -> "Learning"

            combined.contains("netflix") || combined.contains("spotify") || combined.contains("youtube") ||
            combined.contains("hotstar") || combined.contains("prime video") || combined.contains("steam") ||
            combined.contains("cinema") || combined.contains("movie") || combined.contains("ticket") ||
            combined.contains("bookmyshow") || combined.contains("pvr") || combined.contains("inox") ||
            combined.contains("game") || combined.contains("playstation") || combined.contains("entertainment") -> "Entertainment"

            combined.contains("electricity") || combined.contains("water") || combined.contains("wifi") ||
            combined.contains("broadband") || combined.contains("airtel") || combined.contains("jio") ||
            combined.contains("bescom") || combined.contains("gas") || combined.contains("utility") ||
            combined.contains("recharge") || combined.contains("maintenance") || combined.contains("rent") -> "Utilities"

            combined.contains("zerodha") || combined.contains("groww") || combined.contains("kuvera") ||
            combined.contains("indmoney") || combined.contains("sip") || combined.contains("mutual fund") ||
            combined.contains("investment") || combined.contains("deposit") || combined.contains("insurance") ||
            combined.contains("lic") || combined.contains("stock") -> "Investment"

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

        val lower = cleanTitle.lowercase(Locale.ROOT)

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
        platform: String,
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
            summary = "Synced $platform: $cleanTitle ($durationMinutes min)"
        )
    }

    // =========================================================================
    // 4. NOTES & MARKDOWN JOURNAL INGESTION
    // =========================================================================

    fun parseNoteMarkdown(
        title: String,
        content: String,
        sourceApp: String = "Notes App"
    ): ParseResult<ParsedNote> {
        val cleanContent = content.trim()
        val cleanTitle = title.trim()
        val fullText = if (cleanTitle.isNotBlank() && !cleanContent.startsWith(cleanTitle)) {
            "$cleanTitle\n$cleanContent"
        } else {
            cleanContent
        }

        if (fullText.isEmpty()) {
            return ParseResult(false, null, "Note is empty.")
        }

        val lower = fullText.lowercase(Locale.ROOT)

        val tags = mutableListOf<String>()
        val tagPattern = Pattern.compile("#([a-zA-Z0-9_-]+)")
        val tagMatcher = tagPattern.matcher(fullText)
        while (tagMatcher.find()) {
            tagMatcher.group(1)?.let { tags.add(it) }
        }

        val thoughtType = when {
            tags.any { it.equals("Idea", ignoreCase = true) } || lower.contains("#idea") || lower.contains("idea") -> "Idea"
            tags.any { it.equals("Strategy", ignoreCase = true) } || lower.contains("strategy") || lower.contains("roadmap") || lower.contains("goal") -> "Strategy"
            lower.contains("reflection") || lower.contains("journal") -> "Journal"
            lower.contains("decision") || lower.contains("chose") || lower.contains("decided") -> "Decision"
            else -> "Thought"
        }

        val thought = ThoughtEntity(
            content = fullText,
            thoughtType = thoughtType,
            tags = tags.distinct().joinToString(", "),
            timestamp = System.currentTimeMillis(),
            isPinned = lower.contains("important") || lower.contains("priority")
        )

        var extractedDecision: DecisionEntity? = null
        val decisionPattern = Pattern.compile("(?i)(?:decision[:\\s]+|i decided to\\s+)(.+?)(?:\\n|$)", Pattern.CASE_INSENSITIVE)
        val dm = decisionPattern.matcher(fullText)
        if (dm.find()) {
            val dText = dm.group(1)?.trim()?.removeSuffix(".") ?: ""
            if (dText.isNotBlank()) {
                extractedDecision = DecisionEntity(
                    decisionText = dText,
                    contextText = cleanContent,
                    whatIKnow = "Logged via note sync.",
                    whatIDontKnow = "Impact to be evaluated.",
                    expectedOutcome = "Achieve planned outcome.",
                    confidencePercent = 75,
                    timestamp = System.currentTimeMillis()
                )
            }
        } else if (lower.contains("decision:") || lower.contains("decision :") || lower.contains("i decided")) {
            extractedDecision = DecisionEntity(
                decisionText = cleanTitle.ifBlank { "Decision from $sourceApp" },
                contextText = cleanContent,
                whatIKnow = "Logged via note sync.",
                whatIDontKnow = "Impact to be evaluated.",
                expectedOutcome = "Achieve planned outcome.",
                confidencePercent = 75,
                timestamp = System.currentTimeMillis()
            )
        }

        return ParseResult(
            success = true,
            item = ParsedNote(thought = thought, extractedDecision = extractedDecision),
            summary = "Imported note from $sourceApp ($thoughtType)",
            detectedTags = tags
        )
    }

    fun parseMarkdownJournal(
        rawContent: String,
        source: String = "Notes"
    ): ParseResult<ThoughtEntity> {
        val res = parseNoteMarkdown(title = "", content = rawContent, sourceApp = source)
        return ParseResult(
            success = res.success,
            item = res.item?.thought,
            summary = res.summary,
            detectedTags = res.detectedTags
        )
    }

    private fun String.capitalizeWords(): String {
        return this.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.lowercase(Locale.ROOT).replaceFirstChar {
                    if (it.isJavaIdentifierStart()) it.titlecase(Locale.ROOT) else it.toString()
                }
            }
    }
}
