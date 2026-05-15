package com.example.calendardemo

import android.graphics.Color
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.example.calendardemo.data.IncomeItem
import java.time.LocalDate
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView

    private lateinit var tvDate: TextView
    private lateinit var btnPrevDay: TextView
    private lateinit var btnNextDay: TextView

    private lateinit var tvIncome: TextView
    private lateinit var tvMaxIncomeDay: TextView

    private lateinit var adapter: IncomeAdapter
    private lateinit var snapHelper: LinearSnapHelper
    private lateinit var layoutManager: LinearLayoutManager

    private val data = mutableListOf<IncomeItem>()

    private var currentCenterPosition = 0
    private var pendingTargetPosition = RecyclerView.NO_POSITION
    private var isArrowScrolling = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        tvDate = findViewById(R.id.tvDate)
        btnPrevDay = findViewById(R.id.btnPrevDay)
        btnNextDay = findViewById(R.id.btnNextDay)
        tvIncome = findViewById(R.id.tvIncome)
        tvMaxIncomeDay = findViewById(R.id.tvMaxIncomeDay)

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

        // 基于“当前中线选中项”计算目标天，并用 coerceIn 防止越界
        val target =
            (currentCenterPosition + offset)
                .coerceIn(0, data.lastIndex)

        if (target == currentCenterPosition) return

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
            data.maxByOrNull { abs(it.income) }
                ?: return

        val amountText =
            String.format("%.2f", maxAbsItem.income)

        tvMaxIncomeDay.text =
            "最大收益/亏损：${maxAbsItem.date}  $amountText"
    }

    private fun generateData() {
        val startDate = LocalDate.now().minusDays(100)

        for (i in 0..200) {
            data.add(
                IncomeItem(
                    date = startDate.plusDays(i.toLong()),
                    income = (-100..100).random().toFloat()
                )
            )
        }
    }

    private fun setupRecyclerView() {
        layoutManager =
            LinearLayoutManager(
                this,
                RecyclerView.HORIZONTAL,
                false
            )

        recyclerView.layoutManager = layoutManager

        adapter = IncomeAdapter(data)
        recyclerView.adapter = adapter
        (recyclerView.itemAnimator as? SimpleItemAnimator)
            ?.supportsChangeAnimations = false

        val screenWidth = resources.displayMetrics.widthPixels
        recyclerView.clipToPadding = false
        recyclerView.setPadding(
            screenWidth / 2,
            0,
            screenWidth / 2,
            0
        )

        snapHelper = LinearSnapHelper()
        snapHelper.attachToRecyclerView(recyclerView)

        val defaultPosition = 100
        recyclerView.scrollToPosition(defaultPosition)

        recyclerView.post {
            updateCenterItemFromSnap()
        }

        recyclerView.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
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
    }
}
