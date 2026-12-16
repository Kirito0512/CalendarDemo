package com.example.calendardemo

import android.content.Context
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.data.CalendarCellJson
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 日历图的 7 列网格适配器。
 *
 * 每个小方格展示 displayDate + income；非本月的日期淡化显示，
 * 选中日期用红色圆角块高亮。
 */
class CalendarGridAdapter(
    private val cells: MutableList<CalendarCellJson>,
    /** 当前选中格子的下标，-1 表示没有选中 */
    private var selectedIndex: Int,
    private val onCellClick: (CalendarCellJson, Int) -> Unit
) : RecyclerView.Adapter<CalendarGridAdapter.VH>() {

    companion object {
        /** type == "2" 本月日期，type == "1" 上月补位，type == "3" 下月补位 */
        private const val TYPE_PREVIOUS_MONTH = "1"
        private const val TYPE_NEXT_MONTH = "3"

        /** timeRangeType == "3" 表示本月未来日期 */
        private const val TIME_RANGE_TYPE_FUTURE = "3"
        private const val SELECTED_ELEVATION_DP = 4f
    }

    /** 加载态：只画空白占位格子，不展示文案、不可点击 */
    private var isLoading = false

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvDay: TextView = view.findViewById(R.id.tvDay)
        val tvIncome: TextView = view.findViewById(R.id.tvCellIncome)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)

        val holder = VH(view)
        view.setOnClickListener {
            if (isLoading) {
                return@setOnClickListener
            }

            val position = holder.adapterPosition
            if (position != RecyclerView.NO_POSITION &&
                position in cells.indices
            ) {
                val cell = cells[position]
                // 本月未来的日期不可点击
                if (cell.timeRangeType == TIME_RANGE_TYPE_FUTURE) {
                    return@setOnClickListener
                }
                onCellClick(cell, position)
            }
        }
        return holder
    }

    override fun getItemCount(): Int = cells.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val context = holder.itemView.context

        if (isLoading) {
            bindLoadingCell(holder, context)
            return
        }

        val cell = cells[position]
        val incomeValue =
            cell.income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val isSelected = position == selectedIndex

        val isFutureDate = cell.timeRangeType == TIME_RANGE_TYPE_FUTURE
        val isOutOfMonth =
            cell.type == TYPE_PREVIOUS_MONTH || cell.type == TYPE_NEXT_MONTH
        holder.itemView.isEnabled = !isFutureDate
        holder.itemView.isClickable = !isFutureDate

        holder.tvDay.text = displayDay(cell)

        // income 为 null 或空字符串（如周末）时不展示收益文案
        val isIncomeEmpty = cell.income.isNullOrEmpty()
        holder.tvIncome.visibility =
            if (isIncomeEmpty) View.GONE else View.VISIBLE
        holder.tvIncome.text =
            if (isIncomeEmpty) "" else formatIncome(cell.income)
        holder.tvIncome.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            incomeTextSizeSp(incomeValue)
        )

        // 背景颜色：上月 / 下月补位日纯白；选中态优先；
        // 本月未来日期（timeRangeType == "3"）未选中时纯白；其余按收益正负零取色
        val backgroundRes =
            when {
                isOutOfMonth ->
                    R.color.white

                isSelected && incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_selected_profit_bg

                isSelected && incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_selected_loss_bg

                isSelected ->
                    R.color.calendar_item_selected_zero_bg

                cell.timeRangeType == TIME_RANGE_TYPE_FUTURE ->
                    R.color.white

                incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_normal_profit_bg

                incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_normal_loss_bg

                else ->
                    R.color.calendar_item_normal_zero_bg
            }

        holder.itemView.setBackgroundResource(R.drawable.bg_calendar_cell)
        holder.itemView.backgroundTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(context, backgroundRes)
            )

        val density = context.resources.displayMetrics.density
        holder.itemView.elevation =
            if (isSelected) SELECTED_ELEVATION_DP * density else 0f

        // 日期文案颜色：上月 / 下月补位日统一置灰；本月日期选中 / 未选中各自统一
        val textColor = ContextCompat.getColor(
            context,
            when {
                isOutOfMonth -> R.color.calendar_item_out_of_month_text

                isSelected -> R.color.calendar_item_selected_text

                else -> R.color.calendar_item_unselected_text
            }
        )
        holder.tvDay.setTextColor(textColor)

        // 收益文案颜色：上月 / 下月补位日按正 / 负 / 零单独取色；
        // 本月日期选中统一白色，未选中按收益正负取色
        val incomeColor = ContextCompat.getColor(
            context,
            when {
                isOutOfMonth && incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_out_of_month_loss_income

                isOutOfMonth && incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_out_of_month_profit_income

                isOutOfMonth ->
                    R.color.calendar_item_out_of_month_zero_income

                isSelected -> R.color.calendar_item_selected_text

                incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_selected_loss_bg

                incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_profit_income_text

                else -> R.color.calendar_item_unselected_text
            }
        )
        holder.tvIncome.setTextColor(incomeColor)
    }

    override fun onViewRecycled(holder: VH) {
        super.onViewRecycled(holder)
        holder.itemView.alpha = 1f
    }

    /**
     * 加载态占位格子：尺寸与正常格子一致，背景用禁用色，无文案且不可点击。
     */
    private fun bindLoadingCell(holder: VH, context: Context) {
        holder.tvDay.text = ""
        holder.tvIncome.text = ""
        holder.tvIncome.visibility = View.GONE

        holder.itemView.setBackgroundResource(R.drawable.bg_calendar_cell)
        holder.itemView.backgroundTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    R.color.calendar_item_disabled_bg
                )
            )

        holder.itemView.alpha = 1f
        holder.itemView.elevation = 0f
        holder.itemView.isEnabled = false
        holder.itemView.isClickable = false
    }

    private fun displayDay(cell: CalendarCellJson): String {
        return cell.displayDate.orEmpty()
    }

    /**
     * income 为 JSON 原始字符串，这里用 BigDecimal 统一格式化展示（正数带 +，保留两位小数）。
     */
    private fun formatIncome(income: String?): String {
        val value = income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val text = value.setScale(2, RoundingMode.HALF_UP).toPlainString()
        return if (value > BigDecimal.ZERO) "+$text" else text
    }

    /**
     * 按收益数值绝对值决定字号：小于 1000 用 12sp，1000~10000 用 11sp，10000 及以上用 9sp。
     */
    private fun incomeTextSizeSp(incomeValue: BigDecimal): Float {
        val absValue = incomeValue.abs()
        return when {
            absValue < BigDecimal("1000") -> 12f
            absValue < BigDecimal("10000") -> 11f
            else -> 9f
        }
    }

    fun setData(
        newCells: List<CalendarCellJson>,
        newSelectedIndex: Int = -1
    ) {
        isLoading = false
        cells.clear()
        cells.addAll(newCells)
        selectedIndex = newSelectedIndex
        notifyDataSetChanged()
    }

    /**
     * 展示加载态：生成 [cellCount] 个空白占位格子。
     */
    fun showLoading(cellCount: Int) {
        if (cellCount <= 0) {
            return
        }

        isLoading = true
        selectedIndex = -1
        cells.clear()
        repeat(cellCount) {
            cells.add(CalendarCellJson())
        }
        notifyDataSetChanged()
    }
}
