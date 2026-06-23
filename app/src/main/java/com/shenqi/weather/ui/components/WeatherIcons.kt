package com.shenqi.weather.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/**
 * 友好、扁平、圆润的天气图标类型。
 */
enum class WeatherIconType {
    CLEAR_DAY, CLEAR_NIGHT, PARTLY_DAY, PARTLY_NIGHT, CLOUDY, FOG, RAIN, SNOW, THUNDER
}

fun weatherIconType(weatherCode: Int, isDay: Boolean): WeatherIconType = when (weatherCode) {
    0 -> if (isDay) WeatherIconType.CLEAR_DAY else WeatherIconType.CLEAR_NIGHT
    1 -> if (isDay) WeatherIconType.CLEAR_DAY else WeatherIconType.CLEAR_NIGHT
    2 -> if (isDay) WeatherIconType.PARTLY_DAY else WeatherIconType.PARTLY_NIGHT
    3 -> WeatherIconType.CLOUDY
    45, 48 -> WeatherIconType.FOG
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherIconType.RAIN
    71, 73, 75, 77, 85, 86 -> WeatherIconType.SNOW
    95, 96, 99 -> WeatherIconType.THUNDER
    else -> if (isDay) WeatherIconType.CLEAR_DAY else WeatherIconType.CLEAR_NIGHT
}

private val SunCore = Color(0xFFFFD54F)
private val SunEdge = Color(0xFFFFB300)
private val SunGlow = Color(0xFFFFE082)
private val MoonColor = Color(0xFFFFF3C4)
private val CloudLight = Color(0xFFFFFFFF)
private val CloudShade = Color(0xFFE8EEF5)
private val CloudGrey = Color(0xFFD3DCE6)
private val RainColor = Color(0xFF4FC3F7)
private val SnowColor = Color(0xFFFFFFFF)
private val BoltColor = Color(0xFFFFD54F)

/**
 * 主天气图标。可选轻柔上下浮动动画，作为主视觉非常生动友好。
 */
@Composable
fun WeatherIcon(
    type: WeatherIconType,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "weatherIcon")
    val bob by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Canvas(modifier = modifier) {
        val w = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f + if (animated) bob * w * 0.018f else 0f
        when (type) {
            WeatherIconType.CLEAR_DAY -> drawSun(cx, cy, w, if (animated) spin else 0f)
            WeatherIconType.CLEAR_NIGHT -> drawMoon(cx, cy, w)
            WeatherIconType.PARTLY_DAY -> {
                drawSun(cx - w * 0.16f, cy - w * 0.14f, w * 0.62f, if (animated) spin else 0f)
                drawCloud(cx + w * 0.07f, cy + w * 0.12f, w * 0.78f, CloudLight, CloudShade)
            }
            WeatherIconType.PARTLY_NIGHT -> {
                drawMoon(cx - w * 0.16f, cy - w * 0.14f, w * 0.6f)
                drawCloud(cx + w * 0.07f, cy + w * 0.12f, w * 0.78f, CloudLight, CloudShade)
            }
            WeatherIconType.CLOUDY -> {
                drawCloud(cx - w * 0.08f, cy - w * 0.08f, w * 0.66f, CloudShade, CloudGrey)
                drawCloud(cx + w * 0.06f, cy + w * 0.08f, w * 0.82f, CloudLight, CloudShade)
            }
            WeatherIconType.FOG -> drawFog(cx, cy, w)
            WeatherIconType.RAIN -> drawRain(cx, cy, w, bob)
            WeatherIconType.SNOW -> drawSnow(cx, cy, w, bob)
            WeatherIconType.THUNDER -> drawThunder(cx, cy, w)
        }
    }
}

private fun DrawScope.drawSun(cx: Float, cy: Float, w: Float, rotation: Float) {
    val r = w * 0.2f
    // 柔光
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SunGlow.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 2.1f
        ),
        radius = r * 2.1f,
        center = Offset(cx, cy)
    )
    // 光芒
    rotate(rotation, pivot = Offset(cx, cy)) {
        val rayLen = r * 0.7f
        val rayW = w * 0.035f
        for (i in 0 until 8) {
            val a = Math.toRadians((i * 45).toDouble())
            val sx = cx + (r * 1.35f) * Math.cos(a).toFloat()
            val sy = cy + (r * 1.35f) * Math.sin(a).toFloat()
            val ex = cx + (r * 1.35f + rayLen) * Math.cos(a).toFloat()
            val ey = cy + (r * 1.35f + rayLen) * Math.sin(a).toFloat()
            drawLine(SunCore, Offset(sx, sy), Offset(ex, ey), strokeWidth = rayW, cap = StrokeCap.Round)
        }
    }
    // 太阳本体
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SunCore, SunEdge),
            center = Offset(cx - r * 0.25f, cy - r * 0.25f),
            radius = r * 1.3f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawMoon(cx: Float, cy: Float, w: Float) {
    val r = w * 0.22f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(MoonColor.copy(alpha = 0.5f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 2.2f
        ),
        radius = r * 2.2f,
        center = Offset(cx, cy)
    )
    // 用差集裁剪出弯月
    val cut = Path().apply {
        addOval(Rect(Offset(cx + r * 0.55f, cy - r * 0.45f), r * 1.05f))
    }
    clipPath(cut, clipOp = ClipOp.Difference) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, MoonColor),
                center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                radius = r * 1.4f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }
}

