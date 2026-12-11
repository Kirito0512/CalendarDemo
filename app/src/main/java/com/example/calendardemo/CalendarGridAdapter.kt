package com.example.calendardemo

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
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
    private var selectedDate: String?,
    private val onCellClick: (CalendarCellJson) -> Unit
) : RecyclerView.Adapter<CalendarGridAdapter.VH>() {

    companion object {
        /** type == "2" 表示该格子属于当前月份，type == "1" 是上个月的补位日期 */
        private const val TYPE_CURRENT_MONTH = "2"
        private const val COLOR_DATE = "#30323A"
        private const val COLOR_INCOME_POSITIVE = "#F2545B"
        private const val COLOR_INCOME_NEGATIVE = "#23A26D"
        private const val COLOR_INCOME_ZERO = "#9298A1"
        private const val COLOR_OUT_OF_MONTH = "#B0B5BD"
        private const val ALPHA_OUT_OF_MONTH = 0.6f
    }

    private var cellHeightPx = 0

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvDay: TextView = view.findViewById(R.id.tvDay)
        val tvIncome: TextView = view.findViewById(R.id.tvCellIncome)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)

        val holder = VH(view)
        view.setOnClickListener {
            val position = holder.adapterPosition
            if (position != RecyclerView.NO_POSITION &&
                position in cells.indices
            ) {
                onCellClick(cells[position])
            }
        }
        return holder
    }

    override fun getItemCount(): Int = cells.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val cell = cells[position]
        val isSelected = selectedDate != null && selectedDate == cell.date
        // 由 type 判断是否为本月格子，不再依赖日期字符串前缀
        val isCurrentMonth = cell.type == TYPE_CURRENT_MONTH

        applyCellHeight(holder)

        holder.tvDay.text = displayDay(cell)
        holder.tvIncome.text = formatIncome(cell.income)

        if (isSelected) {
            holder.itemView.setBackgroundResource(R.drawable.bg_calendar_cell_selected)
            holder.itemView.alpha = 1f
            holder.tvDay.setTextColor(Color.WHITE)
            holder.tvIncome.setTextColor(Color.WHITE)
            return
        }

        holder.itemView.setBackgroundResource(R.drawable.bg_calendar_cell)
        holder.itemView.alpha =
            if (isCurrentMonth) 1f else ALPHA_OUT_OF_MONTH

        if (!isCurrentMonth) {
            holder.tvDay.setTextColor(Color.parseColor(COLOR_OUT_OF_MONTH))
            holder.tvIncome.setTextColor(Color.parseColor(COLOR_OUT_OF_MONTH))
            return
        }

        holder.tvDay.setTextColor(Color.parseColor(COLOR_DATE))
        val incomeValue = cell.income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        holder.tvIncome.setTextColor(
            when {
                incomeValue > BigDecimal.ZERO -> Color.parseColor(COLOR_INCOME_POSITIVE)
                incomeValue < BigDecimal.ZERO -> Color.parseColor(COLOR_INCOME_NEGATIVE)
                else -> Color.parseColor(COLOR_INCOME_ZERO)
            }
        )
    }

    override fun onViewRecycled(holder: VH) {
        super.onViewRecycled(holder)
        holder.itemView.alpha = 1f
    }

    private fun displayDay(cell: CalendarCellJson): String {
        val displayDate = cell.displayDate.orEmpty()
        if (displayDate.isNotEmpty()) {
            return displayDate
        }
        return cell.date?.takeLast(2) ?: ""
    }

    /**
     * income 为 JSON 原始字符串，这里用 BigDecimal 统一格式化展示（正数带 +，保留两位小数）。
     */
    private fun formatIncome(income: String?): String {
        val value = income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val text = value.setScale(2, RoundingMode.HALF_UP).toPlainString()
        return if (value > BigDecimal.ZERO) "+$text" else text
    }

    private fun applyCellHeight(holder: VH) {
        if (cellHeightPx <= 0) return

        val lp = holder.itemView.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (lp.height == cellHeightPx) return

        lp.height = cellHeightPx
        holder.itemView.layoutParams = lp
    }

    fun setData(
        newCells: List<CalendarCellJson>,
        newSelectedDate: String?
    ) {
        cells.clear()
        cells.addAll(newCells)
        selectedDate = newSelectedDate
        notifyDataSetChanged()
    }

    fun setSelectedDate(date: String?) {
        if (selectedDate == date) return
        selectedDate = date
        notifyDataSetChanged()
    }

    fun setCellHeight(heightPx: Int) {
        if (heightPx <= 0 || cellHeightPx == heightPx) return
        cellHeightPx = heightPx
        notifyDataSetChanged()
    }
}
