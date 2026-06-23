package com.shenqi.weather.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shenqi.weather.data.repository.WeatherRepository
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WeatherCacheStore
import com.shenqi.weather.notification.WeatherNotificationHelper
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

class WeatherRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val repository: WeatherRepository by inject()
    private val settingsStore: SettingsStore by inject()
    private val cacheStore: WeatherCacheStore by inject()

    override suspend fun doWork(): Result {
        return try {
            val cities = repository.savedCities.first()
            if (cities.isEmpty()) return Result.success()

            val settings = settingsStore.settings.first()
            val states = if (settings.useCaiyun) {
                cities.map { repository.getWeatherState(it) }
            } else {
                cities.map { repository.getWeatherState(it) }
            }
            val now = System.currentTimeMillis()
            cacheStore.save(states, now)
            WeatherNotificationHelper.maybeNotifyRain(
                applicationContext,
                states,
                settings.rainAlertsEnabled
            )
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "weather_periodic_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(45, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
