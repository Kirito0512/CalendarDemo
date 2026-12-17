package com.example.calendardemo.data

import com.google.gson.annotations.SerializedName

/**
 * calendar_2026_mock.json 的 Gson 反序列化模型。
 *
 * 字段全部用可空类型，避免 JSON 缺字段时出现意外的空值崩溃。
 */
data class CalendarMockResponse(
    val calendarList: List<CalendarMonthJson>? = null,
    /** "F"：还有下一页（更早月份）可加载；"T" 或 null：没有更多数据 */
    val isLastPage: String? = null,
    val processStatusCode: String? = null,
    /** 趋势图等场景使用的节点数据列表 */
    val dataList: List<CalendarDataJson>? = null
)

data class CalendarMonthJson(
    val calendarDate: String? = null,
    val calendarCells: List<CalendarCellJson>? = null
)

data class CalendarCellJson(
    val displayDate: String? = null,
    val type: String? = null,
    val date: String? = null,
    val income: String? = null,
    /** 时间区间类型："1" 早于今天/本周/本月/本年，"2" 今天/本周/本月/本年，"3" 晚于今天/本周/本月/本年 */
    val timeRangeType: String? = null
)

data class CalendarDataJson(
    val income: String? = null,
    val topDate: String? = null,
    @SerializedName("dataTime")
    val dateTime: String? = null,
    val bottomDate: String? = null,
    val calendarDate: String? = null,
    val isPlaceholder: Boolean = false
)
