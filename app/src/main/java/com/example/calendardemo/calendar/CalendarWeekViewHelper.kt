package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarWeekAdapter
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockResponse
import com.example.calendardemo.data.CalendarMonthJson
import com.example.calendardemo.util.DateUtils
import com.google.gson.Gson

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

        /** type == "1" 表示该周的起始日期在上个月 */
        private const val TYPE_PREVIOUS_MONTH = "1"

        /** 模拟耗时请求：延迟 500ms 后再解析周数据 */
        private const val LOADING_DELAY_MS = 1000L

        /** 加载态占位行数量 */
        private const val LOADING_ROW_COUNT = 5

        /** 加载态日期占位文案 */
        private const val LOADING_DATE_TEXT = "--"
    }

    private lateinit var adapter: CalendarWeekAdapter

    private var months: List<CalendarMonthJson> = emptyList()

    /** 当前列表展示的月份，yyyy-MM */
    private var displayedMonth: String = ""

    /** 当前选中的周，取该周起始日期 yyyy-MM-dd */
    private var selectedDate: String = ""

    private var isDataLoaded = false

    /** 是否有正在进行的模拟请求，避免重复起线程 */
    private var isLoading = false

    /**
     * 初始化 Adapter，只调用一次。
     */
    fun weekViewSetup() {
        adapter = CalendarWeekAdapter(
            mutableListOf(),
            selectedDate
        ) { cell ->
            weekViewOnItemClick(cell)
        }
    }

    /**
     * 渲染周视图：隐藏星期表头，切换为单列列表。
     */
    fun weekViewRender() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        attachAdapter()

        if (!isDataLoaded) {
            // 首次进入：先渲染加载态，再异步模拟 500ms 的耗时请求
            weekViewShowLoading()
            weekViewLoadCalendarDataAsync()
            return
        }

        if (months.isEmpty() || selectedDate.isEmpty()) {
            weekViewShowHint("日历数据加载失败")
            return
        }

        weekViewRenderMonth()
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
     * 结果回到主线程刷新 UI，[isDataLoaded] 的语义保持不变。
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

                if (months.isEmpty() || selectedDate.isEmpty()) {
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
        if (months.isEmpty() || selectedDate.isEmpty()) {
            return
        }

        val currentMonth =
            displayedMonth.ifEmpty { DateUtils.monthOf(selectedDate) }
        val currentIndex =
            months.indexOfFirst { it.calendarDate == currentMonth }

        if (currentIndex < 0) {
            return
        }

        val targetIndex =
            (currentIndex + offset)
                .coerceIn(0, months.lastIndex)

        if (targetIndex == currentIndex) {
            return
        }

        // 切月后默认选中目标月的最后一条周数据
        val targetDate = months[targetIndex]
            .calendarCell.orEmpty()
            .lastOrNull()
            ?.date

        if (targetDate.isNullOrEmpty()) {
            return
        }

        selectedDate = targetDate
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
     * 一次性把 assets 里的周视图 JSON 读成 String，再交给 Gson 反序列化。
     */
    private fun weekViewFetchCalendarData() {
        val raw = try {
            context.assets.open(WEEK_CALENDAR_ASSET_FILE)
                .bufferedReader()
                .use { it.readText() }
        } catch (e: Exception) {
            null
        } ?: return

        val response = try {
            Gson().fromJson(raw, CalendarMockResponse::class.java)
        } catch (e: Exception) {
            null
        }

        val parsedMonths = response?.calendarList.orEmpty()
            .filter { !it.calendarDate.isNullOrEmpty() }
            .sortedBy { it.calendarDate }

        if (parsedMonths.isEmpty()) {
            return
        }

        isDataLoaded = true

        // 默认选中第一条 isCurrent == "1" 的数据
        val currentCell = parsedMonths.asSequence()
            .flatMap { it.calendarCell.orEmpty().asSequence() }
            .firstOrNull { it.isCurrent == "1" }

        val currentDate = currentCell?.date
        if (currentDate.isNullOrEmpty()) {
            return
        }

        months = parsedMonths
        selectedDate = currentDate
        displayedMonth = DateUtils.monthOf(currentDate)
    }

    /**
     * 渲染 displayedMonth 对应的周列表。
     */
    private fun weekViewRenderMonth() {
        val targetMonth = DateUtils.monthOf(selectedDate)
        val monthData =
            months.firstOrNull { it.calendarDate == targetMonth }

        if (monthData == null) {
            weekViewShowHint("暂无该月收益数据")
            return
        }

        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        val cells = monthData.calendarCell.orEmpty()

        // 选中的日期不在本月时，退回本月最后一条，保证始终有选中项
        if (cells.none { it.date == selectedDate }) {
            selectedDate = cells.lastOrNull()?.date ?: return
        }

        displayedMonth = targetMonth
        attachAdapter()
        adapter.setData(cells, selectedDate)

        tvDate.text = DateUtils.toChineseMonth(targetMonth)
        weekViewUpdateArrowState(targetMonth)
    }

    /**
     * 点击周条目：
     * - type == "1"：该周起始日在上个月，切换到上个月视图，并选中 displayDate 相同的那条；
     * - 其他：直接选中当前条目。
     */
    private fun weekViewOnItemClick(cell: CalendarCellJson) {
        val date = cell.date ?: return

        if (cell.type == TYPE_PREVIOUS_MONTH) {
            weekViewSelectSameWeekInPreviousMonth(cell)
            return
        }

        selectedDate = date
        weekViewRenderMonth()
    }

    private fun weekViewSelectSameWeekInPreviousMonth(
        cell: CalendarCellJson
    ) {
        val currentIndex =
            months.indexOfFirst { it.calendarDate == displayedMonth }

        if (currentIndex <= 0) {
            return
        }

        val displayDate = cell.displayDate.orEmpty()
        val previousMonth = months[currentIndex - 1]

        // 边界周在两个月的 calendarCell 里都存在，按 displayDate 匹配
        val targetDate = previousMonth.calendarCell.orEmpty()
            .firstOrNull { it.displayDate == displayDate }
            ?.date

        if (targetDate.isNullOrEmpty()) {
            return
        }

        selectedDate = targetDate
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
