package com.example.calendardemo

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.calendardemo.view.VideoSeekBar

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
                VideoSettingsDialogFragment.show(
                    fragmentManager = supportFragmentManager,
                    listener = object : VideoSettingsDialogFragment.OnVideoSettingsListener {
                        override fun onClearScreenClick() {
                            Log.d("VideoSettings", "点击清屏播放")
                        }

                        override fun onFloatingWindowChanged(enabled: Boolean) {
                            Log.d("VideoSettings", "允许小窗播放：$enabled")
                        }

                        override fun onPlaybackSpeedChanged(speed: Float) {
                            Log.d("VideoSettings", "播放倍速：$speed")
                        }
                    }
                )
            }

        findViewById<VideoSeekBar>(R.id.videoSeekBar).setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    Log.d("VideoSeekBar", "进度：$progress，用户操作：$fromUser")
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) {
                    Log.d("VideoSeekBar", "开始调整进度")
                }

                override fun onStopTrackingTouch(seekBar: SeekBar) {
                    Log.d("VideoSeekBar", "结束调整，进度：${seekBar.progress}")
                }
            }
        )
    }
}
