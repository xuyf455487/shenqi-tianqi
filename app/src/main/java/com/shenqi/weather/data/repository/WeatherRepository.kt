package com.shenqi.weather.data.repository

import com.shenqi.weather.data.api.CaiyunService
import com.shenqi.weather.data.api.CaiyunSkyconMapper
import com.shenqi.weather.data.api.CitySearchNormalizer
import com.shenqi.weather.data.api.NominatimService
import com.shenqi.weather.data.api.OpenMeteoService
import com.shenqi.weather.data.api.PrecipStopHelper
import com.shenqi.weather.data.local.SavedCityStore
import com.shenqi.weather.data.local.SearchHistoryStore
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WeatherCacheStore
import com.shenqi.weather.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class WeatherRepository(
    private val openMeteoService: OpenMeteoService,
    private val nominatimService: NominatimService,
    private val caiyunService: CaiyunService,
    private val settingsStore: SettingsStore,
    private val cityStore: SavedCityStore,
    private val cacheStore: WeatherCacheStore? = null,
    private val searchHistoryStore: SearchHistoryStore? = null
) {
    val savedCities: Flow<List<CityResult>> = cityStore.savedCities

    suspend fun loadCache(): Pair<List<WeatherState>, Long>? = cacheStore?.load()

    suspend fun saveCache(list: List<WeatherState>, timeMillis: Long) {
        cacheStore?.save(list, timeMillis)
    }

    suspend fun saveCities(cities: List<CityResult>) {
        cityStore.saveCities(cities)
    }

    suspend fun getSearchHistory(): List<CityResult> =
        searchHistoryStore?.getHistory() ?: emptyList()

    suspend fun recordSearchCity(city: CityResult) {
        searchHistoryStore?.addCity(city)
    }

    suspend fun clearSearchHistory() {
        searchHistoryStore?.clear()
    }

    /** 城市搜索：中文优先 OSM Nominatim（县城覆盖好），并辅以 Open-Meteo 多关键词尝试 */
    suspend fun searchCity(name: String): List<CityResult> = withContext(Dispatchers.IO) {
        val query = name.trim()
        if (query.isEmpty()) return@withContext emptyList()

        val merged = linkedMapOf<String, CityResult>()

        fun addResults(list: List<CityResult>) {
            list.forEach { city ->
                val key = "${city.name}|${"%.2f".format(city.latitude)}|${"%.2f".format(city.longitude)}"
                merged.putIfAbsent(key, city)
            }
        }

        if (CitySearchNormalizer.isChineseQuery(query)) {
            addResults(nominatimService.searchCity(query))
        }

        CitySearchNormalizer.variants(query).forEach { variant ->
            val meteo = openMeteoService.searchCity(variant)
            val filtered = if (CitySearchNormalizer.isChineseQuery(query)) {
                meteo.filter { it.isInChina() }
            } else meteo
            addResults(filtered)
        }

        merged.values.take(10).toList()
    }

    private fun CityResult.isInChina(): Boolean =
        latitude in 18.0..54.0 && longitude in 73.0..135.0

    suspend fun getWeatherState(city: CityResult): WeatherState {
        val settings = settingsStore.settings.first()
        return if (settings.useCaiyun) {
            getWeatherStateFromCaiyun(city, settings.caiyunToken)
        } else {
            getWeatherStateFromOpenMeteo(city)
        }
    }

    private suspend fun getWeatherStateFromOpenMeteo(city: CityResult): WeatherState = supervisorScope {
        try {
            val weatherDeferred = async(Dispatchers.IO) {
                openMeteoService.getWeather(city.latitude, city.longitude)
            }
            val aqiDeferred = async(Dispatchers.IO) {
                openMeteoService.getAirQuality(city.latitude, city.longitude)
            }

            val weatherRes = weatherDeferred.await()
            val aqiRes = aqiDeferred.await()

            val current = weatherRes.current
            val aqiVal = aqiRes.current.aqi_us ?: 0
            val pm25Val = aqiRes.current.pm2_5 ?: 0.0

            val hourlyItems = mutableListOf<HourlyForecastItem>()
            val hourlySize = weatherRes.hourly.time.size.coerceAtMost(24)
            for (i in 0 until hourlySize) {
                hourlyItems.add(
                    HourlyForecastItem(
                        timeString = getHourString(weatherRes.hourly.time[i]),
                        temp = weatherRes.hourly.temperature_2m[i],
                        weatherCode = weatherRes.hourly.weather_code[i]
                    )
                )
            }

            val dailyItems = mutableListOf<DailyForecastItem>()
            val dailySize = weatherRes.daily.time.size.coerceAtMost(7)
            for (i in 0 until dailySize) {
                dailyItems.add(
                    DailyForecastItem(
                        dayName = getDayOfWeek(weatherRes.daily.time[i]),
                        tempMax = weatherRes.daily.temperature_2m_max[i],
                        tempMin = weatherRes.daily.temperature_2m_min[i],
                        weatherCode = weatherRes.daily.weather_code[i]
                    )
                )
            }

            val daily = weatherRes.daily
            val uvToday = daily.uv_index_max?.firstOrNull() ?: 0.0
            val precipToday = daily.precipitation_probability_max?.firstOrNull() ?: 0
            val sunriseToday = daily.sunrise?.firstOrNull()?.let { getHourString(it) } ?: ""
            val sunsetToday = daily.sunset?.firstOrNull()?.let { getHourString(it) } ?: ""

            val precipStop = resolvePrecipStop(
                weatherCode = current.weather_code,
                hourlyItems = hourlyItems,
                minutelyPrecip = null,
                caiyunDescription = null,
                caiyunKeypoint = null
            )

            WeatherState(
                city = city,
                currentTemp = current.temperature_2m,
                feelsLike = current.apparent_temperature,
                humidity = current.relative_humidity_2m,
                windSpeed = current.wind_speed_10m,
                weatherCode = current.weather_code,
                isDay = current.is_day == 1,
                aqi = aqiVal,
                pm25 = pm25Val,
                uvIndex = uvToday,
                precipProbability = precipToday,
                precipStopMinutes = precipStop.first,
                precipStopMessage = precipStop.second,
                sunrise = sunriseToday,
                sunset = sunsetToday,
                hourlyForecasts = hourlyItems,
                dailyForecasts = dailyItems
            )
        } catch (e: Exception) {
            e.printStackTrace()
            errorState(city, e)
        }
    }

    private suspend fun getWeatherStateFromCaiyun(city: CityResult, token: String): WeatherState {
        var lastError: Exception? = null
        repeat(3) { attempt ->
            val result = withContext(Dispatchers.IO) {
                try {
                    fetchCaiyunWeather(city, token)
                } catch (e: Exception) {
                    lastError = e
                    null
                }
            }
            if (result != null) return result
            if (attempt < 2) {
                val backoff = (attempt + 1) * 600L
                delay(backoff)
            }
        }
        return errorState(city, lastError ?: Exception("彩云天气请求失败"))
    }

    private suspend fun fetchCaiyunWeather(city: CityResult, token: String): WeatherState {
        val res = caiyunService.getWeather(token, city.longitude, city.latitude)
        val result = res.result ?: throw IllegalStateException("彩云数据为空")
        val rt = result.realtime ?: throw IllegalStateException("彩云实况数据为空")
        val hourly = result.hourly
        val daily = result.daily

        val skycon = rt.skycon
        val weatherCode = CaiyunSkyconMapper.toWeatherCode(skycon)
        val isDay = CaiyunSkyconMapper.isDay(skycon)

        val hourlyItems = hourly?.temperature?.take(24)?.mapIndexed { i, item ->
            val sc = hourly.skycon.getOrNull(i)?.value ?: skycon
            HourlyForecastItem(
                timeString = getCaiyunHourString(item.datetime),
                temp = item.value,
                weatherCode = CaiyunSkyconMapper.toWeatherCode(sc)
            )
        } ?: emptyList()

        val dailyItems = daily?.temperature?.take(7)?.mapIndexed { i, item ->
            val sc = daily.skycon.getOrNull(i)?.value ?: "CLOUDY"
            DailyForecastItem(
                dayName = getDayOfWeek(item.date.substringBefore("T")),
                tempMax = item.max,
                tempMin = item.min,
                weatherCode = CaiyunSkyconMapper.toWeatherCode(sc)
            )
        } ?: emptyList()

        val astro = daily?.astro?.firstOrNull()
        val precipToday = daily?.precipitation?.firstOrNull()?.probability ?: 0
        val uvToday = rt.life_index?.ultraviolet?.index?.toDouble()
            ?: daily?.life_index?.ultraviolet?.firstOrNull()?.index?.toDoubleOrNull()
            ?: 0.0

        val minutely = result.minutely
        val minutelyPrecip = when {
            minutely?.precipitation_2h?.isNotEmpty() == true -> minutely.precipitation_2h
            minutely?.precipitation?.isNotEmpty() == true -> minutely.precipitation
            else -> emptyList()
        }
        val caiyunDescription = minutely?.description?.takeIf { it.isNotBlank() }
            ?: result.forecastKeypoint?.takeIf { it.isNotBlank() }

        val precipStop = resolvePrecipStop(
            weatherCode = weatherCode,
            hourlyItems = hourlyItems,
            minutelyPrecip = minutelyPrecip,
            caiyunDescription = caiyunDescription,
            caiyunKeypoint = result.forecastKeypoint
        )

        return WeatherState(
            city = city,
            currentTemp = rt.temperature,
            feelsLike = rt.apparent_temperature,
            humidity = rt.humidity * 100,
            windSpeed = rt.wind.speed,
            weatherCode = weatherCode,
            isDay = isDay,
            aqi = rt.air_quality.aqi.usa,
            pm25 = rt.air_quality.pm25.toDouble(),
            uvIndex = uvToday,
            precipProbability = precipToday,
            precipStopMinutes = precipStop.first,
            precipStopMessage = precipStop.second,
            minutelyPrecip = minutelyPrecip,
            uvDescription = rt.life_index?.ultraviolet?.desc?.takeIf { it.isNotBlank() },
            sunrise = astro?.sunrise?.time ?: "",
            sunset = astro?.sunset?.time ?: "",
            hourlyForecasts = hourlyItems,
            dailyForecasts = dailyItems
        )
    }

    private fun resolvePrecipStop(
        weatherCode: Int,
        hourlyItems: List<HourlyForecastItem>,
        minutelyPrecip: List<Double>?,
        caiyunDescription: String?,
        caiyunKeypoint: String?
    ): Pair<Int?, String?> {
        if (!PrecipStopHelper.isPrecipCode(weatherCode)) return null to null

        val stopMinutes = minutelyPrecip
            ?.takeIf { it.isNotEmpty() }
            ?.let { PrecipStopHelper.stopMinutesFromMinutely(it, currentlyPrecipitating = true) }
            ?: PrecipStopHelper.stopMinutesFromHourly(weatherCode, hourlyItems)

        val maxWindow = if (minutelyPrecip?.isNotEmpty() == true) 120 else hourlyItems.size * 60
        val description = caiyunDescription ?: caiyunKeypoint
        val message = PrecipStopHelper.buildStopMessage(
            stopMinutes = stopMinutes,
            weatherCode = weatherCode,
            caiyunDescription = description,
            maxWindowMinutes = maxWindow
        )
        return stopMinutes to message
    }

    private fun errorState(city: CityResult, e: Exception) = WeatherState(
        city = city,
        currentTemp = 0.0,
        feelsLike = 0.0,
        humidity = 0.0,
        windSpeed = 0.0,
        weatherCode = -1,
        isDay = true,
        aqi = 0,
        pm25 = 0.0,
        hourlyForecasts = emptyList(),
        dailyForecasts = emptyList(),
        isError = true,
        errorMsg = e.localizedMessage ?: "数据获取超时，请检查网络"
    )

    private fun getHourString(timeString: String): String = try {
        timeString.substringAfter("T")
    } catch (e: Exception) {
        timeString
    }

    private fun getCaiyunHourString(datetime: String): String = try {
        val timePart = datetime.substringAfter("T").substringBefore("+")
        timePart.substring(0, 5)
    } catch (e: Exception) {
        datetime
    }

    private fun getDayOfWeek(dateString: String): String = try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateString) ?: return dateString
        val cal = Calendar.getInstance()
        cal.time = date
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "周日"
            Calendar.MONDAY -> "周一"
            Calendar.TUESDAY -> "周二"
            Calendar.WEDNESDAY -> "周三"
            Calendar.THURSDAY -> "周四"
            Calendar.FRIDAY -> "周五"
            Calendar.SATURDAY -> "周六"
            else -> dateString
        }
    } catch (e: Exception) {
        dateString
    }
}
