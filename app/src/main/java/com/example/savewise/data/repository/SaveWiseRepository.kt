package com.example.savewise.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.savewise.data.local.CategoryBudgetEntity
import com.example.savewise.data.local.CustomCategoryEntity
import com.example.savewise.data.local.DebtPaymentEntity
import com.example.savewise.data.local.DebtRecordEntity
import com.example.savewise.data.local.PreferencesManager
import com.example.savewise.data.local.SalaryRecordEntity
import com.example.savewise.data.local.SaveWiseDatabase
import com.example.savewise.data.local.SavingsChallengeEntity
import com.example.savewise.data.local.SavingsGoalEntity
import com.example.savewise.data.local.TransactionEntity
import com.example.savewise.data.local.UserProfileEntity
import com.example.savewise.data.remote.FirestoreSyncService
import com.example.savewise.data.remote.SyncWorker
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.CategoryBudget
import com.example.savewise.domain.model.CategoryType
import com.example.savewise.domain.model.ChallengeCadence
import com.example.savewise.domain.model.CustomCategory
import com.example.savewise.domain.model.DebtDirection
import com.example.savewise.domain.model.DebtPayment
import com.example.savewise.domain.model.DebtRecord
import com.example.savewise.domain.model.DebtStatus
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.GoalStatus
import com.example.savewise.domain.model.SalaryRecord
import com.example.savewise.domain.model.SavingsChallenge
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.domain.model.SyncStatus
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.domain.model.UserProfile
import com.example.savewise.domain.usecase.FinanceCalculator
import com.example.savewise.notifications.NotificationHelper
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class SaveWiseRepository(
    private val context: Context,
    private val db: SaveWiseDatabase = SaveWiseDatabase.getInstance(context),
    val preferencesManager: PreferencesManager = PreferencesManager(context),
    private val syncService: FirestoreSyncService = FirestoreSyncService(context, db)
) {
    private val appContext = context.applicationContext

    fun observeProfile(ownerScope: String): Flow<UserProfile?> =
        db.userProfileDao().observeProfile(ownerScope).map { it?.toDomain() }

    fun observeTransactions(ownerScope: String): Flow<List<FinanceTransaction>> =
        db.transactionDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    fun observeSalaryRecords(ownerScope: String): Flow<List<SalaryRecord>> =
        db.salaryRecordDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    fun observeCustomCategories(ownerScope: String): Flow<List<CustomCategory>> =
        db.customCategoryDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    fun observeGoals(ownerScope: String): Flow<List<SavingsGoal>> =
        db.savingsGoalDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    fun observeChallenges(ownerScope: String): Flow<List<SavingsChallenge>> =
        db.savingsChallengeDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    fun observeBudgets(ownerScope: String): Flow<List<CategoryBudget>> =
        db.categoryBudgetDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    fun observeDebts(ownerScope: String): Flow<List<DebtRecord>> =
        db.debtRecordDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    fun observeDebtPayments(ownerScope: String): Flow<List<DebtPayment>> =
        db.debtPaymentDao().observeAll(ownerScope).map { list -> list.map { it.toDomain() } }

    suspend fun ensureInitializedForOwner(ownerScope: String, defaultName: String = "", defaultEmail: String = "") {
        val existingProfile = db.userProfileDao().getProfile(ownerScope)
        if (existingProfile == null && ownerScope != "guest" && Firebase.auth.currentUser?.uid == ownerScope) {
            // Attempt cloud restore first for returning users on a new device
            try {
                syncService.pullRemoteIntoLocal(ownerScope)
            } catch (_: Exception) {
                // Offline or new account; continue with local init
            }
        }

        val currentProfile = db.userProfileDao().getProfile(ownerScope)
        if (currentProfile == null) {
            val prefs = preferencesManager.preferences.first()
            db.userProfileDao().upsert(
                UserProfileEntity(
                    userId = ownerScope,
                    fullName = defaultName,
                    email = defaultEmail,
                    currency = "PKR",
                    language = prefs.language.code,
                    salaryDay = 1,
                    monthlySalaryPaisa = 0L,
                    monthlySavingsTargetPaisa = 0L,
                    openingBalancePaisa = 0L,
                    onboardingCompleted = false,
                    budgetAlertsEnabled = prefs.budgetAlertsEnabled,
                    dueRemindersEnabled = prefs.dueRemindersEnabled,
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = SyncStatus.PENDING.name
                )
            )
        }

        val existingChallenges = db.savingsChallengeDao().getAllActive(ownerScope)
        if (existingChallenges.isEmpty()) {
            val now = System.currentTimeMillis()
            val defaults = listOf(
                SavingsChallengeEntity(
                    id = "ch_50_daily_${ownerScope.take(8)}",
                    ownerScope = ownerScope,
                    title = "Rs. 50 Daily Challenge",
                    cadence = ChallengeCadence.DAILY.name,
                    stepAmountPaisa = 5_000L,
                    targetCount = 30,
                    completedCount = 0,
                    totalSavedPaisa = 0L,
                    active = true,
                    lastConfirmedDate = null,
                    completionDatesCsv = "",
                    localUpdatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name
                ),
                SavingsChallengeEntity(
                    id = "ch_100_daily_${ownerScope.take(8)}",
                    ownerScope = ownerScope,
                    title = "Rs. 100 Daily Challenge",
                    cadence = ChallengeCadence.DAILY.name,
                    stepAmountPaisa = 10_000L,
                    targetCount = 30,
                    completedCount = 0,
                    totalSavedPaisa = 0L,
                    active = true,
                    lastConfirmedDate = null,
                    completionDatesCsv = "",
                    localUpdatedAtMillis = now + 1,
                    syncStatus = SyncStatus.PENDING.name
                ),
                SavingsChallengeEntity(
                    id = "ch_200_daily_${ownerScope.take(8)}",
                    ownerScope = ownerScope,
                    title = "Rs. 200 Daily Challenge",
                    cadence = ChallengeCadence.DAILY.name,
                    stepAmountPaisa = 20_000L,
                    targetCount = 30,
                    completedCount = 0,
                    totalSavedPaisa = 0L,
                    active = true,
                    lastConfirmedDate = null,
                    completionDatesCsv = "",
                    localUpdatedAtMillis = now + 2,
                    syncStatus = SyncStatus.PENDING.name
                ),
                SavingsChallengeEntity(
                    id = "ch_500_weekly_${ownerScope.take(8)}",
                    ownerScope = ownerScope,
                    title = "Rs. 500 Weekly Challenge",
                    cadence = ChallengeCadence.WEEKLY.name,
                    stepAmountPaisa = 50_000L,
                    targetCount = 12,
                    completedCount = 0,
                    totalSavedPaisa = 0L,
                    active = true,
                    lastConfirmedDate = null,
                    completionDatesCsv = "",
                    localUpdatedAtMillis = now + 3,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
            db.savingsChallengeDao().upsertAll(defaults)
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        val now = System.currentTimeMillis()
        db.userProfileDao().upsert(
            UserProfileEntity(
                userId = profile.userId,
                fullName = profile.fullName.trim().ifBlank { "SaveWise User" },
                email = profile.email.trim(),
                currency = profile.currency.ifBlank { "PKR" },
                language = profile.language.code,
                salaryDay = profile.salaryDay.coerceIn(1, 31),
                monthlySalaryPaisa = profile.monthlySalaryPaisa.coerceAtLeast(0L),
                monthlySavingsTargetPaisa = profile.monthlySavingsTargetPaisa.coerceAtLeast(0L),
                openingBalancePaisa = profile.openingBalancePaisa,
                onboardingCompleted = profile.onboardingCompleted,
                budgetAlertsEnabled = profile.budgetAlertsEnabled,
                dueRemindersEnabled = profile.dueRemindersEnabled,
                updatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        preferencesManager.setLanguage(profile.language)
        preferencesManager.setBudgetAlertsEnabled(profile.budgetAlertsEnabled)
        preferencesManager.setDueRemindersEnabled(profile.dueRemindersEnabled)

        // Ensure current month salary config reflects configured base salary if not yet received
        if (profile.monthlySalaryPaisa > 0L) {
            val currentMonth = DateUtils.currentMonthKey(now)
            val existingSal = db.salaryRecordDao().getForMonth(profile.userId, currentMonth)
            if (existingSal == null) {
                db.salaryRecordDao().upsert(
                    SalaryRecordEntity(
                        ownerScope = profile.userId,
                        monthKey = currentMonth,
                        baseSalaryPaisa = profile.monthlySalaryPaisa,
                        receivedPaisa = 0L,
                        salaryReceived = false,
                        paymentDay = profile.salaryDay.coerceIn(1, 31),
                        receivedAtMillis = null,
                        notes = null,
                        localUpdatedAtMillis = now,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            }
        }
        triggerBackgroundSyncIfAuthenticated(profile.userId)
    }

    suspend fun addOrUpdateTransaction(
        ownerScope: String,
        id: String? = null,
        type: TransactionType,
        amountPaisa: Long,
        category: String,
        description: String,
        paymentMethod: String,
        occurredAtMillis: Long,
        notes: String? = null,
        linkedGoalId: String? = null,
        linkedChallengeId: String? = null,
        linkedDebtId: String? = null
    ): Result<String> {
        if (amountPaisa <= 0L) return Result.failure(IllegalArgumentException("Amount must be greater than zero."))
        val txId = id ?: ("tx_" + UUID.randomUUID().toString().replace("-", ""))
        val now = System.currentTimeMillis()
        val monthKey = DateUtils.monthKeyFromMillis(occurredAtMillis)
        val cleanCategory = category.trim().ifBlank { "Other" }

        var oldTx: TransactionEntity? = null
        var effectiveGoalId = linkedGoalId
        db.withTransaction {
            oldTx = id?.let { db.transactionDao().getById(it) }
            effectiveGoalId = linkedGoalId ?: oldTx?.linkedGoalId
            val effectiveChallengeId = linkedChallengeId ?: oldTx?.linkedChallengeId
            val effectiveDebtId = linkedDebtId ?: oldTx?.linkedDebtId

            val entity = TransactionEntity(
                id = txId,
                ownerScope = ownerScope,
                type = type.name,
                amountPaisa = amountPaisa,
                category = cleanCategory,
                description = description.trim(),
                paymentMethod = paymentMethod.trim().ifBlank { "Cash" },
                monthKey = monthKey,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                linkedGoalId = effectiveGoalId,
                linkedChallengeId = effectiveChallengeId,
                linkedDebtId = effectiveDebtId,
                occurredAtMillis = occurredAtMillis,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name,
                deleted = false
            )
            db.transactionDao().upsert(entity)

            if (type == TransactionType.SALARY || oldTx?.type == TransactionType.SALARY.name) {
                syncSalaryRecordFromTransactions(ownerScope, monthKey)
                val prevMonth = oldTx?.monthKey
                if (prevMonth != null && prevMonth != monthKey) {
                    syncSalaryRecordFromTransactions(ownerScope, prevMonth)
                }
            }
            if (!effectiveGoalId.isNullOrBlank()) {
                syncGoalSavedFromTransactions(effectiveGoalId!!)
            }
        }

        if (type == TransactionType.EXPENSE || type == TransactionType.REFUND ||
            oldTx?.type == TransactionType.EXPENSE.name || oldTx?.type == TransactionType.REFUND.name
        ) {
            oldTx?.let { prev ->
                if (prev.monthKey != monthKey || !prev.category.equals(cleanCategory, ignoreCase = true)) {
                    syncBudgetNotifiedThreshold(ownerScope, prev.monthKey, prev.category)
                }
            }
            checkBudgetAlerts(ownerScope, monthKey, cleanCategory)
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(txId)
    }

    suspend fun deleteTransaction(ownerScope: String, txId: String) {
        val existing = db.transactionDao().getById(txId) ?: return
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.transactionDao().softDelete(txId, now)
            if (existing.type == TransactionType.SALARY.name) {
                syncSalaryRecordFromTransactions(ownerScope, existing.monthKey)
            }
            existing.linkedGoalId?.let { goalId ->
                syncGoalSavedFromTransactions(goalId)
            }
        }
        if (existing.type == TransactionType.EXPENSE.name || existing.type == TransactionType.REFUND.name) {
            syncBudgetNotifiedThreshold(ownerScope, existing.monthKey, existing.category)
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
    }

    suspend fun upsertSalaryConfig(
        ownerScope: String,
        monthKey: String,
        baseSalaryPaisa: Long,
        paymentDay: Int,
        notes: String? = null
    ) {
        val now = System.currentTimeMillis()
        val existing = db.salaryRecordDao().getForMonth(ownerScope, monthKey)
        db.salaryRecordDao().upsert(
            SalaryRecordEntity(
                ownerScope = ownerScope,
                monthKey = monthKey,
                baseSalaryPaisa = baseSalaryPaisa.coerceAtLeast(0L),
                receivedPaisa = existing?.receivedPaisa ?: 0L,
                salaryReceived = existing?.salaryReceived ?: false,
                paymentDay = paymentDay.coerceIn(1, 31),
                receivedAtMillis = existing?.receivedAtMillis,
                notes = notes ?: existing?.notes,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        if (monthKey == DateUtils.currentMonthKey()) {
            db.userProfileDao().getProfile(ownerScope)?.let { prof ->
                db.userProfileDao().upsert(
                    prof.copy(
                        monthlySalaryPaisa = baseSalaryPaisa.coerceAtLeast(0L),
                        salaryDay = paymentDay.coerceIn(1, 31),
                        updatedAtMillis = now,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            }
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
    }

    suspend fun recordSalaryPayment(
        ownerScope: String,
        monthKey: String,
        amountPaisa: Long,
        paymentDay: Int,
        paymentMethod: String,
        allowDuplicate: Boolean = false,
        notes: String? = null
    ): Result<Unit> {
        if (amountPaisa <= 0L) return Result.failure(IllegalArgumentException("Salary amount must be greater than zero."))
        val existing = db.salaryRecordDao().getForMonth(ownerScope, monthKey)
        if (existing != null && existing.salaryReceived && !allowDuplicate) {
            return Result.failure(IllegalStateException("DUPLICATE_SALARY:$monthKey"))
        }
        val now = System.currentTimeMillis()
        val newReceivedTotal = (existing?.receivedPaisa ?: 0L) + amountPaisa
        val base = existing?.baseSalaryPaisa?.takeIf { it > 0L } ?: amountPaisa

        db.salaryRecordDao().upsert(
            SalaryRecordEntity(
                ownerScope = ownerScope,
                monthKey = monthKey,
                baseSalaryPaisa = base,
                receivedPaisa = newReceivedTotal,
                salaryReceived = true,
                paymentDay = paymentDay.coerceIn(1, 31),
                receivedAtMillis = now,
                notes = notes ?: existing?.notes,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )

        val occurredMillis = if (monthKey == DateUtils.currentMonthKey(now)) {
            now
        } else {
            monthKeyToMidMonthMillis(monthKey)
        }
        addOrUpdateTransaction(
            ownerScope = ownerScope,
            type = TransactionType.SALARY,
            amountPaisa = amountPaisa,
            category = "Salary",
            description = "Monthly Salary ($monthKey)",
            paymentMethod = paymentMethod,
            occurredAtMillis = occurredMillis,
            notes = notes
        )
        return Result.success(Unit)
    }

    suspend fun addCustomCategory(
        ownerScope: String,
        name: String,
        type: CategoryType,
        colorHex: Long = 0xFF047857L
    ): Result<Unit> {
        val clean = name.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Category name cannot be empty."))
        val now = System.currentTimeMillis()
        db.customCategoryDao().upsert(
            CustomCategoryEntity(
                id = "cat_" + UUID.randomUUID().toString().replace("-", ""),
                ownerScope = ownerScope,
                name = clean.take(50),
                type = type.name,
                iconKey = "label",
                colorHex = colorHex,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun createGoal(
        ownerScope: String,
        name: String,
        category: String,
        targetAmountPaisa: Long,
        plannedMonthlyPaisa: Long,
        targetDateMillis: Long
    ): Result<Unit> {
        if (name.isBlank() || targetAmountPaisa <= 0L) {
            return Result.failure(IllegalArgumentException("Goal name and positive target are required."))
        }
        val now = System.currentTimeMillis()
        db.savingsGoalDao().upsert(
            SavingsGoalEntity(
                id = "goal_" + UUID.randomUUID().toString().replace("-", ""),
                ownerScope = ownerScope,
                name = name.trim().take(80),
                category = category.trim().ifBlank { "Custom Goal" },
                targetAmountPaisa = targetAmountPaisa,
                savedAmountPaisa = 0L,
                plannedMonthlyPaisa = plannedMonthlyPaisa.coerceAtLeast(0L),
                targetDateMillis = targetDateMillis.coerceAtLeast(now),
                status = GoalStatus.ACTIVE.name,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun updateGoal(
        ownerScope: String,
        goalId: String,
        name: String,
        category: String,
        targetAmountPaisa: Long,
        plannedMonthlyPaisa: Long,
        targetDateMillis: Long
    ): Result<Unit> {
        if (name.isBlank() || targetAmountPaisa <= 0L) {
            return Result.failure(IllegalArgumentException("Goal name and positive target are required."))
        }
        val existing = db.savingsGoalDao().getById(goalId)
            ?: return Result.failure(IllegalStateException("Goal not found."))
        val now = System.currentTimeMillis()
        val newStatus = if (existing.savedAmountPaisa >= targetAmountPaisa) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name
        db.savingsGoalDao().upsert(
            existing.copy(
                name = name.trim().take(80),
                category = category.trim().ifBlank { "Custom Goal" },
                targetAmountPaisa = targetAmountPaisa,
                plannedMonthlyPaisa = plannedMonthlyPaisa.coerceAtLeast(0L),
                targetDateMillis = targetDateMillis.coerceAtLeast(now),
                status = newStatus,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun allocateToGoal(ownerScope: String, goalId: String, amountPaisa: Long, paymentMethod: String = "Bank Transfer"): Result<Unit> {
        if (amountPaisa <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive."))
        val goal = db.savingsGoalDao().getById(goalId)
            ?: return Result.failure(IllegalStateException("Goal not found."))
        val now = System.currentTimeMillis()
        val updatedSaved = goal.savedAmountPaisa + amountPaisa
        val newStatus = if (updatedSaved >= goal.targetAmountPaisa) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name
        val txId = "tx_" + UUID.randomUUID().toString().replace("-", "")
        db.withTransaction {
            db.savingsGoalDao().upsert(
                goal.copy(
                    savedAmountPaisa = updatedSaved,
                    status = newStatus,
                    localUpdatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
            db.transactionDao().upsert(
                TransactionEntity(
                    id = txId,
                    ownerScope = ownerScope,
                    type = TransactionType.SAVINGS_ALLOCATION.name,
                    amountPaisa = amountPaisa,
                    category = "Savings Goal",
                    description = "Saved for ${goal.name}",
                    paymentMethod = paymentMethod.trim().ifBlank { "Bank Transfer" },
                    monthKey = DateUtils.monthKeyFromMillis(now),
                    notes = null,
                    linkedGoalId = goalId,
                    linkedChallengeId = null,
                    linkedDebtId = null,
                    occurredAtMillis = now,
                    localUpdatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name,
                    deleted = false
                )
            )
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun withdrawFromGoal(ownerScope: String, goalId: String, amountPaisa: Long): Result<Unit> {
        if (amountPaisa <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive."))
        val goal = db.savingsGoalDao().getById(goalId)
            ?: return Result.failure(IllegalStateException("Goal not found."))
        if (amountPaisa > goal.savedAmountPaisa) {
            return Result.failure(IllegalArgumentException("Cannot withdraw more than saved amount."))
        }
        val now = System.currentTimeMillis()
        val updatedSaved = goal.savedAmountPaisa - amountPaisa
        val newStatus = if (updatedSaved >= goal.targetAmountPaisa) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name
        val txId = "tx_" + UUID.randomUUID().toString().replace("-", "")
        db.withTransaction {
            db.savingsGoalDao().upsert(
                goal.copy(
                    savedAmountPaisa = updatedSaved,
                    status = newStatus,
                    localUpdatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
            db.transactionDao().upsert(
                TransactionEntity(
                    id = txId,
                    ownerScope = ownerScope,
                    type = TransactionType.SAVINGS_WITHDRAWAL.name,
                    amountPaisa = amountPaisa,
                    category = "Savings Withdrawal",
                    description = "Withdrawn from ${goal.name}",
                    paymentMethod = "Cash",
                    monthKey = DateUtils.monthKeyFromMillis(now),
                    notes = null,
                    linkedGoalId = goalId,
                    linkedChallengeId = null,
                    linkedDebtId = null,
                    occurredAtMillis = now,
                    localUpdatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name,
                    deleted = false
                )
            )
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun deleteGoal(ownerScope: String, goalId: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.savingsGoalDao().softDelete(goalId, now)
            db.transactionDao().softDeleteForGoal(goalId, now)
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
    }

    suspend fun deleteChallenge(ownerScope: String, challengeId: String) {
        db.savingsChallengeDao().softDelete(challengeId, System.currentTimeMillis())
        triggerBackgroundSyncIfAuthenticated(ownerScope)
    }

    suspend fun createCustomChallenge(
        ownerScope: String,
        title: String,
        cadence: ChallengeCadence,
        stepAmountPaisa: Long,
        targetCount: Int
    ): Result<Unit> {
        if (title.isBlank() || stepAmountPaisa <= 0L || targetCount <= 0) {
            return Result.failure(IllegalArgumentException("Enter valid challenge details."))
        }
        val now = System.currentTimeMillis()
        db.savingsChallengeDao().upsert(
            SavingsChallengeEntity(
                id = "ch_" + UUID.randomUUID().toString().replace("-", ""),
                ownerScope = ownerScope,
                title = title.trim().take(80),
                cadence = cadence.name,
                stepAmountPaisa = stepAmountPaisa,
                targetCount = targetCount,
                completedCount = 0,
                totalSavedPaisa = 0L,
                active = true,
                lastConfirmedDate = null,
                completionDatesCsv = "",
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun confirmChallengeSaved(ownerScope: String, challengeId: String): Result<Unit> {
        val ch = db.savingsChallengeDao().getById(challengeId)
            ?: return Result.failure(IllegalStateException("Challenge not found."))
        if (!ch.active || ch.completedCount >= ch.targetCount) {
            return Result.failure(IllegalStateException("This savings challenge is already completed."))
        }
        val now = System.currentTimeMillis()
        val today = DateUtils.todayIsoDate(now)
        val dates = ch.completionDatesCsv.split(",").filter { it.isNotBlank() }.toMutableList()
        dates.add(today)
        val newCount = ch.completedCount + 1
        val newSaved = ch.totalSavedPaisa + ch.stepAmountPaisa
        val stillActive = newCount < ch.targetCount

        db.savingsChallengeDao().upsert(
            ch.copy(
                completedCount = newCount,
                totalSavedPaisa = newSaved,
                active = stillActive,
                lastConfirmedDate = today,
                completionDatesCsv = dates.takeLast(60).joinToString(","),
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        addOrUpdateTransaction(
            ownerScope = ownerScope,
            type = TransactionType.SAVINGS_ALLOCATION,
            amountPaisa = ch.stepAmountPaisa,
            category = "Savings Challenge",
            description = ch.title,
            paymentMethod = "Cash",
            occurredAtMillis = now,
            linkedChallengeId = challengeId
        )
        return Result.success(Unit)
    }

    suspend fun upsertBudget(
        ownerScope: String,
        monthKey: String,
        category: String,
        limitPaisa: Long,
        alert50: Boolean,
        alert75: Boolean,
        alert90: Boolean,
        alert100: Boolean
    ): Result<Unit> {
        if (limitPaisa <= 0L || category.isBlank()) {
            return Result.failure(IllegalArgumentException("Valid category and budget amount required."))
        }
        val cleanCat = category.trim()
        val existing = db.categoryBudgetDao().getForMonth(ownerScope, monthKey)
            .firstOrNull { it.category.equals(cleanCat, ignoreCase = true) }
        val now = System.currentTimeMillis()
        db.categoryBudgetDao().upsert(
            CategoryBudgetEntity(
                id = existing?.id ?: ("bdg_" + UUID.randomUUID().toString().replace("-", "")),
                ownerScope = ownerScope,
                monthKey = monthKey,
                category = cleanCat,
                limitPaisa = limitPaisa,
                alertAt50 = alert50,
                alertAt75 = alert75,
                alertAt90 = alert90,
                alertAt100 = alert100,
                lastNotifiedThreshold = existing?.lastNotifiedThreshold ?: 0,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        if (existing != null && limitPaisa > existing.limitPaisa) {
            syncBudgetNotifiedThreshold(ownerScope, monthKey, cleanCat)
        }
        checkBudgetAlerts(ownerScope, monthKey, cleanCat)
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun deleteBudget(ownerScope: String, budgetId: String) {
        db.categoryBudgetDao().softDelete(budgetId, System.currentTimeMillis())
        triggerBackgroundSyncIfAuthenticated(ownerScope)
    }

    suspend fun addOrUpdateDebt(
        ownerScope: String,
        id: String? = null,
        direction: DebtDirection,
        personName: String,
        totalAmountPaisa: Long,
        dueDateMillis: Long,
        description: String?,
        reflectInCashFlow: Boolean = false
    ): Result<Unit> {
        if (personName.isBlank() || totalAmountPaisa <= 0L) {
            return Result.failure(IllegalArgumentException("Person name and positive amount are required."))
        }
        val now = System.currentTimeMillis()
        val existing = id?.let { db.debtRecordDao().getById(it) }
        if (existing != null && existing.status == DebtStatus.SETTLED.name) {
            return Result.failure(IllegalStateException("Settled debts cannot be edited."))
        }
        val debtId = existing?.id ?: ("debt_" + UUID.randomUUID().toString().replace("-", ""))
        val paid = existing?.paidAmountPaisa ?: 0L
        val status = when {
            paid >= totalAmountPaisa -> DebtStatus.SETTLED.name
            paid > 0L -> DebtStatus.PARTIAL.name
            else -> DebtStatus.PENDING.name
        }
        db.debtRecordDao().upsert(
            DebtRecordEntity(
                id = debtId,
                ownerScope = ownerScope,
                direction = direction.name,
                personName = personName.trim().take(80),
                totalAmountPaisa = totalAmountPaisa,
                paidAmountPaisa = paid.coerceAtMost(totalAmountPaisa),
                status = status,
                description = description?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                createdDateMillis = existing?.createdDateMillis ?: now,
                dueDateMillis = dueDateMillis,
                localUpdatedAtMillis = now,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        if (existing == null && reflectInCashFlow) {
            addOrUpdateTransaction(
                ownerScope = ownerScope,
                type = if (direction == DebtDirection.BORROWED) TransactionType.DEBT_BORROWED_IN else TransactionType.DEBT_LENT_OUT,
                amountPaisa = totalAmountPaisa,
                category = if (direction == DebtDirection.BORROWED) "Udhar Borrowed" else "Udhar Lent",
                description = "${if (direction == DebtDirection.BORROWED) "Borrowed from" else "Lent to"} ${personName.trim()}",
                paymentMethod = "Cash",
                occurredAtMillis = now,
                linkedDebtId = debtId
            )
        } else {
            triggerBackgroundSyncIfAuthenticated(ownerScope)
        }
        return Result.success(Unit)
    }

    suspend fun recordDebtPayment(
        ownerScope: String,
        debtId: String,
        paymentPaisa: Long,
        note: String?
    ): Result<Unit> {
        if (paymentPaisa <= 0L) return Result.failure(IllegalArgumentException("Repayment must be positive."))
        val debt = db.debtRecordDao().getById(debtId)
            ?: return Result.failure(IllegalStateException("Debt record not found."))
        val remaining = (debt.totalAmountPaisa - debt.paidAmountPaisa).coerceAtLeast(0L)
        if (paymentPaisa > remaining) {
            return Result.failure(IllegalArgumentException("Payment exceeds remaining amount."))
        }
        val now = System.currentTimeMillis()
        val newPaid = debt.paidAmountPaisa + paymentPaisa
        val newStatus = if (newPaid >= debt.totalAmountPaisa) DebtStatus.SETTLED.name else DebtStatus.PARTIAL.name
        val direction = DebtDirection.fromName(debt.direction)
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }

        db.withTransaction {
            db.debtRecordDao().upsert(
                debt.copy(
                    paidAmountPaisa = newPaid,
                    status = newStatus,
                    localUpdatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
            db.debtPaymentDao().insert(
                DebtPaymentEntity(
                    id = "dp_" + UUID.randomUUID().toString().replace("-", ""),
                    debtId = debtId,
                    ownerScope = ownerScope,
                    amountPaisa = paymentPaisa,
                    note = cleanNote,
                    paidAtMillis = now
                )
            )
            db.transactionDao().upsert(
                TransactionEntity(
                    id = "tx_" + UUID.randomUUID().toString().replace("-", ""),
                    ownerScope = ownerScope,
                    type = if (direction == DebtDirection.BORROWED) TransactionType.DEBT_REPAYMENT_OUT.name else TransactionType.DEBT_REPAYMENT_IN.name,
                    amountPaisa = paymentPaisa,
                    category = "Udhar Repayment",
                    description = if (direction == DebtDirection.BORROWED) "Repaid to ${debt.personName}" else "Received from ${debt.personName}",
                    paymentMethod = "Cash",
                    monthKey = DateUtils.monthKeyFromMillis(now),
                    notes = cleanNote,
                    linkedGoalId = null,
                    linkedChallengeId = null,
                    linkedDebtId = debtId,
                    occurredAtMillis = now,
                    localUpdatedAtMillis = now,
                    syncStatus = SyncStatus.PENDING.name,
                    deleted = false
                )
            )
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
        return Result.success(Unit)
    }

    suspend fun deleteDebt(ownerScope: String, debtId: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.debtRecordDao().softDelete(debtId, now)
            db.debtPaymentDao().deleteForDebt(debtId)
            db.transactionDao().softDeleteForDebt(debtId, now)
        }
        triggerBackgroundSyncIfAuthenticated(ownerScope)
    }

    suspend fun sendDueDebtReminders(ownerScope: String) {
        val prefs = preferencesManager.preferences.first()
        if (!prefs.dueRemindersEnabled) return
        val now = System.currentTimeMillis()
        val debts = db.debtRecordDao().getAllActive(ownerScope)
        debts.filter {
            NotificationHelper.isDebtDueSoon(
                dueDateMillis = it.dueDateMillis,
                status = DebtStatus.fromName(it.status),
                nowMillis = now
            )
        }.forEach { d ->
            val rem = (d.totalAmountPaisa - d.paidAmountPaisa).coerceAtLeast(0L)
            if (rem > 0L) {
                NotificationHelper.postDebtReminder(
                    context = appContext,
                    personName = d.personName,
                    remainingLabel = MoneyFormatter.formatPkr(rem, false),
                    isBorrowed = d.direction == DebtDirection.BORROWED.name
                )
            }
        }
    }

    private suspend fun syncSalaryRecordFromTransactions(ownerScope: String, monthKey: String) {
        val monthTxs = db.transactionDao().getForMonth(ownerScope, monthKey)
        val salarySum = monthTxs
            .filter { it.type == TransactionType.SALARY.name }
            .sumOf { it.amountPaisa }
        val latestReceivedAt = monthTxs
            .filter { it.type == TransactionType.SALARY.name }
            .maxOfOrNull { it.occurredAtMillis }
        val existing = db.salaryRecordDao().getForMonth(ownerScope, monthKey)
        if (existing != null) {
            db.salaryRecordDao().upsert(
                existing.copy(
                    receivedPaisa = salarySum,
                    salaryReceived = salarySum > 0L,
                    receivedAtMillis = if (salarySum > 0L) (latestReceivedAt ?: existing.receivedAtMillis) else null,
                    localUpdatedAtMillis = System.currentTimeMillis(),
                    syncStatus = SyncStatus.PENDING.name
                )
            )
        }
    }

    private suspend fun syncGoalSavedFromTransactions(goalId: String) {
        val goal = db.savingsGoalDao().getById(goalId) ?: return
        val txs = db.transactionDao().getByGoalId(goalId)
        val added = txs.filter { it.type == TransactionType.SAVINGS_ALLOCATION.name }.sumOf { it.amountPaisa }
        val withdrawn = txs.filter { it.type == TransactionType.SAVINGS_WITHDRAWAL.name }.sumOf { it.amountPaisa }
        val netSaved = (added - withdrawn).coerceAtLeast(0L)
        val newStatus = if (netSaved >= goal.targetAmountPaisa) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name
        db.savingsGoalDao().upsert(
            goal.copy(
                savedAmountPaisa = netSaved,
                status = newStatus,
                localUpdatedAtMillis = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING.name
            )
        )
    }

    private suspend fun syncBudgetNotifiedThreshold(ownerScope: String, monthKey: String, category: String) {
        val budgets = db.categoryBudgetDao().getForMonth(ownerScope, monthKey)
        val budget = budgets.firstOrNull { it.category.equals(category, ignoreCase = true) } ?: return
        val tx = db.transactionDao().getForMonth(ownerScope, monthKey).map { it.toDomain() }
        val health = FinanceCalculator.calculateBudgetHealth(monthKey, listOf(budget.toDomain()), tx).firstOrNull() ?: return
        val effectiveThreshold = NotificationHelper.computeEffectiveThreshold(
            usagePercent = health.usagePercent,
            alertAt50 = budget.alertAt50,
            alertAt75 = budget.alertAt75,
            alertAt90 = budget.alertAt90,
            alertAt100 = budget.alertAt100
        )
        if (effectiveThreshold != budget.lastNotifiedThreshold) {
            db.categoryBudgetDao().upsert(budget.copy(lastNotifiedThreshold = effectiveThreshold))
        }
    }

    private suspend fun checkBudgetAlerts(ownerScope: String, monthKey: String, category: String) {
        val prefs = preferencesManager.preferences.first()
        if (!prefs.budgetAlertsEnabled) return
        val budgets = db.categoryBudgetDao().getForMonth(ownerScope, monthKey)
        val budget = budgets.firstOrNull { it.category.equals(category, ignoreCase = true) } ?: return
        val tx = db.transactionDao().getForMonth(ownerScope, monthKey).map { it.toDomain() }
        val health = FinanceCalculator.calculateBudgetHealth(monthKey, listOf(budget.toDomain()), tx).firstOrNull() ?: return

        val crossedThreshold = NotificationHelper.evaluateCrossedBudgetThreshold(
            usagePercent = health.usagePercent,
            lastNotifiedThreshold = budget.lastNotifiedThreshold,
            alertAt50 = budget.alertAt50,
            alertAt75 = budget.alertAt75,
            alertAt90 = budget.alertAt90,
            alertAt100 = budget.alertAt100
        )
        if (crossedThreshold > 0) {
            db.categoryBudgetDao().upsert(budget.copy(lastNotifiedThreshold = crossedThreshold))
            NotificationHelper.postBudgetAlert(
                context = appContext,
                category = budget.category,
                thresholdPercent = crossedThreshold,
                spentLabel = MoneyFormatter.formatPkr(health.spentPaisa, false),
                limitLabel = MoneyFormatter.formatPkr(budget.limitPaisa, false)
            )
        }
    }

    suspend fun migrateGuestDataToGoogleUser(uid: String, displayName: String, email: String) {
        db.withTransaction {
            val guestProfile = db.userProfileDao().getProfile("guest")
            val guestTx = db.transactionDao().getAllActive("guest")
            val guestSalaries = db.salaryRecordDao().getAll("guest")
            val guestCategories = db.customCategoryDao().getAllActive("guest")
            val guestGoals = db.savingsGoalDao().getAllActive("guest")
            val guestChallenges = db.savingsChallengeDao().getAllActive("guest")
            val guestBudgets = db.categoryBudgetDao().getAllActive("guest")
            val guestDebts = db.debtRecordDao().getAllActive("guest")
            val guestDebtPayments = db.debtPaymentDao().getAllForOwner("guest")

            if (guestProfile != null && db.userProfileDao().getProfile(uid) == null) {
                db.userProfileDao().upsert(
                    guestProfile.copy(
                        userId = uid,
                        fullName = guestProfile.fullName.ifBlank { displayName },
                        email = email,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            }
            if (guestTx.isNotEmpty()) {
                db.transactionDao().upsertAll(guestTx.map { it.copy(ownerScope = uid, syncStatus = SyncStatus.PENDING.name) })
            }
            if (guestSalaries.isNotEmpty()) {
                db.salaryRecordDao().upsertAll(guestSalaries.map { it.copy(ownerScope = uid, syncStatus = SyncStatus.PENDING.name) })
            }
            if (guestCategories.isNotEmpty()) {
                db.customCategoryDao().upsertAll(guestCategories.map { it.copy(ownerScope = uid, syncStatus = SyncStatus.PENDING.name) })
            }
            if (guestGoals.isNotEmpty()) {
                db.savingsGoalDao().upsertAll(guestGoals.map { it.copy(ownerScope = uid, syncStatus = SyncStatus.PENDING.name) })
            }
            if (guestChallenges.isNotEmpty()) {
                val migratedChallenges = guestChallenges.map { ch ->
                    val newId = if (ch.id.endsWith("_guest")) {
                        ch.id.removeSuffix("_guest") + "_${uid.take(8)}"
                    } else {
                        ch.id
                    }
                    ch.copy(id = newId, ownerScope = uid, syncStatus = SyncStatus.PENDING.name)
                }
                db.savingsChallengeDao().upsertAll(migratedChallenges)
            }
            if (guestBudgets.isNotEmpty()) {
                db.categoryBudgetDao().upsertAll(guestBudgets.map { it.copy(ownerScope = uid, syncStatus = SyncStatus.PENDING.name) })
            }
            if (guestDebts.isNotEmpty()) {
                db.debtRecordDao().upsertAll(guestDebts.map { it.copy(ownerScope = uid, syncStatus = SyncStatus.PENDING.name) })
            }
            if (guestDebtPayments.isNotEmpty()) {
                db.debtPaymentDao().insertAll(guestDebtPayments.map { it.copy(ownerScope = uid) })
            }
        }
        ensureInitializedForOwner(uid, displayName, email)
        triggerBackgroundSyncIfAuthenticated(uid)
    }

    suspend fun syncNow(): Result<Int> {
        val result = syncService.syncAllForCurrentUser()
        if (result.isSuccess) {
            val count = result.getOrDefault(0)
            preferencesManager.updateSyncMetadata(
                timeMillis = System.currentTimeMillis(),
                message = if (count > 0) "Backed up $count items" else "Cloud up to date"
            )
        } else {
            val msg = result.exceptionOrNull()?.localizedMessage ?: "Cloud backup failed"
            preferencesManager.updateSyncMetadata(
                timeMillis = System.currentTimeMillis(),
                message = msg
            )
        }
        return result
    }

    suspend fun deleteAllUserData(ownerScope: String): Result<Unit> {
        if (ownerScope != "guest" && Firebase.auth.currentUser?.uid == ownerScope) {
            val cloudResult = syncService.deleteAllCloudDataForCurrentUser()
            if (cloudResult.isFailure) return cloudResult
        }
        db.transactionDao().deleteAllForOwner(ownerScope)
        db.salaryRecordDao().deleteAllForOwner(ownerScope)
        db.customCategoryDao().deleteAllForOwner(ownerScope)
        db.savingsGoalDao().deleteAllForOwner(ownerScope)
        db.savingsChallengeDao().deleteAllForOwner(ownerScope)
        db.categoryBudgetDao().deleteAllForOwner(ownerScope)
        db.debtRecordDao().deleteAllForOwner(ownerScope)
        db.debtPaymentDao().deleteAllForOwner(ownerScope)
        db.userProfileDao().deleteForOwner(ownerScope)
        return Result.success(Unit)
    }

    private fun triggerBackgroundSyncIfAuthenticated(ownerScope: String) {
        if (ownerScope != "guest" && Firebase.auth.currentUser?.uid == ownerScope) {
            SyncWorker.enqueueImmediateSync(appContext)
        }
    }

    private fun monthKeyToMidMonthMillis(monthKey: String): Long {
        return try {
            val parts = monthKey.split("-")
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.YEAR, parts[0].toInt())
                set(java.util.Calendar.MONTH, parts[1].toInt() - 1)
                set(java.util.Calendar.DAY_OF_MONTH, 15)
                set(java.util.Calendar.HOUR_OF_DAY, 12)
                set(java.util.Calendar.MINUTE, 0)
            }
            cal.timeInMillis
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}

private fun UserProfileEntity.toDomain() = UserProfile(
    userId = userId,
    fullName = fullName,
    email = email,
    currency = currency,
    language = AppLanguage.fromCode(language),
    salaryDay = salaryDay,
    monthlySalaryPaisa = monthlySalaryPaisa,
    monthlySavingsTargetPaisa = monthlySavingsTargetPaisa,
    openingBalancePaisa = openingBalancePaisa,
    onboardingCompleted = onboardingCompleted,
    budgetAlertsEnabled = budgetAlertsEnabled,
    dueRemindersEnabled = dueRemindersEnabled,
    updatedAtMillis = updatedAtMillis
)

private fun TransactionEntity.toDomain() = FinanceTransaction(
    id = id,
    ownerScope = ownerScope,
    type = TransactionType.fromName(type),
    amountPaisa = amountPaisa,
    category = category,
    description = description,
    paymentMethod = paymentMethod,
    monthKey = monthKey,
    notes = notes,
    linkedGoalId = linkedGoalId,
    linkedChallengeId = linkedChallengeId,
    linkedDebtId = linkedDebtId,
    occurredAtMillis = occurredAtMillis,
    localUpdatedAtMillis = localUpdatedAtMillis,
    syncStatus = SyncStatus.fromName(syncStatus)
)

private fun SalaryRecordEntity.toDomain() = SalaryRecord(
    monthKey = monthKey,
    ownerScope = ownerScope,
    baseSalaryPaisa = baseSalaryPaisa,
    receivedPaisa = receivedPaisa,
    salaryReceived = salaryReceived,
    paymentDay = paymentDay,
    receivedAtMillis = receivedAtMillis,
    notes = notes,
    localUpdatedAtMillis = localUpdatedAtMillis,
    syncStatus = SyncStatus.fromName(syncStatus)
)

private fun CustomCategoryEntity.toDomain() = CustomCategory(
    id = id,
    ownerScope = ownerScope,
    name = name,
    type = CategoryType.fromName(type),
    iconKey = iconKey,
    colorHex = colorHex,
    localUpdatedAtMillis = localUpdatedAtMillis,
    syncStatus = SyncStatus.fromName(syncStatus)
)

private fun SavingsGoalEntity.toDomain() = SavingsGoal(
    id = id,
    ownerScope = ownerScope,
    name = name,
    category = category,
    targetAmountPaisa = targetAmountPaisa,
    savedAmountPaisa = savedAmountPaisa,
    plannedMonthlyPaisa = plannedMonthlyPaisa,
    targetDateMillis = targetDateMillis,
    status = GoalStatus.fromName(status),
    localUpdatedAtMillis = localUpdatedAtMillis,
    syncStatus = SyncStatus.fromName(syncStatus)
)

private fun SavingsChallengeEntity.toDomain() = SavingsChallenge(
    id = id,
    ownerScope = ownerScope,
    title = title,
    cadence = ChallengeCadence.fromName(cadence),
    stepAmountPaisa = stepAmountPaisa,
    targetCount = targetCount,
    completedCount = completedCount,
    totalSavedPaisa = totalSavedPaisa,
    active = active,
    lastConfirmedDate = lastConfirmedDate,
    completionDates = completionDatesCsv.split(",").filter { it.isNotBlank() },
    localUpdatedAtMillis = localUpdatedAtMillis,
    syncStatus = SyncStatus.fromName(syncStatus)
)

private fun CategoryBudgetEntity.toDomain() = CategoryBudget(
    id = id,
    ownerScope = ownerScope,
    monthKey = monthKey,
    category = category,
    limitPaisa = limitPaisa,
    alertAt50 = alertAt50,
    alertAt75 = alertAt75,
    alertAt90 = alertAt90,
    alertAt100 = alertAt100,
    localUpdatedAtMillis = localUpdatedAtMillis,
    syncStatus = SyncStatus.fromName(syncStatus)
)

private fun DebtRecordEntity.toDomain() = DebtRecord(
    id = id,
    ownerScope = ownerScope,
    direction = DebtDirection.fromName(direction),
    personName = personName,
    totalAmountPaisa = totalAmountPaisa,
    paidAmountPaisa = paidAmountPaisa,
    status = DebtStatus.fromName(status),
    description = description,
    createdDateMillis = createdDateMillis,
    dueDateMillis = dueDateMillis,
    localUpdatedAtMillis = localUpdatedAtMillis,
    syncStatus = SyncStatus.fromName(syncStatus)
)

private fun DebtPaymentEntity.toDomain() = DebtPayment(
    id = id,
    debtId = debtId,
    ownerScope = ownerScope,
    amountPaisa = amountPaisa,
    note = note,
    paidAtMillis = paidAtMillis
)
