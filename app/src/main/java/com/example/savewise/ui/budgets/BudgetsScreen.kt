package com.example.savewise.ui.budgets

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.savewise.domain.model.DefaultCategories
import com.example.savewise.notifications.NotificationHelper
import com.example.savewise.ui.components.AnimatedLinearProgress
import com.example.savewise.ui.components.EmptyStateCard
import com.example.savewise.ui.components.MonthSelectorBar
import com.example.savewise.ui.components.PkrAmountTextField
import com.example.savewise.ui.components.RoundedSquareIconButton
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.MoneyFormatter
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    state: SaveWiseUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveBudget: (
        monthKey: String,
        category: String,
        limitPaisa: Long,
        alert50: Boolean,
        alert75: Boolean,
        alert90: Boolean,
        alert100: Boolean
    ) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    var selectedCategory by remember { mutableStateOf("Food") }
    var limitInput by remember { mutableStateOf("") }
    var limitError by remember { mutableStateOf<String?>(null) }
    var alert50 by remember { mutableStateOf(true) }
    var alert75 by remember { mutableStateOf(true) }
    var alert90 by remember { mutableStateOf(true) }
    var alert100 by remember { mutableStateOf(true) }

    val allCategories = DefaultCategories.expenseCategories + state.customCategories.map { it.name }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Budget Alerts", fontWeight = FontWeight.Bold) },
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

            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enable Budget Notifications", style = MaterialTheme.typography.titleSmall)
                            Text("Grant notification permission to receive alerts at 50%, 75%, 90%, and 100% budget usage.", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }) {
                                Text("Allow Notifications")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Set Category Budget", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allCategories.distinct().forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        PkrAmountTextField(
                            value = limitInput,
                            onValueChange = { limitInput = it; limitError = null },
                            label = "Monthly Limit for $selectedCategory (PKR)",
                            isError = limitError != null,
                            supportingText = limitError
                        )
                        Text("Alert Thresholds", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ThresholdToggle("50%", alert50) { alert50 = it }
                            ThresholdToggle("75%", alert75) { alert75 = it }
                            ThresholdToggle("90%", alert90) { alert90 = it }
                            ThresholdToggle("100%", alert100) { alert100 = it }
                        }
                        Button(
                            onClick = {
                                val paisa = MoneyFormatter.parseRupeesToPaisa(limitInput)
                                if (paisa == null || paisa <= 0L) {
                                    limitError = "Enter a positive PKR budget limit"
                                } else {
                                    limitError = null
                                    onSaveBudget(state.selectedMonthKey, selectedCategory, paisa, alert50, alert75, alert90, alert100)
                                    limitInput = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_budget_button")
                        ) {
                            Text("Save Budget")
                        }
                    }
                }
            }

            if (state.budgetHealth.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No category budgets configured",
                        subtitle = "Set monthly limits for Food, Transport, Shopping, or Utilities above.",
                        icon = Icons.Filled.NotificationsActive
                    )
                }
            } else {
                items(state.budgetHealth, key = { it.budget.id }) { item ->
                    val barColor = when {
                        item.usagePercent >= 100 -> ExpenseCoral
                        item.usagePercent >= 75 -> GoldAccent
                        else -> EmeraldPrimary
                    }
                    fun populateEditorForBudget() {
                        selectedCategory = item.budget.category
                        limitInput = MoneyFormatter.paisaToInputString(item.budget.limitPaisa)
                        alert50 = item.budget.alertAt50
                        alert75 = item.budget.alertAt75
                        alert90 = item.budget.alertAt90
                        alert100 = item.budget.alertAt100
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.clickable { populateEditorForBudget() }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.budget.category, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${item.usagePercent}%", color = barColor, fontWeight = FontWeight.Bold)
                                    IconButton(
                                        onClick = { populateEditorForBudget() },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit budget")
                                    }
                                    IconButton(
                                        onClick = { onDeleteBudget(item.budget.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove budget", tint = ExpenseCoral)
                                    }
                                }
                            }
                            AnimatedLinearProgress(progress = item.usageFraction, color = barColor)
                            Text(
                                text = "${MoneyFormatter.formatPkr(item.spentPaisa, false)} of ${MoneyFormatter.formatPkr(item.budget.limitPaisa, false)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ThresholdToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
