package com.shenqi.weather.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class TempUnit { CELSIUS, FAHRENHEIT }
enum class WindUnit { KMH, MS }

/** 桌面小组件显示哪座城市 */
enum class WidgetCityMode { SELECTED, FIRST, LOCATION }

data class AppSettings(
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val hour24: Boolean = true,
    val forceDark: Boolean = false,
    val caiyunToken: String = "",
    val widgetCityMode: WidgetCityMode = WidgetCityMode.SELECTED,
    val rainAlertsEnabled: Boolean = true,
    val selectedCityIndex: Int = 0
) {
    /** 已配置彩云 token 时优先使用国内数据源 */
    val useCaiyun: Boolean get() = caiyunToken.isNotBlank()
}

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings_pref")

class SettingsStore(private val context: Context) {
    private val keyTempUnit = stringPreferencesKey("temp_unit")
    private val keyWindUnit = stringPreferencesKey("wind_unit")
    private val keyHour24 = booleanPreferencesKey("hour_24")
    private val keyForceDark = booleanPreferencesKey("force_dark")
    private val keyCaiyunToken = stringPreferencesKey("caiyun_token")
    private val keyWidgetCityMode = stringPreferencesKey("widget_city_mode")
    private val keyRainAlerts = booleanPreferencesKey("rain_alerts")
    private val keySelectedCityIndex = stringPreferencesKey("selected_city_index")

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { p ->
        AppSettings(
            tempUnit = if (p[keyTempUnit] == "F") TempUnit.FAHRENHEIT else TempUnit.CELSIUS,
            windUnit = if (p[keyWindUnit] == "MS") WindUnit.MS else WindUnit.KMH,
            hour24 = p[keyHour24] ?: true,
            forceDark = p[keyForceDark] ?: false,
            caiyunToken = p[keyCaiyunToken] ?: "",
            widgetCityMode = when (p[keyWidgetCityMode]) {
                "FIRST" -> WidgetCityMode.FIRST
                "LOCATION" -> WidgetCityMode.LOCATION
                else -> WidgetCityMode.SELECTED
            },
            rainAlertsEnabled = p[keyRainAlerts] ?: true,
            selectedCityIndex = p[keySelectedCityIndex]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        )
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.settingsDataStore.edit { it[keyTempUnit] = if (unit == TempUnit.FAHRENHEIT) "F" else "C" }
    }

    suspend fun setWindUnit(unit: WindUnit) {
        context.settingsDataStore.edit { it[keyWindUnit] = if (unit == WindUnit.MS) "MS" else "KMH" }
    }

    suspend fun setHour24(value: Boolean) {
        context.settingsDataStore.edit { it[keyHour24] = value }
    }

    suspend fun setForceDark(value: Boolean) {
        context.settingsDataStore.edit { it[keyForceDark] = value }
    }

    suspend fun setCaiyunToken(token: String) {
        context.settingsDataStore.edit { it[keyCaiyunToken] = token.trim() }
    }

    suspend fun setWidgetCityMode(mode: WidgetCityMode) {
        context.settingsDataStore.edit {
            it[keyWidgetCityMode] = when (mode) {
                WidgetCityMode.FIRST -> "FIRST"
                WidgetCityMode.LOCATION -> "LOCATION"
                WidgetCityMode.SELECTED -> "SELECTED"
            }
        }
    }

    suspend fun setRainAlertsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyRainAlerts] = enabled }
    }

    suspend fun setSelectedCityIndex(index: Int) {
        context.settingsDataStore.edit { it[keySelectedCityIndex] = index.coerceAtLeast(0).toString() }
    }
}
