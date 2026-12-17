package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarWeekAdapter
import com.example.calendardemo.R
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockRepository
import com.example.calendardemo.data.CalendarMonthJson

/**
 * 日历图“按周”维度的全部逻辑：
 * 数据加载、周列表渲染、上下月切换、条目点击。
 *
 * 由 IncomeCalendarHelper 持有并转发调用，与日视图共用同一个 RecyclerView。
 */
class CalendarWeekViewHelper(
    private val context: Context,
    private val tvDate: TextView,
    private val weekHeader: View,
    private val recyclerView: RecyclerView,
    private val hintView: TextView,
    private val btnPrev: View,
    private val btnNext: View
) {

    companion object {
        private const val WEEK_CALENDAR_ASSET_FILE =
            "ecalendar_week_2026_mock.json"

        /**
         * type == "1" 该周起始日期在上个月，
         * type == "2" 属于当月，
         * type == "3" 该周结束日期在下个月（仍属于当月）。
         */
        private const val TYPE_PREVIOUS_MONTH = "1"
        private const val TYPE_CURRENT_MONTH = "2"
        private const val TYPE_NEXT_MONTH = "3"

        /** timeRangeType == "2" 表示当前周，timeRangeType == "3" 表示未来的周 */
        private const val TIME_RANGE_TYPE_CURRENT = "2"
        private const val TIME_RANGE_TYPE_FUTURE = "3"

        /** 模拟耗时请求：延迟 500ms 后再解析周数据 */
        private const val LOADING_DELAY_MS = 1000L

        /** 加载态占位行数量 */
        private const val LOADING_ROW_COUNT = 5

        /** 加载态日期占位文案 */
        private const val LOADING_DATE_TEXT = "--"
    }

    private lateinit var adapter: CalendarWeekAdapter

    private var months: List<CalendarMonthJson> = emptyList()

    /** 当前展示 / 选中的月份（calendarDate，yyyy-MM），用于在 [months] 里定位对应月份 */
    private var currentCalendarDate: String = ""

    /** 当前月份里选中周条目的下标，-1 表示没有选中 */
    private var selectedIndex: Int = -1

    /** 是否有正在进行的模拟请求，避免重复起线程 */
    private var isLoading = false

    /**
     * 初始化 Adapter，只调用一次。
     */
    fun weekViewSetup() {
        adapter = CalendarWeekAdapter(
            mutableListOf(),
            selectedIndex
        ) { cell, position ->
            weekViewOnItemClick(cell, position)
        }
    }

    /**
     * 获取当前周视图选中的周条目 date（YYYYMMDD-YYYYMMDD）。
     * 未选中、无数据或数据还在加载中时返回 null。
     */
    fun weekViewGetSelectedDate(): String? {
        val monthData =
            months.firstOrNull { it.calendarDate == currentCalendarDate }
                ?: return null
        val cells = monthData.calendarCells.orEmpty()
        return cells.getOrNull(selectedIndex)?.date
    }

    /**
     * 展示指定月份并选中指定周条目（从走势图切回日历图时用来定位）。
     * 先在 calendarList 中按 calendarDate 找月份，再在该月 calendarCells 中按 date 找条目。
     */
    fun weekViewSelectDate(calendarDate: String?, date: String) {
        val monthData =
            months.firstOrNull {
                !calendarDate.isNullOrEmpty() && it.calendarDate == calendarDate
            }
                ?: months.firstOrNull { month ->
                    month.calendarCells.orEmpty().any { it.date == date }
                }
                ?: return

        val cells = monthData.calendarCells.orEmpty()
        val targetIndex = cells.indexOfFirst { it.date == date }
        if (targetIndex < 0) {
            return
        }

        currentCalendarDate = monthData.calendarDate ?: currentCalendarDate
        selectedIndex = targetIndex
        weekViewRenderMonth()
    }

    /**
     * 渲染周视图：隐藏星期表头，切换为单列列表。
     */
    fun weekViewRender() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        attachAdapter()

        // 已有缓存时直接取数渲染，不再展示加载态
        if (CalendarMockRepository.hasCache(R.id.btnWeekRange)) {
            weekViewFetchCalendarData()
            if (months.isEmpty() || currentCalendarDate.isEmpty()) {
                weekViewShowHint("日历数据加载失败")
                return
            }
            weekViewRenderMonth()
            return
        }

        weekViewShowLoading()
        weekViewLoadCalendarDataAsync()
    }

    /**
     * 周视图加载态：固定 5 行空白占位行（每行 54dp），
     * 左右箭头不可点击，日期文案显示为 “--”。
     */
    private fun weekViewShowLoading() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE
        attachAdapter()

        tvDate.text = LOADING_DATE_TEXT
        weekViewSetArrowsEnabled(false, false)

        adapter.showLoading(LOADING_ROW_COUNT)
    }

    /**
     * 子线程延迟 [LOADING_DELAY_MS] 后再加载数据，模拟耗时请求；
     * 结果回到主线程刷新 UI。
     */
    private fun weekViewLoadCalendarDataAsync() {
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

            weekViewFetchCalendarData()
            isLoading = false

            recyclerView.post {
                // 期间已切到其他维度（Adapter 被替换）时不再刷新周视图
                if (recyclerView.adapter !== adapter) {
                    return@post
                }

                if (months.isEmpty() || currentCalendarDate.isEmpty()) {
                    weekViewShowHint("日历数据加载失败")
                    return@post
                }

                weekViewRenderMonth()
            }
        }.start()
    }

    /**
     * 切换到上一个月 / 下一个月。
     *
     * @param offset -1 表示上一月，1 表示下一月
     */
    fun weekViewMoveMonth(offset: Int) {
        if (months.isEmpty() || currentCalendarDate.isEmpty()) {
            return
        }

        val currentIndex =
            months.indexOfFirst {
                it.calendarDate == currentCalendarDate
            }

        if (currentIndex < 0) {
            return
        }

        val targetIndex =
            (currentIndex + offset)
                .coerceIn(0, months.lastIndex)

        if (targetIndex == currentIndex) {
            return
        }

        val targetMonth = months[targetIndex]
        val targetCalendarDate = targetMonth.calendarDate
        if (targetCalendarDate.isNullOrEmpty()) {
            return
        }

        // 切月后优先选中目标月 timeRangeType == "2"（当前周），找不到则默认选中最后一条
        val cells = targetMonth.calendarCells.orEmpty()
        val currentCellIndex =
            cells.indexOfFirst {
                it.timeRangeType == TIME_RANGE_TYPE_CURRENT
            }
        val targetCellIndex =
            if (currentCellIndex >= 0) currentCellIndex else cells.lastIndex
        if (targetCellIndex < 0) {
            return
        }

        currentCalendarDate = targetCalendarDate
        selectedIndex = targetCellIndex
        weekViewRenderMonth()
    }

    private fun attachAdapter() {
        if (!::adapter.isInitialized ||
            recyclerView.adapter === adapter
        ) {
            return
        }

        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null
    }

    /**
     * 从共用缓存中获取周视图 JSON 的反序列化结果，
     * 与走势图周视图共用同一份数据。
     */
    private fun weekViewFetchCalendarData() {
        val response = CalendarMockRepository.getResponse(
            context,
            R.id.btnWeekRange,
            WEEK_CALENDAR_ASSET_FILE
        ) ?: return

        val parsedMonths = response.calendarList.orEmpty()
            .filter { !it.calendarDate.isNullOrEmpty() }
            .sortedBy { it.calendarDate }

        if (parsedMonths.isEmpty()) {
            return
        }

        // 默认选中第一条 timeRangeType == "2"（当前周）：记录其所在月份 calendarDate 与下标，不依赖 cell.date
        val currentMonthData = parsedMonths.firstOrNull { month ->
            month.calendarCells.orEmpty().any {
                it.timeRangeType == TIME_RANGE_TYPE_CURRENT
            }
        }
        val currentCalendarDate = currentMonthData?.calendarDate
        val currentCellIndex = currentMonthData
            ?.calendarCells.orEmpty()
            .indexOfFirst { it.timeRangeType == TIME_RANGE_TYPE_CURRENT }

        if (currentCalendarDate.isNullOrEmpty() || currentCellIndex < 0) {
            return
        }

        months = parsedMonths
        this.currentCalendarDate = currentCalendarDate
        selectedIndex = currentCellIndex
    }

    /**
     * 渲染 currentCalendarDate 对应的周列表。
     */
    private fun weekViewRenderMonth() {
        val targetMonth = currentCalendarDate
        val monthData =
            months.firstOrNull { it.calendarDate == targetMonth }

        if (monthData == null) {
            weekViewShowHint("暂无该月收益数据")
            return
        }

        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        val cells = monthData.calendarCells.orEmpty()
        if (cells.isEmpty()) {
            weekViewShowHint("暂无该月收益数据")
            return
        }

        // 选中下标不在范围内时，退回本月最后一条，保证始终有选中项
        if (selectedIndex !in cells.indices) {
            selectedIndex = cells.lastIndex
        }

        attachAdapter()
        adapter.setData(cells, selectedIndex)

        // 顶部日期直接展示对应月份的 calendarDate
        tvDate.text = targetMonth
        weekViewUpdateArrowState(targetMonth)
    }

    /**
     * 点击周条目：
     * - timeRangeType == "3"：未来的周，不可选中；
     * - type == "1"：该周起始日在上个月，切换到上个月视图，并选中 displayDate 相同的那条；
     * - 其他：直接选中当前条目。
     */
    private fun weekViewOnItemClick(cell: CalendarCellJson, position: Int) {
        // 未来的周不可选中
        if (cell.timeRangeType == TIME_RANGE_TYPE_FUTURE) {
            return
        }

        if (cell.type == TYPE_PREVIOUS_MONTH) {
            weekViewSelectSameWeekInPreviousMonth(cell)
            return
        }

        selectedIndex = position
        weekViewRenderMonth()
    }

    private fun weekViewSelectSameWeekInPreviousMonth(
        cell: CalendarCellJson
    ) {
        val currentIndex =
            months.indexOfFirst {
                it.calendarDate == currentCalendarDate
            }

        if (currentIndex <= 0) {
            return
        }

        val displayDate = cell.displayDate.orEmpty()
        val previousMonth = months[currentIndex - 1]
        val targetCalendarDate = previousMonth.calendarDate
        if (targetCalendarDate.isNullOrEmpty()) {
            return
        }

        // 边界周在两个月的 calendarCells 里都存在，按 displayDate 匹配；
        // 只在上月自己的周里找（当月周 type "2"，或跨到下个月的周 type "3"），避免命中补位周
        val targetIndex = previousMonth.calendarCells.orEmpty()
            .indexOfFirst {
                it.displayDate == displayDate &&
                        (it.type == TYPE_CURRENT_MONTH ||
                                it.type == TYPE_NEXT_MONTH)
            }
        if (targetIndex < 0) {
            return
        }

        currentCalendarDate = targetCalendarDate
        selectedIndex = targetIndex
        weekViewRenderMonth()
    }

    private fun weekViewUpdateArrowState(month: String) {
        val index =
            months.indexOfFirst { it.calendarDate == month }

        val canGoPrev = index > 0
        val canGoNext =
            index >= 0 && index < months.lastIndex

        weekViewSetArrowsEnabled(canGoPrev, canGoNext)
    }

    private fun weekViewSetArrowsEnabled(
        canGoPrev: Boolean,
        canGoNext: Boolean
    ) {
        btnPrev.isEnabled = canGoPrev
        btnPrev.isClickable = canGoPrev
        btnNext.isEnabled = canGoNext
        btnNext.isClickable = canGoNext
    }

    /**
     * 隐藏列表并展示提示文案。
     */
    private fun weekViewShowHint(text: String) {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.GONE
        hintView.visibility = View.VISIBLE
        hintView.text = text
        weekViewSetArrowsEnabled(false, false)
    }
}
