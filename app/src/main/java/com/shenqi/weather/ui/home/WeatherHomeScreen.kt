package com.shenqi.weather.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shenqi.weather.data.model.DailyForecastItem
import com.shenqi.weather.data.model.HourlyForecastItem
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.data.api.PrecipStopHelper
import com.shenqi.weather.theme.WeatherColorScheme
import com.shenqi.weather.theme.WeatherTheme
import com.shenqi.weather.theme.softCard
import com.shenqi.weather.ui.LocalAppSettings
import com.shenqi.weather.ui.formatTime
import com.shenqi.weather.ui.tempLabel
import com.shenqi.weather.ui.tempValue
import com.shenqi.weather.ui.windUnitLabel
import com.shenqi.weather.ui.windValue
import com.shenqi.weather.ui.components.MiniWeatherIcon
import com.shenqi.weather.ui.components.SkyBackground
import com.shenqi.weather.ui.components.WeatherEffectsContainer
import com.shenqi.weather.ui.components.WeatherIcon
import com.shenqi.weather.ui.components.WeatherLoadingIndicator
import com.shenqi.weather.ui.components.weatherIconType
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import com.shenqi.weather.ui.components.DailyTempLineChart
import com.shenqi.weather.ui.components.MinutelyPrecipChart
import com.shenqi.weather.util.ShareHelper
import com.shenqi.weather.viewmodel.WeatherUiState
import com.shenqi.weather.viewmodel.WeatherViewModel
import kotlinx.coroutines.flow.drop
import java.util.Calendar

private val DefaultGradient = Brush.verticalGradient(
    listOf(Color(0xFF2A2F4A), Color(0xFF14172B))
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WeatherHomeScreen(
    viewModel: WeatherViewModel,
    onManageCitiesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.weatherUiState.collectAsStateWithLifecycle()
    val selectedIndex by viewModel.selectedIndex.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize().background(DefaultGradient)) {
        when (val state = uiState) {
            WeatherUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WeatherLoadingIndicator()
                }
            }

            is WeatherUiState.Error -> {
                EmptyState(message = state.message, onManageCitiesClick = onManageCitiesClick)
            }

            is WeatherUiState.Success -> {
                val weatherList = state.weatherList
                val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
                val lastUpdated by viewModel.lastUpdated.collectAsStateWithLifecycle()
                val pagerState = rememberPagerState(
                    initialPage = selectedIndex.coerceIn(0, weatherList.size - 1)
                ) { weatherList.size }

                // 外部（城市管理页点击）改变选中城市时，同步滚动 Pager 到对应页
                LaunchedEffect(selectedIndex) {
                    if (selectedIndex in weatherList.indices && selectedIndex != pagerState.currentPage) {
                        pagerState.scrollToPage(selectedIndex)
                    }
                }
                // 用户横滑停稳后回写选中城市；drop(1) 忽略初始/恢复的页码，
                // 避免返回主页时用旧页码覆盖管理页刚选的城市
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.settledPage }
                        .drop(1)
                        .collect { page -> viewModel.selectCity(page) }
                }

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { viewModel.refreshWeather() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        WeatherPageContent(
                            data = weatherList[page],
                            onManageCitiesClick = onManageCitiesClick,
                            cityCount = weatherList.size,
                            currentPage = page,
                            lastUpdated = lastUpdated,
                            isCacheStale = state.isCacheStale,
                            onRefreshClick = { viewModel.refreshWeather() },
                            onRetryCity = { viewModel.retryCity(weatherList[page].city) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherPageContent(
    data: WeatherState,
    onManageCitiesClick: () -> Unit,
    cityCount: Int,
    currentPage: Int,
    lastUpdated: Long,
    isCacheStale: Boolean,
    onRefreshClick: () -> Unit,
    onRetryCity: () -> Unit
) {
    val settings = LocalAppSettings.current
    val context = LocalContext.current
    val theme = if (settings.forceDark) WeatherTheme.Night
        else WeatherTheme.getColorScheme(data.weatherCode, data.isDay)
    val skyIsDay = if (settings.forceDark) false else data.isDay

    Box(Modifier.fillMaxSize().background(theme.bgGradient)) {
        SkyBackground(weatherCode = data.weatherCode, isDay = skyIsDay)
        WeatherEffectsContainer(weatherCode = data.weatherCode)

        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TopBar(
                data = data,
                theme = theme,
                onManageCitiesClick = onManageCitiesClick,
                onShareClick = {
                    ShareHelper.shareWeather(
                        context,
                        buildShareText(
                            data,
                            settings.tempLabel(data.currentTemp),
                            settings.tempLabel(data.feelsLike)
                        )
                    )
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { HeroSection(data = data, theme = theme, lastUpdated = lastUpdated, isCacheStale = isCacheStale) }

                if (cityCount > 1) {
                    item { PageDots(cityCount = cityCount, currentPage = currentPage, theme = theme) }
                }

                if (data.isError) {
                    item { ErrorCard(data = data, theme = theme, onRefreshClick = onRetryCity) }
                } else {
                    if (data.minutelyPrecip.isNotEmpty()) {
                        item { EntranceItem(0) { MinutelyPrecipChart(data.minutelyPrecip, theme) } }
                    }
                    item { EntranceItem(1) { HourlySection(data = data, theme = theme) } }
                    if (data.dailyForecasts.size >= 2) {
                        item {
                            EntranceItem(2) {
                                DailyTempLineChart(
                                    maxTemps = data.dailyForecasts.map { it.tempMax },
                                    minTemps = data.dailyForecasts.map { it.tempMin },
                                    dayLabels = data.dailyForecasts.map { it.dayName },
                                    theme = theme,
                                    tempFormatter = { settings.tempLabel(it) }
                                )
                            }
                        }
                    }
                    if (data.sunrise.isNotBlank() && data.sunset.isNotBlank()) {
                        item { EntranceItem(3) { SunArcCard(data = data, theme = theme) } }
                    }
                    item { EntranceItem(4) { DailySection(data = data, theme = theme) } }
                    item { EntranceItem(5) { LifeIndexSection(data = data, theme = theme) } }
                    item { EntranceItem(6) { AqiCard(data = data, theme = theme) } }
                    item { EntranceItem(7) { MetricsGrid(data = data, theme = theme) } }
                }
            }
        }
    }
}

/**
 * 卡片入场动画：依次淡入并轻微上滑，营造"内容陆续呈现"的活力感。
 */
@Composable
private fun EntranceItem(index: Int, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(index * 80L)
        progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 40f
        }
    ) {
        content()
    }
}

@Composable
private fun TopBar(
    data: WeatherState,
    theme: WeatherColorScheme,
    onManageCitiesClick: () -> Unit,
    onShareClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                Icons.Default.LocationOn,
                contentDescription = null,
                tint = theme.textPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = data.city.name,
                    color = theme.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                val region = listOfNotNull(data.city.admin1, data.city.country)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (region.isNotBlank()) {
                    Text(text = region, color = theme.textSecondary, fontSize = 12.sp)
                }
            }
        }
        IconButton(
            onClick = onShareClick,
            modifier = Modifier.background(theme.cardBackground, CircleShape)
        ) {
            Icon(Icons.Default.Share, contentDescription = "分享天气", tint = theme.textPrimary)
        }
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onManageCitiesClick,
            modifier = Modifier.background(theme.cardBackground, CircleShape)
        ) {
            Icon(Icons.Default.ViewAgenda, contentDescription = "管理城市", tint = theme.textPrimary)
        }
    }
}

