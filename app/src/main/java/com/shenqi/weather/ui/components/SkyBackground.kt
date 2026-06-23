package com.shenqi.weather.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin

private data class Star(val x: Float, val y: Float, val r: Float, val phase: Float, val twinkle: Float)
private data class Cloud(val y: Float, val scale: Float, val speed: Float, val phase: Float, val alpha: Float)

/**
 * 环境天空背景：根据天气与昼夜，叠加缓慢飘动的云朵、夜晚的星空与流星、
 * 以及整体呼吸光晕，让静态渐变"活"起来。雨雪雷的粒子仍由 WeatherEffectsContainer 负责。
 */
@Composable
fun SkyBackground(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sky")

    // 整体呼吸（顶部光晕明暗起伏）
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    // 云朵漂移进度
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(60000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    // 星星闪烁相位
    val twinklePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle"
    )

    // 流星周期（0..1 循环，仅在尾段出现）
    val meteor by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meteor"
    )

    val isClear = weatherCode == 0 || weatherCode == 1
    val isCloudish = weatherCode == 2 || weatherCode == 3 || weatherCode == 45 || weatherCode == 48

    val stars = remember {
        List(60) {
            Star(
                x = Math.random().toFloat(),
                y = Math.random().toFloat() * 0.62f,
                r = 1f + Math.random().toFloat() * 1.8f,
                phase = Math.random().toFloat() * 6.28f,
                twinkle = 0.4f + Math.random().toFloat() * 0.6f
            )
        }
    }

    val clouds = remember {
        List(5) { i ->
            Cloud(
                y = 0.08f + i * 0.06f + Math.random().toFloat() * 0.03f,
                scale = 0.7f + Math.random().toFloat() * 0.7f,
                speed = 0.6f + Math.random().toFloat() * 0.9f,
                phase = Math.random().toFloat(),
                alpha = 0.06f + Math.random().toFloat() * 0.08f
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. 顶部呼吸光晕
        val glowColor = if (isDay) Color.White else Color(0xFFFFF3C4)
        val glowAlpha = (if (isDay) 0.18f else 0.12f) * (0.6f + 0.4f * breath)
        val glowCenter = Offset(w * (if (isDay) 0.7f else 0.3f), h * 0.12f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                center = glowCenter,
                radius = w * (0.7f + 0.08f * breath)
            ),
            radius = w * (0.7f + 0.08f * breath),
            center = glowCenter
        )

        // 2. 夜晚星空 + 流星
        if (!isDay) {
            stars.forEach { s ->
                val a = (0.35f + 0.65f * ((sin(twinklePhase + s.phase) + 1f) / 2f)) * s.twinkle
                drawCircle(
                    color = Color.White.copy(alpha = a),
                    radius = s.r,
                    center = Offset(s.x * w, s.y * h)
                )
            }
            // 流星：仅在 0.0~0.18 区间划过
            if (meteor < 0.18f) {
                val p = meteor / 0.18f
                val startX = w * 0.75f
                val startY = h * 0.08f
                val mx = startX - p * w * 0.6f
                val my = startY + p * h * 0.32f
                val tailX = mx + w * 0.10f
                val tailY = my - h * 0.05f
                val fade = (1f - p)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.9f * fade)),
                        start = Offset(tailX, tailY),
                        end = Offset(mx, my)
                    ),
                    start = Offset(tailX, tailY),
                    end = Offset(mx, my),
                    strokeWidth = 3f
                )
                drawCircle(Color.White.copy(alpha = fade), radius = 3f, center = Offset(mx, my))
            }
        }

        // 3. 白天 / 多云的漂移云朵
        if (isDay && (isClear || isCloudish)) {
            clouds.forEach { c ->
                val travel = ((drift * c.speed) + c.phase) % 1.3f - 0.15f
                val cx = travel * w
                val cy = c.y * h
                val cw = w * 0.42f * c.scale
                drawSoftCloud(cx, cy, cw, Color.White.copy(alpha = c.alpha * if (isClear) 1f else 1.5f))
            }
        }
    }
}

private fun DrawScope.drawSoftCloud(cx: Float, cy: Float, cw: Float, color: Color) {
    val path = Path()
    fun blob(dx: Float, dy: Float, rr: Float) {
        path.addOval(Rect(Offset(cx + dx, cy + dy), rr))
    }
    blob(-0.30f * cw, 0.02f * cw, 0.20f * cw)
    blob(0.30f * cw, 0.04f * cw, 0.17f * cw)
    blob(0.02f * cw, -0.12f * cw, 0.26f * cw)
    path.addRoundRect(
        androidx.compose.ui.geometry.RoundRect(
            rect = Rect(
                offset = Offset(cx - 0.5f * cw, cy + 0.0f * cw),
                size = Size(1.0f * cw, 0.24f * cw)
            ),
            cornerRadius = CornerRadius(0.12f * cw, 0.12f * cw)
        )
    )
    drawPath(path = path, color = color)
}
