package com.shenqi.weather.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.shenqi.weather.MainActivity
import com.shenqi.weather.ui.home.getAqiCategory
import com.shenqi.weather.ui.home.getWeatherDescription

/** 4×2 中号小组件：展示未来数小时温度 */
class WeatherWidgetMedium : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetDataLoader.load(context)
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFF1F2A52)))
                    .cornerRadius(20.dp)
                    .padding(16.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.Top
            ) {
                val data = snapshot.weather
                if (data == null) {
                    Text("点击打开神奇天气", style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp))
                } else {
                    MediumWidgetBody(data, snapshot.tempLabel, snapshot.stale)
                }
            }
        }
    }

    @Composable
    private fun MediumWidgetBody(data: com.shenqi.weather.data.model.WeatherState, tempLabel: String, stale: Boolean) {
        val white = ColorProvider(Color.White)
        val dim = ColorProvider(Color(0xCCFFFFFF))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(data.city.name, style = TextStyle(color = white, fontSize = 16.sp, fontWeight = FontWeight.Medium))
                Text(tempLabel, style = TextStyle(color = white, fontSize = 36.sp, fontWeight = FontWeight.Bold))
                Text(
                    getWeatherDescription(data.weatherCode),
                    style = TextStyle(color = dim, fontSize = 12.sp)
                )
            }
            if (data.aqi > 0) {
                Text(
                    "AQI\n${data.aqi}",
                    style = TextStyle(color = dim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
            }
        }
        Spacer(GlanceModifier.height(10.dp))
        val hours = data.hourlyForecasts.take(6)
        if (hours.isNotEmpty()) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                hours.forEach { hour ->
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            hour.timeString.take(5),
                            style = TextStyle(color = dim, fontSize = 10.sp)
                        )
                        Text(
                            "${hour.temp.toInt()}°",
                            style = TextStyle(color = white, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
        data.precipStopMessage?.let { msg ->
            Spacer(GlanceModifier.height(6.dp))
            Text(msg, style = TextStyle(color = dim, fontSize = 10.sp))
        }
        if (stale) {
            Spacer(GlanceModifier.height(4.dp))
            Text("数据可能过期", style = TextStyle(color = ColorProvider(Color(0xFFFFB74D)), fontSize = 10.sp))
        }
    }
}

class WeatherWidgetMediumReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidgetMedium()
}