private fun DrawScope.drawCloud(cx: Float, cy: Float, cw: Float, top: Color, bottom: Color) {
    val path = Path()
    fun addCircle(dx: Float, dy: Float, rr: Float) {
        path.addOval(Rect(Offset(cx + dx, cy + dy), rr))
    }
    addCircle(-0.28f * cw, 0.02f * cw, 0.21f * cw)
    addCircle(0.30f * cw, 0.05f * cw, 0.18f * cw)
    addCircle(0.02f * cw, -0.14f * cw, 0.27f * cw)
    path.addRoundRect(
        androidx.compose.ui.geometry.RoundRect(
            rect = Rect(
                offset = Offset(cx - 0.48f * cw, cy + 0.0f * cw),
                size = Size(0.96f * cw, 0.26f * cw)
            ),
            cornerRadius = CornerRadius(0.14f * cw, 0.14f * cw)
        )
    )
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(top, bottom),
            startY = cy - 0.4f * cw,
            endY = cy + 0.3f * cw
        )
    )
}

private fun DrawScope.drawRain(cx: Float, cy: Float, w: Float, bob: Float) {
    drawCloud(cx, cy - w * 0.1f, w * 0.78f, CloudShade, CloudGrey)
    val dropTop = cy + w * 0.18f
    val len = w * 0.14f
    val xs = listOf(-0.22f, 0.0f, 0.22f)
    xs.forEachIndexed { i, fx ->
        val phase = (bob + i * 0.6f)
        val dy = (phase % 1f) * w * 0.06f
        val sx = cx + fx * w
        drawLine(
            RainColor,
            Offset(sx, dropTop + dy),
            Offset(sx - w * 0.03f, dropTop + len + dy),
            strokeWidth = w * 0.04f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnow(cx: Float, cy: Float, w: Float, bob: Float) {
    drawCloud(cx, cy - w * 0.1f, w * 0.78f, CloudLight, CloudShade)
    val xs = listOf(-0.22f, 0.02f, 0.24f)
    xs.forEachIndexed { i, fx ->
        val dy = ((bob + i * 0.5f) % 1f) * w * 0.05f
        drawCircle(
            color = SnowColor,
            radius = w * 0.035f,
            center = Offset(cx + fx * w, cy + w * 0.24f + dy)
        )
    }
}

private fun DrawScope.drawThunder(cx: Float, cy: Float, w: Float) {
    drawCloud(cx, cy - w * 0.1f, w * 0.8f, CloudShade, CloudGrey)
    val bolt = Path().apply {
        moveTo(cx + w * 0.04f, cy + w * 0.06f)
        lineTo(cx - w * 0.10f, cy + w * 0.24f)
        lineTo(cx + w * 0.01f, cy + w * 0.24f)
        lineTo(cx - w * 0.06f, cy + w * 0.42f)
        lineTo(cx + w * 0.16f, cy + w * 0.16f)
        lineTo(cx + w * 0.04f, cy + w * 0.16f)
        close()
    }
    drawPath(bolt, BoltColor)
}

private fun DrawScope.drawFog(cx: Float, cy: Float, w: Float) {
    drawCloud(cx, cy - w * 0.12f, w * 0.72f, CloudLight, CloudShade)
    val lineColor = Color.White.copy(alpha = 0.85f)
    val ys = listOf(0.18f, 0.30f, 0.42f)
    ys.forEachIndexed { i, fy ->
        val inset = w * (0.16f + i * 0.05f)
        drawLine(
            lineColor,
            Offset(cx - w * 0.34f + inset * 0.2f, cy + fy * w),
            Offset(cx + w * 0.34f - inset * 0.2f, cy + fy * w),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * 小尺寸天气图标，用于逐时 / 逐日列表，不带浮动动画，无光芒以保持整洁。
 */
@Composable
fun MiniWeatherIcon(
    weatherCode: Int,
    isDay: Boolean = true,
    modifier: Modifier = Modifier
) {
    val type = weatherIconType(weatherCode, isDay)
    Canvas(modifier = modifier) {
        val w = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        when (type) {
            WeatherIconType.CLEAR_DAY -> drawSun(cx, cy, w * 0.9f, 0f)
            WeatherIconType.CLEAR_NIGHT -> drawMoon(cx, cy, w * 0.95f)
            WeatherIconType.PARTLY_DAY -> {
                drawSun(cx - w * 0.18f, cy - w * 0.16f, w * 0.55f, 0f)
                drawCloud(cx + w * 0.08f, cy + w * 0.12f, w * 0.7f, CloudLight, CloudShade)
            }
            WeatherIconType.PARTLY_NIGHT -> {
                drawMoon(cx - w * 0.18f, cy - w * 0.16f, w * 0.5f)
                drawCloud(cx + w * 0.08f, cy + w * 0.12f, w * 0.7f, CloudLight, CloudShade)
            }
            WeatherIconType.CLOUDY -> drawCloud(cx, cy, w * 0.82f, CloudLight, CloudShade)
            WeatherIconType.FOG -> drawFog(cx, cy, w * 0.85f)
            WeatherIconType.RAIN -> drawRain(cx, cy, w * 0.85f, 0.5f)
            WeatherIconType.SNOW -> drawSnow(cx, cy, w * 0.85f, 0.5f)
            WeatherIconType.THUNDER -> drawThunder(cx, cy, w * 0.85f)
        }
    }
}
