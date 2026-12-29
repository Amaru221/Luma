package com.floatingisland.app.events

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

/** State of the online weather fallback for notices (loading/error/last location method). */
data class WeatherOnlineStatus(
    val loading: Boolean = false,
    val error: Boolean = false,
    val locationSource: String? = null,
    val updatedAtMs: Long = 0L,
)

/** A resolved place used to ask Open-Meteo for the forecast. [method] is "GPS" or "IP". */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val place: String,
    val method: String,
)

/**
 * Network weather fallback (Open-Meteo, free public API, no key, no extra app). Used when the phone's
 * weather app does not publish a readable notification (Nothing Weather only posts precipitation/change
 * alerts without temperature). Location comes from the device (GPS/network provider) when the user
 * granted a location permission, otherwise from a coarse IP lookup. Pure parsers are unit-tested.
 */
object WeatherOnline {
    const val APP_NAME = "Open-Meteo"
    const val SOURCE_PACKAGE = "open-meteo"
    const val METHOD_IP = "IP"
    const val METHOD_GPS = "GPS"
    const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"

    /** Free IP geolocation endpoints, tried in order. No account or API key is required. */
    private val IP_ENDPOINTS = listOf(
        "https://ipwho.is/",
        "https://ipapi.co/json/",
        "https://ipinfo.io/json",
    )

    /** True when Luma holds fine or coarse location access and may ask the device for a fix. */
    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /** Open-Meteo forecast URL: current conditions + today's max/min and UV, metric units, automatic timezone. */
    fun forecastUrl(latitude: Double, longitude: Double): String {
        val lat = String.format(Locale.US, "%.4f", latitude)
        val lon = String.format(Locale.US, "%.4f", longitude)
        return "$FORECAST_URL?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,uv_index_max" +
            "&timezone=auto&forecast_days=1&wind_speed_unit=kmh&temperature_unit=celsius"
    }

    /** WMO weather interpretation codes used by Open-Meteo → canonical Spanish condition label. */
    fun wmoCondition(code: Int): String = when (code) {
        0 -> "Despejado"
        1, 2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55, 56, 57 -> "Llovizna"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Lluvia"
        71, 73, 75, 77, 85, 86 -> "Nieve"
        95, 96, 99 -> "Tormenta"
        else -> "Despejado"
    }

