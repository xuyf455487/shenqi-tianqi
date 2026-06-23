package com.shenqi.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shenqi.weather.theme.WeatherColorScheme
import com.shenqi.weather.theme.softCard

/** 分钟级降水强度曲线（彩云 2 小时） */
@Composable
fun MinutelyPrecipChart(
    precip: List<Double>,
    theme: WeatherColorScheme,
    modifier: Modifier = Modifier
) {
    if (precip.isEmpty()) return
    val samples = precip.take(120)
    SectionCard(theme = theme, title = "未来 2 小时降水", modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                val maxVal = (samples.maxOrNull() ?: 1.0).coerceAtLeast(0.1)
                val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
                val path = Path()
                samples.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = size.height - (v / maxVal).toFloat().coerceIn(0f, 1f) * size.height
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = Color(0xFF4FC3F7),
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
                samples.forEachIndexed { i, v ->
                    if (v > 0.05) {
                        val x = i * stepX
                        val y = size.height - (v / maxVal).toFloat() * size.height
                        drawCircle(Color(0xFF81D4FA), radius = 3f, center = Offset(x, y))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("现在", color = theme.textSecondary, fontSize = 11.sp)
                Text("1 小时", color = theme.textSecondary, fontSize = 11.sp)
                Text("2 小时", color = theme.textSecondary, fontSize = 11.sp)
            }
        }
    }
}

/** 7 日最高/最低温度折线图 */
@Composable
fun DailyTempLineChart(
    maxTemps: List<Double>,
    minTemps: List<Double>,
    dayLabels: List<String>,
    theme: WeatherColorScheme,
    tempFormatter: (Double) -> String,
    modifier: Modifier = Modifier
) {
    if (maxTemps.isEmpty() || minTemps.isEmpty()) return
    SectionCard(theme = theme, title = "7 日温度趋势", modifier = modifier) {
        val globalMin = minTemps.minOrNull() ?: 0.0
        val globalMax = maxTemps.maxOrNull() ?: 30.0
        val range = (globalMax - globalMin).coerceAtLeast(1.0)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(top = 8.dp)
        ) {
            val stepX = size.width / (maxTemps.size - 1).coerceAtLeast(1)
            fun yFor(temp: Double) =
                size.height - ((temp - globalMin) / range).toFloat().coerceIn(0f, 1f) * size.height

            val maxPath = Path()
            val minPath = Path()
            maxTemps.forEachIndexed { i, t ->
                val x = i * stepX
                val y = yFor(t)
                if (i == 0) maxPath.moveTo(x, y) else maxPath.lineTo(x, y)
            }
            minTemps.forEachIndexed { i, t ->
                val x = i * stepX
                val y = yFor(t)
                if (i == 0) minPath.moveTo(x, y) else minPath.lineTo(x, y)
            }
            drawPath(maxPath, Color(0xFFFF8A65), style = Stroke(3f, cap = StrokeCap.Round))
            drawPath(minPath, Color(0xFF4FC3F7), style = Stroke(3f, cap = StrokeCap.Round))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dayLabels.take(maxTemps.size).forEach { label ->
                Text(label, color = theme.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(color = Color(0xFFFF8A65), label = "最高 ${tempFormatter(maxTemps.maxOrNull() ?: 0.0)}", theme = theme)
            LegendDot(color = Color(0xFF4FC3F7), label = "最低 ${tempFormatter(minTemps.minOrNull() ?: 0.0)}", theme = theme)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, theme: WeatherColorScheme) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Canvas(Modifier.size(8.dp)) { drawCircle(color) }
        Spacer(Modifier.width(4.dp))
        Text(label, color = theme.textSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun SectionCard(
    theme: WeatherColorScheme,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .softCard(theme.cardBackground, theme.cardBorder)
            .padding(18.dp)
    ) {
        Text(title, color = theme.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        content()
    }
}
