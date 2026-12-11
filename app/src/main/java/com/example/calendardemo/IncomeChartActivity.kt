package com.example.calendardemo

import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockResponse
import com.example.calendardemo.data.CalendarMonthJson
import com.example.calendardemo.data.IncomeItem
import com.example.calendardemo.util.DateUtils
import com.google.gson.Gson
import kotlin.math.abs
import kotlin.math.ceil

class IncomeChartActivity : AppCompatActivity() {

    companion object {
        private const val DAYS_ON_SCREEN = 17
        private const val SIDE_PLACEHOLDER_COUNT = (DAYS_ON_SCREEN / 2).toInt()

        private const val DAY_REAL_DATA_COUNT = 180
        private const val WEEK_REAL_DATA_COUNT = 400
        private const val MONTH_REAL_DATA_COUNT = 50
        private const val YEAR_REAL_DATA_COUNT = 10

        private const val CALENDAR_ASSET_FILE = "calendar_2026_mock.json"
        private const val CALENDAR_COLUMNS = 7
    }

    private enum class TimeRange {
        DAY,
        WEEK,
        MONTH,
        YEAR
    }

    private enum class ChartTab {
        TREND,
        CALENDAR
    }

    private lateinit var recyclerView: RecyclerView

    private lateinit var tvDate: TextView
    private lateinit var btnPrevDay: ImageView
    private lateinit var btnNextDay: ImageView

    private lateinit var rangeGroup: RadioGroup
    private lateinit var btnDayRange: RadioButton
    private lateinit var btnWeekRange: RadioButton
    private lateinit var btnMonthRange: RadioButton
    private lateinit var btnYearRange: RadioButton

    private lateinit var tvIncome: TextView
    private lateinit var tvMaxIncomeDay: TextView
    private lateinit var tvLeftDate: TextView
    private lateinit var tvCenterDate: TextView
    private lateinit var tvRightDate: TextView
    private lateinit var chartContent: View
    private lateinit var privacyOverlay: View
    private lateinit var btnTogglePrivacy: TextView

    private lateinit var chartContainer: View
    private lateinit var bottomDateRow: View
    private lateinit var trendSpacer: View

    private lateinit var calendarContainer: LinearLayout
    private lateinit var calendarWeekHeader: View
    private lateinit var calendarRecyclerView: RecyclerView
    private lateinit var tvCalendarHint: TextView
    private lateinit var tabCalendar: TextView
    private lateinit var tabTrend: TextView

    private lateinit var adapter: IncomeAdapter
    private lateinit var snapHelper: LinearSnapHelper
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var calendarAdapter: CalendarGridAdapter

    private val data = mutableListOf<IncomeItem>()
    private val rangeDataMap = mutableMapOf<TimeRange, List<IncomeItem>>()

    private var currentRange = TimeRange.DAY
    private var currentChartTab = ChartTab.TREND
    private var suppressRangeCheck = false
    private var currentCenterPosition = 0
    private var pendingTargetPosition = RecyclerView.NO_POSITION
    private var isArrowScrolling = false
    private var itemSlotWidthPx = 0
    private var useLastItemOnFirstLoad = true

    private var calendarMonths: List<CalendarMonthJson> = emptyList()
    // 初始为空，等 JSON 反序列化后取 isCurrent == "1" 的那条数据
    private var selectedCalendarDate: String = ""
    private var isDayIncomeLoaded = false

    private val firstRealIndex: Int
        get() = SIDE_PLACEHOLDER_COUNT

    private val lastRealIndex: Int
        get() = data.lastIndex - SIDE_PLACEHOLDER_COUNT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        tvDate = findViewById(R.id.tvDate)
        btnPrevDay = findViewById(R.id.btnPrevDay)
        btnNextDay = findViewById(R.id.btnNextDay)

        rangeGroup = findViewById(R.id.rangeGroup)
        btnDayRange = findViewById(R.id.btnDayRange)
        btnWeekRange = findViewById(R.id.btnWeekRange)
        btnMonthRange = findViewById(R.id.btnMonthRange)
        btnYearRange = findViewById(R.id.btnYearRange)

