package com.example.calendardemo

import android.content.res.ColorStateList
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
    private var selectedDate: String?,
    private val onItemClick: (CalendarCellJson) -> Unit
) : RecyclerView.Adapter<CalendarMonthAdapter.VH>() {

    companion object {
        private const val SELECTED_ELEVATION_DP = 4f
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvMonth: TextView = view.findViewById(R.id.tvMonth)
        val tvMonthIncome: TextView = view.findViewById(R.id.tvMonthIncome)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_month, parent, false)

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
        val incomeValue =
            cell.income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val isSelected = selectedDate != null && selectedDate == cell.date

        val backgroundRes =
            when {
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
            if (isSelected) {
                R.color.calendar_item_selected_text
            } else {
                R.color.calendar_item_normal_text
            }
        )

        holder.tvMonth.text = cell.displayDate.orEmpty()
        holder.tvMonth.setTextColor(textColor)

        holder.tvMonthIncome.text = IncomeFormatter.format(cell.income)
        holder.tvMonthIncome.setTextColor(textColor)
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
}
