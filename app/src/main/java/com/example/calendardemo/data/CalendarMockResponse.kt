package com.example.calendardemo.data

/**
 * calendar_2026_mock.json 的 Gson 反序列化模型。
 *
 * 字段全部用可空类型，避免 JSON 缺字段时出现意外的空值崩溃。
 */
data class CalendarMockResponse(
    val calendarList: List<CalendarMonthJson>? = null,
    /** "F"：还有下一页（更早月份）可加载；"T" 或 null：没有更多数据 */
    val isLastPage: String? = null
)

data class CalendarMonthJson(
    val calendarDate: String? = null,
    val calendarCell: List<CalendarCellJson>? = null
)

data class CalendarCellJson(
    val displayDate: String? = null,
    val type: String? = null,
    val date: String? = null,
    val income: String? = null,
    val isCurrent: String? = null,
    /** 年视图 JSON 使用："2" 表示当前年份，"1" 表示非当前年份 */
    val timeRangeType: String? = null
)
