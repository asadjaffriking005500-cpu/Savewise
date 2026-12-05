package com.example.savewise.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.savewise.ui.components.CategoryDonutChart
import com.example.savewise.ui.components.DailyExpenseBarChart
import com.example.savewise.ui.components.IncomeExpenseComparisonChart
import com.example.savewise.ui.components.MetricMiniCard
import com.example.savewise.ui.components.PastelGradientHeroCard
import com.example.savewise.ui.components.PastelIconTile
import com.example.savewise.ui.components.VerticalMonthPill
import com.example.savewise.ui.components.categoryIcon
import com.example.savewise.ui.components.pastelColorForCategory
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.example.savewise.utils.ReportExporter
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PastelBlush
import com.example.ui.theme.PastelCream
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PastelMint

@Composable
fun ReportsScreen(
    state: SaveWiseUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onExportFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val language = state.profile?.language ?: state.preferences.language
    val strings = StringsProvider.get(language)
    val monthTransactions = state.transactions.filter { it.monthKey == state.selectedMonthKey }

    val prevComparison = state.monthlyComparisons.dropLast(1).lastOrNull()
    val expenseDiffPaisa = prevComparison?.let { state.summary.monthlyExpensesPaisa - it.expensesPaisa }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.navReports, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PastelGradientHeroCard(
                    amountPaisa = state.summary.availableBalancePaisa,
                    subtitle = "${strings.availableBalance} • ${DateUtils.monthDisplayName(state.selectedMonthKey)}",
                    icon = Icons.Filled.BarChart,
                    badgeText = "${state.summary.savingsRatePercent}% Saved",
                    modifier = Modifier.weight(1f)
                )
                VerticalMonthPill(
                    monthKey = state.selectedMonthKey,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth
                )
            }
        }

        // Export Actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        ReportExporter.exportPdfAndShare(context, state.selectedMonthKey, state.summary, monthTransactions)
                            .onSuccess { onExportFeedback("PDF report ready to share") }
                            .onFailure { onExportFeedback("PDF export failed: ${it.localizedMessage}") }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("export_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportPdf, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        if (monthTransactions.isEmpty()) {
                            onExportFeedback("No transactions in ${DateUtils.monthDisplayName(state.selectedMonthKey)} to export to CSV.")
                        } else {
                            ReportExporter.exportCsvAndShare(context, state.selectedMonthKey, monthTransactions)
                                .onSuccess { onExportFeedback("CSV report ready to share") }
                                .onFailure { onExportFeedback("CSV export failed: ${it.localizedMessage}") }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportCsv)
                }
            }
        }

        // KPI Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricMiniCard(
                        title = strings.monthlyIncome,
                        amountPaisa = state.summary.monthlyIncomePaisa,
                        accentColor = PastelMint,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        title = strings.monthlyExpenses,
                        amountPaisa = state.summary.monthlyExpensesPaisa,
                        accentColor = PastelBlush,
                        subtitle = expenseDiffPaisa?.let { diff ->
                            val prevName = DateUtils.shortMonthName(prevComparison.monthKey)
                            if (diff >= 0) "+${MoneyFormatter.formatCompactPkr(diff)} vs $prevName"
                            else "${MoneyFormatter.formatCompactPkr(diff)} vs $prevName"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricMiniCard(
                        title = strings.actualSavings,
                        amountPaisa = state.summary.monthlySavingsAllocatedPaisa,
                        accentColor = PastelLavender,
                        subtitle = "${strings.savingsRate}: ${state.summary.savingsRatePercent}%",
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        title = "Daily Average",
                        amountPaisa = state.summary.dailySpendingAveragePaisa,
                        accentColor = PastelCream,
                        subtitle = state.summary.highestSpendingCategory?.let { "Top: ${it.category}" } ?: "No expenses",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6-Month Income vs Expenses vs Savings Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("6-Month Income, Expenses & Savings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    IncomeExpenseComparisonChart(comparisons = state.monthlyComparisons)
                }
            }
        }

        // Category Pie / Donut Chart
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

        // Daily Spending Bar Chart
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

        // Category-wise list
        if (state.summary.categoryBreakdown.isNotEmpty()) {
            item {
                Text("Category-Wise Spending", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(state.summary.categoryBreakdown, key = { it.category }) { item ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            PastelIconTile(
                                icon = categoryIcon(item.category),
                                containerColor = pastelColorForCategory(item.category),
                                contentDescription = item.category,
                                size = 40.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(item.category, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${(item.percentage * 100).toInt()}% of total expenses",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = MoneyFormatter.formatPkr(item.amountPaisa, false),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = ExpenseCoral
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
