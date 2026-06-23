package com.shenqi.weather.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shenqi.weather.MainActivity
import com.shenqi.weather.R
import com.shenqi.weather.data.api.PrecipStopHelper
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.ui.home.getWeatherDescription

object WeatherNotificationHelper {
    private const val CHANNEL_ID = "weather_alerts"
    private const val RAIN_NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "天气提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "降雨提醒与极端天气通知"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun maybeNotifyRain(context: Context, states: List<WeatherState>, alertsEnabled: Boolean) {
        if (!alertsEnabled) return
        ensureChannel(context)
        val raining = states.firstOrNull { state ->
            PrecipStopHelper.isPrecipCode(state.weatherCode) ||
                state.minutelyPrecip.any { it > 0.08 }
        } ?: return

        val title = "${raining.city.name} · ${getWeatherDescription(raining.weatherCode)}"
        val body = raining.precipStopMessage
            ?: "未来 2 小时可能有降水，记得带伞"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(RAIN_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) { }
    }
}
