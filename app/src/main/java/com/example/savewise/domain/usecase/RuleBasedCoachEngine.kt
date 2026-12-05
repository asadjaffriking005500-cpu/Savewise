package com.example.savewise.domain.usecase

import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.BudgetHealth
import com.example.savewise.domain.model.CoachStructuredPlan
import com.example.savewise.domain.model.CoachTip
import com.example.savewise.domain.model.MonthlyComparison
import com.example.savewise.domain.model.MonthlySummary
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.utils.MoneyFormatter

object RuleBasedCoachEngine {

    fun generateDailyTip(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage
    ): CoachTip {
        val topCat = summary.highestSpendingCategory
        val overBudget = budgetHealth.firstOrNull { it.usagePercent >= 90 }
        val activeGoal = goals.firstOrNull { it.remainingPaisa > 0L }

        return when {
            overBudget != null -> {
                val cat = overBudget.budget.category
                val spent = MoneyFormatter.formatPkr(overBudget.spentPaisa, false)
                val limit = MoneyFormatter.formatPkr(overBudget.budget.limitPaisa, false)
                if (language == AppLanguage.UR_ROMAN) {
                    CoachTip(
                        title = "Budget Alert: $cat",
                        message = "Is mahinay $cat par $spent kharch ho chuke hain (limit $limit). Agle kuch din is category mein ehtiyat karein.",
                        categoryTag = cat,
                        isAiGenerated = false
                    )
                } else {
                    CoachTip(
                        title = "Watch $cat Spending",
                        message = "You've used ${overBudget.usagePercent}% of your $cat budget ($spent of $limit). Trimming non-essential purchases here keeps your monthly target safe.",
                        categoryTag = cat,
                        isAiGenerated = false
                    )
                }
            }
            topCat != null && topCat.amountPaisa >= 200_000L -> {
                val spent = MoneyFormatter.formatPkr(topCat.amountPaisa, false)
                val cutTarget = MoneyFormatter.formatPkr((topCat.amountPaisa * 0.2).toLong(), false)
                if (language == AppLanguage.UR_ROMAN) {
                    CoachTip(
                        title = "Sab Se Zyada Kharch: ${topCat.category}",
                        message = "Is mahinay aap ne ${topCat.category} par $spent kharch kiye. Agar is mein $cutTarget kam karein to aap ki mahana bachat barh sakti hai.",
                        categoryTag = topCat.category,
                        isAiGenerated = false
                    )
                } else {
                    CoachTip(
                        title = "Top Category: ${topCat.category}",
                        message = "You spent $spent on ${topCat.category} this month. Reducing this by $cutTarget could directly boost your monthly savings.",
                        categoryTag = topCat.category,
                        isAiGenerated = false
                    )
                }
            }
            activeGoal != null -> {
                val remaining = MoneyFormatter.formatPkr(activeGoal.remainingPaisa, false)
                if (language == AppLanguage.UR_ROMAN) {
                    CoachTip(
                        title = "Goal Qareeb Hai: ${activeGoal.name}",
                        message = "Agar aap roz Rs. 100 bachate hain, to ek saal mein Rs. 36,500 jama ho sakte hain. '${activeGoal.name}' ke liye abhi $remaining baqi hain.",
                        categoryTag = "Goals",
                        isAiGenerated = false
                    )
                } else {
                    CoachTip(
                        title = "Momentum for ${activeGoal.name}",
                        message = "Saving just Rs. 100 daily builds Rs. 36,500 in one year. You have $remaining remaining toward ${activeGoal.name}.",
                        categoryTag = "Goals",
                        isAiGenerated = false
                    )
                }
            }
            else -> {
                if (language == AppLanguage.UR_ROMAN) {
                    CoachTip(
                        title = "Rozana Bachat Ka Usul",
                        message = "Agar aap roz Rs. 100 bachate hain, to ek saal mein Rs. 36,500 jama ho sakte hain. Aaj apna rozana kharch darj karke shuru karein.",
                        categoryTag = "Habit",
                        isAiGenerated = false
                    )
                } else {
                    CoachTip(
                        title = "Start Small, Save Steadily",
                        message = "Setting aside Rs. 100 a day adds up to Rs. 36,500 in 365 days. Log every cash and digital expense to spot easy savings.",
                        categoryTag = "Habit",
                        isAiGenerated = false
                    )
                }
            }
        }
    }