@Composable
private fun HeroSection(
    data: WeatherState,
    theme: WeatherColorScheme,
    lastUpdated: Long,
    isCacheStale: Boolean
) {
    val settings = LocalAppSettings.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WeatherIcon(
            type = weatherIconType(data.weatherCode, data.isDay),
            modifier = Modifier.size(150.dp)
        )
        Spacer(Modifier.height(4.dp))

        AnimatedContent(
            targetState = settings.tempValue(data.currentTemp),
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "temp"
        ) { temp ->
            Text(
                text = "$temp°",
                color = theme.textPrimary,
                fontSize = 88.sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = (-2).sp
            )
        }

        Text(
            text = getWeatherDescription(data.weatherCode),
            color = theme.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )

        if (!data.precipStopMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            PrecipStopBanner(message = data.precipStopMessage, theme = theme, weatherCode = data.weatherCode)
        }

        Spacer(Modifier.height(8.dp))

        val hi = data.dailyForecasts.firstOrNull()?.tempMax
        val lo = data.dailyForecasts.firstOrNull()?.tempMin
        val hiLo = if (hi != null && lo != null) "最高 ${settings.tempLabel(hi)}  最低 ${settings.tempLabel(lo)}" else ""
        Text(
            text = listOf("体感 ${settings.tempLabel(data.feelsLike)}", hiLo).filter { it.isNotBlank() }.joinToString("   "),
            color = theme.textSecondary,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(14.dp))
        // 俏皮天气问候语胶囊
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = getGreeting(data),
                color = theme.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (lastUpdated > 0L) {
            Spacer(Modifier.height(8.dp))
            val staleHint = if (isCacheStale) " · 数据可能过期" else ""
            Text(
                text = "最近更新 ${formatClock(lastUpdated)}$staleHint · 下拉刷新",
                color = if (isCacheStale) Color(0xFFFFB74D).copy(alpha = 0.9f) else theme.textSecondary.copy(alpha = 0.8f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun PrecipStopBanner(
    message: String,
    theme: WeatherColorScheme,
    weatherCode: Int
) {
    val isSnow = PrecipStopHelper.isSnowCode(weatherCode)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (isSnow) "❄️" else "🌧️",
            fontSize = 16.sp
        )
        Text(
            text = message,
            color = theme.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PageDots(cityCount: Int, currentPage: Int, theme: WeatherColorScheme) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(cityCount) { index ->
            val active = index == currentPage
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                    .clip(CircleShape)
                    .background(if (active) theme.textPrimary else theme.textSecondary.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
private fun SectionCard(
    theme: WeatherColorScheme,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softCard(theme.cardBackground, theme.cardBorder)
            .padding(18.dp)
    ) {
        Text(title, color = theme.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun HourlySection(data: WeatherState, theme: WeatherColorScheme) {
    val points = data.hourlyForecasts.take(8)
    if (points.isEmpty()) return
    SectionCard(theme = theme, title = "今日逐时") {
        HourlyChart(points = points, isDay = data.isDay, theme = theme)
    }
}

/**
 * 逐时温度平滑折线图：曲线 + 渐变填充 + 数据点 + 温度标签，
 * 底部对齐每个时段的天气小图标与时间。
 */
@Composable
private fun HourlyChart(points: List<HourlyForecastItem>, isDay: Boolean, theme: WeatherColorScheme) {
    val settings = LocalAppSettings.current
    val n = points.size
    val temps = points.map { it.temp }
    val minT = temps.min()
    val maxT = temps.max()
    val range = (maxT - minT).coerceAtLeast(1.0)

    val lineColor = theme.accent
    val labelColor = theme.textPrimary
    val labelPaint = remember(labelColor) {
        android.graphics.Paint().apply {
            color = labelColor.toArgb()
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        ) {
            val slotW = size.width / n
            val topPad = 28.dp.toPx()
            val botPad = 8.dp.toPx()
            val chartH = size.height - topPad - botPad
            labelPaint.textSize = 11.sp.toPx()

            val pts = points.mapIndexed { i, item ->
                val x = slotW * (i + 0.5f)
                val y = topPad + (1f - ((item.temp - minT) / range).toFloat()) * chartH
                Offset(x, y)
            }

            // 平滑曲线
            val line = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until n) {
                    val prev = pts[i - 1]
                    val cur = pts[i]
                    val midX = (prev.x + cur.x) / 2f
                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                }
            }
            // 渐变填充
            val fill = Path().apply {
                addPath(line)
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                    startY = topPad,
                    endY = size.height
                )
            )
            drawPath(line, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

            // 数据点 + 温度标签
            pts.forEachIndexed { i, p ->
                drawCircle(Color.White, radius = 3.5.dp.toPx(), center = p)
                drawCircle(lineColor, radius = 2.dp.toPx(), center = p)
                drawContext.canvas.nativeCanvas.drawText(
                    "${settings.tempValue(points[i].temp)}°",
                    p.x,
                    p.y - 10.dp.toPx(),
                    labelPaint
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            points.forEach { item ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiniWeatherIcon(weatherCode = item.weatherCode, isDay = isDay, modifier = Modifier.size(24.dp))
                    Text(item.timeString, color = theme.textSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

private data class LifeIndex(val emoji: String, val title: String, val level: String)

@Composable
private fun LifeIndexSection(data: WeatherState, theme: WeatherColorScheme) {
    val items = remember(data) { computeLifeIndices(data) }
    SectionCard(theme = theme, title = "生活指数") {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { idx ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(idx.emoji, fontSize = 24.sp)
                            Text(idx.title, color = theme.textSecondary, fontSize = 11.sp)
                            Text(idx.level, color = theme.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun computeLifeIndices(data: WeatherState): List<LifeIndex> {
    val t = data.currentTemp
    val code = data.weatherCode
    val rainy = code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) || data.precipProbability >= 50
    val snowy = code in listOf(71, 73, 75, 77, 85, 86)

    val clothing = when {
        t >= 28 -> "炎热"
        t >= 22 -> "舒适"
        t >= 15 -> "温凉"
        t >= 5 -> "较冷"
        else -> "寒冷"
    }
    val sport = when {
        rainy || snowy -> "不宜"
        t in 10.0..30.0 -> "适宜"
        else -> "较适宜"
    }
    val carwash = if (rainy || snowy) "不宜" else "适宜"
    val cold = when {
        t < 5 -> "易发"
        t < 15 -> "较易发"
        else -> "少发"
    }
    val umbrella = if (rainy) "需带伞" else "无需"

    return listOf(
        LifeIndex("\uD83D\uDC55", "穿衣", clothing),
        LifeIndex("\uD83E\uDDF4", "紫外线", data.uvDescription ?: uvLevel(data.uvIndex)),
        LifeIndex("\uD83C\uDFC3", "运动", sport),
        LifeIndex("\uD83D\uDE97", "洗车", carwash),
        LifeIndex("\uD83E\uDD27", "感冒", cold),
        LifeIndex("\u2602\uFE0F", "雨伞", umbrella)
    )
}

@Composable
private fun DailySection(data: WeatherState, theme: WeatherColorScheme) {
    val days = data.dailyForecasts
    if (days.isEmpty()) return
    val globalMin = days.minOf { it.tempMin }.toFloat()
    val globalMax = days.maxOf { it.tempMax }.toFloat()

    SectionCard(theme = theme, title = "未来预报") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            days.forEach { day ->
                DailyRow(
                    item = day,
                    globalMin = globalMin,
                    globalMax = globalMax,
                    theme = theme
                )
            }
        }
    }
}

@Composable
private fun DailyRow(
    item: DailyForecastItem,
    globalMin: Float,
    globalMax: Float,
    theme: WeatherColorScheme
) {
    val settings = LocalAppSettings.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.dayName,
            color = theme.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(52.dp)
        )
        MiniWeatherIcon(
            weatherCode = item.weatherCode,
            isDay = true,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = settings.tempLabel(item.tempMin),
            color = theme.textSecondary,
            fontSize = 13.sp,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.End
        )
        TempRangeBar(
            min = item.tempMin.toFloat(),
            max = item.tempMax.toFloat(),
            globalMin = globalMin,
            globalMax = globalMax,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .height(6.dp)
        )
        Text(
            text = settings.tempLabel(item.tempMax),
            color = theme.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(36.dp)
        )
    }
}

@Composable
private fun TempRangeBar(
    min: Float,
    max: Float,
    globalMin: Float,
    globalMax: Float,
    modifier: Modifier = Modifier
) {
    val range = (globalMax - globalMin).coerceAtLeast(1f)
    val startFrac = ((min - globalMin) / range).coerceIn(0f, 1f)
    val endFrac = ((max - globalMin) / range).coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        drawRoundRect(
            color = Color.White.copy(alpha = 0.18f),
            cornerRadius = CornerRadius(h / 2f, h / 2f),
            size = Size(w, h)
        )
        val sx = startFrac * w
        val ex = (endFrac * w).coerceAtLeast(sx + h)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF4FC3F7), Color(0xFFFFD54F), Color(0xFFFF8A65)),
                startX = 0f,
                endX = w
            ),
            topLeft = Offset(sx, 0f),
            size = Size(ex - sx, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f)
        )
    }
}

@Composable
private fun AqiCard(data: WeatherState, theme: WeatherColorScheme) {
    val aqi = data.aqi
    val color = getAqiColor(aqi)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softCard(theme.cardBackground, theme.cardBorder)
            .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("空气质量", color = theme.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(8.dp))
                Text(
                    "$aqi · ${getAqiCategory(aqi)}",
                    color = theme.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(getAqiAdvice(aqi), color = theme.textSecondary, fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("PM2.5", color = theme.textSecondary, fontSize = 12.sp)
            Text(
                "${data.pm25.toInt()}",
                color = theme.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text("μg/m³", color = theme.textSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MetricsGrid(data: WeatherState, theme: WeatherColorScheme) {
    val settings = LocalAppSettings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCell(
                icon = Icons.Default.Air,
                tint = Color(0xFF80DEEA),
                label = "风速",
                value = "${settings.windValue(data.windSpeed)}",
                unit = settings.windUnitLabel(),
                theme = theme,
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                icon = Icons.Default.WaterDrop,
                tint = Color(0xFF4FC3F7),
                label = "湿度",
                value = "${data.humidity.toInt()}",
                unit = "%",
                theme = theme,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCell(
                icon = Icons.Default.WbSunny,
                tint = Color(0xFFFFB74D),
                label = "紫外线",
                value = "${data.uvIndex.toInt()}",
                unit = uvLevel(data.uvIndex),
                theme = theme,
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                icon = Icons.Default.Umbrella,
                tint = Color(0xFF9FA8DA),
                label = "降水概率",
                value = "${data.precipProbability}",
                unit = "%",
                theme = theme,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricCell(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    unit: String,
    theme: WeatherColorScheme,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .softCard(theme.cardBackground, theme.cardBorder, radius = 22.dp)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(label, color = theme.textSecondary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, color = theme.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(3.dp))
            Text(unit, color = theme.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

/**
 * 日出日落弧线卡片：弧线上的小太阳按当前时间在日出与日落之间移动。
 */
@Composable
private fun SunArcCard(data: WeatherState, theme: WeatherColorScheme) {
    val settings = LocalAppSettings.current
    val progress = sunProgress(data.sunrise, data.sunset)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softCard(theme.cardBackground, theme.cardBorder)
            .padding(18.dp)
    ) {
        Text("日出日落", color = theme.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        ) {
            val w = size.width
            val h = size.height
            val baseY = h * 0.86f
            val arcTop = h * 0.18f
            // 虚线地平线
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = Offset(0f, baseY),
                end = Offset(w, baseY),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )
            // 抛物线弧
            fun arcY(t: Float): Float {
                val parab = 4f * t * (1f - t) // 0..1，中间最高
                return baseY - parab * (baseY - arcTop)
            }
            val steps = 60
            var prev = Offset(0f, arcY(0f))
            for (i in 1..steps) {
                val t = i / steps.toFloat()
                val cur = Offset(t * w, arcY(t))
                drawLine(
                    color = theme.accent.copy(alpha = 0.7f),
                    start = prev,
                    end = cur,
                    strokeWidth = 3f
                )
                prev = cur
            }
            // 已经过的弧（高亮）
            val clamped = progress.coerceIn(0f, 1f)
            val sunX = clamped * w
            val sunY = arcY(clamped)
            // 太阳光晕 + 本体
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.accent.copy(alpha = 0.5f), Color.Transparent),
                    center = Offset(sunX, sunY),
                    radius = 26f
                ),
                radius = 26f,
                center = Offset(sunX, sunY)
            )
            drawCircle(color = theme.accent, radius = 8f, center = Offset(sunX, sunY))
            drawCircle(color = Color.White.copy(alpha = 0.6f), radius = 8f, center = Offset(sunX, sunY), style = Stroke(width = 2f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("日出", color = theme.textSecondary, fontSize = 11.sp)
                Text(settings.formatTime(data.sunrise), color = theme.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("日落", color = theme.textSecondary, fontSize = 11.sp)
                Text(settings.formatTime(data.sunset), color = theme.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ErrorCard(data: WeatherState, theme: WeatherColorScheme, onRefreshClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softCard(theme.cardBackground, theme.cardBorder)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("气象数据获取失败", color = theme.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            data.errorMsg ?: "网络请求超时，请检查网络连接后重试。",
            color = theme.textSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        PillButton(text = "重新加载", theme = theme, onClick = onRefreshClick)
    }
}

@Composable
private fun EmptyState(message: String, onManageCitiesClick: () -> Unit) {
    val theme = WeatherTheme.Night
    Box(Modifier.fillMaxSize().background(theme.bgGradient).statusBarsPadding()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WeatherIcon(
                type = com.shenqi.weather.ui.components.WeatherIconType.PARTLY_NIGHT,
                modifier = Modifier.size(120.dp)
            )
            Spacer(Modifier.height(20.dp))
            Text(message, color = theme.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "添加一座城市，开始查看实时天气吧",
                color = theme.textSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            PillButton(text = "添加城市", theme = theme, icon = Icons.Default.Add, onClick = onManageCitiesClick)
        }
    }
}

@Composable
private fun PillButton(
    text: String,
    theme: WeatherColorScheme,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(theme.accent)
            .clickable { onClick() }
            .padding(horizontal = 28.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color(0xFF1A1A2E), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = Color(0xFF1A1A2E), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** 解析 "HH:mm" 为当天分钟数 */
private fun parseMinutes(hhmm: String): Int? {
    val parts = hhmm.split(":")
    if (parts.size < 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    return h * 60 + m
}

/** 当前时间在日出与日落之间的进度 0..1 */
private fun sunProgress(sunrise: String, sunset: String): Float {
    val rise = parseMinutes(sunrise) ?: return 0.5f
    val set = parseMinutes(sunset) ?: return 0.5f
    if (set <= rise) return 0.5f
    val cal = Calendar.getInstance()
    val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return ((now - rise).toFloat() / (set - rise).toFloat()).coerceIn(0f, 1f)
}