        tvIncome = findViewById(R.id.tvIncome)
        tvMaxIncomeDay = findViewById(R.id.tvMaxIncomeDay)
        tvLeftDate = findViewById(R.id.tvLeftDate)
        tvCenterDate = findViewById(R.id.tvCenterDate)
        tvRightDate = findViewById(R.id.tvRightDate)
        chartContent = findViewById(R.id.chartContent)
        privacyOverlay = findViewById(R.id.privacyOverlay)
        btnTogglePrivacy = findViewById(R.id.btnTogglePrivacy)

        chartContainer = findViewById(R.id.chartContainer)
        bottomDateRow = findViewById(R.id.bottomDateRow)
        trendSpacer = findViewById(R.id.trendSpacer)
        calendarContainer = findViewById(R.id.calendarContainer)
        calendarWeekHeader = findViewById(R.id.calendarWeekHeader)
        calendarRecyclerView = findViewById(R.id.calendarRecyclerView)
        tvCalendarHint = findViewById(R.id.tvCalendarHint)
        tabCalendar = findViewById(R.id.tabCalendar)
        tabTrend = findViewById(R.id.tabTrend)

        prepareRangeData()
        setupRecyclerView()
        setupCalendarGrid()
        setupDateArrows()
        setupRangeButtons()
        setupChartTabs()
        setupPrivacyMask()

