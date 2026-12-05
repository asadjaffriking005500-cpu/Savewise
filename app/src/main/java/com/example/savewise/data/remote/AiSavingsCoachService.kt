package com.example.savewise.data.remote

import android.util.Log
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.BudgetHealth
import com.example.savewise.domain.model.CoachStructuredPlan
import com.example.savewise.domain.model.CoachTip
import com.example.savewise.domain.model.MonthlyComparison
import com.example.savewise.domain.model.MonthlySummary
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.utils.MoneyFormatter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiSavingsCoach"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiSavingsCoachService(
    private val isUserAuthenticated: () -> Boolean = {
        try {
            Firebase.auth.currentUser != null
        } catch (_: Exception) {
            false
        }
    }
) {

    fun canUseCloudAi(): Boolean = isUserAuthenticated()

    private fun requireAuthenticatedUser() {
        if (!isUserAuthenticated()) {
            throw SecurityException("Google Sign-In is required to analyze your account with Cloud AI.")
        }
    }

    private val systemPrompt = content {
        text(
            "You are SaveWise AI Savings Coach for users in Pakistan using PKR (Rs.). " +
                "Analyze ONLY the real authenticated user financial metrics provided in the prompt. " +
                "NEVER invent transactions, salaries, balances, or spending figures that were not provided. " +
                "If recorded income and expenses are both zero, acknowledge the zero baseline and give practical starter guidance without fabricating numbers. " +
                "Keep advice practical, concise, culturally relevant to Pakistan (groceries/rashan, fuel/petrol, utilities, daily chai/dining out, JazzCash/Easypaisa tracking, savings goals), " +
                "and frame all projections strictly as non-guaranteed advisory guidance assuming 0% investment return. " +
                "When asked for Roman Urdu, write natural, easy-to-read Roman Urdu."
        )
    }

    private val coachPlanSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short headline summarizing this month's financial plan"),
            "savingTips" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 actionable PKR saving tips strictly referencing provided metrics"
            ),
            "budgetSuggestions" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 concrete category budget adjustments based on actual spending or starter categories"
            ),
            "futureProjectionSummary" to Schema.string(
                description = "Realistic 3, 6, and 12-month savings projection narrative at 0% return using actual pace"
            ),
            "advisoryNote" to Schema.string(
                description = "Concise disclaimer noting guidance relies solely on recorded data without return guarantees"
            )
        )
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = coachPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val structuredPrimaryModel by lazy {
        createStructuredModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val structuredFallbackModel by lazy {
        createStructuredModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun buildFinancialSnapshotContext(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ): String {
        val hasRecordedActivity = summary.monthlyIncomePaisa > 0L ||
            summary.monthlyExpensesPaisa > 0L ||
            summary.monthlySavingsAllocatedPaisa > 0L ||
            summary.availableBalancePaisa != 0L

        val topCategories = if (summary.categoryBreakdown.isEmpty()) {
            "None recorded"
        } else {
            summary.categoryBreakdown.take(5).joinToString("; ") {
                "${it.category}: ${MoneyFormatter.formatPkr(it.amountPaisa, false)} (${(it.percentage * 100).toInt()}%)"
            }
        }
        val goalsText = if (goals.isEmpty()) {
            "None"
        } else {
            goals.take(4).joinToString("; ") {
                "${it.name}: saved ${MoneyFormatter.formatPkr(it.savedAmountPaisa, false)} / target ${MoneyFormatter.formatPkr(it.targetAmountPaisa, false)} (planned ${MoneyFormatter.formatPkr(it.plannedMonthlyPaisa, false)}/mo)"
            }
        }
        val budgetsText = if (budgetHealth.isEmpty()) {
            "None configured"
        } else {
            budgetHealth.take(4).joinToString("; ") {
                "${it.budget.category}: ${it.usagePercent}% used (${MoneyFormatter.formatPkr(it.spentPaisa, false)} / ${MoneyFormatter.formatPkr(it.budget.limitPaisa, false)})"
            }
        }
        val trendText = if (comparisons.isEmpty()) {
            "No multi-month history"
        } else {
            comparisons.takeLast(6).joinToString("; ") {
                "${it.monthKey}: Inc ${MoneyFormatter.formatCompactPkr(it.incomePaisa)} / Exp ${MoneyFormatter.formatCompactPkr(it.expensesPaisa)} / Sav ${MoneyFormatter.formatCompactPkr(it.savingsPaisa)}"
            }
        }
        val langLabel = if (language == AppLanguage.UR_ROMAN) "Roman Urdu" else "English"

        return """
            Response Language: $langLabel
            Has Recorded Financial Activity This Month: $hasRecordedActivity
            Month: ${summary.monthKey}
            Opening Balance: ${MoneyFormatter.formatPkr(summary.openingBalancePaisa, false)}
            Monthly Income: ${MoneyFormatter.formatPkr(summary.monthlyIncomePaisa, false)} (Salary: ${MoneyFormatter.formatPkr(summary.salaryIncomePaisa, false)}, Bonus/Extra: ${MoneyFormatter.formatPkr(summary.bonusAndOtherIncomePaisa, false)})
            Monthly Net Expenses: ${MoneyFormatter.formatPkr(summary.monthlyExpensesPaisa, false)}
            Actual Savings This Month: ${MoneyFormatter.formatPkr(summary.monthlySavingsAllocatedPaisa, false)} (${summary.savingsRatePercent}%)
            Total Cumulative Savings Tracked: ${MoneyFormatter.formatPkr(summary.totalAllocatedSavingsPaisa, false)}
            Available Cash Balance: ${MoneyFormatter.formatPkr(summary.availableBalancePaisa, false)}
            Budget Target: ${MoneyFormatter.formatPkr(summary.budgetTargetPaisa, false)} (${summary.budgetUsedPercent}% used)
            Daily Spending Average: ${MoneyFormatter.formatPkr(summary.dailySpendingAveragePaisa, false)}
            Outstanding Borrowed Udhar: ${MoneyFormatter.formatPkr(summary.outstandingBorrowedDebtPaisa, false)}
            Udhar Owed To User: ${MoneyFormatter.formatPkr(summary.moneyOwedToMePaisa, false)}
            Top Spending Categories: $topCategories
            Active Savings Goals: $goalsText
            Budget Health: $budgetsText
            Multi-Month Trend: $trendText
        """.trimIndent()
    }

    fun streamAdvice(
        userPrompt: String,
        history: List<Content>,
        snapshotContext: String
    ): Flow<String> = flow {
        requireAuthenticatedUser()
        val fullPrompt = """
            Verified Authenticated User Ledger Data (do not invent any other numbers):
            $snapshotContext

            User Request:
            $userPrompt
        """.trimIndent()

        val accumulated = runWithFallback(primaryModel, fallbackModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty response.")
        }
    }

    suspend fun generateStructuredCoachPlan(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ): Result<CoachStructuredPlan> {
        return try {
            requireAuthenticatedUser()
            val ctx = buildFinancialSnapshotContext(summary, goals, budgetHealth, language, comparisons)
            val langInstruction = if (language == AppLanguage.UR_ROMAN) {
                "Generate all JSON field values in natural Roman Urdu based strictly on the verified ledger snapshot above. Include 3-4 savingTips, 2-4 budgetSuggestions, and a realistic 3/6/12-month futureProjectionSummary assuming 0% investment return."
            } else {
                "Generate all JSON field values in clear English based strictly on the verified ledger snapshot above. Include 3-4 savingTips, 2-4 budgetSuggestions, and a realistic 3/6/12-month futureProjectionSummary assuming 0% investment return."
            }

            val jsonString = runWithFallback(structuredPrimaryModel, structuredFallbackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream("$ctx\n\n$langInstruction").collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString().trim()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty analysis."))
            }
            Result.success(parseStructuredCoachJson(jsonString, language))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate structured AI coach plan", e)
            Result.failure(e)
        }
    }

    suspend fun generateQuickTip(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage
    ): Result<CoachTip> {
        return try {
            requireAuthenticatedUser()
            val ctx = buildFinancialSnapshotContext(summary, goals, budgetHealth, language)
            val langInstruction = if (language == AppLanguage.UR_ROMAN) {
                "Give ONE short 2-sentence practical daily savings tip in Roman Urdu based strictly on the verified ledger data above."
            } else {
                "Give ONE short 2-sentence practical daily savings tip in English based strictly on the verified ledger data above."
            }
            val text = runWithFallback(primaryModel, fallbackModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream("$ctx\n\n$langInstruction").collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString().trim()
            }
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Empty AI tip"))
            } else {
                Result.success(
                    CoachTip(
                        title = if (language == AppLanguage.UR_ROMAN) "AI Bachat Mashwara" else "AI Daily Insight",
                        message = text,
                        categoryTag = "Gemini AI",
                        isAiGenerated = true
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate quick AI tip", e)
            Result.failure(e)
        }
    }

    companion object {
        fun parseStructuredCoachJson(
            rawJson: String,
            language: AppLanguage
        ): CoachStructuredPlan {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) {
                throw IllegalArgumentException("Structured AI response was empty.")
            }
            val obj = StrictJsonReader(trimmed).parseObject()
            val headline = (obj["headline"] as? String)?.trim().orEmpty()
                .ifBlank {
                    if (language == AppLanguage.UR_ROMAN) "SaveWise AI Bachat Plan" else "SaveWise AI Savings Plan"
                }

            val savingTips = (obj["savingTips"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()
            val budgetSuggestions = (obj["budgetSuggestions"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()
            val futureProjection = (obj["futureProjectionSummary"] as? String)?.trim().orEmpty()
            val advisoryNote = (obj["advisoryNote"] as? String)?.trim().orEmpty().ifBlank {
                if (language == AppLanguage.UR_ROMAN) {
                    "Yeh sirf aapke hisab par mabni mashwara hai, kisi munafay ki guarantee nahi."
                } else {
                    "Advisory guidance only based on your recorded ledger; projections assume 0% return."
                }
            }

            if (savingTips.isEmpty() && budgetSuggestions.isEmpty() && futureProjection.isBlank()) {
                throw IllegalArgumentException("Structured AI JSON did not contain coach recommendations.")
            }

            return CoachStructuredPlan(
                language = language,
                headline = headline,
                savingTips = savingTips,
                budgetSuggestions = budgetSuggestions,
                futureProjectionSummary = futureProjection,
                advisoryNote = advisoryNote,
                isAiGenerated = true
            )
        }
    }
}

/**
 * Pure-Kotlin strict JSON parser so responseSchema outputs deserialize identically
 * in both Android runtime and JVM unit tests without Android org.json stub exceptions.
 */
private class StrictJsonReader(private val src: String) {
    private var idx = 0

    fun parseObject(): Map<String, Any?> {
        skipWs()
        expect('{')
        val result = linkedMapOf<String, Any?>()
        skipWs()
        if (peek() == '}') {
            idx++
            return result
        }
        while (idx < src.length) {
            skipWs()
            val key = parseString()
            skipWs()
            expect(':')
            skipWs()
            val value = parseValue()
            result[key] = value
            skipWs()
            when (peek()) {
                ',' -> idx++
                '}' -> {
                    idx++
                    return result
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at position $idx")
            }
        }
        throw IllegalArgumentException("Unterminated JSON object")
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        val list = mutableListOf<Any?>()
        skipWs()
        if (peek() == ']') {
            idx++
            return list
        }
        while (idx < src.length) {
            skipWs()
            list += parseValue()
            skipWs()
            when (peek()) {
                ',' -> idx++
                ']' -> {
                    idx++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at position $idx")
            }
        }
        throw IllegalArgumentException("Unterminated JSON array")
    }

    private fun parseValue(): Any? {
        skipWs()
        return when (val c = peek()) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> {
                expectWord("true")
                true
            }
            'f' -> {
                expectWord("false")
                false
            }
            'n' -> {
                expectWord("null")
                null
            }
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected char '$c' at position $idx")
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (idx < src.length) {
            val c = src[idx++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (idx >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[idx++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (idx + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                            val code = src.substring(idx, idx + 4).toInt(16)
                            sb.append(code.toChar())
                            idx += 4
                        }
                        else -> throw IllegalArgumentException("Unknown escape '\\$esc'")
                    }
                }
                else -> sb.append(c)
            }
        }
        throw IllegalArgumentException("Unterminated JSON string")
    }

    private fun parseNumber(): Number {
        val start = idx
        if (peek() == '-') idx++
        while (idx < src.length && src[idx] in "0123456789.eE+-") idx++
        val token = src.substring(start, idx)
        return token.toLongOrNull() ?: token.toDouble()
    }

    private fun expectWord(word: String) {
        if (!src.startsWith(word, idx)) {
            throw IllegalArgumentException("Expected '$word' at position $idx")
        }
        idx += word.length
    }

    private fun expect(ch: Char) {
        if (idx >= src.length || src[idx] != ch) {
            throw IllegalArgumentException("Expected '$ch' at position $idx")
        }
        idx++
    }

    private fun peek(): Char =
        if (idx < src.length) src[idx] else throw IllegalArgumentException("Unexpected end of JSON")

    private fun skipWs() {
        while (idx < src.length && src[idx].isWhitespace()) idx++
    }
}
