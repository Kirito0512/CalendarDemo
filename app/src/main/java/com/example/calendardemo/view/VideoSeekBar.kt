package com.example.calendardemo.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.appcompat.widget.AppCompatSeekBar
import kotlin.math.abs
import kotlin.math.max

/** 视频进度条；仍使用标准 SeekBar.OnSeekBarChangeListener 接收进度和拖动事件。 */
class VideoSeekBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.appcompat.R.attr.seekBarStyle
) : AppCompatSeekBar(context, attrs, defStyleAttr) {

    companion object {
        /** 未选中时的轨道圆角半径，单位 dp。 */
        const val NORMAL_CORNER_RADIUS_DP: Float = 2f

        /** 选中（长按或拖动）时的轨道圆角半径，单位 dp。 */
        const val ACTIVE_CORNER_RADIUS_DP: Float = 8f

        // 全局样式配置，建议在创建 View 前修改；颜色格式为 ARGB。
        /** 未选中：已播放区域，40% 白色。 */
        @JvmField var NORMAL_PLAYED_COLOR: Int = 0x66FFFFFF

        /** 未选中：未播放区域，20% 白色。 */
        @JvmField var NORMAL_UNPLAYED_COLOR: Int = 0x33FFFFFF

        /** 选中（长按或拖动）：已播放区域，60% 白色。 */
        @JvmField var ACTIVE_PLAYED_COLOR: Int = 0x99FFFFFF.toInt()

        /** 选中（长按或拖动）：未播放区域，40% 白色。 */
        @JvmField var ACTIVE_UNPLAYED_COLOR: Int = 0x66FFFFFF

        /** 指示器颜色；未选中时不绘制指示器。 */
        @JvmField var THUMB_COLOR: Int = Color.WHITE

        /** 指示器直径，单位 dp；在创建 View 前设置为正数。 */
        @JvmField var THUMB_DIAMETER_DP: Float = 18f
    }

    // 尺寸在初始化时固定，保证占位 thumb、边距与实际绘制一致。
    private val thumbDiameterPx = dp(THUMB_DIAMETER_DP)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val track = RectF()
    private val trackClip = Path()
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var touching = false
    private var expanded = false
    private val expandOnLongPress = Runnable {
        if (touching && isEnabled) setExpanded(true)
    }
    // 是否已经进入拖动状态
    private var isDragging = false

    init {
        // 保留 48dp 触摸区域，视觉轨道的高度独立绘制。
        minimumHeight = dp(48f).toInt()
        layoutDirection = LAYOUT_DIRECTION_LTR
        background = null
        splitTrack = false
        val inset = kotlin.math.ceil(thumbDiameterPx / 2f).toInt()
        setPadding(max(paddingLeft, inset), paddingTop, max(paddingRight, inset), paddingBottom)
        // 透明占位 thumb 使原生触摸计算与自绘滑块中心保持一致。
        thumb = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setSize(thumbDiameterPx.toInt(), thumbDiameterPx.toInt())
        }
        thumbOffset = thumbDiameterPx.toInt() / 2
    }

    private fun dp(value: Float) = value * resources.displayMetrics.density

    private fun setExpanded(value: Boolean) {
        if (expanded != value) {
            expanded = value
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val left = paddingLeft.toFloat()
        val right = (width - paddingRight).toFloat()
        if (right <= left) return
        val centerY = paddingTop + (height - paddingTop - paddingBottom) / 2f
        val trackHeight = dp(if (expanded) 8f else 1f)
        val radius = dp(if (expanded) ACTIVE_CORNER_RADIUS_DP else NORMAL_CORNER_RADIUS_DP)
        val minimum = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) min else 0
        val fraction = if (max > minimum) {
            ((progress - minimum).toFloat() / (max - minimum)).coerceIn(0f, 1f)
        } else 0f
        val thumbX = left + (right - left) * fraction
        track.set(left, centerY - trackHeight / 2, right, centerY + trackHeight / 2)
        trackClip.reset()
        trackClip.addRoundRect(track, radius, radius, Path.Direction.CW)
        val checkpoint = canvas.save()
        canvas.clipPath(trackClip)
        // 两段分别绘制，避免半透明白色叠加后改变指定的透明度。
        paint.color = if (expanded) ACTIVE_PLAYED_COLOR else NORMAL_PLAYED_COLOR
        canvas.drawRect(left, track.top, thumbX, track.bottom, paint)
        paint.color = if (expanded) ACTIVE_UNPLAYED_COLOR else NORMAL_UNPLAYED_COLOR
        canvas.drawRect(thumbX, track.top, right, track.bottom, paint)
        canvas.restoreToCount(checkpoint)
        if (expanded) {
            paint.color = THUMB_COLOR
            canvas.drawCircle(thumbX, centerY, thumbDiameterPx / 2f, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touching = true
                downX = event.x
                downY = event.y
                isDragging = false
                removeCallbacks(expandOnLongPress)
                postDelayed(expandOnLongPress, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - downX) > touchSlop) {
                    isDragging = true
                    removeCallbacks(expandOnLongPress)
                    setExpanded(true)
                } else if (abs(event.y - downY) > touchSlop) {
                    removeCallbacks(expandOnLongPress)
                }
            }
        }
        val handled = if (isDragging) {
            super.onTouchEvent(event)
        } else {
            true
        }
        if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL || !handled) {
            touching = false
            removeCallbacks(expandOnLongPress)
            setExpanded(false)
        }
        return handled
    }

    override fun onDetachedFromWindow() {
        touching = false
        removeCallbacks(expandOnLongPress)
        setExpanded(false)
        super.onDetachedFromWindow()
    }
}
