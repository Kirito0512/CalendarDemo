package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarGridAdapter
import com.example.calendardemo.R
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockRepository
import com.example.calendardemo.data.CalendarMockResponse
import com.example.calendardemo.data.CalendarMonthJson
import com.google.gson.Gson

/**
 * 日历图“按日”维度的全部逻辑：
 * 容器显隐、数据加载、月份渲染、上下月切换、格子点击、箭头状态。
 *
 * 由 IncomeCalendarHelper 持有并转发调用。
 */
class CalendarDayViewHelper(
    private val context: Context,
    private val tvDate: TextView,
    private val weekHeader: View,
    private val recyclerView: RecyclerView,
    private val hintView: TextView,
    private val btnPrev: View,
    private val btnNext: View
) {

    companion object {
        private const val CALENDAR_ASSET_FILE = "calendar_2026_mock.json"

        /** 向左翻到最早月份时，再加载的更早一年数据 */
        private const val MORE_CALENDAR_ASSET_FILE = "calendar_2025_mock.json"
        private const val CALENDAR_COLUMNS = 7

        /**
         * type == "2" 本月日期，type == "1" 上月补位，type == "3" 下月补位；
         * timeRangeType == "2" 表示当前日期，timeRangeType == "3" 表示本月未来日期。
         */
        private const val TYPE_CURRENT_MONTH = "2"
        private const val TYPE_PREVIOUS_MONTH = "1"
        private const val TYPE_NEXT_MONTH = "3"

        /** timeRangeType == "2" 表示当前日期 */
        private const val TIME_RANGE_TYPE_CURRENT = "2"

        /** 模拟耗时请求：延迟 500ms 后再解析日历数据 */
        private const val LOADING_DELAY_MS = 1000L

        /** 加载态占位格子行数（7 列 x 5 行） */
        private const val LOADING_ROW_COUNT = 5

        /** 加载态日期占位文案 */
        private const val LOADING_DATE_TEXT = "--"

        /** JSON 里 isLastPage == "F" 表示还有下一页（更早月份）可加载 */
        private const val FLAG_CAN_LOAD_MORE_DATA = "F"
    }

    private lateinit var adapter: CalendarGridAdapter

    private var months: List<CalendarMonthJson> = emptyList()

    /** 当前展示 / 选中的月份（yyyy-MM），用于在 [months] 里定位对应月份 */
    private var currentCalendarDate: String = ""

    /** 当前月份里选中格子的下标，-1 表示没有选中 */
    private var selectedCellIndex: Int = -1

    /** 是否有正在进行的模拟请求，避免重复起线程 */
    private var isLoading = false

    /** 最近一次加载的 JSON 里的 isLastPage 值："F" 表示还有更早数据可加载，"T" / null 表示没有 */
    private var isLastPage: String? = null

    /** 当前是否还可以加载更早的月份 */
    private val canLoadMoreData: Boolean
        get() = isLastPage == FLAG_CAN_LOAD_MORE_DATA

    /** 是否正在加载更早一年的数据 */
    private var isLoadingMoreData = false

    /**
     * 初始化 RecyclerView 与 Adapter，只调用一次。
     */
    fun dayViewSetup() {
        adapter = CalendarGridAdapter(
            mutableListOf(),
            selectedCellIndex
        ) { cell, position ->
            dayViewOnCellClick(cell, position)
        }

        dayViewAttachAdapter()
    }

    /**
     * 日视图与周视图共用同一个 RecyclerView，渲染前需要把自己的
     * LayoutManager / Adapter 重新挂回去。
     */
    private fun dayViewAttachAdapter() {
        if (!::adapter.isInitialized) {
            return
        }

        if (recyclerView.adapter !== adapter) {
            recyclerView.layoutManager =
                GridLayoutManager(context, CALENDAR_COLUMNS)
            recyclerView.adapter = adapter
            recyclerView.itemAnimator = null
        }
    }

    /**
     * 从日历图切换到走势图，获取当前date值，用于查找走势图选中的index
     * 获取当前日历图上选中的格子日期（yyyy-MM-dd）。
     * 未选中、无数据或数据还在加载中时返回 null。
     */
    fun dayViewGetSelectedDate(): String? {
        val monthData =
            months.firstOrNull { it.calendarDate == currentCalendarDate }
                ?: return null
        val cells = monthData.calendarCells.orEmpty()
        return cells.getOrNull(selectedCellIndex)?.date
    }

    /**
     * 走势图切换到日历图，用于查找当前的对应的日期
     * 展示指定月份并选中指定日期（从走势图切回日历图时用来定位）。
     * 先在 calendarList 中按 calendarDate 找月份，再在该月 calendarCells 中按 date 找格子。
     */
    fun dayViewSelectDate(calendarDate: String?, date: String) {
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
        selectedCellIndex = targetIndex
        dayViewRenderMonth()
    }

    /**
     * 渲染日历页。
     *
     * @param isDayRange 当前是否选中“日”维度，false 时只展示“暂未开放”提示
     */
    fun dayViewRender(isDayRange: Boolean) {
        if (!isDayRange) {
            dayViewShowHint("按年的日历图暂未开放")
            tvDate.text = currentCalendarDate
            return
        }

        weekHeader.visibility = View.VISIBLE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE
        dayViewAttachAdapter()

        // 已有缓存时直接取数渲染，不再展示加载态
        if (CalendarMockRepository.hasCache(R.id.btnDayRange)) {
            dayViewFetchCalendarData()
            if (months.isEmpty() || currentCalendarDate.isEmpty()) {
                dayViewShowHint("日历数据加载失败")
                return
            }
            dayViewRenderMonth()
            return
        }

        dayViewShowLoading()
        dayViewLoadCalendarDataAsync()
    }

    /**
     * 日视图加载态：7 列 x 5 行空白占位格子（尺寸与正常格子一致），
     * 左右箭头不可点击，日期文案显示为 “--”。
     */
    private fun dayViewShowLoading() {
        weekHeader.visibility = View.VISIBLE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE
        dayViewAttachAdapter()

        tvDate.text = LOADING_DATE_TEXT
        dayViewSetArrowsEnabled(false, false)

        val cellCount = LOADING_ROW_COUNT * CALENDAR_COLUMNS
        adapter.showLoading(cellCount)
    }

    /**
     * 子线程延迟 [LOADING_DELAY_MS] 后再加载数据，模拟耗时请求；
     * 结果回到主线程刷新 UI。
     */
    private fun dayViewLoadCalendarDataAsync() {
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

            dayViewFetchCalendarData()
            isLoading = false

            recyclerView.post {
                // 期间已切到其他维度（Adapter 被替换）时不再刷新日视图
                if (recyclerView.adapter !== adapter) {
                    return@post
                }

                if (months.isEmpty() || currentCalendarDate.isEmpty()) {
                    dayViewShowHint("日历数据加载失败")
                    return@post
                }

                dayViewRenderMonth()
            }
        }.start()
    }

    /**
     * 切换到上一个月 / 下一个月。
     *
     * @param offset -1 表示上一月，1 表示下一月
     * @param isDayRange 当前是否选中“日”维度
     */
    fun dayViewMoveMonth(offset: Int, isDayRange: Boolean) {
        if (!isDayRange ||
            months.isEmpty() ||
            currentCalendarDate.isEmpty()
        ) {
            return
        }
        // 查找当前月份对应的index
        val currentIndex =
            months.indexOfFirst {
                it.calendarDate == currentCalendarDate
            }

        if (currentIndex < 0) {
            return
        }

        // 已翻到最早月份（当前网格所属的第一个月）仍点击左箭头：
        // 触发加载更早一年（2025）的数据，加载期间左箭头不可点击
        if (offset < 0 && currentIndex == 0) {
            if (canLoadMoreData && !isLoadingMoreData) {
                dayViewLoadMoreDataAsync()
            }
            return
        }

        // 查找要跳转的月份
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

        // 目标月默认选中：优先 timeRangeType == "2"（当前日期）的格子
        val cells = targetMonth.calendarCells.orEmpty()
        val currentCellIndex =
            cells.indexOfFirst {
                it.timeRangeType == TIME_RANGE_TYPE_CURRENT
            }
        val targetCellIndex =
            if (currentCellIndex >= 0) {
                currentCellIndex
            } else {
                // 没有的话再取最后一个本月日（type == "2"）
                cells.indexOfLast { it.type == TYPE_CURRENT_MONTH }
            }

        // 目标月没有可选中格子时，保持当前状态不变
        if (targetCellIndex < 0) {
            return
        }

        currentCalendarDate = targetCalendarDate
        selectedCellIndex = targetCellIndex
        dayViewRenderMonth()
    }

    /**
     * 从共用缓存中获取 calendar_2026_mock.json 的反序列化结果，
     * 与走势图日视图共用同一份数据，避免来回切换时重复读取文件。
     */
    private fun dayViewFetchCalendarData() {
        val response = CalendarMockRepository.getResponse(
            context,
            R.id.btnDayRange,
            CALENDAR_ASSET_FILE
        ) ?: return

        val parsedMonths = response.calendarList.orEmpty()
            .filter { !it.calendarDate.isNullOrEmpty() }
            .sortedBy { it.calendarDate }

        if (parsedMonths.isEmpty()) {
            return
        }

        // 避免反复读取 assets，成功后不再重试
        // 取第一条 timeRangeType == "2"（当前日期）的格子所在月份作为默认展示月份，并选中该格子；
        // 全程不依赖 cell.date，月份直接记录 calendarDate
        val currentMonth = parsedMonths.firstOrNull { month ->
            month.calendarCells.orEmpty().any {
                it.timeRangeType == TIME_RANGE_TYPE_CURRENT
            }
        }
        val currentCalendarDate = currentMonth?.calendarDate
        val currentCellIndex = currentMonth?.calendarCells.orEmpty()
            .indexOfFirst { it.timeRangeType == TIME_RANGE_TYPE_CURRENT }

        if (currentCalendarDate.isNullOrEmpty() || currentCellIndex < 0) {
            // 没有 timeRangeType 数据则不展示日历内容
            return
        }

        months = parsedMonths
        this.currentCalendarDate = currentCalendarDate
        selectedCellIndex = currentCellIndex
        // 记录当前 JSON 的 isLastPage，决定后续是否还能加载更早数据
        isLastPage = response.isLastPage
    }

    /**
     * 子线程延迟 [LOADING_DELAY_MS] 后加载更早一年（2025）的数据；
     * 加载期间左箭头不可点击，完成后按新数据恢复箭头状态。
     */
    private fun dayViewLoadMoreDataAsync() {
        if (isLoadingMoreData || !canLoadMoreData) {
            return
        }

        isLoadingMoreData = true
        // 加载中：左箭头不可点击
        dayViewUpdateArrowState(currentCalendarDate)

        Thread {
            try {
                Thread.sleep(LOADING_DELAY_MS)
            } catch (e: InterruptedException) {
                isLoadingMoreData = false
                return@Thread
            }

            dayViewFetchMoreData()

            recyclerView.post {
                isLoadingMoreData = false

                // 期间已切到其他维度（Adapter 被替换）时不覆盖共用箭头状态
                if (recyclerView.adapter !== adapter) {
                    return@post
                }

                dayViewUpdateArrowState(currentCalendarDate)
            }
        }.start()
    }

    /**
     * 直接读取 calendar_2025_mock.json 并反序列化，把更早一年的月份合并进 [months]。
     * 该文件只用于日视图翻页，不与走势图共用缓存。
     */
    private fun dayViewFetchMoreData() {
        val raw = try {
            context.assets.open(MORE_CALENDAR_ASSET_FILE)
                .bufferedReader()
                .use { it.readText() }
        } catch (e: Exception) {
            null
        } ?: return

        val response = try {
            Gson().fromJson(raw, CalendarMockResponse::class.java)
        } catch (e: Exception) {
            null
        } ?: return

        val parsedMonths = response.calendarList.orEmpty()
            .filter { !it.calendarDate.isNullOrEmpty() }
            .sortedBy { it.calendarDate }

        if (parsedMonths.isEmpty()) {
            return
        }

        months = (parsedMonths + months)
            .distinctBy { it.calendarDate }
            .sortedBy { it.calendarDate }

        // 以新一页的 isLastPage 为准："T" / null 表示没有更早数据了
        isLastPage = response.isLastPage
    }

    /**
     * 渲染 currentCalendarDate 对应月份的数据。
     */
    private fun dayViewRenderMonth() {
        val targetMonth = currentCalendarDate
        val monthData =
            months.firstOrNull { it.calendarDate == targetMonth }

        if (monthData == null) {
            dayViewShowHint("暂无该月收益数据")
            return
        }

        weekHeader.visibility = View.VISIBLE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        val cells = monthData.calendarCells.orEmpty()

        adapter.setData(cells, selectedCellIndex)

        // 顶部日期直接展示对应月份的 calendarDate
        tvDate.text = targetMonth

        dayViewUpdateArrowState(targetMonth)
    }

    /**
     * 点击日历日视图 item。
     *
     * 点击补位日（type "1" / "3"）时跳到对应月份并选中同一日号；
     * 目标月份还没加载则忽略。同一个月内则直接切换选中格子。
     */
    private fun dayViewOnCellClick(cell: CalendarCellJson, position: Int) {
        val currentIndex =
            months.indexOfFirst {
                it.calendarDate == currentCalendarDate
            }
        if (currentIndex < 0) {
            return
        }

        // type "1" 属于上个月，type "3" 属于下个月，type "2" 属于当前月
        val targetMonthIndex = when (cell.type) {
            TYPE_PREVIOUS_MONTH -> currentIndex - 1
            TYPE_NEXT_MONTH -> currentIndex + 1
            else -> currentIndex
        }

        if (targetMonthIndex !in months.indices) {
            // 目标月份尚未加载，不跳转
            return
        }

        if (targetMonthIndex == currentIndex) {
            // 同一个月：直接切换选中格子
            selectedCellIndex = position
            dayViewRenderMonth()
            return
        }

        val targetMonth = months[targetMonthIndex]
        val targetCalendarDate = targetMonth.calendarDate
        if (targetCalendarDate.isNullOrEmpty()) {
            return
        }

        // 在目标月里找到同一个日号（displayDate）的本月格子 & 并且type为2是本月的日期
        val targetCellIndex = targetMonth.calendarCells.orEmpty()
            .indexOfFirst {
                it.displayDate == cell.displayDate && (it.type == TYPE_CURRENT_MONTH)
            }

        if (targetCellIndex < 0) {
            return
        }

        currentCalendarDate = targetCalendarDate
        selectedCellIndex = targetCellIndex
        dayViewRenderMonth()
    }

    private fun dayViewUpdateArrowState(month: String) {
        val index =
            months.indexOfFirst { it.calendarDate == month }

        // 最早月份：左箭头仍可点击以触发加载更早的数据；
        // 最早月份：isLastPage == "F" 且未在加载中时可点击（用于触发加载更早数据）；
        // 加载中或已没有更早数据（"T" / null）则不可点击
        val canGoPrev = index > 0 ||
                (index == 0 &&
                        canLoadMoreData &&
                        !isLoadingMoreData)

        val canGoNext =
            index >= 0 && index < months.lastIndex

        dayViewSetArrowsEnabled(canGoPrev, canGoNext)
    }

    private fun dayViewSetArrowsEnabled(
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
    private fun dayViewShowHint(text: String) {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.GONE
        hintView.visibility = View.VISIBLE
        hintView.text = text
        dayViewSetArrowsEnabled(false, false)
    }
}
