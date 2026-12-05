package com.example.savewise.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val fullName: String,
    val email: String,
    val currency: String,
    val language: String,
    val salaryDay: Int,
    val monthlySalaryPaisa: Long,
    val monthlySavingsTargetPaisa: Long,
    val openingBalancePaisa: Long,
    val onboardingCompleted: Boolean,
    val budgetAlertsEnabled: Boolean,
    val dueRemindersEnabled: Boolean,
    val updatedAtMillis: Long,
    val syncStatus: String
)

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["ownerScope", "monthKey"]), Index(value = ["ownerScope", "deleted"])]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val ownerScope: String,
    val type: String,
    val amountPaisa: Long,
    val category: String,
    val description: String,
    val paymentMethod: String,
    val monthKey: String,
    val notes: String?,
    val linkedGoalId: String?,
    val linkedChallengeId: String?,
    val linkedDebtId: String?,
    val occurredAtMillis: Long,
    val localUpdatedAtMillis: Long,
    val syncStatus: String,
    val deleted: Boolean = false
)

@Entity(
    tableName = "salary_records",
    primaryKeys = ["ownerScope", "monthKey"]
)
data class SalaryRecordEntity(
    val ownerScope: String,
    val monthKey: String,
    val baseSalaryPaisa: Long,
    val receivedPaisa: Long,
    val salaryReceived: Boolean,
    val paymentDay: Int,
    val receivedAtMillis: Long?,
    val notes: String?,
    val localUpdatedAtMillis: Long,
    val syncStatus: String
)

@Entity(
    tableName = "custom_categories",
    indices = [Index(value = ["ownerScope"])]
)
data class CustomCategoryEntity(
    @PrimaryKey val id: String,
    val ownerScope: String,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorHex: Long,
    val localUpdatedAtMillis: Long,
    val syncStatus: String,
    val deleted: Boolean = false
)

@Entity(
    tableName = "savings_goals",
    indices = [Index(value = ["ownerScope"])]
)
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val ownerScope: String,
    val name: String,
    val category: String,
    val targetAmountPaisa: Long,
    val savedAmountPaisa: Long,
    val plannedMonthlyPaisa: Long,
    val targetDateMillis: Long,
    val status: String,
    val localUpdatedAtMillis: Long,
    val syncStatus: String,
    val deleted: Boolean = false
)

@Entity(
    tableName = "savings_challenges",
    indices = [Index(value = ["ownerScope"])]
)
data class SavingsChallengeEntity(
    @PrimaryKey val id: String,
    val ownerScope: String,
    val title: String,
    val cadence: String,
    val stepAmountPaisa: Long,
    val targetCount: Int,
    val completedCount: Int,
    val totalSavedPaisa: Long,
    val active: Boolean,
    val lastConfirmedDate: String?,
    val completionDatesCsv: String,
    val localUpdatedAtMillis: Long,
    val syncStatus: String,
    val deleted: Boolean = false
)

@Entity(
    tableName = "category_budgets",
    indices = [Index(value = ["ownerScope", "monthKey"])]
)
data class CategoryBudgetEntity(
    @PrimaryKey val id: String,
    val ownerScope: String,
    val monthKey: String,
    val category: String,
    val limitPaisa: Long,
    val alertAt50: Boolean,
    val alertAt75: Boolean,
    val alertAt90: Boolean,
    val alertAt100: Boolean,
    val lastNotifiedThreshold: Int = 0,
    val localUpdatedAtMillis: Long,
    val syncStatus: String,
    val deleted: Boolean = false
)

@Entity(
    tableName = "debt_records",
    indices = [Index(value = ["ownerScope"])]
)
data class DebtRecordEntity(
    @PrimaryKey val id: String,
    val ownerScope: String,
    val direction: String,
    val personName: String,
    val totalAmountPaisa: Long,
    val paidAmountPaisa: Long,
    val status: String,
    val description: String?,
    val createdDateMillis: Long,
    val dueDateMillis: Long,
    val localUpdatedAtMillis: Long,
    val syncStatus: String,
    val deleted: Boolean = false
)

@Entity(
    tableName = "debt_payments",
    indices = [Index(value = ["debtId"])]
)
data class DebtPaymentEntity(
    @PrimaryKey val id: String,
    val debtId: String,
    val ownerScope: String,
    val amountPaisa: Long,
    val note: String?,
    val paidAtMillis: Long
)
