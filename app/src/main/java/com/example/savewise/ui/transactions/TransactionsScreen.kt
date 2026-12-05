package com.example.savewise.ui.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.savewise.domain.model.CategoryType
import com.example.savewise.domain.model.DefaultCategories
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.PaymentMethod
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.ui.components.EmptyStateCard
import com.example.savewise.ui.components.PastelGradientHeroCard
import com.example.savewise.ui.components.PkrAmountTextField
import com.example.savewise.ui.components.RoundedSquareIconButton
import com.example.savewise.ui.components.VerticalMonthPill
import com.example.savewise.ui.dashboard.TransactionListItemContent
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PastelInk
import com.example.ui.theme.PastelMint
import java.util.Calendar

enum class DateFilterOption { TODAY, WEEK, MONTH, ALL }
enum class TypeTabFilter { ALL, EXPENSES, INCOME, SAVINGS }

@Composable
fun TransactionsScreen(
    state: SaveWiseUiState,
    openEditorTriggerType: TransactionType?,
    onConsumeEditorTrigger: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenReports: () -> Unit,
    onSaveTransaction: (
        id: String?,
        type: TransactionType,
        amountPaisa: Long,
        category: String,
        description: String,
        paymentMethod: String,
        occurredAtMillis: Long,
        notes: String?
    ) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onAddCustomCategory: (String, CategoryType) -> Unit
) {
    val language = state.profile?.language ?: state.preferences.language
    val strings = StringsProvider.get(language)

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var typeTab by remember { mutableStateOf(TypeTabFilter.ALL) }
    var dateFilter by remember { mutableStateOf(DateFilterOption.MONTH) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var presetType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedTxForActions by remember { mutableStateOf<FinanceTransaction?>(null) }

    LaunchedEffect(openEditorTriggerType) {
        if (openEditorTriggerType != null) {
            presetType = openEditorTriggerType
            editingTx = null
            showEditorSheet = true
            onConsumeEditorTrigger()
        }
    }

    val now = System.currentTimeMillis()
    val startToday = DateUtils.startOfTodayMillis(now)
    val endToday = DateUtils.endOfTodayMillis(now)
    val startWeek = DateUtils.startOfWeekMillis(now)
    val endWeek = DateUtils.endOfWeekMillis(now)

    val dailyTotalPaisa = remember(state.transactions, startToday, endToday) {
        val exp = state.transactions
            .filter { it.type == TransactionType.EXPENSE && it.occurredAtMillis in startToday until endToday }
            .sumOf { it.amountPaisa }
        val ref = state.transactions
            .filter { it.type == TransactionType.REFUND && it.occurredAtMillis in startToday until endToday }
            .sumOf { it.amountPaisa }
        (exp - ref).coerceAtLeast(0L)
    }
    val weeklyTotalPaisa = remember(state.transactions, startWeek, endWeek) {
        val exp = state.transactions
            .filter { it.type == TransactionType.EXPENSE && it.occurredAtMillis in startWeek until endWeek }
            .sumOf { it.amountPaisa }
        val ref = state.transactions
            .filter { it.type == TransactionType.REFUND && it.occurredAtMillis in startWeek until endWeek }
            .sumOf { it.amountPaisa }
        (exp - ref).coerceAtLeast(0L)
    }
    val monthlyTotalPaisa = state.summary.monthlyExpensesPaisa

    val filteredTransactions = remember(
        state.transactions,
        searchQuery,
        typeTab,
        dateFilter,
        selectedCategoryFilter,
        state.selectedMonthKey,
        startToday,
        endToday,
        startWeek,
        endWeek
    ) {
        state.transactions.filter { tx ->
            val matchesTab = when (typeTab) {
                TypeTabFilter.ALL -> true
                TypeTabFilter.EXPENSES -> tx.type in setOf(TransactionType.EXPENSE, TransactionType.REFUND)
                TypeTabFilter.INCOME -> tx.type in setOf(TransactionType.INCOME, TransactionType.SALARY)
                TypeTabFilter.SAVINGS -> tx.type in setOf(TransactionType.SAVINGS_ALLOCATION, TransactionType.SAVINGS_WITHDRAWAL)
            }
            val matchesDate = when (dateFilter) {
                DateFilterOption.TODAY -> tx.occurredAtMillis in startToday until endToday
                DateFilterOption.WEEK -> tx.occurredAtMillis in startWeek until endWeek
                DateFilterOption.MONTH -> tx.monthKey == state.selectedMonthKey
                DateFilterOption.ALL -> true
            }
            val matchesCategory = selectedCategoryFilter == null || tx.category.equals(selectedCategoryFilter, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                tx.description.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.paymentMethod.lowercase().contains(q) ||
                tx.notes.orEmpty().lowercase().contains(q)
            matchesTab && matchesDate && matchesCategory && matchesSearch
        }
    }

    val allFilterCategories = remember(state.customCategories) {
        DefaultCategories.expenseCategories +
            DefaultCategories.incomeCategories +
            state.customCategories.map { it.name }
    }

    val heroAmountPaisa = when (typeTab) {
        TypeTabFilter.INCOME -> state.summary.monthlyIncomePaisa
        TypeTabFilter.SAVINGS -> state.summary.monthlySavingsAllocatedPaisa
        else -> monthlyTotalPaisa
    }
    val heroSubtitle = when (typeTab) {
        TypeTabFilter.INCOME -> "${strings.monthlyIncome} • ${DateUtils.monthDisplayName(state.selectedMonthKey)}"
        TypeTabFilter.SAVINGS -> "${strings.actualSavings} • ${DateUtils.monthDisplayName(state.selectedMonthKey)}"
        else -> "Your monthly expenses • ${DateUtils.monthDisplayName(state.selectedMonthKey)}"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen 2 Top Bar: Search/Back button + Title + Reports & Add square icon buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundedSquareIconButton(
                    icon = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = "Search transactions",
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) searchQuery = ""
                    }
                )
                Text(
                    text = strings.navTransactions,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundedSquareIconButton(
                        icon = Icons.Filled.BarChart,
                        contentDescription = strings.navReports,
                        onClick = onOpenReports
                    )
                    Surface(
                        onClick = {
                            editingTx = null
                            presetType = TransactionType.EXPENSE
                            showEditorSheet = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = PastelMint,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("fab_add_transaction")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = strings.addExpense,
                                tint = PastelInk,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Collapsible Search Bar
        item {
            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_transactions_input")
                )
            }
        }

        // Screen 2 Hero Row: Pastel Mint-Cream-Blush Hero Card + Vertical Month Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PastelGradientHeroCard(
                    amountPaisa = heroAmountPaisa,
                    subtitle = heroSubtitle,
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    badgeText = if (state.summary.budgetUsedPercent > 0) "${state.summary.budgetUsedPercent}%" else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenBudgets)
                )
                VerticalMonthPill(
                    monthKey = state.selectedMonthKey,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth
                )
            }
        }

        // Daily / Weekly / Monthly Quick Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TotalsPill(strings.today, dailyTotalPaisa, Modifier.weight(1f))
                TotalsPill(strings.thisWeek, weeklyTotalPaisa, Modifier.weight(1f))
                TotalsPill(strings.thisMonth, monthlyTotalPaisa, Modifier.weight(1f))
            }
        }

        // Screen 2 Signature Pill Tabs Row (PastelMint active tab + dark inactive tabs)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PastelTabChip(
                    label = "All",
                    selected = typeTab == TypeTabFilter.ALL,
                    onClick = { typeTab = TypeTabFilter.ALL }
                )
                PastelTabChip(
                    label = "Expenses",
                    selected = typeTab == TypeTabFilter.EXPENSES,
                    onClick = { typeTab = TypeTabFilter.EXPENSES }
                )
                PastelTabChip(
                    label = "Income",
                    selected = typeTab == TypeTabFilter.INCOME,
                    onClick = { typeTab = TypeTabFilter.INCOME }
                )
                PastelTabChip(
                    label = "Savings",
                    selected = typeTab == TypeTabFilter.SAVINGS,
                    onClick = { typeTab = TypeTabFilter.SAVINGS }
                )
            }
        }

        // Date Range & Category Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = dateFilter == DateFilterOption.TODAY,
                        onClick = { dateFilter = DateFilterOption.TODAY },
                        label = { Text(strings.today) }
                    )
                    FilterChip(
                        selected = dateFilter == DateFilterOption.WEEK,
                        onClick = { dateFilter = DateFilterOption.WEEK },
                        label = { Text(strings.thisWeek) }
                    )
                    FilterChip(
                        selected = dateFilter == DateFilterOption.MONTH,
                        onClick = { dateFilter = DateFilterOption.MONTH },
                        label = { Text(strings.thisMonth) }
                    )
                    FilterChip(
                        selected = dateFilter == DateFilterOption.ALL,
                        onClick = { dateFilter = DateFilterOption.ALL },
                        label = { Text(strings.allTime) }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryFilter == null,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text("All Categories") }
                    )
                    allFilterCategories.distinct().forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = {
                                selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                            },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        // Screen 2 Grouped Transactions Card
        item {
            if (filteredTransactions.isEmpty()) {
                EmptyStateCard(
                    title = strings.noTransactionsTitle,
                    subtitle = strings.noTransactionsSubtitle
                )
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                                text = "${DateUtils.shortMonthName(state.selectedMonthKey)} (${filteredTransactions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Left ${MoneyFormatter.formatCompactPkr(state.summary.availableBalancePaisa)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        filteredTransactions.forEachIndexed { idx, tx ->
                            TransactionListItemContent(
                                tx = tx,
                                onClick = { selectedTxForActions = tx }
                            )
                            if (idx < filteredTransactions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    selectedTxForActions?.let { tx ->
        AlertDialog(
            onDismissRequest = { selectedTxForActions = null },
            title = { Text(tx.description.ifBlank { tx.category }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${tx.type.name.replace('_', ' ')} • ${tx.category} • ${MoneyFormatter.formatPkr(tx.amountPaisa)}")
                    Text("${DateUtils.formatDateTime(tx.occurredAtMillis)} • ${tx.paymentMethod}")
                    if (!tx.notes.isNullOrBlank()) {
                        Text("Notes: ${tx.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    editingTx = tx
                    presetType = tx.type
                    selectedTxForActions = null
                    showEditorSheet = true
                }) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDeleteTransaction(tx.id)
                    selectedTxForActions = null
                }) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = ExpenseCoral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = ExpenseCoral)
                }
            }
        )
    }

    if (showEditorSheet) {
        TransactionEditorSheet(
            initialTx = editingTx,
            initialType = presetType,
            customCategories = state.customCategories.map { it.name to it.type },
            onDismiss = { showEditorSheet = false },
            onSave = { type, amountPaisa, category, desc, method, occurredAt, notes ->
                onSaveTransaction(editingTx?.id, type, amountPaisa, category, desc, method, occurredAt, notes)
                showEditorSheet = false
            },
            onAddCustomCategory = onAddCustomCategory
        )
    }
}

