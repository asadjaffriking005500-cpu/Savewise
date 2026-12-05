package com.example.savewise.ui.savings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.savewise.domain.model.ChallengeCadence
import com.example.savewise.domain.model.DefaultCategories
import com.example.savewise.domain.model.SavingsChallenge
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.domain.usecase.FinanceCalculator
import com.example.savewise.ui.components.AnimatedLinearProgress
import com.example.savewise.ui.components.EmeraldHeroCard
import com.example.savewise.ui.components.EmptyStateCard
import com.example.savewise.ui.components.PkrAmountTextField
import com.example.savewise.ui.components.ProjectionLineChart
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PastelInk
import com.example.ui.theme.PastelMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsScreen(
    state: SaveWiseUiState,
    onCreateGoal: (name: String, category: String, targetPaisa: Long, plannedMonthlyPaisa: Long, targetDateMillis: Long) -> Unit,
    onUpdateGoal: (goalId: String, name: String, category: String, targetPaisa: Long, plannedMonthlyPaisa: Long, targetDateMillis: Long) -> Unit,
    onAllocateGoal: (goalId: String, amountPaisa: Long) -> Unit,
    onWithdrawGoal: (goalId: String, amountPaisa: Long) -> Unit,
    onDeleteGoal: (goalId: String) -> Unit,
    onCreateCustomChallenge: (title: String, cadence: ChallengeCadence, stepPaisa: Long, targetCount: Int) -> Unit,
    onConfirmChallengeSaved: (challengeId: String) -> Unit,
    onDeleteChallenge: (challengeId: String) -> Unit,
    onOpenCoach: () -> Unit
) {
    val language = state.profile?.language ?: state.preferences.language
    val strings = StringsProvider.get(language)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Goals, 1=Challenges, 2=Calculator

    var showCreateGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var goalAllocationTarget by remember { mutableStateOf<Pair<SavingsGoal, Boolean>?>(null) } // true=add, false=withdraw
    var showCreateChallengeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.navSavings, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenCoach, modifier = Modifier.testTag("savings_open_coach")) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Coach")
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    0 to strings.savingsGoals,
                    1 to strings.dailyChallenges,
                    2 to strings.futureCalculator
                ).forEach { (idx, label) ->
                    val selected = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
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
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> GoalsTabContent(
                goals = state.goals,
                totalSavingsPaisa = state.summary.totalAllocatedSavingsPaisa,
                onNewGoal = { showCreateGoalDialog = true },
                onEditGoal = { editingGoal = it },
                onAllocate = { goal -> goalAllocationTarget = goal to true },
                onWithdraw = { goal -> goalAllocationTarget = goal to false },
                onDelete = onDeleteGoal
            )
            1 -> ChallengesTabContent(
                challenges = state.challenges,
                onConfirmSaved = onConfirmChallengeSaved,
                onDeleteChallenge = onDeleteChallenge,
                onCreateCustom = { showCreateChallengeDialog = true }
            )
            2 -> FutureCalculatorTabContent(
                disclaimer = strings.projectionDisclaimer
            )
        }
    }

    if (showCreateGoalDialog) {
        GoalEditorDialog(
            initialGoal = null,
            onDismiss = { showCreateGoalDialog = false },
            onSave = { name, cat, target, monthly, targetDate ->
                onCreateGoal(name, cat, target, monthly, targetDate)
                showCreateGoalDialog = false
            }
        )
    }

    editingGoal?.let { targetGoal ->
        GoalEditorDialog(
            initialGoal = targetGoal,
            onDismiss = { editingGoal = null },
            onSave = { name, cat, target, monthly, targetDate ->
                onUpdateGoal(targetGoal.id, name, cat, target, monthly, targetDate)
                editingGoal = null
            }
        )
    }

    goalAllocationTarget?.let { (goal, isAdd) ->
        var amountInput by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { goalAllocationTarget = null },
            title = { Text(if (isAdd) "Allocate to ${goal.name}" else "Withdraw from ${goal.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Currently saved: ${MoneyFormatter.formatPkr(goal.savedAmountPaisa, false)}")
                    PkrAmountTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it; err = null },
                        label = "Amount (PKR)",
                        isError = err != null,
                        supportingText = err
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val paisa = MoneyFormatter.parseRupeesToPaisa(amountInput)
                    if (paisa == null || paisa <= 0L) {
                        err = "Enter a valid positive amount"
                    } else if (!isAdd && paisa > goal.savedAmountPaisa) {
                        err = "Exceeds saved balance"
                    } else {
                        if (isAdd) onAllocateGoal(goal.id, paisa) else onWithdrawGoal(goal.id, paisa)
                        goalAllocationTarget = null
                    }
                }) {
                    Text(if (isAdd) "Allocate" else "Withdraw")
                }
            },
            dismissButton = {
                TextButton(onClick = { goalAllocationTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showCreateChallengeDialog) {
        CreateChallengeDialog(
            onDismiss = { showCreateChallengeDialog = false },
            onCreate = { title, cadence, stepPaisa, count ->
                onCreateCustomChallenge(title, cadence, stepPaisa, count)
                showCreateChallengeDialog = false
            }
        )
    }
}

@Composable
private fun GoalsTabContent(
    goals: List<SavingsGoal>,
    totalSavingsPaisa: Long,
    onNewGoal: () -> Unit,
    onEditGoal: (SavingsGoal) -> Unit,
    onAllocate: (SavingsGoal) -> Unit,
    onWithdraw: (SavingsGoal) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EmeraldHeroCard(
                title = "Total Allocated Savings",
                amountPaisa = totalSavingsPaisa,
                subtitle = "${goals.size} active & completed goals tracked",
                badgeText = "PKR"
            )
        }
        item {
            Button(
                onClick = onNewGoal,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_goal_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Create Savings Goal")
            }
        }
        if (goals.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No savings goals yet",
                    subtitle = "Create a goal for your Emergency Fund, Bike, Laptop, Travel, or House.",
                    icon = Icons.Filled.Flag
                )
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val estMonths = FinanceCalculator.estimateMonthsToGoal(goal)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${goal.category} • Target ${DateUtils.formatDate(goal.targetDateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onEditGoal(goal) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit goal")
                                }
                                IconButton(onClick = { onDelete(goal.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete goal", tint = ExpenseCoral)
                                }
                            }
                        }

                        AnimatedLinearProgress(progress = goal.progressFraction)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Saved: ${MoneyFormatter.formatPkr(goal.savedAmountPaisa, false)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = EmeraldPrimary
                            )
                            Text(
                                text = "Remaining: ${MoneyFormatter.formatPkr(goal.remainingPaisa, false)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (estMonths != null) {
                            val etaText = if (estMonths == 0) {
                                "Goal reached!"
                            } else {
                                "Estimated time: ~$estMonths month(s) at ${MoneyFormatter.formatCompactPkr(goal.plannedMonthlyPaisa)}/mo"
                            }
                            Text(
                                text = etaText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAllocate(goal) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Add Savings")
                            }
                            if (goal.savedAmountPaisa > 0L) {
                                OutlinedButton(
                                    onClick = { onWithdraw(goal) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Withdraw")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ChallengesTabContent(
    challenges: List<SavingsChallenge>,
    onConfirmSaved: (String) -> Unit,
    onDeleteChallenge: (String) -> Unit,
    onCreateCustom: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Manual Confirmation Only",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Savings are recorded only when you manually tap 'Confirm Saved' after actually setting money aside.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onCreateCustom,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("create_challenge_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Create Custom Challenge")
            }
        }

        items(challenges, key = { it.id }) { ch ->
            val isCompleted = ch.completedCount >= ch.targetCount
            val isCustomChallenge = !ch.id.startsWith("ch_50_daily_") &&
                !ch.id.startsWith("ch_100_daily_") &&
                !ch.id.startsWith("ch_200_daily_") &&
                !ch.id.startsWith("ch_500_weekly_")

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${MoneyFormatter.formatPkr(ch.stepAmountPaisa, false)} per ${ch.cadence.name.lowercase()} • ${ch.completedCount}/${ch.targetCount} completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${(ch.progressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                            if (isCustomChallenge) {
                                IconButton(onClick = { onDeleteChallenge(ch.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete custom challenge", tint = ExpenseCoral)
                                }
                            }
                        }
                    }

                    AnimatedLinearProgress(progress = ch.progressFraction)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Saved: ${MoneyFormatter.formatPkr(ch.totalSavedPaisa, false)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Remaining: ${MoneyFormatter.formatPkr(ch.remainingPaisa, false)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (ch.completionDates.isNotEmpty()) {
                        Text(
                            text = "Recent confirmations: ${ch.completionDates.takeLast(4).joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onConfirmSaved(ch.id) },
                        enabled = !isCompleted,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("confirm_challenge_${ch.id}")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isCompleted) "Challenge Completed!"
                            else "Confirm ${MoneyFormatter.formatPkr(ch.stepAmountPaisa, false)} Saved"
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun FutureCalculatorTabContent(disclaimer: String) {
    var dailyInput by remember { mutableStateOf("100") }
    var weeklyInput by remember { mutableStateOf("") }
    var monthlyInput by remember { mutableStateOf("") }
    var startingInput by remember { mutableStateOf("") }
    var selectedMonths by remember { mutableIntStateOf(12) }
    var customMonthsText by remember { mutableStateOf("") }
    var isCustomDuration by remember { mutableStateOf(false) }

    val dailyPaisa = MoneyFormatter.parseRupeesToPaisa(dailyInput) ?: 0L
    val weeklyPaisa = MoneyFormatter.parseRupeesToPaisa(weeklyInput) ?: 0L
    val monthlyPaisa = MoneyFormatter.parseRupeesToPaisa(monthlyInput) ?: 0L
    val startingPaisa = MoneyFormatter.parseRupeesToPaisa(startingInput) ?: 0L
    val activeMonths = if (isCustomDuration) {
        (customMonthsText.toIntOrNull() ?: 12).coerceIn(1, 120)
    } else {
        selectedMonths
    }

    val projection = remember(dailyPaisa, weeklyPaisa, monthlyPaisa, startingPaisa, activeMonths) {
        FinanceCalculator.calculateFutureProjection(
            dailyAmountPaisa = dailyPaisa,
            weeklyAmountPaisa = weeklyPaisa,
            monthlyAmountPaisa = monthlyPaisa,
            startingSavingsPaisa = startingPaisa,
            durationMonths = activeMonths
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EmeraldHeroCard(
                title = "Projected Savings ($activeMonths months)",
                amountPaisa = projection.projectedTotalPaisa,
                subtitle = "${DateUtils.formatDate(projection.startDateMillis)} → ${DateUtils.formatDate(projection.endDateMillis)} (${projection.totalDays} days)",
                badgeText = "0% Return"
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Visual Projection", style = MaterialTheme.typography.titleMedium)
                    ProjectionLineChart(points = projection.points)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Starting: ${MoneyFormatter.formatCompactPkr(projection.startingSavingsPaisa)}", style = MaterialTheme.typography.bodySmall)
                        Text("Contributions: ${MoneyFormatter.formatCompactPkr(projection.totalContributionsPaisa)}", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                    }
                }
            }
        }

        if (dailyPaisa > 0L) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Daily Milestones (${MoneyFormatter.formatPkr(dailyPaisa, false)}/day)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "30 days: ${MoneyFormatter.formatPkr(FinanceCalculator.calculateExactDaysProjection(dailyPaisa, startingPaisa, 30), false)}  •  " +
                                "90 days: ${MoneyFormatter.formatPkr(FinanceCalculator.calculateExactDaysProjection(dailyPaisa, startingPaisa, 90), false)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "180 days: ${MoneyFormatter.formatPkr(FinanceCalculator.calculateExactDaysProjection(dailyPaisa, startingPaisa, 180), false)}  •  " +
                                "365 days: ${MoneyFormatter.formatPkr(FinanceCalculator.calculateExactDaysProjection(dailyPaisa, startingPaisa, 365), false)}",
                            style = MaterialTheme.typography.bodySmall
                        )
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
                    Text("Savings Inputs", style = MaterialTheme.typography.titleMedium)
                    PkrAmountTextField(value = dailyInput, onValueChange = { dailyInput = it }, label = "Daily Savings (PKR)")
                    PkrAmountTextField(value = weeklyInput, onValueChange = { weeklyInput = it }, label = "Weekly Savings (PKR)")
                    PkrAmountTextField(value = monthlyInput, onValueChange = { monthlyInput = it }, label = "Monthly Savings (PKR)")
                    PkrAmountTextField(value = startingInput, onValueChange = { startingInput = it }, label = "Starting Savings (PKR)")

                    Text("Duration", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 3, 6, 12, 24, 36).forEach { m ->
                            FilterChip(
                                selected = !isCustomDuration && selectedMonths == m,
                                onClick = {
                                    isCustomDuration = false
                                    selectedMonths = m
                                },
                                label = { Text("${m}M") }
                            )
                        }
                        FilterChip(
                            selected = isCustomDuration,
                            onClick = { isCustomDuration = true },
                            label = { Text("Custom") }
                        )
                    }
                    if (isCustomDuration) {
                        OutlinedTextField(
                            value = customMonthsText,
                            onValueChange = { customMonthsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Custom Duration (Months, 1-120)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = disclaimer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorDialog(
    initialGoal: SavingsGoal?,
    onDismiss: () -> Unit,
    onSave: (name: String, category: String, targetPaisa: Long, plannedMonthlyPaisa: Long, targetDateMillis: Long) -> Unit
) {
    var name by remember(initialGoal?.id) { mutableStateOf(initialGoal?.name ?: "") }
    var category by remember(initialGoal?.id) { mutableStateOf(initialGoal?.category ?: DefaultCategories.goalCategories.first()) }
    var targetText by remember(initialGoal?.id) {
        mutableStateOf(initialGoal?.let { MoneyFormatter.paisaToInputString(it.targetAmountPaisa) } ?: "")
    }
    var monthlyText by remember(initialGoal?.id) {
        mutableStateOf(
            initialGoal?.plannedMonthlyPaisa?.takeIf { it > 0L }?.let { MoneyFormatter.paisaToInputString(it) } ?: ""
        )
    }
    var targetDateMillis by remember(initialGoal?.id) {
        mutableLongStateOf(initialGoal?.targetDateMillis ?: DateUtils.addMonthsMillis(System.currentTimeMillis(), 6))
    }
    var showPicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialGoal == null) "New Savings Goal" else "Edit Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DefaultCategories.goalCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (name.isBlank()) name = cat
                            },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Goal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PkrAmountTextField(
                    value = targetText,
                    onValueChange = { targetText = it; error = null },
                    label = "Target Amount (PKR)"
                )
                PkrAmountTextField(
                    value = monthlyText,
                    onValueChange = { monthlyText = it },
                    label = "Planned Monthly Contribution (Optional)"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Target: ${DateUtils.formatDate(targetDateMillis)}", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { showPicker = true }) { Text("Change") }
                }
                if (error != null) {
                    Text(error!!, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val targetPaisa = MoneyFormatter.parseRupeesToPaisa(targetText)
                if (name.isBlank() || targetPaisa == null || targetPaisa <= 0L) {
                    error = "Enter goal name and positive target amount"
                } else {
                    onSave(
                        name.trim(),
                        category,
                        targetPaisa,
                        MoneyFormatter.parseRupeesToPaisa(monthlyText) ?: 0L,
                        targetDateMillis
                    )
                }
            }) { Text(if (initialGoal == null) "Create" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = targetDateMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { targetDateMillis = it }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun CreateChallengeDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, cadence: ChallengeCadence, stepPaisa: Long, targetCount: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var cadence by remember { mutableStateOf(ChallengeCadence.DAILY) }
    var stepText by remember { mutableStateOf("") }
    var countText by remember { mutableStateOf("30") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Challenge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Challenge Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = cadence == ChallengeCadence.DAILY,
                        onClick = { cadence = ChallengeCadence.DAILY },
                        label = { Text("Daily") }
                    )
                    FilterChip(
                        selected = cadence == ChallengeCadence.WEEKLY,
                        onClick = { cadence = ChallengeCadence.WEEKLY },
                        label = { Text("Weekly") }
                    )
                }
                PkrAmountTextField(
                    value = stepText,
                    onValueChange = { stepText = it; error = null },
                    label = "Amount per ${cadence.name.lowercase()} (PKR)"
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Total Target Check-ins") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error!!, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val step = MoneyFormatter.parseRupeesToPaisa(stepText)
                val count = countText.toIntOrNull()
                if (title.isBlank() || step == null || step <= 0L || count == null || count <= 0) {
                    error = "Fill all challenge fields with positive numbers"
                } else {
                    onCreate(title, cadence, step, count)
                }
            }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
