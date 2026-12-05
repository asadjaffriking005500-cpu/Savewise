package com.example.savewise.domain.usecase

import com.example.savewise.domain.model.BudgetHealth
import com.example.savewise.domain.model.CategoryBudget
import com.example.savewise.domain.model.CategorySpending
import com.example.savewise.domain.model.DebtDirection
import com.example.savewise.domain.model.DebtRecord
import com.example.savewise.domain.model.DebtStatus
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.MonthlyComparison
import com.example.savewise.domain.model.MonthlySummary
import com.example.savewise.domain.model.ProjectionPoint
import com.example.savewise.domain.model.ProjectionResult
import com.example.savewise.domain.model.SavingsChallenge
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.utils.DateUtils
import java.util.Calendar
import kotlin.math.roundToInt

object FinanceCalculator {

    fun calculateMonthlySummary(
        monthKey: String,
        initialOpeningBalancePaisa: Long,
        allTransactions: List<FinanceTransaction>,
        goals: List<SavingsGoal>,
        challenges: List<SavingsChallenge>,
        debts: List<DebtRecord>,
        budgets: List<CategoryBudget>,
        monthlySavingsTargetPaisa: Long = 0L
    ): MonthlySummary {
        // Carry forward net cash flow from all months strictly before monthKey
        var carryForwardPaisa = initialOpeningBalancePaisa
        for (tx in allTransactions) {
            if (tx.monthKey < monthKey) {
                carryForwardPaisa += cashFlowDelta(tx)
            }
        }

        val monthTx = allTransactions.filter { it.monthKey == monthKey }

        var salaryIncomePaisa = 0L
        var bonusAndOtherIncomePaisa = 0L
        var grossExpensesPaisa = 0L
        var refundsPaisa = 0L
        var savingsAddedInMonth = 0L
        var savingsWithdrawnInMonth = 0L
        var debtCashFlowInMonth = 0L

        val categoryExpensesMap = linkedMapOf<String, Long>()
        val categoryRefundsMap = linkedMapOf<String, Long>()
        val dailyExpenseMap = sortedMapOf<Int, Long>()
        val cal = Calendar.getInstance()

        for (tx in monthTx) {
            when (tx.type) {
                TransactionType.SALARY -> salaryIncomePaisa += tx.amountPaisa
                TransactionType.INCOME -> bonusAndOtherIncomePaisa += tx.amountPaisa
                TransactionType.EXPENSE -> {
                    grossExpensesPaisa += tx.amountPaisa
                    categoryExpensesMap[tx.category] = (categoryExpensesMap[tx.category] ?: 0L) + tx.amountPaisa
                    cal.timeInMillis = tx.occurredAtMillis
                    val day = cal.get(Calendar.DAY_OF_MONTH)
                    dailyExpenseMap[day] = (dailyExpenseMap[day] ?: 0L) + tx.amountPaisa
                }
                TransactionType.REFUND -> {
                    refundsPaisa += tx.amountPaisa
                    categoryRefundsMap[tx.category] = (categoryRefundsMap[tx.category] ?: 0L) + tx.amountPaisa
                }
                TransactionType.SAVINGS_ALLOCATION -> savingsAddedInMonth += tx.amountPaisa
                TransactionType.SAVINGS_WITHDRAWAL -> savingsWithdrawnInMonth += tx.amountPaisa
                TransactionType.DEBT_BORROWED_IN,
                TransactionType.DEBT_REPAYMENT_IN -> debtCashFlowInMonth += tx.amountPaisa
                TransactionType.DEBT_LENT_OUT,
                TransactionType.DEBT_REPAYMENT_OUT -> debtCashFlowInMonth -= tx.amountPaisa
            }
        }

        val categoryNetMap = linkedMapOf<String, Long>()
        for ((cat, gross) in categoryExpensesMap) {
            val refunded = categoryRefundsMap[cat] ?: 0L
            categoryNetMap[cat] = (gross - refunded).coerceAtLeast(0L)
        }

        val monthlyIncomePaisa = salaryIncomePaisa + bonusAndOtherIncomePaisa
        val monthlyExpensesPaisa = (grossExpensesPaisa - refundsPaisa).coerceAtLeast(0L)
        val netMonthlySavingsFlowPaisa = savingsAddedInMonth - savingsWithdrawnInMonth
        val monthlySavingsAllocatedPaisa = netMonthlySavingsFlowPaisa.coerceAtLeast(0L)
        val availableBalancePaisa = carryForwardPaisa +
            monthlyIncomePaisa -
            monthlyExpensesPaisa -
            netMonthlySavingsFlowPaisa +
            debtCashFlowInMonth

        // Allocated savings from goals + challenges (distinct from expenses, never double-counted)
        val totalAllocatedSavingsPaisa = goals.sumOf { it.savedAmountPaisa } +
            challenges.sumOf { it.totalSavedPaisa }

        val outstandingBorrowedDebtPaisa = debts
            .filter { it.direction == DebtDirection.BORROWED && it.status != DebtStatus.SETTLED }
            .sumOf { it.remainingPaisa }

        val moneyOwedToMePaisa = debts
            .filter { it.direction == DebtDirection.LENT && it.status != DebtStatus.SETTLED }
            .sumOf { it.remainingPaisa }

        val totalAssetsTrackedPaisa = availableBalancePaisa.coerceAtLeast(0L) +
            totalAllocatedSavingsPaisa +
            moneyOwedToMePaisa

        val savingsRatePercent = if (monthlyIncomePaisa > 0L) {
            ((monthlySavingsAllocatedPaisa.toDouble() / monthlyIncomePaisa.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }

        val monthBudgets = budgets.filter { it.monthKey == monthKey }
        val explicitBudgetTotal = monthBudgets.sumOf { it.limitPaisa }
        val budgetTargetPaisa = when {
            explicitBudgetTotal > 0L -> explicitBudgetTotal
            monthlyIncomePaisa > 0L -> (monthlyIncomePaisa - monthlySavingsTargetPaisa).coerceAtLeast(0L)
            else -> 0L
        }
        val budgetUsedPercent = if (budgetTargetPaisa > 0L) {
            ((monthlyExpensesPaisa.toDouble() / budgetTargetPaisa.toDouble()) * 100.0)
                .roundToInt()
                .coerceAtLeast(0)
        } else {
            0
        }

        val totalPositiveCategorySpend = categoryNetMap.values.filter { it > 0L }.sum()
        val categoryBreakdown = categoryNetMap.entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                val pct = if (totalPositiveCategorySpend > 0L) {
                    amt.toFloat() / totalPositiveCategorySpend.toFloat()
                } else 0f
                CategorySpending(category = cat, amountPaisa = amt, percentage = pct)
            }

        val daysElapsed = calculateDaysElapsedInMonth(monthKey)
        val dailyAverage = if (daysElapsed > 0) monthlyExpensesPaisa / daysElapsed else 0L

        return MonthlySummary(
            monthKey = monthKey,
            openingBalancePaisa = carryForwardPaisa,
            monthlyIncomePaisa = monthlyIncomePaisa,
            salaryIncomePaisa = salaryIncomePaisa,
            bonusAndOtherIncomePaisa = bonusAndOtherIncomePaisa,
            monthlyExpensesPaisa = monthlyExpensesPaisa,
            grossExpensesPaisa = grossExpensesPaisa,
            refundsPaisa = refundsPaisa,
            monthlySavingsAllocatedPaisa = monthlySavingsAllocatedPaisa,
            availableBalancePaisa = availableBalancePaisa,
            totalAllocatedSavingsPaisa = totalAllocatedSavingsPaisa,
            outstandingBorrowedDebtPaisa = outstandingBorrowedDebtPaisa,
            moneyOwedToMePaisa = moneyOwedToMePaisa,
            totalAssetsTrackedPaisa = totalAssetsTrackedPaisa,
            savingsRatePercent = savingsRatePercent,
            budgetTargetPaisa = budgetTargetPaisa,
            budgetUsedPercent = budgetUsedPercent,
            dailySpendingAveragePaisa = dailyAverage,
            highestSpendingCategory = categoryBreakdown.firstOrNull(),
            categoryBreakdown = categoryBreakdown,
            dailyExpensesMap = dailyExpenseMap
        )
    }

    fun calculateBudgetHealth(
        monthKey: String,
        budgets: List<CategoryBudget>,
        transactions: List<FinanceTransaction>
    ): List<BudgetHealth> {
        val monthTx = transactions.filter { it.monthKey == monthKey }
        return budgets.filter { it.monthKey == monthKey }.map { budget ->
            val spent = (
                monthTx.filter { it.type == TransactionType.EXPENSE && it.category.equals(budget.category, ignoreCase = true) }
                    .sumOf { it.amountPaisa } -
                    monthTx.filter { it.type == TransactionType.REFUND && it.category.equals(budget.category, ignoreCase = true) }
                        .sumOf { it.amountPaisa }
                ).coerceAtLeast(0L)
            val fraction = if (budget.limitPaisa > 0L) spent.toFloat() / budget.limitPaisa.toFloat() else 0f
            BudgetHealth(
                budget = budget,
                spentPaisa = spent,
                usageFraction = fraction.coerceIn(0f, 1.5f),
                usagePercent = (fraction * 100f).roundToInt()
            )
        }.sortedByDescending { it.usagePercent }
    }

    fun calculateMultiMonthComparison(
        endMonthKey: String,
        monthCount: Int,
        transactions: List<FinanceTransaction>
    ): List<MonthlyComparison> {
        val keys = (-(monthCount - 1)..0).map { offset -> DateUtils.shiftMonthKey(endMonthKey, offset) }
        return keys.map { key ->
            val monthTx = transactions.filter { it.monthKey == key }
            val income = monthTx.filter { it.type == TransactionType.INCOME || it.type == TransactionType.SALARY }
                .sumOf { it.amountPaisa }
            val expenses = (
                monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa } -
                    monthTx.filter { it.type == TransactionType.REFUND }.sumOf { it.amountPaisa }
                ).coerceAtLeast(0L)
            val savings = (
                monthTx.filter { it.type == TransactionType.SAVINGS_ALLOCATION }.sumOf { it.amountPaisa } -
                    monthTx.filter { it.type == TransactionType.SAVINGS_WITHDRAWAL }.sumOf { it.amountPaisa }
                ).coerceAtLeast(0L)
            MonthlyComparison(
                monthKey = key,
                incomePaisa = income,
                expensesPaisa = expenses,
                savingsPaisa = savings
            )
        }
    }

