package com.floatingisland.app.overlay

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.data.OverlayEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** System UI visibility that makes the floating island step aside (see [OverlayState.systemUi]). */
data class SystemUiState(
    val shadeOpen: Boolean = false,
    val statusBarVisible: Boolean = true,
) {
    /** The island hides while the notification shade is open or the status bar is hidden (immersive). */
    val hideIsland: Boolean get() = shadeOpen || !statusBarVisible
}

/**
 * Process-wide overlay state shared by the demo dock, the foreground overlay service (SYSTEM_ALERT_WINDOW)
 * and the Accessibility overlay service (TYPE_ACCESSIBILITY_OVERLAY).
 *
 *  - [running]: the foreground overlay service is alive.
 *  - [accessibilityRunning]: the accessibility service is bound by the system.
 *  - [accessibilityOverlayEnabled]: user toggle to temporarily hide the accessibility overlay without
 *    disabling the accessibility service in system settings.
 *  - [appVisible]: our own demo activity is on screen; both overlay backends hide while it is in front.
 */
object OverlayState {
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _accessibilityRunning = MutableStateFlow(false)
    val accessibilityRunning: StateFlow<Boolean> = _accessibilityRunning.asStateFlow()

    private val _accessibilityOverlayEnabled = MutableStateFlow(true)
    val accessibilityOverlayEnabled: StateFlow<Boolean> = _accessibilityOverlayEnabled.asStateFlow()

    private val _appVisible = MutableStateFlow(false)
    val appVisible: StateFlow<Boolean> = _appVisible.asStateFlow()

    /** True while the translucent inline-reply activity is on screen; overlays hide meanwhile. */
    private val _replySurface = MutableStateFlow(false)
    val replySurface: StateFlow<Boolean> = _replySurface.asStateFlow()

    /**
     * True while the island settings sheet is open: the running overlay session pins a real compact pill
     * at the top of the display (over the real status bar and camera cutout) so the camera-hole sliders are
     * calibrated against the actual pill instead of a picture inside the sheet. It updates live with the
     * persisted settings and is only shown while our activity is in the foreground.
     */
    private val _holePreview = MutableStateFlow(false)
    val holePreview: StateFlow<Boolean> = _holePreview.asStateFlow()

    /**
     * System UI state reported by the AccessibilityService (defaults keep the island visible):
     *  - [SystemUiState.shadeOpen]: notification shade / quick settings expanded → pills hidden until closed;
     *  - [SystemUiState.statusBarVisible]: false in immersive / fullscreen apps (games, fullscreen video) →
     *    the island hides too and comes back when the status bar reappears.
     */
    private val _systemUi = MutableStateFlow(SystemUiState())
    val systemUi: StateFlow<SystemUiState> = _systemUi.asStateFlow()

    fun setSystemUi(value: SystemUiState) {
        if (_systemUi.value != value) _systemUi.value = value
    }

    internal fun setRunning(value: Boolean) {
        _running.value = value
    }

    internal fun setAccessibilityRunning(value: Boolean) {
        _accessibilityRunning.value = value
    }

    fun setAppVisible(value: Boolean) {
        _appVisible.value = value
    }

    fun setReplySurfaceVisible(value: Boolean) {
        _replySurface.value = value
    }

    /** Opens / closes the live camera-hole preview pill pinned to the real status bar area. */
    fun setHolePreviewVisible(value: Boolean) {
        if (_holePreview.value != value) _holePreview.value = value
    }

    /** True when our AccessibilityService is listed in secure settings `enabled_accessibility_services`. */
    fun isAccessibilityEnabled(context: Context): Boolean {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        }.getOrNull().orEmpty()
        if (raw.isEmpty()) return false
        val component = ComponentName(context, IslandAccessibilityService::class.java)
        val flat = component.flattenToString()
        val short = component.flattenToShortString()
        return raw.split(':').any { it.equals(flat, ignoreCase = true) || it.equals(short, ignoreCase = true) }
    }

    /** Backend decision: accessibility overlay when enabled and the engine is not forced to System. */
    fun useAccessibility(context: Context): Boolean {
        val graph = (context.applicationContext as? FloatingIslandApp)?.graph ?: return false
        val engine = graph.settings.value.overlayEngine
        return engine != OverlayEngine.System && isAccessibilityEnabled(context)
    }

    fun start(context: Context) {
        val graph = (context.applicationContext as? FloatingIslandApp)?.graph
        val engine = graph?.settings?.value?.overlayEngine ?: OverlayEngine.Auto
        if (useAccessibility(context)) {
            _accessibilityOverlayEnabled.value = true
            return
        }
        if (engine == OverlayEngine.Accessibility) return // needs the accessibility service enabled first
        ContextCompat.startForegroundService(context, Intent(context, IslandOverlayService::class.java))
    }

    fun stop(context: Context) {
        // Explicit user/overlay stop: discard any N3 recovery snapshot so the next start is a clean one.
        OverlayRecoveryStore.clear(context)
        // Only suspend the accessibility overlay when it is the backend currently in use, otherwise
        // stopping the system overlay would silently keep a future accessibility overlay hidden.
        if (useAccessibility(context)) {
            _accessibilityOverlayEnabled.value = false
        }
        context.stopService(Intent(context, IslandOverlayService::class.java))
    }

    fun openAccessibilitySettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
