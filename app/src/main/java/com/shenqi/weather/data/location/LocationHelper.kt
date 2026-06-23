package com.shenqi.weather.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import com.shenqi.weather.data.model.CityResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** 当前定位城市使用的固定 id，便于去重 / 更新 */
const val CURRENT_LOCATION_ID = -100L

object LocationHelper {

    /**
     * 获取当前定位并反向地理编码为 CityResult。失败返回 null。
     * 需调用方已获得定位权限。
     */
    suspend fun getCurrentCity(context: Context): CityResult? {
        val loc = getLocation(context) ?: return null
        val (name, admin, country) = reverseGeocode(context, loc.latitude, loc.longitude)
        return CityResult(
            id = CURRENT_LOCATION_ID,
            name = name ?: "当前位置",
            latitude = loc.latitude,
            longitude = loc.longitude,
            country = country,
            admin1 = admin
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        // 1. 优先用最近一次已知位置（最快）
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        providers.forEach { p ->
            try {
                lm.getLastKnownLocation(p)?.let { return it }
            } catch (_: Exception) { }
        }

        // 2. 否则请求一次新的定位，最多等待 8 秒
        return withTimeoutOrNull(8000) {
            suspendCancellableCoroutine { cont ->
                val provider = when {
                    lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    else -> null
                }
                if (provider == null) {
                    if (cont.isActive) cont.resume(null)
                    return@suspendCancellableCoroutine
                }
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        lm.removeUpdates(this)
                        if (cont.isActive) cont.resume(location)
                    }
                    override fun onProviderDisabled(provider: String) {}
                    override fun onProviderEnabled(provider: String) {}
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                }
                try {
                    lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                    cont.invokeOnCancellation { lm.removeUpdates(listener) }
                } catch (e: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    private suspend fun reverseGeocode(
        context: Context,
        lat: Double,
        lon: Double
    ): Triple<String?, String?, String?> = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val list = geocoder.getFromLocation(lat, lon, 1)
            val a = list?.firstOrNull()
            val name = a?.locality ?: a?.subAdminArea ?: a?.adminArea
            Triple(name, a?.adminArea, a?.countryName)
        } catch (e: Exception) {
            Triple(null, null, null)
        }
    }
}
