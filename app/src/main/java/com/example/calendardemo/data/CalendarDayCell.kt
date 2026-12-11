package com.example.calendardemo.data

import java.time.LocalDate
import java.time.YearMonth

/**
 * 日历图里的小方格数据。
 *
 * displayDate 对应 JSON 里的 displayDate，income 为原始数值（已格式化好的文案也一并带上，
 * 避免在 adapter 里反复解析）。
 */
data class CalendarDayCell(
    val displayDate: String,
    val date: LocalDate,
    val income: Double,
    val incomeText: String,
    val isCurrentMonth: Boolean
)

/**
 * 一个月的数据。JSON 里的 calendarDate 形如 "2026-04"，
 * calendarCell 是该月日历网格里从周日起的全部小方格。
 */
data class CalendarMonth(
    val month: YearMonth,
    val cells: List<CalendarDayCell>
)
