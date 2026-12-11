package com.example.calendardemo.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * minSdk 21 环境下替代 java.time 的日期工具。
 *
 * 统一使用 ISO 字符串：
 * - 日期：yyyy-MM-dd
 * - 月份：yyyy-MM
 */
object DateUtils {

    private const val DATE_PATTERN = "yyyy-MM-dd"
    private const val MONTH_PATTERN = "yyyy-MM"
    private const val CHINESE_DATE_PATTERN = "yyyy年MM月dd日"
    private const val CHINESE_MONTH_PATTERN = "yyyy年MM月"

    fun today(): String = format(Date(), DATE_PATTERN)

    fun format(date: Date, pattern: String): String =
        SimpleDateFormat(pattern, Locale.US).format(date)

    fun toChineseDate(date: String): String {
        val parsed = parseDate(date) ?: return date
        return format(parsed, CHINESE_DATE_PATTERN)
    }

    fun toChineseMonth(month: String): String {
        val calendar = calendarOfMonth(month) ?: return month
        return format(calendar.time, CHINESE_MONTH_PATTERN)
    }

    fun parseDate(date: String): Date? = try {
        SimpleDateFormat(DATE_PATTERN, Locale.US)
            .apply { isLenient = false }
            .parse(date)
    } catch (e: Exception) {
        null
    }

    fun addDays(date: String, days: Int): String {
        val calendar = calendarOf(date) ?: return date
        calendar.add(Calendar.DAY_OF_MONTH, days)
        return format(calendar.time, DATE_PATTERN)
    }

    fun addMonths(month: String, months: Int): String {
        val calendar = calendarOfMonth(month) ?: return month
        calendar.add(Calendar.MONTH, months)
        return format(calendar.time, MONTH_PATTERN)
    }

    /** "yyyy-MM-dd" -> "yyyy-MM" */
    fun monthOf(date: String): String = date.take(7)

    fun dayOfMonth(date: String): Int =
        date.takeLast(2).toIntOrNull() ?: 1

    /** 由 "yyyy-MM" + 日 拼出 "yyyy-MM-dd" */
    fun dateOf(month: String, day: Int): String =
        String.format(Locale.US, "%s-%02d", month, day)

    fun daysInMonth(month: String): Int {
        val calendar = calendarOfMonth(month) ?: return 30
        return calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * 一周中的位置，周日为 0、周一为 1 …… 周六为 6。
     */
    fun dayOfWeekIndex(date: String): Int {
        val calendar = calendarOf(date) ?: return 0
        return calendar.get(Calendar.DAY_OF_WEEK) - 1
    }

    private fun calendarOf(date: String): Calendar? {
        val parsed = parseDate(date) ?: return null
        return Calendar.getInstance().apply { time = parsed }
    }

    private fun calendarOfMonth(month: String): Calendar? {
        val parts = month.split("-")
        if (parts.size != 2) return null

        val year = parts[0].toIntOrNull() ?: return null
        val monthValue = parts[1].toIntOrNull() ?: return null

        return Calendar.getInstance().apply {
            clear()
            set(year, monthValue - 1, 1)
        }
    }
}
