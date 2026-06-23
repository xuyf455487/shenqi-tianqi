package com.shenqi.weather.ui.home

import androidx.compose.ui.graphics.Color
import com.shenqi.weather.data.model.WeatherState
import java.util.Calendar

fun getWeatherDescription(code: Int): String = when (code) {
    0 -> "晴天"
    1 -> "晴间多云"
    2 -> "多云"
    3 -> "阴天"
    45, 48 -> "雾天"
    51 -> "毛毛雨"
    53 -> "小毛毛雨"
    55 -> "毛毛雨"
    61 -> "小雨"
    63 -> "中雨"
    65 -> "大雨"
    71 -> "小雪"
    73 -> "中雪"
    75 -> "大雪"
    77 -> "小冰雹"
    80, 81, 82 -> "骤雨"
    85, 86 -> "阵雪"
    95 -> "雷阵雨"
    96 -> "雷阵雨伴有冰雹"
    99 -> "雷阵雨伴有大冰雹"
    else -> "多云"
}

fun getAqiCategory(aqi: Int): String = when {
    aqi <= 50 -> "优"
    aqi <= 100 -> "良"
    aqi <= 150 -> "轻度污染"
    aqi <= 200 -> "中度污染"
    else -> "重度污染"
}

fun getAqiColor(aqi: Int): Color = when {
    aqi <= 50 -> Color(0xFF22C55E)
    aqi <= 100 -> Color(0xFFEAB308)
    aqi <= 150 -> Color(0xFFF97316)
    else -> Color(0xFFEF4444)
}

fun getAqiAdvice(aqi: Int): String = when {
    aqi <= 50 -> "空气质量极佳，非常适合户外活动"
    aqi <= 100 -> "空气质量可接受，敏感人群需注意"
    aqi <= 150 -> "敏感人群应减少长时间户外活动"
    else -> "建议佩戴口罩，关闭门窗"
}

fun uvLevel(uv: Double): String = when {
    uv < 3 -> "较弱"
    uv < 6 -> "中等"
    uv < 8 -> "较强"
    uv < 11 -> "很强"
    else -> "极强"
}

/** 根据天气、昼夜、温度与短临信息生成个性化问候语 */
fun getGreeting(data: WeatherState): String {
    data.precipStopMessage?.takeIf { it.isNotBlank() }?.let { msg ->
        return when {
            msg.contains("雪") -> "$msg，出门注意防滑 ❄️"
            else -> "$msg，记得带伞 ☔"
        }
    }
    if (data.aqi > 150) return "空气质量较差，建议减少户外活动 😷"
    if (data.uvIndex >= 8 && data.isDay) return "紫外线很强，注意防晒 🧴"

    val code = data.weatherCode
    val isDay = data.isDay
    val temp = data.currentTemp.toInt()
    if (!isDay) return when (code) {
        0, 1 -> "夜空清朗，记得早点休息 🌙"
        95, 96, 99 -> "雷雨夜，待在家里最安心 ⚡"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "夜雨绵绵，盖好被子别着凉 🌧"
        71, 73, 75, 77, 85, 86 -> "夜里飘雪，注意保暖呀 ❄️"
        else -> "晚安，做个好梦 😴"
    }
    return when (code) {
        0, 1 -> if (temp >= 30) "阳光火辣，记得防晒补水 ☀️" else "阳光正好，适合出门走走 ☀️"
        2 -> "云朵作伴，是个舒服的好天气 ⛅"
        3 -> "天色微阴，心情也要晴朗哦 ☁️"
        45, 48 -> "雾气朦胧，出行注意安全 🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "记得带伞，别被雨淋湿啦 ☔"
        71, 73, 75, 77, 85, 86 -> "下雪啦，穿暖一点出门吧 ❄️"
        95, 96, 99 -> "有雷阵雨，尽量减少外出 ⛈️"
        else -> "今天也要元气满满呀 ✨"
    }
}

/** 兼容旧调用 */
fun getGreeting(code: Int, isDay: Boolean, temp: Int): String =
    getGreeting(
        WeatherState(
            city = com.shenqi.weather.data.model.CityResult(0, "", 0.0, 0.0),
            currentTemp = temp.toDouble(),
            feelsLike = temp.toDouble(),
            humidity = 0.0,
            windSpeed = 0.0,
            weatherCode = code,
            isDay = isDay,
            aqi = 0,
            pm25 = 0.0,
            hourlyForecasts = emptyList(),
            dailyForecasts = emptyList()
        )
    )

/** 把毫秒时间戳格式化为当天 HH:mm */
fun formatClock(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    return "%02d:%02d".format(h, m)
}

/** 生成可分享的天气摘要文本 */
fun buildShareText(data: WeatherState, tempLabel: String, feelsLabel: String): String {
    val desc = getWeatherDescription(data.weatherCode)
    val aqi = if (data.aqi > 0) " · AQI ${data.aqi}（${getAqiCategory(data.aqi)}）" else ""
    val precip = data.precipStopMessage?.let { "\n$it" } ?: ""
    return buildString {
        appendLine("📍 ${data.city.name}")
        appendLine("🌡 $tempLabel · $desc · 体感 $feelsLabel$aqi")
        data.dailyForecasts.firstOrNull()?.let { day ->
            append("📅 今日 ")
            append("${day.tempMin.toInt()}° ~ ${day.tempMax.toInt()}°")
        }
        append(precip)
        append("\n\n—— 来自神奇天气")
    }
}
