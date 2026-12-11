package com.example.calendardemo

import android.graphics.Color
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.calendardemo.util.DateUtils
import com.example.calendardemo.view.IncomeCalendarView
import java.util.Locale
import kotlin.random.Random

class IncomeCalendarActivity : AppCompatActivity() {

    private lateinit var tvMonthTitle: TextView
    private lateinit var btnPrevMonth: ImageButton
    private lateinit var btnNextMonth: ImageButton
    private lateinit var incomeCalendarView: IncomeCalendarView

    private val incomeData = generateYearIncomeData(2026)
    private val minMonth = "2026-01"
    private val maxMonth = "2026-12"

    private var currentMonth = "2026-04"
    private var selectedDate =
        DateUtils.dateOf(
            currentMonth,
            DateUtils.daysInMonth(currentMonth)
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_income_calendar)

        tvMonthTitle = findViewById(R.id.tvMonthTitle)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        incomeCalendarView = findViewById(R.id.incomeCalendarView)

        btnPrevMonth.setOnClickListener {
            if (currentMonth > minMonth) {
                showMonth(DateUtils.addMonths(currentMonth, -1))
            }
        }

        btnNextMonth.setOnClickListener {
            if (currentMonth < maxMonth) {
                showMonth(DateUtils.addMonths(currentMonth, 1))
            }
        }

        incomeCalendarView.onDateSelected = { date ->
            selectedDate = date
        }

        showMonth(currentMonth)
    }

    private fun showMonth(month: String) {
        currentMonth = month.coerceIn(minMonth, maxMonth)
        selectedDate =
            DateUtils.dateOf(
                currentMonth,
                DateUtils.daysInMonth(currentMonth)
            )

        tvMonthTitle.text = DateUtils.toChineseMonth(currentMonth)
        incomeCalendarView.setMonthData(
            month = currentMonth,
            incomeData = incomeData,
            selectedDate = selectedDate
        )
        updateArrowState()
    }

    private fun updateArrowState() {
        applyArrowState(
            button = btnPrevMonth,
            enabled = currentMonth > minMonth
        )
        applyArrowState(
            button = btnNextMonth,
            enabled = currentMonth < maxMonth
        )
    }

    private fun applyArrowState(
        button: ImageButton,
        enabled: Boolean
    ) {
        button.isEnabled = enabled
        button.alpha = if (enabled) 1f else 0.35f
        button.setColorFilter(
            Color.parseColor(
                if (enabled) "#111111" else "#AEB2BA"
            )
        )
    }

    private fun generateYearIncomeData(year: Int): Map<String, Float> {
        val random = Random(202604)
        val result = linkedMapOf<String, Float>()
        val commonAmounts =
            floatArrayOf(
                1.91f,
                3.82f,
                4.95f,
                4.96f,
                6.85f,
                6.86f,
                9.90f,
                9.91f
            )

        for (monthValue in 1..12) {
            val month =
                String.format(Locale.US, "%04d-%02d", year, monthValue)
            val dayCount = DateUtils.daysInMonth(month)

            for (day in 1..dayCount) {
                val date = DateUtils.dateOf(month, day)
                // 0 = 周日，6 = 周六
                val weekIndex = DateUtils.dayOfWeekIndex(date)
                val isWeekend = weekIndex == 0 || weekIndex == 6
                val zeroProbability =
                    if (isWeekend) {
                        0.72f
                    } else {
                        0.34f
                    }

                val income =
                    if (random.nextFloat() < zeroProbability) {
                        0f
                    } else if (random.nextFloat() < 0.7f) {
                        commonAmounts[random.nextInt(commonAmounts.size)]
                    } else {
                        random.nextInt(150, 1000) / 100f
                    }

                result[date] = income
            }
        }

        return result
    }
}
