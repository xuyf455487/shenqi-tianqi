package com.shenqi.weather.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CityResult(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null
)

@Serializable
data class GeocodingResponse(
    val results: List<CityResult>? = null
)

@Serializable
data class CurrentWeather(
    val temperature_2m: Double,
    val relative_humidity_2m: Double,
    val apparent_temperature: Double,
    val is_day: Int,
    val weather_code: Int,
    val wind_speed_10m: Double
)

@Serializable
data class HourlyForecast(
    val time: List<String>,
    val temperature_2m: List<Double>,
    val weather_code: List<Int>
)

@Serializable
data class DailyForecast(
    val time: List<String>,
    val weather_code: List<Int>,
    val temperature_2m_max: List<Double>,
    val temperature_2m_min: List<Double>,
    val uv_index_max: List<Double>? = null,
    val sunrise: List<String>? = null,
    val sunset: List<String>? = null,
    val precipitation_probability_max: List<Int>? = null
)

@Serializable
data class WeatherResponse(
    val latitude: Double,
    val longitude: Double,
    val current: CurrentWeather,
    val hourly: HourlyForecast,
    val daily: DailyForecast
)

@Serializable
data class CurrentAirQuality(
    @SerialName("us_aqi") val aqi_us: Int? = null,
    val pm2_5: Double? = null,
    val pm10: Double? = null
)

@Serializable
data class AirQualityResponse(
    val latitude: Double,
    val longitude: Double,
    val current: CurrentAirQuality
)

// UI 整合模型
@Serializable
data class WeatherState(
    val city: CityResult,
    val currentTemp: Double,
    val feelsLike: Double,
    val humidity: Double,
    val windSpeed: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val aqi: Int,
    val pm25: Double,
    val uvIndex: Double = 0.0,
    val precipProbability: Int = 0,
    /** 距雨/雪渐停的大致分钟数；null 表示窗口内不会停或无法判断 */
    val precipStopMinutes: Int? = null,
    /** 短临渐停文案，如「约23分钟后雨渐停」 */
    val precipStopMessage: String? = null,
    /** 分钟级降水强度（0~1），彩云 minutely 数据 */
    val minutelyPrecip: List<Double> = emptyList(),
    /** 彩云紫外线文字描述 */
    val uvDescription: String? = null,
    val sunrise: String = "",
    val sunset: String = "",
    val hourlyForecasts: List<HourlyForecastItem>,
    val dailyForecasts: List<DailyForecastItem>,
    val isError: Boolean = false,
    val errorMsg: String? = null
)

@Serializable
data class HourlyForecastItem(
    val timeString: String,
    val temp: Double,
    val weatherCode: Int
)

@Serializable
data class DailyForecastItem(
    val dayName: String,
    val tempMax: Double,
    val tempMin: Double,
    val weatherCode: Int
)
