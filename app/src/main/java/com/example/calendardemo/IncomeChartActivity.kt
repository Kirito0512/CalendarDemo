package com.example.calendardemo

import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.example.calendardemo.calendar.CalendarRange
import com.example.calendardemo.calendar.IncomeCalendarHelper
import com.example.calendardemo.chart.DayTrendDataHelper
import com.example.calendardemo.chart.MonthTrendDataHelper
import com.example.calendardemo.chart.WeekTrendDataHelper
import com.example.calendardemo.chart.YearTrendDataHelper
import com.example.calendardemo.data.CalendarMockRepository
import com.example.calendardemo.data.IncomeItem
import com.example.calendardemo.util.DateUtils
import kotlin.math.abs

class IncomeChartActivity : AppCompatActivity() {

    companion object {
        private const val DAYS_ON_SCREEN = 17
        private const val SIDE_PLACEHOLDER_COUNT = (DAYS_ON_SCREEN / 2).toInt()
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
    private lateinit var selectorLayout: View

    private lateinit var tabCalendar: TextView
    private lateinit var tabTrend: TextView

    private lateinit var adapter: IncomeAdapter
    private lateinit var snapHelper: LinearSnapHelper
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var calendarHelper: IncomeCalendarHelper

    private val data = mutableListOf<IncomeItem>()

    private var currentRange = TimeRange.DAY
    private var currentChartTab = ChartTab.TREND
    private var currentCenterPosition = 0
    private var pendingTargetPosition = RecyclerView.NO_POSITION
    private var isArrowScrolling = false
    private var itemSlotWidthPx = 0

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
        selectorLayout = findViewById(R.id.selector_layout)
        tabCalendar = findViewById(R.id.tabCalendar)
        tabTrend = findViewById(R.id.tabTrend)

        calendarHelper =
            IncomeCalendarHelper(
                context = this,
                container = findViewById(R.id.calendarContainer),
                tvDate = tvDate,
                weekHeader = findViewById(R.id.calendarWeekHeader),
                recyclerView = findViewById(R.id.calendarRecyclerView),
                hintView = findViewById(R.id.tvCalendarHint),
                btnPrev = btnPrevDay,
                btnNext = btnNextDay
            ).apply {
                setup()
            }

        setupRecyclerView()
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

    private fun loadTrendData(range: TimeRange): List<IncomeItem> {
        return when (range) {
            TimeRange.DAY ->
                DayTrendDataHelper(this)
                    .dayTrendFetchCalendarData(SIDE_PLACEHOLDER_COUNT)

            TimeRange.WEEK ->
                WeekTrendDataHelper(this)
                    .weekTrendFetchCalendarData(SIDE_PLACEHOLDER_COUNT)

            TimeRange.MONTH ->
                MonthTrendDataHelper(this)
                    .monthTrendFetchCalendarData(SIDE_PLACEHOLDER_COUNT)

            TimeRange.YEAR ->
                YearTrendDataHelper(this)
                    .yearTrendFetchCalendarData(SIDE_PLACEHOLDER_COUNT)
        }
    }

    private fun bindTrendData(
        rangeList: List<IncomeItem>,
        targetDate: String? = null
    ) {
        data.clear()
        data.addAll(rangeList)

        adapter = IncomeAdapter(data, itemSlotWidthPx)
        recyclerView.adapter = adapter

        updateMaxIncomeDay()

        // 默认选中最后一条真实数据；指定了日期时优先选中 dataTime 相同的那条
        var defaultPosition = lastRealIndex
        if (!targetDate.isNullOrEmpty()) {
            val targetIndex =
                data.indexOfFirst { !it.isPlaceholder && it.date == targetDate }
            if (targetIndex >= 0) {
                defaultPosition = targetIndex
            }
        }

        // 同步记录当前选中位置，避免首次进入时 alignSlotMetricsWithViewport
        // 等延迟回调读到初始值 0，导致默认选中错位到第一条
        currentCenterPosition = defaultPosition

        recyclerView.scrollToPosition(defaultPosition)
        recyclerView.post {
            updateCenterItemByPosition(defaultPosition)
        }

        updateArrowButtonsState(defaultPosition)
    }

    private fun setupRangeButtons() {
        rangeGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == View.NO_ID) {
                return@setOnCheckedChangeListener
            }

            val range = rangeFromCheckedId(checkedId) ?: return@setOnCheckedChangeListener

            switchRange(range)
        }

