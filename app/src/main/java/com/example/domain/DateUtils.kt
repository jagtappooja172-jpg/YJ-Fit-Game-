package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private const val DAY_PATTERN = "yyyy-MM-dd"
    private const val SHORT_DAY_PATTERN = "EEE"
    private const val MONTH_DAY_PATTERN = "MMM d"
    private const val TIME_PATTERN = "HH:mm"
    private const val DATE_TIME_PATTERN = "MMM d, HH:mm"

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat(DAY_PATTERN, Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun dayKeyOffset(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return SimpleDateFormat(DAY_PATTERN, Locale.US).format(cal.time)
    }

    fun shortDayLabel(dayKey: String): String {
        return try {
            val parsed = SimpleDateFormat(DAY_PATTERN, Locale.US).parse(dayKey)
            if (parsed != null) SimpleDateFormat(SHORT_DAY_PATTERN, Locale.getDefault()).format(parsed)
            else dayKey
        } catch (_: Exception) {
            dayKey
        }
    }

    fun monthDayLabel(dayKey: String): String {
        return try {
            val parsed = SimpleDateFormat(DAY_PATTERN, Locale.US).parse(dayKey)
            if (parsed != null) SimpleDateFormat(MONTH_DAY_PATTERN, Locale.getDefault()).format(parsed)
            else dayKey
        } catch (_: Exception) {
            dayKey
        }
    }

    fun formatTime(millis: Long): String {
        return SimpleDateFormat(TIME_PATTERN, Locale.getDefault()).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat(DATE_TIME_PATTERN, Locale.getDefault()).format(Date(millis))
    }

    fun startOfDayMillis(daysAgo: Int = 0): Long {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun recentDayKeys(count: Int): List<String> {
        return (count - 1 downTo 0).map { offset -> dayKeyOffset(offset) }
    }
}
