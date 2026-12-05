package com.example.savewise

import com.example.savewise.data.remote.AiSavingsCoachService
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.DebtStatus
import com.example.savewise.domain.usecase.FinanceCalculator
import com.example.savewise.navigation.SaveWiseRoutes
import com.example.savewise.notifications.NotificationHelper
import com.example.savewise.ui.viewmodel.CoachUiState
import com.example.savewise.ui.viewmodel.CoachViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CoachViewModelNotificationAndRoutesTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun emptySummary() = FinanceCalculator.calculateMonthlySummary(
        monthKey = "2026-04",
        initialOpeningBalancePaisa = 0L,
        allTransactions = emptyList(),
        goals = emptyList(),
        challenges = emptyList(),
        debts = emptyList(),
        budgets = emptyList()
    )

    @Test
    fun `coach viewmodel blocks guest and unauthenticated cloud chat requests and supports offline reports`() {
        val viewModel = CoachViewModel(AiSavingsCoachService(isUserAuthenticated = { false }))
        val summary = emptySummary()

        viewModel.askCoach(
            isGuest = true,
            prompt = "How do I save more?",
            summary = summary,
            goals = emptyList(),
            budgetHealth = emptyList(),
            language = AppLanguage.EN
        )
        assertTrue(viewModel.uiState.value is CoachUiState.AuthRequired)
        assertTrue(viewModel.messages.value.isEmpty())

        viewModel.askCoach(
            isGuest = false,
            prompt = "Meri bachat ka plan batao",
            summary = summary,
            goals = emptyList(),
            budgetHealth = emptyList(),
            language = AppLanguage.UR_ROMAN
        )
        assertTrue(viewModel.uiState.value is CoachUiState.AuthRequired)
        assertTrue(viewModel.messages.value.isEmpty())

        viewModel.generateSmartPlan(
            isGuest = true,
            summary = summary,
            goals = emptyList(),
            budgetHealth = emptyList(),
            language = AppLanguage.UR_ROMAN
        )
        assertTrue(viewModel.uiState.value is CoachUiState.AuthRequired)
        assertNotNull(viewModel.structuredPlan.value)
        assertFalse(viewModel.structuredPlan.value!!.isAiGenerated)

        viewModel.showBuiltInRuleBasedReport(
            summary = summary,
            goals = emptyList(),
            budgetHealth = emptyList(),
            language = AppLanguage.EN
        )
        assertTrue(viewModel.uiState.value is CoachUiState.Success)
        assertEquals(1, viewModel.messages.value.size)
        assertTrue(viewModel.messages.value.first().isRuleBasedFallback)

        viewModel.clearConversation()
        assertEquals(CoachUiState.Idle, viewModel.uiState.value)
        assertTrue(viewModel.messages.value.isEmpty())
        assertNull(viewModel.structuredPlan.value)
    }

    @Test
    fun `notification helper evaluates budget thresholds and debt due windows deterministically`() {
        assertEquals(0, NotificationHelper.computeEffectiveThreshold(49, true, true, true, true))
        assertEquals(50, NotificationHelper.computeEffectiveThreshold(50, true, true, true, true))
        assertEquals(75, NotificationHelper.computeEffectiveThreshold(89, true, true, true, true))
        assertEquals(50, NotificationHelper.computeEffectiveThreshold(89, true, false, true, true))
        assertEquals(100, NotificationHelper.computeEffectiveThreshold(105, true, true, true, true))

        assertEquals(75, NotificationHelper.evaluateCrossedBudgetThreshold(80, 50, true, true, true, true))
        assertEquals(0, NotificationHelper.evaluateCrossedBudgetThreshold(80, 75, true, true, true, true))
        assertEquals(90, NotificationHelper.evaluateCrossedBudgetThreshold(92, 75, true, true, true, true))

        val now = 1_775_000_000_000L
        val within24h = now + (24L * 60L * 60L * 1000L)
        val after72h = now + (72L * 60L * 60L * 1000L)
        val overdue = now - (12L * 60L * 60L * 1000L)

        assertTrue(NotificationHelper.isDebtDueSoon(within24h, DebtStatus.PENDING, now))
        assertTrue(NotificationHelper.isDebtDueSoon(overdue, DebtStatus.PARTIAL, now))
        assertFalse(NotificationHelper.isDebtDueSoon(after72h, DebtStatus.PENDING, now))
        assertFalse(NotificationHelper.isDebtDueSoon(overdue, DebtStatus.SETTLED, now))
    }

    @Test
    fun `navigation routes are distinct and cover all SaveWise destinations`() {
        val routes = listOf(
            SaveWiseRoutes.ROUTE_HOME,
            SaveWiseRoutes.ROUTE_TRANSACTIONS,
            SaveWiseRoutes.ROUTE_SAVINGS,
            SaveWiseRoutes.ROUTE_REPORTS,
            SaveWiseRoutes.ROUTE_SETTINGS,
            SaveWiseRoutes.ROUTE_SALARY,
            SaveWiseRoutes.ROUTE_COACH,
            SaveWiseRoutes.ROUTE_DEBTS,
            SaveWiseRoutes.ROUTE_BUDGETS
        )
        assertTrue(routes.all { it.isNotBlank() })
        assertEquals(routes.size, routes.toSet().size)
    }
}
