package com.example.calendardemo

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.View.OnClickListener
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.data.IncomeItem
import com.example.calendardemo.databinding.ActivityMainBinding
import java.time.LocalDate
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView

    private lateinit var tvDate: TextView

    private lateinit var tvIncome: TextView

    private lateinit var tvMaxIncomeDay: TextView

    private lateinit var adapter: IncomeAdapter

    private lateinit var snapHelper: LinearSnapHelper

    private val data = mutableListOf<IncomeItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        recyclerView =
            findViewById(R.id.recyclerView)

        tvDate =
            findViewById(R.id.tvDate)

        tvIncome =
            findViewById(R.id.tvIncome)

        tvMaxIncomeDay =
            findViewById(R.id.tvMaxIncomeDay)

        generateData()
        updateMaxIncomeDay()

        setupRecyclerView()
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

        val startDate =
            LocalDate.now().minusDays(100)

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

        val layoutManager =
            LinearLayoutManager(
                this,
                RecyclerView.HORIZONTAL,
                false
            )

        recyclerView.layoutManager =
            layoutManager

        adapter =
            IncomeAdapter(data)

        recyclerView.adapter =
            adapter

        // 两边padding
        val screenWidth =
            resources.displayMetrics.widthPixels

        recyclerView.clipToPadding = false

        recyclerView.setPadding(
            screenWidth / 2,
            0,
            screenWidth / 2,
            0
        )

        // Snap
        snapHelper = LinearSnapHelper()

        snapHelper.attachToRecyclerView(recyclerView)

        // 默认滚到今天
        val defaultPosition = 100

        recyclerView.scrollToPosition(defaultPosition)

        recyclerView.post {

            updateCenterItem(layoutManager)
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

                    // 停止滚动后更新中心item
                    if (newState ==
                        RecyclerView.SCROLL_STATE_IDLE
                    ) {

                        updateCenterItem(layoutManager)
                    }
                }
            }
        )
    }

    private fun updateCenterItem(
        layoutManager: LinearLayoutManager
    ) {

        val centerView =
            snapHelper.findSnapView(layoutManager)
                ?: return

        val position =
            layoutManager.getPosition(centerView)

        val item =
            data[position]

        tvDate.text =
            item.date.toString()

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