    /** Parses an ipwho.is / ipapi.co / ipinfo.io JSON body into a coarse place, or null when unusable. */
    fun parseIpLocation(json: String): GeoPoint? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        if (root.has("success") && !root.optBoolean("success", true)) return null
        if (root.has("error") && root.optBoolean("error", false)) return null
        var lat = root.optDouble("latitude", Double.NaN)
        var lon = root.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) {
            val loc = root.optString("loc").trim()
            val parts = loc.split(',')
            if (parts.size == 2) {
                lat = parts[0].trim().toDoubleOrNull() ?: Double.NaN
                lon = parts[1].trim().toDoubleOrNull() ?: Double.NaN
            }
        }
        if (lat.isNaN() || lon.isNaN() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        val city = root.optString("city").trim()
        val region = root.optString("region").trim()
        val country = root.optString("country").trim()
        val place = city.ifBlank { region }.ifBlank { country }.ifBlank { METHOD_IP }
        return GeoPoint(lat, lon, place, METHOD_IP)
    }

    /** Parses an Open-Meteo forecast response into a normalized [WeatherReading], or null if incomplete. */
    fun parseForecast(json: String, place: String, method: String): WeatherReading? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val current = root.optJSONObject("current") ?: return null
        val temp = current.optDouble("temperature_2m", Double.NaN)
        if (temp.isNaN()) return null
        val daily = root.optJSONObject("daily")
        fun dailyFirst(name: String): Double? {
            val array = daily?.optJSONArray(name) ?: return null
            if (array.length() == 0) return null
            return array.optDouble(0, Double.NaN).takeIf { !it.isNaN() }
        }
        val code = current.optInt("weather_code", 0)
        val isDayRaw = current.optInt("is_day", -1)
        val isDay = when (isDayRaw) {
            1 -> true
            0 -> false
            else -> null
        }
        val feels = current.optDouble("apparent_temperature", Double.NaN).takeIf { !it.isNaN() }?.roundToInt()
        val humidity = current.optDouble("relative_humidity_2m", Double.NaN)
            .takeIf { !it.isNaN() }?.roundToInt()?.coerceIn(0, 100)
        val wind = current.optDouble("wind_speed_10m", Double.NaN)
            .takeIf { !it.isNaN() }?.roundToInt()?.coerceIn(0, 400)
        val uv = dailyFirst("uv_index_max")?.roundToInt()?.coerceIn(0, 15)
        return WeatherReading(
            temperatureC = temp.roundToInt().coerceIn(-90, 60),
            condition = wmoCondition(code),
            location = place.trim(),
            feelsLikeC = feels ?: temp.roundToInt(),
            highC = dailyFirst("temperature_2m_max")?.roundToInt(),
            lowC = dailyFirst("temperature_2m_min")?.roundToInt(),
            humidityPercent = humidity,
            windKmh = wind,
            uvIndex = uv,
            uvLabel = uv?.let(WeatherKit::uvLabel),
            sourcePackage = SOURCE_PACKAGE,
            sourceApp = APP_NAME,
            locationSource = method,
            isDay = isDay,
        )
    }

    /** Full online fallback: device location if permitted, otherwise IP lookup; then Open-Meteo forecast. */
    fun fetch(context: Context): WeatherReading? {
        val point = fetchDeviceLocation(context) ?: fetchIpLocation() ?: return null
        return fetchForecast(point.latitude, point.longitude, point.place, point.method)
    }

    /** Coarse IP location from the first endpoint that answers with valid coordinates. */
    fun fetchIpLocation(): GeoPoint? {
        for (url in IP_ENDPOINTS) {
            val body = httpGet(url) ?: continue
            parseIpLocation(body)?.let { return it }
        }
        return null
    }

    fun fetchForecast(latitude: Double, longitude: Double, place: String, method: String): WeatherReading? {
        val body = httpGet(forecastUrl(latitude, longitude)) ?: return null
        return parseForecast(body, place, method)
    }

    /**
     * Device (GPS/network) location. Uses a fresh last-known fix when available, otherwise requests a
     * single current fix with a short timeout, and falls back to an older last-known fix. Requires the
     * caller to hold ACCESS_FINE_LOCATION or ACCESS_COARSE_LOCATION; returns null otherwise.
     */
    @SuppressLint("MissingPermission")
    fun fetchDeviceLocation(context: Context): GeoPoint? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        if (providers.isEmpty()) return null
        val lastKnown = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
        val freshEnough = lastKnown?.takeIf { System.currentTimeMillis() - it.time <= 15 * 60_000L }
        val current = if (freshEnough == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            currentLocation(manager, providers)
        } else null
        val location = current ?: freshEnough ?: lastKnown ?: return null
        val place = reversePlace(context, location.latitude, location.longitude)
        return GeoPoint(location.latitude, location.longitude, place, METHOD_GPS)
    }

    private fun currentLocation(manager: LocationManager, providers: List<String>): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        for (provider in providers) {
            val holder = AtomicReference<Location?>()
            val latch = CountDownLatch(1)
            val executor = Executors.newSingleThreadExecutor()
            try {
                manager.getCurrentLocation(provider, null, executor) { location ->
                    holder.set(location)
                    latch.countDown()
                }
                latch.await(4_500L, TimeUnit.MILLISECONDS)
                holder.get()?.let { return it }
            } catch (_: Throwable) {
                // Provider unavailable / security / timeout: try the next provider or last known.
            } finally {
                executor.shutdownNow()
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun reversePlace(context: Context, latitude: Double, longitude: Double): String = runCatching {
        val geocoder = Geocoder(context, Locale.getDefault())
        val address = geocoder.getFromLocation(latitude, longitude, 1).orEmpty().firstOrNull()
        listOfNotNull(
            address?.locality,
            address?.subAdminArea,
            address?.adminArea,
            address?.countryName,
        ).firstOrNull { !it.isNullOrBlank() }.orEmpty()
    }.getOrDefault("")

    private fun httpGet(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Luma-Android/1.6.0")
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}
