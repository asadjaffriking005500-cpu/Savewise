package com.example.savewise.ui.debts

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.savewise.domain.model.DebtDirection
import com.example.savewise.domain.model.DebtPayment
import com.example.savewise.domain.model.DebtRecord
import com.example.savewise.domain.model.DebtStatus
import com.example.savewise.ui.components.AnimatedLinearProgress
import com.example.savewise.ui.components.EmptyStateCard
import com.example.savewise.ui.components.MetricMiniCard
import com.example.savewise.ui.components.PkrAmountTextField
import com.example.savewise.ui.components.RoundedSquareIconButton
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PastelBlush
import com.example.ui.theme.PastelInk
import com.example.ui.theme.PastelMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    state: SaveWiseUiState,
    onBack: () -> Unit,
    onSaveDebt: (
        id: String?,
        direction: DebtDirection,
        personName: String,
        totalPaisa: Long,
        dueDateMillis: Long,
        description: String?,
        reflectInCashFlow: Boolean
    ) -> Unit,
    onRecordPayment: (debtId: String, amountPaisa: Long, note: String?) -> Unit,
    onDeleteDebt: (debtId: String) -> Unit
) {
    val language = state.profile?.language ?: state.preferences.language
    val strings = StringsProvider.get(language)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = BORROWED, 1 = LENT
    val activeDirection = if (selectedTab == 0) DebtDirection.BORROWED else DebtDirection.LENT

    var showEditor by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtRecord?>(null) }
    var paymentTargetDebt by remember { mutableStateOf<DebtRecord?>(null) }
    var historyTargetDebt by remember { mutableStateOf<DebtRecord?>(null) }

    val filteredDebts = state.debts.filter { it.direction == activeDirection }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.udharManager, fontWeight = FontWeight.Bold) },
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingDebt = null
                    showEditor = true
                },
                shape = CircleShape,
                containerColor = PastelMint,
                contentColor = PastelInk,
                modifier = Modifier.testTag("fab_add_debt")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addDebt)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    title = strings.borrowedSection,
                    amountPaisa = state.summary.outstandingBorrowedDebtPaisa,
                    accentColor = PastelBlush,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    title = strings.lentSection,
                    amountPaisa = state.summary.moneyOwedToMePaisa,
                    accentColor = PastelMint,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    0 to strings.borrowedSection,
                    1 to strings.lentSection
                ).forEach { (idx, label) ->
                    val selected = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) PastelMint else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) PastelInk else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredDebts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (activeDirection == DebtDirection.BORROWED) "No borrowed Udhar" else "No lent Udhar",
                            subtitle = "Tap + to track money borrowed or lent with partial repayments and due reminders.",
                            icon = Icons.Filled.Handshake
                        )
                    }
                } else {
                    items(filteredDebts, key = { it.id }) { debt ->
                        val payments = state.debtPayments.filter { it.debtId == debt.id }
                        DebtCard(
                            debt = debt,
                            paymentsCount = payments.size,
                            onRepay = { paymentTargetDebt = debt },
                            onEdit = {
                                editingDebt = debt
                                showEditor = true
                            },
                            onHistory = { historyTargetDebt = debt },
                            onDelete = { onDeleteDebt(debt.id) }
                        )
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showEditor) {
        DebtEditorDialog(
            initialDebt = editingDebt,
            defaultDirection = activeDirection,
            onDismiss = { showEditor = false },
            onSave = { dir, person, totalPaisa, dueMillis, desc, reflect ->
                onSaveDebt(editingDebt?.id, dir, person, totalPaisa, dueMillis, desc, reflect)
                showEditor = false
            }
        )
    }

    paymentTargetDebt?.let { debt ->
        var amountInput by remember { mutableStateOf("") }
        var noteInput by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { paymentTargetDebt = null },
            title = { Text("Record Repayment (${debt.personName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Remaining: ${MoneyFormatter.formatPkr(debt.remainingPaisa, false)}")
                    OutlinedButton(
                        onClick = {
                            amountInput = MoneyFormatter.paisaToInputString(debt.remainingPaisa)
                            err = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pay Full Remaining (${MoneyFormatter.formatPkr(debt.remainingPaisa, false)})")
                    }
                    PkrAmountTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it; err = null },
                        label = "Repayment Amount (PKR)",
                        isError = err != null,
                        supportingText = err
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val paisa = MoneyFormatter.parseRupeesToPaisa(amountInput)
                    if (paisa == null || paisa <= 0L || paisa > debt.remainingPaisa) {
                        err = "Enter amount between 1 and remaining balance"
                    } else {
                        onRecordPayment(debt.id, paisa, noteInput)
                        paymentTargetDebt = null
                    }
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { paymentTargetDebt = null }) { Text("Cancel") }
            }
        )
    }

    historyTargetDebt?.let { debt ->
        val payments: List<DebtPayment> = state.debtPayments.filter { it.debtId == debt.id }
        AlertDialog(
            onDismissRequest = { historyTargetDebt = null },
            title = { Text("Payment History — ${debt.personName}") },
            text = {
                if (payments.isEmpty()) {
                    Text("No repayments recorded yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        payments.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(DateUtils.formatDate(p.paidAtMillis), style = MaterialTheme.typography.bodySmall)
                                    if (!p.note.isNullOrBlank()) {
                                        Text(p.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    MoneyFormatter.formatPkr(p.amountPaisa, false),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyTargetDebt = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DebtCard(
    debt: DebtRecord,
    paymentsCount: Int,
    onRepay: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = if (debt.totalAmountPaisa > 0L) {
        debt.paidAmountPaisa.toFloat() / debt.totalAmountPaisa.toFloat()
    } else 0f
    val statusColor = when (debt.status) {
        DebtStatus.SETTLED -> EmeraldPrimary
        DebtStatus.PARTIAL -> GoldAccent
        DebtStatus.PENDING -> ExpenseCoral
    }
    val isOverdue = debt.status != DebtStatus.SETTLED && debt.dueDateMillis < System.currentTimeMillis()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(debt.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!debt.description.isNullOrBlank()) {
                        Text(debt.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.14f)) {
                    Text(
                        text = debt.status.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            AnimatedLinearProgress(progress = progress, color = statusColor)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Total: ${MoneyFormatter.formatPkr(debt.totalAmountPaisa, false)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                )
                Text(
                    "Remaining: ${MoneyFormatter.formatPkr(debt.remainingPaisa, false)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = statusColor
                )
            }

            Text(
                text = "Due: ${DateUtils.formatDate(debt.dueDateMillis)}" + if (isOverdue) " (Overdue)" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (isOverdue) ExpenseCoral else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (debt.status != DebtStatus.SETTLED) {
                    Button(onClick = onRepay) {
                        Text("Repay")
                    }
                } else {
                    Text("Settled", color = EmeraldPrimary, style = MaterialTheme.typography.labelLarge)
                }
                Row {
                    IconButton(onClick = onHistory) {
                        Icon(Icons.Filled.History, contentDescription = "Payment history ($paymentsCount)")
                    }
                    if (debt.status != DebtStatus.SETTLED) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit debt")
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete debt", tint = ExpenseCoral)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtEditorDialog(
    initialDebt: DebtRecord?,
    defaultDirection: DebtDirection,
    onDismiss: () -> Unit,
    onSave: (DebtDirection, String, Long, Long, String?, Boolean) -> Unit
) {
    var person by remember { mutableStateOf(initialDebt?.personName ?: "") }
    var amountText by remember { mutableStateOf(initialDebt?.let { MoneyFormatter.paisaToInputString(it.totalAmountPaisa) } ?: "") }
    var desc by remember { mutableStateOf(initialDebt?.description ?: "") }
    var dueDateMillis by remember { mutableLongStateOf(initialDebt?.dueDateMillis ?: DateUtils.addDaysMillis(System.currentTimeMillis(), 14)) }
    var reflectInCash by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialDebt == null) "Add Udhar Record" else "Edit Udhar Record") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = person,
                    onValueChange = { person = it; err = null },
                    label = { Text("Person Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PkrAmountTextField(
                    value = amountText,
                    onValueChange = { amountText = it; err = null },
                    label = "Total Amount (PKR)"
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Due: ${DateUtils.formatDate(dueDateMillis)}", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { showDatePicker = true }) { Text("Pick Date") }
                }
                if (initialDebt == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = reflectInCash, onCheckedChange = { reflectInCash = it })
                        Text("Reflect initial cash transfer in Available Balance", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (err != null) Text(err!!, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val paisa = MoneyFormatter.parseRupeesToPaisa(amountText)
                if (person.isBlank() || paisa == null || paisa <= 0L) {
                    err = "Enter person name and positive amount"
                } else {
                    onSave(defaultDirection, person, paisa, dueDateMillis, desc, reflectInCash)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDateMillis = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }
}
