package com.example.calendardemo.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

object PaymentCodeGenerator {

    /**
     * 生成二维码
     */
    fun generateQrCode(
        content: String,
        width: Int,
        height: Int
    ): Bitmap {

        val hints = hashMapOf<EncodeHintType, Any>(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )

        val bitMatrix = MultiFormatWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            width,
            height,
            hints
        )

        return bitMatrixToBitmap(bitMatrix)
    }


    /**
     * 生成一维码
     */
    fun generateBarcode(
        content: String,
        width: Int,
        height: Int
    ): Bitmap {

        val hints = hashMapOf<EncodeHintType, Any>(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 0
        )

        val bitMatrix = MultiFormatWriter().encode(
            content,
            BarcodeFormat.CODE_128,
            width,
            height,
            hints
        )

        return bitMatrixToBitmap(bitMatrix)
    }


    private fun bitMatrixToBitmap(
        matrix: BitMatrix
    ): Bitmap {

        val width = matrix.width
        val height = matrix.height

        val bitmap = Bitmap.createBitmap(
            width,
            height,
            Bitmap.Config.ARGB_8888
        )

        for (x in 0 until width) {
            for (y in 0 until height) {

                bitmap.setPixel(
                    x,
                    y,
                    if (matrix[x, y]) {
                        Color.BLACK
                    } else {
                        Color.WHITE
                    }
                )
            }
        }

        return bitmap
    }
}