package com.shenqi.weather.data.api

import com.shenqi.weather.data.model.HourlyForecastItem

/** 从分钟级/逐小时预报推算雨、雪何时渐停 */
object PrecipStopHelper {

    private val RAIN_CODES = setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
    private val SNOW_CODES = setOf(71, 73, 75, 77, 85, 86)

    /** 雷达降水强度阈值（0~1），低于此视为无降水 */
    private const val MINUTELY_THRESHOLD = 0.0314

    fun isRainCode(code: Int): Boolean = code in RAIN_CODES

    fun isSnowCode(code: Int): Boolean = code in SNOW_CODES

    fun isPrecipCode(code: Int): Boolean = isRainCode(code) || isSnowCode(code)

    /**
     * 彩云分钟级：扫描 [precipitation2h] 找到第一个无降水分钟。
     * @return 距渐停的分钟数；null 表示 2 小时内不会停或无法判断。
     */
    fun stopMinutesFromMinutely(
        precipitation2h: List<Double>,
        currentlyPrecipitating: Boolean
    ): Int? {
        if (!currentlyPrecipitating || precipitation2h.isEmpty()) return null
        for (i in precipitation2h.indices) {
            if (precipitation2h[i] <= MINUTELY_THRESHOLD) return i
        }
        return null
    }

    /** 当前分钟是否有降水（用于与实况 skycon 交叉验证） */
    fun isMinutelyPrecipitating(precipitation2h: List<Double>): Boolean =
        precipitation2h.firstOrNull()?.let { it > MINUTELY_THRESHOLD } == true

    /**
     * 逐小时兜底：从下一小时起找第一个非降水 weather code。
     * @return 距渐停的大致分钟数；null 表示预报窗口内不会停。
     */
    fun stopMinutesFromHourly(currentCode: Int, hourly: List<HourlyForecastItem>): Int? {
        if (!isPrecipCode(currentCode) || hourly.size < 2) return null
        for (i in 1 until hourly.size) {
            if (!isPrecipCode(hourly[i].weatherCode)) return i * 60
        }
        return null
    }

    fun buildStopMessage(
        stopMinutes: Int?,
        weatherCode: Int,
        caiyunDescription: String? = null,
        maxWindowMinutes: Int = 120
    ): String? {
        if (!isPrecipCode(weatherCode)) return null

        val isSnow = isSnowCode(weatherCode)
        val precipLabel = if (isSnow) "雪" else "雨"

        caiyunDescription
            ?.trim()
            ?.takeIf { it.isNotBlank() && looksLikeStopHint(it) }
            ?.let { return it }

        return when (stopMinutes) {
            null -> "${maxWindowMinutes / 60}小时内${precipLabel}暂不会停"
            0 -> "${precipLabel}即将渐停"
            in 1..59 -> "约${stopMinutes}分钟后${precipLabel}渐停"
            else -> {
                val hours = stopMinutes / 60
                val mins = stopMinutes % 60
                if (mins == 0) "约${hours}小时后${precipLabel}渐停"
                else "约${hours}小时${mins}分钟后${precipLabel}渐停"
            }
        }
    }

    /** 彩云 description 多为短临文案，可直接展示 */
    private fun looksLikeStopHint(text: String): Boolean {
        val keywords = listOf("雨", "雪", "停", "不会", "带伞", "出门", "渐", "转")
        return keywords.any { text.contains(it) }
    }
}
