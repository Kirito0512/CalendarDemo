package com.example.calendardemo.data

import java.time.LocalDate

data class IncomeItem(
    val date: LocalDate,
    val income: Float,
    val isPlaceholder: Boolean = false
)
