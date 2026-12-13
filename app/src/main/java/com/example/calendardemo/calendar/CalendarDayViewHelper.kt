package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarGridAdapter
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockResponse
import com.example.calendardemo.data.CalendarMonthJson
import com.example.calendardemo.util.DateUtils
import com.google.gson.Gson
import kotlin.math.ceil

/**
 * 日历图“按日”维度的全部逻辑：
 * 容器显隐、数据加载、月份渲染、上下月切换、格子点击、箭头状态、格子高度计算。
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
        private const val CALENDAR_COLUMNS = 7

        /** type == "2" 表示该格子属于 calendarDate 对应的月份，type == "1" 是上个月的补位日期 */
        private const val TYPE_CURRENT_MONTH = "2"

        /** 模拟耗时请求：延迟 500ms 后再解析日历数据 */
        private const val LOADING_DELAY_MS = 1000L

        /** 加载态占位格子行数（7 列 x 5 行） */
        private const val LOADING_ROW_COUNT = 5

        /** 加载态日期占位文案 */
        private const val LOADING_DATE_TEXT = "--"
    }

    private lateinit var adapter: CalendarGridAdapter

    private var months: List<CalendarMonthJson> = emptyList()

    // 初始为空，等 JSON 反序列化后取 isCurrent == "1" 的那条数据
    private var selectedDate: String = ""

    private var isDataLoaded = false

    /** 是否有正在进行的模拟请求，避免重复起线程 */
    private var isLoading = false

    /**
     * 初始化 RecyclerView 与 Adapter，只调用一次。
     */
    fun dayViewSetup() {
        adapter = CalendarGridAdapter(
            mutableListOf(),
            selectedDate
        ) { cell ->
            dayViewOnCellClick(cell)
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
     * 渲染日历页。
     *
     * @param isDayRange 当前是否选中“日”维度，false 时只展示“暂未开放”提示
     */
    fun dayViewRender(isDayRange: Boolean) {
        if (!isDayRange) {
            dayViewShowHint("按年的日历图暂未开放")
            // 直接展示 JSON 里的 date 内容（ISO 格式 yyyy-MM-dd）
            tvDate.text = selectedDate
            return
        }

        weekHeader.visibility = View.VISIBLE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE
        dayViewAttachAdapter()

        if (!isDataLoaded) {
            // 首次进入：先渲染加载态，再异步模拟 500ms 的耗时请求
            dayViewShowLoading()
            dayViewLoadCalendarDataAsync()
            return
        }

        if (months.isEmpty()) {
            dayViewShowHint("日历数据加载失败")
            return
        }

        dayViewRenderMonth()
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
        dayViewAdjustCellHeight(cellCount)
    }

    /**
     * 子线程延迟 [LOADING_DELAY_MS] 后再加载数据，模拟耗时请求；
     * 结果回到主线程刷新 UI，[isDataLoaded] 的语义保持不变。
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

                if (months.isEmpty() || selectedDate.isEmpty()) {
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
            selectedDate.isEmpty()
        ) {
            return
        }

        // 当前选中月份
        val currentMonth = DateUtils.monthOf(selectedDate)
        val currentIndex =
            months.indexOfFirst { it.calendarDate == currentMonth }

        if (currentIndex < 0) {
            return
        }

        // 查找要跳转的月份
        val targetIndex =
            (currentIndex + offset)
                .coerceIn(0, months.lastIndex)

        if (targetIndex == currentIndex) {
            return
        }

        // calendarCell 里混有上月补位日和当月日：
        // type == "1" 表示属于上个月，只用于补齐一周；
        // type == "2" 表示属于 calendarDate 对应的月份。
        // 因此最后一个 type == "2" 的条目就是该月最后一天，直接用它的 date 作为选中日期，
        // 不再通过 Calendar 计算月末，避免与 JSON 数据不一致。
        val targetDate = months[targetIndex]
            .calendarCell.orEmpty()
            .lastOrNull { it.type == TYPE_CURRENT_MONTH }
            ?.date

        // 目标月没有 type == "2" 的格子时（数据异常），保持当前选中不变
        if (targetDate.isNullOrEmpty()) {
            return
        }

        selectedDate = targetDate
        dayViewRenderMonth()
    }

    /**
     * 一次性把 assets 里的 calendar_2026_mock.json 读成 String，
     * 再交给 Gson 反序列化成 CalendarMockResponse。
     */
    private fun dayViewFetchCalendarData() {
        val raw = try {
            context.assets.open(CALENDAR_ASSET_FILE)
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

        // 避免反复读取 assets，成功后不再重试
        isDataLoaded = true

        // 取第一条 isCurrent == "1" 的数据作为默认选中日期
        val currentCell = parsedMonths.asSequence()
            .flatMap { it.calendarCell.orEmpty().asSequence() }
            .firstOrNull { it.isCurrent == "1" }

        val currentDate = currentCell?.date
        if (currentDate.isNullOrEmpty()) {
            // 没有 isCurrent 数据则不展示日历内容
            return
        }

        months = parsedMonths
        selectedDate = currentDate
    }

    /**
     * 渲染 selectedDate 所在月份的数据。
     */
    private fun dayViewRenderMonth() {
        val targetMonth = DateUtils.monthOf(selectedDate)
        val monthData =
            months.firstOrNull { it.calendarDate == targetMonth }

        if (monthData == null) {
            dayViewShowHint("暂无该月收益数据")
            return
        }

        weekHeader.visibility = View.VISIBLE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        val cells = monthData.calendarCell.orEmpty()

        adapter.setData(
            cells,
            selectedDate
        )

        // 直接展示 JSON 里的 date 内容（ISO 格式 yyyy-MM-dd）
        tvDate.text = selectedDate

        dayViewUpdateArrowState(targetMonth)
        dayViewAdjustCellHeight(cells.size)
    }

    /**
     * 点击日历日视图 item。
     */
    private fun dayViewOnCellClick(cell: CalendarCellJson) {
        val cellDate = cell.date ?: return
        val cellMonth = DateUtils.monthOf(cellDate)

        if (months.none { it.calendarDate == cellMonth }) {
            return
        }

        selectedDate = cellDate
        dayViewRenderMonth()
    }

    private fun dayViewUpdateArrowState(month: String) {
        val index =
            months.indexOfFirst { it.calendarDate == month }

        val canGoPrev = index > 0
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

    /**
     * 按当月行数均分可用高度，让 4 / 5 / 6 行的月份都能铺满卡片。
     */
    private fun dayViewAdjustCellHeight(cellCount: Int) {
        if (cellCount <= 0) return

        val rows =
            ceil(cellCount.toDouble() / CALENDAR_COLUMNS)
                .toInt()
                .coerceAtLeast(1)

        recyclerView.post {
            val availableHeight =
                recyclerView.height -
                        recyclerView.paddingTop -
                        recyclerView.paddingBottom

            if (availableHeight <= 0) {
                return@post
            }

            val density = context.resources.displayMetrics.density
            val minHeight = (40 * density).toInt()
            val maxHeight = (72 * density).toInt()

            val height =
                (availableHeight / rows)
                    .coerceIn(minHeight, maxHeight)

            adapter.setCellHeight(height)
        }
    }
}
