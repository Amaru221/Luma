package com.floatingisland.app.events

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.floatingisland.app.MainActivity
import com.floatingisland.app.R

/**
 * Debug/demo helper for the real weather source: posts a weather notification from this app (tagged
 * [WeatherKit.TEST_TAG]) that [WeatherSource] parses exactly like the phone weather app's notification.
 * The Live tab cycles three presets (partly cloudy, rain, snow) so the weather card can be verified on
 * devices/emulators without a weather app installed.
 */
object WeatherTest {
    const val TAG = WeatherKit.TEST_TAG
    const val NOTIFICATION_ID = 2002
    const val CHANNEL_ID = "island_weather_test"

    data class Preset(val location: String, val body: String, val label: String)

    val presets = listOf(
        Preset(
            location = "Madrid",
            body = "24° Partly cloudy · H 27° L 15° · Feels like 25° · Humidity 48% · Wind 11 km/h · UV 5",
            label = "Madrid · 24° Partly cloudy",
        ),
        Preset(
            location = "London",
            body = "14° Rain · H 16° L 9° · Feels like 12° · Humidity 82% · Wind 18 km/h · UV 2",
            label = "London · 14° Rain",
        ),
        Preset(
            location = "Reykjavík",
            body = "2° Snow · H 3° L -2° · Feels like -1° · Humidity 86% · Wind 24 km/h · UV 0",
            label = "Reykjavík · 2° Snow",
        ),
    )

    private var nextIndex = 0

    /** Posts the next weather preset; returns its short label, or null when rejected (missing permission). */
    fun post(context: Context): String? = runCatching {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Weather test",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Test weather notification read by Luma weather source"
                }
            )
        }
        val preset = presets[nextIndex % presets.size]
        nextIndex++
        val launch = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(preset.location)
            .setContentText(preset.body)
            .setStyle(Notification.BigTextStyle().bigText(preset.body))
            .setContentIntent(launch)
            .setAutoCancel(true)
            .build()
        manager.notify(TAG, NOTIFICATION_ID, notification)
        preset.label
    }.getOrNull()
}
