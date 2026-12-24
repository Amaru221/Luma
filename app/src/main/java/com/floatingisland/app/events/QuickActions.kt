package com.floatingisland.app.events

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Shared quick actions used by both the Demo screens and the real overlay: system panels / real torch
 * for the Quick controls card, and launching the app represented by an App search shortcut.
 */
object QuickActions {

    /** Quick controls grid ids: wifi, bluetooth, flashlight, dnd, airplane, dark. */
    fun handle(context: Context, graph: AppGraph, id: String) {
        when (id) {
            "flashlight" -> {
                graph.toggleTorch()
                return
            }
            "dark" -> return
        }
        val intent = when (id) {
            "wifi", "airplane" ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "dnd" -> Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)
            else -> null
        } ?: return
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Opens the real app behind a demo App search shortcut; false when no suitable app is installed. */
    fun launchShortcut(context: Context, id: String): Boolean {
        val candidates = when (id) {
            "browser" -> listOf(
                mainCategory(Intent.CATEGORY_APP_BROWSER),
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")),
            )
            "maps" -> listOf(
                // Navigation deep link handled by Google Maps when installed.
                Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=0,0&mode=d"))
                    .setPackage("com.google.android.apps.maps"),
                Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=map"))
                    .setPackage("com.google.android.apps.maps"),
                // Browser fallback (Google Maps web) when the app is not installed.
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=map")),
                mainCategory(Intent.CATEGORY_APP_MAPS),
            )
            "music" -> listOf(mainCategory(Intent.CATEGORY_APP_MUSIC))
            "photos" -> listOf(mainCategory(Intent.CATEGORY_APP_GALLERY))
            "notes" -> NOTES_PACKAGES.mapNotNull { pkg -> context.packageManager.getLaunchIntentForPackage(pkg) }
            else -> emptyList()
        }
        for (intent in candidates) {
            val launched = runCatching {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (launched) return true
        }
        return false
    }

    private fun mainCategory(category: String): Intent =
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)

    private val NOTES_PACKAGES = listOf(
        "com.google.android.keep",
        "com.samsung.android.app.notes",
        "com.miui.notes",
        "com.oneplus.note",
        "com.coloros.note",
        "com.huawei.notepad",
        "com.nothing.notes",
    )
}
