package com.example.calendardemo.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class CenterDashedLineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val dashPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(1f)
            color = 0xFFCED2D9.toInt()
            pathEffect = DashPathEffect(
                floatArrayOf(dp(4f), dp(4f)),
                0f
            )
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val y = height / 2f
        val startX = paddingLeft.toFloat()
        val endX = (width - paddingRight).toFloat()
        canvas.drawLine(startX, y, endX, y, dashPaint)
    }

    private fun dp(value: Float): Float {
        return value * resources.displayMetrics.density
    }
}
