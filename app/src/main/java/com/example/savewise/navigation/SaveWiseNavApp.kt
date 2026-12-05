package com.example.savewise.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.ui.budgets.BudgetsScreen
import com.example.savewise.ui.coach.CoachScreen
import com.example.savewise.ui.components.PastelIconTile
import com.example.savewise.ui.dashboard.HomeDashboardScreen
import com.example.savewise.ui.debts.DebtsScreen
import com.example.savewise.ui.reports.ReportsScreen
import com.example.savewise.ui.salary.SalaryScreen
import com.example.savewise.ui.savings.SavingsScreen
import com.example.savewise.ui.settings.SettingsScreen
import com.example.savewise.ui.transactions.TransactionsScreen
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.ui.viewmodel.SaveWiseViewModel
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.PastelBlush
import com.example.ui.theme.PastelCream
import com.example.ui.theme.PastelInk
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PastelMint

object SaveWiseRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_TRANSACTIONS = "transactions"
    const val ROUTE_SAVINGS = "savings"
    const val ROUTE_REPORTS = "reports"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_SALARY = "salary"
    const val ROUTE_COACH = "coach"
    const val ROUTE_DEBTS = "debts"
    const val ROUTE_BUDGETS = "budgets"
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SaveWiseNavApp(
    state: SaveWiseUiState,
    viewModel: SaveWiseViewModel,
    onLinkGoogleSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SaveWiseRoutes.ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingTxTrigger by remember { mutableStateOf<TransactionType?>(null) }
    var showQuickAddSheet by remember { mutableStateOf(false) }

    val language = state.profile?.language ?: state.preferences.language
    val strings = StringsProvider.get(language)

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    val railNavItems = remember(language) {
        listOf(
            BottomNavItem(
                route = SaveWiseRoutes.ROUTE_HOME,
                label = strings.navHome,
                selectedIcon = Icons.Filled.GridView,
                unselectedIcon = Icons.Outlined.GridView,
                testTag = "nav_home"
            ),
            BottomNavItem(
                route = SaveWiseRoutes.ROUTE_TRANSACTIONS,
                label = strings.navTransactions,
                selectedIcon = Icons.Filled.PieChart,
                unselectedIcon = Icons.Outlined.PieChart,
                testTag = "nav_transactions"
            ),
            BottomNavItem(
                route = SaveWiseRoutes.ROUTE_SAVINGS,
                label = strings.navSavings,
                selectedIcon = Icons.Filled.AccountBalanceWallet,
                unselectedIcon = Icons.Outlined.AccountBalanceWallet,
                testTag = "nav_savings"
            ),
            BottomNavItem(
                route = SaveWiseRoutes.ROUTE_REPORTS,
                label = strings.navReports,
                selectedIcon = Icons.Filled.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                testTag = "nav_reports"
            ),
            BottomNavItem(
                route = SaveWiseRoutes.ROUTE_SETTINGS,
                label = strings.navSettings,
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_settings"
            )
        )
    }

    val compactBarItems = remember(railNavItems) {
        listOf(
            railNavItems[0], // Home
            railNavItems[1], // Transactions
            railNavItems[2], // Savings
            railNavItems[4]  // Settings / Profile
        )
    }

    val topLevelRoutes = remember {
        setOf(
            SaveWiseRoutes.ROUTE_HOME,
            SaveWiseRoutes.ROUTE_TRANSACTIONS,
            SaveWiseRoutes.ROUTE_SAVINGS,
            SaveWiseRoutes.ROUTE_REPORTS,
            SaveWiseRoutes.ROUTE_SETTINGS
        )
    }
    val showTopLevelNav = currentRoute in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    ObsidianCenterFabBottomBar(
                        items = compactBarItems,
                        currentRoute = currentRoute,
                        onSelectRoute = ::navigateTopLevel,
                        onCenterFabClick = { showQuickAddSheet = true }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        railNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = SaveWiseRoutes.ROUTE_HOME,
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        composable(SaveWiseRoutes.ROUTE_HOME) {
                            HomeDashboardScreen(
                                state = state,
                                onPreviousMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSyncNow = { viewModel.syncNow() },
                                onQuickAddExpense = {
                                    pendingTxTrigger = TransactionType.EXPENSE
                                    navigateTopLevel(SaveWiseRoutes.ROUTE_TRANSACTIONS)
                                },
                                onQuickAddIncome = {
                                    pendingTxTrigger = TransactionType.INCOME
                                    navigateTopLevel(SaveWiseRoutes.ROUTE_TRANSACTIONS)
                                },
                                onOpenSavings = { navigateTopLevel(SaveWiseRoutes.ROUTE_SAVINGS) },
                                onOpenDebts = { navController.navigate(SaveWiseRoutes.ROUTE_DEBTS) },
                                onOpenSalary = { navController.navigate(SaveWiseRoutes.ROUTE_SALARY) },
                                onOpenBudgets = { navController.navigate(SaveWiseRoutes.ROUTE_BUDGETS) },
                                onOpenReports = { navigateTopLevel(SaveWiseRoutes.ROUTE_REPORTS) },
                                onOpenCoach = { navController.navigate(SaveWiseRoutes.ROUTE_COACH) },
                                onRefreshAiTip = { viewModel.refreshAiDailyTip() },
                                onOpenAllTransactions = { navigateTopLevel(SaveWiseRoutes.ROUTE_TRANSACTIONS) }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_TRANSACTIONS) {
                            TransactionsScreen(
                                state = state,
                                openEditorTriggerType = pendingTxTrigger,
                                onConsumeEditorTrigger = { pendingTxTrigger = null },
                                onPreviousMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onOpenBudgets = { navController.navigate(SaveWiseRoutes.ROUTE_BUDGETS) },
                                onOpenReports = { navigateTopLevel(SaveWiseRoutes.ROUTE_REPORTS) },
                                onSaveTransaction = { id, type, amountPaisa, category, desc, method, occurredAt, notes ->
                                    viewModel.addOrUpdateTransaction(
                                        id = id,
                                        type = type,
                                        amountPaisa = amountPaisa,
                                        category = category,
                                        description = desc,
                                        paymentMethod = method,
                                        occurredAtMillis = occurredAt,
                                        notes = notes
                                    )
                                },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                onAddCustomCategory = { name, catType -> viewModel.addCustomCategory(name, catType) }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_SAVINGS) {
                            SavingsScreen(
                                state = state,
                                onCreateGoal = { name, category, target, planned, targetDate ->
                                    viewModel.createGoal(name, category, target, planned, targetDate)
                                },
                                onUpdateGoal = { goalId, name, category, target, planned, targetDate ->
                                    viewModel.updateGoal(goalId, name, category, target, planned, targetDate)
                                },
                                onAllocateGoal = { goalId, amount ->
                                    viewModel.allocateToGoal(goalId, amount)
                                },
                                onWithdrawGoal = { goalId, amount ->
                                    viewModel.withdrawFromGoal(goalId, amount)
                                },
                                onDeleteGoal = { viewModel.deleteGoal(it) },
                                onCreateCustomChallenge = { title, cadence, step, count ->
                                    viewModel.createCustomChallenge(title, cadence, step, count)
                                },
                                onConfirmChallengeSaved = { viewModel.confirmChallengeSaved(it) },
                                onDeleteChallenge = { viewModel.deleteChallenge(it) },
                                onOpenCoach = { navController.navigate(SaveWiseRoutes.ROUTE_COACH) }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_REPORTS) {
                            ReportsScreen(
                                state = state,
                                onPreviousMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onExportFeedback = { msg -> viewModel.notifyMessage(msg) }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetTheme = { viewModel.setThemePreference(it) },
                                onUpdateProfile = { name, salary, day, target, opening ->
                                    viewModel.updateProfileSettings(name, salary, day, target, opening)
                                },
                                onUpdateNotifications = { budgetAlerts, dueReminders ->
                                    viewModel.setNotificationPrefs(budgetAlerts, dueReminders)
                                },
                                onSyncNow = { viewModel.syncNow() },
                                onOpenSalary = { navController.navigate(SaveWiseRoutes.ROUTE_SALARY) },
                                onOpenBudgets = { navController.navigate(SaveWiseRoutes.ROUTE_BUDGETS) },
                                onLinkGoogleSuccess = onLinkGoogleSuccess,
                                onSignOut = onSignOut,
                                onDeleteAccount = onDeleteAccount,
                                onShowMessage = { msg -> viewModel.notifyMessage(msg) }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_SALARY) {
                            SalaryScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onPreviousMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onUpdateMonthSalaryConfig = { monthKey, basePaisa, day, notes ->
                                    viewModel.updateMonthlySalaryConfig(monthKey, basePaisa, day, notes)
                                },
                                onRecordSalaryPayment = { monthKey, amountPaisa, day, method, notes ->
                                    viewModel.recordSalaryPayment(monthKey, amountPaisa, day, method, notes)
                                },
                                onAddExtraIncome = { category, amountPaisa, desc, method ->
                                    viewModel.addOrUpdateTransaction(
                                        type = TransactionType.INCOME,
                                        amountPaisa = amountPaisa,
                                        category = category,
                                        description = desc,
                                        paymentMethod = method,
                                        occurredAtMillis = System.currentTimeMillis(),
                                        notes = null
                                    )
                                },
                                onEditIncomeTx = { tx, amountPaisa, category, desc, method, occurredAtMillis, notes ->
                                    viewModel.addOrUpdateTransaction(
                                        id = tx.id,
                                        type = tx.type,
                                        amountPaisa = amountPaisa,
                                        category = category,
                                        description = desc,
                                        paymentMethod = method,
                                        occurredAtMillis = occurredAtMillis,
                                        notes = notes
                                    )
                                },
                                onDeleteIncomeTx = { txId -> viewModel.deleteTransaction(txId) },
                                onConfirmDuplicateSalary = { viewModel.confirmDuplicateSalaryPayment() },
                                onDismissDuplicateSalary = { viewModel.dismissDuplicateSalaryPrompt() }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_COACH) {
                            CoachScreen(
                                appState = state,
                                onBack = { navController.popBackStack() },
                                onToggleLanguage = { viewModel.setLanguage(it) }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_DEBTS) {
                            DebtsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSaveDebt = { id, dir, person, total, due, desc, reflect ->
                                    viewModel.addOrUpdateDebt(id, dir, person, total, due, desc, reflect)
                                },
                                onRecordPayment = { debtId, amount, note ->
                                    viewModel.recordDebtPayment(debtId, amount, note)
                                },
                                onDeleteDebt = { viewModel.deleteDebt(it) }
                            )
                        }

                        composable(SaveWiseRoutes.ROUTE_BUDGETS) {
                            BudgetsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onPreviousMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSaveBudget = { month, cat, limit, a50, a75, a90, a100 ->
                                    viewModel.upsertBudget(month, cat, limit, a50, a75, a90, a100)
                                },
                                onDeleteBudget = { viewModel.deleteBudget(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickAddSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickSheetActionTile(
                        title = strings.addExpense,
                        icon = Icons.Filled.RemoveCircle,
                        tintColor = PastelBlush,
                        modifier = Modifier.weight(1f).testTag("sheet_add_expense"),
                        onClick = {
                            showQuickAddSheet = false
                            pendingTxTrigger = TransactionType.EXPENSE
                            navigateTopLevel(SaveWiseRoutes.ROUTE_TRANSACTIONS)
                        }
                    )
                    QuickSheetActionTile(
                        title = strings.addIncome,
                        icon = Icons.Filled.AddCircle,
                        tintColor = PastelMint,
                        modifier = Modifier.weight(1f).testTag("sheet_add_income"),
                        onClick = {
                            showQuickAddSheet = false
                            pendingTxTrigger = TransactionType.INCOME
                            navigateTopLevel(SaveWiseRoutes.ROUTE_TRANSACTIONS)
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickSheetActionTile(
                        title = strings.salaryManagement,
                        icon = Icons.Filled.Payments,
                        tintColor = PastelCream,
                        modifier = Modifier.weight(1f).testTag("sheet_salary"),
                        onClick = {
                            showQuickAddSheet = false
                            navController.navigate(SaveWiseRoutes.ROUTE_SALARY)
                        }
                    )
                    QuickSheetActionTile(
                        title = strings.udharManager,
                        icon = Icons.Filled.Handshake,
                        tintColor = PastelLavender,
                        modifier = Modifier.weight(1f).testTag("sheet_debts"),
                        onClick = {
                            showQuickAddSheet = false
                            navController.navigate(SaveWiseRoutes.ROUTE_DEBTS)
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickSheetActionTile(
                        title = strings.navReports,
                        icon = Icons.Filled.BarChart,
                        tintColor = PastelMint,
                        modifier = Modifier.weight(1f).testTag("nav_reports"),
                        onClick = {
                            showQuickAddSheet = false
                            navigateTopLevel(SaveWiseRoutes.ROUTE_REPORTS)
                        }
                    )
                    QuickSheetActionTile(
                        title = strings.askAiCoach,
                        icon = Icons.Filled.AutoAwesome,
                        tintColor = PastelLavender,
                        modifier = Modifier.weight(1f).testTag("sheet_coach"),
                        onClick = {
                            showQuickAddSheet = false
                            navController.navigate(SaveWiseRoutes.ROUTE_COACH)
                        }
                    )
                }
                QuickSheetActionTile(
                    title = strings.navSavings,
                    icon = Icons.Filled.Savings,
                    tintColor = PastelCream,
                    modifier = Modifier.fillMaxWidth().testTag("sheet_savings"),
                    onClick = {
                        showQuickAddSheet = false
                        navigateTopLevel(SaveWiseRoutes.ROUTE_SAVINGS)
                    }
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun ObsidianCenterFabBottomBar(
    items: List<BottomNavItem>,
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    onCenterFabClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.take(2).forEach { item ->
                    ObsidianNavIconItem(
                        item = item,
                        selected = currentRoute == item.route,
                        onClick = { onSelectRoute(item.route) }
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(56.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(PastelCream, PastelMint, PastelBlush)
                            )
                        )
                        .clickable(onClick = onCenterFabClick)
                        .testTag("nav_quick_add"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Quick Add",
                        tint = PastelInk,
                        modifier = Modifier.size(28.dp)
                    )
                }

                items.drop(2).forEach { item ->
                    ObsidianNavIconItem(
                        item = item,
                        selected = currentRoute == item.route,
                        onClick = { onSelectRoute(item.route) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ObsidianNavIconItem(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val iconColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.label,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
        )
    }
}

@Composable
private fun QuickSheetActionTile(
    title: String,
    icon: ImageVector,
    tintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PastelIconTile(
                icon = icon,
                containerColor = tintColor,
                contentDescription = title,
                size = 38.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
