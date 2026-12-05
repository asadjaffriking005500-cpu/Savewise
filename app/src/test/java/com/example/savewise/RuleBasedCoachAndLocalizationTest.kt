package com.example.savewise

import com.example.savewise.data.remote.AiSavingsCoachService
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.BudgetHealth
import com.example.savewise.domain.model.CategoryBudget
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.GoalStatus
import com.example.savewise.domain.model.MonthlyComparison
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.domain.usecase.FinanceCalculator
import com.example.savewise.domain.usecase.RuleBasedCoachEngine
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.StringsProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleBasedCoachAndLocalizationTest {

    @Test
    fun `daily tip and fallback coach report work in English and Roman Urdu`() {
        val summary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-04",
            initialOpeningBalancePaisa = 0L,
            allTransactions = emptyList(),
            goals = emptyList(),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = emptyList()
        )
        val goals = listOf(
            SavingsGoal(
                id = "g1",
                ownerScope = "u1",
                name = "Bike",
                category = "Bike",
                targetAmountPaisa = 15_000_000L,
                savedAmountPaisa = 3_000_000L,
                plannedMonthlyPaisa = 1_500_000L,
                targetDateMillis = 1790000000000L,
                status = GoalStatus.ACTIVE,
                localUpdatedAtMillis = 0L
            )
        )
        val budgetHealth = listOf(
            BudgetHealth(
                budget = CategoryBudget("b1", "u1", "2026-04", "Food", 1_000_000L, localUpdatedAtMillis = 0L),
                spentPaisa = 920_000L,
                usageFraction = 0.92f,
                usagePercent = 92
            )
        )

        val enTip = RuleBasedCoachEngine.generateDailyTip(summary, goals, budgetHealth, AppLanguage.EN)
        val urTip = RuleBasedCoachEngine.generateDailyTip(summary, goals, budgetHealth, AppLanguage.UR_ROMAN)
        assertTrue(enTip.message.contains("Food"))
        assertTrue(urTip.message.contains("Food"))

        val enReport = RuleBasedCoachEngine.generateFallbackCoachReport(summary, goals, budgetHealth, AppLanguage.EN)
        val urReport = RuleBasedCoachEngine.generateFallbackCoachReport(summary, goals, budgetHealth, AppLanguage.UR_ROMAN)
        assertTrue(enReport.contains("SaveWise"))
        assertTrue(urReport.contains("SaveWise"))
    }

    @Test
    fun `structured rule based plan covers zero baseline and active ledger in English and Roman Urdu`() {
        val zeroSummary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-04",
            initialOpeningBalancePaisa = 0L,
            allTransactions = emptyList(),
            goals = emptyList(),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = emptyList()
        )

        val zeroPlanEn = RuleBasedCoachEngine.generateStructuredPlan(zeroSummary, emptyList(), emptyList(), AppLanguage.EN)
        val zeroPlanUr = RuleBasedCoachEngine.generateStructuredPlan(zeroSummary, emptyList(), emptyList(), AppLanguage.UR_ROMAN)

        assertFalse(zeroPlanEn.isAiGenerated)
        assertTrue(zeroPlanEn.savingTips.isNotEmpty())
        assertTrue(zeroPlanEn.budgetSuggestions.isNotEmpty())
        assertTrue(zeroPlanEn.futureProjectionSummary.contains("Rs. 36,500"))
        assertTrue(zeroPlanEn.advisoryNote.contains("0% return"))
        assertTrue(zeroPlanUr.advisoryNote.contains("0% munafay"))

        val txs = listOf(
            FinanceTransaction(
                id = "t1",
                ownerScope = "u1",
                type = TransactionType.SALARY,
                amountPaisa = 10_000_000L,
                category = "Salary",
                description = "Monthly Salary",
                paymentMethod = "Bank Transfer",
                monthKey = "2026-04",
                occurredAtMillis = 1775000000000L,
                localUpdatedAtMillis = 1775000000000L
            ),
            FinanceTransaction(
                id = "t2",
                ownerScope = "u1",
                type = TransactionType.EXPENSE,
                amountPaisa = 4_000_000L,
                category = "Groceries",
                description = "Rashan",
                paymentMethod = "Cash",
                monthKey = "2026-04",
                occurredAtMillis = 1775100000000L,
                localUpdatedAtMillis = 1775100000000L
            ),
            FinanceTransaction(
                id = "t3",
                ownerScope = "u1",
                type = TransactionType.SAVINGS_ALLOCATION,
                amountPaisa = 2_000_000L,
                category = "Emergency Fund",
                description = "Goal deposit",
                paymentMethod = "Bank Transfer",
                monthKey = "2026-04",
                linkedGoalId = "g1",
                occurredAtMillis = 1775200000000L,
                localUpdatedAtMillis = 1775200000000L
            )
        )
        val activeSummary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-04",
            initialOpeningBalancePaisa = 0L,
            allTransactions = txs,
            goals = emptyList(),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = emptyList()
        )
        val comparisons = listOf(
            MonthlyComparison("2026-03", 10_000_000L, 5_000_000L, 1_500_000L),
            MonthlyComparison("2026-04", 10_000_000L, 4_000_000L, 2_000_000L)
        )

        val activePlanEn = RuleBasedCoachEngine.generateStructuredPlan(
            summary = activeSummary,
            goals = emptyList(),
            budgetHealth = emptyList(),
            language = AppLanguage.EN,
            comparisons = comparisons
        )
        assertTrue(activePlanEn.budgetSuggestions.any { it.contains("Groceries") })
        assertTrue(activePlanEn.futureProjectionSummary.contains("3 months"))
        assertTrue(activePlanEn.futureProjectionSummary.contains("12 months"))
    }

    @Test
    fun `strict JSON parser handles bilingual Gemini structured output and rejects malformed input`() {
        val rawEn = """
            {
              "headline": "Strong 20% Savings Rate",
              "savingTips": ["Cut dining out by Rs. 2,000", "Keep Rs. 100 daily challenge active"],
              "budgetSuggestions": ["Set Groceries cap at Rs. 35,000"],
              "futureProjectionSummary": "At Rs. 20,000/mo, 3M = Rs. 60,000, 6M = Rs. 120,000, 12M = Rs. 240,000 (0% return).",
              "advisoryNote": "Advisory only based on your recorded ledger."
            }
        """.trimIndent()
        val parsedEn = AiSavingsCoachService.parseStructuredCoachJson(rawEn, AppLanguage.EN)
        assertTrue(parsedEn.isAiGenerated)
        assertEquals(AppLanguage.EN, parsedEn.language)
        assertEquals("Strong 20% Savings Rate", parsedEn.headline)
        assertEquals(2, parsedEn.savingTips.size)
        assertEquals(1, parsedEn.budgetSuggestions.size)
        assertTrue(parsedEn.futureProjectionSummary.contains("12M"))

        val rawUr = """
            {
              "headline": "Behtareen Bachat Mansooba",
              "savingTips": ["Petrol aur chai ka kharch Rs. 1,500 kam karein"],
              "budgetSuggestions": ["Food budget Rs. 18,000 par mehdood rakhein"],
              "futureProjectionSummary": "Mahana Rs. 15,000 bachat par 12 mahinay mein Rs. 180,000 jama ho sakte hain (0% munafa).",
              "advisoryNote": "Yeh sirf aapke hisab par mabni mashwara hai."
            }
        """.trimIndent()
        val parsedUr = AiSavingsCoachService.parseStructuredCoachJson(rawUr, AppLanguage.UR_ROMAN)
        assertEquals(AppLanguage.UR_ROMAN, parsedUr.language)
        assertEquals("Behtareen Bachat Mansooba", parsedUr.headline)

        assertThrows(IllegalArgumentException::class.java) {
            AiSavingsCoachService.parseStructuredCoachJson("not json", AppLanguage.EN)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiSavingsCoachService.parseStructuredCoachJson("{}", AppLanguage.EN)
        }
    }

    @Test
    fun `ai coach service enforces authentication gating and builds accurate ledger snapshot`() {
        val unauthenticated = AiSavingsCoachService(isUserAuthenticated = { false })
        val authenticated = AiSavingsCoachService(isUserAuthenticated = { true })

        assertFalse(unauthenticated.canUseCloudAi())
        assertTrue(authenticated.canUseCloudAi())

        val summary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-04",
            initialOpeningBalancePaisa = 0L,
            allTransactions = emptyList(),
            goals = emptyList(),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = emptyList()
        )
        val snapshot = authenticated.buildFinancialSnapshotContext(
            summary = summary,
            goals = emptyList(),
            budgetHealth = emptyList(),
            language = AppLanguage.UR_ROMAN,
            comparisons = listOf(MonthlyComparison("2026-04", 0L, 0L, 0L))
        )
        assertTrue(snapshot.contains("Response Language: Roman Urdu"))
        assertTrue(snapshot.contains("Has Recorded Financial Activity This Month: false"))
        assertTrue(snapshot.contains("2026-04"))
    }

    @Test
    fun `month shifting handles year boundaries accurately`() {
        assertEquals("2025-12", DateUtils.shiftMonthKey("2026-01", -1))
        assertEquals("2026-01", DateUtils.shiftMonthKey("2025-12", 1))
        assertEquals("SaveWise", StringsProvider.get(AppLanguage.EN).appName)
        assertEquals("SaveWise", StringsProvider.get(AppLanguage.UR_ROMAN).appName)
    }
}

