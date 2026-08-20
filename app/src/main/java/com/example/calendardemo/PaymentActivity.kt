package com.example.calendardemo

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.data.PaymentMenuItem
import com.example.calendardemo.util.PaymentCodeGenerator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

class PaymentActivity : AppCompatActivity() {

    private lateinit var ivBarcode: ImageView
    private lateinit var ivQrCode: ImageView
    private lateinit var tvBarcodeNumber: TextView
    private lateinit var menuRecyclerView: RecyclerView

    private lateinit var menuAdapter: PaymentMenuAdapter

    /**
     * 模拟服务端返回的支付码数据
     */
    data class PaymentCodeResponse(
        val barcode: String,
        val qrCode: String
    )


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_payment)

        initView()

        initRecyclerView()

        // 第一次进入页面，立即请求一次
        refreshPaymentCode()

        // 模拟从服务端获取菜单
        loadMenuData()

        // 每分钟自动刷新
        startAutoRefresh()
    }


    private fun initView() {

        ivBarcode = findViewById(R.id.ivBarcode)

        ivQrCode = findViewById(R.id.ivQrCode)

        tvBarcodeNumber = findViewById(R.id.tvBarcodeNumber)

        menuRecyclerView = findViewById(R.id.menuRecyclerView)
    }


    /**
     * 初始化 RecyclerView
     */
    private fun initRecyclerView() {

        menuAdapter = PaymentMenuAdapter { item ->

            when (item.title) {

                "商超立减" -> {
                    // TODO: 商超立减点击事件
                }

                "乘车码" -> {
                    // TODO: 乘车码点击事件
                }

                "扫一扫" -> {
                    // TODO: 扫一扫点击事件
                }

                "医保电子凭证" -> {
                    // TODO: 医保电子凭证点击事件
                }

                "二维码小额免密" -> {
                    // TODO: 二维码小额免密点击事件
                }

                "数字人民币" -> {
                    // TODO: 数字人民币点击事件
                }

                "更多" -> {
                    // TODO: 更多点击事件
                }
            }
        }

        menuRecyclerView.apply {

            layoutManager = LinearLayoutManager(this@PaymentActivity)

            adapter = menuAdapter

            // 不显示 RecyclerView 默认滚动条
            isVerticalScrollBarEnabled = false
        }
    }


    /**
     * 刷新付款码
     *
     * 以后这里直接换成真正的网络请求即可
     */
    private fun refreshPaymentCode() {

        // 模拟请求服务器
        val response = fetchPaymentCodeFromServer()

        // 更新一维码
        updateBarcode(response.barcode)

        // 更新二维码
        updateQrCode(response.qrCode)

        // 更新底部显示的数字
        tvBarcodeNumber.text =
            "${response.barcode.take(4)} ******"
    }


    /**
     * 更新一维码
     *
     * 单独封装，方便以后修改
     */
    private fun updateBarcode(barcode: String) {

        val bitmap = PaymentCodeGenerator.generateBarcode(
            content = barcode,
            width = 800,
            height = 220
        )

        ivBarcode.setImageBitmap(bitmap)
    }


    /**
     * 更新二维码
     *
     * 单独封装，方便以后修改
     */
    private fun updateQrCode(qrCode: String) {

        val bitmap = PaymentCodeGenerator.generateQrCode(
            content = qrCode,
            width = 500,
            height = 500
        )

        ivQrCode.setImageBitmap(bitmap)
    }


    /**
     * 模拟服务端请求付款码
     *
     * 后面改成 Retrofit / OkHttp 请求即可
     */
    private fun fetchPaymentCodeFromServer(): PaymentCodeResponse {

        val random = UUID.randomUUID()
            .toString()
            .replace("-", "")

        val barcode = "6227${random.take(12)}"

        val qrCode =
            "https://example.com/pay?token=$random"

        return PaymentCodeResponse(
            barcode = barcode,
            qrCode = qrCode
        )
    }


    /**
     * 每分钟自动刷新付款码
     */
    private fun startAutoRefresh() {

//        lifecycleScope.launch {
//
//            while (isActive) {
//
//                delay(60_000)
//
//                refreshPaymentCode()
//            }
//        }
    }


    /**
     * 模拟从服务端获取 RecyclerView 数据
     */
    private fun loadMenuData() {

        val list = fetchMenuDataFromServer()

        menuAdapter.submitList(list)
    }


    /**
     * 模拟服务端接口
     *
     * 后面直接替换成真实接口即可
     */
    private fun fetchMenuDataFromServer(): List<PaymentMenuItem> {

        return listOf(

            PaymentMenuItem(
                icon = "▧",
                title = "商超立减",
                rightText = "• 折扣优惠"
            ),

            PaymentMenuItem(
                icon = "▤",
                title = "乘车码",
                rightText = ""
            ),

            PaymentMenuItem(
                icon = "▣",
                title = "扫一扫",
                rightText = "可扫描微信收款码"
            ),

            PaymentMenuItem(
                icon = "▣",
                title = "医保电子凭证",
                rightText = ""
            ),

            PaymentMenuItem(
                icon = "▢",
                title = "二维码小额免密",
                rightText = "已开启"
            ),

            PaymentMenuItem(
                icon = "◎",
                title = "数字人民币",
                rightText = ""
            ),

            PaymentMenuItem(
                icon = "•••",
                title = "更多",
                rightText = ""
            )
        )
    }


    override fun onDestroy() {
        super.onDestroy()

        // lifecycleScope 会自动取消协程，
        // 不需要手动 Handler.removeCallbacks()
    }
}