package com.example.calendardemo

import android.graphics.Color
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.calendardemo.view.IncomeCalendarView
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.random.Random

class IncomeCalendarActivity : AppCompatActivity() {

    private lateinit var tvMonthTitle: TextView
    private lateinit var btnPrevMonth: ImageButton
    private lateinit var btnNextMonth: ImageButton
    private lateinit var incomeCalendarView: IncomeCalendarView

    private val monthFormatter = DateTimeFormatter.ofPattern("yyyy年MM月")
    private val incomeData = generateYearIncomeData(2026)
    private val minMonth = YearMonth.of(2026, 1)
    private val maxMonth = YearMonth.of(2026, 12)

    private var currentMonth = YearMonth.of(2026, 4)
    private var selectedDate = currentMonth.atEndOfMonth()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_income_calendar)

        tvMonthTitle = findViewById(R.id.tvMonthTitle)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        incomeCalendarView = findViewById(R.id.incomeCalendarView)

        btnPrevMonth.setOnClickListener {
            if (currentMonth > minMonth) {
                showMonth(currentMonth.minusMonths(1))
            }
        }

        btnNextMonth.setOnClickListener {
            if (currentMonth < maxMonth) {
                showMonth(currentMonth.plusMonths(1))
            }
        }

        incomeCalendarView.onDateSelected = { date ->
            selectedDate = date
        }

        showMonth(currentMonth)
    }

    private fun showMonth(month: YearMonth) {
        currentMonth = month.coerceIn(minMonth, maxMonth)
        selectedDate = currentMonth.atEndOfMonth()

        tvMonthTitle.text = currentMonth.format(monthFormatter)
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

    private fun generateYearIncomeData(year: Int): Map<LocalDate, Float> {
        val random = Random(202604)
        val result = linkedMapOf<LocalDate, Float>()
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
            val month = YearMonth.of(year, monthValue)
            for (day in 1..month.lengthOfMonth()) {
                val date = month.atDay(day)
                val isWeekend = date.dayOfWeek.value >= 6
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
