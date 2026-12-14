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

        /** 加载态占位格高度 */
        private const val LOADING_ITEM_HEIGHT_DP = 88
    }

    /** 加载态：只画空白占位格，不展示文案、不可点击 */
    private var isLoading = false

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvMonth: TextView = view.findViewById(R.id.tvMonth)
        val tvMonthIncome: TextView = view.findViewById(R.id.tvMonthIncome)

        /** 布局里的默认格高度，加载态结束后需要还原 */
        val defaultHeightPx: Int = view.layoutParams?.height ?: 0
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
                onItemClick(items[position])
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
        val isSelected = selectedDate != null && selectedDate == cell.date

        applyItemHeight(holder, holder.defaultHeightPx)
        holder.itemView.isEnabled = true
        holder.itemView.isClickable = true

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
                R.color.calendar_item_unselected_text
            }
        )

        // 收益文案颜色：选中统一白色，未选中按收益正负取色
        val incomeColor = ContextCompat.getColor(
            context,
            when {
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
    }

    /**
     * 加载态占位格：固定 88dp 高，背景用禁用色，无文案且不可点击。
     */
    private fun bindLoadingCell(holder: VH, context: Context) {
        val density = context.resources.displayMetrics.density
        applyItemHeight(holder, (LOADING_ITEM_HEIGHT_DP * density).toInt())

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

    private fun applyItemHeight(holder: VH, heightPx: Int) {
        if (heightPx <= 0) {
            return
        }

        val lp =
            holder.itemView.layoutParams
                    as? ViewGroup.MarginLayoutParams
                ?: return

        if (lp.height == heightPx) {
            return
        }

        lp.height = heightPx
        holder.itemView.layoutParams = lp
    }

    fun setData(
        newItems: List<CalendarCellJson>,
        newSelectedDate: String?
    ) {
        isLoading = false
        items.clear()
        items.addAll(newItems)
        selectedDate = newSelectedDate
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
        selectedDate = null
        items.clear()
        repeat(cellCount) {
            items.add(CalendarCellJson())
        }
        notifyDataSetChanged()
    }
}
