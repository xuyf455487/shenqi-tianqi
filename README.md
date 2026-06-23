# 神奇天气

一款 Android 原生天气应用，使用 **Kotlin + Jetpack Compose** 构建，支持多城市、动态天气背景、短临降水预测与桌面小组件。

## 功能亮点

- **多城市横滑**：收藏多座城市，左右滑动切换
- **双数据源**：Open-Meteo（默认）/ 彩云天气（配置 Token 后自动切换）
- **短临预报**：彩云分钟级降水曲线 +「雨渐停」智能文案
- **动态视觉**：天空渐变背景、雨雪粒子特效（支持陀螺仪倾斜）
- **生活指数**：穿衣、紫外线、运动、洗车、感冒、雨伞
- **离线缓存**：冷启动秒开，15 分钟 TTL 过期提示
- **桌面小组件**：Glance 实现，支持选择显示城市
- **后台刷新**：WorkManager 每 45 分钟自动更新
- **降雨通知**：检测到降水时推送提醒
- **分享天气**：一键生成文字摘要分享

## 快速开始

### 环境要求

- Android Studio Ladybug 或更高版本
- JDK 17
- Android SDK 36

### 运行

```bash
./gradlew assembleDebug
./gradlew installDebug
```

### 彩云 Token（可选，国内推荐）

1. 前往 [彩云开放平台](https://dashboard.caiyunapp.com/) 注册并创建应用
2. 在 App 内打开 **设置 → 彩云 Token**，粘贴你的 Token 并保存

> **安全提示**
> - Token **不要**写入代码、不要提交到 Git
> - `local.properties` 已在 `.gitignore` 中；其中的 `caiyun.token` 仅作本地备忘，**不会**被打包进 APK
> - 若 Token 曾泄露，请立即在彩云控制台**作废并重新生成**

## 技术栈

| 类别 | 选型 |
|------|------|
| UI | Jetpack Compose + Material 3 |
| 架构 | MVVM + Repository |
| DI | Koin |
| 网络 | Ktor Client |
| 本地存储 | DataStore Preferences |
| 导航 | Navigation 3 |
| 小组件 | Glance AppWidget |
| 后台任务 | WorkManager |

## 数据来源

- 天气数据：[Open-Meteo](https://open-meteo.com/) / [彩云天气](https://www.caiyunapp.com/)
- 城市搜索：Open-Meteo Geocoding + [Nominatim (OSM)](https://nominatim.org/)

## 隐私说明

应用需要以下权限：

- **网络**：获取天气数据
- **定位**（可选）：添加当前位置城市
- **通知**（可选）：降雨提醒

所有城市收藏与设置均存储在本地设备，不上传至第三方服务器。

## 版本

当前版本：**1.2.0**

### v1.2 更新

- 城市列表**拖拽排序**（按住右侧 ≡ 拖动）
- **Lottie** 加载动画
- **中号小组件**（4×2，含 6 小时预报）
- **隐私政策**页面（设置 → 隐私政策）

## License

MIT
