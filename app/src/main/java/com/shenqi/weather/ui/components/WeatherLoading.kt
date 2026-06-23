package com.shenqi.weather.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.shenqi.weather.R

/** 天气加载动画：优先 Lottie，资源缺失时回退为 Compose 进度圈 */
@Composable
fun WeatherLoadingIndicator(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.weather_loading))
    if (composition != null) {
        val progress by animateLottieCompositionAsState(
            composition = composition,
            iterations = LottieConstants.IterateForever
        )
        LottieAnimation(
            composition = composition,
            progress = { progress },
            modifier = modifier.size(120.dp)
        )
    } else {
        Box(modifier.size(120.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = tint, strokeWidth = 3.dp)
        }
    }
}
