package com.example.calendardemo

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.example.calendardemo.data.IncomeItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    companion object {
        private const val DAYS_ON_SCREEN = 33
        private const val SIDE_PLACEHOLDER_COUNT = 16

        private const val DAY_REAL_DATA_COUNT = 180
        private const val WEEK_REAL_DATA_COUNT = 400
        private const val MONTH_REAL_DATA_COUNT = 50
        private const val YEAR_REAL_DATA_COUNT = 10
    }

    private enum class TimeRange {
        DAY,
        WEEK,
        MONTH,
        YEAR
    }

    private lateinit var recyclerView: RecyclerView

    private lateinit var tvDate: TextView
    private lateinit var btnPrevDay: TextView
    private lateinit var btnNextDay: TextView

    private lateinit var btnDayRange: TextView
    private lateinit var btnWeekRange: TextView
    private lateinit var btnMonthRange: TextView
    private lateinit var btnYearRange: TextView

    private lateinit var tvIncome: TextView
    private lateinit var tvMaxIncomeDay: TextView
    private lateinit var tvLeftDate: TextView
    private lateinit var tvCenterDate: TextView
    private lateinit var tvRightDate: TextView

    private lateinit var adapter: IncomeAdapter
    private lateinit var snapHelper: LinearSnapHelper
    private lateinit var layoutManager: LinearLayoutManager

    private val data = mutableListOf<IncomeItem>()
    private val rangeDataMap = mutableMapOf<TimeRange, List<IncomeItem>>()

    private var currentRange = TimeRange.DAY
    private var currentCenterPosition = 0
    private var pendingTargetPosition = RecyclerView.NO_POSITION
    private var isArrowScrolling = false
    private var itemSlotWidthPx = 0

    private val fullDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val headerDateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日")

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

        btnDayRange = findViewById(R.id.btnDayRange)
        btnWeekRange = findViewById(R.id.btnWeekRange)
        btnMonthRange = findViewById(R.id.btnMonthRange)
        btnYearRange = findViewById(R.id.btnYearRange)

        tvIncome = findViewById(R.id.tvIncome)
        tvMaxIncomeDay = findViewById(R.id.tvMaxIncomeDay)
        tvLeftDate = findViewById(R.id.tvLeftDate)
        tvCenterDate = findViewById(R.id.tvCenterDate)
        tvRightDate = findViewById(R.id.tvRightDate)

        prepareRangeData()
        setupRecyclerView()
        setupDateArrows()
        setupRangeButtons()

        switchRange(TimeRange.DAY, force = true)
    }

    private fun prepareRangeData() {
        rangeDataMap[TimeRange.DAY] = generateRangeData(DAY_REAL_DATA_COUNT)
        rangeDataMap[TimeRange.WEEK] = generateRangeData(WEEK_REAL_DATA_COUNT)
        rangeDataMap[TimeRange.MONTH] = generateRangeData(MONTH_REAL_DATA_COUNT)
        rangeDataMap[TimeRange.YEAR] = generateRangeData(YEAR_REAL_DATA_COUNT)
    }

    private fun setupRangeButtons() {
        btnDayRange.setOnClickListener {
            switchRange(TimeRange.DAY)
        }

        btnWeekRange.setOnClickListener {
            switchRange(TimeRange.WEEK)
        }

        btnMonthRange.setOnClickListener {
            switchRange(TimeRange.MONTH)
        }

        btnYearRange.setOnClickListener {
            switchRange(TimeRange.YEAR)
        }
    }

    private fun switchRange(range: TimeRange, force: Boolean = false) {
        if (!force && currentRange == range) {
            return
        }

        currentRange = range
        updateRangeButtonsStyle()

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
            (firstRealIndex + getCurrentRealDataCount() / 2)
                .coerceIn(firstRealIndex, lastRealIndex)

        recyclerView.scrollToPosition(defaultPosition)
        recyclerView.post {
            updateCenterItemByPosition(defaultPosition)
        }
    }

    private fun updateRangeButtonsStyle() {
        applyRangeButtonState(btnDayRange, currentRange == TimeRange.DAY)
        applyRangeButtonState(btnWeekRange, currentRange == TimeRange.WEEK)
        applyRangeButtonState(btnMonthRange, currentRange == TimeRange.MONTH)
        applyRangeButtonState(btnYearRange, currentRange == TimeRange.YEAR)
    }

    private fun applyRangeButtonState(button: TextView, isSelected: Boolean) {
        if (isSelected) {
            button.setBackgroundResource(R.drawable.bg_range_selected)
            button.setTextColor(Color.parseColor("#1976D2"))
        } else {
            button.setBackgroundResource(R.drawable.bg_range_unselected)
            button.setTextColor(Color.parseColor("#30323A"))
        }
    }

    private fun setupDateArrows() {
        btnPrevDay.setOnClickListener {
            moveToDay(-1)
        }

        btnNextDay.setOnClickListener {
            moveToDay(1)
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
            "最大收益/亏损：${maxAbsItem.date.format(fullDateFormatter)}  $amountText"
    }

    private fun generateRangeData(realDataCount: Int): List<IncomeItem> {
        val result = mutableListOf<IncomeItem>()

        val realStartDate =
            LocalDate.now().minusDays((realDataCount / 2).toLong())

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
                    date = realStartDate.minusDays(
                        (SIDE_PLACEHOLDER_COUNT - i).toLong()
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
                    date = realStartDate.plusDays(i.toLong()),
                    income = income
                )
            )
        }

        val realEndDate =
            realStartDate.plusDays((realDataCount - 1).toLong())

        repeat(SIDE_PLACEHOLDER_COUNT) { i ->
            result.add(
                IncomeItem(
                    date = realEndDate.plusDays((i + 1).toLong()),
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
            GridLayoutManager(
                this,
                1,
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

        recyclerView.clipToPadding = false
        recyclerView.setPadding(
            paddingStart,
            recyclerView.paddingTop,
            paddingEnd,
            recyclerView.paddingBottom
        )

        snapHelper = LinearSnapHelper()
        snapHelper.attachToRecyclerView(recyclerView)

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

                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        if (pendingTargetPosition != RecyclerView.NO_POSITION) {
                            val target = pendingTargetPosition
                            pendingTargetPosition = RecyclerView.NO_POSITION
                            isArrowScrolling = false
                            updateCenterItemByPosition(target)
                        } else {
                            isArrowScrolling = false
                            updateCenterItemFromSnap()
                        }
                    }
                }
            }
        )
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

        val item = data[position]

        if (item.isPlaceholder) {
            return
        }

        tvDate.text = item.date.format(headerDateFormatter)
        tvIncome.text = formatIncome(item.income)

        if (item.income > 0f) {
            tvIncome.setTextColor(
                Color.parseColor("#E53935")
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

        tvCenterDate.text =
            selectedItem.date.format(fullDateFormatter)
        tvCenterDate.visibility = View.VISIBLE

        val leftPos =
            layoutManager.findFirstCompletelyVisibleItemPosition()
        val rightPos =
            layoutManager.findLastCompletelyVisibleItemPosition()

        if (leftPos == RecyclerView.NO_POSITION) {
            tvLeftDate.visibility = View.INVISIBLE
        } else {
            val leftView =
                layoutManager.findViewByPosition(leftPos)
            val leftGap =
                if (leftView != null) {
                    leftView.left - recyclerView.left
                } else {
                    Int.MAX_VALUE
                }

            if (leftGap > itemSlotWidthPx) {
                tvLeftDate.visibility = View.INVISIBLE
            } else {
                val leftItem = data.getOrNull(leftPos)
                if (leftItem != null &&
                    !leftItem.isPlaceholder
                ) {
                    tvLeftDate.text =
                        leftItem.date.format(fullDateFormatter)
                    tvLeftDate.visibility = View.VISIBLE
                } else {
                    tvLeftDate.visibility = View.INVISIBLE
                }
            }
        }

        if (rightPos == RecyclerView.NO_POSITION) {
            tvRightDate.visibility = View.INVISIBLE
        } else {
            val rightView =
                layoutManager.findViewByPosition(rightPos)
            val rightGap =
                if (rightView != null) {
                    recyclerView.right - rightView.right
                } else {
                    Int.MAX_VALUE
                }

            if (rightGap > itemSlotWidthPx) {
                tvRightDate.visibility = View.INVISIBLE
            } else {
                val rightItem = data.getOrNull(rightPos)
                if (rightItem != null &&
                    !rightItem.isPlaceholder
                ) {
                    tvRightDate.text =
                        rightItem.date.format(fullDateFormatter)
                    tvRightDate.visibility = View.VISIBLE
                } else {
                    tvRightDate.visibility = View.INVISIBLE
                }
            }
        }
    }
}
