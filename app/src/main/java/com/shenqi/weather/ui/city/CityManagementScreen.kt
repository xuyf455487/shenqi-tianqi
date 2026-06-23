package com.shenqi.weather.ui.city

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shenqi.weather.data.location.LocationHelper
import com.shenqi.weather.data.model.CityResult
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.theme.WeatherColorScheme
import com.shenqi.weather.theme.WeatherTheme
import com.shenqi.weather.theme.softCard
import com.shenqi.weather.ui.LocalAppSettings
import com.shenqi.weather.ui.tempLabel
import com.shenqi.weather.ui.components.MiniWeatherIcon
import com.shenqi.weather.ui.home.getWeatherDescription
import com.shenqi.weather.viewmodel.SearchUiState
import com.shenqi.weather.viewmodel.WeatherUiState
import com.shenqi.weather.viewmodel.WeatherViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityManagementScreen(
    viewModel: WeatherViewModel,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.weatherUiState.collectAsStateWithLifecycle()
    val searchUiState by viewModel.searchUiState.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }

    val theme = WeatherTheme.Night
    val accent = Color(0xFF4FC3F7)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var locating by remember { mutableStateOf(false) }
    var locateError by remember { mutableStateOf<String?>(null) }

    fun doLocate() {
        scope.launch {
            locating = true
            locateError = null
            val city = LocationHelper.getCurrentCity(context)
            locating = false
            if (city != null) {
                viewModel.addOrUpdateLocatedCity(city)
                onBackClick()
            } else {
                locateError = "定位失败，请确认已开启定位服务"
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) doLocate() else locateError = "未授予定位权限"
    }

    fun onLocateClick() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) doLocate()
        else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.bgGradient)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部操作栏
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
                Text("管理城市", color = theme.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.background(theme.cardBackground, CircleShape)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "设置", tint = theme.textPrimary)
                }
            }

            Spacer(Modifier.height(8.dp))

            // 搜索框
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.searchCities(it)
                },
                placeholder = { Text("搜索城市，例如：北京 / 东京", color = theme.textSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = theme.textSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.searchCities("")
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "清除", tint = theme.textSecondary)
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = theme.cardBorder,
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                    cursorColor = accent,
                    focusedContainerColor = theme.cardBackground,
                    unfocusedContainerColor = theme.cardBackground
                ),
                singleLine = true
            )

            Spacer(Modifier.height(20.dp))

            if (searchQuery.isNotEmpty()) {
                SectionLabel("搜索结果", theme)
                Spacer(Modifier.height(12.dp))
                when (val s = searchUiState) {
                    SearchUiState.Idle -> {}
                    SearchUiState.Searching -> CenterBox { CircularProgressIndicator(color = accent) }
                    is SearchUiState.Results -> {
                        if (s.cities.isEmpty()) {
                            CenterBox { Text("没有找到该城市", color = theme.textSecondary, fontSize = 14.sp) }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(s.cities) { city ->
                                    SearchResultCard(city = city, theme = theme, accent = accent) {
                                        viewModel.addCity(city)
                                        searchQuery = ""
                                        onBackClick()
                                    }
                                }
                            }
                        }
                    }
                    is SearchUiState.Error -> CenterBox {
                        Text(s.message, color = Color(0xFFFF8A80), fontSize = 14.sp)
                    }
                }
            } else {
                LocateButton(
                    locating = locating,
                    accent = accent,
                    theme = theme,
                    onClick = { onLocateClick() }
                )
                locateError?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))

                SectionLabel("已添加城市", theme)
                Spacer(Modifier.height(12.dp))
                when (val w = uiState) {
                    WeatherUiState.Loading -> CenterBox { CircularProgressIndicator(color = Color.White) }
                    is WeatherUiState.Error -> CenterBox {
                        Text("还没有添加城市，搜索一座城市开始吧", color = theme.textSecondary, fontSize = 14.sp)
                    }
                    is WeatherUiState.Success -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(w.weatherList) { weather ->
                                SavedCityCard(
                                    weather = weather,
                                    theme = theme,
                                    onClick = {
                                        viewModel.selectCity(w.weatherList.indexOf(weather))
                                        onBackClick()
                                    },
                                    onDeleteClick = { viewModel.deleteCity(weather.city) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocateButton(
    locating: Boolean,
    accent: Color,
    theme: WeatherColorScheme,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = 0.16f))
            .clickable(enabled = !locating) { onClick() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (locating) {
            CircularProgressIndicator(
                color = accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(Icons.Default.MyLocation, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            if (locating) "正在定位…" else "定位当前城市",
            color = theme.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SectionLabel(text: String, theme: WeatherColorScheme) {
    Text(text, color = theme.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun CenterBox(content: @Composable BoxScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun SearchResultCard(
    city: CityResult,
    theme: WeatherColorScheme,
    accent: Color,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softCard(theme.cardBackground, theme.cardBorder, radius = 20.dp)
            .clickable { onAddClick() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(city.name, color = theme.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            val region = listOfNotNull(city.admin1, city.country).filter { it.isNotBlank() }.joinToString(" · ")
            if (region.isNotBlank()) {
                Text(region, color = theme.textSecondary, fontSize = 12.sp)
            }
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "添加", tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SavedCityCard(
    weather: WeatherState,
    theme: WeatherColorScheme,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val cityTheme = WeatherTheme.getColorScheme(weather.weatherCode, weather.isDay)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cityTheme.bgGradient)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            MiniWeatherIcon(
                weatherCode = weather.weatherCode,
                isDay = weather.isDay,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(weather.city.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    getWeatherDescription(weather.weatherCode),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                LocalAppSettings.current.tempLabel(weather.currentTemp),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Thin,
                modifier = Modifier.padding(end = 8.dp)
            )
            IconButton(onClick = onDeleteClick, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "删除城市",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}
