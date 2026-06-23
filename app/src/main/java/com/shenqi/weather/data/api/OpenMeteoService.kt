package com.shenqi.weather.data.api

import com.shenqi.weather.data.model.AirQualityResponse
import com.shenqi.weather.data.model.CityResult
import com.shenqi.weather.data.model.GeocodingResponse
import com.shenqi.weather.data.model.WeatherResponse
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class OpenMeteoService {
    private val client = HttpClient(OkHttp) {
        engine {
            config {
                connectTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                readTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                writeTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
            }
        }
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
            })
        }
    }

    /**
     * 根据城市名字搜索城市经纬度 (Geocoding)
     */
    suspend fun searchCity(name: String): List<CityResult> {
        return try {
            val response: GeocodingResponse = client.get("https://geocoding-api.open-meteo.com/v1/search") {
                parameter("name", name)
                parameter("count", 10)
                parameter("language", "zh")
                parameter("format", "json")
            }.body()
            response.results ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * 获取详细的天气情况
     */
    suspend fun getWeather(lat: Double, lon: Double): WeatherResponse {
        return client.get("https://api.open-meteo.com/v1/forecast") {
            parameter("latitude", lat)
            parameter("longitude", lon)
            parameter("current", "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m")
            parameter("hourly", "temperature_2m,weather_code")
            parameter("daily", "weather_code,temperature_2m_max,temperature_2m_min,uv_index_max,sunrise,sunset,precipitation_probability_max")
            parameter("timezone", "auto")
        }.body()
    }

    /**
     * 获取空气质量 AQI 指数
     */
    suspend fun getAirQuality(lat: Double, lon: Double): AirQualityResponse {
        return client.get("https://air-quality-api.open-meteo.com/v1/air-quality") {
            parameter("latitude", lat)
            parameter("longitude", lon)
            parameter("current", "us_aqi,pm2_5,pm10")
            parameter("timezone", "auto")
        }.body()
    }

    fun close() {
        client.close()
    }
}
