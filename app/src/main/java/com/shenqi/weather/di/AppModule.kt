package com.shenqi.weather.di

import com.shenqi.weather.data.api.CaiyunService
import com.shenqi.weather.data.api.NominatimService
import com.shenqi.weather.data.api.OpenMeteoService
import com.shenqi.weather.data.local.SavedCityStore
import com.shenqi.weather.data.local.SearchHistoryStore
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WeatherCacheStore
import com.shenqi.weather.data.repository.WeatherRepository
import com.shenqi.weather.viewmodel.SettingsViewModel
import com.shenqi.weather.viewmodel.WeatherViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { OpenMeteoService() }
    single { NominatimService() }
    single { CaiyunService() }
    single { SavedCityStore(androidContext()) }
    single { SettingsStore(androidContext()) }
    single { WeatherCacheStore(androidContext()) }
    single { SearchHistoryStore(androidContext()) }
    single {
        WeatherRepository(
            openMeteoService = get(),
            nominatimService = get(),
            caiyunService = get(),
            settingsStore = get(),
            cityStore = get(),
            cacheStore = get(),
            searchHistoryStore = get()
        )
    }
    viewModel { WeatherViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get()) }
}
