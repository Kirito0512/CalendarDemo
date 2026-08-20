package com.example.calendardemo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.data.PaymentMenuItem

class PaymentMenuAdapter(
    private val onItemClick: (PaymentMenuItem) -> Unit
) : RecyclerView.Adapter<PaymentMenuAdapter.ViewHolder>() {

    private val dataList = mutableListOf<PaymentMenuItem>()

    fun submitList(list: List<PaymentMenuItem>) {
        dataList.clear()
        dataList.addAll(list)
        notifyDataSetChanged()
    }

    inner class ViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        private val tvIcon: TextView =
            itemView.findViewById(R.id.tvIcon)

        private val tvName: TextView =
            itemView.findViewById(R.id.tvName)

        private val tvRightText: TextView =
            itemView.findViewById(R.id.tvRightText)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition

                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(dataList[position])
                }
            }
        }

        fun bind(item: PaymentMenuItem) {
            tvIcon.text = item.icon
            tvName.text = item.title
            tvRightText.text = item.rightText
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_payment_menu,
                parent,
                false
            )

        return ViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {
        holder.bind(dataList[position])
    }

    override fun getItemCount(): Int {
        return dataList.size
    }
}