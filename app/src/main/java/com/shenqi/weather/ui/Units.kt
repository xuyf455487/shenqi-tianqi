package com.shenqi.weather.ui

import androidx.compose.runtime.compositionLocalOf
import com.shenqi.weather.data.local.AppSettings
import com.shenqi.weather.data.local.TempUnit
import com.shenqi.weather.data.local.WindUnit
import kotlin.math.roundToInt

/**
 * 通过 CompositionLocal 把用户设置（单位 / 时制 / 主题）下发给所有界面，
 * 避免逐层透传。任何 @Composable 都可读取 LocalAppSettings.current。
 */
val LocalAppSettings = compositionLocalOf { AppSettings() }

/** 摄氏温度（数据源原始单位）转为当前设置单位的整数值 */
fun AppSettings.tempValue(celsius: Double): Int = when (tempUnit) {
    TempUnit.CELSIUS -> celsius.roundToInt()
    TempUnit.FAHRENHEIT -> (celsius * 9 / 5 + 32).roundToInt()
}

/** 带度数符号的温度文本，例如 "22°" */
fun AppSettings.tempLabel(celsius: Double): String = "${tempValue(celsius)}°"

/** 温度单位后缀，例如 "°C" / "°F" */
fun AppSettings.tempUnitSuffix(): String = if (tempUnit == TempUnit.FAHRENHEIT) "°F" else "°C"

/** 风速（km/h 原始）转为当前设置单位的数值 */
fun AppSettings.windValue(kmh: Double): Int = when (windUnit) {
    WindUnit.KMH -> kmh.roundToInt()
    WindUnit.MS -> (kmh / 3.6).roundToInt()
}

fun AppSettings.windUnitLabel(): String = if (windUnit == WindUnit.MS) "m/s" else "km/h"

/** 把 "HH:mm" 按 12/24 小时制格式化 */
fun AppSettings.formatTime(hhmm: String): String {
    if (hour24) return hhmm
    val parts = hhmm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return hhmm
    val m = parts.getOrNull(1) ?: "00"
    val period = if (h < 12) "AM" else "PM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "$h12:$m $period"
}