    fun calculateFutureProjection(
        dailyAmountPaisa: Long,
        weeklyAmountPaisa: Long,
        monthlyAmountPaisa: Long,
        startingSavingsPaisa: Long,
        durationMonths: Int,
        startDateMillis: Long = System.currentTimeMillis()
    ): ProjectionResult {
        val safeMonths = durationMonths.coerceIn(1, 120)
        val endDateMillis = DateUtils.addMonthsMillis(startDateMillis, safeMonths)
        val totalDays = DateUtils.daysInNextMonths(safeMonths, startDateMillis)

        val points = mutableListOf<ProjectionPoint>()
        var cumulativeContributionPaisa = 0L

        points.add(
            ProjectionPoint(
                monthIndex = 0,
                label = "Start",
                dateMillis = startDateMillis,
                totalContributionPaisa = 0L,
                projectedBalancePaisa = startingSavingsPaisa
            )
        )

        var prevDateMillis = startDateMillis
        var accumulatedDays = 0
        var prevWeeksCount = 0

        for (m in 1..safeMonths) {
            val stepDateMillis = DateUtils.addMonthsMillis(startDateMillis, m)
            val daysInStep = ((stepDateMillis - prevDateMillis) / (1000L * 60L * 60L * 24L)).toInt().coerceAtLeast(28)
            accumulatedDays += daysInStep
            val totalWeeksSoFar = accumulatedDays / 7
            val newWeeks = (totalWeeksSoFar - prevWeeksCount).coerceAtLeast(0)
            prevWeeksCount = totalWeeksSoFar

            val stepContribution = (dailyAmountPaisa * daysInStep) +
                (weeklyAmountPaisa * newWeeks) +
                monthlyAmountPaisa

            cumulativeContributionPaisa += stepContribution
            prevDateMillis = stepDateMillis

            points.add(
                ProjectionPoint(
                    monthIndex = m,
                    label = "M$m",
                    dateMillis = stepDateMillis,
                    totalContributionPaisa = cumulativeContributionPaisa,
                    projectedBalancePaisa = startingSavingsPaisa + cumulativeContributionPaisa
                )
            )
        }

        val finalTotalDays = totalDays.coerceAtLeast(accumulatedDays)
        val exactDaily = dailyAmountPaisa * finalTotalDays
        val exactWeekly = weeklyAmountPaisa * (finalTotalDays / 7)
        val exactMonthly = monthlyAmountPaisa * safeMonths
        val totalContrib = exactDaily + exactWeekly + exactMonthly

        return ProjectionResult(
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            totalDays = finalTotalDays,
            totalMonths = safeMonths,
            startingSavingsPaisa = startingSavingsPaisa,
            totalContributionsPaisa = totalContrib,
            projectedTotalPaisa = startingSavingsPaisa + totalContrib,
            points = points
        )
    }

