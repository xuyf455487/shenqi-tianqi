package com.shenqi.weather

import android.app.Application
import com.shenqi.weather.di.appModule
import com.shenqi.weather.worker.WeatherRefreshWorker
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class ShenqiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@ShenqiApplication)
            modules(appModule)
            workManagerFactory()
        }
        WeatherRefreshWorker.schedule(this)
    }
}
