package com.floatingisland.app.overlay

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Rect
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.floatingisland.app.FloatingIslandApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Accessibility backend: draws the island through a TYPE_ACCESSIBILITY_OVERLAY window, which — unlike
 * TYPE_APPLICATION_OVERLAY — is allowed above the status bar, the lock screen and immersive apps. It runs
 * the same [IslandOverlaySession] as the foreground service; while compact, an internal-insets touchable
 * region keeps the fullscreen window transparent to touches outside the island.
 *
 * It is also the only place where the system UI visibility can be observed without special permissions:
 * on window changes it inspects the interactive windows and publishes [SystemUiState]:
 *  - the notification shade / quick settings panel is expanded → the island hides until it closes;
 *  - the status bar is hidden (immersive / fullscreen games, fullscreen video) → the island hides too and
 *    comes back as soon as the status bar is visible again.
 *
 * The service is bound by the system while the user keeps "Floating Island" enabled in Accessibility
 * settings. It only reads window titles/bounds (never screen content).
 */
class IslandAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var session: IslandOverlaySession? = null
    private var overlayToggleJob: Job? = null
    private var lastSystemUi: SystemUiState? = null
    private var lastWindowsDump: String? = null
    private var sawSystemWindow = false
    private var lastKeyguardShowing = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        // The system may call onServiceConnected again on the same instance (e.g. after a re-bind or
        // settings reset). Always rebuild the session with the fresh accessibility token; reusing the old
        // session made its window attachments fail with BadTokenException (no pill over apps).
        teardown()
        val graph = (application as FloatingIslandApp).graph
        val current = IslandOverlaySession(
            context = this,
            scope = scope,
            graph = graph,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            extraWindowFlags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            allowTouchableRegion = true,
            isSuspended = { !OverlayState.accessibilityOverlayEnabled.value },
        )
        session = current
        OverlayState.setAccessibilityRunning(true)
        // Seed the keyguard observation so the initial window reading does not replay a "Locked" pulse
        // just because the service (re)bound while the lock screen was already showing.
        lastKeyguardShowing = runCatching {
            (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
        }.getOrDefault(false)
        current.start()
        overlayToggleJob?.cancel()
        overlayToggleJob = scope.launch {
            OverlayState.accessibilityOverlayEnabled.collect { current.refreshVisibility() }
        }
        // Initial reading once the service is bound (the interactive windows list is populated right
        // after connection; a short delay gives the system time to publish it).
        mainHandler.removeCallbacks(pendingSystemUi)
        mainHandler.postDelayed(pendingSystemUi, 350L)
    }

    // Window-change events arrive in bursts (our own overlay windows, animations, IME). Debounce them
    // so windows are inspected once per burst instead of on every single accessibility event.
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val pendingSystemUi = Runnable { updateSystemUi() }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                mainHandler.removeCallbacks(pendingSystemUi)
                mainHandler.postDelayed(pendingSystemUi, 120L)
            }
            else -> Unit
        }
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        session?.onConfigurationChanged()
        updateSystemUi()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        scope.cancel()
        super.onDestroy()
    }

    private fun teardown() {
        mainHandler.removeCallbacks(pendingSystemUi)
        overlayToggleJob?.cancel()
        overlayToggleJob = null
        session?.stop()
        session = null
        OverlayState.setAccessibilityRunning(false)
        lastSystemUi = null
        lastWindowsDump = null
        sawSystemWindow = false
        lastKeyguardShowing = false
        OverlayState.setSystemUi(SystemUiState())
    }

    /**
     * Reads the interactive windows and derives the system UI visibility:
     *  - a system window covering a good part of the screen (or titled as shade/panel/notifications) is
     *    the expanded notification shade / quick settings → [SystemUiState.shadeOpen];
     *  - the slim full-width system window at the very top is the status bar → [SystemUiState.statusBarVisible].
     * In immersive mode no such status-bar window exists, so the island hides together with the bar.
     */
    private fun updateSystemUi() {
        val dm = resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(1)
        val screenH = dm.heightPixels.coerceAtLeast(1)
        val list = runCatching { windows }.getOrNull().orEmpty()
        val mapped = ArrayList<SystemUiWindow>(list.size)
        val dump = StringBuilder()
        for (w in list) {
            val type = w.type
            val b = Rect()
            runCatching { w.getBoundsInScreen(b) }
            val title = runCatching { w.title?.toString() }.getOrNull().orEmpty()
            val pkg = runCatching { w.root?.packageName?.toString() }.getOrNull().orEmpty()
            mapped.add(SystemUiWindow(type, title, pkg, b.left, b.top, b.right, b.bottom))
            if (type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY &&
                (type == AccessibilityWindowInfo.TYPE_SYSTEM || pkg == "com.android.systemui")
            ) {
                dump.append("[type=").append(type).append(" title='").append(title).append("' pkg='").append(pkg)
                    .append(" bounds=").append(b.left).append(',').append(b.top).append(',').append(b.right).append(',').append(b.bottom)
                    .append(" active=").append(w.isActive).append("] ")
            }
        }
        // The keyguard is itself a full-screen systemui window; tell the rules so the lock screen is not
        // mistaken for an open notification shade (the island must be able to show the lock/unlock pulses).
        val keyguardShowing = runCatching {
            (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
        }.getOrDefault(false)
        // Keyguard dismissed: announce it right away so the "Unlocked" pulse starts during the unlock
        // transition (USER_PRESENT arrives later, after the keyguard window has animated away).
        if (lastKeyguardShowing && !keyguardShowing) {
            Log.i(TAG, "keyguard dismissed -> unlock pulse")
            session?.onKeyguardDismissed("accessibility")
        } else if (!lastKeyguardShowing && keyguardShowing) {
            // Keyguard appeared: "Locked" pulse once and make the island touch-through on the lock screen.
            // (The session gates duplicates with SCREEN_OFF/SCREEN_ON.)
            session?.onKeyguardLocked("accessibility")
        }
        lastKeyguardShowing = keyguardShowing
        var next = SystemUiRules.classify(mapped, screenW, screenH, keyguardShowing)
        // Safety for the very first readings after the service binds: until the windows API has actually
        // reported a system window (status bar / shade), an empty or odd list must never hide the island.
        if (next.statusBarVisible || next.shadeOpen) sawSystemWindow = true
        if (!sawSystemWindow) next = SystemUiState()
        val dumpText = dump.toString().trim()
        if (dumpText != lastWindowsDump) {
            lastWindowsDump = dumpText
            Log.i(TAG, "system windows: $dumpText")
        }
        if (next != lastSystemUi) {
            lastSystemUi = next
            Log.i(TAG, "systemUi shadeOpen=${next.shadeOpen} statusBarVisible=${next.statusBarVisible} hide=${next.hideIsland}")
            OverlayState.setSystemUi(next)
        }
    }

    private companion object {
        const val TAG = "IslandSystemUi"
    }
}
