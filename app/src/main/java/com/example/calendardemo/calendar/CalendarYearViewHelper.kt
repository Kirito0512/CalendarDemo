package com.example.calendardemo.calendar

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendardemo.CalendarYearAdapter
import com.example.calendardemo.data.CalendarCellJson
import com.example.calendardemo.data.CalendarMockResponse
import com.google.gson.Gson

/**
 * 日历图“按年”维度的全部逻辑：
 * 数据加载、年份网格渲染、条目点击。
 *
 * 年视图一次性展示全部年份，不支持左右切换，
 * 与日 / 周 / 月视图共用同一个 RecyclerView。
 */
class CalendarYearViewHelper(
    private val context: Context,
    private val weekHeader: View,
    private val recyclerView: RecyclerView,
    private val hintView: TextView,
    private val btnPrev: View,
    private val btnNext: View
) {

    companion object {
        private const val YEAR_CALENDAR_ASSET_FILE =
            "ecalendar_year_mock.json"

        private const val YEAR_COLUMNS = 3
    }

    private lateinit var adapter: CalendarYearAdapter

    private var years: List<CalendarCellJson> = emptyList()

    /** 当前选中的年份，yyyy */
    private var selectedDate: String = ""

    private var isDataLoaded = false

    /**
     * 初始化 Adapter，只调用一次。
     */
    fun yearViewSetup() {
        adapter = CalendarYearAdapter(
            mutableListOf(),
            selectedDate
        ) { cell ->
            yearViewOnItemClick(cell)
        }
    }

    /**
     * 渲染年视图：隐藏星期表头，切换为 3 列年份网格。
     */
    fun yearViewRender() {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        hintView.visibility = View.GONE

        // 年视图不支持左右切换，箭头保持禁用
        yearViewSetArrowsEnabled(false, false)

        attachAdapter()

        if (!isDataLoaded) {
            yearViewFetchCalendarData()
        }

        if (years.isEmpty() || selectedDate.isEmpty()) {
            yearViewShowHint("日历数据加载失败")
            return
        }

        adapter.setData(years, selectedDate)
    }

    private fun attachAdapter() {
        if (!::adapter.isInitialized ||
            recyclerView.adapter === adapter
        ) {
            return
        }

        recyclerView.layoutManager =
            GridLayoutManager(context, YEAR_COLUMNS)
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null
    }

    /**
     * 一次性把 assets 里的年视图 JSON 读成 String，再交给 Gson 反序列化。
     */
    private fun yearViewFetchCalendarData() {
        val raw = try {
            context.assets.open(YEAR_CALENDAR_ASSET_FILE)
                .bufferedReader()
                .use { it.readText() }
        } catch (e: Exception) {
            null
        } ?: return

        val response = try {
            Gson().fromJson(raw, CalendarMockResponse::class.java)
        } catch (e: Exception) {
            null
        }

        val parsedYears = response?.calendarList.orEmpty()
            .flatMap { it.calendarCell.orEmpty() }
            .filter { !it.date.isNullOrEmpty() }
            .sortedBy { it.date }

        if (parsedYears.isEmpty()) {
            return
        }

        isDataLoaded = true

        // 默认选中第一条 isCurrent == "1" 的年份
        val currentDate = parsedYears
            .firstOrNull { it.isCurrent == "1" }
            ?.date

        if (currentDate.isNullOrEmpty()) {
            return
        }

        years = parsedYears
        selectedDate = currentDate
    }

    /**
     * 点击年份：直接选中该年，禁用态条目不会回调到这里。
     */
    private fun yearViewOnItemClick(cell: CalendarCellJson) {
        val date = cell.date ?: return

        if (cell.income.isNullOrEmpty() || date == selectedDate) {
            return
        }

        selectedDate = date
        adapter.setData(years, selectedDate)
    }

    private fun yearViewSetArrowsEnabled(
        canGoPrev: Boolean,
        canGoNext: Boolean
    ) {
        btnPrev.isEnabled = canGoPrev
        btnPrev.isClickable = canGoPrev
        btnNext.isEnabled = canGoNext
        btnNext.isClickable = canGoNext
    }

    /**
     * 隐藏网格并展示提示文案。
     */
    private fun yearViewShowHint(text: String) {
        weekHeader.visibility = View.GONE
        recyclerView.visibility = View.GONE
        hintView.visibility = View.VISIBLE
        hintView.text = text
        yearViewSetArrowsEnabled(false, false)
    }
}
