package com.shenqi.weather.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shenqi.weather.data.model.CityResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "saved_cities_pref")

class SavedCityStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val keySavedCities = stringPreferencesKey("saved_cities_list")

    /**
     * 获取收藏城市列表。如果为空，则默认返回“北京市”和“上海市”作为初始化城市。
     */
    val savedCities: Flow<List<CityResult>> = context.dataStore.data.map { preferences ->
        val jsonStr = preferences[keySavedCities]
        if (jsonStr.isNullOrEmpty()) {
            listOf(
                CityResult(id = 1816670, name = "北京市", latitude = 39.9075, longitude = 116.3972, country = "中国", admin1 = "北京"),
                CityResult(id = 1796236, name = "上海市", latitude = 31.2222, longitude = 121.4581, country = "中国", admin1 = "上海")
            )
        } else {
            try {
                json.decodeFromString<List<CityResult>>(jsonStr)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /**
     * 保存城市列表到本地 preferences
     */
    suspend fun saveCities(cities: List<CityResult>) {
        context.dataStore.edit { preferences ->
            preferences[keySavedCities] = json.encodeToString(cities)
        }
    }
}
