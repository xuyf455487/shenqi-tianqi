package com.shenqi.weather.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shenqi.weather.data.local.TempUnit
import com.shenqi.weather.data.local.WidgetCityMode
import com.shenqi.weather.data.local.WindUnit
import com.shenqi.weather.theme.WeatherColorScheme
import com.shenqi.weather.theme.WeatherTheme
import com.shenqi.weather.theme.softCard
import com.shenqi.weather.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onDataSourceChanged: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val theme = WeatherTheme.Night
    val accent = Color(0xFF4FC3F7)
    var tokenInput by remember(settings.caiyunToken) { mutableStateOf(settings.caiyunToken) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.bgGradient)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.background(theme.cardBackground, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = theme.textPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Text("设置", color = theme.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))

            SettingsGroup(title = "单位") {
                SegmentRow(
                    label = "温度",
                    options = listOf("°C", "°F"),
                    selectedIndex = if (settings.tempUnit == TempUnit.FAHRENHEIT) 1 else 0,
                    accent = accent,
                    onSelect = { viewModel.setTempUnit(if (it == 1) TempUnit.FAHRENHEIT else TempUnit.CELSIUS) }
                )
                Divider()
                SegmentRow(
                    label = "风速",
                    options = listOf("km/h", "m/s"),
                    selectedIndex = if (settings.windUnit == WindUnit.MS) 1 else 0,
                    accent = accent,
                    onSelect = { viewModel.setWindUnit(if (it == 1) WindUnit.MS else WindUnit.KMH) }
                )
                Divider()
                SegmentRow(
                    label = "时间制式",
                    options = listOf("24 小时", "12 小时"),
                    selectedIndex = if (settings.hour24) 0 else 1,
                    accent = accent,
                    onSelect = { viewModel.setHour24(it == 0) }
                )
            }

            Spacer(Modifier.height(16.dp))

            SettingsGroup(title = "数据源") {
                Text(
                    if (settings.useCaiyun) "当前使用：彩云天气（国内加速）" else "当前使用：Open-Meteo（海外）",
                    color = if (settings.useCaiyun) accent else theme.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Text(
                    "彩云 Token",
                    color = theme.textPrimary,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("粘贴彩云开放平台 Token", color = theme.textSecondary, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        cursorColor = accent
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionChip(
                        label = "保存 Token",
                        accent = accent,
                        theme = theme,
                        onClick = {
                            viewModel.setCaiyunToken(tokenInput)
                            onDataSourceChanged()
                        }
                    )
                    if (settings.caiyunToken.isNotBlank()) {
                        ActionChip(
                            label = "清除",
                            accent = Color(0xFFFF8A80),
                            theme = theme,
                            onClick = {
                                tokenInput = ""
                                viewModel.setCaiyunToken("")
                                onDataSourceChanged()
                            }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "填写 Token 后自动切换彩云；清空则回退 Open-Meteo。城市搜索仍用 Open-Meteo。",
                    color = theme.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            SettingsGroup(title = "小组件") {
                SegmentRow(
                    label = "显示城市",
                    options = listOf("当前选中", "第一座", "定位"),
                    selectedIndex = when (settings.widgetCityMode) {
                        WidgetCityMode.SELECTED -> 0
                        WidgetCityMode.FIRST -> 1
                        WidgetCityMode.LOCATION -> 2
                    },
                    accent = accent,
                    onSelect = {
                        val mode = when (it) {
                            1 -> WidgetCityMode.FIRST
                            2 -> WidgetCityMode.LOCATION
                            else -> WidgetCityMode.SELECTED
                        }
                        viewModel.setWidgetCityMode(mode)
                    }
                )
            }

            Spacer(Modifier.height(16.dp))

            SettingsGroup(title = "通知") {
                SwitchRow(
                    label = "降雨提醒",
                    sub = "检测到降水时发送通知（需授予通知权限）",
                    checked = settings.rainAlertsEnabled,
                    accent = accent,
                    onCheckedChange = { viewModel.setRainAlertsEnabled(it) }
                )
            }

            Spacer(Modifier.height(16.dp))

            SettingsGroup(title = "外观") {
                SwitchRow(
                    label = "始终深色主题",
                    sub = "忽略天气配色，统一使用夜间深色背景",
                    checked = settings.forceDark,
                    accent = accent,
                    onCheckedChange = { viewModel.setForceDark(it) }
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "隐私政策",
                color = accent,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable { onPrivacyClick() }
                    .padding(8.dp)
            )
            Text(
                if (settings.useCaiyun) "神奇天气 v1.2 · 数据来自彩云天气" else "神奇天气 v1.2 · 数据来自 Open-Meteo",
                color = theme.textSecondary,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    val theme = WeatherTheme.Night
    Text(title, color = theme.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softCard(theme.cardBackground, theme.cardBorder, radius = 22.dp)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        content = content
    )
}

@Composable
private fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.08f))
    )
}

@Composable
private fun SegmentRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    accent: Color,
    onSelect: (Int) -> Unit
) {
    val theme = WeatherTheme.Night
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = theme.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .padding(3.dp)
        ) {
            options.forEachIndexed { index, opt ->
                val active = index == selectedIndex
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) accent else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        opt,
                        color = if (active) Color(0xFF0F172A) else theme.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    accent: Color,
    theme: WeatherColorScheme,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.2f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    sub: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = WeatherTheme.Night
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = theme.textPrimary, fontSize = 15.sp)
            Spacer(Modifier.height(2.dp))
            Text(sub, color = theme.textSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}
