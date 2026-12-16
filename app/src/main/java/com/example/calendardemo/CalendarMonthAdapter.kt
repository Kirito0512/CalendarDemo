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
import com.example.calendardemo.util.IncomeFormatter
import java.math.BigDecimal

/**
 * 日历图“按月”网格适配器。
 *
 * 每个 item 展示“11月” + 当月收益，选中 / 未选中、
 * 以及收益为正 / 负 / 零时使用不同的背景与文字颜色。
 */
class CalendarMonthAdapter(
    private val items: MutableList<CalendarCellJson>,
    /** 当前选中条目的下标，-1 表示没有选中 */
    private var selectedIndex: Int,
    private val onItemClick: (CalendarCellJson, Int) -> Unit
) : RecyclerView.Adapter<CalendarMonthAdapter.VH>() {

    companion object {
        /** timeRangeType == "3" 表示未来的月份 */
        private const val TIME_RANGE_TYPE_FUTURE = "3"
        private const val SELECTED_ELEVATION_DP = 4f
    }

    /** 加载态：只画空白占位格，不展示文案、不可点击 */
    private var isLoading = false

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvMonth: TextView = view.findViewById(R.id.tvMonth)
        val tvMonthIncome: TextView = view.findViewById(R.id.tvMonthIncome)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_month, parent, false)

        val holder = VH(view)
        view.setOnClickListener {
            if (isLoading) {
                return@setOnClickListener
            }

            val position = holder.adapterPosition
            if (position != RecyclerView.NO_POSITION &&
                position in items.indices
            ) {
                onItemClick(items[position], position)
            }
        }
        return holder
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val context = holder.itemView.context

        if (isLoading) {
            bindLoadingCell(holder, context)
            return
        }

        val cell = items[position]
        val incomeValue =
            cell.income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val isFutureMonth = cell.timeRangeType == TIME_RANGE_TYPE_FUTURE
        val isSelected = !isFutureMonth && position == selectedIndex

        holder.itemView.isEnabled = !isFutureMonth
        holder.itemView.isClickable = !isFutureMonth

        val backgroundRes =
            when {
                // 未来的月份背景纯白
                isFutureMonth ->
                    R.color.white

                isSelected && incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_selected_profit_bg

                isSelected && incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_selected_loss_bg

                isSelected ->
                    R.color.calendar_item_selected_zero_bg

                incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_normal_profit_bg

                incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_normal_loss_bg

                else ->
                    R.color.calendar_item_normal_zero_bg
            }

        holder.itemView.backgroundTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(context, backgroundRes)
            )

        val density = context.resources.displayMetrics.density
        holder.itemView.elevation =
            if (isSelected) SELECTED_ELEVATION_DP * density else 0f

        val textColor = ContextCompat.getColor(
            context,
            when {
                // 未来的月份文案置灰
                isFutureMonth -> R.color.calendar_item_disabled_text

                isSelected -> R.color.calendar_item_selected_text

                else -> R.color.calendar_item_unselected_text
            }
        )

        // 收益文案颜色：未来的月份置灰；选中统一白色，未选中按收益正负取色
        val incomeColor = ContextCompat.getColor(
            context,
            when {
                isFutureMonth -> R.color.calendar_item_disabled_text

                isSelected -> R.color.calendar_item_selected_text

                incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_profit_income_text

                incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_loss_income_text

                else -> R.color.calendar_item_unselected_text
            }
        )

        holder.tvMonth.text = cell.displayDate.orEmpty()
        holder.tvMonth.setTextColor(textColor)

        holder.tvMonthIncome.text = IncomeFormatter.format(cell.income)
        holder.tvMonthIncome.setTextColor(incomeColor)
        holder.tvMonthIncome.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            incomeTextSizeSp(incomeValue)
        )
    }

    /**
     * 按收益数值绝对值决定字号：10000 及以下用 13sp，10000 以上用 10sp。
     */
    private fun incomeTextSizeSp(incomeValue: BigDecimal): Float {
        return if (incomeValue.abs() <= BigDecimal("10000")) 13f else 10f
    }

    /**
     * 加载态占位格：与正常格同为 88dp，背景用禁用色，无文案且不可点击。
     */
    private fun bindLoadingCell(holder: VH, context: Context) {
        holder.tvMonth.text = ""
        holder.tvMonthIncome.text = ""

        holder.itemView.setBackgroundResource(R.drawable.bg_calendar_month_item)
        holder.itemView.backgroundTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    R.color.calendar_item_disabled_bg
                )
            )

        holder.itemView.elevation = 0f
        holder.itemView.isEnabled = false
        holder.itemView.isClickable = false
    }

    fun setData(
        newItems: List<CalendarCellJson>,
        newSelectedIndex: Int = -1
    ) {
        isLoading = false
        items.clear()
        items.addAll(newItems)
        selectedIndex = newSelectedIndex
        notifyDataSetChanged()
    }

    /**
     * 展示加载态：生成 [cellCount] 个空白占位格。
     */
    fun showLoading(cellCount: Int) {
        if (cellCount <= 0) {
            return
        }

        isLoading = true
        selectedIndex = -1
        items.clear()
        repeat(cellCount) {
            items.add(CalendarCellJson())
        }
        notifyDataSetChanged()
    }
}
