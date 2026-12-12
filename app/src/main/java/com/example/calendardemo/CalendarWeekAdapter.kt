package com.example.calendardemo

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.data.CalendarCellJson
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * 日历图“按周”列表适配器。
 *
 * 每个 item 展示 displayDate + income，选中 / 未选中、
 * 以及收益为正 / 负 / 零时使用不同的背景与文字颜色。
 */
class CalendarWeekAdapter(
    private val items: MutableList<CalendarCellJson>,
    private var selectedDate: String?,
    private val onItemClick: (CalendarCellJson) -> Unit
) : RecyclerView.Adapter<CalendarWeekAdapter.VH>() {

    companion object {
        private const val SELECTED_ELEVATION_DP = 4f
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvRange: TextView = view.findViewById(R.id.tvWeekRange)
        val tvIncome: TextView = view.findViewById(R.id.tvWeekIncome)
    }

    private val incomeFormat =
        DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_week, parent, false)

        val holder = VH(view)
        view.setOnClickListener {
            val position = holder.adapterPosition
            if (position != RecyclerView.NO_POSITION &&
                position in items.indices
            ) {
                onItemClick(items[position])
            }
        }
        return holder
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val cell = items[position]
        val context = holder.itemView.context
        val incomeValue = cell.income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val isSelected = selectedDate != null && selectedDate == cell.date

        val backgroundRes =
            when {
                isSelected && incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_week_item_selected_profit_bg

                isSelected && incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_week_item_selected_loss_bg

                isSelected ->
                    R.color.calendar_week_item_selected_zero_bg

                incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_week_item_normal_profit_bg

                incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_week_item_normal_loss_bg

                else ->
                    R.color.calendar_week_item_normal_zero_bg
            }

        holder.itemView.backgroundTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(context, backgroundRes)
            )

        // 选中项抬高一点，做出阴影层次
        val density = context.resources.displayMetrics.density
        holder.itemView.elevation =
            if (isSelected) SELECTED_ELEVATION_DP * density else 0f

        val textColor = ContextCompat.getColor(
            context,
            if (isSelected) {
                R.color.calendar_week_item_selected_text
            } else {
                R.color.calendar_week_item_normal_text
            }
        )

        holder.tvRange.text = cell.displayDate.orEmpty()
        holder.tvRange.setTextColor(textColor)

        holder.tvIncome.text = formatIncome(incomeValue)
        holder.tvIncome.setTextColor(textColor)
    }

    /**
     * income 为 JSON 原始字符串，用 BigDecimal 格式化：正数带 +，千分位分隔，保留两位小数。
     */
    private fun formatIncome(value: BigDecimal): String {
        val text = incomeFormat.format(value)
        return if (value > BigDecimal.ZERO) "+$text" else text
    }

    fun setData(
        newItems: List<CalendarCellJson>,
        newSelectedDate: String?
    ) {
        items.clear()
        items.addAll(newItems)
        selectedDate = newSelectedDate
        notifyDataSetChanged()
    }

    fun setSelectedDate(date: String?) {
        if (selectedDate == date) return
        selectedDate = date
        notifyDataSetChanged()
    }
}
