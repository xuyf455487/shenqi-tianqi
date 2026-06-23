package com.shenqi.weather.data.api

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class CaiyunService {
    private val client = HttpClient(OkHttp) {
        engine {
            config {
                connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                writeTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            }
        }
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
            })
        }
    }

    /**
     * 彩云天气综合接口：实况 + 逐时 + 逐日。
     * 注意经纬度顺序为 经度,纬度。
     */
    suspend fun getWeather(token: String, lon: Double, lat: Double): CaiyunResponse {
        val response: CaiyunResponse = client.get(
            "https://api.caiyunapp.com/v2.6/$token/$lon,$lat/weather"
        ) {
            parameter("dailysteps", 7)
            parameter("hourlysteps", 24)
            parameter("minutelysteps", 120)
            parameter("lang", "zh_CN")
            parameter("unit", "metric")
        }.body()
        if (response.status != "ok" || response.result == null) {
            val detail = response.error?.takeIf { it.isNotBlank() } ?: response.status
            throw IllegalStateException("彩云天气返回异常: $detail")
        }
        return response
    }

    fun close() {
        client.close()
    }
}
