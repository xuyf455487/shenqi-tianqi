package com.shenqi.weather.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shenqi.weather.data.local.AppSettings
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.TempUnit
import com.shenqi.weather.data.local.WidgetCityMode
import com.shenqi.weather.data.local.WindUnit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val store: SettingsStore) : ViewModel() {

    val settings: StateFlow<AppSettings> = store.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    fun setTempUnit(unit: TempUnit) = viewModelScope.launch { store.setTempUnit(unit) }
    fun setWindUnit(unit: WindUnit) = viewModelScope.launch { store.setWindUnit(unit) }
    fun setHour24(value: Boolean) = viewModelScope.launch { store.setHour24(value) }
    fun setForceDark(value: Boolean) = viewModelScope.launch { store.setForceDark(value) }
    fun setCaiyunToken(token: String) = viewModelScope.launch { store.setCaiyunToken(token) }
    fun setWidgetCityMode(mode: WidgetCityMode) = viewModelScope.launch { store.setWidgetCityMode(mode) }
    fun setRainAlertsEnabled(enabled: Boolean) = viewModelScope.launch { store.setRainAlertsEnabled(enabled) }
}
