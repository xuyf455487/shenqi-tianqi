package com.shenqi.weather.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shenqi.weather.data.model.CityResult
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.searchHistoryDataStore by preferencesDataStore(name = "search_history_pref")

/** 最近搜索过的城市，最多保留 8 条 */
class SearchHistoryStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val keyHistory = stringPreferencesKey("search_history")

    suspend fun getHistory(): List<CityResult> {
        val raw = context.searchHistoryDataStore.data.first()[keyHistory] ?: return emptyList()
        return try {
            json.decodeFromString<List<CityResult>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addCity(city: CityResult) {
        val current = getHistory().filterNot { it.id == city.id }
        val updated = listOf(city) + current
        context.searchHistoryDataStore.edit { prefs ->
            prefs[keyHistory] = json.encodeToString(updated.take(8))
        }
    }

    suspend fun clear() {
        context.searchHistoryDataStore.edit { it.remove(keyHistory) }
    }
}
