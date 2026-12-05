package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.savewise.data.local.PreferencesManager
import com.example.savewise.data.local.SaveWiseDatabase
import com.example.savewise.data.remote.FirestoreSyncService
import com.example.savewise.data.repository.SaveWiseRepository
import com.example.savewise.domain.model.DebtDirection
import com.example.savewise.domain.model.DebtStatus
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.domain.usecase.FinanceCalculator
import com.example.savewise.utils.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: SaveWiseDatabase
    private lateinit var repository: SaveWiseRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SaveWiseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SaveWiseRepository(
            context = context,
            db = db,
            preferencesManager = PreferencesManager(context),
            syncService = FirestoreSyncService(context, db)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read app name string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("SaveWise", appName)
    }

    @Test
    fun `guest initialization seeds default savings challenges and zero profile`() = runTest {
        repository.ensureInitializedForOwner("guest", "Test User", "")
        val profile = repository.observeProfile("guest").first()
        val challenges = repository.observeChallenges("guest").first()
        assertEquals("guest", profile?.userId)
        assertEquals(0L, profile?.monthlySalaryPaisa)
        assertEquals(4, challenges.size)
    }

    @Test
    fun `salary duplicate prevention blocks double payment unless explicitly allowed`() = runTest {
        val owner = "guest"
        val month = DateUtils.currentMonthKey()
        repository.ensureInitializedForOwner(owner)

        val first = repository.recordSalaryPayment(owner, month, 10_000_000L, 1, "Bank Transfer")
        assertTrue(first.isSuccess)

        val duplicate = repository.recordSalaryPayment(owner, month, 10_000_000L, 1, "Bank Transfer")
        assertTrue(duplicate.isFailure)
        assertTrue(duplicate.exceptionOrNull()?.message?.startsWith("DUPLICATE_SALARY:") == true)

        val forced = repository.recordSalaryPayment(owner, month, 2_000_000L, 1, "Bank Transfer", allowDuplicate = true)
        assertTrue(forced.isSuccess)

        val salaryRecord = repository.observeSalaryRecords(owner).first().first { it.monthKey == month }
        assertEquals(12_000_000L, salaryRecord.receivedPaisa)
    }

    @Test
    fun `goal allocation and withdrawal adjust balance without double counting expenses`() = runTest {
        val owner = "guest"
        val month = DateUtils.currentMonthKey()
        repository.ensureInitializedForOwner(owner)
        repository.recordSalaryPayment(owner, month, 5_000_000L, 1, "Bank Transfer")

        repository.createGoal(owner, "Emergency Fund", "Emergency Fund", 10_000_000L, 1_000_000L, System.currentTimeMillis() + 86_400_000L)
        val goal = repository.observeGoals(owner).first().first()
        repository.allocateToGoal(owner, goal.id, 1_000_000L)
        repository.withdrawFromGoal(owner, goal.id, 400_000L)

        val updatedGoal = repository.observeGoals(owner).first().first()
        val txs = repository.observeTransactions(owner).first()
        val summary = FinanceCalculator.calculateMonthlySummary(
            monthKey = month,
            initialOpeningBalancePaisa = 0L,
            allTransactions = txs,
            goals = listOf(updatedGoal),
            challenges = emptyList(),
            debts = emptyList(),
            budgets = emptyList()
        )

        assertEquals(600_000L, updatedGoal.savedAmountPaisa)
        assertEquals(0L, summary.monthlyExpensesPaisa)
        assertEquals(600_000L, summary.totalAllocatedSavingsPaisa)
        assertEquals(4_400_000L, summary.availableBalancePaisa)
    }

    @Test
    fun `debt partial and full repayments update status and cash flow`() = runTest {
        val owner = "guest"
        repository.ensureInitializedForOwner(owner)
        repository.addOrUpdateDebt(
            ownerScope = owner,
            direction = DebtDirection.BORROWED,
            personName = "Bilal",
            totalAmountPaisa = 1_000_000L,
            dueDateMillis = System.currentTimeMillis() + 7 * 86_400_000L,
            description = "Bike repair",
            reflectInCashFlow = true
        )
        val debt = repository.observeDebts(owner).first().first()
        assertEquals(DebtStatus.PENDING, debt.status)

        repository.recordDebtPayment(owner, debt.id, 400_000L, "First installment")
        val partialDebt = repository.observeDebts(owner).first().first()
        assertEquals(DebtStatus.PARTIAL, partialDebt.status)
        assertEquals(600_000L, partialDebt.remainingPaisa)

        repository.recordDebtPayment(owner, debt.id, 600_000L, "Final")
        val settledDebt = repository.observeDebts(owner).first().first()
        assertEquals(DebtStatus.SETTLED, settledDebt.status)
        assertEquals(0L, settledDebt.remainingPaisa)

        val txs = repository.observeTransactions(owner).first()
        assertEquals(1, txs.count { it.type == TransactionType.DEBT_BORROWED_IN })
        assertEquals(2, txs.count { it.type == TransactionType.DEBT_REPAYMENT_OUT })
    }

    @Test
    fun `budget threshold calculation reflects expenses and refunds accurately`() = runTest {
        val owner = "guest"
        val month = DateUtils.currentMonthKey()
        repository.ensureInitializedForOwner(owner)
        repository.upsertBudget(owner, month, "Food", 1_000_000L, true, true, true, true)
        repository.addOrUpdateTransaction(owner, type = TransactionType.EXPENSE, amountPaisa = 900_000L, category = "Food", description = "Dinner", paymentMethod = "Cash", occurredAtMillis = System.currentTimeMillis())
        repository.addOrUpdateTransaction(owner, type = TransactionType.REFUND, amountPaisa = 150_000L, category = "Food", description = "Refund", paymentMethod = "Cash", occurredAtMillis = System.currentTimeMillis())

        val budgets = repository.observeBudgets(owner).first()
        val txs = repository.observeTransactions(owner).first()
        val health = FinanceCalculator.calculateBudgetHealth(month, budgets, txs).first()
        assertEquals(750_000L, health.spentPaisa)
        assertEquals(75, health.usagePercent)
    }

    @Test
    fun `updateGoal deleteChallenge and deleting salary tx keep repository consistent`() = runTest {
        val owner = "guest"
        val month = DateUtils.currentMonthKey()
        repository.ensureInitializedForOwner(owner)

        repository.createGoal(owner, "Laptop", "Gadgets", 10_000_000L, 500_000L, System.currentTimeMillis() + 86_400_000L)
        val goal = repository.observeGoals(owner).first().first()
        repository.updateGoal(owner, goal.id, "MacBook", "Gadgets", 15_000_000L, 1_000_000L, goal.targetDateMillis)
        val updated = repository.observeGoals(owner).first().first()
        assertEquals("MacBook", updated.name)
        assertEquals(15_000_000L, updated.targetAmountPaisa)

        repository.createCustomChallenge(owner, "Tea Saver", com.example.savewise.domain.model.ChallengeCadence.DAILY, 5_000L, 10)
        val customChallenge = repository.observeChallenges(owner).first().first { it.title == "Tea Saver" }
        repository.deleteChallenge(owner, customChallenge.id)
        assertTrue(repository.observeChallenges(owner).first().none { it.id == customChallenge.id })

        repository.recordSalaryPayment(owner, month, 8_000_000L, 1, "Bank Transfer")
        val salaryTx = repository.observeTransactions(owner).first().first { it.type == TransactionType.SALARY }
        repository.deleteTransaction(owner, salaryTx.id)
        val salaryRecord = repository.observeSalaryRecords(owner).first().first { it.monthKey == month }
        assertEquals(0L, salaryRecord.receivedPaisa)
        assertEquals(false, salaryRecord.salaryReceived)
    }

    @Test
    fun `guest to Google migration transfers ledger data cleanly without inventing balances`() = runTest {
        val month = DateUtils.currentMonthKey()
        repository.ensureInitializedForOwner("guest", "Ayesha", "")
        repository.addOrUpdateTransaction(
            ownerScope = "guest",
            type = TransactionType.EXPENSE,
            amountPaisa = 250_000L,
            category = "Groceries",
            description = "Milk & Bread",
            paymentMethod = "Cash",
            occurredAtMillis = System.currentTimeMillis()
        )
        repository.upsertBudget("guest", month, "Groceries", 1_000_000L, true, true, true, true)

        repository.migrateGuestDataToGoogleUser("uid_12345", "Ayesha Khan", "ayesha@example.com")

        val migratedProfile = repository.observeProfile("uid_12345").first()
        val migratedTxs = repository.observeTransactions("uid_12345").first()
        val migratedBudgets = repository.observeBudgets("uid_12345").first()
        assertEquals("uid_12345", migratedProfile?.userId)
        assertEquals("ayesha@example.com", migratedProfile?.email)
        assertEquals(1, migratedTxs.size)
        assertEquals(1, migratedBudgets.size)
    }
}
