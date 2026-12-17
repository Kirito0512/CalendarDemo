package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarMonthAdapter
import com.example.calendardemo.R
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockRepository
import com.example.calendardemo.data.CalendarMonthJson

/**
 * 日历图“按月”维度的全部逻辑：
 * 数据加载、月份网格渲染、上下年切换、条目点击。
 *
 * 数据源按年分组（calendarDate = 年份），每组 12 个月。
 * 由 IncomeCalendarHelper 持有并转发调用，与日 / 周视图共用同一个 RecyclerView。
 */
class CalendarMonthViewHelper(
    private val context: Context,
    private val tvDate: TextView,
    private val weekHeader: View,
    private val recyclerView: RecyclerView,
    private val hintView: TextView,
    private val btnPrev: View,
    private val btnNext: View
) {

    companion object {
        private const val MONTH_CALENDAR_ASSET_FILE =
            "ecalendar_month_2021_2026_mock.json"

        /** 月份网格：4 列 x 3 行 */
        private const val MONTH_COLUMNS = 4

        /** 模拟耗时请求：延迟 500ms 后再解析月数据 */
        private const val LOADING_DELAY_MS = 500L

        /** 加载态占位网格行数（列数同 MONTH_COLUMNS） */
        private const val LOADING_ROW_COUNT = 3

        /** 加载态日期占位文案 */
        private const val LOADING_DATE_TEXT = "--"

        /** timeRangeType == "2" 表示当前月份，timeRangeType == "3" 表示未来的月份 */
        private const val TIME_RANGE_TYPE_CURRENT = "2"
        private const val TIME_RANGE_TYPE_FUTURE = "3"
    }

    private lateinit var adapter: CalendarMonthAdapter

    private var years: List<CalendarMonthJson> = emptyList()

    /** 当前展示的年份，yyyy */
    private var displayedYear: String = ""

    /** 当前年份里选中月份条目的下标，-1 表示没有选中 */
    private var selectedIndex: Int = -1

    /** 是否有正在进行的模拟请求，避免重复起线程 */
    private var isLoading = false

    /**
     * 初始化 Adapter，只调用一次。
     */
    fun monthViewSetup() {
        adapter = CalendarMonthAdapter(
            mutableListOf(),
            selectedIndex
        ) { cell, position ->
            monthViewOnItemClick(cell, position)
        }
    }

    /**
     * 获取当前月视图选中的月份条目 date（yyyy-MM）。
     * 未选中、无数据或数据还在加载中时返回 null。
     */
    fun monthViewGetSelectedDate(): String? {
        val yearData =
            years.firstOrNull { it.calendarDate == displayedYear }
                ?: return null
        val cells = yearData.calendarCells.orEmpty()
        return cells.getOrNull(selectedIndex)?.date
    }

    /**
     * 展示指定年份并选中指定月份条目（从走势图切回日历图时用来定位）。
     * 先在 calendarList 中按 calendarDate 找年份，再在该年 calendarCells 中按 date 找月份。
     */
    fun monthViewSelectDate(calendarDate: String?, date: String) {
        val yearData =
            years.firstOrNull {
                !calendarDate.isNullOrEmpty() && it.calendarDate == calendarDate
            }
                ?: years.firstOrNull { year ->
                    year.calendarCells.orEmpty().any { it.date == date }
                }
                ?: return

        val cells = yearData.calendarCells.orEmpty()
        val targetIndex = cells.indexOfFirst { it.date == date }
        if (targetIndex < 0) {
            return
        }

        displayedYear = yearData.calendarDate ?: displayedYear
        selectedIndex = targetIndex
        monthViewRenderYear()
    }

    /**
     * 渲染月视图：隐藏星期表头，切换为 4 列月份网格。
     */
    fun monthViewRender() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        attachAdapter(MONTH_COLUMNS)

        // 已有缓存时直接取数渲染，不再展示加载态
        if (CalendarMockRepository.hasCache(R.id.btnMonthRange)) {
            monthViewFetchCalendarData()
            if (years.isEmpty() || displayedYear.isEmpty()) {
                monthViewShowHint("日历数据加载失败")
                return
            }
            monthViewRenderYear()
            return
        }

        monthViewShowLoading()
        monthViewLoadCalendarDataAsync()
    }

    /**
     * 月视图加载态：4 列 x 3 行空白占位格（每格 88dp），
     * 左右箭头不可点击，日期文案显示为 “--”。
     */
    private fun monthViewShowLoading() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        attachAdapter(MONTH_COLUMNS)

        tvDate.text = LOADING_DATE_TEXT
        monthViewSetArrowsEnabled(false, false)

        adapter.showLoading(LOADING_ROW_COUNT * MONTH_COLUMNS)
    }

    /**
     * 子线程延迟 [LOADING_DELAY_MS] 后再加载数据，模拟耗时请求；
     * 结果回到主线程刷新 UI。
     */
    private fun monthViewLoadCalendarDataAsync() {
        if (isLoading) {
            return
        }
        isLoading = true

        Thread {
            try {
                Thread.sleep(LOADING_DELAY_MS)
            } catch (e: InterruptedException) {
                isLoading = false
                return@Thread
            }

            monthViewFetchCalendarData()
            isLoading = false

            recyclerView.post {
                // 期间已切到其他维度（Adapter 被替换）时不再刷新月视图
                if (recyclerView.adapter !== adapter) {
                    return@post
                }

                if (years.isEmpty() || displayedYear.isEmpty()) {
                    monthViewShowHint("日历数据加载失败")
                    return@post
                }

                monthViewRenderYear()
            }
        }.start()
    }

    /**
     * 切换上一年 / 下一年。
     *
     * @param offset -1 表示上一年，1 表示下一年
     */
    fun monthViewMoveYear(offset: Int) {
        if (years.isEmpty() || displayedYear.isEmpty()) {
            return
        }

        val currentIndex =
            years.indexOfFirst { it.calendarDate == displayedYear }

        if (currentIndex < 0) {
            return
        }

        val targetIndex =
            (currentIndex + offset)
                .coerceIn(0, years.lastIndex)

        if (targetIndex == currentIndex) {
            return
        }

        val targetYear = years[targetIndex]
        val targetCalendarDate = targetYear.calendarDate
        if (targetCalendarDate.isNullOrEmpty()) {
            return
        }

        // 切年默认优先选中第一个 timeRangeType == "2"（当前月份），找不到则选中最后一个月
        val cells = targetYear.calendarCells.orEmpty()
        val currentCellIndex =
            cells.indexOfFirst {
                it.timeRangeType == TIME_RANGE_TYPE_CURRENT
            }
        val targetCellIndex =
            if (currentCellIndex >= 0) currentCellIndex else cells.lastIndex
        if (targetCellIndex < 0) {
            return
        }

        displayedYear = targetCalendarDate
        selectedIndex = targetCellIndex
        monthViewRenderYear()
    }

    /**
     * 挂载 Adapter，并保证网格列数正确。
     */
    private fun attachAdapter(columns: Int) {
        if (!::adapter.isInitialized) {
            return
        }

        ensureLayoutManager(columns)

        if (recyclerView.adapter !== adapter) {
            recyclerView.adapter = adapter
            recyclerView.itemAnimator = null
        }
    }

    private fun ensureLayoutManager(columns: Int) {
        val current =
            recyclerView.layoutManager as? GridLayoutManager

        if (current != null && current.spanCount == columns) {
            return
        }

        recyclerView.layoutManager =
            GridLayoutManager(context, columns)
    }

    /**
     * 从共用缓存中获取月视图 JSON 的反序列化结果，
     * 与走势图月视图共用同一份数据。
     */
    private fun monthViewFetchCalendarData() {
        val response = CalendarMockRepository.getResponse(
            context,
            R.id.btnMonthRange,
            MONTH_CALENDAR_ASSET_FILE
        ) ?: return

        val parsedYears = response.calendarList.orEmpty()
            .filter { !it.calendarDate.isNullOrEmpty() }
            .sortedBy { it.calendarDate }

        if (parsedYears.isEmpty()) {
            return
        }

        // 默认选中第一条 timeRangeType == "2"（当前月份）：记录其所在年份与下标，不依赖 cell.date
        val currentYearData = parsedYears.firstOrNull { year ->
            year.calendarCells.orEmpty().any {
                it.timeRangeType == TIME_RANGE_TYPE_CURRENT
            }
        }
        val currentCalendarDate = currentYearData?.calendarDate
        val currentCellIndex = currentYearData
            ?.calendarCells.orEmpty()
            .indexOfFirst { it.timeRangeType == TIME_RANGE_TYPE_CURRENT }

        if (currentCalendarDate.isNullOrEmpty() || currentCellIndex < 0) {
            return
        }

        years = parsedYears
        displayedYear = currentCalendarDate
        selectedIndex = currentCellIndex
    }

    /**
     * 渲染 displayedYear 对应的 12 个月网格。
     */
    private fun monthViewRenderYear() {
        val yearData =
            years.firstOrNull { it.calendarDate == displayedYear }

        if (yearData == null) {
            monthViewShowHint("暂无该年收益数据")
            return
        }

        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        val cells = yearData.calendarCells.orEmpty()
        if (cells.isEmpty()) {
            monthViewShowHint("暂无该年收益数据")
            return
        }

        // 选中下标不在范围内时，退回本年最后一个月，保证始终有选中项
        if (selectedIndex !in cells.indices) {
            selectedIndex = cells.lastIndex
        }

        attachAdapter(MONTH_COLUMNS)
        adapter.setData(cells, selectedIndex)

        tvDate.text = displayedYear
        monthViewUpdateArrowState(displayedYear)
    }

    /**
     * 点击月份：
     * - timeRangeType == "3"：未来的月份，不可选中；
     * - 其他：直接选中该月。
     */
    private fun monthViewOnItemClick(cell: CalendarCellJson, position: Int) {
        // 未来的月份不可选中
        if (cell.timeRangeType == TIME_RANGE_TYPE_FUTURE) {
            return
        }

        selectedIndex = position
        monthViewRenderYear()
    }

    private fun monthViewUpdateArrowState(year: String) {
        val index =
            years.indexOfFirst { it.calendarDate == year }

        val canGoPrev = index > 0
        val canGoNext =
            index >= 0 && index < years.lastIndex

        monthViewSetArrowsEnabled(canGoPrev, canGoNext)
    }

    private fun monthViewSetArrowsEnabled(
        canGoPrev: Boolean,
        canGoNext: Boolean
    ) {
        btnPrev.isEnabled = canGoPrev
        btnPrev.isClickable = canGoPrev
        btnNext.isEnabled = canGoNext
        btnNext.isClickable = canGoNext
    }

    /**
     * 隐藏网格并展示提示文案。
     */
    private fun monthViewShowHint(text: String) {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.GONE
        hintView.visibility = View.VISIBLE
        hintView.text = text
        monthViewSetArrowsEnabled(false, false)
    }
}
