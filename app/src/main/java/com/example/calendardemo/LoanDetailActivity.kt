package com.example.calendardemo

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DecimalFormat

class LoanDetailActivity : AppCompatActivity() {

    data class LoanItem(
        val name: String,
        val amount: Double,
        val dueDate: String,
        val isOverdue: Boolean,
        val iconText: String,
        val iconBackgroundRes: Int
    )

    private lateinit var rowOne: View
    private lateinit var rowTwo: View
    private lateinit var divider: View
    private lateinit var btnSeeMore: TextView

    private lateinit var tvIconOne: TextView
    private lateinit var tvNameOne: TextView
    private lateinit var tvAmountOne: TextView
    private lateinit var tvMetaOne: TextView

    private lateinit var tvIconTwo: TextView
    private lateinit var tvNameTwo: TextView
    private lateinit var tvAmountTwo: TextView
    private lateinit var tvMetaTwo: TextView

    private val moneyFormatter = DecimalFormat("#,##0.00")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loan_detail)

        bindViews()

        val allLoans = generateDemoLoans()
        renderLoanPlan(allLoans)
    }

    private fun bindViews() {
        rowOne = findViewById(R.id.rowOne)
        rowTwo = findViewById(R.id.rowTwo)
        divider = findViewById(R.id.divider)
        btnSeeMore = findViewById(R.id.btnSeeMore)

        tvIconOne = findViewById(R.id.tvIconOne)
        tvNameOne = findViewById(R.id.tvNameOne)
        tvAmountOne = findViewById(R.id.tvAmountOne)
        tvMetaOne = findViewById(R.id.tvMetaOne)

        tvIconTwo = findViewById(R.id.tvIconTwo)
        tvNameTwo = findViewById(R.id.tvNameTwo)
        tvAmountTwo = findViewById(R.id.tvAmountTwo)
        tvMetaTwo = findViewById(R.id.tvMetaTwo)
    }

    private fun generateDemoLoans(): List<LoanItem> {
        return listOf(
            LoanItem(
                name = "个人商品住房贷款",
                amount = 8000.0,
                dueDate = "2026-07-12",
                isOverdue = false,
                iconText = "房",
                iconBackgroundRes = R.drawable.bg_loan_icon_home
            ),
            LoanItem(
                name = "36期交银车贷",
                amount = 99992338.26,
                dueDate = "2026-07-19",
                isOverdue = true,
                iconText = "车",
                iconBackgroundRes = R.drawable.bg_loan_icon_car
            ),
            LoanItem(
                name = "贷款名称名称名称名称名称超级长文案文案",
                amount = 999999000.0,
                dueDate = "2026-07-12",
                isOverdue = false,
                iconText = "车",
                iconBackgroundRes = R.drawable.bg_loan_icon_car
            )
        )
    }

    private fun renderLoanPlan(allLoans: List<LoanItem>) {
        if (allLoans.isEmpty()) {
            rowOne.visibility = View.GONE
            rowTwo.visibility = View.GONE
            divider.visibility = View.GONE
            btnSeeMore.visibility = View.GONE
            return
        }

        val previewLoans = allLoans.take(2)
        bindLoanRow(previewLoans[0], true)

        if (previewLoans.size >= 2) {
            rowTwo.visibility = View.VISIBLE
            divider.visibility = View.VISIBLE
            bindLoanRow(previewLoans[1], false)
        } else {
            rowTwo.visibility = View.GONE
            divider.visibility = View.GONE
        }

        btnSeeMore.visibility = if (allLoans.size > 2) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    private fun bindLoanRow(item: LoanItem, isFirstRow: Boolean) {
        val iconView = if (isFirstRow) tvIconOne else tvIconTwo
        val nameView = if (isFirstRow) tvNameOne else tvNameTwo
        val amountView = if (isFirstRow) tvAmountOne else tvAmountTwo
        val metaView = if (isFirstRow) tvMetaOne else tvMetaTwo

        iconView.text = item.iconText
        iconView.setBackgroundResource(item.iconBackgroundRes)

        nameView.text = item.name
        amountView.text = moneyFormatter.format(item.amount)

        if (item.isOverdue) {
            metaView.text = "已逾期"
            metaView.setTextColor(Color.parseColor("#EA2F45"))
        } else {
            metaView.text = "还款日 ${item.dueDate}"
            metaView.setTextColor(Color.parseColor("#8E9096"))
        }
    }
}
