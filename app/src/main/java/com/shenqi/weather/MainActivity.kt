package com.shenqi.weather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shenqi.weather.data.api.CaiyunService
import com.shenqi.weather.data.api.NominatimService
import com.shenqi.weather.data.api.OpenMeteoService
import com.shenqi.weather.data.local.SavedCityStore
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WeatherCacheStore
import com.shenqi.weather.data.repository.WeatherRepository
import com.shenqi.weather.theme.Theme
import com.shenqi.weather.ui.LocalAppSettings
import com.shenqi.weather.viewmodel.SettingsViewModel
import com.shenqi.weather.viewmodel.WeatherViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
  private lateinit var openMeteoService: OpenMeteoService
  private lateinit var nominatimService: NominatimService
  private lateinit var caiyunService: CaiyunService
  private lateinit var cityStore: SavedCityStore
  private lateinit var settingsStore: SettingsStore
  private lateinit var cacheStore: WeatherCacheStore
  private lateinit var repository: WeatherRepository
  private lateinit var viewModel: WeatherViewModel
  private lateinit var settingsViewModel: SettingsViewModel

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    openMeteoService = OpenMeteoService()
    nominatimService = NominatimService()
    caiyunService = CaiyunService()
    cityStore = SavedCityStore(applicationContext)
    settingsStore = SettingsStore(applicationContext)
    cacheStore = WeatherCacheStore(applicationContext)
    seedCaiyunTokenIfNeeded()
    repository = WeatherRepository(openMeteoService, nominatimService, caiyunService, settingsStore, cityStore, cacheStore)
    viewModel = WeatherViewModel(repository, settingsStore)
    settingsViewModel = SettingsViewModel(settingsStore)

    enableEdgeToEdge()
    setContent {
      val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
      Theme {
        CompositionLocalProvider(LocalAppSettings provides settings) {
          Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
          ) {
            MainNavigation(viewModel, settingsViewModel)
          }
        }
      }
    }
  }

  /** 首次启动时从 local.properties 注入开发用彩云 token（不入库） */
  private fun seedCaiyunTokenIfNeeded() {
    runBlocking {
      val current = settingsStore.settings.first()
      val defaultToken = BuildConfig.CAIYUN_TOKEN_DEFAULT
      if (current.caiyunToken.isBlank() && defaultToken.isNotBlank()) {
        settingsStore.setCaiyunToken(defaultToken)
      }
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    openMeteoService.close()
    nominatimService.close()
    caiyunService.close()
  }
}
