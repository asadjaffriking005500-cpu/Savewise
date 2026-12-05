package com.example.savewise

import com.example.savewise.domain.model.CategoryBudget
import com.example.savewise.domain.model.DebtDirection
import com.example.savewise.domain.model.DebtRecord
import com.example.savewise.domain.model.DebtStatus
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.GoalStatus
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.domain.usecase.FinanceCalculator
import com.example.savewise.utils.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class FinanceCalculatorTest {

    @Test
    fun `money formatter parses and formats PKR with exact paisa`() {
        assertEquals(125_000L, MoneyFormatter.parseRupeesToPaisa("1250"))
        assertEquals(125_050L, MoneyFormatter.parseRupeesToPaisa("1,250.50"))
        assertNull(MoneyFormatter.parseRupeesToPaisa("-50"))
        assertEquals("Rs. 1,250", MoneyFormatter.formatPkr(125_000L, showDecimalsIfNonZero = false))
        assertEquals("Rs. 1,250.50", MoneyFormatter.formatPkr(125_050L, showDecimalsIfNonZero = true))
    }

    @Test
    fun `monthly summary carries balance forward and does not double count savings`() {
        val janSalary = FinanceTransaction(
            id = "t1",
            ownerScope = "u1",
            type = TransactionType.SALARY,
            amountPaisa = 10_000_000L, // Rs. 100,000
            category = "Salary",
            description = "Jan Salary",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-01",
            occurredAtMillis = 1767225600000L,
            localUpdatedAtMillis = 1767225600000L
        )
        val janExpense = FinanceTransaction(
            id = "t2",
            ownerScope = "u1",
            type = TransactionType.EXPENSE,
            amountPaisa = 3_000_000L, // Rs. 30,000
            category = "Rent",
            description = "Rent",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-01",
            occurredAtMillis = 1767312000000L,
            localUpdatedAtMillis = 1767312000000L
        )
        val febIncome = FinanceTransaction(
            id = "t3",
            ownerScope = "u1",
            type = TransactionType.INCOME,
            amountPaisa = 2_000_000L, // Rs. 20,000
            category = "Freelance",
            description = "Project",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-02",
            occurredAtMillis = 1769904000000L,
            localUpdatedAtMillis = 1769904000000L
        )
        val febExpense = FinanceTransaction(
            id = "t4",
            ownerScope = "u1",
            type = TransactionType.EXPENSE,
            amountPaisa = 1_500_000L, // Rs. 15,000
            category = "Food",
            description = "Groceries",
            paymentMethod = "Cash",
            monthKey = "2026-02",
            occurredAtMillis = 1769990400000L,
            localUpdatedAtMillis = 1769990400000L
        )
        val febRefund = FinanceTransaction(
            id = "t5",
            ownerScope = "u1",
            type = TransactionType.REFUND,
            amountPaisa = 500_000L, // Rs. 5,000
            category = "Food",
            description = "Order refund",
            paymentMethod = "Cash",
            monthKey = "2026-02",
            occurredAtMillis = 1770076800000L,
            localUpdatedAtMillis = 1770076800000L
        )
        val febSavings = FinanceTransaction(
            id = "t6",
            ownerScope = "u1",
            type = TransactionType.SAVINGS_ALLOCATION,
            amountPaisa = 1_000_000L, // Rs. 10,000
            category = "Savings Goal",
            description = "Emergency",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-02",
            occurredAtMillis = 1770163200000L,
            localUpdatedAtMillis = 1770163200000L
        )

        val goal = SavingsGoal(
            id = "g1",
            ownerScope = "u1",
            name = "Emergency",
            category = "Emergency Fund",
            targetAmountPaisa = 5_000_000L,
            savedAmountPaisa = 1_000_000L,
            plannedMonthlyPaisa = 1_000_000L,
            targetDateMillis = 1780000000000L,
            status = GoalStatus.ACTIVE,
            localUpdatedAtMillis = 1770163200000L
        )

        val summary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-02",
            initialOpeningBalancePaisa = 500_000L, // Rs. 5,000
            allTransactions = listOf(janSalary, janExpense, febIncome, febExpense, febRefund, febSavings),
            goals = listOf(goal),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = emptyList()
        )

        // Carry-forward = 5,000 + 100,000 - 30,000 = 75,000 (7,500,000 paisa)
        assertEquals(7_500_000L, summary.openingBalancePaisa)
        assertEquals(2_000_000L, summary.monthlyIncomePaisa)
        // Net Feb Expenses = 15,000 - 5,000 = 10,000 (1,000,000 paisa)
        assertEquals(1_000_000L, summary.monthlyExpensesPaisa)
        assertEquals(1_000_000L, summary.monthlySavingsAllocatedPaisa)
        // Available = 75,000 + 20,000 - 10,000 - 10,000 = 75,000
        assertEquals(7_500_000L, summary.availableBalancePaisa)
        assertEquals(1_000_000L, summary.totalAllocatedSavingsPaisa)
        assertEquals(50, summary.savingsRatePercent)
    }

    @Test
    fun `future savings calculator exact daily milestones match 30 90 180 365 days`() {
        val rs100Paisa = 10_000L
        assertEquals(300_000L, FinanceCalculator.calculateExactDaysProjection(rs100Paisa, 0L, 30)) // Rs. 3,000
        assertEquals(900_000L, FinanceCalculator.calculateExactDaysProjection(rs100Paisa, 0L, 90)) // Rs. 9,000
        assertEquals(1_800_000L, FinanceCalculator.calculateExactDaysProjection(rs100Paisa, 0L, 180)) // Rs. 18,000
        assertEquals(3_650_000L, FinanceCalculator.calculateExactDaysProjection(rs100Paisa, 0L, 365)) // Rs. 36,500
    }

    @Test
    fun `future projection computes 12 calendar months with daily and monthly savings`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val result = FinanceCalculator.calculateFutureProjection(
            dailyAmountPaisa = 10_000L, // Rs. 100/day
            weeklyAmountPaisa = 0L,
            monthlyAmountPaisa = 500_000L, // Rs. 5,000/mo
            startingSavingsPaisa = 1_000_000L, // Rs. 10,000
            durationMonths = 12,
            startDateMillis = cal.timeInMillis
        )
        // 2026 is non-leap year => 365 days => 365 * 100 + 12 * 5,000 + 10,000 = 36,500 + 60,000 + 10,000 = Rs. 106,500
        assertEquals(365, result.totalDays)
        assertEquals(10_650_000L, result.projectedTotalPaisa)
        assertEquals(13, result.points.size)
    }

    @Test
    fun `multi month comparison and debt totals aggregate accurately`() {
        val debts = listOf(
            DebtRecord("d1", "u1", DebtDirection.BORROWED, "Ali", 500_000L, 200_000L, DebtStatus.PARTIAL, null, 0L, 0L, 0L),
            DebtRecord("d2", "u1", DebtDirection.LENT, "Sara", 800_000L, 300_000L, DebtStatus.PARTIAL, null, 0L, 0L, 0L)
        )
        val summary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-03",
            initialOpeningBalancePaisa = 1_000_000L,
            allTransactions = emptyList(),
            goals = emptyList(),
            challenges = emptyList(),
            debts = debts,
            budgets = listOf(CategoryBudget("b1", "u1", "2026-03", "Food", 2_000_000L, localUpdatedAtMillis = 0L))
        )
        assertEquals(300_000L, summary.outstandingBorrowedDebtPaisa)
        assertEquals(500_000L, summary.moneyOwedToMePaisa)
        assertEquals(1_500_000L, summary.totalAssetsTrackedPaisa)
        assertEquals(2_000_000L, summary.budgetTargetPaisa)

        val comparisons = FinanceCalculator.calculateMultiMonthComparison("2026-03", 3, emptyList())
        assertEquals(listOf("2026-01", "2026-02", "2026-03"), comparisons.map { it.monthKey })
    }

    @Test
    fun `desc ordered refund before expense still nets category spending accurately`() {
        val descRefund = FinanceTransaction(
            id = "r1",
            ownerScope = "u1",
            type = TransactionType.REFUND,
            amountPaisa = 400_000L, // Rs. 4,000
            category = "Shopping",
            description = "Returned jacket",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-03",
            occurredAtMillis = 1772600000000L,
            localUpdatedAtMillis = 1772600000000L
        )
        val earlierExpense = FinanceTransaction(
            id = "e1",
            ownerScope = "u1",
            type = TransactionType.EXPENSE,
            amountPaisa = 1_000_000L, // Rs. 10,000
            category = "Shopping",
            description = "Clothing",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-03",
            occurredAtMillis = 1772500000000L,
            localUpdatedAtMillis = 1772500000000L
        )
        val summary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-03",
            initialOpeningBalancePaisa = 0L,
            allTransactions = listOf(descRefund, earlierExpense),
            goals = emptyList(),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = listOf(CategoryBudget("b1", "u1", "2026-03", "Shopping", 1_000_000L, localUpdatedAtMillis = 0L))
        )
        assertEquals(600_000L, summary.monthlyExpensesPaisa)
        assertEquals(1, summary.categoryBreakdown.size)
        assertEquals("Shopping", summary.categoryBreakdown.first().category)
        assertEquals(600_000L, summary.categoryBreakdown.first().amountPaisa)

        val health = FinanceCalculator.calculateBudgetHealth(
            monthKey = "2026-03",
            budgets = listOf(CategoryBudget("b1", "u1", "2026-03", "Shopping", 1_000_000L, localUpdatedAtMillis = 0L)),
            transactions = listOf(descRefund, earlierExpense)
        )
        assertEquals(600_000L, health.first().spentPaisa)
        assertEquals(60, health.first().usagePercent)
    }

    @Test
    fun `withdrawing savings from a prior month increases available balance in current month`() {
        val janIncome = FinanceTransaction(
            id = "i1",
            ownerScope = "u1",
            type = TransactionType.SALARY,
            amountPaisa = 5_000_000L,
            category = "Salary",
            description = "Jan Salary",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-01",
            occurredAtMillis = 1767225600000L,
            localUpdatedAtMillis = 1767225600000L
        )
        val janAllocation = FinanceTransaction(
            id = "s1",
            ownerScope = "u1",
            type = TransactionType.SAVINGS_ALLOCATION,
            amountPaisa = 2_000_000L,
            category = "Emergency Fund",
            description = "Saved",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-01",
            occurredAtMillis = 1767312000000L,
            localUpdatedAtMillis = 1767312000000L
        )
        val febWithdrawal = FinanceTransaction(
            id = "s2",
            ownerScope = "u1",
            type = TransactionType.SAVINGS_WITHDRAWAL,
            amountPaisa = 1_500_000L,
            category = "Emergency Fund",
            description = "Withdrawn",
            paymentMethod = "Bank Transfer",
            monthKey = "2026-02",
            occurredAtMillis = 1769904000000L,
            localUpdatedAtMillis = 1769904000000L
        )
        val febSummary = FinanceCalculator.calculateMonthlySummary(
            monthKey = "2026-02",
            initialOpeningBalancePaisa = 0L,
            allTransactions = listOf(febWithdrawal, janAllocation, janIncome),
            goals = listOf(
                SavingsGoal("g1", "u1", "Emergency", "Emergency Fund", 5_000_000L, 500_000L, 0L, 1780000000000L, GoalStatus.ACTIVE, localUpdatedAtMillis = 0L)
            ),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = emptyList()
        )
        // Jan closing available balance = 5,000,000 - 2,000,000 = 3,000,000
        assertEquals(3_000_000L, febSummary.openingBalancePaisa)
        // Display savings KPI is clamped >= 0, while available balance gets +1,500,000 returned
        assertEquals(0L, febSummary.monthlySavingsAllocatedPaisa)
        assertEquals(4_500_000L, febSummary.availableBalancePaisa)
        assertEquals(500_000L, febSummary.totalAllocatedSavingsPaisa)
    }

    @Test
    fun `date utils today and week boundaries exclude future dates`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 10, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis
        val startToday = com.example.savewise.utils.DateUtils.startOfTodayMillis(now)
        val endToday = com.example.savewise.utils.DateUtils.endOfTodayMillis(now)
        val startWeek = com.example.savewise.utils.DateUtils.startOfWeekMillis(now)
        val endWeek = com.example.savewise.utils.DateUtils.endOfWeekMillis(now)

        assertEquals(true, now in startToday until endToday)
        assertEquals(false, (endToday + 1000L) in startToday until endToday)
        assertEquals(true, now in startWeek until endWeek)
        assertEquals(false, (endWeek + 1000L) in startWeek until endWeek)
    }
}
