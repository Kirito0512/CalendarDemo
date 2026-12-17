package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * 日历图支持的维度。
 */
enum class CalendarRange {
    DAY,
    WEEK,
    MONTH,
    YEAR
}

/**
 * 日历图的统一入口，按维度持有对应的 ViewHelper。
 *
 * 实际逻辑分别在 [CalendarDayViewHelper]、[CalendarWeekViewHelper]、
 * [CalendarMonthViewHelper] 中，这里只负责创建和分发调用。
 */
class IncomeCalendarHelper(
    private val container: View,
    context: Context,
    tvDate: TextView,
    weekHeader: View,
    recyclerView: RecyclerView,
    hintView: TextView,
    btnPrev: View,
    btnNext: View
) {

    private val dayViewHelper =
        CalendarDayViewHelper(
            context = context,
            tvDate = tvDate,
            weekHeader = weekHeader,
            recyclerView = recyclerView,
            hintView = hintView,
            btnPrev = btnPrev,
            btnNext = btnNext
        )

    private val weekViewHelper =
        CalendarWeekViewHelper(
            context = context,
            tvDate = tvDate,
            weekHeader = weekHeader,
            recyclerView = recyclerView,
            hintView = hintView,
            btnPrev = btnPrev,
            btnNext = btnNext
        )

    private val monthViewHelper =
        CalendarMonthViewHelper(
            context = context,
            tvDate = tvDate,
            weekHeader = weekHeader,
            recyclerView = recyclerView,
            hintView = hintView,
            btnPrev = btnPrev,
            btnNext = btnNext
        )

    private val yearViewHelper =
        CalendarYearViewHelper(
            context = context,
            weekHeader = weekHeader,
            recyclerView = recyclerView,
            hintView = hintView,
            btnPrev = btnPrev,
            btnNext = btnNext
        )

    /**
     * 初始化各维度的 Adapter，只调用一次。
     */
    fun setup() {
        dayViewHelper.dayViewSetup()
        weekViewHelper.weekViewSetup()
        monthViewHelper.monthViewSetup()
        yearViewHelper.yearViewSetup()
    }

    /**
     * 控制日历容器显隐（切换底部“日历图 / 走势图”时调用）。
     */
    fun setVisible(visible: Boolean) {
        container.visibility = if (visible) View.VISIBLE else View.GONE
    }

    /**
     * 日历图->走势图，获取当前选中的日期
     * 日视图：获取当前选中的格子日期（yyyy-MM-dd）。
     */
    fun dayViewGetSelectedDate(): String? {
        return dayViewHelper.dayViewGetSelectedDate()
    }

    /**
     * 走势图->日历图，获取当前选中的日期
     * 日视图：展示指定月份并选中指定日期。
     */
    fun dayViewSelectDate(calendarDate: String?, date: String) {
        dayViewHelper.dayViewSelectDate(calendarDate, date)
    }

    /**
     * 日历图->走势图，获取当前选中的日期
     * 周视图：获取当前选中的周条目 date（YYYYMMDD-YYYYMMDD）。
     */
    fun weekViewGetSelectedDate(): String? {
        return weekViewHelper.weekViewGetSelectedDate()
    }

    /**
     * 走势图->日历图，获取当前选中的日期
     * 周视图：展示指定月份并选中指定周条目。
     */
    fun weekViewSelectDate(calendarDate: String?, date: String) {
        weekViewHelper.weekViewSelectDate(calendarDate, date)
    }

    /**
     * 日历图->走势图，获取当前选中的日期
     * 月视图：获取当前选中的月份条目 date（yyyy-MM）。
     */
    fun monthViewGetSelectedDate(): String? {
        return monthViewHelper.monthViewGetSelectedDate()
    }

    /**
     * 走势图->日历图，获取当前选中的日期
     * 月视图：展示指定年份并选中指定月份条目。
     */
    fun monthViewSelectDate(calendarDate: String?, date: String) {
        monthViewHelper.monthViewSelectDate(calendarDate, date)
    }

    /**
     * 日历图->走势图，获取当前选中的日期
     * 年视图：获取当前选中的年份条目 date（yyyy）。
     */
    fun yearViewGetSelectedDate(): String? {
        return yearViewHelper.yearViewGetSelectedDate()
    }

    /**
     * 走势图->日历图，获取当前选中的日期
     * 年视图：按 date 在 calendarCells 中查找并选中对应年份条目。
     */
    fun yearViewSelectDate(date: String) {
        yearViewHelper.yearViewSelectDate(date)
    }

    /**
     * 按当前选中的维度渲染日历。
     */
    fun render(range: CalendarRange) {
        when (range) {
            CalendarRange.DAY -> dayViewHelper.dayViewRender(true)
            CalendarRange.WEEK -> weekViewHelper.weekViewRender()
            CalendarRange.MONTH -> monthViewHelper.monthViewRender()
            CalendarRange.YEAR -> yearViewHelper.yearViewRender()
        }
    }

    /**
     * 左右箭头切换区间。
     *
     * @param offset -1 表示上一个区间，1 表示下一个区间
     */
    fun move(offset: Int, range: CalendarRange) {
        when (range) {
            CalendarRange.DAY -> dayViewHelper.dayViewMoveMonth(offset, true)
            CalendarRange.WEEK -> weekViewHelper.weekViewMoveMonth(offset)
            CalendarRange.MONTH -> monthViewHelper.monthViewMoveYear(offset)
            CalendarRange.YEAR -> Unit
        }
    }
}
