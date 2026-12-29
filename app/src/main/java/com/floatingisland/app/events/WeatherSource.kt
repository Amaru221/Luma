package com.floatingisland.app.events

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Real weather source: Android has no public weather API for third-party apps, so this reads the
 * notification posted by the phone's weather app (Google/Pixel Weather, Nothing, Samsung, Xiaomi,
 * OnePlus, Huawei, etc., or any app whose package/label mentions weather) through the existing
 * NotificationListenerService, and can launch that weather app when the weather chip is tapped.
 */
class WeatherSource(private val context: Context) {

    private val _weather = MutableStateFlow<WeatherReading?>(null)
    val weather: StateFlow<WeatherReading?> = _weather.asStateFlow()

    private var lastSignature: String? = null
    private var lastNotificationAtMs: Long = 0L

    /** True while a notification reading is recent enough to take precedence over the online fallback. */
    val hasFreshNotificationReading: Boolean
        get() = lastNotificationAtMs > 0L && System.currentTimeMillis() - lastNotificationAtMs < NOTIFICATION_FRESH_MS

    /**
     * Publishes a network fallback reading (Open-Meteo). Skipped while a recent phone-weather-app
     * notification exists (unless [force] is set by an explicit user refresh), so the phone app stays
     * the preferred source whenever it actually posts a readable notification.
     */
    fun publishOnline(reading: WeatherReading, force: Boolean = false): Boolean {
        if (!force && hasFreshNotificationReading) return false
        val signature = signatureOf(reading)
        if (signature == lastSignature) return false
        lastSignature = signature
        Log.i(
            LOG_TAG,
            "Weather updated from ${reading.sourceApp} (${reading.locationSource.ifBlank { "app" }}): " +
                "${reading.temperatureC}° ${reading.condition} · ${reading.location}",
        )
        _weather.value = reading
        return true
    }

    private fun signatureOf(reading: WeatherReading): String = listOf(
        reading.temperatureC,
        reading.condition,
        reading.location,
        reading.feelsLikeC,
        reading.highC,
        reading.lowC,
        reading.humidityPercent,
        reading.windKmh,
        reading.uvIndex,
        reading.sourceApp,
        reading.locationSource,
        reading.isDay,
    ).joinToString("|")

    /** Feeds one raw notification (including ongoing/group-summary weather notifications). */
    fun onNotification(
        packageName: String,
        tag: String?,
        title: String,
        text: String,
        bigText: String,
        lines: String,
        appLabel: String,
        postTimeMs: Long,
    ) {
        val reading = WeatherKit.parse(
            packageName = packageName,
            tag = tag,
            title = title,
            text = text,
            bigText = bigText,
            lines = lines,
            appLabel = appLabel,
            postTimeMs = postTimeMs,
        ) ?: return
        lastNotificationAtMs = System.currentTimeMillis()
        val signature = signatureOf(reading)
        if (signature == lastSignature) return
        lastSignature = signature
        Log.i(LOG_TAG, "Weather updated from ${reading.sourcePackage}: ${reading.temperatureC}° ${reading.condition} · ${reading.location}")
        _weather.value = reading
    }

    fun launch(preferredPackage: String? = null): Boolean = openWeatherApp(context, preferredPackage)

    companion object {
        private const val LOG_TAG = "IslandWeather"

        /** How long a phone-weather-app notification is preferred before a network refresh may replace it. */
        const val NOTIFICATION_FRESH_MS = 30 * 60 * 1000L

        /** Known weather app packages, tried in this order when opening the phone's weather app. */
        private val KNOWN_WEATHER_PACKAGES = listOf(
            "com.google.android.apps.weather",
            "com.nothing.weather",
            "com.sec.android.daemonapp",
            "com.samsung.android.weather",
            "com.miui.weather2",
            "com.miui.weather",
            "com.oneplus.weather",
            "com.oplus.weather",
            "com.coloros.weather2",
            "com.huawei.android.totemweather",
            "com.hihonor.android.totemweather",
            "com.vivo.weather",
            "com.bbk.weather",
            "com.transsion.weather",
            "com.motorola.weather",
            "com.lge.weather",
            "com.weather.weather",
            "com.accuweather.android",
        )

        /**
         * Opens the phone's weather app: first the app that supplied the last weather notification,
         * then well-known weather packages, then any launchable app whose package/label mentions weather.
         */
        fun openWeatherApp(context: Context, preferredPackage: String? = null): Boolean {
            val pm = context.packageManager
            val candidates = buildList {
                if (!preferredPackage.isNullOrBlank()) add(preferredPackage)
                addAll(KNOWN_WEATHER_PACKAGES)
            }
            for (pkg in candidates.distinct()) {
                val intent = pm.getLaunchIntentForPackage(pkg) ?: continue
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(intent) }.isSuccess) return true
            }
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val activities = runCatching { pm.queryIntentActivities(launcher, 0) }.getOrDefault(emptyList())
            val match = activities.firstOrNull { info ->
                val pkg = info.activityInfo.packageName
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault("")
                WeatherKit.isWeatherAppName(pkg, label)
            }
            if (match != null) {
                val intent = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(match.activityInfo.packageName, match.activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                if (runCatching { context.startActivity(intent) }.isSuccess) return true
            }
            Log.i(LOG_TAG, "No weather app found on this device")
            return false
        }

        fun packageLabel(context: Context, packageName: String): String = runCatching {
            val pm: PackageManager = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrElse {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase(Locale.US) }
        }
    }
}
