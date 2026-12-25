package com.floatingisland.app.overlay

import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.IslandAlert

/** One interactive window as seen by the AccessibilityService, reduced to what the rules need. */
data class SystemUiWindow(
    val type: Int,
    val title: String,
    val packageName: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

/**
 * Pure rules that derive the system UI visibility from the interactive windows list (Android-free, so
 * every case is unit tested on the JVM):
 *  - the expanded notification shade / quick settings panel is a system window covering a good part of
 *    the screen (or a shade-titled panel) → [SystemUiState.shadeOpen]; the island hides until it closes;
 *  - the status bar is the slim full-width system window at the very top → [SystemUiState.statusBarVisible];
 *    in immersive / fullscreen apps (games, fullscreen video) that window is gone, so the island hides
 *    together with the bar and comes back when the bar returns.
 * Accessibility overlay windows (the island itself, other accessibility services) are ignored.
 *
 * The lock screen is special: the keyguard itself is a full-screen `com.android.systemui` window and the
 * status bar may be reported differently while it is showing, so without [keyguardShowing] every locked
 * phone would look like an open notification shade and the island (lock / unlock pulses, charging pill…)
 * would be detached right when it is needed. While the keyguard is showing the system UI rules step
 * aside and the island remains available over the lock screen.
 */
object SystemUiRules {
    const val TYPE_ACCESSIBILITY_OVERLAY = 2032

    fun classify(
        windows: List<SystemUiWindow>,
        screenWidth: Int,
        screenHeight: Int,
        keyguardShowing: Boolean = false,
    ): SystemUiState {
        // Lock screen: never treat the keyguard window as an expanded shade / immersive app. The island
        // is allowed above the lock screen so the "Locked" and "Unlocked" pulses can be seen.
        if (keyguardShowing) return SystemUiState()
        val screenW = screenWidth.coerceAtLeast(1)
        val screenH = screenHeight.coerceAtLeast(1)
        var shade = false
        var statusBar = false
        for (w in windows) {
            if (w.type == TYPE_ACCESSIBILITY_OVERLAY) continue
            val systemWindow = w.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM ||
                w.packageName == "com.android.systemui"
            if (!systemWindow) continue
            val coversMost = w.height >= screenH * 0.35f
            val lowerTitle = w.title.lowercase()
            val shadeTitle = lowerTitle.contains("shade") || lowerTitle.contains("notific") ||
                lowerTitle.contains("panel") || lowerTitle.contains("quick")
            if (coversMost || (shadeTitle && w.height >= screenH * 0.18f)) shade = true
            val statusTitle = lowerTitle.contains("status") || lowerTitle.contains("estado")
            val statusGeometry = w.top <= 8 && w.height in 1..(screenH * 0.12f).toInt() && w.width >= screenW * 0.8f
            if (!coversMost && (statusTitle || statusGeometry)) statusBar = true
        }
        return SystemUiState(shadeOpen = shade, statusBarVisible = statusBar)
    }

    /**
     * Lock / unlock pulses are the only transient alerts allowed to stay on stage even when the system UI
     * says "hide" (shade opening / keyguard window still reported): the "Unlocked" pulse fires exactly at
     * the moment the keyguard goes away, when the window list has not been refreshed yet. Once the pulse
     * finishes the regular [SystemUiState.hideIsland] rule applies again.
     */
    fun isLockPulse(alert: IslandAlert?): Boolean =
        alert?.status == true && (alert.icon == AlertIcon.Lock || alert.icon == AlertIcon.Unlock)
}
