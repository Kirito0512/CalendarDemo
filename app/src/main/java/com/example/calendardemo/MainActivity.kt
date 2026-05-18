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
        private const val REAL_DATA_DAYS = 1000
    }

    private lateinit var recyclerView: RecyclerView

    private lateinit var tvDate: TextView
    private lateinit var btnPrevDay: TextView
    private lateinit var btnNextDay: TextView

    private lateinit var tvIncome: TextView
    private lateinit var tvMaxIncomeDay: TextView
    private lateinit var tvLeftDate: TextView
    private lateinit var tvCenterDate: TextView
    private lateinit var tvRightDate: TextView

    private lateinit var adapter: IncomeAdapter
    private lateinit var snapHelper: LinearSnapHelper
    private lateinit var layoutManager: LinearLayoutManager

    private val data = mutableListOf<IncomeItem>()

    private var currentCenterPosition = 0
    private var pendingTargetPosition = RecyclerView.NO_POSITION
    private var isArrowScrolling = false
    private var itemSlotWidthPx = 0
    private val fullDateFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd")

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
        tvIncome = findViewById(R.id.tvIncome)
        tvMaxIncomeDay = findViewById(R.id.tvMaxIncomeDay)
        tvLeftDate = findViewById(R.id.tvLeftDate)
        tvCenterDate = findViewById(R.id.tvCenterDate)
        tvRightDate = findViewById(R.id.tvRightDate)

        generateData()
        updateMaxIncomeDay()

        setupRecyclerView()
        setupDateArrows()
    }

    private fun setupDateArrows() {
        // 左右箭头只负责发出“按天切换”的意图：
        // -1 表示上一天，+1 表示下一天
        btnPrevDay.setOnClickListener {
            moveToDay(-1)
        }
        btnNextDay.setOnClickListener {
            moveToDay(1)
        }
    }

    private fun moveToDay(offset: Int) {
        // 防抖：当前还在箭头滚动动画中时，忽略重复点击，避免连点导致的卡顿/跳动
        if (data.isEmpty() || isArrowScrolling) return

        val basePosition =
            currentCenterPosition.coerceIn(
                firstRealIndex,
                lastRealIndex
            )

        // 基于“当前中线选中项”计算目标天，并用 coerceIn 防止越界
        val target =
            (basePosition + offset)
                .coerceIn(firstRealIndex, lastRealIndex)

        if (target == basePosition) return

        // 记录这次箭头切换的目标位置，供 IDLE 回调时做最终收敛更新
        recyclerView.stopScroll()
        pendingTargetPosition = target

        // 优先走“精确像素平滑滚动”：
        // 若目标 item 已在可见区域，直接计算它到中线的距离并 smoothScrollBy 到位，
        // 这样可减少 smoothScrollToPosition 带来的二次吸附和卡顿感
        val targetView =
            layoutManager.findViewByPosition(target)

        if (targetView != null) {
            val distance =
                snapHelper.calculateDistanceToFinalSnap(
                    layoutManager,
                    targetView
                )

            if (distance != null) {
                if (distance[0] == 0 &&
                    distance[1] == 0
                ) {
                    // 目标本来就已经在中线，直接更新 UI/选中态即可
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

        // 回退方案：目标不在可见区时，先按 position 平滑滚动过去
        isArrowScrolling = true
        recyclerView.smoothScrollToPosition(target)
    }

    private fun updateMaxIncomeDay() {
        val maxAbsItem =
            data.filter { !it.isPlaceholder }
                .maxByOrNull { abs(it.income) }
                ?: return

        val amountText =
            String.format("%.2f", maxAbsItem.income)

        tvMaxIncomeDay.text =
            "最大收益/亏损：${maxAbsItem.date}  $amountText"
    }

    private fun generateData() {
        data.clear()

        val realStartDate =
            LocalDate.now().minusDays(100)
        val zeroIncomeCount =
            (REAL_DATA_DAYS * 0.2f).toInt()
        val zeroIncomeIndexSet =
            (0 until REAL_DATA_DAYS)
                .shuffled()
                .take(zeroIncomeCount)
                .toHashSet()

        repeat(SIDE_PLACEHOLDER_COUNT) { i ->
            data.add(
                IncomeItem(
                    date = realStartDate.minusDays(
                        (SIDE_PLACEHOLDER_COUNT - i).toLong()
                    ),
                    income = 0f,
                    isPlaceholder = true
                )
            )
        }

        for (i in 0 until REAL_DATA_DAYS) {
            val income =
                if (zeroIncomeIndexSet.contains(i)) {
                    0f
                } else {
                    randomNonZeroIncome()
                }

            data.add(
                IncomeItem(
                    date = realStartDate.plusDays(i.toLong()),
                    income = income
                )
            )
        }

        val realEndDate =
            realStartDate.plusDays((REAL_DATA_DAYS - 1).toLong())

        repeat(SIDE_PLACEHOLDER_COUNT) { i ->
            data.add(
                IncomeItem(
                    date = realEndDate.plusDays((i + 1).toLong()),
                    income = 0f,
                    isPlaceholder = true
                )
            )
        }
    }

    private fun randomNonZeroIncome(): Float {
        var value: Int
        do {
            value = (-100..100).random()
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

        // 保证每个 item 宽度一致；除不尽的余数像素分摊到左右边距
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

        val defaultPosition = firstRealIndex + 100
        recyclerView.scrollToPosition(defaultPosition)

        recyclerView.post {
            updateCenterItemFromSnap()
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
                        // 滑动过程中实时刷新顶部日期/收益和底部三个日期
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

                    if (newState ==
                        RecyclerView.SCROLL_STATE_IDLE
                    ) {
                        // 箭头触发的滚动：以 pendingTargetPosition 作为“最终真值”，
                        // 不依赖这次 snap 计算结果，避免偶发偏到下一项
                        if (pendingTargetPosition !=
                            RecyclerView.NO_POSITION
                        ) {
                            val target = pendingTargetPosition
                            pendingTargetPosition = RecyclerView.NO_POSITION
                            isArrowScrolling = false
                            updateCenterItemByPosition(target)
                        } else {
                            // 手势滚动：以 SnapHelper 当前中心项为准更新 UI/选中态
                            isArrowScrolling = false
                            updateCenterItemFromSnap()
                        }
                    }
                }
            }
        )
    }

    private fun updateCenterItemFromSnap() {
        // 普通滑动场景：读取当前中线中心 item，并转到统一的 UI 更新逻辑
        val centerView =
            snapHelper.findSnapView(layoutManager)
                ?: return

        val position =
            layoutManager.getPosition(centerView)

        updateCenterItemByPosition(position)
    }

    private fun updateCenterItemByPosition(
        position: Int
    ) {
        // 统一更新入口：无论来自箭头点击还是手势滑动，都在这里更新
        // 1. currentCenterPosition
        // 2. 顶部日期/金额/颜色
        // 3. 柱图选中态
        if (position < 0 ||
            position > data.lastIndex
        ) {
            return
        }

        currentCenterPosition = position

        val item = data[position]

        if (item.isPlaceholder) {
            return
        }

        tvDate.text = item.date.toString()
        tvIncome.text =
            String.format("%.2f", item.income)

        if (item.income >= 0) {
            tvIncome.setTextColor(
                Color.parseColor("#E53935")
            )
        } else {
            tvIncome.setTextColor(
                Color.parseColor("#4CAF50")
            )
        }

        adapter.setSelected(position)
        updateBottomDateLabels(position)
    }

    private fun updateBottomDateLabels(
        selectedPosition: Int
    ) {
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
