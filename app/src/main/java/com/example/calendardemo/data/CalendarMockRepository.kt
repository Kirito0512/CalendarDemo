package com.example.calendardemo.data

import android.content.Context
import com.google.gson.Gson

/**
 * 日历图 / 走势图共用的数据源缓存。
 *
 * 同一个 assets JSON 只读取并反序列化一次，日 / 周 / 月 / 年各自共用
 * 同一份 CalendarMockResponse，避免日历图与走势图来回切换时重复读取文件。
 */
object CalendarMockRepository {

    /** key 使用日 / 周 / 月 / 年对应的维度按钮 id */
    private val cache = mutableMapOf<Int, CalendarMockResponse?>()

    /**
     * 按维度 key 获取已缓存的反序列化结果；首次访问时才读取对应 assets 文件。
     */
    @Synchronized
    fun getResponse(
        context: Context,
        key: Int,
        assetFile: String
    ): CalendarMockResponse? {
        if (cache.containsKey(key)) {
            return cache[key]
        }

        val raw = try {
            context.assets.open(assetFile)
                .bufferedReader()
                .use { it.readText() }
        } catch (e: Exception) {
            null
        }

        val response = if (raw == null) {
            null
        } else {
            try {
                Gson().fromJson(raw, CalendarMockResponse::class.java)
            } catch (e: Exception) {
                null
            }
        }

        cache[key] = response
        return response
    }

    /**
     * 判断对应日 / 周 / 月 / 年维度的缓存数据是否已存在。
     */
    @Synchronized
    fun hasCache(key: Int): Boolean {
        return cache[key] != null
    }

    /**
     * 清空缓存。切换日 / 周 / 月 / 年时间维度时调用，保证重新获取数据；
     * 不切换时间维度、只在日历图与走势图之间切换时不要调用。
     */
    @Synchronized
    fun clearCache() {
        cache.clear()
    }
}
