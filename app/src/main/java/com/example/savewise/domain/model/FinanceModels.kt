package com.example.savewise.domain.model

data class UserProfile(
    val userId: String = "guest",
    val fullName: String = "",
    val email: String = "",
    val currency: String = "PKR",
    val language: AppLanguage = AppLanguage.EN,
    val salaryDay: Int = 1,
    val monthlySalaryPaisa: Long = 0L,
    val monthlySavingsTargetPaisa: Long = 0L,
    val openingBalancePaisa: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val budgetAlertsEnabled: Boolean = true,
    val dueRemindersEnabled: Boolean = true,
    val updatedAtMillis: Long = 0L
)

data class FinanceTransaction(
    val id: String,
    val ownerScope: String,
    val type: TransactionType,
    val amountPaisa: Long,
    val category: String,
    val description: String,
    val paymentMethod: String,
    val monthKey: String,
    val notes: String? = null,
    val linkedGoalId: String? = null,
    val linkedChallengeId: String? = null,
    val linkedDebtId: String? = null,
    val occurredAtMillis: Long,
    val localUpdatedAtMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING
)

data class SalaryRecord(
    val monthKey: String,
    val ownerScope: String,
    val baseSalaryPaisa: Long,
    val receivedPaisa: Long,
    val salaryReceived: Boolean,
    val paymentDay: Int,
    val receivedAtMillis: Long? = null,
    val notes: String? = null,
    val localUpdatedAtMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING
)

data class CustomCategory(
    val id: String,
    val ownerScope: String,
    val name: String,
    val type: CategoryType,
    val iconKey: String,
    val colorHex: Long,
    val localUpdatedAtMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING
)

data class SavingsGoal(
    val id: String,
    val ownerScope: String,
    val name: String,
    val category: String,
    val targetAmountPaisa: Long,
    val savedAmountPaisa: Long,
    val plannedMonthlyPaisa: Long,
    val targetDateMillis: Long,
    val status: GoalStatus,
    val localUpdatedAtMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING
) {
    val remainingPaisa: Long get() = (targetAmountPaisa - savedAmountPaisa).coerceAtLeast(0L)
    val progressFraction: Float
        get() = if (targetAmountPaisa <= 0L) 0f else (savedAmountPaisa.toFloat() / targetAmountPaisa.toFloat()).coerceIn(0f, 1f)
}

data class SavingsChallenge(
    val id: String,
    val ownerScope: String,
    val title: String,
    val cadence: ChallengeCadence,
    val stepAmountPaisa: Long,
    val targetCount: Int,
    val completedCount: Int,
    val totalSavedPaisa: Long,
    val active: Boolean,
    val lastConfirmedDate: String? = null,
    val completionDates: List<String> = emptyList(),
    val localUpdatedAtMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING
) {
    val targetTotalPaisa: Long get() = stepAmountPaisa * targetCount
    val remainingPaisa: Long get() = (targetTotalPaisa - totalSavedPaisa).coerceAtLeast(0L)
    val progressFraction: Float
        get() = if (targetTotalPaisa <= 0L) 0f else (totalSavedPaisa.toFloat() / targetTotalPaisa.toFloat()).coerceIn(0f, 1f)
}

data class CategoryBudget(
    val id: String,
    val ownerScope: String,
    val monthKey: String,
    val category: String,
    val limitPaisa: Long,
    val alertAt50: Boolean = true,
    val alertAt75: Boolean = true,
    val alertAt90: Boolean = true,
    val alertAt100: Boolean = true,
    val localUpdatedAtMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING
)

data class DebtRecord(
    val id: String,
    val ownerScope: String,
    val direction: DebtDirection,
    val personName: String,
    val totalAmountPaisa: Long,
    val paidAmountPaisa: Long,
    val status: DebtStatus,
    val description: String? = null,
    val createdDateMillis: Long,
    val dueDateMillis: Long,
    val localUpdatedAtMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING
) {
    val remainingPaisa: Long get() = (totalAmountPaisa - paidAmountPaisa).coerceAtLeast(0L)
}

data class DebtPayment(
    val id: String,
    val debtId: String,
    val ownerScope: String,
    val amountPaisa: Long,
    val note: String? = null,
    val paidAtMillis: Long
)

data class CategorySpending(
    val category: String,
    val amountPaisa: Long,
    val percentage: Float
)

data class BudgetHealth(
    val budget: CategoryBudget,
    val spentPaisa: Long,
    val usageFraction: Float,
    val usagePercent: Int
)

data class MonthlySummary(
    val monthKey: String,
    val openingBalancePaisa: Long,
    val monthlyIncomePaisa: Long,
    val salaryIncomePaisa: Long,
    val bonusAndOtherIncomePaisa: Long,
    val monthlyExpensesPaisa: Long,
    val grossExpensesPaisa: Long,
    val refundsPaisa: Long,
    val monthlySavingsAllocatedPaisa: Long,
    val availableBalancePaisa: Long,
    val totalAllocatedSavingsPaisa: Long,
    val outstandingBorrowedDebtPaisa: Long,
    val moneyOwedToMePaisa: Long,
    val totalAssetsTrackedPaisa: Long,
    val savingsRatePercent: Int,
    val budgetTargetPaisa: Long,
    val budgetUsedPercent: Int,
    val dailySpendingAveragePaisa: Long,
    val highestSpendingCategory: CategorySpending?,
    val categoryBreakdown: List<CategorySpending>,
    val dailyExpensesMap: Map<Int, Long>
)

data class MonthlyComparison(
    val monthKey: String,
    val incomePaisa: Long,
    val expensesPaisa: Long,
    val savingsPaisa: Long
)

data class ProjectionPoint(
    val monthIndex: Int,
    val label: String,
    val dateMillis: Long,
    val totalContributionPaisa: Long,
    val projectedBalancePaisa: Long
)

data class ProjectionResult(
    val startDateMillis: Long,
    val endDateMillis: Long,
    val totalDays: Int,
    val totalMonths: Int,
    val startingSavingsPaisa: Long,
    val totalContributionsPaisa: Long,
    val projectedTotalPaisa: Long,
    val points: List<ProjectionPoint>
)

data class CoachTip(
    val title: String,
    val message: String,
    val categoryTag: String,
    val isAiGenerated: Boolean
)

data class CoachStructuredPlan(
    val language: AppLanguage,
    val headline: String,
    val savingTips: List<String>,
    val budgetSuggestions: List<String>,
    val futureProjectionSummary: String,
    val advisoryNote: String,
    val isAiGenerated: Boolean
)

