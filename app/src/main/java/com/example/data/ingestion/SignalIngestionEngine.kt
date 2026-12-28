package com.example.data.ingestion

import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity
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

    // Amount grammar: lakh grouping (1,00,000 / 2,50,000.00) is tried before
    // Western grouping (1,000 / 95,000.00); commas are always stripped before
    // the value is converted, so both systems land on the full number.
    private const val AMOUNT_NUMBER =
        "(?:[0-9]{1,2}(?:,[0-9]{2})*,[0-9]{3}|[0-9]{1,3}(?:,[0-9]{3})*|[0-9]+)(?:\\.[0-9]{1,2})?"

    private const val CURRENCY =
        "(?:rs\\.?|inr|₹|usd|\\$|eur|€|gbp|£|aed|sgd|cad|aud)"

    // Past/completed money-movement verbs. "will be debited" / "to be debited"
    // style future-tense phrases are explicitly not completed transactions.
    private const val COMPLETED_VERB =
        "(?:debited|credited|paid|spent|charged|transferred|sent|withdrawn|deducted|deposited|reversed|refunded|received)"

    private val COMPLETED_TRANSACTION_REGEX = Regex(
        "(?<!will be )(?<!to be )(?<!would be )(?<!can be )(?<!may be )(?<!shall be )" +
            "\\b$COMPLETED_VERB\\b",
        RegexOption.IGNORE_CASE
    )

    // Completed transaction phrase WITH an amount, in either order. Used to let
    // genuine transactions through the promo filter ("…Avl Bal… is debited by
    // Rs 500.00" is real even though it mentions balances).
    private val COMPLETED_THEN_AMOUNT_REGEX = Regex(
        "\\b$COMPLETED_VERB\\b(?:\\s+\\S+){0,6}?\\s+$CURRENCY\\s*$AMOUNT_NUMBER",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT_THEN_COMPLETED_REGEX = Regex(
        "$CURRENCY\\s*$AMOUNT_NUMBER(?:\\s+\\S+){0,6}?\\s+\\b$COMPLETED_VERB\\b",
        RegexOption.IGNORE_CASE
    )

    // Balance windows (Avl Bal / Avl Limit / Available Balance / Bal: / Balance: / Lim:)
    // are masked out before any amount extraction so a balance figure can never
    // be booked as spend.
    private val BALANCE_WINDOW_REGEX = Regex(
        "(?:avl\\s*(?:bal(?:ance)?|limit)" +
            "|available\\s+(?:bal(?:ance)?|limit)" +
            "|(?:bal(?:ance)?|lim(?:it)?)\\s*(?::|is|of))" +
            "\\s*:?\\s*(?:$CURRENCY)?\\s*[0-9][0-9,]*(?:\\.[0-9]{1,2})?",
        RegexOption.IGNORE_CASE
    )

    // Promo/marketing vocabulary. A message carrying any of this must also
    // contain an unambiguous completed-transaction phrase with an amount.
    private val PROMO_REGEXES = listOf(
        Regex("\\bcashback\\b", RegexOption.IGNORE_CASE),
        Regex("\\boffers?\\b", RegexOption.IGNORE_CASE),
        Regex("\\buse\\s+code\\b", RegexOption.IGNORE_CASE),
        Regex("\\bon\\s+your\\s+next\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdiscounts?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bsave\\s*(?:₹|rs\\.?|inr)\\s*[0-9]", RegexOption.IGNORE_CASE),
        Regex("\\bemi\\b", RegexOption.IGNORE_CASE),
        Regex("\\bno[-\\s]?cost\\b", RegexOption.IGNORE_CASE),
        Regex("\\bconvert\\s+your\\b", RegexOption.IGNORE_CASE),
        Regex("\\bavl\\s+(?:bal(?:ance)?|limit)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bavailable\\s+(?:balance|limit)\\b", RegexOption.IGNORE_CASE)
    )

    // OTP codes are 4–8 standalone digits; context phrases flag OTP/authorization alerts.
    private val OTP_CODE_REGEX = Regex("\\b[0-9]{4,8}\\b")
    private val OTP_CONTEXT_PHRASES = listOf(
        "is your otp", "otp is", "one time password", "verification code",
        "secret code", "use this code", "do not share", "never share",
        "valid for ", "valid till ", "to approve request", "mandate request"
    )

    /**
     * Parses unstructured bank/UPI/Card SMS strings into structured ExpenseEntity.
     *
     * Amount selection is anchored to the transaction verb first (never simply
     * the first currency-prefixed number), balance windows are excluded, and
     * OTP-only / promo-shaped messages are rejected. A date found in the body
     * wins over [fallbackTimestamp]; when the body carries no date the fallback
     * (the SMS timestamp or the paste time, supplied by the caller) is used.
     */
    fun parseBankSms(
        smsText: String,
        fallbackTimestamp: Long = System.currentTimeMillis()
    ): ParseResult<ExpenseEntity> {
        val cleanText = smsText.trim()
        if (cleanText.isEmpty()) {
            return ParseResult(false, null, "Message is empty.")
        }

        val lower = cleanText.lowercase(Locale.ROOT)

        // Mask balance figures out before anything looks at numbers.
        val maskedText = BALANCE_WINDOW_REGEX.replace(cleanText, " ")

        // Extract the amount up front: the OTP guard needs to know whether a
        // verb-anchored transaction amount exists.
        val extractedAmount = extractAmount(maskedText)

        // 1. Reject only OTP/authorization alerts that carry no verb-anchored
        //    transaction amount. "Rs 500 debited. OTP 123456 is your OTP…" is a
        //    real transaction; "OTP 123456 is your OTP for login" is not.
        if (isOtpOnlyAlert(lower, hasVerbAnchoredAmount = extractedAmount?.second == true)) {
            return ParseResult(false, null, "Ignored: OTP or authorization-only message.")
        }

        // 2. Require a completed-transaction signal (debited/credited/paid/…)
        //    before this can become a ledger row at all.
        if (!COMPLETED_TRANSACTION_REGEX.containsMatchIn(cleanText)) {
            return ParseResult(false, null, "Ignored: No completed financial transaction found.")
        }

        // 3. Promo-shaped vocabulary (cashback, offers, EMI, avl bal, …) is
        //    rejected unless a completed transaction with an amount is present.
        if (isPromoShaped(lower) && !hasCompletedTransactionWithAmount(maskedText)) {
            return ParseResult(false, null, "Ignored: Promotional offer, not a completed transaction.")
        }

        // 4. Detect Debit / Outflow vs Credit / Inflow
        val isCredit = isCreditTransaction(lower)
        val isDebit = isDebitTransaction(lower)

        // If neither debit nor credit is explicitly signaled, reject as non-financial text
        if (!isCredit && !isDebit) {
            return ParseResult(false, null, "Ignored: No financial transaction action verb detected.")
        }

        val isIncome = isCredit && !isDebit

        // 5. Validate the extracted amount (already verb-anchored where possible).
        if (extractedAmount == null || extractedAmount.first <= 0.0) {
            return ParseResult(false, null, "Could not extract a valid financial transaction amount from text.")
        }
        val amountValue = extractedAmount.first

        // 6. Extract Account / Card identifier
        val accountMask = extractAccountOrCard(cleanText)

        // 7. Extract Merchant / Recipient
        val merchant = extractMerchant(cleanText)

        // 8. Extract Embedded Date (body date wins over the caller's fallback)
        val parsedTimestamp = extractDateFromText(cleanText, fallbackTimestamp) ?: fallbackTimestamp

        // 9. Determine Category from Merchant & Contextual Keywords
        val category = categorizeMerchant(merchant, cleanText, isIncome)

        // 10. Determine Payment Source
        val source = detectPaymentSource(cleanText, lower)

        // 11. Build Descriptive Context Note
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
            amount = amountValue,
            category = category,
            contextNote = note,
            timestamp = parsedTimestamp,
            isIncome = isIncome,
            connectedSource = source,
            location = merchant
        )

        val formattedAmount = if (amountValue % 1.0 == 0.0) {
            amountValue.toLong().toString()
        } else {
            String.format(Locale.ROOT, "%.2f", amountValue)
        }

        return ParseResult(
            success = true,
            item = expense,
            summary = "${if (isIncome) "Income" else "Expense"} of ₹$formattedAmount at $merchant parsed locally."
        )
    }

    /**
     * True only for OTP/authorization alerts: an OTP-looking code plus OTP/share
     * context, with no verb-anchored transaction amount anywhere in the message.
     */
    private fun isOtpOnlyAlert(lower: String, hasVerbAnchoredAmount: Boolean): Boolean {
        if (hasVerbAnchoredAmount) return false
        if (!OTP_CODE_REGEX.containsMatchIn(lower)) return false
        return OTP_CONTEXT_PHRASES.any { lower.contains(it) }
    }

    private fun isPromoShaped(lower: String): Boolean = PROMO_REGEXES.any { it.containsMatchIn(lower) }

    private fun hasCompletedTransactionWithAmount(maskedText: String): Boolean =
        COMPLETED_THEN_AMOUNT_REGEX.containsMatchIn(maskedText) ||
            AMOUNT_THEN_COMPLETED_REGEX.containsMatchIn(maskedText)

    private fun isCreditTransaction(lower: String): Boolean {
        return lower.contains("credited") ||
                lower.contains("received") ||
                lower.contains("salary") ||
                lower.contains("refund") ||
                lower.contains("cashback") ||
                lower.contains("deposited") ||
                lower.contains("reversal") ||
                lower.contains("reversed") ||
                lower.contains("credit of") ||
                lower.contains("transferred from") ||
                lower.contains("dividend")
    }

    private fun isDebitTransaction(lower: String): Boolean {
        val transfersFrom = lower.contains("transferred from")
        val transfersTo = lower.contains("transferred to")
        // A bare "transferred" with no direction reads as money out.
        val bareTransferred = !transfersFrom && !transfersTo &&
            Regex("\\btransferred\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)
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
                transfersTo ||
                bareTransferred ||
                lower.contains("vpa") ||
                lower.contains("txn of") ||
                lower.contains("transaction of") ||
                lower.contains("ordered")
    }

    /**
     * Extracts the transaction amount from balance-masked text.
     * Order: verb-anchored ("debited by Rs 500"), then amount-then-verb
     * ("Rs 1,00,000 debited"), then any currency-prefixed number. The second
     * component of the returned pair flags verb-anchored extractions.
     */
    private fun extractAmount(text: String): Pair<Double, Boolean>? {
        val verbThenAmount = Regex(
            "\\b(?:$COMPLETED_VERB|refund\\s+of|payment\\s+of|debit\\s+of|txn\\s+of|transaction\\s+of)" +
                "\\s+(?:by|with|of|as|for|towards)?\\s*(?:$CURRENCY\\s*)?($AMOUNT_NUMBER)",
            RegexOption.IGNORE_CASE
        )
        val amountThenVerb = Regex(
            "(?:$CURRENCY\\s*)?($AMOUNT_NUMBER)" +
                "(?:\\s+(?:is|was|has\\s+been|been|successfully|just))*\\s+\\b$COMPLETED_VERB\\b",
            RegexOption.IGNORE_CASE
        )
        val currencyPrefixed = Regex(
            "(?:$CURRENCY)\\s*($AMOUNT_NUMBER)",
            RegexOption.IGNORE_CASE
        )

        for ((regex, anchored) in listOf(
            verbThenAmount to true,
            amountThenVerb to true,
            currencyPrefixed to false
        )) {
            val match = regex.find(text) ?: continue
            val group = match.groups[1]?.value?.replace(",", "")?.trim() ?: continue
            val parsed = group.toDoubleOrNull()
            if (parsed != null && parsed > 0.0 && parsed < 100_000_000.0) {
                return parsed to anchored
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

    private val MONTHS = mapOf(
        "jan" to 0, "feb" to 1, "mar" to 2, "apr" to 3, "may" to 4, "jun" to 5,
        "jul" to 6, "aug" to 7, "sep" to 8, "oct" to 9, "nov" to 10, "dec" to 11
    )

    private val DATE_REGEX = Regex(
        "[0-9]{1,2}[-/][A-Za-z]{3,}[-/][0-9]{2,4}|" +
            "[0-9]{1,2}[-/][0-9]{1,2}[-/][0-9]{2,4}|" +
            "[0-9]{4}-[0-9]{2}-[0-9]{2}|" +
            "[A-Za-z]{3,}\\s+[0-9]{1,2},\\s*[0-9]{4}",
        RegexOption.IGNORE_CASE
    )

    /**
     * Parses the first date embedded in the message body. Supports
     * dd-MM-yy / dd-MM-yyyy / dd/MM/yy / dd/MM/yyyy, dd-MMM-yy(yyyy),
     * yyyy-MM-dd and "MMM dd, yyyy". Two-digit years pivot 00–69 → 2000s and
     * 70–99 → 1900s. The returned timestamp keeps [fallbackTimestamp]'s
     * time-of-day (the date fields are replaced on a calendar seeded from the
     * fallback epoch), so the timezone comes from the given epoch millis.
     * Returns null when the body carries no usable date.
     */
    private fun extractDateFromText(text: String, fallbackTimestamp: Long): Long? {
        for (match in DATE_REGEX.findAll(text)) {
            val dateStr = match.value.trim()
            val parts = parseDateParts(dateStr) ?: continue
            val (year, month, day) = parts
            if (month !in 0..11 || day !in 1..31 || year !in 1970..2100) continue

            val cal = Calendar.getInstance()
            cal.timeInMillis = fallbackTimestamp
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month)
            cal.set(Calendar.DAY_OF_MONTH, day)
            return cal.timeInMillis
        }
        return null
    }

    /** Splits a matched date string into (year, month 0-11, day), or null. */
    private fun parseDateParts(dateStr: String): Triple<Int, Int, Int>? {
        // ISO: yyyy-MM-dd
        Regex("^(\\d{4})-(\\d{1,2})-(\\d{1,2})$").find(dateStr)?.let { m ->
            val year = m.groupValues[1].toIntOrNull() ?: return null
            val month = (m.groupValues[2].toIntOrNull() ?: return null) - 1
            val day = m.groupValues[3].toIntOrNull() ?: return null
            return Triple(year, month, day)
        }
        // dd[-/]MM[-/]yy(yy)
        Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{2}|\\d{4})$").find(dateStr)?.let { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return null
            val month = (m.groupValues[2].toIntOrNull() ?: return null) - 1
            val year = pivotTwoDigitYear(m.groupValues[3].toIntOrNull() ?: return null)
            return Triple(year, month, day)
        }
        // dd[-/]MMM[-/]yy(yy)
        Regex("^(\\d{1,2})[-/]([A-Za-z]{3,})[-/](\\d{2}|\\d{4})$").find(dateStr)?.let { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return null
            val month = MONTHS[m.groupValues[2].take(3).lowercase(Locale.ROOT)] ?: return null
            val year = pivotTwoDigitYear(m.groupValues[3].toIntOrNull() ?: return null)
            return Triple(year, month, day)
        }
        // "MMM dd, yyyy"
        Regex("^([A-Za-z]{3,})\\s+(\\d{1,2}),\\s*(\\d{4})$").find(dateStr)?.let { m ->
            val month = MONTHS[m.groupValues[1].take(3).lowercase(Locale.ROOT)] ?: return null
            val day = m.groupValues[2].toIntOrNull() ?: return null
            val year = m.groupValues[3].toIntOrNull() ?: return null
            return Triple(year, month, day)
        }
        return null
    }

    /** Two-digit-year pivot: 00–69 → 2000s, 70–99 → 1900s. */
    private fun pivotTwoDigitYear(year: Int): Int =
        if (year in 0..69) 2000 + year else 1900 + year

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

    // =========================================================================
    // MERCHANT CATEGORY CLASSIFICATION (word-boundary matched)
    // =========================================================================

    /**
     * Short stems that collide inside unrelated words — steam (t**ea**m → Food),
     * pa**rent**al, pub**lic**, a**market**place, — are only matched against the
     * merchant token, never scanned through the whole message body, and always
     * with word boundaries.
     */
    private val AMBIGUOUS_STEMS = setOf("tea", "rent", "gas", "lic", "market", "game", "cab")

    private class CategoryBranch(val category: String, val keywords: List<String>)

    private val CATEGORY_BRANCHES = listOf(
        CategoryBranch(
            "Food",
            listOf(
                "swiggy", "zomato", "starbucks", "coffee", "cafe", "bistro",
                "sweetgreen", "food", "restaurant", "dining", "grocery", "market",
                "blinkit", "zepto", "instamart", "bigbasket", "mcdonald", "kfc",
                "subway", "domino", "whole foods", "trader joe", "deli", "bakery",
                "kitchen", "snack", "tea"
            )
        ),
        CategoryBranch(
            "Travel",
            listOf(
                "uber", "ola", "rapido", "metro", "lyft", "transit", "transport",
                "fuel", "petrol", "diesel", "shell", "hpcl", "iocl", "flight",
                "airline", "cab", "train", "irctc", "makemytrip", "fastag",
                "toll", "parking", "tfl", "travel"
            )
        ),
        CategoryBranch(
            "Shopping",
            listOf(
                "amazon", "flipkart", "myntra", "store", "shop", "apple",
                "zara", "nike", "ikea", "uniqlo", "h&m", "decathlon", "adidas",
                "clothing", "hardware", "supplies", "target", "electronics"
            )
        ),
        CategoryBranch(
            "Health",
            listOf(
                "gym", "fitness", "cult.fit", "pharmacy", "apollo", "medplus",
                "1mg", "pharmeasy", "clinic", "doctor", "hospital", "climbing",
                "health", "dental", "medical"
            )
        ),
        CategoryBranch(
            "Learning",
            listOf(
                "book", "course", "coursera", "udemy", "workshop", "seminar",
                "kindle", "audible", "learning", "education", "tuition", "substack"
            )
        ),
        CategoryBranch(
            "Entertainment",
            listOf(
                "netflix", "spotify", "youtube", "hotstar", "prime video",
                "steam", "cinema", "movie", "ticket", "bookmyshow", "pvr",
                "inox", "game", "playstation", "entertainment"
            )
        ),
        CategoryBranch(
            "Utilities",
            listOf(
                "electricity", "water", "wifi", "broadband", "airtel", "jio",
                "bescom", "gas", "utility", "recharge", "maintenance", "rent"
            )
        ),
        CategoryBranch(
            "Investment",
            listOf(
                "zerodha", "groww", "kuvera", "indmoney", "sip", "mutual fund",
                "investment", "deposit", "insurance", "lic", "stock"
            )
        )
    )

    private class CategoryMatcher(val category: String, val patterns: List<Pair<String, Regex>>)

    /** Precompiled keyword table: word-boundary regex per keyword, once. */
    private val CATEGORY_MATCHERS: List<CategoryMatcher> = CATEGORY_BRANCHES.map { branch ->
        CategoryMatcher(
            branch.category,
            branch.keywords.map { keyword ->
                keyword to Regex("\\b${Regex.escape(keyword)}\\b", RegexOption.IGNORE_CASE)
            }
        )
    }

    /**
     * Classifies from the merchant token first; only when the merchant token
     * yields nothing do we fall back to scanning the full message body — and
     * the body scan never uses the ambiguous stems.
     */
    private fun categorizeMerchant(merchant: String, fullText: String, isIncome: Boolean): String {
        if (isIncome) return "Income"

        val merchantToken = merchant.lowercase(Locale.ROOT)
        categorizeFrom(merchantToken, allowAmbiguous = true)?.let { return it }

        val body = fullText.lowercase(Locale.ROOT)
        return categorizeFrom(body, allowAmbiguous = false) ?: "Other"
    }

    private fun categorizeFrom(text: String, allowAmbiguous: Boolean): String? {
        for (branch in CATEGORY_MATCHERS) {
            for ((keyword, regex) in branch.patterns) {
                if (!allowAmbiguous && keyword in AMBIGUOUS_STEMS) continue
                if (regex.containsMatchIn(text)) return branch.category
            }
        }
        return null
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
            tags.any { it.equals("Strategy", ignoreCase = true) } || lower.contains("#strategy") || lower.contains("strategy") || lower.contains("roadmap") || lower.contains("goal") -> "Strategy"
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
