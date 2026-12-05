package com.example.savewise.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthDisplayFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val shortMonthFormat = SimpleDateFormat("MMM yyyy", Locale.US)
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.US)

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String {
        return monthKeyFormat.format(Date(nowMillis))
    }

    fun monthKeyFromMillis(millis: Long): String {
        return monthKeyFormat.format(Date(millis))
    }

    fun todayIsoDate(nowMillis: Long = System.currentTimeMillis()): String {
        return isoDateFormat.format(Date(nowMillis))
    }

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun formatTime(millis: Long): String = timeFormat.format(Date(millis))

    fun formatDateTime(millis: Long): String = "${formatDate(millis)} • ${formatTime(millis)}"

    fun monthDisplayName(monthKey: String): String {
        return try {
            val date = monthKeyFormat.parse(monthKey) ?: return monthKey
            monthDisplayFormat.format(date)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun shortMonthName(monthKey: String): String {
        return try {
            val date = monthKeyFormat.parse(monthKey) ?: return monthKey
            shortMonthFormat.format(date)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val cal = Calendar.getInstance()
        val parsed = try {
            monthKeyFormat.parse(monthKey)
        } catch (_: Exception) {
            null
        }
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.MONTH, deltaMonths)
        return monthKeyFormat.format(cal.time)
    }

    fun startOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfTodayMillis(nowMillis)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun startOfWeekMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfWeekMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfWeekMillis(nowMillis)
            add(Calendar.DAY_OF_YEAR, 7)
        }
        return cal.timeInMillis
    }

    fun daysInMonth(monthKey: String): Int {
        val cal = Calendar.getInstance()
        val parsed = try {
            monthKeyFormat.parse(monthKey)
        } catch (_: Exception) {
            null
        }
        if (parsed != null) cal.time = parsed
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun daysInNextMonths(months: Int, startMillis: Long = System.currentTimeMillis()): Int {
        if (months <= 0) return 0
        val start = Calendar.getInstance().apply { timeInMillis = startMillis }
        val end = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.MONTH, months)
        }
        val diffMillis = end.timeInMillis - start.timeInMillis
        return (diffMillis / (1000L * 60L * 60L * 24L)).toInt().coerceAtLeast(1)
    }

    fun addDaysMillis(startMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun addMonthsMillis(startMillis: Long, months: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.MONTH, months)
        }
        return cal.timeInMillis
    }

    fun greetingKey(nowMillis: Long = System.currentTimeMillis()): Int {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> 0 // Good Morning
            in 12..16 -> 1 // Good Afternoon
            in 17..20 -> 2 // Good Evening
            else -> 3 // Good Night
        }
    }
}
