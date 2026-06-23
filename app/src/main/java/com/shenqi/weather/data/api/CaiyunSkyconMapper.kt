package com.shenqi.weather.data.api

/** 彩云 skycon 映射到 Open-Meteo WMO 天气代码，复用现有图标与主题 */
object CaiyunSkyconMapper {

    fun toWeatherCode(skycon: String): Int = when (skycon) {
        "CLEAR_DAY", "CLEAR_NIGHT" -> 0
        "PARTLY_CLOUDY_DAY", "PARTLY_CLOUDY_NIGHT" -> 2
        "CLOUDY" -> 3
        "LIGHT_HAZE", "MODERATE_HAZE", "HEAVY_HAZE", "FOG" -> 45
        "LIGHT_RAIN" -> 61
        "MODERATE_RAIN" -> 63
        "HEAVY_RAIN" -> 65
        "STORM_RAIN" -> 95
        "LIGHT_SNOW" -> 71
        "MODERATE_SNOW" -> 73
        "HEAVY_SNOW", "STORM_SNOW" -> 75
        "DUST", "SAND", "WIND" -> 48
        else -> 3
    }

    fun isDay(skycon: String): Boolean = !skycon.endsWith("_NIGHT")
}
