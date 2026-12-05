package com.example.savewise.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.savewise.data.local.AppPreferences
import com.example.savewise.data.remote.AiSavingsCoachService
import com.example.savewise.data.repository.SaveWiseRepository
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.BudgetHealth
import com.example.savewise.domain.model.CategoryBudget
import com.example.savewise.domain.model.CategoryType
import com.example.savewise.domain.model.ChallengeCadence
import com.example.savewise.domain.model.CoachTip
import com.example.savewise.domain.model.CustomCategory
import com.example.savewise.domain.model.DebtDirection
import com.example.savewise.domain.model.DebtPayment
import com.example.savewise.domain.model.DebtRecord
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.MonthlyComparison
import com.example.savewise.domain.model.MonthlySummary
import com.example.savewise.domain.model.SalaryRecord
import com.example.savewise.domain.model.SavingsChallenge
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.domain.model.ThemePreference
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.domain.model.UserProfile
import com.example.savewise.domain.usecase.FinanceCalculator
import com.example.savewise.domain.usecase.RuleBasedCoachEngine
import com.example.savewise.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SaveWiseUiState(
    val ownerScope: String = "guest",
    val isGuest: Boolean = true,
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val preferences: AppPreferences = AppPreferences(),
    val selectedMonthKey: String = DateUtils.currentMonthKey(),
    val transactions: List<FinanceTransaction> = emptyList(),
    val salaryRecords: List<SalaryRecord> = emptyList(),
    val customCategories: List<CustomCategory> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val challenges: List<SavingsChallenge> = emptyList(),
    val budgets: List<CategoryBudget> = emptyList(),
    val debts: List<DebtRecord> = emptyList(),
    val debtPayments: List<DebtPayment> = emptyList(),
    val summary: MonthlySummary = FinanceCalculator.calculateMonthlySummary(
        monthKey = DateUtils.currentMonthKey(),
        initialOpeningBalancePaisa = 0L,
        allTransactions = emptyList(),
        goals = emptyList(),
        challenges = emptyList(),
        debts = emptyList(),
        budgets = emptyList()
    ),
    val budgetHealth: List<BudgetHealth> = emptyList(),
    val monthlyComparisons: List<MonthlyComparison> = emptyList(),
    val dailyTip: CoachTip = CoachTip(
        title = "Start Small, Save Steadily",
        message = "Setting aside Rs. 100 a day adds up to Rs. 36,500 in 365 days.",
        categoryTag = "Habit",
        isAiGenerated = false
    ),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val pendingDuplicateSalaryPayload: PendingSalaryPayment? = null
)

data class PendingSalaryPayment(
    val monthKey: String,
    val amountPaisa: Long,
    val paymentDay: Int,
    val paymentMethod: String,
    val notes: String?
)

private data class LocalFinanceBundle(
    val profile: UserProfile?,
    val prefs: AppPreferences,
    val transactions: List<FinanceTransaction>,
    val salaryRecords: List<SalaryRecord>,
    val customCategories: List<CustomCategory>,
    val goals: List<SavingsGoal>,
    val challenges: List<SavingsChallenge>,
    val budgets: List<CategoryBudget>,
    val debts: List<DebtRecord>,
    val debtPayments: List<DebtPayment>
)

private data class UiMetaState(
    val selectedMonth: String,
    val isSyncing: Boolean,
    val statusMessage: String?,
    val errorMessage: String?,
    val aiTipOverride: CoachTip?,
    val pendingDupSalary: PendingSalaryPayment?
)

