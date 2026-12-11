package com.example.calendardemo

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.data.CalendarDayCell
import java.time.LocalDate

/**
 * 日历图的 7 列网格适配器。
 *
 * 每个小方格展示 displayDate + income；非本月的日期淡化显示，
 * 选中日期用红色圆角块高亮。
 */
class CalendarGridAdapter(
    private val cells: MutableList<CalendarDayCell>,
    private var selectedDate: LocalDate?,
    private val onCellClick: (CalendarDayCell) -> Unit
) : RecyclerView.Adapter<CalendarGridAdapter.VH>() {

    companion object {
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
        val isSelected = selectedDate == cell.date

        applyCellHeight(holder)

        holder.tvDay.text = cell.displayDate
        holder.tvIncome.text = cell.incomeText

        if (isSelected) {
            holder.itemView.setBackgroundResource(R.drawable.bg_calendar_cell_selected)
            holder.itemView.alpha = 1f
            holder.tvDay.setTextColor(Color.WHITE)
            holder.tvIncome.setTextColor(Color.WHITE)
            return
        }

        holder.itemView.setBackgroundResource(R.drawable.bg_calendar_cell)
        holder.itemView.alpha =
            if (cell.isCurrentMonth) 1f else ALPHA_OUT_OF_MONTH

        if (!cell.isCurrentMonth) {
            holder.tvDay.setTextColor(Color.parseColor(COLOR_OUT_OF_MONTH))
            holder.tvIncome.setTextColor(Color.parseColor(COLOR_OUT_OF_MONTH))
            return
        }

        holder.tvDay.setTextColor(Color.parseColor(COLOR_DATE))
        holder.tvIncome.setTextColor(
            when {
                cell.income > 0 -> Color.parseColor(COLOR_INCOME_POSITIVE)
                cell.income < 0 -> Color.parseColor(COLOR_INCOME_NEGATIVE)
                else -> Color.parseColor(COLOR_INCOME_ZERO)
            }
        )
    }

    override fun onViewRecycled(holder: VH) {
        super.onViewRecycled(holder)
        holder.itemView.alpha = 1f
    }

    private fun applyCellHeight(holder: VH) {
        if (cellHeightPx <= 0) return

        val lp = holder.itemView.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (lp.height == cellHeightPx) return

        lp.height = cellHeightPx
        holder.itemView.layoutParams = lp
    }

    fun setData(
        newCells: List<CalendarDayCell>,
        newSelectedDate: LocalDate?
    ) {
        cells.clear()
        cells.addAll(newCells)
        selectedDate = newSelectedDate
        notifyDataSetChanged()
    }

    fun setSelectedDate(date: LocalDate?) {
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
