package com.shenqi.weather.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CaiyunResponse(
    val status: String,
    val error: String? = null,
    val result: CaiyunResult? = null
)

@Serializable
data class CaiyunResult(
    val realtime: CaiyunRealtime? = null,
    val minutely: CaiyunMinutely? = null,
    val hourly: CaiyunHourly? = null,
    val daily: CaiyunDaily? = null,
    @SerialName("forecast_keypoint") val forecastKeypoint: String? = null
)

@Serializable
data class CaiyunMinutely(
    val status: String = "",
    val precipitation_2h: List<Double> = emptyList(),
    val precipitation: List<Double> = emptyList(),
    val description: String = ""
)

@Serializable
data class CaiyunRealtime(
    val temperature: Double = 0.0,
    val humidity: Double = 0.0,
    val skycon: String = "CLEAR_DAY",
    val apparent_temperature: Double = 0.0,
    val wind: CaiyunWind = CaiyunWind(),
    val air_quality: CaiyunAirQuality = CaiyunAirQuality(),
    val life_index: CaiyunLifeIndex? = null
)

@Serializable
data class CaiyunWind(val speed: Double = 0.0, val direction: Double = 0.0)

@Serializable
data class CaiyunAirQuality(
    val pm25: Int = 0,
    val aqi: CaiyunAqi = CaiyunAqi()
)

@Serializable
data class CaiyunAqi(val chn: Int = 0, val usa: Int = 0)

@Serializable
data class CaiyunLifeIndex(val ultraviolet: CaiyunIndexItem? = null)

@Serializable
data class CaiyunIndexItem(val index: Int = 0, val desc: String = "")

@Serializable
data class CaiyunHourly(
    val temperature: List<CaiyunTimeValue> = emptyList(),
    val skycon: List<CaiyunTimeSkycon> = emptyList(),
    val precipitation: List<CaiyunPrecipItem> = emptyList()
)

@Serializable
data class CaiyunTimeValue(val datetime: String = "", val value: Double = 0.0)

@Serializable
data class CaiyunTimeSkycon(val datetime: String = "", val value: String = "CLEAR_DAY")

@Serializable
data class CaiyunPrecipItem(
    val datetime: String = "",
    val value: Double = 0.0,
    val probability: Int = 0
)

@Serializable
data class CaiyunDaily(
    val astro: List<CaiyunAstro> = emptyList(),
    val temperature: List<CaiyunDailyTemp> = emptyList(),
    val skycon: List<CaiyunDailySkycon> = emptyList(),
    val precipitation: List<CaiyunDailyPrecip> = emptyList(),
    val life_index: CaiyunDailyLifeIndex? = null
)

@Serializable
data class CaiyunAstro(
    val date: String = "",
    val sunrise: CaiyunSunTime = CaiyunSunTime(),
    val sunset: CaiyunSunTime = CaiyunSunTime()
)

@Serializable
data class CaiyunSunTime(val time: String = "")

@Serializable
data class CaiyunDailyTemp(
    val date: String = "",
    val max: Double = 0.0,
    val min: Double = 0.0
)

@Serializable
data class CaiyunDailySkycon(val date: String = "", val value: String = "CLEAR_DAY")

@Serializable
data class CaiyunDailyPrecip(
    val date: String = "",
    val probability: Int = 0
)

@Serializable
data class CaiyunDailyLifeIndex(
    val ultraviolet: List<CaiyunDailyIndexItem> = emptyList()
)

@Serializable
data class CaiyunDailyIndexItem(val date: String = "", val index: String = "0", val desc: String = "")
