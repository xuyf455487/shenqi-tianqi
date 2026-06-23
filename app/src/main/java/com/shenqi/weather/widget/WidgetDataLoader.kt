package com.shenqi.weather.widget

import android.content.Context
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WeatherCacheStore
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.ui.tempLabel
import com.shenqi.weather.util.WidgetCityResolver
import kotlinx.coroutines.flow.first

data class WidgetSnapshot(
    val weather: WeatherState?,
    val tempLabel: String,
    val stale: Boolean
)

object WidgetDataLoader {
    suspend fun load(context: Context): WidgetSnapshot {
        val cacheStore = WeatherCacheStore(context)
        val settingsStore = SettingsStore(context)
        val cache = cacheStore.load()
        val settings = settingsStore.settings.first()
        val weather = cache?.first?.let { WidgetCityResolver.resolve(it, settingsStore) }
        val stale = cache?.second?.let { cacheStore.isStale(it) } ?: false
        val tempLabel = weather?.let { settings.tempLabel(it.currentTemp) } ?: ""
        return WidgetSnapshot(weather, tempLabel, stale)
    }
}
