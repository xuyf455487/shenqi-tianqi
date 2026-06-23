package com.shenqi.weather.ui.main

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.shenqi.weather.MainActivity
import org.junit.Rule
import org.junit.Test

class MainScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunches() {
        composeRule.waitForIdle()
    }
}
