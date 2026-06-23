package com.shenqi.weather.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

// 存储雨滴粒子的类
private class RainDrop(
    var x: Float,
    var y: Float,
    val speed: Float,
    val length: Float,
    val alpha: Float
)

// 存储雪花粒子的类
private class SnowFlake(
    var x: Float,
    var y: Float,
    val speed: Float,
    val radius: Float,
    val alpha: Float,
    val swingSpeed: Float,
    val swingRange: Float
)

/**
 * 陀螺仪倾斜传感器 State。
 * 返回 Offset(pitch, roll)，单位为度，默认做了范围限制（-15 到 15）。
 */
@Composable
fun rememberSensorTilt(): State<Offset> {
    val context = LocalContext.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        
        // 优先尝试获取旋转矢量传感器（Rotation Vector）以获得精准的欧拉角，如没有则降级使用加速度计
        var sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        var sensorType = Sensor.TYPE_ROTATION_VECTOR
        
        if (sensor == null) {
            sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            sensorType = Sensor.TYPE_ACCELEROMETER
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    
                    // orientation[1] = pitch (绕 X 轴), orientation[2] = roll (绕 Y 轴)
                    val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
                    val roll = Math.toDegrees(orientation[2].toDouble()).toFloat()
                    
                    val maxTilt = 15f
                    tiltState.value = Offset(
                        pitch.coerceIn(-maxTilt, maxTilt),
                        roll.coerceIn(-maxTilt, maxTilt)
                    )
                } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    val ax = event.values[0]
                    val ay = event.values[1]
                    val az = event.values[2]
                    
                    // 基于重力加速度计算 pitch & roll
                    val roll = Math.atan2(ay.toDouble(), az.toDouble()).toFloat() * (180 / Math.PI).toFloat()
                    val pitch = Math.atan2(-ax.toDouble(), Math.sqrt((ay * ay + az * az).toDouble())).toFloat() * (180 / Math.PI).toFloat()
                    
                    val maxTilt = 15f
                    tiltState.value = Offset(
                        pitch.coerceIn(-maxTilt, maxTilt),
                        roll.coerceIn(-maxTilt, maxTilt)
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (sensor != null) {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return tiltState
}

/**
 * 陀螺仪视差 3D 旋转效果 Modifier 扩展。
 * [tilt] 传感器偏转角度。
 * [depthMultiplier] 景深乘数。用于分层，前景和背景应用不同的乘数可产生极其立体的深度错觉（Parallax Effect）。
 */
fun Modifier.gyroscopeTilt(
    tilt: Offset,
    depthMultiplier: Float = 1.0f
): Modifier = this.graphicsLayer {
    val tiltX = tilt.x * depthMultiplier
    val tiltY = tilt.y * depthMultiplier
    
    // 设置三维倾斜
    rotationX = -tiltX
    rotationY = tiltY
    
    // 摄像机视距，让透视效果看起来更立体
    cameraDistance = 8f * density
    
    // 伴随平移差，增强立体深度感
    translationX = tiltY * 1.5f * depthMultiplier
    translationY = -tiltX * 1.5f * depthMultiplier
}

/**
 * 下雨粒子特效背景。
 */
@Composable
fun RainEffects(modifier: Modifier = Modifier) {
    var frameTime by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { time ->
                frameTime = time
            }
        }
    }

    // 缓存雨滴粒子
    val rainDrops = remember {
        List(60) {
            RainDrop(
                x = Math.random().toFloat(),
                y = Math.random().toFloat(),
                speed = 0.012f + Math.random().toFloat() * 0.015f,
                length = 20f + Math.random().toFloat() * 25f,
                alpha = 0.12f + Math.random().toFloat() * 0.28f
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // 读取 frameTime 强行触发每一帧重绘
        @Suppress("UNUSED_VARIABLE")
        val t = frameTime
        
        val w = size.width
        val h = size.height

        rainDrops.forEach { drop ->
            drop.y += drop.speed
            if (drop.y > 1.0f) {
                drop.y = -0.05f
                drop.x = Math.random().toFloat()
            }

            val startX = drop.x * w
            val startY = drop.y * h
            val endX = startX - 2.5f
            val endY = startY + drop.length

            drawLine(
                color = Color.White.copy(alpha = drop.alpha),
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = 2.0f
            )
        }
    }
}

/**
 * 下雪粒子特效背景。
 */
@Composable
fun SnowEffects(modifier: Modifier = Modifier) {
    var frameTime by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { time ->
                frameTime = time
            }
        }
    }

    // 缓存雪花粒子
    val snowFlakes = remember {
        List(40) {
            SnowFlake(
                x = Math.random().toFloat(),
                y = Math.random().toFloat(),
                speed = 0.0015f + Math.random().toFloat() * 0.0025f,
                radius = 4f + Math.random().toFloat() * 5f,
                alpha = 0.2f + Math.random().toFloat() * 0.45f,
                swingSpeed = 0.8f + Math.random().toFloat() * 1.5f,
                swingRange = 12f + Math.random().toFloat() * 18f
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val t = frameTime
        
        val w = size.width
        val h = size.height

        snowFlakes.forEach { flake ->
            flake.y += flake.speed
            if (flake.y > 1.0f) {
                flake.y = -0.05f
                flake.x = Math.random().toFloat()
            }

            // 雪花正弦飘落动画
            val swing = Math.sin(flake.y * Math.PI * 6.0 * flake.swingSpeed).toFloat() * (flake.swingRange / w)
            val currentX = (flake.x + swing).coerceIn(0f, 1f) * w
            val currentY = flake.y * h

            drawCircle(
                color = Color.White.copy(alpha = flake.alpha),
                radius = flake.radius,
                center = Offset(currentX, currentY)
            )
        }
    }
}

/**
 * 闪电闪烁特效背景。
 */
@Composable
fun LightningEffects(modifier: Modifier = Modifier) {
    var flashAlpha by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            // 每隔 5~10 秒进行一次闪电
            delay((5000..10000).random().toLong())
            
            // 第一次快速闪动
            flashAlpha = 0.4f
            delay(50)
            flashAlpha = 0f
            delay(80)
            
            // 第二次主闪电
            flashAlpha = 0.7f
            delay(120)
            
            // 渐隐消失
            val steps = 12
            for (i in steps downTo 0) {
                flashAlpha = (i.toFloat() / steps) * 0.7f
                delay(20)
            }
            flashAlpha = 0f
        }
    }

    if (flashAlpha > 0f) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = flashAlpha))
        )
    }
}

/**
 * 根据天气码自动返回对应的特效叠加背景。
 */
@Composable
fun WeatherEffectsContainer(weatherCode: Int, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        when (weatherCode) {
            // 雨天天气码
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> {
                RainEffects()
            }
            // 雪天天气码
            71, 73, 75, 77, 85, 86 -> {
                SnowEffects()
            }
            // 雷雨天气码
            95, 96, 99 -> {
                LightningEffects()
                RainEffects()
            }
            // 其他晴朗、多云天气无强制特效
        }
    }
}
