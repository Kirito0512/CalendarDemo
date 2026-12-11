package com.example.calendardemo

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * 日历图的统一入口，按维度（日 / 周 / 月 / 年）持有对应的 ViewHelper。
 *
 * 目前只有“日”维度，实际逻辑都在 [CalendarDayViewHelper] 里，
 * 这里只负责创建并转发调用，后续新增维度时在这里扩展即可。
 */
class IncomeCalendarHelper(
    context: Context,
    container: View,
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
            container = container,
            tvDate = tvDate,
            weekHeader = weekHeader,
            recyclerView = recyclerView,
            hintView = hintView,
            btnPrev = btnPrev,
            btnNext = btnNext
        )

    /**
     * 初始化日视图的 RecyclerView 与 Adapter。
     */
    fun dayViewSetup() {
        dayViewHelper.dayViewSetup()
    }

    /**
     * 控制日历容器显隐。
     */
    fun dayViewSetVisible(visible: Boolean) {
        dayViewHelper.dayViewSetVisible(visible)
    }

    /**
     * 渲染日视图。
     *
     * @param isDayRange 当前是否选中“日”维度
     */
    fun dayViewRender(isDayRange: Boolean) {
        dayViewHelper.dayViewRender(isDayRange)
    }

    /**
     * 日视图切换上 / 下个月。
     *
     * @param offset -1 表示上一月，1 表示下一月
     * @param isDayRange 当前是否选中“日”维度
     */
    fun dayViewMoveMonth(offset: Int, isDayRange: Boolean) {
        dayViewHelper.dayViewMoveMonth(offset, isDayRange)
    }
}
