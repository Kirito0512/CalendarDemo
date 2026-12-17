package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarYearAdapter
import com.example.calendardemo.R
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockRepository
import com.example.calendardemo.view.GridSpacingItemDecoration

/**
 * 日历图“按年”维度的全部逻辑：
 * 数据加载、年份网格渲染、条目点击。
 *
 * 年视图一次性展示全部年份，不支持左右切换，
 * 与日 / 周 / 月视图共用同一个 RecyclerView。
 */
class CalendarYearViewHelper(
    private val context: Context,
    private val weekHeader: View,
    private val recyclerView: RecyclerView,
    private val hintView: TextView,
    private val btnPrev: View,
    private val btnNext: View
) {

    companion object {
        private const val YEAR_CALENDAR_ASSET_FILE =
            "ecalendar_year_mock.json"

        private const val YEAR_COLUMNS = 2

        /** 模拟耗时请求：延迟 500ms 后再解析年数据 */
        private const val LOADING_DELAY_MS = 500L

        /** 加载态占位网格：2 列 x 3 行 */
        private const val LOADING_ROW_COUNT = 3

        /** 格子之间的间距：左右 10dp，上下 10dp（首尾不留额外留白） */
        private const val ITEM_HORIZONTAL_GAP_DP = 10f
        private const val ITEM_VERTICAL_GAP_DP = 10f

        /** timeRangeType == "2" 表示当前年份 */
        private const val TIME_RANGE_TYPE_CURRENT = "2"
    }

    private lateinit var adapter: CalendarYearAdapter

    /** 年视图专用的等距装饰（仅 2 列网格生效） */
    private val spacingDecoration: GridSpacingItemDecoration by lazy {
        val density = context.resources.displayMetrics.density
        GridSpacingItemDecoration(
            spanCount = YEAR_COLUMNS,
            horizontalGapPx =
                (ITEM_HORIZONTAL_GAP_DP * density).toInt(),
            verticalGapPx =
                (ITEM_VERTICAL_GAP_DP * density).toInt()
        )
    }

    private var years: List<CalendarCellJson> = emptyList()

    /** 当前选中的年份条目下标，-1 表示没有选中 */
    private var selectedIndex: Int = -1

    /** 是否有正在进行的模拟请求，避免重复起线程 */
    private var isLoading = false

    /**
     * 初始化 Adapter，只调用一次。
     */
    fun yearViewSetup() {
        adapter = CalendarYearAdapter(
            mutableListOf(),
            selectedIndex
        ) { cell, position ->
            yearViewOnItemClick(cell, position)
        }
    }

    /**
     * 获取当前年视图选中的年份条目 date（yyyy）。
     * 未选中、无数据或数据还在加载中时返回 null。
     */
    fun yearViewGetSelectedDate(): String? {
        return years.getOrNull(selectedIndex)?.date
    }

    /**
     * 在 calendarList 的 calendarCells 中按 date 查找并选中对应年份条目
     * （从走势图切回日历图时用来定位）。
     */
    fun yearViewSelectDate(date: String) {
        val targetIndex = years.indexOfFirst { it.date == date }
        if (targetIndex < 0) {
            return
        }

        selectedIndex = targetIndex
        adapter.setData(years, selectedIndex)
    }

    /**
     * 渲染年视图：隐藏星期表头，切换为 3 列年份网格。
     */
    fun yearViewRender() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        // 年视图不支持左右切换，箭头保持禁用
        yearViewSetArrowsEnabled(false, false)

        attachAdapter()

        // 已有缓存时直接取数渲染，不再展示加载态
        if (CalendarMockRepository.hasCache(R.id.btnYearRange)) {
            yearViewFetchCalendarData()
            if (years.isEmpty() || selectedIndex !in years.indices) {
                yearViewShowHint("日历数据加载失败")
                return
            }
            adapter.setData(years, selectedIndex)
            return
        }

        yearViewShowLoading()
        yearViewLoadCalendarDataAsync()
    }

    /**
     * 年视图加载态：3 列 x 3 行空白占位格（每格 110dp），不可点击。
     * 年视图本身隐藏了日期 / 箭头区域，这里只负责网格。
     */
    private fun yearViewShowLoading() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        yearViewSetArrowsEnabled(false, false)
        attachAdapter()

        adapter.showLoading(LOADING_ROW_COUNT * YEAR_COLUMNS)
    }

    /**
     * 子线程延迟 [LOADING_DELAY_MS] 后再加载数据，模拟耗时请求；
     * 结果回到主线程刷新 UI。
     */
    private fun yearViewLoadCalendarDataAsync() {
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

            yearViewFetchCalendarData()
            isLoading = false

            recyclerView.post {
                // 期间已切到其他维度（Adapter 被替换）时不再刷新年视图
                if (recyclerView.adapter !== adapter) {
                    return@post
                }

                if (years.isEmpty() || selectedIndex !in years.indices) {
                    yearViewShowHint("日历数据加载失败")
                    return@post
                }

                adapter.setData(years, selectedIndex)
            }
        }.start()
    }

    private fun attachAdapter() {
        if (!::adapter.isInitialized) {
            return
        }

        attachSpacingDecoration()

        if (recyclerView.adapter === adapter) {
            return
        }

        recyclerView.layoutManager =
            GridLayoutManager(context, YEAR_COLUMNS)
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null
    }

    /**
     * 装饰是共用 RecyclerView 上的对象，避免重复添加。
     */
    private fun attachSpacingDecoration() {
        val exists =
            (0 until recyclerView.itemDecorationCount)
                .any {
                    recyclerView.getItemDecorationAt(it) ===
                            spacingDecoration
                }

        if (!exists) {
            recyclerView.addItemDecoration(spacingDecoration)
        }
    }

    /**
     * 从共用缓存中获取年视图 JSON 的反序列化结果，
     * 与走势图年视图共用同一份数据。
     */
    private fun yearViewFetchCalendarData() {
        val response = CalendarMockRepository.getResponse(
            context,
            R.id.btnYearRange,
            YEAR_CALENDAR_ASSET_FILE
        ) ?: return

        val parsedYears = response.calendarList.orEmpty()
            .flatMap { it.calendarCells.orEmpty() }
            .filter { !it.displayDate.isNullOrEmpty() }
            .sortedBy { it.displayDate }

        if (parsedYears.isEmpty()) {
            return
        }

        // 默认选中第一条 timeRangeType == "2"（当前年份）的年份，不依赖 cell.date
        val currentIndex =
            parsedYears.indexOfFirst {
                it.timeRangeType == TIME_RANGE_TYPE_CURRENT
            }

        if (currentIndex < 0) {
            return
        }

        years = parsedYears
        selectedIndex = currentIndex
    }

    /**
     * 点击年份：直接选中该年，禁用态条目不会回调到这里。
     */
    private fun yearViewOnItemClick(cell: CalendarCellJson, position: Int) {
        if (cell.income.isNullOrEmpty() || position == selectedIndex) {
            return
        }

        selectedIndex = position
        adapter.setData(years, selectedIndex)
    }

    private fun yearViewSetArrowsEnabled(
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
    private fun yearViewShowHint(text: String) {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.GONE
        hintView.visibility = View.VISIBLE
        hintView.text = text
        yearViewSetArrowsEnabled(false, false)
    }
}
