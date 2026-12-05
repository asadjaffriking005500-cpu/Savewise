package com.example.savewise.ui.salary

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.savewise.domain.model.CategoryType
import com.example.savewise.domain.model.DefaultCategories
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.PaymentMethod
import com.example.savewise.domain.model.TransactionType
import com.example.savewise.ui.components.EmptyStateCard
import com.example.savewise.ui.components.MonthSelectorBar
import com.example.savewise.ui.components.PkrAmountTextField
import com.example.savewise.ui.components.RoundedSquareIconButton
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryScreen(
    state: SaveWiseUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onUpdateMonthSalaryConfig: (monthKey: String, baseSalaryPaisa: Long, paymentDay: Int, notes: String?) -> Unit,
    onRecordSalaryPayment: (monthKey: String, amountPaisa: Long, paymentDay: Int, method: String, notes: String?) -> Unit,
    onAddExtraIncome: (category: String, amountPaisa: Long, description: String, method: String) -> Unit,
    onEditIncomeTx: (
        tx: FinanceTransaction,
        amountPaisa: Long,
        category: String,
        description: String,
        paymentMethod: String,
        occurredAtMillis: Long,
        notes: String?
    ) -> Unit,
    onDeleteIncomeTx: (txId: String) -> Unit,
    onConfirmDuplicateSalary: () -> Unit,
    onDismissDuplicateSalary: () -> Unit
) {
    val currentRecord = state.salaryRecords.firstOrNull { it.monthKey == state.selectedMonthKey }
    val initialSalary = currentRecord?.baseSalaryPaisa?.takeIf { it > 0L } ?: state.profile?.monthlySalaryPaisa ?: 0L
    val initialDay = currentRecord?.paymentDay ?: state.profile?.salaryDay ?: 1

    var salaryInput by remember(state.selectedMonthKey, initialSalary) {
        mutableStateOf(MoneyFormatter.paisaToInputString(initialSalary))
    }
    var salaryError by remember(state.selectedMonthKey) { mutableStateOf<String?>(null) }
    var paymentDay by remember(state.selectedMonthKey, initialDay) {
        mutableIntStateOf(initialDay)
    }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.BANK_TRANSFER.displayName) }

    var extraCategory by remember { mutableStateOf("Bonus") }
    var extraAmountInput by remember { mutableStateOf("") }
    var extraError by remember { mutableStateOf<String?>(null) }
    var extraDescription by remember { mutableStateOf("") }
    var showSelectedMonthOnly by remember { mutableStateOf(true) }
    var editingIncomeTx by remember { mutableStateOf<FinanceTransaction?>(null) }

    val customIncomeCategories = remember(state.customCategories) {
        state.customCategories.filter { it.type == CategoryType.INCOME }.map { it.name }
    }
    val extraIncomeCategories = remember(customIncomeCategories) {
        (listOf("Bonus", "Freelance", "Business", "Other Income") + customIncomeCategories).distinct()
    }

    val incomeHistory = remember(state.transactions, state.selectedMonthKey, showSelectedMonthOnly) {
        state.transactions.filter { tx ->
            (tx.type == TransactionType.SALARY || tx.type == TransactionType.INCOME) &&
                (!showSelectedMonthOnly || tx.monthKey == state.selectedMonthKey)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Salary & Income", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Box(modifier = Modifier.padding(start = 12.dp, end = 6.dp)) {
                        RoundedSquareIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MonthSelectorBar(
                    monthKey = state.selectedMonthKey,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth
                )
            }

            // Monthly Income Summary Breakdown
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IncomeMetricPill(
                        label = "Planned Salary",
                        amountPaisa = currentRecord?.baseSalaryPaisa ?: initialSalary,
                        modifier = Modifier.weight(1f)
                    )
                    IncomeMetricPill(
                        label = "Salary Rec'd",
                        amountPaisa = state.summary.salaryIncomePaisa,
                        highlight = state.summary.salaryIncomePaisa > 0L,
                        modifier = Modifier.weight(1f)
                    )
                    IncomeMetricPill(
                        label = "Bonus/Extra",
                        amountPaisa = state.summary.bonusAndOtherIncomePaisa,
                        highlight = state.summary.bonusAndOtherIncomePaisa > 0L,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Monthly Salary Config & Payment Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Salary for ${DateUtils.monthDisplayName(state.selectedMonthKey)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (currentRecord?.salaryReceived == true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Received", color = EmeraldPrimary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        PkrAmountTextField(
                            value = salaryInput,
                            onValueChange = { salaryInput = it; salaryError = null },
                            label = "Monthly Salary Amount (PKR)",
                            isError = salaryError != null,
                            supportingText = salaryError
                        )

                        Text("Salary Date: Day $paymentDay", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = paymentDay.toFloat(),
                            onValueChange = { paymentDay = it.roundToInt().coerceIn(1, 31) },
                            valueRange = 1f..31f,
                            steps = 29
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Bank Transfer", "Cash", "JazzCash", "Easypaisa").forEach { m ->
                                FilterChip(
                                    selected = paymentMethod == m,
                                    onClick = { paymentMethod = m },
                                    label = { Text(m) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val paisa = if (salaryInput.isBlank()) 0L else MoneyFormatter.parseRupeesToPaisa(salaryInput)
                                    if (paisa == null) {
                                        salaryError = "Enter a valid PKR salary amount"
                                    } else {
                                        salaryError = null
                                        onUpdateMonthSalaryConfig(state.selectedMonthKey, paisa, paymentDay, null)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("save_salary_config_button")
                            ) {
                                Text("Save Salary Plan")
                            }
                            Button(
                                onClick = {
                                    val paisa = MoneyFormatter.parseRupeesToPaisa(salaryInput)
                                    if (paisa == null || paisa <= 0L) {
                                        salaryError = "Enter a positive salary amount to record"
                                    } else {
                                        salaryError = null
                                        onRecordSalaryPayment(state.selectedMonthKey, paisa, paymentDay, paymentMethod, null)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("record_salary_payment_button")
                            ) {
                                Text("Record Payment")
                            }
                        }
                    }
                }
            }

            // Bonus / Freelance / Other Income
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Add Bonus, Freelance or Other Income", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            extraIncomeCategories.forEach { cat ->
                                FilterChip(
                                    selected = extraCategory == cat,
                                    onClick = { extraCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        PkrAmountTextField(
                            value = extraAmountInput,
                            onValueChange = { extraAmountInput = it; extraError = null },
                            label = "Amount (PKR)",
                            isError = extraError != null,
                            supportingText = extraError
                        )
                        OutlinedTextField(
                            value = extraDescription,
                            onValueChange = { extraDescription = it },
                            label = { Text("Description (e.g., Upwork client, Eid bonus)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val paisa = MoneyFormatter.parseRupeesToPaisa(extraAmountInput)
                                if (paisa == null || paisa <= 0L) {
                                    extraError = "Enter a positive PKR amount"
                                } else {
                                    extraError = null
                                    onAddExtraIncome(extraCategory, paisa, extraDescription.ifBlank { extraCategory }, paymentMethod)
                                    extraAmountInput = ""
                                    extraDescription = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("add_extra_income_button")
                        ) {
                            Text("Add $extraCategory")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Income History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = showSelectedMonthOnly,
                            onClick = { showSelectedMonthOnly = true },
                            label = { Text(DateUtils.shortMonthName(state.selectedMonthKey)) }
                        )
                        FilterChip(
                            selected = !showSelectedMonthOnly,
                            onClick = { showSelectedMonthOnly = false },
                            label = { Text("All") }
                        )
                    }
                }
            }

            if (incomeHistory.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No income recorded yet",
                        subtitle = "Record your monthly salary or add freelance/bonus income above."
                    )
                }
            } else {
                items(incomeHistory, key = { it.id }) { tx ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.clickable { editingIncomeTx = tx }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description.ifBlank { tx.category }, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${tx.category} • ${DateUtils.formatDate(tx.occurredAtMillis)} • ${tx.paymentMethod}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+${MoneyFormatter.formatPkr(tx.amountPaisa, false)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary
                            )
                            IconButton(onClick = { editingIncomeTx = tx }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit income entry")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editingIncomeTx?.let { targetTx ->
        EditIncomeDialog(
            tx = targetTx,
            incomeCategories = (DefaultCategories.incomeCategories + customIncomeCategories).distinct(),
            onDismiss = { editingIncomeTx = null },
            onSave = { amountPaisa, category, description, method, occurredAtMillis, notes ->
                onEditIncomeTx(targetTx, amountPaisa, category, description, method, occurredAtMillis, notes)
                editingIncomeTx = null
            },
            onDelete = {
                onDeleteIncomeTx(targetTx.id)
                editingIncomeTx = null
            }
        )
    }

    state.pendingDuplicateSalaryPayload?.let { dup ->
        AlertDialog(
            onDismissRequest = onDismissDuplicateSalary,
            title = { Text("Salary Already Recorded") },
            text = {
                Text(
                    "Salary for ${DateUtils.monthDisplayName(dup.monthKey)} was already recorded. " +
                        "Do you want to allow an additional salary entry of ${MoneyFormatter.formatPkr(dup.amountPaisa, false)}?"
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDuplicateSalary) {
                    Text("Allow Entry")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDuplicateSalary) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun IncomeMetricPill(
    label: String,
    amountPaisa: Long,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = MoneyFormatter.formatCompactPkr(amountPaisa),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                color = if (highlight) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditIncomeDialog(
    tx: FinanceTransaction,
    incomeCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        amountPaisa: Long,
        category: String,
        description: String,
        paymentMethod: String,
        occurredAtMillis: Long,
        notes: String?
    ) -> Unit,
    onDelete: () -> Unit
) {
    val isSalaryTx = tx.type == TransactionType.SALARY
    var amountInput by remember(tx.id) { mutableStateOf(MoneyFormatter.paisaToInputString(tx.amountPaisa)) }
    var category by remember(tx.id) { mutableStateOf(tx.category) }
    var description by remember(tx.id) { mutableStateOf(tx.description) }
    var method by remember(tx.id) { mutableStateOf(tx.paymentMethod) }
    var notes by remember(tx.id) { mutableStateOf(tx.notes.orEmpty()) }
    var occurredAtMillis by remember(tx.id) { mutableLongStateOf(tx.occurredAtMillis) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isSalaryTx) "Edit Salary Entry" else "Edit Income Entry")
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete income entry", tint = ExpenseCoral)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PkrAmountTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it; errorMsg = null },
                    label = "Amount (PKR)",
                    isError = errorMsg != null,
                    supportingText = errorMsg
                )
                if (!isSalaryTx) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        incomeCategories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm.displayName,
                            onClick = { method = pm.displayName },
                            label = { Text(pm.displayName) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Date: ${DateUtils.formatDate(occurredAtMillis)}", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { showDatePicker = true }) { Text("Change") }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val paisa = MoneyFormatter.parseRupeesToPaisa(amountInput)
                if (paisa == null || paisa <= 0L) {
                    errorMsg = "Enter a valid positive amount"
                } else {
                    onSave(
                        paisa,
                        if (isSalaryTx) "Salary" else category,
                        description.ifBlank { category },
                        method,
                        occurredAtMillis,
                        notes.ifBlank { null }
                    )
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = occurredAtMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { occurredAtMillis = it }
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
}