@Composable
private fun PastelTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PastelMint else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PastelInk else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun TotalsPill(label: String, amountPaisa: Long, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(3.dp))
            Text(
                text = MoneyFormatter.formatCompactPkr(amountPaisa),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    initialTx: FinanceTransaction?,
    initialType: TransactionType,
    customCategories: List<Pair<String, CategoryType>>,
    onDismiss: () -> Unit,
    onSave: (TransactionType, Long, String, String, String, Long, String?) -> Unit,
    onAddCustomCategory: (String, CategoryType) -> Unit
) {
    val isSpecialSystemTx = initialTx != null && initialTx.type in setOf(
        TransactionType.SALARY,
        TransactionType.SAVINGS_ALLOCATION,
        TransactionType.SAVINGS_WITHDRAWAL,
        TransactionType.DEBT_BORROWED_IN,
        TransactionType.DEBT_LENT_OUT,
        TransactionType.DEBT_REPAYMENT_IN,
        TransactionType.DEBT_REPAYMENT_OUT
    )

    var txType by remember {
        mutableStateOf(
            when (val raw = initialTx?.type ?: initialType) {
                TransactionType.INCOME -> TransactionType.INCOME
                TransactionType.REFUND -> TransactionType.REFUND
                TransactionType.EXPENSE -> TransactionType.EXPENSE
                else -> if (initialTx != null) raw else TransactionType.EXPENSE
            }
        )
    }
    var amountText by remember { mutableStateOf(initialTx?.let { MoneyFormatter.paisaToInputString(it.amountPaisa) } ?: "") }
    var category by remember {
        mutableStateOf(
            initialTx?.category ?: if (txType == TransactionType.INCOME) "Bonus" else "Food"
        )
    }
    var description by remember { mutableStateOf(initialTx?.description ?: "") }
    var paymentMethod by remember { mutableStateOf(initialTx?.paymentMethod ?: PaymentMethod.CASH.displayName) }
    var notes by remember { mutableStateOf(initialTx?.notes ?: "") }
    var occurredAtMillis by remember { mutableLongStateOf(initialTx?.occurredAtMillis ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCustomCatDialog by remember { mutableStateOf(false) }
    var customCatName by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(txType, customCategories, initialTx) {
        when (txType) {
            TransactionType.INCOME, TransactionType.SALARY ->
                DefaultCategories.incomeCategories + customCategories.filter { it.second == CategoryType.INCOME }.map { it.first }
            TransactionType.EXPENSE, TransactionType.REFUND ->
                DefaultCategories.expenseCategories + customCategories.filter { it.second == CategoryType.EXPENSE }.map { it.first }
            else -> listOfNotNull(initialTx?.category).distinct()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialTx == null) "Add Transaction" else "Edit Transaction",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (isSpecialSystemTx) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Type: ${txType.name.replace('_', ' ')}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = txType == TransactionType.EXPENSE,
                        onClick = {
                            txType = TransactionType.EXPENSE
                            if (category in DefaultCategories.incomeCategories) category = "Food"
                        },
                        label = { Text("Expense") }
                    )
                    FilterChip(
                        selected = txType == TransactionType.INCOME,
                        onClick = {
                            txType = TransactionType.INCOME
                            if (category in DefaultCategories.expenseCategories) category = "Bonus"
                        },
                        label = { Text("Income") }
                    )
                    FilterChip(
                        selected = txType == TransactionType.REFUND,
                        onClick = { txType = TransactionType.REFUND },
                        label = { Text("Refund") }
                    )
                }
            }

            PkrAmountTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = "Amount (PKR)",
                isError = errorMsg != null,
                supportingText = errorMsg,
                modifier = Modifier.testTag("tx_amount_input")
            )

            if (!isSpecialSystemTx) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { showCustomCatDialog = true }) {
                        Text("+ Custom")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableCategories.distinct().forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            Text("Payment Method", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method.displayName,
                        onClick = { paymentMethod = method.displayName },
                        label = { Text(method.displayName) }
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (e.g., Lunch, K-Electric Bill)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_description_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateUtils.formatDateTime(occurredAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text("Date")
                    }
                    OutlinedButton(onClick = { showTimePicker = true }) {
                        Text("Time")
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val paisa = MoneyFormatter.parseRupeesToPaisa(amountText)
                    if (paisa == null || paisa <= 0L) {
                        errorMsg = "Enter a valid positive PKR amount"
                    } else {
                        onSave(txType, paisa, category, description, paymentMethod, occurredAtMillis, notes)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("tx_save_button")
            ) {
                Text("Save Transaction", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = occurredAtMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { pickedDate ->
                        val oldCal = Calendar.getInstance().apply { timeInMillis = occurredAtMillis }
                        val newCal = Calendar.getInstance().apply {
                            timeInMillis = pickedDate
                            set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                            set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        occurredAtMillis = newCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(occurredAtMillis) {
            Calendar.getInstance().apply { timeInMillis = occurredAtMillis }
        }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val updated = Calendar.getInstance().apply {
                        timeInMillis = occurredAtMillis
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                    }
                    occurredAtMillis = updated.timeInMillis
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomCatDialog) {
        AlertDialog(
            onDismissRequest = { showCustomCatDialog = false },
            title = { Text("Add Custom Category") },
            text = {
                OutlinedTextField(
                    value = customCatName,
                    onValueChange = { customCatName = it },
                    label = { Text("Category Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = customCatName.trim()
                    if (trimmed.isNotEmpty()) {
                        val cType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                        onAddCustomCategory(trimmed, cType)
                        category = trimmed
                        customCatName = ""
                        showCustomCatDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCatDialog = false }) { Text("Cancel") }
            }
        )
    }
}