    fun generateStructuredPlan(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ): CoachStructuredPlan {
        val hasActivity = summary.monthlyIncomePaisa > 0L ||
            summary.monthlyExpensesPaisa > 0L ||
            summary.monthlySavingsAllocatedPaisa > 0L ||
            summary.availableBalancePaisa != 0L

        val incomeFmt = MoneyFormatter.formatPkr(summary.monthlyIncomePaisa, false)
        val expenseFmt = MoneyFormatter.formatPkr(summary.monthlyExpensesPaisa, false)
        val savingsFmt = MoneyFormatter.formatPkr(summary.monthlySavingsAllocatedPaisa, false)
        val balanceFmt = MoneyFormatter.formatPkr(summary.availableBalancePaisa, false)

        val savingTips = mutableListOf<String>()
        val budgetSuggestions = mutableListOf<String>()

        if (!hasActivity) {
            if (language == AppLanguage.UR_ROMAN) {
                savingTips += "Is mahinay abhi koi aamdani ya kharch darj nahi hai — sab se pehle apni tankhwa ya pehla rozana kharch darj karein."
                savingTips += "Rozana Rs. 100 challenge shuru karein: baqaidagi se Rs. 100 rozana bacha kar 1 saal mein Rs. 36,500 jama ho sakte hain."
                savingTips += "Tankhwa aate hi pehle 10–15% kisi Savings Goal mein alag kar lein taake baqi balance saaf nazar aaye."
                budgetSuggestions += "Khane (Food/Groceries), Petrol/Transport aur Bijli/Gas ke liye alag mahana limits muqarrar karein."
                budgetSuggestions += "Alerts ko 75% aur 90% par active rakhein taake mahinay ke aakhir mein budget overflow na ho."
            } else {
                savingTips += "No income or expenses are recorded for ${summary.monthKey} yet — log your salary or first expense to unlock tailored insights."
                savingTips += "Start with a Rs. 100 daily savings challenge: setting aside Rs. 100/day builds Rs. 36,500 in 365 days."
                savingTips += "Allocate 10–20% toward a Savings Goal as soon as income arrives so you save before discretionary spending."
                budgetSuggestions += "Set starter monthly category budgets for Food, Groceries, Transport/Petrol, and Utilities in Budget Alerts."
                budgetSuggestions += "Keep 75% and 90% notification thresholds enabled to catch overspending early."
            }
        } else {
            // Actual savings tips grounded in ledger
            val topCat = summary.highestSpendingCategory
            if (topCat != null) {
                val topSpent = MoneyFormatter.formatPkr(topCat.amountPaisa, false)
                val trim15 = MoneyFormatter.formatPkr((topCat.amountPaisa * 0.15).toLong(), false)
                savingTips += if (language == AppLanguage.UR_ROMAN) {
                    "${topCat.category} aapka sab se bara kharch hai ($topSpent). Is mein 15% ($trim15) kami karne se fori bachat barh sakti hai."
                } else {
                    "${topCat.category} is your largest expense ($topSpent, ${(topCat.percentage * 100).toInt()}%). A 15% reduction frees up $trim15."
                }
            }

            if (summary.monthlyIncomePaisa > 0L) {
                val targetTen = MoneyFormatter.formatPkr((summary.monthlyIncomePaisa * 0.15).toLong(), false)
                savingTips += if (language == AppLanguage.UR_ROMAN) {
                    "Mahana aamdani ($incomeFmt) mein se abhi tak $savingsFmt (${summary.savingsRatePercent}%) bachat hui hai — kam az kam 15% ($targetTen) ka hadaf rakhein."
                } else {
                    "You have allocated $savingsFmt (${summary.savingsRatePercent}%) out of $incomeFmt income — aiming for 15% ($targetTen) builds strong momentum."
                }
            }

            val activeGoal = goals.firstOrNull { it.remainingPaisa > 0L }
            if (activeGoal != null) {
                val remFmt = MoneyFormatter.formatPkr(activeGoal.remainingPaisa, false)
                val monthsEta = FinanceCalculator.estimateMonthsToGoal(activeGoal)
                savingTips += if (language == AppLanguage.UR_ROMAN) {
                    "'${activeGoal.name}' goal mukammal hone mein $remFmt baqi hain" +
                        (monthsEta?.let { " (~$it mahinay maujooda mahana target ke mutabiq)." } ?: ".")
                } else {
                    "Your '${activeGoal.name}' goal has $remFmt remaining" +
                        (monthsEta?.let { " (~$it month(s) at your planned monthly contribution)." } ?: ".")
                }
            }

            if (summary.outstandingBorrowedDebtPaisa > 0L) {
                val debtFmt = MoneyFormatter.formatPkr(summary.outstandingBorrowedDebtPaisa, false)
                savingTips += if (language == AppLanguage.UR_ROMAN) {
                    "Aap par $debtFmt udhar baqi hai — extra bonus ya bachat ka kuch hissa pehle udhar utarne par lagayein."
                } else {
                    "You have $debtFmt in borrowed Udhar — prioritizing scheduled repayments reduces monthly financial pressure."
                }
            }

            // Budget suggestions grounded in budgetHealth and expenses
            val overOrNear = budgetHealth.filter { it.usagePercent >= 75 }.sortedByDescending { it.usagePercent }
            overOrNear.take(3).forEach { bh ->
                val spentStr = MoneyFormatter.formatPkr(bh.spentPaisa, false)
                val limitStr = MoneyFormatter.formatPkr(bh.budget.limitPaisa, false)
                budgetSuggestions += if (language == AppLanguage.UR_ROMAN) {
                    "${bh.budget.category} budget ${bh.usagePercent}% ($spentStr / $limitStr) istimal ho chuka hai — ghair zaroori kharch rok dein."
                } else {
                    "${bh.budget.category} is at ${bh.usagePercent}% ($spentStr of $limitStr) — pause discretionary spending here until next month."
                }
            }

            val unbudgetedTop = summary.categoryBreakdown.filter { cat ->
                budgetHealth.none { it.budget.category.equals(cat.category, ignoreCase = true) }
            }.take(2)
            unbudgetedTop.forEach { cat ->
                val recommended = MoneyFormatter.formatPkr((cat.amountPaisa * 0.9).toLong().coerceAtLeast(100_000L), false)
                budgetSuggestions += if (language == AppLanguage.UR_ROMAN) {
                    "${cat.category} ke liye $recommended ka mahana budget set karein taake kharch control mein rahe."
                } else {
                    "Add a monthly cap of $recommended for ${cat.category} (currently unbudgeted at ${MoneyFormatter.formatPkr(cat.amountPaisa, false)})."
                }
            }

            if (budgetSuggestions.isEmpty()) {
                budgetSuggestions += if (language == AppLanguage.UR_ROMAN) {
                    "Aapke maujooda budgets (${summary.budgetUsedPercent}% overall) balanced hain; har hafta kharch ka jaiza lete rahein."
                } else {
                    "Your configured budgets are tracking well at ${summary.budgetUsedPercent}% overall usage — review weekly to stay on track."
                }
            }
        }

        // Deterministic future projections using user's actual monthly savings or baseline Rs. 100/day
        val activeMonthNetSavings = summary.monthlySavingsAllocatedPaisa
        val prevMonthsSavings = comparisons.filter { it.savingsPaisa > 0L }
        val avgMonthlySavingsPaisa = when {
            activeMonthNetSavings > 0L && prevMonthsSavings.isNotEmpty() ->
                ((prevMonthsSavings.sumOf { it.savingsPaisa } + activeMonthNetSavings) / (prevMonthsSavings.size + 1))
            activeMonthNetSavings > 0L -> activeMonthNetSavings
            prevMonthsSavings.isNotEmpty() -> prevMonthsSavings.sumOf { it.savingsPaisa } / prevMonthsSavings.size
            else -> 0L
        }

        val futureProjectionSummary = if (avgMonthlySavingsPaisa > 0L) {
            val proj3 = FinanceCalculator.calculateFutureProjection(
                dailyAmountPaisa = 0L,
                weeklyAmountPaisa = 0L,
                monthlyAmountPaisa = avgMonthlySavingsPaisa,
                startingSavingsPaisa = summary.totalAllocatedSavingsPaisa,
                durationMonths = 3
            )
            val proj6 = FinanceCalculator.calculateFutureProjection(
                dailyAmountPaisa = 0L,
                weeklyAmountPaisa = 0L,
                monthlyAmountPaisa = avgMonthlySavingsPaisa,
                startingSavingsPaisa = summary.totalAllocatedSavingsPaisa,
                durationMonths = 6
            )
            val proj12 = FinanceCalculator.calculateFutureProjection(
                dailyAmountPaisa = 0L,
                weeklyAmountPaisa = 0L,
                monthlyAmountPaisa = avgMonthlySavingsPaisa,
                startingSavingsPaisa = summary.totalAllocatedSavingsPaisa,
                durationMonths = 12
            )
            val paceFmt = MoneyFormatter.formatPkr(avgMonthlySavingsPaisa, false)
            val total3 = MoneyFormatter.formatPkr(proj3.projectedTotalPaisa, false)
            val total6 = MoneyFormatter.formatPkr(proj6.projectedTotalPaisa, false)
            val total12 = MoneyFormatter.formatPkr(proj12.projectedTotalPaisa, false)
            if (language == AppLanguage.UR_ROMAN) {
                "Maujooda mahana bachat raftaar ($paceFmt/mahina) aur kul jama shuda ${MoneyFormatter.formatPkr(summary.totalAllocatedSavingsPaisa, false)} ke sath: 3 mahinay mein $total3, 6 mahinay mein $total6, aur 12 mahinay mein $total12 jama ho sakte hain."
            } else {
                "At your current pace of $paceFmt/month (from ${MoneyFormatter.formatPkr(summary.totalAllocatedSavingsPaisa, false)} saved): projected balance reaches $total3 in 3 months, $total6 in 6 months, and $total12 in 12 months."
            }
        } else {
            val daily100In6M = MoneyFormatter.formatPkr(
                FinanceCalculator.calculateExactDaysProjection(10_000L, summary.totalAllocatedSavingsPaisa, 180),
                false
            )
            val daily100In12M = MoneyFormatter.formatPkr(
                FinanceCalculator.calculateExactDaysProjection(10_000L, summary.totalAllocatedSavingsPaisa, 365),
                false
            )
            if (language == AppLanguage.UR_ROMAN) {
                "Abhi is mahinay koi allocated bachat darj nahi. Misal ke taur par agar rozana Rs. 100 bachayein to 6 mahinay (180 din) mein $daily100In6M aur 1 saal mein $daily100In12M ban sakte hain."
            } else {
                "No allocated savings recorded yet for this pace. As a starter benchmark, saving Rs. 100/day reaches $daily100In6M in 180 days and $daily100In12M in 365 days."
            }
        }

        val headline = if (language == AppLanguage.UR_ROMAN) {
            "SaveWise Offline Bachat Jaiza (${summary.monthKey})"
        } else {
            "SaveWise Offline Coach Plan (${summary.monthKey})"
        }

        val advisory = if (language == AppLanguage.UR_ROMAN) {
            "Balance: $balanceFmt | Aamdani: $incomeFmt | Kharch: $expenseFmt. Yeh mashwara sirf aapke darj shuda hisab aur 0% munafay ke hisab par mabni hai."
        } else {
            "Snapshot: Balance $balanceFmt, Income $incomeFmt, Expenses $expenseFmt. Advisory guidance based strictly on your ledger at 0% return."
        }

        return CoachStructuredPlan(
            language = language,
            headline = headline,
            savingTips = savingTips,
            budgetSuggestions = budgetSuggestions,
            futureProjectionSummary = futureProjectionSummary,
            advisoryNote = advisory,
            isAiGenerated = false
        )
    }

    fun generateFallbackCoachReport(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ): String {
        val plan = generateStructuredPlan(summary, goals, budgetHealth, language, comparisons)
        return buildString {
            appendLine("**${plan.headline}**")
            appendLine()
            appendLine(if (language == AppLanguage.UR_ROMAN) "**Bachat Ke Mashwaray:**" else "**Saving Tips:**")
            plan.savingTips.forEachIndexed { idx, tip ->
                appendLine("${idx + 1}. $tip")
            }
            appendLine()
            appendLine(if (language == AppLanguage.UR_ROMAN) "**Budget Tajaweez:**" else "**Budget Suggestions:**")
            plan.budgetSuggestions.forEach { sug ->
                appendLine("• $sug")
            }
            appendLine()
            appendLine(if (language == AppLanguage.UR_ROMAN) "**Mustaqbil Ka Takhmeena:**" else "**Future Projection:**")
            appendLine(plan.futureProjectionSummary)
            appendLine()
            append("_${plan.advisoryNote}_")
        }
    }
}
