package com.shenqi.weather.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 年轻活泼配色系统。
 * 每种天气采用鲜明饱和的渐变背景，搭配半透明白色圆润卡片与一个明快的强调色，
 * 整体保持统一的白色文字，干净、生动、有活力。
 */
data class WeatherColorScheme(
    val bgGradient: Brush,
    val cardBackground: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val isDark: Boolean
)

object WeatherTheme {
    private fun vGradient(colors: List<Color>) = Brush.verticalGradient(colors)

    // 半透明白色圆润卡片（毛玻璃质感但干净无噪点）
    private val Card = Color.White.copy(alpha = 0.16f)
    private val CardBorder = Color.White.copy(alpha = 0.28f)
    private val TextPrimary = Color.White
    private val TextSecondary = Color.White.copy(alpha = 0.78f)

    // 晴天（活力天蓝）
    val Sunny = WeatherColorScheme(
        bgGradient = vGradient(listOf(Color(0xFF2196F3), Color(0xFF42A5F5), Color(0xFF7FD0FF))),
        cardBackground = Card,
        cardBorder = CardBorder,
        textPrimary = TextPrimary,
        textSecondary = TextSecondary,
        accent = Color(0xFFFFD54F),
        isDark = true
    )

    // 多云 / 阴天（清新蓝紫）
    val Cloudy = WeatherColorScheme(
        bgGradient = vGradient(listOf(Color(0xFF5C6BC0), Color(0xFF7986CB), Color(0xFFA7B4E8))),
        cardBackground = Card,
        cardBorder = CardBorder,
        textPrimary = TextPrimary,
        textSecondary = TextSecondary,
        accent = Color(0xFFFFE082),
        isDark = true
    )

    // 雨天 / 雷雨（深邃蓝）
    val Rain = WeatherColorScheme(
        bgGradient = vGradient(listOf(Color(0xFF3A6FB0), Color(0xFF2C4D77), Color(0xFF1B2C44))),
        cardBackground = Color.White.copy(alpha = 0.14f),
        cardBorder = Color.White.copy(alpha = 0.24f),
        textPrimary = TextPrimary,
        textSecondary = Color.White.copy(alpha = 0.75f),
        accent = Color(0xFF4FC3F7),
        isDark = true
    )

    // 雷阵雨（电光紫）
    val Storm = WeatherColorScheme(
        bgGradient = vGradient(listOf(Color(0xFF5E5191), Color(0xFF433A6B), Color(0xFF241F3C))),
        cardBackground = Color.White.copy(alpha = 0.14f),
        cardBorder = Color.White.copy(alpha = 0.24f),
        textPrimary = TextPrimary,
        textSecondary = Color.White.copy(alpha = 0.75f),
        accent = Color(0xFFFFD54F),
        isDark = true
    )

    // 雪天（冰爽蓝）
    val Snow = WeatherColorScheme(
        bgGradient = vGradient(listOf(Color(0xFF6DA8E0), Color(0xFF5288C4), Color(0xFF3E6FB0))),
        cardBackground = Color.White.copy(alpha = 0.18f),
        cardBorder = Color.White.copy(alpha = 0.30f),
        textPrimary = TextPrimary,
        textSecondary = Color.White.copy(alpha = 0.80f),
        accent = Color(0xFFE3F2FD),
        isDark = true
    )

    // 雾天（柔雾灰蓝）
    val Fog = WeatherColorScheme(
        bgGradient = vGradient(listOf(Color(0xFF77869B), Color(0xFF8C9AAE), Color(0xFFAAB6C6))),
        cardBackground = Color.White.copy(alpha = 0.18f),
        cardBorder = Color.White.copy(alpha = 0.30f),
        textPrimary = TextPrimary,
        textSecondary = Color.White.copy(alpha = 0.80f),
        accent = Color(0xFFE0E0E0),
        isDark = true
    )

    // 夜晚（梦幻靛紫）
    val Night = WeatherColorScheme(
        bgGradient = vGradient(listOf(Color(0xFF24305E), Color(0xFF2A1F55), Color(0xFF141329))),
        cardBackground = Color.White.copy(alpha = 0.12f),
        cardBorder = Color.White.copy(alpha = 0.22f),
        textPrimary = TextPrimary,
        textSecondary = Color.White.copy(alpha = 0.72f),
        accent = Color(0xFFFFD54F),
        isDark = true
    )

    fun getColorScheme(weatherCode: Int, isDay: Boolean = true): WeatherColorScheme {
        if (!isDay) return Night
        return when (weatherCode) {
            0, 1 -> Sunny
            2, 3 -> Cloudy
            45, 48 -> Fog
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Rain
            71, 73, 75, 77, 85, 86 -> Snow
            95, 96, 99 -> Storm
            else -> Sunny
        }
    }
}

/**
 * 干净的圆润卡片 Modifier：半透明背景 + 细腻描边。
 */
fun Modifier.softCard(
    backgroundColor: Color,
    borderColor: Color,
    radius: Dp = 28.dp
): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(backgroundColor)
        .border(1.dp, borderColor, shape)
}

private val DarkColorScheme = darkColorScheme(primary = Purple80, secondary = PurpleGrey80, tertiary = Pink80)
private val LightColorScheme = lightColorScheme(primary = Purple40, secondary = PurpleGrey40, tertiary = Pink40)

@Composable
fun Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
