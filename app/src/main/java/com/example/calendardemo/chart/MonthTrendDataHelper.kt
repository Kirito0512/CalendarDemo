package com.example.calendardemo.chart

import android.content.Context
import com.example.calendardemo.data.CalendarMockResponse
import com.example.calendardemo.data.IncomeItem
import com.example.calendardemo.util.DateUtils
import com.google.gson.Gson

/**
 * 走势图（月视图）数据获取：
 * 从 assets 的 ecalendar_month_2021_2026_mock.json 读取 dataList，映射成走势图使用的 IncomeItem，
 * 并在首尾补上占位项，保证首尾项也能滚动到屏幕中心。
 */
class MonthTrendDataHelper(
    private val context: Context
) {

    companion object {
        private const val CALENDAR_ASSET_FILE =
            "ecalendar_month_2021_2026_mock.json"
    }

    fun monthTrendFetchCalendarData(sidePlaceholderCount: Int): List<IncomeItem> {
        val raw = try {
            context.assets.open(CALENDAR_ASSET_FILE)
                .bufferedReader()
                .use { it.readText() }
        } catch (e: Exception) {
            null
        } ?: return emptyList()

        val response = try {
            Gson().fromJson(raw, CalendarMockResponse::class.java)
        } catch (e: Exception) {
            null
        }

        val realItems = response?.dataList.orEmpty()
            .mapNotNull { data ->
                val date = data.dateTime
                if (date.isNullOrEmpty()) {
                    return@mapNotNull null
                }
                IncomeItem(
                    date = date,
                    income = data.income?.toBigDecimalOrNull()?.toFloat() ?: 0f,
                    isPlaceholder = data.isPlaceholder
                )
            }

        if (realItems.isEmpty()) {
            return emptyList()
        }

        val result = mutableListOf<IncomeItem>()

        val realStartDate = realItems.first().date
        repeat(sidePlaceholderCount) { i ->
            result.add(
                IncomeItem(
                    date = DateUtils.addDays(
                        realStartDate,
                        -(sidePlaceholderCount - i)
                    ),
                    income = 0f,
                    isPlaceholder = true
                )
            )
        }

        result.addAll(realItems)

        val realEndDate = realItems.last().date
        repeat(sidePlaceholderCount) { i ->
            result.add(
                IncomeItem(
                    date = DateUtils.addDays(realEndDate, i + 1),
                    income = 0f,
                    isPlaceholder = true
                )
            )
        }

        return result
    }
}
