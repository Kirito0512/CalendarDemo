package com.example.calendardemo.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import com.example.calendardemo.util.DateUtils
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

class IncomeCalendarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /** 日期使用 ISO 字符串 yyyy-MM-dd */
    var onDateSelected: ((String) -> Unit)? = null

    private val weekLabels = arrayOf("日", "一", "二", "三", "四", "五", "六")
    private val incomeData = mutableMapOf<String, Float>()
    private val touchCells = mutableListOf<CalendarCell>()

    private var currentMonth = "2026-04"
    private var selectedDate =
        DateUtils.dateOf(
            currentMonth,
            DateUtils.daysInMonth(currentMonth)
        )

    private val weekPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A8D93")
            textAlign = Paint.Align.CENTER
            textSize = sp(22f)
        }

    private val dayPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = sp(24f)
            typeface = Typeface.DEFAULT_BOLD
        }

    private val incomePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = sp(19f)
            typeface = Typeface.DEFAULT_BOLD
        }

    private val cellPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

    private val cellRect = RectF()

    private val horizontalPadding = dp(4f)
    private val weekLabelHeight = dp(42f)
    private val weekToGridGap = dp(10f)
    private val colGap = dp(6f)
    private val rowGap = dp(12f)
    private val cellRadius = dp(12f)

    fun setMonthData(
        month: String,
        incomeData: Map<String, Float>,
        selectedDate: String
    ) {
        currentMonth = month
        this.selectedDate = selectedDate
        this.incomeData.clear()
        this.incomeData.putAll(incomeData)
        requestLayout()
        invalidate()
    }

    override fun onMeasure(
        widthMeasureSpec: Int,
        heightMeasureSpec: Int
    ) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight =
            paddingTop +
                weekLabelHeight +
                weekToGridGap +
                getRowCount() * resolveCellHeight(width) +
                (getRowCount() - 1).coerceAtLeast(0) * rowGap +
                paddingBottom

        setMeasuredDimension(
            width,
            resolveSize(
                desiredHeight.toInt(),
                heightMeasureSpec
            )
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val availableWidth =
            width - paddingStart - paddingEnd - horizontalPadding * 2f
        val cellWidth =
            (availableWidth - colGap * 6f) / 7f
        val cellHeight = resolveCellHeight(width)
        val startX = paddingStart + horizontalPadding
        val weekBaseline =
            paddingTop + weekLabelHeight / 2f - centerTextOffset(weekPaint)

        for (i in weekLabels.indices) {
            canvas.drawText(
                weekLabels[i],
                startX + i * (cellWidth + colGap) + cellWidth / 2f,
                weekBaseline,
                weekPaint
            )
        }

        touchCells.clear()
        val gridTop = paddingTop + weekLabelHeight + weekToGridGap
        val firstDate = getFirstGridDate()
        val totalDays = getRowCount() * 7

        for (index in 0 until totalDays) {
            val row = index / 7
            val col = index % 7
            val date = DateUtils.addDays(firstDate, index)
            val x = startX + col * (cellWidth + colGap)
            val y = gridTop + row * (cellHeight + rowGap)

            cellRect.set(x, y, x + cellWidth, y + cellHeight)
            touchCells.add(CalendarCell(date, RectF(cellRect)))
            drawCell(canvas, date, cellRect)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) {
            return true
        }

        val touchedCell =
            touchCells.firstOrNull {
                it.rect.contains(event.x, event.y)
            }

        if (touchedCell != null &&
            DateUtils.monthOf(touchedCell.date) == currentMonth
        ) {
            selectedDate = touchedCell.date
            invalidate()
            onDateSelected?.invoke(touchedCell.date)
        }

        return true
    }

    private fun drawCell(
        canvas: Canvas,
        date: String,
        rect: RectF
    ) {
        val isCurrentMonth = date.startsWith("$currentMonth-")
        val isSelected = date == selectedDate
        val income = incomeData[date] ?: 0f

        if (isCurrentMonth) {
            cellPaint.color =
                when {
                    isSelected -> Color.parseColor("#AEB4BF")
                    income > 0f -> Color.parseColor("#FDECEF")
                    else -> Color.parseColor("#F4F4F5")
                }

            canvas.drawRoundRect(
                rect,
                cellRadius,
                cellRadius,
                cellPaint
            )
        }

        dayPaint.color =
            when {
                isSelected -> Color.WHITE
                isCurrentMonth -> Color.parseColor("#33363C")
                else -> Color.parseColor("#AFB2BA")
            }

        incomePaint.color =
            when {
                isSelected -> Color.WHITE
                !isCurrentMonth -> {
                    if (income > 0f) {
                        Color.parseColor("#F1A2B1")
                    } else {
                        Color.parseColor("#A9ACB3")
                    }
                }
                income > 0f -> Color.parseColor("#E5334E")
                else -> Color.parseColor("#3D4046")
            }

        val dayBaseline =
            rect.top + rect.height() * 0.36f - centerTextOffset(dayPaint)
        val incomeBaseline =
            rect.top + rect.height() * 0.74f - centerTextOffset(incomePaint)

        drawFittedText(
            canvas = canvas,
            text = DateUtils.dayOfMonth(date).toString(),
            x = rect.centerX(),
            y = dayBaseline,
            paint = dayPaint,
            maxWidth = rect.width() * 0.82f
        )
        drawFittedText(
            canvas = canvas,
            text = formatIncome(income),
            x = rect.centerX(),
            y = incomeBaseline,
            paint = incomePaint,
            maxWidth = rect.width() * 0.9f
        )
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: Paint,
        maxWidth: Float
    ) {
        val originalSize = paint.textSize
        val minSize = sp(12f)

        while (paint.measureText(text) > maxWidth &&
            paint.textSize > minSize
        ) {
            paint.textSize -= sp(1f)
        }

        canvas.drawText(text, x, y, paint)
        paint.textSize = originalSize
    }

    private fun getFirstGridDate(): String {
        val firstDay = DateUtils.dateOf(currentMonth, 1)
        // 0 = 周日，与 weekLabels 的排列保持一致
        val leadingDays = DateUtils.dayOfWeekIndex(firstDay)
        return DateUtils.addDays(firstDay, -leadingDays)
    }

    private fun getRowCount(): Int {
        val firstDay = DateUtils.dateOf(currentMonth, 1)
        val leadingDays = DateUtils.dayOfWeekIndex(firstDay)
        val totalSlots = leadingDays + DateUtils.daysInMonth(currentMonth)
        return ceil(totalSlots / 7f).toInt()
    }

    private fun resolveCellHeight(width: Int): Float {
        val availableWidth =
            width - paddingStart - paddingEnd - horizontalPadding * 2f
        val cellWidth =
            (availableWidth - colGap * 6f) / 7f
        return cellWidth * 1.45f
    }

    private fun formatIncome(value: Float): String {
        if (abs(value) < 0.005f) {
            return "0.00"
        }
        return String.format(Locale.US, "+%.2f", value)
    }

    private fun centerTextOffset(paint: Paint): Float {
        val metrics = paint.fontMetrics
        return (metrics.ascent + metrics.descent) / 2f
    }

    private fun dp(value: Float): Float {
        return value * resources.displayMetrics.density
    }

    private fun sp(value: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            value,
            resources.displayMetrics
        )
    }

    private data class CalendarCell(
        val date: String,
        val rect: RectF
    )
}
