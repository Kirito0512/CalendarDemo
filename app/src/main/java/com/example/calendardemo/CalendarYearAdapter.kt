package com.example.calendardemo

import android.content.Context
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
 * 日历图“按年”网格适配器。
 *
 * 第一行展示 displayDate，第二行展示 income；
 * income 为空字符串表示该年不可选中，使用禁用态背景与文字色；
 * 其余按选中态、收益正 / 负 / 零切换背景与文字颜色。
 */
class CalendarYearAdapter(
    private val items: MutableList<CalendarCellJson>,
    /** 当前选中条目的下标，-1 表示没有选中 */
    private var selectedIndex: Int,
    private val onItemClick: (CalendarCellJson, Int) -> Unit
) : RecyclerView.Adapter<CalendarYearAdapter.VH>() {

    companion object {
        private const val SELECTED_ELEVATION_DP = 4f
    }

    /** 加载态：只画空白占位格，不展示文案、不可点击 */
    private var isLoading = false

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvYear: TextView = view.findViewById(R.id.tvYear)
        val tvYearIncome: TextView = view.findViewById(R.id.tvYearIncome)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_year, parent, false)

        val holder = VH(view)
        view.setOnClickListener {
            if (isLoading) {
                return@setOnClickListener
            }

            val position = holder.adapterPosition
            if (position == RecyclerView.NO_POSITION ||
                position !in items.indices
            ) {
                return@setOnClickListener
            }

            val cell = items[position]

            // income 为空字符串：该年不可选中，忽略点击
            if (cell.income.isNullOrEmpty()) {
                return@setOnClickListener
            }

            onItemClick(cell, position)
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
        val isDisabled = cell.income.isNullOrEmpty()
        val isSelected = !isDisabled && position == selectedIndex

        val backgroundRes =
            when {
                isDisabled ->
                    R.color.calendar_item_disabled_bg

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

        // 背景走 tint，保留 bg_calendar_year_item 的圆角
        holder.itemView.backgroundTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(context, backgroundRes)
            )

        // 选中项抬高一点，做出阴影层次
        val density = context.resources.displayMetrics.density
        holder.itemView.elevation =
            if (isSelected) SELECTED_ELEVATION_DP * density else 0f

        holder.itemView.isEnabled = !isDisabled
        holder.itemView.isClickable = !isDisabled

        val yearColor = ContextCompat.getColor(
            context,
            when {
                isDisabled -> R.color.calendar_item_disabled_text
                isSelected -> R.color.calendar_item_selected_text
                else -> R.color.calendar_item_unselected_text
            }
        )

        val incomeColor = ContextCompat.getColor(
            context,
            when {
                isDisabled -> R.color.calendar_item_disabled_text
                isSelected -> R.color.calendar_item_selected_text
                incomeValue > BigDecimal.ZERO ->
                    R.color.calendar_item_profit_income_text

                incomeValue < BigDecimal.ZERO ->
                    R.color.calendar_item_loss_income_text

                else -> R.color.calendar_item_zero_income_text
            }
        )

        holder.tvYear.text = cell.displayDate.orEmpty()
        holder.tvYear.setTextColor(yearColor)

        // 禁用态没有收益文案，隐藏第二行让年份垂直居中
        holder.tvYearIncome.visibility =
            if (isDisabled) View.GONE else View.VISIBLE
        holder.tvYearIncome.text = IncomeFormatter.format(cell.income)
        holder.tvYearIncome.setTextColor(incomeColor)
    }

    /**
     * 加载态占位格：尺寸与正常格子一致（110dp），
     * 背景用禁用色，无文案且不可点击。
     */
    private fun bindLoadingCell(holder: VH, context: Context) {
        holder.tvYear.text = ""
        holder.tvYearIncome.text = ""
        holder.tvYearIncome.visibility = View.GONE

        holder.itemView.setBackgroundResource(R.drawable.bg_calendar_year_item)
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
