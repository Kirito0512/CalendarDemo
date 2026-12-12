package com.example.calendardemo

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * 日历图的统一入口，按维度（日 / 周 / 月 / 年）持有对应的 ViewHelper。
 *
 * 目前实现了“日”和“周”，实际逻辑分别在 [CalendarDayViewHelper]、
 * [CalendarWeekViewHelper] 中，这里只负责创建和分发调用。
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

    /**
     * 初始化各维度的 Adapter，只调用一次。
     */
    fun setup() {
        dayViewHelper.dayViewSetup()
        weekViewHelper.weekViewSetup()
    }

    /**
     * 控制日历容器显隐（切换底部“日历图 / 走势图”时调用）。
     */
    fun setVisible(visible: Boolean) {
        container.visibility = if (visible) View.VISIBLE else View.GONE
    }

    /**
     * 按当前选中的维度渲染日历。
     *
     * @param isDayRange 是否选中“日”
     * @param isWeekRange 是否选中“周”
     */
    fun render(isDayRange: Boolean, isWeekRange: Boolean) {
        when {
            isWeekRange -> weekViewHelper.weekViewRender()
            else -> dayViewHelper.dayViewRender(isDayRange)
        }
    }

    /**
     * 左右箭头切换月份。
     *
     * @param offset -1 表示上一月，1 表示下一月
     */
    fun moveMonth(
        offset: Int,
        isDayRange: Boolean,
        isWeekRange: Boolean
    ) {
        when {
            isWeekRange -> weekViewHelper.weekViewMoveMonth(offset)
            isDayRange -> dayViewHelper.dayViewMoveMonth(offset, true)
        }
    }
}
