package com.example.savewise.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.savewise.domain.model.DebtStatus

object NotificationHelper {
    const val CHANNEL_BUDGET = "savewise_budget_alerts"
    const val CHANNEL_DEBTS = "savewise_debt_reminders"

    fun computeEffectiveThreshold(
        usagePercent: Int,
        alertAt50: Boolean,
        alertAt75: Boolean,
        alertAt90: Boolean,
        alertAt100: Boolean
    ): Int {
        return when {
            usagePercent >= 100 && alertAt100 -> 100
            usagePercent >= 90 && alertAt90 -> 90
            usagePercent >= 75 && alertAt75 -> 75
            usagePercent >= 50 && alertAt50 -> 50
            else -> 0
        }
    }

    /**
     * Returns the newly crossed threshold (50, 75, 90, or 100) if usage exceeded a higher enabled
     * tier than [lastNotifiedThreshold], or 0 if no new alert should be posted.
     */
    fun evaluateCrossedBudgetThreshold(
        usagePercent: Int,
        lastNotifiedThreshold: Int,
        alertAt50: Boolean,
        alertAt75: Boolean,
        alertAt90: Boolean,
        alertAt100: Boolean
    ): Int {
        val effective = computeEffectiveThreshold(
            usagePercent = usagePercent,
            alertAt50 = alertAt50,
            alertAt75 = alertAt75,
            alertAt90 = alertAt90,
            alertAt100 = alertAt100
        )
        return if (effective > lastNotifiedThreshold) effective else 0
    }

    fun isDebtDueSoon(
        dueDateMillis: Long,
        status: DebtStatus,
        nowMillis: Long,
        windowHours: Long = 48L
    ): Boolean {
        if (status == DebtStatus.SETTLED) return false
        val soonWindow = nowMillis + (windowHours.coerceAtLeast(0L) * 60L * 60L * 1000L)
        return dueDateMillis <= soonWindow
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGET,
                "Budget Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when monthly category spending reaches 50%, 75%, 90%, or 100%"
            }
            val debtChannel = NotificationChannel(
                CHANNEL_DEBTS,
                "Udhar & Debt Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for upcoming or overdue borrowed and lent repayments"
            }
            manager.createNotificationChannel(budgetChannel)
            manager.createNotificationChannel(debtChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postBudgetAlert(
        context: Context,
        category: String,
        thresholdPercent: Int,
        spentLabel: String,
        limitLabel: String
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val title = if (thresholdPercent >= 100) {
            "Budget Exceeded: $category"
        } else {
            "$category Budget ${thresholdPercent}% Used"
        }
        val body = "Spent $spentLabel of $limitLabel this month."

        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                ("budget_${category}_$thresholdPercent").hashCode(),
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }

    fun postDebtReminder(
        context: Context,
        personName: String,
        remainingLabel: String,
        isBorrowed: Boolean
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val title = if (isBorrowed) "Repayment Due: $personName" else "Udhar Collection Due: $personName"
        val body = if (isBorrowed) {
            "Remaining amount to repay: $remainingLabel"
        } else {
            "Remaining amount owed to you: $remainingLabel"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DEBTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                ("debt_${personName}").hashCode(),
                notification
            )
        } catch (_: SecurityException) {
            // Ignored
        }
    }
}
