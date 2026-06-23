package com.shenqi.weather.util

import android.content.Context
import android.content.Intent
import com.shenqi.weather.data.location.CURRENT_LOCATION_ID
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WidgetCityMode
import com.shenqi.weather.data.model.WeatherState
import kotlinx.coroutines.flow.first

object WidgetCityResolver {
    suspend fun resolve(
        weatherList: List<WeatherState>,
        settingsStore: SettingsStore
    ): WeatherState? {
        if (weatherList.isEmpty()) return null
        val settings = settingsStore.settings.first()
        return when (settings.widgetCityMode) {
            WidgetCityMode.FIRST -> weatherList.first()
            WidgetCityMode.LOCATION -> weatherList.firstOrNull { it.city.id == CURRENT_LOCATION_ID }
                ?: weatherList.first()
            WidgetCityMode.SELECTED -> {
                val idx = settings.selectedCityIndex.coerceIn(0, weatherList.lastIndex)
                weatherList.getOrNull(idx) ?: weatherList.first()
            }
        }
    }
}

object ShareHelper {
    fun shareWeather(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "分享天气"))
    }
}