    fun calculateExactDaysProjection(
        dailyAmountPaisa: Long,
        startingSavingsPaisa: Long,
        days: Int
    ): Long {
        val safeDays = days.coerceAtLeast(0)
        return startingSavingsPaisa + (dailyAmountPaisa * safeDays)
    }

    fun estimateMonthsToGoal(goal: SavingsGoal): Int? {
        val remaining = goal.remainingPaisa
        if (remaining <= 0L) return 0
        if (goal.plannedMonthlyPaisa <= 0L) return null
        return ((remaining + goal.plannedMonthlyPaisa - 1L) / goal.plannedMonthlyPaisa).toInt()
    }

    private fun cashFlowDelta(tx: FinanceTransaction): Long = when (tx.type) {
        TransactionType.INCOME,
        TransactionType.SALARY,
        TransactionType.REFUND,
        TransactionType.SAVINGS_WITHDRAWAL,
        TransactionType.DEBT_BORROWED_IN,
        TransactionType.DEBT_REPAYMENT_IN -> tx.amountPaisa
        TransactionType.EXPENSE,
        TransactionType.SAVINGS_ALLOCATION,
        TransactionType.DEBT_LENT_OUT,
        TransactionType.DEBT_REPAYMENT_OUT -> -tx.amountPaisa
    }

    private fun calculateDaysElapsedInMonth(monthKey: String): Int {
        val currentMonth = DateUtils.currentMonthKey()
        return if (monthKey == currentMonth) {
            Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        } else {
            DateUtils.daysInMonth(monthKey).coerceAtLeast(1)
        }
    }
}
