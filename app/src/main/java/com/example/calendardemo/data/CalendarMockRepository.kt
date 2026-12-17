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

    private val cache = mutableMapOf<String, CalendarMockResponse?>()

    /**
     * 按 assets 文件名获取已缓存的反序列化结果；首次访问时才读取文件。
     */
    @Synchronized
    fun getResponse(
        context: Context,
        assetFile: String
    ): CalendarMockResponse? {
        if (cache.containsKey(assetFile)) {
            return cache[assetFile]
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

        cache[assetFile] = response
        return response
    }
}
