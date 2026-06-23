package com.shenqi.weather.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.widget.WeatherWidget
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.weatherCacheDataStore by preferencesDataStore(name = "weather_cache_pref")

/**
 * 天气数据本地缓存。用于离线展示与冷启动秒开：成功联网后写入，
 * 下次打开先展示缓存再后台刷新。
 */
class WeatherCacheStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val keyData = stringPreferencesKey("weather_cache_data")
    private val keyTime = longPreferencesKey("weather_cache_time")

    suspend fun save(list: List<WeatherState>, timeMillis: Long) {
        context.weatherCacheDataStore.edit { p ->
            p[keyData] = json.encodeToString(list)
            p[keyTime] = timeMillis
        }
        // 数据更新后刷新桌面小组件
        try {
            WeatherWidget().updateAll(context)
        } catch (_: Exception) { }
    }

    /** 返回缓存的天气列表与更新时间戳；无缓存时返回 null */
    suspend fun load(): Pair<List<WeatherState>, Long>? {
        val p = context.weatherCacheDataStore.data.first()
        val data = p[keyData] ?: return null
        val time = p[keyTime] ?: 0L
        return try {
            json.decodeFromString<List<WeatherState>>(data) to time
        } catch (e: Exception) {
            null
        }
    }
}
