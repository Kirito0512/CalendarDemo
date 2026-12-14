package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarMonthAdapter
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockResponse
import com.example.calendardemo.data.CalendarMonthJson
import com.google.gson.Gson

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

        private const val MONTH_COLUMNS = 3

        /** 模拟耗时请求：延迟 500ms 后再解析月数据 */
        private const val LOADING_DELAY_MS = 500L

        /** 加载态占位网格：4 列 x 3 行 */
        private const val LOADING_COLUMNS = 4
        private const val LOADING_ROW_COUNT = 3

        /** 加载态日期占位文案 */
        private const val LOADING_DATE_TEXT = "--"
    }

    private lateinit var adapter: CalendarMonthAdapter

    private var years: List<CalendarMonthJson> = emptyList()

    /** 当前展示的年份，yyyy */
    private var displayedYear: String = ""

    /** 当前选中的月份，yyyy-MM */
    private var selectedDate: String = ""

    private var isDataLoaded = false

    /** 是否有正在进行的模拟请求，避免重复起线程 */
    private var isLoading = false

    /**
     * 初始化 Adapter，只调用一次。
     */
    fun monthViewSetup() {
        adapter = CalendarMonthAdapter(
            mutableListOf(),
            selectedDate
        ) { cell ->
            monthViewOnItemClick(cell)
        }
    }

    /**
     * 渲染月视图：隐藏星期表头，切换为 3 列月份网格。
     */
    fun monthViewRender() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        attachAdapter(MONTH_COLUMNS)

        if (!isDataLoaded) {
            // 首次进入：先渲染加载态，再异步模拟 500ms 的耗时请求
            monthViewShowLoading()
            monthViewLoadCalendarDataAsync()
            return
        }

        if (years.isEmpty() || selectedDate.isEmpty()) {
            monthViewShowHint("日历数据加载失败")
            return
        }

        monthViewRenderYear()
    }

    /**
     * 月视图加载态：4 列 x 3 行空白占位格（每格 88dp），
     * 左右箭头不可点击，日期文案显示为 “--”。
     */
    private fun monthViewShowLoading() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        attachAdapter(LOADING_COLUMNS)

        tvDate.text = LOADING_DATE_TEXT
        monthViewSetArrowsEnabled(false, false)

        adapter.showLoading(LOADING_ROW_COUNT * LOADING_COLUMNS)
    }

    /**
     * 子线程延迟 [LOADING_DELAY_MS] 后再加载数据，模拟耗时请求；
     * 结果回到主线程刷新 UI，[isDataLoaded] 的语义保持不变。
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

                if (years.isEmpty() || selectedDate.isEmpty()) {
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
        if (years.isEmpty() || selectedDate.isEmpty()) {
            return
        }

        val currentYear =
            displayedYear.ifEmpty { selectedDate.take(4) }
        val currentIndex =
            years.indexOfFirst { it.calendarDate == currentYear }

        if (currentIndex < 0) {
            return
        }

        val targetIndex =
            (currentIndex + offset)
                .coerceIn(0, years.lastIndex)

        if (targetIndex == currentIndex) {
            return
        }

        // 切年默认选中目标年最后一个月
        val targetDate = years[targetIndex]
            .calendarCell.orEmpty()
            .lastOrNull()
            ?.date

        if (targetDate.isNullOrEmpty()) {
            return
        }

        selectedDate = targetDate
        monthViewRenderYear()
    }

    /**
     * 挂载 Adapter，并保证列数与当前模式一致
     * （加载态 4 列，正常月份 3 列）。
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
     * 一次性把 assets 里的月视图 JSON 读成 String，再交给 Gson 反序列化。
     */
    private fun monthViewFetchCalendarData() {
        val raw = try {
            context.assets.open(MONTH_CALENDAR_ASSET_FILE)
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

        val parsedYears = response?.calendarList.orEmpty()
            .filter { !it.calendarDate.isNullOrEmpty() }
            .sortedBy { it.calendarDate }

        if (parsedYears.isEmpty()) {
            return
        }

        isDataLoaded = true

        // 默认选中第一条 isCurrent == "1" 的数据
        val currentCell = parsedYears.asSequence()
            .flatMap { it.calendarCell.orEmpty().asSequence() }
            .firstOrNull { it.isCurrent == "1" }

        val currentDate = currentCell?.date
        if (currentDate.isNullOrEmpty()) {
            return
        }

        years = parsedYears
        selectedDate = currentDate
        displayedYear = currentDate.take(4)
    }

    /**
     * 渲染 displayedYear 对应的 12 个月网格。
     */
    private fun monthViewRenderYear() {
        val targetYear = selectedDate.take(4)
        val yearData =
            years.firstOrNull { it.calendarDate == targetYear }

        if (yearData == null) {
            monthViewShowHint("暂无该年收益数据")
            return
        }

        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        val cells = yearData.calendarCell.orEmpty()

        // 选中日期不在本年时，退回本年最后一个月，保证始终有选中项
        if (cells.none { it.date == selectedDate }) {
            selectedDate = cells.lastOrNull()?.date ?: return
        }

        displayedYear = targetYear
        attachAdapter(MONTH_COLUMNS)
        adapter.setData(cells, selectedDate)

        tvDate.text = "${targetYear}年"
        monthViewUpdateArrowState(targetYear)
    }

    /**
     * 点击月份：直接选中该月。
     */
    private fun monthViewOnItemClick(cell: CalendarCellJson) {
        val date = cell.date ?: return

        selectedDate = date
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
