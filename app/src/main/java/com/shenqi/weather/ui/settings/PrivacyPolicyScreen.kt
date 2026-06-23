package com.shenqi.weather.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shenqi.weather.theme.WeatherTheme

@Composable
fun PrivacyPolicyScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = WeatherTheme.Night

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.bgGradient)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.background(theme.cardBackground, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = theme.textPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Text("隐私政策", color = theme.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PolicySection(
                    theme = theme,
                    title = "概述",
                    body = "神奇天气（以下简称「本应用」）尊重并保护用户隐私。本政策说明我们如何收集、使用与存储信息。"
                )
                PolicySection(
                    theme = theme,
                    title = "我们收集的信息",
                    body = """
                        · 定位信息（可选）：仅在您主动点击「定位当前城市」时使用，用于获取当地天气。我们不会后台持续追踪位置。
                        · 本地存储：收藏城市列表、单位偏好、彩云 Token（由您自行填写）均保存在设备本地 DataStore，不上传至我们的服务器。
                        · 网络请求：为展示天气，应用会向 Open-Meteo、彩云天气、Nominatim 等第三方服务发送城市坐标或搜索关键词。
                    """.trimIndent()
                )
                PolicySection(
                    theme = theme,
                    title = "第三方服务",
                    body = """
                        · Open-Meteo：https://open-meteo.com/
                        · 彩云天气：https://www.caiyunapp.com/（需您自行配置 Token）
                        · Nominatim / OpenStreetMap：用于中文城市搜索

                        这些服务有各自的隐私政策，请查阅其官方说明。
                    """.trimIndent()
                )
                PolicySection(
                    theme = theme,
                    title = "通知",
                    body = "若您开启「降雨提醒」，应用会在后台刷新后于检测到降水时发送本地通知。您可随时在系统设置或应用设置中关闭。"
                )
                PolicySection(
                    theme = theme,
                    title = "数据安全",
                    body = "请勿将彩云 API Token 提交到公开代码仓库。Token 应仅保存在本设备，或通过 App 内设置填写。"
                )
                PolicySection(
                    theme = theme,
                    title = "联系我们",
                    body = "如有隐私相关问题，请通过 GitHub Issues 反馈：github.com/xuyf455487/shenqi-tianqi"
                )
                Text(
                    "最后更新：2026 年 6 月",
                    color = theme.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PolicySection(
    theme: com.shenqi.weather.theme.WeatherColorScheme,
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = theme.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = theme.textSecondary, fontSize = 14.sp, lineHeight = 22.sp)
    }
}
