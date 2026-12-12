package com.example.calendardemo.util

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * 日历图里收益文案的统一格式化：
 * 千分位分隔、保留两位小数、正数带 “+”。
 */
object IncomeFormatter {

    private val format =
        DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    fun format(income: String?): String {
        val value = income?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val text = format.format(value)
        return if (value > BigDecimal.ZERO) "+$text" else text
    }
}
