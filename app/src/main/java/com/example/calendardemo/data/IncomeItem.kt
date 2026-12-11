package com.example.calendardemo.data

/**
 * 走势图里的单日数据。
 *
 * date 使用 ISO 字符串 yyyy-MM-dd，避免依赖 API 26 的 java.time。
 */
data class IncomeItem(
    val date: String,
    val income: Float,
    val isPlaceholder: Boolean = false
)