        // 日历图下重复点击“日”仍需要重新渲染日历。
        btnDayRange.setOnClickListener {
            if (currentChartTab == ChartTab.CALENDAR) {
                calendarHelper.render(currentRange.toCalendarRange())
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

    /** 把顶部的维度枚举转换成日历图使用的维度 */
    private fun TimeRange.toCalendarRange(): CalendarRange = when (this) {
        TimeRange.DAY -> CalendarRange.DAY
        TimeRange.WEEK -> CalendarRange.WEEK
        TimeRange.MONTH -> CalendarRange.MONTH
        TimeRange.YEAR -> CalendarRange.YEAR
    }

    private fun switchRange(range: TimeRange, force: Boolean = false) {
        if (!force && currentRange == range) {
            return
        }

        // 切换时间维度：清空共用缓存，保证每次重新获取；
        // 只在日历图与走势图之间切换（时间维度不变）时才复用缓存
        CalendarMockRepository.clearCache()

        currentRange = range
        updateRangeTextColors()
        updateSelectorVisibility()

        recyclerView.stopScroll()
        pendingTargetPosition = RecyclerView.NO_POSITION
        isArrowScrolling = false

        // 日历图下切换“日 / 周 / 月 / 年”维度时，重新加载并刷新日历内容
        if (currentChartTab == ChartTab.CALENDAR) {
            calendarHelper.render(currentRange.toCalendarRange())
            return
        }

        bindTrendData(loadTrendData(range))
    }

    /**
     * 日历图的年视图不支持左右切换，
     * 选中“年”时整块日期 / 箭头区域直接隐藏。
     */
    private fun updateSelectorVisibility() {
        val hideSelector =
            currentChartTab == ChartTab.CALENDAR &&
                    currentRange == TimeRange.YEAR

        selectorLayout.visibility =
            if (hideSelector) View.GONE else View.VISIBLE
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

        val previousTab = currentChartTab
        currentChartTab = tab
        updateChartTabStyle()
        updateSelectorVisibility()

        val showTrend = tab == ChartTab.TREND

        chartContainer.visibility = if (showTrend) View.VISIBLE else View.GONE
        tvIncome.visibility = if (showTrend) View.VISIBLE else View.GONE
        bottomDateRow.visibility = if (showTrend) View.VISIBLE else View.GONE
        tvMaxIncomeDay.visibility = if (showTrend) View.VISIBLE else View.GONE
        calendarHelper.setVisible(!showTrend)
        trendSpacer.visibility = if (showTrend) View.VISIBLE else View.GONE

        recyclerView.stopScroll()

        if (showTrend) {
            // 日 / 周视图：从日历图切到走势图时记录当前选中项的 date，
            // 在走势图数据中查找 date 与 dataTime 一致的 item 并默认选中
            val calendarSelectedDate =
                if (previousTab == ChartTab.CALENDAR) {
                    when (currentRange) {
                        TimeRange.DAY -> calendarHelper.dayViewGetSelectedDate()
                        TimeRange.WEEK -> calendarHelper.weekViewGetSelectedDate()
                        TimeRange.MONTH -> calendarHelper.monthViewGetSelectedDate()
                        TimeRange.YEAR -> calendarHelper.yearViewGetSelectedDate()
                        else -> null
                    }
                } else {
                    null
                }

            // 每次切换到走势图都通过 loadTrendData 取数：
            // 时间维度不变时命中 Repository 缓存，不会重新读取 assets 文件
            bindTrendData(loadTrendData(currentRange), calendarSelectedDate)
        } else {
            when {
                previousTab == ChartTab.TREND &&
                        currentRange == TimeRange.DAY -> {
                    // 日视图：从走势图切到日历图时记录当前选中项的 dataTime 与 calendarDate，
                    // 定位到对应月份及 date 与 dataTime 一致的格子并选中
                    val trendItem =
                        data.getOrNull(currentCenterPosition)
                            ?.takeIf { !it.isPlaceholder }
                    val dataTime = trendItem?.date
                    val calendarDate = dataTime?.let {
                        DayTrendDataHelper(this).dayTrendFindCalendarDate(it)
                    }

                    calendarHelper.render(currentRange.toCalendarRange())
                    if (!dataTime.isNullOrEmpty() &&
                        !calendarDate.isNullOrEmpty()
                    ) {
                        calendarHelper.dayViewSelectDate(calendarDate, dataTime)
                    }
                }

                previousTab == ChartTab.TREND &&
                        currentRange == TimeRange.WEEK -> {
                    // 周视图：从走势图切到日历图时记录当前选中项的 dataTime 与 calendarDate，
                    // 定位到对应月份及 date 与 dataTime 一致的条目并选中
                    val trendItem =
                        data.getOrNull(currentCenterPosition)
                            ?.takeIf { !it.isPlaceholder }
                    val dataTime = trendItem?.date
                    val calendarDate = dataTime?.let {
                        WeekTrendDataHelper(this).weekTrendFindCalendarDate(it)
                    }

                    calendarHelper.render(currentRange.toCalendarRange())
                    if (!dataTime.isNullOrEmpty() &&
                        !calendarDate.isNullOrEmpty()
                    ) {
                        calendarHelper.weekViewSelectDate(calendarDate, dataTime)
                    }
                }

                previousTab == ChartTab.TREND &&
                        currentRange == TimeRange.MONTH -> {
                    // 月视图：从走势图切到日历图时记录当前选中项的 dataTime 与 calendarDate，
                    // 定位到对应年份及 date 与 dataTime 一致的月份条目并选中
                    val trendItem =
                        data.getOrNull(currentCenterPosition)
                            ?.takeIf { !it.isPlaceholder }
                    val dataTime = trendItem?.date
                    val calendarDate = dataTime?.let {
                        MonthTrendDataHelper(this).monthTrendFindCalendarDate(it)
                    }

                    calendarHelper.render(currentRange.toCalendarRange())
                    if (!dataTime.isNullOrEmpty() &&
                        !calendarDate.isNullOrEmpty()
                    ) {
                        calendarHelper.monthViewSelectDate(calendarDate, dataTime)
                    }
                }

                previousTab == ChartTab.TREND &&
                        currentRange == TimeRange.YEAR -> {
                    // 年视图：从走势图切到日历图时记录当前选中项的 dataTime，
                    // 在 calendarList 的 calendarCells 中查找 date 与 dataTime 一致的条目并选中
                    val trendItem =
                        data.getOrNull(currentCenterPosition)
                            ?.takeIf { !it.isPlaceholder }
                    val dataTime = trendItem?.date

                    calendarHelper.render(currentRange.toCalendarRange())
                    if (!dataTime.isNullOrEmpty()) {
                        calendarHelper.yearViewSelectDate(dataTime)
                    }
                }

                else -> {
                    // 时间维度不变，日历图同样通过 Repository 缓存取数据
                    calendarHelper.render(currentRange.toCalendarRange())
                }
            }
        }
    }

    private fun updateChartTabStyle() {
        applyChartTabStyle(tabCalendar, currentChartTab == ChartTab.CALENDAR)
        applyChartTabStyle(tabTrend, currentChartTab == ChartTab.TREND)
    }

    private fun applyChartTabStyle(button: TextView, isSelected: Boolean) {
        if (isSelected) {
            button.setBackgroundResource(R.drawable.bg_chart_tab_selected)
            button.setTextColor(Color.parseColor("#FF333333"))
            button.setTypeface(null, Typeface.BOLD)
        } else {
            button.background = null
            button.setTextColor(Color.parseColor("#FF8B8C8E"))
            button.setTypeface(null, Typeface.NORMAL)
        }
    }

    private fun setupDateArrows() {
        btnPrevDay.setOnClickListener {
            if (currentChartTab == ChartTab.CALENDAR) {
                // 年视图不切换区间
                if (currentRange == TimeRange.YEAR) {
                    return@setOnClickListener
                }
                calendarHelper.move(-1, currentRange.toCalendarRange())
            } else {
                moveToDay(-1)
            }
        }

        btnNextDay.setOnClickListener {
            if (currentChartTab == ChartTab.CALENDAR) {
                // 年视图不切换区间
                if (currentRange == TimeRange.YEAR) {
                    return@setOnClickListener
                }
                calendarHelper.move(1, currentRange.toCalendarRange())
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
