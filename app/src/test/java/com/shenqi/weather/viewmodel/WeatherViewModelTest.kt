package com.shenqi.weather.viewmodel

import androidx.compose.ui.graphics.Color
import com.shenqi.weather.ui.home.getAqiAdvice
import com.shenqi.weather.ui.home.getAqiCategory
import com.shenqi.weather.ui.home.getAqiColor
import com.shenqi.weather.ui.home.getWeatherDescription
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherViewModelTest {

    @Test
    fun testGetWeatherDescription() {
        assertEquals("晴天", getWeatherDescription(0))
        assertEquals("晴间多云", getWeatherDescription(1))
        assertEquals("多云", getWeatherDescription(2))
        assertEquals("阴天", getWeatherDescription(3))
        assertEquals("雾天", getWeatherDescription(45))
        assertEquals("雾天", getWeatherDescription(48))
        assertEquals("小雨", getWeatherDescription(61))
        assertEquals("中雨", getWeatherDescription(63))
        assertEquals("大雨", getWeatherDescription(65))
        assertEquals("小雪", getWeatherDescription(71))
        assertEquals("中雪", getWeatherDescription(73))
        assertEquals("大雪", getWeatherDescription(75))
        assertEquals("雷阵雨", getWeatherDescription(95))
        assertEquals("雷阵雨伴有冰雹", getWeatherDescription(96))
        assertEquals("雷阵雨伴有大冰雹", getWeatherDescription(99))
        
        // 兜底测试
        assertEquals("多云", getWeatherDescription(999))
    }

    @Test
    fun testGetAqiCategory() {
        assertEquals("优秀", getAqiCategory(10))
        assertEquals("优秀", getAqiCategory(50))
        assertEquals("良好", getAqiCategory(51))
        assertEquals("良好", getAqiCategory(100))
        assertEquals("轻度污染", getAqiCategory(101))
        assertEquals("轻度污染", getAqiCategory(150))
        assertEquals("中度污染", getAqiCategory(151))
        assertEquals("中度污染", getAqiCategory(200))
        assertEquals("重度污染", getAqiCategory(250))
    }

    @Test
    fun testGetAqiColor() {
        assertEquals(Color(0xFF22C55E), getAqiColor(30))  // 绿色 (优)
        assertEquals(Color(0xFFEAB308), getAqiColor(80))  // 黄色 (良)
        assertEquals(Color(0xFFF97316), getAqiColor(120)) // 橙色 (轻度)
        assertEquals(Color(0xFFEF4444), getAqiColor(220)) // 红色 (重度)
    }

    @Test
    fun testGetAqiAdvice() {
        assertEquals("空气质量极佳，非常适合开展户外活动。", getAqiAdvice(25))
        assertEquals("空气质量可以接受，敏感人群适当注意防御。", getAqiAdvice(75))
        assertEquals("敏感人群可能有健康反应，减少长时间户外逗留。", getAqiAdvice(125))
        assertEquals("空气质量较差，建议佩戴口罩，关闭门窗。", getAqiAdvice(225))
    }
}
