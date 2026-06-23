package com.shenqi.weather.data.api

import com.shenqi.weather.data.model.CityResult
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class NominatimPlace(
    @SerialName("place_id") val placeId: Long = 0,
    val lat: String = "0",
    val lon: String = "0",
    @SerialName("display_name") val displayName: String = "",
    val type: String? = null
)

class NominatimService {
    private val client = HttpClient(OkHttp) {
        engine {
            config {
                connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            }
        }
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    /**
     * 使用 OpenStreetMap Nominatim 搜索中国城市/县城，对县级地名覆盖更好。
     * 使用政策要求提供 User-Agent，且不宜高频调用。
     */
    suspend fun searchCity(name: String): List<CityResult> {
        if (name.isBlank()) return emptyList()
        return try {
            val places: List<NominatimPlace> = client.get("https://nominatim.openstreetmap.org/search") {
                parameter("q", name.trim())
                parameter("countrycodes", "cn")
                parameter("format", "json")
                parameter("limit", 10)
                parameter("accept-language", "zh")
                header("User-Agent", "ShenqiWeather/1.0 (com.shenqi.weather)")
            }.body()
            places.mapNotNull { it.toCityResult() }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun close() {
        client.close()
    }
}

private fun NominatimPlace.toCityResult(): CityResult? {
    val lat = lat.toDoubleOrNull() ?: return null
    val lon = lon.toDoubleOrNull() ?: return null
    val parts = displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
    if (parts.isEmpty()) return null

    val name = parts.first()
    val country = parts.lastOrNull()?.takeIf { it.contains("中国") } ?: "中国"
    // display_name 形如：昆山市, 苏州市, 江苏省, 中国
    val admin1 = when {
        parts.size >= 3 -> "${parts[1]} · ${parts[2]}"
        parts.size == 2 -> parts[1]
        else -> null
    }

    return CityResult(
        id = placeId,
        name = name,
        latitude = lat,
        longitude = lon,
        country = country,
        admin1 = admin1
    )
}
