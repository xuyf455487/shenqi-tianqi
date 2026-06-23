package com.shenqi.weather.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.shenqi.weather.MainActivity
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WeatherCacheStore
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.ui.home.getAqiCategory
import com.shenqi.weather.ui.home.getWeatherDescription
import com.shenqi.weather.ui.tempLabel
import com.shenqi.weather.util.WidgetCityResolver
import kotlinx.coroutines.flow.first

class WeatherWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cacheStore = WeatherCacheStore(context)
        val settingsStore = SettingsStore(context)
        val cache = cacheStore.load()
        val settings = settingsStore.settings.first()
        val current = cache?.first?.let { WidgetCityResolver.resolve(it, settingsStore) }
        val stale = cache?.second?.let { cacheStore.isStale(it) } ?: false

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFF1F2A52)))
                    .cornerRadius(20.dp)
                    .padding(16.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (current == null) {
                    Text(
                        "点击打开神奇天气",
                        style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp)
                    )
                } else {
                    WidgetBody(current, settings.tempLabel(current.currentTemp), stale)
                }
            }
        }
    }

    @Composable
    private fun WidgetBody(data: WeatherState, tempLabel: String, stale: Boolean) {
        val white = ColorProvider(Color.White)
        val dim = ColorProvider(Color(0xCCFFFFFF))
        Text(
            data.city.name,
            style = TextStyle(color = white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            tempLabel,
            style = TextStyle(color = white, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                getWeatherDescription(data.weatherCode),
                style = TextStyle(color = dim, fontSize = 13.sp)
            )
        }
        if (data.aqi > 0) {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                "AQI ${data.aqi} · ${getAqiCategory(data.aqi)}",
                style = TextStyle(color = dim, fontSize = 12.sp)
            )
        }
        data.precipStopMessage?.let { msg ->
            Spacer(GlanceModifier.height(4.dp))
            Text(msg, style = TextStyle(color = dim, fontSize = 11.sp))
        }
        if (stale) {
            Spacer(GlanceModifier.height(4.dp))
            Text("数据可能过期", style = TextStyle(color = ColorProvider(Color(0xFFFFB74D)), fontSize = 10.sp))
        }
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}
