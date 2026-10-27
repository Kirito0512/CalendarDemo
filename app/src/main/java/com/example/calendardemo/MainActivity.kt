package com.example.calendardemo

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_entry)

        findViewById<TextView>(R.id.btnEnterIncomeChart)
            .setOnClickListener {
                startActivity(
                    Intent(
                        this,
                        IncomeChartActivity::class.java
                    )
                )
            }

        findViewById<TextView>(R.id.btnEnterLoanDetail)
            .setOnClickListener {
                startActivity(
                    Intent(
                        this,
                        LoanDetailActivity::class.java
                    )
                )
            }

        findViewById<TextView>(R.id.btnEnterIncomeCalendar)
            .setOnClickListener {
                startActivity(
                    Intent(
                        this,
                        IncomeCalendarActivity::class.java
                    )
                )
            }

        findViewById<TextView>(R.id.btnQrPay)
            .setOnClickListener {
                startActivity(
                    Intent(
                        this,
                        PaymentActivity::class.java
                    )
                )
            }

        findViewById<TextView>(R.id.btnDialog)
            .setOnClickListener {
                VideoSettingsDialogFragment.show(this@MainActivity.supportFragmentManager)
            }
    }
}
