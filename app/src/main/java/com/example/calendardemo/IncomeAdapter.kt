package com.example.calendardemo

import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.data.IncomeItem

class IncomeAdapter(
    private val list: List<IncomeItem>,
    private val itemSlotWidthPx: Int
) : RecyclerView.Adapter<IncomeAdapter.VH>() {

    companion object {
        private const val PAYLOAD_SELECTION = "payload_selection"
    }

    private var selectedPosition = -1
    private val maxAbsIncomeOverall =
        list.filter { !it.isPlaceholder }
            .maxOfOrNull { kotlin.math.abs(it.income) }
            ?.coerceAtLeast(1f) ?: 1f

    inner class VH(view: View)
        : RecyclerView.ViewHolder(view) {

        val bar: View =
            view.findViewById(R.id.bar)

        val incomeLineLayout: FrameLayout =
            view.findViewById(R.id.income_line_layout)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): VH {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_income,
                parent,
                false
            )

        if (itemSlotWidthPx > 0) {
            val lp =
                view.layoutParams
                    ?: RecyclerView.LayoutParams(
                        itemSlotWidthPx,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
            lp.width = itemSlotWidthPx
            view.layoutParams = lp
        }

        return VH(view)
    }

    override fun getItemCount(): Int {
        return list.size
    }

    override fun onBindViewHolder(
        holder: VH,
        position: Int
    ) {

        val item = list[position]

        if (item.isPlaceholder) {
            holder.bar.visibility = View.INVISIBLE
//            holder.bar.alpha = 0f
//            holder.bar.scaleX = 1f
            return
        }

        holder.bar.visibility = View.VISIBLE

        val lp =
            holder.bar.layoutParams
                    as FrameLayout.LayoutParams

        val density =
            holder.itemView.resources
                .displayMetrics.density

        val minBarHeightPx =
            3f * density

        // 最大柱高 = income_line_layout 高度的一半 * 90%
        val incomeLineHeightPx =
            holder.incomeLineLayout.height

        if (incomeLineHeightPx <= 0) {

            holder.incomeLineLayout.post {

                val currentPosition =
                    holder.adapterPosition

                if (currentPosition !=
                    RecyclerView.NO_POSITION
                ) {
                    notifyItemChanged(currentPosition)
                }
            }
            return
        }

        val maxBarHeightPx =
            incomeLineHeightPx * 0.5f * 0.9f

        // 收益绝对值
        val absIncome =
            kotlin.math.abs(item.income)

        // 全部数据中的最大绝对收益映射为最高柱
        val percent =
            (absIncome / maxAbsIncomeOverall)
                .coerceIn(0f, 1f)

        // 最终高度
        val barHeight =
            minBarHeightPx +
                    (maxBarHeightPx - minBarHeightPx) * percent

        lp.height = barHeight.toInt()

        // 正收益
        if (item.income > 0f) {

            holder.bar.setBackgroundColor(
                Color.parseColor("#EE2D3D")
            )

            // 从中线向上
            lp.gravity =
                Gravity.CENTER_HORIZONTAL or Gravity.CENTER

            holder.bar.translationY =
                -barHeight / 2

        }
        // 零收益：灰色，显示在中线的上方，高度3dp
        else if (kotlin.math.abs(item.income) < 0.0001f) {

            holder.bar.setBackgroundColor(
                Color.parseColor("#FFAEB2B9")
            )

            lp.gravity =
                Gravity.CENTER_HORIZONTAL or Gravity.CENTER

            holder.bar.translationY =
                -barHeight / 2
        }
        // 负收益
        else {

            holder.bar.setBackgroundColor(
                Color.parseColor("#00A26E")
            )

            // 从中线向下
            lp.gravity =
                Gravity.CENTER_HORIZONTAL or Gravity.CENTER

            holder.bar.translationY =
                barHeight / 2
        }

        holder.bar.layoutParams = lp

        // 选中状态
//        if (position == selectedPosition) {

//            holder.bar.alpha = 1f

//            holder.bar.scaleX = 1.4f

//        } else {

//            holder.bar.alpha = 0.4f

//            holder.bar.scaleX = 1f
//        }
    }

    override fun onBindViewHolder(
        holder: VH,
        position: Int,
        payloads: MutableList<Any>
    ) {

        if (payloads.contains(PAYLOAD_SELECTION)) {
            val item = list[position]

            if (item.isPlaceholder) {
                holder.bar.visibility = View.INVISIBLE
//                holder.bar.alpha = 0f
//                holder.bar.scaleX = 1f
                return
            }

            holder.bar.visibility = View.VISIBLE

//            if (position == selectedPosition) {
//                holder.bar.alpha = 1f
//                holder.bar.scaleX = 1.4f
//            } else {
//                holder.bar.alpha = 0.4f
//                holder.bar.scaleX = 1f
//            }
            return
        }

        super.onBindViewHolder(holder, position, payloads)
    }

    fun setSelected(position: Int) {

        val old = selectedPosition
        if (old == position) {
            return
        }

        selectedPosition = position

        if (old >= 0) {
            notifyItemChanged(old, PAYLOAD_SELECTION)
        }

        notifyItemChanged(position, PAYLOAD_SELECTION)
    }
}