        switchRange(TimeRange.DAY, force = true)
        switchChartTab(ChartTab.TREND, force = true)
    }

    private fun setupPrivacyMask() {
        btnTogglePrivacy.setOnClickListener {
            setPrivacyMode(hidden = false)
        }

        // 方便快速预览：长按收益数字可再次进入隐藏态
        tvIncome.setOnLongClickListener {
            setPrivacyMode(hidden = true)
            true
        }

        setPrivacyMode(hidden = true)
    }

    private fun setPrivacyMode(hidden: Boolean) {
        if (hidden) {
            privacyOverlay.visibility = View.VISIBLE
            applyChartBlur(true)
        } else {
            privacyOverlay.visibility = View.GONE
            applyChartBlur(false)
        }
    }

    private fun applyChartBlur(enable: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            chartContent.setRenderEffect(
                if (enable) {
                    RenderEffect.createBlurEffect(
                        18f,
                        18f,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    null
                }
            )
        }
    }

    private fun prepareRangeData() {
        rangeDataMap[TimeRange.DAY] = generateRangeData(DAY_REAL_DATA_COUNT)
        rangeDataMap[TimeRange.WEEK] = generateRangeData(WEEK_REAL_DATA_COUNT)
        rangeDataMap[TimeRange.MONTH] = generateRangeData(MONTH_REAL_DATA_COUNT)
        rangeDataMap[TimeRange.YEAR] = generateRangeData(YEAR_REAL_DATA_COUNT)
    }

    private fun setupRangeButtons() {
        rangeGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == View.NO_ID || suppressRangeCheck) {
                return@setOnCheckedChangeListener
            }

            val range = rangeFromCheckedId(checkedId) ?: return@setOnCheckedChangeListener

            // 日历图目前只实现“按日”，周 / 月 / 年点击后恢复到当前生效的选项。
            if (currentChartTab == ChartTab.CALENDAR && range != TimeRange.DAY) {
                suppressRangeCheck = true
                rangeGroup.check(checkedIdFor(currentRange))
                suppressRangeCheck = false
                updateRangeTextColors()
                return@setOnCheckedChangeListener
            }

            switchRange(range)
        }

        // 日历图下重复点击“日”仍需要重新渲染日历。
        btnDayRange.setOnClickListener {
            if (currentChartTab == ChartTab.CALENDAR) {
                renderCalendarTab()
            }
        }
    }

    private fun rangeFromCheckedId(id: Int): TimeRange? = when (id) {
        R.id.btnDayRange -> TimeRange.DAY
        R.id.btnWeekRange -> TimeRange.WEEK
        R.id.btnMonthRange -> TimeRange.MONTH
        R.id.btnYearRange -> TimeRange.YEAR
        else -> null
    }

    private fun checkedIdFor(range: TimeRange): Int = when (range) {
        TimeRange.DAY -> R.id.btnDayRange
        TimeRange.WEEK -> R.id.btnWeekRange
        TimeRange.MONTH -> R.id.btnMonthRange
        TimeRange.YEAR -> R.id.btnYearRange
    }

    private fun switchRange(range: TimeRange, force: Boolean = false) {
        if (!force && currentRange == range) {
            return
        }

        currentRange = range
        updateRangeTextColors()

        recyclerView.stopScroll()
        pendingTargetPosition = RecyclerView.NO_POSITION
        isArrowScrolling = false

        val rangeList = rangeDataMap[range].orEmpty()
        data.clear()
        data.addAll(rangeList)

        adapter = IncomeAdapter(data, itemSlotWidthPx)
        recyclerView.adapter = adapter

        updateMaxIncomeDay()

        val defaultPosition =
            if (useLastItemOnFirstLoad) {
                useLastItemOnFirstLoad = false
                lastRealIndex
            } else {
                (firstRealIndex + getCurrentRealDataCount() / 2)
                    .coerceIn(firstRealIndex, lastRealIndex)
            }

        recyclerView.scrollToPosition(defaultPosition)
        recyclerView.post {
            updateCenterItemByPosition(defaultPosition)
        }

        updateArrowButtonsState(defaultPosition)
    }

    private fun updateRangeTextColors() {
        btnDayRange.setTextColor(
            Color.parseColor(if (currentRange == TimeRange.DAY) "#1976D2" else "#30323A")
        )
        btnWeekRange.setTextColor(
            Color.parseColor(if (currentRange == TimeRange.WEEK) "#1976D2" else "#30323A")
        )
        btnMonthRange.setTextColor(
            Color.parseColor(if (currentRange == TimeRange.MONTH) "#1976D2" else "#30323A")
        )
        btnYearRange.setTextColor(
            Color.parseColor(if (currentRange == TimeRange.YEAR) "#1976D2" else "#30323A")
        )
    }

    private fun setupChartTabs() {
        tabCalendar.setOnClickListener {
            switchChartTab(ChartTab.CALENDAR)
        }

        tabTrend.setOnClickListener {
            switchChartTab(ChartTab.TREND)
        }
    }

    /**
     * 只切换底部“日历图 / 走势图”的内容，不改动顶部日 / 周 / 月 / 年的选中态。
     */
    private fun switchChartTab(tab: ChartTab, force: Boolean = false) {
        if (!force && currentChartTab == tab) {
            return
        }

        currentChartTab = tab
        updateChartTabStyle()

        val showTrend = tab == ChartTab.TREND

        chartContainer.visibility = if (showTrend) View.VISIBLE else View.GONE
        tvIncome.visibility = if (showTrend) View.VISIBLE else View.GONE
        bottomDateRow.visibility = if (showTrend) View.VISIBLE else View.GONE
        tvMaxIncomeDay.visibility = if (showTrend) View.VISIBLE else View.GONE
        calendarContainer.visibility = if (showTrend) View.GONE else View.VISIBLE
        trendSpacer.visibility = if (showTrend) View.VISIBLE else View.GONE

        recyclerView.stopScroll()

        if (showTrend) {
            if (!force) {
                updateCenterItemByPosition(currentCenterPosition)
            }
        } else {
            renderCalendarTab()
        }
    }

    private fun updateChartTabStyle() {
        applyChartTabStyle(tabCalendar, currentChartTab == ChartTab.CALENDAR)
        applyChartTabStyle(tabTrend, currentChartTab == ChartTab.TREND)
    }

    private fun applyChartTabStyle(button: TextView, isSelected: Boolean) {
        if (isSelected) {
            button.setBackgroundResource(R.drawable.bg_chart_tab_selected)
            button.setTextColor(Color.parseColor("#1F2329"))
            button.setTypeface(null, Typeface.BOLD)
        } else {
            button.background = null
            button.setTextColor(Color.parseColor("#8A8F99"))
            button.setTypeface(null, Typeface.NORMAL)
        }
    }

    private fun setupCalendarGrid() {
        calendarAdapter =
            CalendarGridAdapter(
                mutableListOf(),
                DateUtils.monthOf(selectedCalendarDate),
                selectedCalendarDate
            ) { cell ->
                onCalendarCellClick(cell)
            }

        val layoutManager =
            GridLayoutManager(this, CALENDAR_COLUMNS)
        calendarRecyclerView.layoutManager = layoutManager
        calendarRecyclerView.adapter = calendarAdapter
        calendarRecyclerView.itemAnimator = null    }

    /**
     * 点击底部走势图、日历图的响应事件
     */
    private fun renderCalendarTab() {
        if (currentRange != TimeRange.DAY) {
            calendarWeekHeader.visibility = View.GONE
            calendarRecyclerView.visibility = View.GONE
            tvCalendarHint.visibility = View.VISIBLE
            tvCalendarHint.text = "按周 / 按月 / 按年的日历图暂未开放"
            // 直接展示 JSON 里的 date 内容（ISO 格式 yyyy-MM-dd）
            tvDate.text = selectedCalendarDate
            setCalendarArrowsEnabled(false, false)
            return
        }

        calendarWeekHeader.visibility = View.VISIBLE
        calendarRecyclerView.visibility = View.VISIBLE
        tvCalendarHint.visibility = View.GONE

        if (!isDayIncomeLoaded) {
            fetchDayIncome()
        }

        if (calendarMonths.isEmpty()) {
            calendarWeekHeader.visibility = View.GONE
            calendarRecyclerView.visibility = View.GONE
            tvCalendarHint.visibility = View.VISIBLE
            tvCalendarHint.text = "日历数据加载失败"
            setCalendarArrowsEnabled(false, false)
            return
        }

        renderCalendarMonth()
    }

    /**
     * 一次性把 assets 里的 calendar_2026_mock.json 读成 String，
     * 再交给 Gson 反序列化成 CalendarMockResponse。
     */
    private fun fetchDayIncome() {
        val raw = try {
            assets.open(CALENDAR_ASSET_FILE)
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

        val months = response?.calendarList.orEmpty()
            .filter { !it.calendarDate.isNullOrEmpty() }
            .sortedBy { it.calendarDate }

        if (months.isEmpty()) {
            return
        }

        // 避免反复读取 assets，成功后不再重试
        isDayIncomeLoaded = true

        // 取第一条 isCurrent == "1" 的数据作为默认选中日期
        val currentCell = months.asSequence()
            .flatMap { it.calendarCell.orEmpty().asSequence() }
            .firstOrNull { it.isCurrent == "1" }

        val currentDate = currentCell?.date
        if (currentDate.isNullOrEmpty()) {
            // 没有 isCurrent 数据则不展示日历内容
            return
        }

        calendarMonths = months
        selectedCalendarDate = currentDate
    }

    private fun renderCalendarMonth() {
        val targetMonth = DateUtils.monthOf(selectedCalendarDate)
        val monthData =
            calendarMonths.firstOrNull { it.calendarDate == targetMonth }

        if (monthData == null) {
            calendarWeekHeader.visibility = View.GONE
            calendarRecyclerView.visibility = View.GONE
            tvCalendarHint.visibility = View.VISIBLE
            tvCalendarHint.text = "暂无该月收益数据"
            setCalendarArrowsEnabled(false, false)
            return
        }

        calendarWeekHeader.visibility = View.VISIBLE
        calendarRecyclerView.visibility = View.VISIBLE
        tvCalendarHint.visibility = View.GONE

        val cells = monthData.calendarCell.orEmpty()

        calendarAdapter.setData(
            cells,
            targetMonth,
            selectedCalendarDate
        )

        // 直接展示 JSON 里的 date 内容（ISO 格式 yyyy-MM-dd）
        tvDate.text = selectedCalendarDate

        updateCalendarArrowState(targetMonth)
        adjustCalendarCellHeight(cells.size)
    }

    // 日视图时，切换到上个月、下个月的日视图
    private fun moveCalendarMonth(offset: Int) {
        if (currentChartTab != ChartTab.CALENDAR ||
            currentRange != TimeRange.DAY ||
            calendarMonths.isEmpty()
        ) {
            return
        }

        // 当前选中月份
        val currentMonth = DateUtils.monthOf(selectedCalendarDate)
        val currentIndex =
            calendarMonths.indexOfFirst { it.calendarDate == currentMonth }

        if (currentIndex < 0) {
            return
        }
        // 查找要跳转的月份
        val targetIndex =
            (currentIndex + offset)
                .coerceIn(0, calendarMonths.lastIndex)

        if (targetIndex == currentIndex) {
            return
        }

        // calendarCell 里混有上月补位日和当月日：
        // type == "1" 表示属于上个月，只用于补齐一周；
        // type == "2" 表示属于 calendarDate 对应的月份。
        // 因此最后一个 type == "2" 的条目就是该月最后一天，直接用它的 date 作为选中日期，
        // 不再通过 Calendar 计算月末，避免与 JSON 数据不一致。
        val targetDate = calendarMonths[targetIndex]
            .calendarCell.orEmpty()
            .lastOrNull { it.type == "2" }
            ?.date

        // 目标月没有 type == "2" 的格子时（数据异常），保持当前选中不变
        if (targetDate.isNullOrEmpty()) {
            return
        }

        selectedCalendarDate = targetDate
        renderCalendarMonth()
    }

    // 点击日历日视图item，点击事件
    private fun onCalendarCellClick(cell: CalendarCellJson) {
        val cellDate = cell.date ?: return
        val cellMonth = DateUtils.monthOf(cellDate)

        if (calendarMonths.none { it.calendarDate == cellMonth }) {
            return
        }

        selectedCalendarDate = cellDate
        renderCalendarMonth()
    }

    private fun updateCalendarArrowState(month: String) {
        val index =
            calendarMonths.indexOfFirst { it.calendarDate == month }

        val canGoPrev = index > 0
        val canGoNext =
            index >= 0 && index < calendarMonths.lastIndex

        setCalendarArrowsEnabled(canGoPrev, canGoNext)
    }

    private fun setCalendarArrowsEnabled(
        canGoPrev: Boolean,
        canGoNext: Boolean
    ) {
        btnPrevDay.isEnabled = canGoPrev
        btnPrevDay.isClickable = canGoPrev
        btnNextDay.isEnabled = canGoNext
        btnNextDay.isClickable = canGoNext
    }

    /**
     * 按当月行数均分可用高度，让 4 / 5 / 6 行的月份都能铺满卡片。
     */
    private fun adjustCalendarCellHeight(cellCount: Int) {
        if (cellCount <= 0) return

        val rows =
            ceil(cellCount.toDouble() / CALENDAR_COLUMNS)
                .toInt()
                .coerceAtLeast(1)

        calendarRecyclerView.post {
            val availableHeight =
                calendarRecyclerView.height -
                        calendarRecyclerView.paddingTop -
                        calendarRecyclerView.paddingBottom

            if (availableHeight <= 0) {
                return@post
            }

            val density = resources.displayMetrics.density
            val minHeight = (40 * density).toInt()
            val maxHeight = (72 * density).toInt()

            val height =
                (availableHeight / rows)
                    .coerceIn(minHeight, maxHeight)

            calendarAdapter.setCellHeight(height)
        }
    }

    private fun setupDateArrows() {
        btnPrevDay.setOnClickListener {
            if (currentChartTab == ChartTab.CALENDAR) {
                moveCalendarMonth(-1)
            } else {
                moveToDay(-1)
            }
        }

        btnNextDay.setOnClickListener {
            if (currentChartTab == ChartTab.CALENDAR) {
                moveCalendarMonth(1)
            } else {
                moveToDay(1)
            }
        }
    }

    private fun moveToDay(offset: Int) {
        if (data.isEmpty() || isArrowScrolling) return

        val basePosition =
            currentCenterPosition.coerceIn(
                firstRealIndex,
                lastRealIndex
            )

        val target =
            (basePosition + offset)
                .coerceIn(firstRealIndex, lastRealIndex)

        if (target == basePosition) return

        recyclerView.stopScroll()
        pendingTargetPosition = target

        val targetView =
            layoutManager.findViewByPosition(target)

        if (targetView != null) {
            val distance =
                snapHelper.calculateDistanceToFinalSnap(
                    layoutManager,
                    targetView
                )

            if (distance != null) {
                if (distance[0] == 0 && distance[1] == 0) {
                    pendingTargetPosition = RecyclerView.NO_POSITION
                    updateCenterItemByPosition(target)
                    return
                }

                isArrowScrolling = true
                recyclerView.smoothScrollBy(
                    distance[0],
                    distance[1]
                )
                return
            }
        }

        isArrowScrolling = true
        recyclerView.smoothScrollToPosition(target)
    }

    private fun updateMaxIncomeDay() {
        val maxAbsItem =
            data.filter { !it.isPlaceholder }
                .maxByOrNull { abs(it.income) }
                ?: return

        val amountText = formatIncome(maxAbsItem.income)

        tvMaxIncomeDay.text =
            "最大收益/亏损：${maxAbsItem.date}  $amountText"
    }

    private fun generateRangeData(realDataCount: Int): List<IncomeItem> {
        val result = mutableListOf<IncomeItem>()

        val realStartDate =
            DateUtils.addDays(DateUtils.today(), -(realDataCount / 2))

        val zeroIncomeCount =
            (realDataCount * 0.2f).toInt()

        val zeroIncomeIndexSet =
            (0 until realDataCount)
                .shuffled()
                .take(zeroIncomeCount)
                .toHashSet()

        repeat(SIDE_PLACEHOLDER_COUNT) { i ->
            result.add(
                IncomeItem(
                    date = DateUtils.addDays(
                        realStartDate,
                        -(SIDE_PLACEHOLDER_COUNT - i)
                    ),
                    income = 0f,
                    isPlaceholder = true
                )
            )
        }

        for (i in 0 until realDataCount) {
            val income =
                if (zeroIncomeIndexSet.contains(i)) {
                    0f
                } else {
                    randomNonZeroIncome()
                }

            result.add(
                IncomeItem(
                    date = DateUtils.addDays(realStartDate, i),
                    income = income
                )
            )
        }

        val realEndDate =
            DateUtils.addDays(realStartDate, realDataCount - 1)

        repeat(SIDE_PLACEHOLDER_COUNT) { i ->
            result.add(
                IncomeItem(
                    date = DateUtils.addDays(realEndDate, i + 1),
                    income = 0f,
                    isPlaceholder = true
                )
            )
        }

        return result
    }

    private fun randomNonZeroIncome(): Float {
        var value: Int
        do {
            value = (-1200..1200).random()
        } while (value == 0)
        return value.toFloat()
    }

    private fun setupRecyclerView() {
        layoutManager =
            LinearLayoutManager(
                this,
                RecyclerView.HORIZONTAL,
                false
            )

        recyclerView.layoutManager = layoutManager

        val screenWidth = resources.displayMetrics.widthPixels
        itemSlotWidthPx =
            (screenWidth / DAYS_ON_SCREEN)
                .coerceAtLeast(1)

        val contentWidth =
            itemSlotWidthPx * DAYS_ON_SCREEN
        val remainder =
            (screenWidth - contentWidth)
                .coerceAtLeast(0)
        val paddingStart = remainder / 2
        val paddingEnd = remainder - paddingStart

        adapter =
            IncomeAdapter(
                data,
                itemSlotWidthPx
            )

        recyclerView.adapter = adapter
        (recyclerView.itemAnimator as? SimpleItemAnimator)
            ?.supportsChangeAnimations = false

//        recyclerView.clipToPadding = false
//        recyclerView.setPadding(
//            paddingStart,
//            recyclerView.paddingTop,
//            paddingEnd,
//            recyclerView.paddingBottom
//        )

        snapHelper = LinearSnapHelper()
        snapHelper.attachToRecyclerView(recyclerView)

        // 用 RecyclerView 实际宽度再校准一次 item 宽和左右 padding，
        // 避免屏宽与实际可用宽度存在像素差导致边界不齐。
        recyclerView.post {
            alignSlotMetricsWithViewport()
        }

        recyclerView.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int
                ) {
                    super.onScrolled(recyclerView, dx, dy)
                    if (dx != 0) {
                        updateCenterItemFromSnap()
                    }
                }

                override fun onScrollStateChanged(
                    recyclerView: RecyclerView,
                    newState: Int
                ) {
                    super.onScrollStateChanged(
                        recyclerView,
                        newState
                    )

                    // 只在“完全停止滚动”时做最终收敛，
                    // 避免滚动过程中频繁改最终选中态。
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        // pendingTargetPosition != NO_POSITION：
                        // 表示这次是“箭头点击触发”的定向滚动，存在明确目标项 target。
                        if (pendingTargetPosition != RecyclerView.NO_POSITION) {
                            val target = pendingTargetPosition
                            // 先清空，后续若仍需二次补滚再重新写回。
                            pendingTargetPosition = RecyclerView.NO_POSITION
                            isArrowScrolling = false
                            // 对齐到目标后再做一次 snap 校准，保证最终停在中线。
                            val targetView =
                                layoutManager.findViewByPosition(target)
                            val distance =
                                if (targetView != null) {
                                    snapHelper.calculateDistanceToFinalSnap(
                                        layoutManager,
                                        targetView
                                    )
                                } else {
                                    null
                                }

                            if (distance != null &&
                                (distance[0] != 0 || distance[1] != 0)
                            ) {
                                // 仍有像素偏差：继续补一段精确滚动。
                                // 重新写回 target，等待下一次 IDLE 做最终确认。
                                isArrowScrolling = true
                                pendingTargetPosition = target
                                recyclerView.smoothScrollBy(
                                    distance[0],
                                    distance[1]
                                )
                            } else {
                                // 已精确到中线，按 target 做最终 UI 结算。
                                updateCenterItemByPosition(target)
                            }
                        } else {
                            // pendingTargetPosition == NO_POSITION：
                            // 表示当前没有“箭头指定目标”待完成，通常是手势滑动场景，
                            // 直接以 SnapHelper 当前中心项作为最终真值。
                            isArrowScrolling = false
                            updateCenterItemFromSnap()
                        }
                    }
                }
            }
        )
    }

    private fun alignSlotMetricsWithViewport() {
        val viewportWidth = recyclerView.width
        if (viewportWidth <= 0) {
            return
        }

        val newSlotWidth =
            (viewportWidth / DAYS_ON_SCREEN)
                .coerceAtLeast(1)

        val contentWidth =
            newSlotWidth * DAYS_ON_SCREEN
        val remainder =
            (viewportWidth - contentWidth)
                .coerceAtLeast(0)

        val paddingStart = remainder / 2
        val paddingEnd = remainder - paddingStart

        val paddingChanged =
            recyclerView.paddingStart != paddingStart ||
                recyclerView.paddingEnd != paddingEnd

        val widthChanged = newSlotWidth != itemSlotWidthPx

        if (!paddingChanged && !widthChanged) {
            return
        }

        itemSlotWidthPx = newSlotWidth

        recyclerView.setPadding(
            paddingStart,
            recyclerView.paddingTop,
            paddingEnd,
            recyclerView.paddingBottom
        )

        val currentPosition =
            currentCenterPosition.coerceIn(
                0,
                (data.lastIndex).coerceAtLeast(0)
            )

        adapter = IncomeAdapter(data, itemSlotWidthPx)
        recyclerView.adapter = adapter

        if (data.isNotEmpty()) {
            recyclerView.scrollToPosition(currentPosition)
            recyclerView.post {
                updateCenterItemByPosition(currentPosition)
            }
        }
    }

    private fun getCurrentRealDataCount(): Int {
        return (data.size - SIDE_PLACEHOLDER_COUNT * 2)
            .coerceAtLeast(1)
    }

    private fun updateCenterItemFromSnap() {
        val centerView =
            snapHelper.findSnapView(layoutManager)
                ?: return

        val position =
            layoutManager.getPosition(centerView)

        updateCenterItemByPosition(position)
    }

    private fun updateCenterItemByPosition(position: Int) {
        if (position < 0 || position > data.lastIndex) {
            return
        }

        currentCenterPosition = position

        if (currentChartTab == ChartTab.CALENDAR) {
            return
        }

        updateArrowButtonsState(position)

        val item = data[position]

        if (item.isPlaceholder) {
            return
        }

        tvDate.text = DateUtils.toChineseDate(item.date)
        tvIncome.text = formatIncome(item.income)

        if (item.income > 0f) {
            tvIncome.setTextColor(
                Color.parseColor("#EE2D3D")
            )
        } else if (item.income < 0f) {
            tvIncome.setTextColor(
                Color.parseColor("#4CAF50")
            )
        } else {
            tvIncome.setTextColor(
                Color.parseColor("#666666")
            )
        }

        adapter.setSelected(position)
        updateBottomDateLabels(position)
    }

    private fun updateArrowButtonsState(position: Int) {
        if (currentChartTab != ChartTab.TREND) {
            return
        }

        val atLeftEdge = position <= firstRealIndex
        val atRightEdge = position >= lastRealIndex

        btnPrevDay.isEnabled = !atLeftEdge
        btnPrevDay.isClickable = !atLeftEdge
//        btnPrevDay.setImageResource(
//            if (atLeftEdge) {
//                R.drawable.income_floor_title_left_gray_back_icon
//            } else {
//                R.drawable.income_floor_title_left_black_back_icon
//            }
//        )

        btnNextDay.isEnabled = !atRightEdge
        btnNextDay.isClickable = !atRightEdge
//        btnNextDay.setImageResource(
//            if (atRightEdge) {
//                R.drawable.income_floor_title_right_gray_back_icon
//            } else {
//                R.drawable.income_floor_title_right_black_back_icon
//            }
//        )
    }

    private fun formatIncome(income: Float): String {
        return when {
            income > 0f -> String.format("+%.2f", income)
            income < 0f -> String.format("%.2f", income)
            else -> "0.00"
        }
    }

    private fun updateBottomDateLabels(selectedPosition: Int) {
        val selectedItem =
            data.getOrNull(selectedPosition)
                ?: return

        tvCenterDate.text = selectedItem.date
        tvCenterDate.visibility = View.VISIBLE

        // 用“中心选中项 +/- 半屏偏移”来更新左右日期，避免滑动时因可见性临界判断导致闪烁。
        val leftPos =
            (selectedPosition - SIDE_PLACEHOLDER_COUNT)
                .coerceIn(0, data.lastIndex)
        val rightPos =
            (selectedPosition + SIDE_PLACEHOLDER_COUNT)
                .coerceIn(0, data.lastIndex)

        bindEdgeDateLabel(tvLeftDate, leftPos)
        bindEdgeDateLabel(tvRightDate, rightPos)
    }

    private fun bindEdgeDateLabel(label: TextView, position: Int) {
        val item = data.getOrNull(position)

        if (item == null || item.isPlaceholder) {
            label.visibility = View.INVISIBLE
            return
        }

        label.text = item.date
        label.visibility = View.VISIBLE
    }
}