class SaveWiseViewModel(
    private val repository: SaveWiseRepository,
    private val ownerScope: String,
    private val defaultDisplayName: String,
    private val defaultEmail: String,
    private val coachService: AiSavingsCoachService = AiSavingsCoachService()
) : ViewModel() {

    private val selectedMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    private val isSyncing = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val aiTipOverride = MutableStateFlow<CoachTip?>(null)
    private val pendingDuplicateSalary = MutableStateFlow<PendingSalaryPayment?>(null)

    init {
        viewModelScope.launch {
            repository.ensureInitializedForOwner(ownerScope, defaultDisplayName, defaultEmail)
            repository.sendDueDebtReminders(ownerScope)
        }
    }

    private val coreDataFlow = combine(
        repository.observeProfile(ownerScope),
        repository.preferencesManager.preferences,
        repository.observeTransactions(ownerScope),
        repository.observeSalaryRecords(ownerScope),
        repository.observeCustomCategories(ownerScope)
    ) { profile, prefs, txs, salaries, categories ->
        LocalFinanceBundle(
            profile = profile,
            prefs = prefs,
            transactions = txs,
            salaryRecords = salaries,
            customCategories = categories,
            goals = emptyList(),
            challenges = emptyList(),
            budgets = emptyList(),
            debts = emptyList(),
            debtPayments = emptyList()
        )
    }

    private val secondaryDataFlow = combine(
        repository.observeGoals(ownerScope),
        repository.observeChallenges(ownerScope),
        repository.observeBudgets(ownerScope),
        repository.observeDebts(ownerScope),
        repository.observeDebtPayments(ownerScope)
    ) { goals, challenges, budgets, debts, payments ->
        SecondaryBundle(goals, challenges, budgets, debts, payments)
    }

    private val metaFlow = combine(
        selectedMonthKey,
        isSyncing,
        statusMessage,
        errorMessage,
        aiTipOverride
    ) { month, syncing, status, err, aiTip ->
        UiMetaState(month, syncing, status, err, aiTip, null)
    }.combine(pendingDuplicateSalary) { meta, dup ->
        meta.copy(pendingDupSalary = dup)
    }

    val uiState: StateFlow<SaveWiseUiState> = combine(
        coreDataFlow,
        secondaryDataFlow,
        metaFlow
    ) { core, sec, meta ->
        val language = core.profile?.language ?: core.prefs.language
        val openingBalance = core.profile?.openingBalancePaisa ?: 0L
        val targetSavings = core.profile?.monthlySavingsTargetPaisa ?: 0L
        val summary = FinanceCalculator.calculateMonthlySummary(
            monthKey = meta.selectedMonth,
            initialOpeningBalancePaisa = openingBalance,
            allTransactions = core.transactions,
            goals = sec.goals,
            challenges = sec.challenges,
            debts = sec.debts,
            budgets = sec.budgets,
            monthlySavingsTargetPaisa = targetSavings
        )
        val budgetHealth = FinanceCalculator.calculateBudgetHealth(
            monthKey = meta.selectedMonth,
            budgets = sec.budgets,
            transactions = core.transactions
        )
        val comparisons = FinanceCalculator.calculateMultiMonthComparison(
            endMonthKey = meta.selectedMonth,
            monthCount = 6,
            transactions = core.transactions
        )
        val ruleTip = RuleBasedCoachEngine.generateDailyTip(
            summary = summary,
            goals = sec.goals,
            budgetHealth = budgetHealth,
            language = language
        )
        SaveWiseUiState(
            ownerScope = ownerScope,
            isGuest = ownerScope == "guest",
            isLoading = false,
            profile = core.profile,
            preferences = core.prefs,
            selectedMonthKey = meta.selectedMonth,
            transactions = core.transactions,
            salaryRecords = core.salaryRecords,
            customCategories = core.customCategories,
            goals = sec.goals,
            challenges = sec.challenges,
            budgets = sec.budgets,
            debts = sec.debts,
            debtPayments = sec.debtPayments,
            summary = summary,
            budgetHealth = budgetHealth,
            monthlyComparisons = comparisons,
            dailyTip = meta.aiTipOverride ?: ruleTip,
            isSyncing = meta.isSyncing,
            statusMessage = meta.statusMessage,
            errorMessage = meta.errorMessage,
            pendingDuplicateSalaryPayload = meta.pendingDupSalary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SaveWiseUiState(ownerScope = ownerScope, isGuest = ownerScope == "guest")
    )

    fun selectMonth(monthKey: String) {
        selectedMonthKey.value = monthKey
    }

    fun shiftMonth(delta: Int) {
        selectedMonthKey.value = DateUtils.shiftMonthKey(selectedMonthKey.value, delta)
    }

    fun clearMessages() {
        statusMessage.value = null
        errorMessage.value = null
    }

    fun notifyMessage(message: String) {
        statusMessage.value = message
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.preferencesManager.setLanguage(language)
            uiState.value.profile?.let { prof ->
                repository.saveProfile(prof.copy(language = language))
            }
            aiTipOverride.value = null
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            repository.preferencesManager.setThemePreference(theme)
        }
    }

    fun setNotificationPrefs(budgetAlerts: Boolean, dueReminders: Boolean) {
        viewModelScope.launch {
            repository.preferencesManager.setBudgetAlertsEnabled(budgetAlerts)
            repository.preferencesManager.setDueRemindersEnabled(dueReminders)
            uiState.value.profile?.let { prof ->
                repository.saveProfile(
                    prof.copy(
                        budgetAlertsEnabled = budgetAlerts,
                        dueRemindersEnabled = dueReminders
                    )
                )
            }
        }
    }

    fun saveOnboardingProfile(
        fullName: String,
        salaryPaisa: Long,
        salaryDay: Int,
        language: AppLanguage,
        monthlySavingsTargetPaisa: Long,
        openingBalancePaisa: Long = 0L
    ) {
        viewModelScope.launch {
            val current = uiState.value.profile ?: UserProfile(userId = ownerScope)
            repository.saveProfile(
                current.copy(
                    userId = ownerScope,
                    fullName = fullName.ifBlank { defaultDisplayName.ifBlank { "SaveWise User" } },
                    email = current.email.ifBlank { defaultEmail },
                    currency = "PKR",
                    language = language,
                    salaryDay = salaryDay.coerceIn(1, 31),
                    monthlySalaryPaisa = salaryPaisa.coerceAtLeast(0L),
                    monthlySavingsTargetPaisa = monthlySavingsTargetPaisa.coerceAtLeast(0L),
                    openingBalancePaisa = openingBalancePaisa,
                    onboardingCompleted = true
                )
            )
            repository.preferencesManager.setOnboardingSeen(true)
        }
    }

    fun updateProfileSettings(
        fullName: String,
        salaryPaisa: Long,
        salaryDay: Int,
        monthlySavingsTargetPaisa: Long,
        openingBalancePaisa: Long
    ) {
        viewModelScope.launch {
            val current = uiState.value.profile ?: UserProfile(userId = ownerScope)
            repository.saveProfile(
                current.copy(
                    fullName = fullName,
                    monthlySalaryPaisa = salaryPaisa,
                    salaryDay = salaryDay,
                    monthlySavingsTargetPaisa = monthlySavingsTargetPaisa,
                    openingBalancePaisa = openingBalancePaisa,
                    onboardingCompleted = true
                )
            )
            statusMessage.value = "Profile settings saved"
        }
    }

    fun addOrUpdateTransaction(
        id: String? = null,
        type: TransactionType,
        amountPaisa: Long,
        category: String,
        description: String,
        paymentMethod: String,
        occurredAtMillis: Long,
        notes: String?
    ) {
        viewModelScope.launch {
            val res = repository.addOrUpdateTransaction(
                ownerScope = ownerScope,
                id = id,
                type = type,
                amountPaisa = amountPaisa,
                category = category,
                description = description,
                paymentMethod = paymentMethod,
                occurredAtMillis = occurredAtMillis,
                notes = notes
            )
            res.onSuccess {
                statusMessage.value = if (id == null) "Transaction saved" else "Transaction updated"
            }.onFailure {
                errorMessage.value = it.localizedMessage ?: "Failed to save transaction"
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            repository.deleteTransaction(ownerScope, txId)
            statusMessage.value = "Transaction deleted"
        }
    }

    fun updateMonthlySalaryConfig(monthKey: String, baseSalaryPaisa: Long, paymentDay: Int, notes: String?) {
        viewModelScope.launch {
            repository.upsertSalaryConfig(ownerScope, monthKey, baseSalaryPaisa, paymentDay, notes)
            statusMessage.value = "Salary settings updated for $monthKey"
        }
    }

    fun recordSalaryPayment(
        monthKey: String,
        amountPaisa: Long,
        paymentDay: Int,
        paymentMethod: String,
        notes: String?,
        allowDuplicate: Boolean = false
    ) {
        viewModelScope.launch {
            val res = repository.recordSalaryPayment(
                ownerScope = ownerScope,
                monthKey = monthKey,
                amountPaisa = amountPaisa,
                paymentDay = paymentDay,
                paymentMethod = paymentMethod,
                allowDuplicate = allowDuplicate,
                notes = notes
            )
            res.onSuccess {
                pendingDuplicateSalary.value = null
                statusMessage.value = "Salary payment recorded for $monthKey"
            }.onFailure { err ->
                if (err.message?.startsWith("DUPLICATE_SALARY:") == true) {
                    pendingDuplicateSalary.value = PendingSalaryPayment(
                        monthKey = monthKey,
                        amountPaisa = amountPaisa,
                        paymentDay = paymentDay,
                        paymentMethod = paymentMethod,
                        notes = notes
                    )
                } else {
                    errorMessage.value = err.localizedMessage ?: "Failed to record salary"
                }
            }
        }
    }

    fun dismissDuplicateSalaryPrompt() {
        pendingDuplicateSalary.value = null
    }

    fun confirmDuplicateSalaryPayment() {
        val pending = pendingDuplicateSalary.value ?: return
        recordSalaryPayment(
            monthKey = pending.monthKey,
            amountPaisa = pending.amountPaisa,
            paymentDay = pending.paymentDay,
            paymentMethod = pending.paymentMethod,
            notes = pending.notes,
            allowDuplicate = true
        )
    }

    fun addCustomCategory(name: String, type: CategoryType) {
        viewModelScope.launch {
            repository.addCustomCategory(ownerScope, name, type)
                .onSuccess { statusMessage.value = "Category '$name' added" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun createGoal(name: String, category: String, targetPaisa: Long, plannedMonthlyPaisa: Long, targetDateMillis: Long) {
        viewModelScope.launch {
            repository.createGoal(ownerScope, name, category, targetPaisa, plannedMonthlyPaisa, targetDateMillis)
                .onSuccess { statusMessage.value = "Savings goal created" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun allocateToGoal(goalId: String, amountPaisa: Long, paymentMethod: String = "Bank Transfer") {
        viewModelScope.launch {
            repository.allocateToGoal(ownerScope, goalId, amountPaisa, paymentMethod)
                .onSuccess { statusMessage.value = "Savings allocated to goal" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun withdrawFromGoal(goalId: String, amountPaisa: Long) {
        viewModelScope.launch {
            repository.withdrawFromGoal(ownerScope, goalId, amountPaisa)
                .onSuccess { statusMessage.value = "Amount returned to Available Balance" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun updateGoal(goalId: String, name: String, category: String, targetPaisa: Long, plannedMonthlyPaisa: Long, targetDateMillis: Long) {
        viewModelScope.launch {
            repository.updateGoal(ownerScope, goalId, name, category, targetPaisa, plannedMonthlyPaisa, targetDateMillis)
                .onSuccess { statusMessage.value = "Savings goal updated" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(ownerScope, goalId)
            statusMessage.value = "Goal deleted"
        }
    }

    fun deleteChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.deleteChallenge(ownerScope, challengeId)
            statusMessage.value = "Challenge removed"
        }
    }

    fun createCustomChallenge(title: String, cadence: ChallengeCadence, stepPaisa: Long, targetCount: Int) {
        viewModelScope.launch {
            repository.createCustomChallenge(ownerScope, title, cadence, stepPaisa, targetCount)
                .onSuccess { statusMessage.value = "Savings challenge created" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun confirmChallengeSaved(challengeId: String) {
        viewModelScope.launch {
            repository.confirmChallengeSaved(ownerScope, challengeId)
                .onSuccess { statusMessage.value = "Savings confirmed & recorded!" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun upsertBudget(
        monthKey: String,
        category: String,
        limitPaisa: Long,
        alert50: Boolean,
        alert75: Boolean,
        alert90: Boolean,
        alert100: Boolean
    ) {
        viewModelScope.launch {
            repository.upsertBudget(ownerScope, monthKey, category, limitPaisa, alert50, alert75, alert90, alert100)
                .onSuccess { statusMessage.value = "Budget saved for $category" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun deleteBudget(budgetId: String) {
        viewModelScope.launch {
            repository.deleteBudget(ownerScope, budgetId)
            statusMessage.value = "Budget removed"
        }
    }

    fun addOrUpdateDebt(
        id: String? = null,
        direction: DebtDirection,
        personName: String,
        totalPaisa: Long,
        dueDateMillis: Long,
        description: String?,
        reflectInCashFlow: Boolean
    ) {
        viewModelScope.launch {
            repository.addOrUpdateDebt(ownerScope, id, direction, personName, totalPaisa, dueDateMillis, description, reflectInCashFlow)
                .onSuccess { statusMessage.value = if (id == null) "Udhar record saved" else "Udhar updated" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun recordDebtPayment(debtId: String, amountPaisa: Long, note: String?) {
        viewModelScope.launch {
            repository.recordDebtPayment(ownerScope, debtId, amountPaisa, note)
                .onSuccess { statusMessage.value = "Repayment recorded" }
                .onFailure { errorMessage.value = it.localizedMessage }
        }
    }

    fun deleteDebt(debtId: String) {
        viewModelScope.launch {
            repository.deleteDebt(ownerScope, debtId)
            statusMessage.value = "Record deleted"
        }
    }

    fun refreshAiDailyTip() {
        val state = uiState.value
        val language = state.profile?.language ?: state.preferences.language
        if (ownerScope == "guest" || !coachService.canUseCloudAi()) {
            aiTipOverride.value = null
            statusMessage.value = if (language == AppLanguage.UR_ROMAN) {
                "Offline rule-based mashwara dikhaya ja raha hai. Cloud AI ke liye Settings se Google Sign-In karein."
            } else {
                "Showing offline rule-based tip. Sign in with Google in Settings for Cloud AI insights."
            }
            return
        }
        viewModelScope.launch {
            val res = coachService.generateQuickTip(
                summary = state.summary,
                goals = state.goals,
                budgetHealth = state.budgetHealth,
                language = language
            )
            res.onSuccess { tip -> aiTipOverride.value = tip }
                .onFailure { err ->
                    errorMessage.value = "AI Tip unavailable (${err.localizedMessage ?: "check connection"}). Showing built-in tip."
                }
        }
    }

    fun syncNow() {
        if (ownerScope == "guest") {
            errorMessage.value = "Sign in with Google in Settings to enable Cloud Backup."
            return
        }
        viewModelScope.launch {
            isSyncing.value = true
            val res = repository.syncNow()
            isSyncing.value = false
            res.onSuccess { count ->
                statusMessage.value = if (count > 0) "Cloud backup succeeded ($count synced)" else "Cloud backup is up to date"
            }.onFailure { err ->
                errorMessage.value = "Cloud backup failed: ${err.localizedMessage ?: "Check connection"}"
            }
        }
    }

    fun deleteAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAllUserData(ownerScope)
            res.onSuccess {
                statusMessage.value = "All data deleted"
                onComplete()
            }.onFailure { err ->
                errorMessage.value = err.localizedMessage ?: "Failed to delete cloud data"
            }
        }
    }

    private data class SecondaryBundle(
        val goals: List<SavingsGoal>,
        val challenges: List<SavingsChallenge>,
        val budgets: List<CategoryBudget>,
        val debts: List<DebtRecord>,
        val debtPayments: List<DebtPayment>
    )
}
