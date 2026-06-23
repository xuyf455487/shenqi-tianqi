package com.shenqi.weather.data.api

import com.shenqi.weather.data.model.HourlyForecastItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrecipStopHelperTest {

    @Test
    fun stopMinutesFromMinutely_findsFirstDryMinute() {
        val precip = List(120) { i -> if (i < 23) 0.5 else 0.0 }
        assertEquals(23, PrecipStopHelper.stopMinutesFromMinutely(precip, currentlyPrecipitating = true))
    }

    @Test
    fun stopMinutesFromMinutely_returnsNullWhenNoStopWithinWindow() {
        val precip = List(120) { 0.8 }
        assertNull(PrecipStopHelper.stopMinutesFromMinutely(precip, currentlyPrecipitating = true))
    }

    @Test
    fun stopMinutesFromHourly_usesNextClearHour() {
        val hourly = listOf(
            HourlyForecastItem("14:00", 8.0, 61),
            HourlyForecastItem("15:00", 8.0, 61),
            HourlyForecastItem("16:00", 9.0, 3),
        )
        assertEquals(120, PrecipStopHelper.stopMinutesFromHourly(61, hourly))
    }

    @Test
    fun buildStopMessage_formatsMinutesAndHours() {
        assertEquals("约23分钟后雨渐停", PrecipStopHelper.buildStopMessage(23, 61))
        assertEquals("约2小时后雪渐停", PrecipStopHelper.buildStopMessage(120, 71))
        assertEquals("2小时内雨暂不会停", PrecipStopHelper.buildStopMessage(null, 63))
    }

    @Test
    fun buildStopMessage_returnsNullWhenNotPrecipitating() {
        assertNull(PrecipStopHelper.buildStopMessage(30, 0))
    }

    @Test
    fun buildStopMessage_prefersCaiyunDescription() {
        val msg = PrecipStopHelper.buildStopMessage(
            stopMinutes = 10,
            weatherCode = 61,
            caiyunDescription = "45分钟后雨渐停，可以放心出门了"
        )
        assertEquals("45分钟后雨渐停，可以放心出门了", msg)
    }
}
