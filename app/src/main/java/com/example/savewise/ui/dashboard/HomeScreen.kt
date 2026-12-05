package com.example.savewise.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.savewise.domain.model.SyncStatus
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.ui.components.BudgetDonutRingGauge
import com.example.savewise.ui.components.CategoryDonutChart
import com.example.savewise.ui.components.CategoryGroupBudgetCard
import com.example.savewise.ui.components.CategoryProgressRowItem
import com.example.savewise.ui.components.ChartPalette
import com.example.savewise.ui.components.DailyExpenseBarChart
import com.example.savewise.ui.components.EmptyStateCard
import com.example.savewise.ui.components.PastelIconTile
import com.example.savewise.ui.components.RoundedSquareIconButton
import com.example.savewise.ui.components.SyncStatusBadge
import com.example.savewise.ui.components.categoryIcon
import com.example.savewise.ui.components.pastelColorForCategory
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PastelBlush
import com.example.ui.theme.PastelCream
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PastelMint

@Composable
fun HomeDashboardScreen(
    state: SaveWiseUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSyncNow: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddIncome: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenSalary: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenCoach: () -> Unit,
    onRefreshAiTip: () -> Unit,
    onOpenAllTransactions: () -> Unit
) {
    val language = state.profile?.language ?: state.preferences.language
    val strings = StringsProvider.get(language)
    val greeting = when (DateUtils.greetingKey()) {
        0 -> strings.greetingMorning
        1 -> strings.greetingAfternoon
        2 -> strings.greetingEvening
        else -> strings.greetingNight
    }
    val userName = state.profile?.fullName?.takeIf { it.isNotBlank() } ?: "SaveWise"
    val currentSalaryRecord = state.salaryRecords.firstOrNull { it.monthKey == state.selectedMonthKey }
    val monthTransactions = state.transactions.filter { it.monthKey == state.selectedMonthKey }
    val hasPending = state.transactions.any { it.syncStatus != SyncStatus.SYNCED } ||
        state.goals.any { it.syncStatus != SyncStatus.SYNCED }

    val syncLabel = when {
        state.isGuest -> strings.offlineGuestLabel
        state.isSyncing -> "Syncing..."
        hasPending -> strings.pendingSyncLabel
        else -> strings.syncedLabel
    }

    val expectedMonthlyBudget = when {
        state.summary.budgetTargetPaisa > 0L -> state.summary.budgetTargetPaisa
        currentSalaryRecord != null && currentSalaryRecord.baseSalaryPaisa > 0L -> currentSalaryRecord.baseSalaryPaisa
        else -> state.profile?.monthlySalaryPaisa ?: 0L
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen 1 Header: Rounded Pastel Avatar + Welcome Name + Bell/Budgets button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = PastelMint,
                        border = BorderStroke(1.5.dp, PastelMint.copy(alpha = 0.9f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        PastelIconTile(
                            icon = Icons.Filled.Person,
                            containerColor = PastelMint,
                            contentDescription = userName,
                            size = 46.dp,
                            cornerRadius = 15.dp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$userName!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                RoundedSquareIconButton(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = strings.budgetAlerts,
                    onClick = onOpenBudgets,
                    badgeDot = state.budgetHealth.any { it.usagePercent >= 80 } || hasPending,
                    modifier = Modifier.testTag("home_bell_budgets")
                )
            }
        }

        // Filter & Monthly Budget Header Strip (matching Screen 1 below welcome header)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .testTag("month_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = DateUtils.shortMonthName(state.selectedMonthKey),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .testTag("month_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next month",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (state.summary.budgetTargetPaisa > 0L) "Monthly budget" else strings.monthlyIncome,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyFormatter.formatCompactPkr(
                                if (expectedMonthlyBudget > 0L) expectedMonthlyBudget else state.summary.monthlyIncomePaisa
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    SyncStatusBadge(
                        isGuest = state.isGuest,
                        isSyncing = state.isSyncing,
                        hasPending = hasPending,
                        label = syncLabel,
                        onClick = onSyncNow
                    )
                }
            }
        }

        // Signature Pastel Segmented Donut Ring Gauge
        item {
            BudgetDonutRingGauge(
                centerAmountPaisa = state.summary.availableBalancePaisa,
                centerLabel = strings.availableBalance,
                categories = state.summary.categoryBreakdown,
                onClick = onOpenReports
            )
        }

        // Grouped Card 1: Category Budgets & Top Spending (Screen 1 Signature Card)
        item {
            val spendingRows = when {
                state.budgetHealth.isNotEmpty() -> state.budgetHealth.take(3).mapIndexed { idx, health ->
                    CategoryProgressRowItem(
                        label = health.budget.category,
                        amountPaisa = health.spentPaisa,
                        leftPaisa = (health.budget.limitPaisa - health.spentPaisa).coerceAtLeast(0L),
                        progress = health.usageFraction,
                        barColor = ChartPalette[idx % ChartPalette.size]
                    )
                }
                state.summary.categoryBreakdown.isNotEmpty() -> state.summary.categoryBreakdown.take(3).mapIndexed { idx, cat ->
                    CategoryProgressRowItem(
                        label = cat.category,
                        amountPaisa = cat.amountPaisa,
                        leftPaisa = null,
                        progress = cat.percentage.coerceIn(0.08f, 1f),
                        barColor = ChartPalette[idx % ChartPalette.size]
                    )
                }
                else -> listOf(
                    CategoryProgressRowItem(
                        label = strings.noTransactionsTitle,
                        amountPaisa = 0L,
                        leftPaisa = if (expectedMonthlyBudget > 0L) expectedMonthlyBudget else null,
                        progress = 0f,
                        barColor = PastelLavender
                    )
                )
            }

            CategoryGroupBudgetCard(
                title = strings.categoryBreakdown,
                totalPaisa = state.summary.monthlyExpensesPaisa,
                icon = Icons.Filled.AccountBalanceWallet,
                iconBgColor = PastelLavender,
                rows = spendingRows,
                onClick = onOpenBudgets,
                modifier = Modifier.testTag("home_budgets_button")
            )
        }

        // Grouped Card 2: Salary, Savings & Udhar Summary (Screen 1 Second Signature Card)
        item {
            val targetSav = state.profile?.monthlySavingsTargetPaisa ?: 0L
            val salaryBase = currentSalaryRecord?.baseSalaryPaisa ?: state.profile?.monthlySalaryPaisa ?: 0L
            val salaryProgress = if (salaryBase > 0L) {
                (state.summary.monthlyIncomePaisa.toFloat() / salaryBase.toFloat()).coerceIn(0f, 1f)
            } else if (state.summary.monthlyIncomePaisa > 0L) 1f else 0f

            val savProgress = if (targetSav > 0L) {
                (state.summary.monthlySavingsAllocatedPaisa.toFloat() / targetSav.toFloat()).coerceIn(0f, 1f)
            } else if (state.summary.totalAllocatedSavingsPaisa > 0L) 0.5f else 0f

            val wealthRows = buildList {
                add(
                    CategoryProgressRowItem(
                        label = strings.monthlyIncome,
                        amountPaisa = state.summary.monthlyIncomePaisa,
                        leftPaisa = if (salaryBase > state.summary.monthlyIncomePaisa) salaryBase - state.summary.monthlyIncomePaisa else null,
                        progress = salaryProgress,
                        barColor = PastelMint
                    )
                )
                add(
                    CategoryProgressRowItem(
                        label = strings.actualSavings,
                        amountPaisa = state.summary.totalAllocatedSavingsPaisa,
                        leftPaisa = if (targetSav > state.summary.monthlySavingsAllocatedPaisa) targetSav - state.summary.monthlySavingsAllocatedPaisa else null,
                        progress = savProgress,
                        barColor = PastelCream
                    )
                )
                if (state.summary.outstandingBorrowedDebtPaisa > 0L || state.summary.moneyOwedToMePaisa > 0L) {
                    add(
                        CategoryProgressRowItem(
                            label = if (state.summary.outstandingBorrowedDebtPaisa > 0L) "Udhar Borrowed" else "Udhar Lent",
                            amountPaisa = if (state.summary.outstandingBorrowedDebtPaisa > 0L) state.summary.outstandingBorrowedDebtPaisa else state.summary.moneyOwedToMePaisa,
                            leftPaisa = null,
                            progress = 0.65f,
                            barColor = PastelBlush
                        )
                    )
                }
            }

            CategoryGroupBudgetCard(
                title = "${strings.salaryManagement} & ${strings.navSavings}",
                totalPaisa = state.summary.monthlyIncomePaisa,
                icon = Icons.Filled.Payments,
                iconBgColor = PastelMint,
                rows = wealthRows,
                onClick = onOpenSalary,
                modifier = Modifier.testTag("home_salary_button")
            )
        }

        // Quick Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.quickActions,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = onOpenReports) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.navReports)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionChip(
                        label = strings.addExpense,
                        icon = Icons.Filled.RemoveCircle,
                        tileBg = PastelBlush,
                        onClick = onQuickAddExpense,
                        modifier = Modifier.weight(1f).testTag("quick_add_expense")
                    )
                    QuickActionChip(
                        label = strings.addIncome,
                        icon = Icons.Filled.AddCircle,
                        tileBg = PastelMint,
                        onClick = onQuickAddIncome,
                        modifier = Modifier.weight(1f).testTag("quick_add_income")
                    )
                    QuickActionChip(
                        label = strings.addSavings,
                        icon = Icons.Filled.Savings,
                        tileBg = PastelCream,
                        onClick = onOpenSavings,
                        modifier = Modifier.weight(1f).testTag("quick_add_savings")
                    )
                    QuickActionChip(
                        label = strings.addDebt,
                        icon = Icons.Filled.Handshake,
                        tileBg = PastelLavender,
                        onClick = onOpenDebts,
                        modifier = Modifier.weight(1f).testTag("quick_add_debt")
                    )
                }
            }
        }

        // Personalized Daily Savings Tip + AI Coach CTA
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, PastelMint.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PastelIconTile(
                                icon = Icons.Filled.AutoAwesome,
                                containerColor = PastelMint,
                                contentDescription = null,
                                size = 36.dp,
                                cornerRadius = 11.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.dailySavingsTip,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onRefreshAiTip,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_daily_tip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh AI tip",
                                tint = PastelMint
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedContent(
                        targetState = state.dailyTip.message,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "daily_tip_message"
                    ) { tipText ->
                        Text(
                            text = tipText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenCoach,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("open_ai_coach_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.askAiCoach, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Daily Expense Chart Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(strings.monthlyExpenseChart, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    DailyExpenseBarChart(dailyExpensesMap = state.summary.dailyExpensesMap)
                }
            }
        }

        // Category Spending Donut Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(strings.categoryBreakdown, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    CategoryDonutChart(categories = state.summary.categoryBreakdown)
                }
            }
        }

        // Recent Transactions Grouped Card (Screen 2 List Style)
        item {
            if (monthTransactions.isEmpty()) {
                EmptyStateCard(
                    title = strings.noTransactionsTitle,
                    subtitle = strings.noTransactionsSubtitle
                )
            } else {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.recentTransactions,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = onOpenAllTransactions) {
                                Text(strings.seeAll, color = PastelMint)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val recent = monthTransactions.take(5)
                        recent.forEachIndexed { idx, tx ->
                            TransactionListItemContent(
                                tx = tx,
                                onClick = onOpenAllTransactions
                            )
                            if (idx < recent.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tileBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PastelIconTile(
                icon = icon,
                containerColor = tileBg,
                contentDescription = label,
                size = 36.dp,
                cornerRadius = 11.dp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionListItemContent(
    tx: com.example.savewise.domain.model.FinanceTransaction,
    onClick: () -> Unit
) {
    val isInflow = tx.type in setOf(
        TransactionType.INCOME,
        TransactionType.SALARY,
        TransactionType.REFUND,
        TransactionType.SAVINGS_WITHDRAWAL,
        TransactionType.DEBT_BORROWED_IN,
        TransactionType.DEBT_REPAYMENT_IN
    )
    val amountColor = if (isInflow) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
    val sign = if (isInflow) "+" else "-"
    val tileColor = pastelColorForCategory(tx.category)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PastelIconTile(
            icon = categoryIcon(tx.category),
            containerColor = tileColor,
            contentDescription = tx.category,
            size = 44.dp,
            cornerRadius = 14.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.description.ifBlank { tx.category },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${DateUtils.formatDateTime(tx.occurredAtMillis)} • ${tx.paymentMethod}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "$sign${MoneyFormatter.formatPkr(tx.amountPaisa, false)}",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = amountColor
        )
    }
}

@Composable
fun TransactionRowCard(
    tx: com.example.savewise.domain.model.FinanceTransaction,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            TransactionListItemContent(tx = tx, onClick = onClick)
        }
    }
}
