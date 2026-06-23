package com.shenqi.weather

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.shenqi.weather.ui.city.CityManagementScreen
import com.shenqi.weather.ui.home.WeatherHomeScreen
import com.shenqi.weather.ui.settings.PrivacyPolicyScreen
import com.shenqi.weather.ui.settings.SettingsScreen
import com.shenqi.weather.viewmodel.SettingsViewModel
import com.shenqi.weather.viewmodel.WeatherViewModel

@Composable
fun MainNavigation(viewModel: WeatherViewModel, settingsViewModel: SettingsViewModel) {
  val backStack = rememberNavBackStack(Home)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<Home> {
          WeatherHomeScreen(
              viewModel = viewModel,
              onManageCitiesClick = { backStack.add(CityManagement) }
          )
        }
        entry<CityManagement> {
          CityManagementScreen(
              viewModel = viewModel,
              onBackClick = { backStack.removeLastOrNull() },
              onSettingsClick = { backStack.add(Settings) }
          )
        }
        entry<Settings> {
          SettingsScreen(
              viewModel = settingsViewModel,
              onBackClick = { backStack.removeLastOrNull() },
              onDataSourceChanged = { viewModel.refreshWeather() },
              onPrivacyClick = { backStack.add(PrivacyPolicy) }
          )
        }
        entry<PrivacyPolicy> {
          PrivacyPolicyScreen(onBackClick = { backStack.removeLastOrNull() })
        }
      },
  )
}
