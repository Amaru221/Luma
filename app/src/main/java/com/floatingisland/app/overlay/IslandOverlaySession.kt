package com.floatingisland.app.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.KeyguardManager
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Region
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.AppDrawerRepository
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.MessageContactDisplay
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.messageContactDisplayFor
import com.floatingisland.app.data.messageContactKeyForBrand
import com.floatingisland.app.data.cameraHoleActive
import com.floatingisland.app.data.pillCustomKey
import com.floatingisland.app.events.AppGraph
import com.floatingisland.app.events.BatteryAlert
import com.floatingisland.app.events.BatteryAlertTracker
import com.floatingisland.app.events.IslandEvent
import com.floatingisland.app.events.NotificationCooldown
import com.floatingisland.app.events.NotificationRulePolicy
import com.floatingisland.app.events.PillPolicy
import com.floatingisland.app.events.PresencePolicy
import com.floatingisland.app.events.SystemStatus
import com.floatingisland.app.events.WhatsAppKit
import com.floatingisland.app.i18n.AppLanguages
import com.floatingisland.app.i18n.IdleClockFormat
import com.floatingisland.app.i18n.LocalAppLanguage
import com.floatingisland.app.events.chatBrandForPackage
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.app.events.QuickActions
import com.floatingisland.app.events.WeatherKit
import com.floatingisland.app.island.IslandCoordinator
import com.floatingisland.app.ui.island.IslandCallbacks
import com.floatingisland.app.ui.island.IslandHolePillContent
import com.floatingisland.app.ui.island.IslandPillContent
import com.floatingisland.app.ui.island.IslandStage
import com.floatingisland.app.ui.island.IslandStageController
import com.floatingisland.app.ui.island.drawLiquidGlassBase
import com.floatingisland.app.ui.island.drawLiquidGlassOverlay
import com.floatingisland.app.ui.reply.ReplySurface
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.app.ui.theme.islandPaletteFor
import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandRecovery
import com.floatingisland.core.machine.IslandRecoverySnapshot
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.machine.PillOrder
import com.floatingisland.core.machine.displayItem
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppDrawerTool
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.TickSlot
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.priority
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.motion.IslandDimens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.lang.reflect.Proxy
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Shared runtime behind both overlay backends:
 *  - [IslandOverlayService]: foreground service + TYPE_APPLICATION_OVERLAY (draw over other apps).
 *  - [IslandAccessibilityService]: AccessibilityService + TYPE_ACCESSIBILITY_OVERLAY (can draw over the
 *    status bar, lock screen and immersive apps).
 *
 * Window strategy:
 *  - System overlay: tight window around the pill when Compact, fullscreen window otherwise (the scrim
 *    inside the stage catches outside taps to collapse). Only resized at state boundaries.
 *  - Accessibility overlay with touchable region: the window is always fullscreen and an
 *    `OnComputeInternalInsetsListener` (hidden API, reflection) restricts the touchable area to the pill
 *    when Compact/Alert, to the whole screen when Expanded/Dismissing, and to nothing when hidden.
 *  - If the internal-insets reflection is unavailable the accessibility session falls back to the same
 *    Tight/Fullscreen strategy as the system overlay.
 */
class IslandOverlaySession(
    private val context: Context,
    scope: CoroutineScope,
    private val graph: AppGraph,
    private val windowType: Int,
    private val extraWindowFlags: Int = 0,
    private val allowTouchableRegion: Boolean = false,
    private val isSuspended: () -> Boolean = { false },
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    /**
     * Every coroutine launched by this session lives in its own child scope so [stop] cancels all of
     * them when the overlay service reconnects/rebuilds the session (no leaked collectors or timers).
     */
    private val sessionScope = CoroutineScope(SupervisorJob(scope.coroutineContext[Job]) + Dispatchers.Main.immediate)

    val coordinator = IslandCoordinator(sessionScope)
    val controller = IslandStageController(
        initialCompactWidthDp = IslandDimens.compactWidth(IdleItem()),
        initialExpandedHeightDp = IslandDimens.expandedHeight(IdleItem()),
        initialVisible = false,
    )

    /** Fullscreen/main view: everything except the steady compact pill (and also the pill while morphing). */
    private var composeView: ComposeView? = null
    private var viewOwner: OverlayViewOwner? = null
    /** Fixed Tight window for the steady compact pill (fallback when the touchable-region API is blocked). */
    private var compactView: ComposeView? = null
    private var compactOwner: OverlayViewOwner? = null
    private var compactParams: WindowManager.LayoutParams? = null
    private var compactAttached = false

    /** Live camera-hole calibration pill pinned to the real top of the screen while the settings sheet is open. */
    private var holePreviewView: ComposeView? = null
    private var holePreviewOwner: OverlayViewOwner? = null
    private var holePreviewAttached = false

    /**
     * Bumped every time the compact pill must unfold from the centre after the notification shade (or
     * hidden system bars) goes away. IslandStage observes it and runs the animation with its own Compose
     * Animatable/frame clock; each generation is claimed by exactly one stage composition.
     */
    private val shadeRevealGeneration = mutableIntStateOf(0)
    private var claimedShadeRevealGeneration = 0
    private var systemUiWasHidingIsland = false
    /** True when the island was really on stage right before the notification shade / hidden bars took it. */
    private var hiddenBySystemUiFromVisible = false

    private var currentParams: WindowManager.LayoutParams? = null
    private var currentMode: WindowMode? = null
    private var touchRegionInstalled = false
    private var windowAttached = false
    /** Hidden (compact window on stage), Passthrough (visible but touch-through) or Touchable (expanded). */
    private var mainMode: MainMode = MainMode.Hidden

    private val overlayConfig = mutableStateOf(OverlayConfig(screenWidthDp = 360f, topOffsetDp = 8f))

    private var charging = ChargingItem(percent = 50, isCharging = false)
    private var idle = IdleItem()
    /** Recorder tool (long-press drawer): real MediaRecorder session + its RecordingItem widget. */
    private var recordingItem: RecordingItem? = null
    private var recordingJob: Job? = null
    /** Stopwatch tool (long-press drawer): elapsed clock + its StopwatchItem widget. */
    private var stopwatchItem: StopwatchItem? = null
    private var stopwatchJob: Job? = null
    /** Keeps the flashlight widget visible from the drawer even if the auto pill switch is off. */
    private var flashlightToolPinned = false
    private var firstBatteryEvent = true
    private var receiverRegistered = false
    private var started = false
    private var appInForeground = false
    private var volumeHudJob: Job? = null
    private val batteryAlerts = BatteryAlertTracker()
    private var lastAppliedSettings: IslandSettings? = null
    private var lastVisualState: String? = null
    /** Countdown jobs of transient notifications (they release the stage after the configured TTL). */
    private val notificationHideJobs = HashMap<String, Job>()
    /** Per-app announcement cooldown (N2): suppresses repeated announcements of the same app. */
    private val notificationCooldown = NotificationCooldown()
    /** N3: true while a persisted snapshot is waiting for the initial source resync to settle. */
    private var recoveryPending = false
    /** Last snapshot written to [OverlayRecoveryStore] (key/order only, so payload ticks do not write). */
    private var lastPersistedRecovery: IslandRecoverySnapshot? = null
    /** Auto-release job of the current compact transient notice (battery, status, feedback). */
    private var noticeHideJob: Job? = null
    /**
     * Monotonic serial for the compact-pill entrance flourish. Bumped on every new message, incoming call
     * and charger connection so the main pill replays its per-pill entrance animation without needing the
     * old secondary alert pulse.
     */
    private var announceSerial = 0L
    /** Last entrance serial announced per notification package (kept across payload updates). */
    private val notificationNonces = HashMap<String, Long>()
    /**
     * Key of the pill that was in front when the user swiped the compact pill (Cycle) or promoted a stacked
     * mini-card (PromoteQueued); null = no user navigation in flight. Used to tell a deliberate swipe to
     * Tailscale Off apart from an automatic hand-over, so the user can always browse every active pill.
     */
    private var userPillNavigationFromKey: String? = null
    /**
     * True while Tailscale Off is in front because the user swiped/promoted it on purpose. In that case the
     * reconciler must NOT bounce back to charging/music/Idle: the pill stays visible until the user swipes
     * away or a newer event preempts it.
     */
    private var tailscaleOffChosenByUser = false
    /**
     * True while Idle is in front because the user swiped/promoted it on purpose (R60). The automatic
     * Idle fallback yields to charging when plugged, but a clock the user explicitly swiped to must stay
     * visible until they swipe away or a real event takes over.
     */
    private var idleChosenByUser = false
    /** Last Tailscale VPN state seen by the session, to detect a disconnected -> connected edge. */
    private var lastTailscaleConnected = false
    /**
     * True only after a real disconnected -> connected transition until Tailscale takes the front (or
     * yields). It replaces the old unconditional "connected Tailscale waiting" reconciler that bounced
     * the user back to Tailscale after every manual swipe to another pill / the clock.
     */
    private var pendingConnectedTailscalePromotion = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) handleBattery(intent)
        }
    }

    /**
     * Lockscreen pulses: "Locked" once when the phone is locked (never replayed when the screen is woken
     * while still locked), "Unlocked" once when the keyguard is dismissed / user present.
     */
    private var lockReceiverRegistered = false
    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> onKeyguardLocked("screen_off")
                Intent.ACTION_USER_PRESENT -> onKeyguardDismissed("user_present")
                Intent.ACTION_SCREEN_ON -> {
                    // Waking while still locked: the "Locked" pulse was already shown when the phone got
                    // locked (gate dedupes it). Just resync the touch-through state in case the keyguard
                    // changed while the screen was off. Waking unlocked (no secure keyguard) resyncs too.
                    Log.i(TAG, "screen_on keyguardLocked=${isKeyguardLockedNow()}")
                    if (isKeyguardLockedNow()) onKeyguardLocked("screen_on") else refreshVisibility()
                }
            }
        }
    }

    /** Monotonic serial so every lock / unlock pulse is a fresh notice (timer + animations replay). */
    private var lockPulseSerial = 0L
    /** Emits each lock/unlock transition once (SCREEN_OFF/SCREEN_ON, keyguard callback, USER_PRESENT). */
    private val lockPulseGate = LockPulseGate()
    /** Short window after a keyguard dismissal during which the island stays attached despite the system UI. */
    private var unlockBypassUntil = 0L

    private fun isKeyguardLockedNow(): Boolean = runCatching {
        (context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
    }.getOrDefault(false)

    private fun isInteractiveNow(): Boolean = runCatching {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive == true
    }.getOrDefault(true)

    /**
     * Called by [IslandAccessibilityService] when the keyguard starts showing (and on screen off): emits
     * the "Locked" pulse only once per lock, collapses any expanded card and makes the island
     * touch-through so the lock screen stays fully usable (pressing the pill cannot open cards).
     */
    fun onKeyguardLocked(source: String = "keyguard") {
        if (!started) return
        val emit = lockPulseGate.onLocked()
        Log.i(TAG, "keyguard locked source=$source emit=$emit keyguardLocked=${isKeyguardLockedNow()}")
        if (emit && graph.settings.value.lockPillsEnabled) {
            pulseLock(locked = true)
        }
        if (coordinator.state.value is IslandState.Expanded) {
            coordinator.send(IslandIntent.Collapse)
        }
        refreshVisibility()
    }

    /**
     * Called by [IslandAccessibilityService] the instant the keyguard stops being locked, and by
     * USER_PRESENT. USER_PRESENT is broadcast only after the unlock animation finishes (several
     * accessibility window updates later, when the keyguard window is still listed and would hide the
     * island), so firing the pulse on the keyguard dismissal keeps the "Unlocked" animation continuous;
     * the later USER_PRESENT is deduplicated by the gate. Also re-enables touch on the pill.
     */
    fun onKeyguardDismissed(source: String = "keyguard") {
        if (!started) return
        // Waking the screen can deliver a spurious USER_PRESENT or a transient "keyguard not showing"
        // reading while the phone is still locked. Never announce "Unlocked" while the keyguard is
        // actually locked (or, for accessibility callbacks, while the screen is off).
        if (isKeyguardLockedNow() || (source == "accessibility" && !isInteractiveNow())) {
            Log.i(TAG, "ignore unlock ($source): keyguard still locked or screen off")
            return
        }
        val emit = lockPulseGate.onUnlocked()
        Log.i(TAG, "keyguard dismissed source=$source emit=$emit keyguardLocked=${isKeyguardLockedNow()}")
        if (graph.settings.value.lockPillsEnabled) {
            unlockBypassUntil = SystemClock.uptimeMillis() + 800L
            if (emit) pulseLock(locked = false)
        }
        refreshVisibility()
    }

    /**
     * Lock/unlock pulses are status pulses: no text — the animated padlock on the left wing and the
     * animated tick on the right wing (icon + tick, one on each side of the hole). Each emission carries
     * a serial so its hold timer and animations always replay fresh.
     */
    private fun pulseLock(locked: Boolean) {
        Log.i(TAG, "pulseLock locked=$locked")
        // Phase 2: lock/unlock is a compact transient notice pill (no secondary alert state).
        lockPulseSerial++
        emitNotice(
            IslandAlert(
                title = "",
                icon = if (locked) AlertIcon.Lock else AlertIcon.Unlock,
                accent = if (locked) 0xFF9AD7FF else 0xFFA9E8C6,
                holdMs = 1_600L,
                status = true,
                active = true,
            )
        )
    }

    /**
     * System state change → compact status pulse (icon + animated tick, no text).
     * On/connected states use their themed colour; off/disconnected states keep the same layout with a
     * muted slate accent so the change is still obvious at a glance.
     */
    private var lastPulseStatus: SystemStatus? = null
    private var lastPulseStatusAt = 0L

    private fun pulseStatus(status: SystemStatus, on: Boolean) {
        // Master switch + per-status checkbox: an unchecked status (p. ej. GPS, Wi-Fi, USB…) never pulses.
        if (!PillPolicy.statusPulseEnabled(status, graph.settings.value)) return
        val now = android.os.SystemClock.uptimeMillis()
        Log.i(TAG, "pulseStatus $status on=$on")
        // Many phones switch the ringer to silent/vibrate as a side effect of DND: do not let that
        // follow-up pulse overwrite (or flicker after) the DND pulse that explains what really happened.
        val ringerChange = status == SystemStatus.Silent || status == SystemStatus.Vibrate
        if (ringerChange && lastPulseStatus == SystemStatus.Dnd && now - lastPulseStatusAt < 900L) return
        lastPulseStatus = status
        lastPulseStatusAt = now
        val (iconOn, iconOff, accentOn) = when (status) {
            SystemStatus.Wifi -> Triple(AlertIcon.Wifi, AlertIcon.WifiOff, 0xFF7FE3F0)
            SystemStatus.Headphones -> Triple(AlertIcon.Headphones, AlertIcon.HeadphonesOff, 0xFFC7B8FF)
            SystemStatus.Bluetooth -> Triple(AlertIcon.Bluetooth, AlertIcon.BluetoothOff, 0xFF8FC7FF)
            SystemStatus.Airplane -> Triple(AlertIcon.Airplane, AlertIcon.AirplaneOff, 0xFFFFC26B)
            SystemStatus.Dnd -> Triple(AlertIcon.Dnd, AlertIcon.DndOff, 0xFFFFB3D1)
            SystemStatus.Location -> Triple(AlertIcon.Location, AlertIcon.LocationOff, 0xFFA9E8C6)
            SystemStatus.Usb -> Triple(AlertIcon.Usb, AlertIcon.UsbOff, 0xFF7FE3F0)
            SystemStatus.Hotspot -> Triple(AlertIcon.Hotspot, AlertIcon.HotspotOff, 0xFFFFC26B)
            SystemStatus.Nfc -> Triple(AlertIcon.Nfc, AlertIcon.NfcOff, 0xFFC7B8FF)
            SystemStatus.PowerSave -> Triple(AlertIcon.PowerSave, AlertIcon.PowerSaveOff, 0xFFA9E8C6)
            SystemStatus.Silent -> Triple(AlertIcon.Silent, AlertIcon.Silent, 0xFFC7B8FF)
            SystemStatus.Vibrate -> Triple(AlertIcon.Vibrate, AlertIcon.Vibrate, 0xFF7FE3F0)
            SystemStatus.MobileData -> Triple(AlertIcon.MobileData, AlertIcon.MobileDataOff, 0xFF8FC7FF)
        }
        emitNotice(
            IslandAlert(
                title = "",
                icon = if (on) iconOn else iconOff,
                accent = if (on) accentOn else STATUS_OFF_ACCENT,
                holdMs = 1_500L,
                status = true,
                active = on,
            )
        )
    }

    /**
     * Phase 2: compact transient notice pill replacing the old secondary alert pulse. It takes the front
     * over charging/music/notifications (never over calls or navigation), is visible but not expandable,
     * and auto-releases after [IslandAlert.holdMs]. A new notice updates the same key in place and replays
     * its tick/entrance through the serial.
     */
    private fun emitNotice(alert: IslandAlert) {
        val nonce = ++announceSerial
        val item = NoticeItem(
            alert = alert.copy(serial = nonce),
            entranceNonce = nonce,
        )
        showLive(item)
        scheduleNoticeHide(item)
    }

    private fun scheduleNoticeHide(item: NoticeItem) {
        noticeHideJob?.cancel()
        noticeHideJob = sessionScope.launch {
            delay(item.alert.holdMs.coerceAtLeast(600L))
            if (stateHasKey(coordinator.state.value, item.key)) {
                coordinator.send(IslandIntent.Remove(item.key))
            }
        }
    }

    private val callbacks = IslandCallbacks(
        onTogglePlay = { graph.mediaTogglePlayPause() },
        onSeek = { fraction ->
            val item = coordinator.state.value.displayItem as? MusicItem
            if (item != null && item.durationMs > 0L) {
                val target = com.floatingisland.app.events.MediaSessionPolicy.seekTargetMs(fraction, item.durationMs)
                Log.i(TAG, "media seek fraction=$fraction target=${target}ms duration=${item.durationMs}ms")
                // Optimistic position so the bar and time labels jump immediately; the media source
                // confirms it when the app reports the new playhead (or reverts on timeout).
                updateActive<MusicItem> { it.copy(positionMs = target) }
                graph.mediaSeekTo(target)
            } else if (item != null) {
                Log.i(TAG, "media seek ignored: unknown duration (${item.durationMs}ms)")
            }
        },
        onSkipNext = { graph.mediaSkipNext() },
        onSkipPrevious = { graph.mediaSkipPrevious() },
        onShuffleToggle = { graph.mediaToggleShuffle() },
        onRepeatToggle = { graph.mediaCycleRepeat() },
        onBrightness = { fraction -> graph.setTorchBrightness(fraction) },
        onPowerToggle = {
            if (!graph.toggleTorch()) {
                emitNotice(IslandAlert("Linterna no disponible", AlertIcon.Info, 0xFF9AD7FF, 1_800L))
            }
        },
        onQuickAction = { id -> QuickActions.handle(context, graph, id) },
        onAppLaunch = { id ->
            if (!QuickActions.launchShortcut(context, id)) {
                emitNotice(IslandAlert("App no encontrada", AlertIcon.Info, 0xFF9AD7FF, 1_500L))
            }
        },
        onToggleRecording = { toggleRecordingTool() },
        onToggleStopwatch = { toggleStopwatchTool() },
        onResetStopwatch = { resetStopwatchTool() },
        onToggleTimer = { updateActive<TimerItem> { it.copy(isRunning = !it.isRunning) } },
        onResetTimer = { updateActive<TimerItem> { it.copy(remainingMs = it.totalMs, isRunning = false) } },
        onTransferTogglePause = { updateActive<TransferItem> { it.copy(paused = !it.paused) } },
        onTransferCancel = {
            val active = coordinator.state.value.displayItem
            if (active is TransferItem) coordinator.send(IslandIntent.Remove(active.key))
        },
        onNoteToggle = { index ->
            updateActive<NotesItem> { item ->
                item.copy(entries = item.entries.mapIndexed { i, entry -> if (i == index) entry.copy(done = !entry.done) else entry })
            }
        },
        onNotificationReply = { coordinator.send(IslandIntent.DismissActive) },
        onNotificationReplyAction = { actionId ->
            val active = coordinator.state.value.displayItem
            if (active is NotificationItem) {
                ReplySurface.open(
                    context = context,
                    packageName = active.key.removePrefix("notification:"),
                    actionId = actionId,
                    sender = active.sender,
                    message = active.message,
                    appLabel = active.appLabel,
                )
            }
        },
        onNotificationRead = { coordinator.send(IslandIntent.DismissActive) },
        onNotificationAction = { actionId ->
            val active = coordinator.state.value.displayItem
            if (active is NotificationItem) {
                graph.performNotificationAction(active.key.removePrefix("notification:"), actionId)
            }
        },
        onStopRecording = { stopRecordingTool() },
        onVolumeChange = { fraction ->
            coordinator.send(IslandIntent.Update(graph.setVolumeLevel(fraction)))
        },
        onVolumeMuteToggle = {
            coordinator.send(IslandIntent.Update(graph.toggleVolumeMute()))
        },
        onOpenWeather = {
            if (!graph.openWeatherApp()) {
                emitNotice(IslandAlert("No hay app del tiempo", AlertIcon.Info, 0xFF9AD7FF, 1_800L))
            }
        },
        onCallAnswer = {
            val active = coordinator.state.value.displayItem as? CallItem
            if (!graph.answerCall(active?.key ?: "call")) {
                emitNotice(IslandAlert("No se pudo responder", AlertIcon.Info, 0xFFFF8E86, 1_800L))
            }
        },
        onCallHangUp = {
            val active = coordinator.state.value.displayItem as? CallItem
            if (!graph.endCall(active?.key ?: "call")) {
                emitNotice(IslandAlert("No se pudo colgar", AlertIcon.Info, 0xFFFF8E86, 1_800L))
            }
        },
        onCallMuteToggle = {
            val active = coordinator.state.value.displayItem as? CallItem
            graph.toggleCallMute(active?.key ?: "call")
        },
        onTailscaleToggle = {
            val ts = graph.tailscale.value
            // While the loading transition is pending, repeated taps are ignored (no duplicate broadcasts).
            if (ts.pending == null) {
                val ok = if (ts.connected) graph.disconnectTailscale() else graph.connectTailscale()
                if (!ok) {
                    emitNotice(IslandAlert("Tailscale no disponible", AlertIcon.Info, 0xFF9AD7FF, 1_800L))
                }
            }
        },
        onTailscaleOpen = {
            if (!graph.openTailscale()) {
                emitNotice(IslandAlert("Tailscale no encontrada", AlertIcon.Info, 0xFF9AD7FF, 1_800L))
            }
        },
        onDrawerEntry = { id -> handleDrawerEntry(id) },
        onDismissCard = {
            val active = coordinator.state.value.displayItem
            when (active) {
                is IdleItem -> coordinator.send(IslandIntent.Collapse)
                is StopwatchItem -> {
                    stopwatchItem = null
                    stopwatchJob?.cancel()
                    stopwatchJob = null
                    coordinator.send(IslandIntent.DismissActive)
                }
                is RecordingItem -> stopRecordingTool()
                else -> coordinator.send(IslandIntent.DismissActive)
            }
        },
        onLongPress = { openAppDrawer() },
    )

    // ------------------------------------------------------------------------------ long-press app drawer

    /** Opens the app drawer as an expanded card, keeping the current pill in the queue for when it closes. */
    private fun openAppDrawer() {
        val entries = AppDrawerRepository.entriesForSelection(context, graph.settings.value.normalizedAppDrawerEntries)
        val drawer = AppDrawerItem(entries = entries)
        val wasExpanded = coordinator.state.value is IslandState.Expanded
        // Keep the current card/pill queued (also when replacing another expanded card) so closing the
        // drawer always returns to whatever was on stage before.
        coordinator.send(IslandIntent.FocusKeeping(drawer))
        if (!wasExpanded) coordinator.send(IslandIntent.Tap)
    }

    private fun handleDrawerEntry(id: String) {
        when {
            id == AppDrawer.toolId(AppDrawerTool.Flashlight) -> openFlashlightFromDrawer()
            id == AppDrawer.toolId(AppDrawerTool.Recorder) -> openRecorderFromDrawer()
            id == AppDrawer.toolId(AppDrawerTool.Stopwatch) -> openStopwatchFromDrawer()
            id.startsWith(AppDrawer.APP_PREFIX) -> {
                val packageName = id.removePrefix(AppDrawer.APP_PREFIX)
                if (AppDrawerRepository.launchApp(context, packageName)) {
                    coordinator.send(IslandIntent.DismissActive)
                } else {
                    dismissDrawerWithNotice("No se pudo abrir la app", 0xFF9AD7FF, 1_800L)
                }
            }
        }
    }

    private fun dismissDrawerWithNotice(title: String, accent: Long, holdMs: Long) {
        coordinator.send(IslandIntent.DismissActive)
        // Let the drawer's exit transition settle back onto the previous pill before the notice takes
        // the front, so the queued pill is preserved behind it.
        sessionScope.launch {
            delay(450L)
            if (started) emitNotice(IslandAlert(title, AlertIcon.Info, accent, holdMs))
        }
    }

    private fun openFlashlightFromDrawer() {
        val status = graph.status.value
        val ok = if (status.torchOn) true else graph.toggleTorch()
        val now = graph.status.value
        if (!ok || !now.torchOn) {
            dismissDrawerWithNotice("Linterna no disponible", 0xFF9AD7FF, 1_800L)
            return
        }
        flashlightToolPinned = true
        val item = FlashlightItem(
            key = "flashlight",
            brightness = now.torchBrightness.coerceIn(0.05f, 1f),
            isOn = true,
            brightnessAdjustable = now.torchBrightnessSupported,
        )
        // FocusKeeping keeps the open AppDrawerItem at the front of the queue so closing the tool
        // (back/outside/turn off/stop) returns to the drawer instead of the underlying pill.
        coordinator.send(IslandIntent.FocusKeeping(item))
    }

    private fun openRecorderFromDrawer() {
        val existing = recordingItem ?: (itemInState(coordinator.state.value, "recording") as? RecordingItem)
        if (existing != null) {
            recordingItem = existing
            coordinator.send(IslandIntent.FocusKeeping(existing))
            startRecordingTicker()
            return
        }
        if (!graph.hasMicPermission()) {
            dismissDrawerWithNotice("Permiso de micrófono requerido", 0xFF9AD7FF, 2_000L)
            return
        }
        if (!graph.startRecording()) {
            dismissDrawerWithNotice("No se pudo iniciar la grabación", 0xFFFF8E86, 2_000L)
            return
        }
        val item = RecordingItem(key = "recording", elapsedMs = 0L, isPaused = false)
        recordingItem = item
        coordinator.send(IslandIntent.FocusKeeping(item))
        startRecordingTicker()
    }

    private fun stopRecordingTool() {
        recordingJob?.cancel()
        recordingJob = null
        val file = graph.stopRecording()
        recordingItem = null
        closeItem("recording")
        if (file != null) {
            sessionScope.launch {
                delay(450L)
                if (started) {
                    emitNotice(IslandAlert("Grabación guardada", AlertIcon.Check, 0xFFA9E8C6, 1_800L))
                }
            }
        }
    }

    private fun toggleRecordingTool() {
        val current = recordingItem
        if (current == null) {
            updateActive<RecordingItem> { it.copy(isPaused = !it.isPaused) }
            return
        }
        val pause = !current.isPaused
        val ok = if (pause) graph.pauseRecording() else graph.resumeRecording()
        if (!ok) return
        val next = current.copy(isPaused = pause)
        recordingItem = next
        coordinator.send(IslandIntent.Update(next))
    }

    private fun startRecordingTicker() {
        if (recordingJob?.isActive == true) return
        recordingJob = sessionScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = recordingItem ?: break
                if (current.isPaused) continue
                val next = current.copy(elapsedMs = current.elapsedMs + 1_000L)
                recordingItem = next
                if (stateHasKey(coordinator.state.value, next.key)) {
                    coordinator.send(IslandIntent.Update(next))
                }
            }
            recordingJob = null
        }
    }

    private fun openStopwatchFromDrawer() {
        val existing = stopwatchItem ?: (itemInState(coordinator.state.value, "stopwatch") as? StopwatchItem)
        if (existing != null) {
            stopwatchItem = existing
            coordinator.send(IslandIntent.FocusKeeping(existing))
            startStopwatchTicker()
            return
        }
        val item = StopwatchItem(key = "stopwatch", elapsedMs = 0L, isRunning = true)
        stopwatchItem = item
        coordinator.send(IslandIntent.FocusKeeping(item))
        startStopwatchTicker()
    }

    private fun toggleStopwatchTool() {
        val current = stopwatchItem ?: (coordinator.state.value.displayItem as? StopwatchItem) ?: return
        val next = current.copy(isRunning = !current.isRunning)
        stopwatchItem = next
        coordinator.send(IslandIntent.Update(next))
    }

    private fun resetStopwatchTool() {
        val current = stopwatchItem ?: (coordinator.state.value.displayItem as? StopwatchItem) ?: return
        val next = current.copy(elapsedMs = 0L, isRunning = false)
        stopwatchItem = next
        coordinator.send(IslandIntent.Update(next))
    }

    private fun startStopwatchTicker() {
        if (stopwatchJob?.isActive == true) return
        stopwatchJob = sessionScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = stopwatchItem ?: break
                if (!current.isRunning) continue
                val next = current.copy(elapsedMs = current.elapsedMs + 1_000L)
                stopwatchItem = next
                if (stateHasKey(coordinator.state.value, next.key)) {
                    coordinator.send(IslandIntent.Update(next))
                }
            }
            stopwatchJob = null
        }
    }

    private fun itemInState(state: IslandState, key: String): IslandItem? = when (state) {
        IslandState.Hidden -> null
        is IslandState.Compact ->
            if (state.active.key == key) state.active else state.queue.firstOrNull { it.key == key }
        is IslandState.Expanded ->
            if (state.active.key == key) state.active else state.queue.firstOrNull { it.key == key }
        is IslandState.Alert ->
            if (state.previous?.key == key) state.previous else state.queue.firstOrNull { it.key == key }
        is IslandState.Dismissing ->
            if (state.active?.key == key) state.active
            else if (state.nextActive?.key == key) state.nextActive
            else state.queue.firstOrNull { it.key == key }
    }

    /** Closes an expanded card smoothly (promoting the queue) or removes a queued/compact item. */
    private fun closeItem(key: String) {
        val state = coordinator.state.value
        if (state is IslandState.Expanded && state.active.key == key) {
            coordinator.send(IslandIntent.DismissActive)
        } else {
            coordinator.send(IslandIntent.Remove(key))
        }
    }

    fun start() {
        if (started) return
        started = true
        lockPulseGate.reset()
        userPillNavigationFromKey = null
        tailscaleOffChosenByUser = false
        idleChosenByUser = false
        recordingJob?.cancel()
        stopwatchJob?.cancel()
        recordingJob = null
        stopwatchJob = null
        recordingItem = null
        stopwatchItem = null
        flashlightToolPinned = false
        lastTailscaleConnected = false
        pendingConnectedTailscalePromotion = false
        notificationCooldown.clear()
        recoveryPending = false
        lastPersistedRecovery = null

        // N3: load a fresh snapshot from the previous process/session before any state is persisted, so
        // the resynced sources can be reordered once they have re-populated the stage.
        val storedRecovery = OverlayRecoveryStore.load(context)
        val restoredRecovery = storedRecovery?.takeIf {
            IslandRecovery.isFresh(it.savedAtMs, System.currentTimeMillis())
        }
        if (storedRecovery != null && restoredRecovery == null) {
            Log.i(TAG, "recovery snapshot stale -> discarded")
            OverlayRecoveryStore.clear(context)
        }
        recoveryPending = restoredRecovery != null

        applySettings(graph.settings.value)
        sessionScope.launch { graph.settings.collect { settings -> applySettings(settings) } }

        refreshConfig()
        createOverlayView()
        appInForeground = OverlayState.appVisible.value

        sessionScope.launch {
            coordinator.state.collect { state ->
                // Locked screen: an expanded card must never stay on the lock screen (e.g. the phone is
                // locked while a card was open, or a gesture raced the keyguard). Collapse it back.
                if (state is IslandState.Expanded && isKeyguardLockedNow()) {
                    Log.i(TAG, "keyguard locked with expanded card -> collapse")
                    coordinator.send(IslandIntent.Collapse)
                }
                // Light structural log (only when stage content/queue changes, not on payload ticks) so the
                // real overlay behaviour can be verified from adb/logcat without guessing from pixels.
                fun labelOf(item: IslandItem): String =
                    if (item is TailscaleItem) {
                        val state = when {
                            item.pending == com.floatingisland.core.model.TailscaleTransition.Connecting -> "connecting"
                            item.pending == com.floatingisland.core.model.TailscaleTransition.Disconnecting -> "disconnecting"
                            item.connected -> "on"
                            else -> "off"
                        }
                        "tailscale($state)"
                    } else item.key
                val visual = when (state) {
                    IslandState.Hidden -> "Hidden"
                    is IslandState.Compact -> "Compact(active=${labelOf(state.active)}, queue=[${state.queue.joinToString(",") { labelOf(it) }}])"
                    is IslandState.Expanded -> "Expanded(active=${labelOf(state.active)}, queue=[${state.queue.joinToString(",") { labelOf(it) }}])"
                    is IslandState.Alert -> "Alert(${state.alert.title}, previous=${state.previous?.key})"
                    is IslandState.Dismissing -> "Dismissing(target=${state.target}, active=${state.active?.key}, next=${state.nextActive?.key})"
                }
                if (visual != lastVisualState) {
                    lastVisualState = visual
                    Log.i(TAG, "state $visual")
                }
                if (state is IslandState.Compact && state.active is IdleItem) updateIdleClock()
                // Tailscale vs. Idle + user browsing (R35/R36): a disconnected Tailscale control is never
                // the automatic "topmost" pill, but it is still one of the active pills and MUST be viewable
                // by swiping the pill sideways (or promoting it from the stack) even when charging, music or
                // notifications are active:
                //  - A user swipe/promotion that lands on Tailscale Off pins it on stage until the user
                //    swipes away or a newer event preempts it (no bounce back to the previous pill).
                //  - Automatic hand-overs (disconnect while connected, a transient pill expiring…) still
                //    yield Tailscale Off to the best queued pill or to Idle when the Idle pill is enabled.
                //  - A connected Tailscale that becomes the best queued item is promoted (e.g. the user
                //    turned the VPN on from Quick Settings while Idle was in front).
                val frontItem: IslandItem? = when (state) {
                    IslandState.Hidden -> null
                    is IslandState.Compact -> state.active
                    is IslandState.Expanded -> state.active
                    is IslandState.Alert -> state.previous
                    is IslandState.Dismissing -> state.nextActive ?: state.active
                }
                val tailscaleOffInFront = frontItem is TailscaleItem && !frontItem.effectiveConnected
                val idleInFront = frontItem is IdleItem
                val navigationFrom = userPillNavigationFromKey
                if (navigationFrom != null && frontItem?.key != navigationFrom) {
                    // The gesture that was in flight has landed: remember whether it chose Tailscale Off
                    // or the resting clock.
                    userPillNavigationFromKey = null
                    tailscaleOffChosenByUser = tailscaleOffInFront
                    idleChosenByUser = idleInFront
                }
                if (!tailscaleOffInFront) tailscaleOffChosenByUser = false
                if (!idleInFront) idleChosenByUser = false
                if (state is IslandState.Compact) {
                    val active = state.active
                    val firstQueued = state.queue.firstOrNull()
                    // R56: promote a connected Tailscale only on the real disconnected -> connected edge
                    // (while it is waiting behind a higher-priority call/navigation), never again after
                    // the user deliberately swiped to another pill or to the clock.
                    if (pendingConnectedTailscalePromotion) {
                        val queuedConnected = firstQueued is TailscaleItem && firstQueued.connected
                        when {
                            active is TailscaleItem -> pendingConnectedTailscalePromotion = false
                            queuedConnected && firstQueued is TailscaleItem &&
                                coordinator.pillOrder.rankOf(firstQueued) < coordinator.pillOrder.rankOf(active) -> {
                                coordinator.send(IslandIntent.FocusKeeping(firstQueued))
                            }
                            !queuedConnected -> pendingConnectedTailscalePromotion = false
                            // Connected Tailscale is queued behind a call/navigation: keep the pending
                            // promotion until the reducer hands the front over when that item ends.
                        }
                    }
                    if (active is TailscaleItem) {
                        // User-chosen Tailscale Off stays while there is another queued pill to browse back
                        // to (swipe case); automatic Tailscale Off always yields, and a user-chosen one
                        // falls back to Idle if its queue emptied. Shared pure policy (see PresencePolicy).
                        val handover = PresencePolicy.tailscaleHandover(
                            active = active,
                            firstQueued = firstQueued,
                            idlePillEnabled = graph.settings.value.idlePillEnabled,
                            chosenByUser = tailscaleOffChosenByUser,
                        )
                        if (handover === idle) coordinator.send(IslandIntent.FocusKeeping(idle))
                        else if (handover != null) coordinator.send(IslandIntent.FocusKeeping(handover))
                    }
                }
                // Idle fallback / "hidden when nothing happens" mode:
                //  - the charging pill persists while plugged in even if the Idle pill is in front (with
                //    Tailscale Off or any other pill waiting in the queue);
                //  - otherwise the Idle pill stays if idlePillEnabled, or the island hands over to the next
                //    queued pill / hides completely until a real event arrives.
                if (state is IslandState.Compact && state.active is IdleItem) {
                    val s = graph.settings.value
                    val firstQueued = state.queue.firstOrNull()
                    when {
                        // Automatic Idle still yields to charging while plugged, but a clock the user
                        // explicitly swiped to stays in front (R60). With a custom free order (N16) the
                        // user's ranking wins: Idle above Charging keeps the resting pill in front.
                        s.pillChargingEnabled && charging.isCharging && !idleChosenByUser &&
                            (coordinator.pillOrder.isDefault ||
                                coordinator.pillOrder.rankOf(charging) < coordinator.pillOrder.rankOf(state.active)) ->
                            coordinator.send(IslandIntent.Show(charging))
                        !s.idlePillEnabled -> {
                            if (firstQueued != null) coordinator.send(IslandIntent.FocusKeeping(firstQueued))
                            else coordinator.send(IslandIntent.Hide)
                        }
                    }
                }
                // N12 volume HUD: stays open while the card is expanded; when collapsed back to the pill it
                // hides after the HUD hold (unless an interaction already scheduled that hide).
                when {
                    state is IslandState.Expanded && state.active is VolumeItem -> volumeHudJob?.cancel()
                    state is IslandState.Compact && state.active is VolumeItem && volumeHudJob?.isActive != true ->
                        scheduleVolumeHide(VOLUME_HUD_HOLD_MS)
                }
                if (touchRegionInstalled) {
                    // Ask ViewRootImpl to recompute internal insets with the new touchable region.
                    if (isEffectivelyHidden()) hideOverlayWindow() else showOverlayWindow()
                    composeView?.requestLayout()
                    composeView?.invalidate()
                } else {
                    // Always reconcile: a lock/unlock pulse may be shown while the system UI says "hide"
                    // and must detach the moment the pulse ends (applyOverlayWindows hides when needed).
                    applyOverlayWindows()
                }
            }
        }
        sessionScope.launch {
            OverlayState.appVisible.collect { visible ->
                val returnedToForeground = visible && !appInForeground
                appInForeground = visible
                // N2/N8: when Luma comes back to the foreground, drop any notification pill/queue that was
                // left over (and cancel its TTL timers) so nothing stale pops up when leaving the app.
                if (returnedToForeground) removeAllNotificationItems("foreground")
                refreshVisibility()
            }
        }
        sessionScope.launch {
            // The inline reply activity asks the overlay to step aside while it is on screen.
            OverlayState.replySurface.collect { refreshVisibility() }
        }
        sessionScope.launch {
            // Live camera-hole calibration: a real compact pill pinned at the top (over the status bar and
            // the physical camera cutout) while the settings sheet is open and our app is in front.
            combine(OverlayState.holePreview, OverlayState.appVisible) { preview, visible -> preview && visible }
                .collect { show -> applyHolePreview(show) }
        }
        sessionScope.launch {
            // Notification shade open or status bar hidden (immersive / fullscreen games): hide the island
            // until the shade closes / the status bar is back. When it comes back as the compact pill, it
            // unfolds from the centre (front camera) to both sides instead of popping in instantly.
            OverlayState.systemUi.collect { ui ->
                val wasHiding = systemUiWasHidingIsland
                systemUiWasHidingIsland = ui.hideIsland
                if (ui.hideIsland) {
                    // Remember whether the island was actually visible when the shade took it away (not
                    // when our own app, the reply sheet or a stopped overlay was already hiding it).
                    hiddenBySystemUiFromVisible = wasHiding || (
                        !appInForeground && !OverlayState.replySurface.value && !isSuspended() &&
                            coordinator.state.value !is IslandState.Hidden
                        )
                } else if (wasHiding && hiddenBySystemUiFromVisible) {
                    hiddenBySystemUiFromVisible = false
                    val st = coordinator.state.value
                    if (!isEffectivelyHidden() && st is IslandState.Compact && st.active !is NoticeItem) {
                        triggerShadeReveal()
                    }
                }
                refreshVisibility()
            }
        }
        sessionScope.launch {
            // Align the tick to the minute boundary and skip while the island is hidden or the screen
            // is locked: no 15 s wakeups and no redundant copies/updates of the resting clock.
            while (isActive) {
                val now = System.currentTimeMillis()
                val nextMinuteDelay = (60_000L - (now % 60_000L) + 50L).coerceAtLeast(1_000L)
                delay(nextMinuteDelay)
                val state = coordinator.state.value
                if (state !is IslandState.Hidden && !isKeyguardLockedNow()) updateIdleClock()
            }
        }
        sessionScope.launch { graph.events.collect { event -> handleRealEvent(event) } }
        sessionScope.launch {
            // N3: persist only the pill selection/queue order (snapshotOf ignores payload ticks, so a
            // playing song or a call timer never writes on every tick). Gated while recovery is pending
            // so the initial Hidden state does not overwrite the snapshot before it is applied.
            coordinator.state.collect { state ->
                if (!recoveryPending) persistRecoverySnapshot(state)
            }
        }
        graph.resync()
        if (restoredRecovery != null) {
            val snapshot = restoredRecovery.snapshot
            Log.i(TAG, "recovery pending active=${snapshot.activeKey} queue=[${snapshot.queueKeys.joinToString(",")}]")
            sessionScope.launch {
                delay(RECOVERY_SETTLE_MS)
                val deadline = SystemClock.elapsedRealtime() + RECOVERY_WAIT_MS
                while (coordinator.state.value is IslandState.Hidden && SystemClock.elapsedRealtime() < deadline) {
                    delay(RECOVERY_POLL_MS)
                }
                coordinator.send(IslandIntent.Restore(snapshot.activeKey, snapshot.queueKeys))
                Log.i(TAG, "recovery restore active=${snapshot.activeKey} queue=[${snapshot.queueKeys.joinToString(",")}]")
                delay(RECOVERY_APPLY_MS)
                recoveryPending = false
                persistRecoverySnapshot(coordinator.state.value)
                Log.i(TAG, "recovery settled")
            }
        }
        registerBatteryReceiverIfNeeded()
        registerLockReceiverIfNeeded()
        refreshVisibility()
    }

    fun stop() {
        if (!started) return
        started = false
        notificationHideJobs.values.forEach { it.cancel() }
        notificationHideJobs.clear()
        recordingJob?.cancel()
        recordingJob = null
        stopwatchJob?.cancel()
        stopwatchJob = null
        graph.releaseRecorder()
        recordingItem = null
        stopwatchItem = null
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(batteryReceiver) }
            receiverRegistered = false
        }
        if (lockReceiverRegistered) {
            runCatching { context.unregisterReceiver(lockReceiver) }
            lockReceiverRegistered = false
        }
        removeWindowPermanently()
        composeView = null
        viewOwner?.destroy()
        viewOwner = null
        compactView = null
        compactOwner?.destroy()
        compactOwner = null
        compactParams = null
        compactAttached = false
        detachHolePreview()
        holePreviewView = null
        holePreviewOwner?.destroy()
        holePreviewOwner = null
        shadeRevealGeneration.intValue = 0
        claimedShadeRevealGeneration = 0
        systemUiWasHidingIsland = false
        hiddenBySystemUiFromVisible = false
        touchRegionInstalled = false
        sessionScope.cancel()
    }

    /**
     * Deploys the compact pill from the centre (where the front camera / cutout is) to both sides when it
     * comes back after the notification shade or hidden system bars go away. Only bumps a generation
     * counter: IslandStage runs the animation with its own Compose Animatable (frame clock) and reads it
     * only inside its shell graphicsLayer (layer phase, zero recomposition / relayout per frame).
     */
    private fun triggerShadeReveal() {
        Log.i(TAG, "shade reveal: unfolding compact pill from the centre")
        shadeRevealGeneration.intValue += 1
    }

    /** True exactly once per reveal generation (the first stage composition that sees it animates). */
    private fun claimShadeReveal(generation: Int): Boolean {
        if (generation == 0 || generation == claimedShadeRevealGeneration) return false
        claimedShadeRevealGeneration = generation
        return true
    }

    /** Called when the accessibility overlay toggle or [OverlayState.appVisible] changes. */
    fun refreshVisibility() {
        if (!started) return
        if (touchRegionInstalled) {
            if (isEffectivelyHidden()) hideOverlayWindow() else showOverlayWindow()
        } else {
            applyOverlayWindows()
        }
    }

    /** Called by services on configuration changes (rotation, folding, display size). */
    fun onConfigurationChanged() {
        if (!started) return
        refreshConfig()
        if (touchRegionInstalled) {
            composeView?.requestLayout()
            composeView?.invalidate()
        } else {
            detachCompactWindow()
            detachMainWindow()
            compactParams = null
            if (!isEffectivelyHidden()) applyOverlayWindows()
        }
    }

    // --------------------------------------------------------------------------------------------- settings / events

    private fun applySettings(settings: IslandSettings) {
        val previous = lastAppliedSettings
        lastAppliedSettings = settings
        // Keep the cutout-anchored top offset in sync with the calibrated hole height / position.
        refreshConfig()
        // N16: free pill order (default = original recommended order).
        coordinator.pillOrder = settings.normalizedPillOrder
        controller.motionSpeed = settings.normalizedSpeed
        coordinator.autoCollapseEnabled = settings.autoCollapseEnabled
        coordinator.autoCollapseMsOverride = if (settings.autoCollapseEnabled) settings.autoCollapseMs else 0L
        pruneDisabled(settings)
        // N2: DND or a freshly enabled "Respect Do Not Disturb" switch clears notification pills at once.
        if (settings.respectDndEnabled && graph.isDndActive()) removeAllNotificationItems("dnd-rule")
        // N16: reorder the pills currently on stage/queue when the user changes the free order.
        if (previous != null && previous.normalizedPillOrder != settings.normalizedPillOrder) {
            reorderStageForPillOrder(settings.normalizedPillOrder)
        }
        if (previous != null && featureFlagsChanged(previous, settings)) {
            if (settings.pillChargingEnabled && charging.isCharging) {
                val state = coordinator.state.value
                val chargingPresent = when (state) {
                    is IslandState.Compact -> state.active is ChargingItem || state.queue.any { it.key == charging.key }
                    is IslandState.Expanded -> state.active is ChargingItem || state.queue.any { it.key == charging.key }
                    is IslandState.Alert -> state.previous?.key == charging.key || state.queue.any { it.key == charging.key }
                    is IslandState.Dismissing ->
                        state.active?.key == charging.key || state.nextActive?.key == charging.key || state.queue.any { it.key == charging.key }
                    IslandState.Hidden -> false
                }
                // Toggling the charging pill back on while plugged brings it back right away (respecting
                // priority: charging is queued behind an active call/notification-like item).
                if (!chargingPresent) coordinator.send(IslandIntent.Show(charging))
            }
            // Re-emit active real sources so toggling a pill back on brings its card back immediately.
            graph.resync()
        }
        // "Hidden when idle" preference: hides the idle pill immediately, or restores it when re-enabled.
        // Tailscale Off (queued behind Idle while the resting pill is on) becomes the resting pill when
        // Idle is turned off, and yields back to Idle the moment Idle is turned on again.
        if (previous != null && previous.idlePillEnabled != settings.idlePillEnabled) {
            val st = coordinator.state.value
            if (!settings.idlePillEnabled) {
                if (st is IslandState.Compact && st.active is IdleItem) {
                    val next = st.queue.firstOrNull()
                    if (next != null) coordinator.send(IslandIntent.FocusKeeping(next))
                    else coordinator.send(IslandIntent.Hide)
                }
            } else {
                when {
                    st is IslandState.Hidden && !isEffectivelyHidden() -> coordinator.send(IslandIntent.Focus(idle))
                    st is IslandState.Compact -> {
                        val active = st.active
                        if (active is TailscaleItem && !active.effectiveConnected) coordinator.send(IslandIntent.FocusKeeping(idle))
                    }
                }
            }
        }
        if (previous != null) {
            // N16: add/remove/update the optional simultaneous Idle widgets (Clock / Weather) alongside
            // the main Idle pill. Skipped on the initial applySettings (the sticky battery seeds Idle).
            syncIdleExtras(settings, showNew = true)
        }
        if (touchRegionInstalled) {
            composeView?.requestLayout()
        } else {
            // Compact window bounds/position depend on the calibrated hole and the movement arrows:
            // always rebuild the cached params (even while the overlay is hidden behind our app) so the
            // pill reappears already moved/calibrated as soon as the overlay is visible again.
            val params = buildLayoutParams(WindowMode.Tight)
            compactParams = params
            if (compactAttached) {
                compactView?.let { view -> runCatching { windowManager.updateViewLayout(view, params) } }
            }
        }
    }

    /** Removes active/queued items whose pill type was disabled on the home page. */
    private fun pruneDisabled(settings: IslandSettings) {
        val state = coordinator.state.value
        val items = when (state) {
            IslandState.Hidden -> emptyList()
            is IslandState.Compact -> listOf(state.active) + state.queue
            is IslandState.Expanded -> listOf(state.active) + state.queue
            is IslandState.Alert -> listOfNotNull(state.previous) + state.queue
            is IslandState.Dismissing -> listOfNotNull(state.active, state.nextActive) + state.queue
        }
        items.forEach { item ->
            if (!PillPolicy.isItemEnabled(item, settings)) {
                if (item.key.startsWith("notification:")) cancelNotificationHide(item.key)
                coordinator.send(IslandIntent.Remove(item.key))
            }
        }
        if (!settings.pillNotificationsEnabled && !settings.whatsappMessagesEnabled &&
            !settings.telegramMessagesEnabled && !settings.pillBrowserEnabled && !settings.pillNavigationEnabled
        ) {
            notificationHideJobs.values.forEach { it.cancel() }
            notificationHideJobs.clear()
        }
        if (!settings.pillVolumeEnabled) {
            volumeHudJob?.cancel()
            volumeHudJob = null
        }
    }

    private fun featureFlagsChanged(a: IslandSettings, b: IslandSettings): Boolean =
        a.pillChargingEnabled != b.pillChargingEnabled ||
            a.alertFullChargeEnabled != b.alertFullChargeEnabled ||
            a.alertLowBatteryEnabled != b.alertLowBatteryEnabled ||
            a.pillMediaEnabled != b.pillMediaEnabled ||
            a.pillFlashlightEnabled != b.pillFlashlightEnabled ||
            a.pillNotificationsEnabled != b.pillNotificationsEnabled ||
            a.pillVolumeEnabled != b.pillVolumeEnabled ||
            a.pillWeatherEnabled != b.pillWeatherEnabled ||
            a.pillBrowserEnabled != b.pillBrowserEnabled ||
            a.pillNavigationEnabled != b.pillNavigationEnabled ||
            a.pillCallsEnabled != b.pillCallsEnabled ||
            a.whatsappMessagesEnabled != b.whatsappMessagesEnabled ||
            a.whatsappCallsEnabled != b.whatsappCallsEnabled ||
            a.telegramMessagesEnabled != b.telegramMessagesEnabled ||
            a.telegramCallsEnabled != b.telegramCallsEnabled ||
            a.signalMessagesEnabled != b.signalMessagesEnabled ||
            a.signalCallsEnabled != b.signalCallsEnabled ||
            a.discordMessagesEnabled != b.discordMessagesEnabled ||
            a.discordCallsEnabled != b.discordCallsEnabled ||
            a.xNotificationsEnabled != b.xNotificationsEnabled ||
            a.instagramNotificationsEnabled != b.instagramNotificationsEnabled ||
            a.threadsNotificationsEnabled != b.threadsNotificationsEnabled ||
            a.facebookNotificationsEnabled != b.facebookNotificationsEnabled ||
            a.tiktokNotificationsEnabled != b.tiktokNotificationsEnabled ||
            a.linkedinNotificationsEnabled != b.linkedinNotificationsEnabled ||
            a.redditNotificationsEnabled != b.redditNotificationsEnabled ||
            a.pinterestNotificationsEnabled != b.pinterestNotificationsEnabled ||
            a.blueskyNotificationsEnabled != b.blueskyNotificationsEnabled ||
            a.mastodonNotificationsEnabled != b.mastodonNotificationsEnabled ||
            a.idlePillEnabled != b.idlePillEnabled ||
            a.lockPillsEnabled != b.lockPillsEnabled ||
            a.tailscalePillEnabled != b.tailscalePillEnabled ||
            a.respectDndEnabled != b.respectDndEnabled

    private inline fun <reified T : IslandItem> updateActive(crossinline transform: (T) -> T) {
        val active = coordinator.state.value.displayItem
        if (active is T) coordinator.send(IslandIntent.Update(transform(active)))
    }

    private fun handleRealEvent(event: IslandEvent) {
        val settings = graph.settings.value
        when (event) {
            is IslandEvent.MediaChanged -> {
                if (!settings.pillMediaEnabled) return
                val snapshot = event.snapshot
                showLive(
                    MusicItem(
                        key = "music",
                        title = snapshot.title,
                        artist = snapshot.artist,
                        album = snapshot.album,
                        positionMs = snapshot.positionMs,
                        durationMs = snapshot.durationMs,
                        isPlaying = snapshot.isPlaying,
                        accent = snapshot.accent,
                        accentSecondary = snapshot.accentSecondary,
                        artworkId = snapshot.artworkId,
                        isShuffled = snapshot.isShuffled,
                        repeatMode = snapshot.repeatMode,
                    )
                )
            }

            IslandEvent.MediaGone -> coordinator.send(IslandIntent.Remove("music"))

            is IslandEvent.NotificationGroupChanged -> {
                val group = event.group
                val key = "notification:${group.packageName}"
                // N2: package/category switch and the optional Do Not Disturb rule gate all notification pills.
                if (!NotificationRulePolicy.notificationAllowed(group.packageName, settings, graph.isDndActive())) {
                    if (NotificationRulePolicy.suppressedByDnd(settings, graph.isDndActive())) {
                        Log.i(TAG, "DND suppress ${group.packageName}")
                    }
                    cancelNotificationHide(key)
                    notificationNonces.remove(key)
                    coordinator.send(IslandIntent.Remove(key))
                    return
                }
                val latest = group.latest
                val brand = chatBrandForPackage(group.packageName)
                val contactDisplay = settings.messageContactDisplayFor(messageContactKeyForBrand(brand))
                fun buildItem(nonce: Long) = NotificationItem(
                    key = key,
                    appLabel = if (group.count > 1) "${group.appLabel} · ${group.count}" else group.appLabel,
                    sender = latest.title,
                    message = latest.text,
                    timeLabel = "ahora",
                    accent = latest.accent,
                    avatarText = latest.title.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString()
                        ?: group.appLabel.take(1).uppercase(),
                    unreadCount = group.count,
                    actions = latest.actions,
                    brand = brand,
                    avatarPhotoId = latest.avatarPhotoId,
                    pillShowsSenderName = contactDisplay == MessageContactDisplay.Name,
                    pillShowsCounter = contactDisplay == MessageContactDisplay.Count,
                    entranceNonce = nonce,
                )
                // N2: per-app cooldown. A new post inside the window never re-announces: if the app's
                // pill is already on stage its payload/count is refreshed in place (keeping its TTL);
                // otherwise the announcement is skipped until the window expires.
                if (event.isNewPost) {
                    val allowed = notificationCooldown.tryAnnounce(
                        packageName = group.packageName,
                        nowMs = SystemClock.elapsedRealtime(),
                        cooldownMs = settings.notificationCooldownMs,
                    )
                    if (!allowed) {
                        Log.i(TAG, "cooldown suppress ${group.packageName} (window=${settings.notificationCooldownMs}ms)")
                        if (stateHasKey(coordinator.state.value, key)) {
                            coordinator.send(IslandIntent.Update(buildItem(notificationNonces[key] ?: 0L)))
                        }
                        return
                    }
                }
                // A new post bumps the serial so the compact pill replays its entrance; payload refreshes
                // and service resyncs keep the previous serial, so they update in place without replaying.
                val nonce = if (event.isNewPost) {
                    val next = ++announceSerial
                    notificationNonces[key] = next
                    next
                } else {
                    notificationNonces[key] ?: 0L
                }
                val item = buildItem(nonce)
                // The main compact pill is the only announcement (no secondary alert pulse): it takes the
                // front briefly via FocusKeeping/showLive and releases the stage after its stay timer.
                showLive(item)
                scheduleNotificationHide(item.key)
            }

            is IslandEvent.NotificationGroupRemoved -> {
                val key = "notification:${event.packageName}"
                notificationNonces.remove(key)
                cancelNotificationHide(key)
                coordinator.send(IslandIntent.Remove(key))
            }

            is IslandEvent.DndChanged -> {
                // Turning DND on (with the rule enabled) removes every notification pill/queue entry at
                // once; calls, charging and other principals are untouched. Turning it off lets future
                // notifications appear again without replaying old ones.
                if (event.active && settings.respectDndEnabled) removeAllNotificationItems("dnd")
            }

            is IslandEvent.TailscaleChanged -> {
                val connected = event.connected
                val pending = event.pending
                val rising = connected && !lastTailscaleConnected && pending == null
                lastTailscaleConnected = connected
                if (!settings.tailscalePillEnabled || !event.installed) {
                    pendingConnectedTailscalePromotion = false
                    coordinator.send(IslandIntent.Remove("tailscale"))
                    return
                }
                if (rising) pendingConnectedTailscalePromotion = true
                if (!connected) pendingConnectedTailscalePromotion = false
                // Pinned control while the Home switch is enabled. Connected it is a top principal and
                // takes the front on the real connection edge; disconnected it ranks below Idle, so the
                // state collector hands the stage to Idle (or the best queued pill) and keeps Tailscale
                // Off queued. While an action is in flight (pending Connecting/Disconnecting) the same
                // item is updated in place so the widget plays its loading transition and never yields
                // to Idle mid-connect. A payload change is an Update, so the padlock animates in place
                // instead of re-entering. Once the user swipes to another pill it stays there (R56).
                showLive(TailscaleItem(key = "tailscale", connected = connected, pending = pending))
            }

            is IslandEvent.CallChanged -> {
                val snap = event.snapshot
                val key = snap?.key ?: event.key
                val origin = snap?.origin ?: CallOrigin.Phone
                val voip = origin != CallOrigin.Phone
                val voipAllowed = when (origin) {
                    CallOrigin.WhatsApp -> settings.whatsappCallsEnabled
                    CallOrigin.Telegram -> settings.telegramCallsEnabled
                    CallOrigin.Signal -> settings.signalCallsEnabled
                    CallOrigin.Discord -> settings.discordCallsEnabled
                    CallOrigin.Phone -> true
                }
                if (!settings.pillCallsEnabled || !voipAllowed) {
                    coordinator.send(IslandIntent.Remove(key))
                    return
                }
                if (snap == null) {
                    coordinator.send(IslandIntent.Remove(key))
                    return
                }
                val activeCall = coordinator.state.value.displayItem as? CallItem
                val previousCall = activeCall?.takeIf { it.key == key }
                val wasRinging = previousCall?.state == CallState.Ringing
                // New ringing call bumps the serial (compact pill replays its entrance once); the
                // ringing -> active transition keeps the same serial so answering does not replay it.
                val nonce = if (snap.ringing && !wasRinging) ++announceSerial else previousCall?.entranceNonce ?: 0L
                val item = CallItem(
                    key = key,
                    callerName = snap.callerName,
                    phoneNumber = snap.phoneNumber,
                    state = if (snap.ringing) CallState.Ringing else CallState.Active,
                    durationMs = snap.durationMs,
                    muted = snap.muted,
                    origin = origin,
                    isVideo = snap.isVideo,
                    canMute = snap.canMute,
                    entranceNonce = nonce,
                )
                // Main call pill only (no secondary alert): CallItem has top priority and shows the
                // caller name while ringing, then the elapsed timer once answered.
                showLive(item)
            }

            is IslandEvent.TorchChanged -> {
                if (event.on) {
                    if (!settings.pillFlashlightEnabled && !flashlightToolPinned) {
                        coordinator.send(IslandIntent.Remove("flashlight"))
                        return
                    }
                    showLive(
                        FlashlightItem(
                            key = "flashlight",
                            brightness = event.brightness.coerceIn(0.05f, 1f),
                            isOn = true,
                            brightnessAdjustable = event.brightnessSupported,
                        )
                    )
                } else {
                    flashlightToolPinned = false
                    coordinator.send(IslandIntent.Remove("flashlight"))
                }
            }

            // N12: external media volume change (hardware keys / system panel) shows a HUD pill that
            // auto-hides after a short hold; interactions in the card reschedule the hide.
            is IslandEvent.VolumeChanged -> {
                if (!settings.pillVolumeEnabled) return
                showLive(event.item)
                scheduleVolumeHide(VOLUME_HUD_HOLD_MS)
            }

            is IslandEvent.ReplyFinished -> {
                emitNotice(
                    IslandAlert(
                        title = if (event.success) "Respuesta enviada" else "Error al responder",
                        icon = if (event.success) AlertIcon.Check else AlertIcon.Info,
                        accent = if (event.success) 0xFFA9E8C6 else 0xFFFF8E86,
                        holdMs = 1_800L,
                    )
                )
            }

            is IslandEvent.SystemStatusChanged -> pulseStatus(event.status, event.on)

            // Real weather reading from the phone's weather app: refresh the Idle card data in place.
            is IslandEvent.WeatherChanged -> {
                if (!settings.pillWeatherEnabled) return
                idle = WeatherKit.applyToIdle(idle, event.reading)
                coordinator.send(IslandIntent.Update(idle))
                pushExtraIdleUpdates()
            }
        }
    }

    /**
     * Shows a live item while the persistent charging pill is active. Charging (rank 20) would otherwise
     * keep every other live item queued behind it, so when the compact/expanded stage shows the charging
     * pill the new item takes the front through [IslandIntent.FocusKeeping]: the charging pill moves to the
     * queue instead of being discarded, so the user can swipe/stack back to it.
     *
     * While an Alert pulse is on stage (e.g. "Charging · 58%") or the island is hidden, items simply follow
     * the priority queue. The previous implementation removed the charging item during the pulse; a playing
     * song emits a MediaChanged every second, so that pulse wiped the persistent charging pill and it never
     * came back (it only returns automatically from Idle). Now the charging item is never dropped.
     */
    private fun showLive(item: IslandItem) {
        val state = coordinator.state.value
        // A live item that is already on stage (active, previous of an alert, queued or mid-transition)
        // just gets its payload refreshed. Media emits a snapshot every second while playing: if that
        // went through the "take the front" path it would yank the pill back to music right after the
        // user swiped to charging / notifications (or while an alert was on).
        val present = when (state) {
            IslandState.Hidden -> false
            is IslandState.Compact -> state.active.key == item.key || state.queue.any { it.key == item.key }
            is IslandState.Expanded -> state.active.key == item.key || state.queue.any { it.key == item.key }
            is IslandState.Alert -> state.previous?.key == item.key || state.queue.any { it.key == item.key }
            is IslandState.Dismissing ->
                state.active?.key == item.key || state.nextActive?.key == item.key || state.queue.any { it.key == item.key }
        }
        if (present) {
            coordinator.send(IslandIntent.Update(item))
            return
        }
        // Appearance policy (see PresencePolicy): charging, music, flashlight, calls and connected
        // Tailscale are principals. Notifications and the volume HUD take the front briefly over those
        // principals (FocusKeeping keeps the principal queued so it returns after the hold); calls and
        // navigation are never displaced. While a card is expanded only the flashlight/volume controls
        // may swap over charging so an open card is not yanked by a notification.
        val active = when (state) {
            is IslandState.Compact -> state.active
            is IslandState.Expanded -> state.active
            else -> null
        }
        val compactPreempt = state is IslandState.Compact && active != null && active.key != item.key &&
            if (coordinator.pillOrder.isDefault) {
                PresencePolicy.takesFrontOverPrincipal(item, active)
            } else {
                // N16: with a custom free order the user's ranking is authoritative for preemption.
                coordinator.pillOrder.rankOf(item) <= coordinator.pillOrder.rankOf(active)
            }
        val expandedControlOverCharging = state is IslandState.Expanded && active is ChargingItem &&
            (item is VolumeItem || item is FlashlightItem)
        if (compactPreempt || expandedControlOverCharging) {
            coordinator.send(IslandIntent.FocusKeeping(item))
        } else {
            coordinator.send(IslandIntent.Show(item))
        }
    }

    /** N3: writes the current pill selection/queue order when it changes (payload-only ticks are ignored). */
    private fun persistRecoverySnapshot(state: IslandState) {
        val snapshot = IslandRecovery.snapshotOf(state)
        if (snapshot == lastPersistedRecovery) return
        lastPersistedRecovery = snapshot
        if (snapshot == null) {
            OverlayRecoveryStore.clear(context)
        } else {
            OverlayRecoveryStore.save(context, snapshot)
        }
    }

    /** N16: re-sorts the pills currently on stage/queue by a newly edited free order. */
    private fun reorderStageForPillOrder(order: PillOrder) {
        val state = coordinator.state.value
        if (state is IslandState.Hidden) return
        val items = ArrayList<IslandItem>()
        fun add(item: IslandItem?) {
            if (item != null && items.none { it.key == item.key }) items.add(item)
        }
        when (state) {
            is IslandState.Compact -> {
                add(state.active)
                state.queue.forEach(::add)
            }
            is IslandState.Expanded -> {
                add(state.active)
                state.queue.forEach(::add)
            }
            is IslandState.Alert -> {
                add(state.previous)
                state.queue.forEach(::add)
            }
            is IslandState.Dismissing -> {
                add(state.nextActive ?: state.active)
                add(state.active)
                state.queue.forEach(::add)
            }
            IslandState.Hidden -> Unit
        }
        if (items.size < 2 || items.all { it is IdleItem }) return
        val sorted = items.sortedBy { order.rankOf(it) }
        val top = sorted.first()
        coordinator.send(IslandIntent.Restore(top.key, sorted.drop(1).map { it.key }))
    }

    // ------------------------------------------------------------------ N16: simultaneous Idle widgets

    /** Builds the enabled extra Idle widgets from the current main Idle payload (Clock and/or Weather). */
    private fun extraIdleWidgets(settings: IslandSettings, base: IdleItem = idle): List<IdleItem> =
        settings.extraIdleStyles.sortedBy { it.ordinal }.mapNotNull { style ->
            val key = when (style) {
                IdleWidgetStyle.Clock -> IDLE_EXTRA_CLOCK_KEY
                IdleWidgetStyle.Weather -> IDLE_EXTRA_WEATHER_KEY
                else -> null
            } ?: return@mapNotNull null
            base.copy(key = key, widgetStyle = style)
        }

    /**
     * N16: shows/updates/removes the simultaneous Idle widgets. The primary Idle stays the fallback pill
     * (priority Idle); extra widgets have a slightly lower priority so they queue behind it (or behind
     * active real pills) and stay reachable by swiping / in the expanded stack.
     */
    private fun syncIdleExtras(settings: IslandSettings = graph.settings.value, showNew: Boolean) {
        val extras = if (settings.idlePillEnabled) extraIdleWidgets(settings) else emptyList()
        val wanted = extras.map { it.key }.toSet()
        IDLE_EXTRA_KEYS.forEach { key ->
            if (key !in wanted && stateHasKey(coordinator.state.value, key)) {
                coordinator.send(IslandIntent.Remove(key))
            }
        }
        if (!settings.idlePillEnabled || extras.isEmpty()) return
        if (showNew && coordinator.state.value is IslandState.Hidden) {
            coordinator.send(IslandIntent.Focus(idle))
        }
        extras.forEach { extra ->
            if (stateHasKey(coordinator.state.value, extra.key)) {
                coordinator.send(IslandIntent.Update(extra))
            } else if (showNew) {
                coordinator.send(IslandIntent.Show(extra))
            }
        }
    }

    private fun pushExtraIdleUpdates() {
        val settings = graph.settings.value
        if (!settings.idlePillEnabled) return
        val state = coordinator.state.value
        extraIdleWidgets(settings).forEach { extra ->
            if (stateHasKey(state, extra.key)) coordinator.send(IslandIntent.Update(extra))
        }
    }

    // ------------------------------------------------------------------------------- transient notifications

    private fun cancelNotificationHide(key: String) {
        notificationHideJobs.remove(key)?.cancel()
    }

    /**
     * N2/N8 cleanup: removes every notification pill from the stage/queue and cancels its TTL job. Called
     * when Luma returns to the foreground and when DND (or the "Respect Do Not Disturb" rule) silences
     * notification pills. Other pills (calls, charging, music, notices.) stay untouched.
     */
    private fun removeAllNotificationItems(reason: String) {
        val state = coordinator.state.value
        val keys = HashSet<String>(notificationHideJobs.keys)
        fun collect(item: IslandItem?) {
            if (item != null && item.key.startsWith("notification:")) keys.add(item.key)
        }
        when (state) {
            IslandState.Hidden -> Unit
            is IslandState.Compact -> {
                collect(state.active)
                state.queue.forEach(::collect)
            }
            is IslandState.Expanded -> {
                collect(state.active)
                state.queue.forEach(::collect)
            }
            is IslandState.Alert -> {
                collect(state.previous)
                state.queue.forEach(::collect)
            }
            is IslandState.Dismissing -> {
                collect(state.active)
                collect(state.nextActive)
                state.queue.forEach(::collect)
            }
        }
        if (keys.isNotEmpty()) Log.i(TAG, "clear notifications ($reason): ${keys.size}")
        keys.forEach { key ->
            cancelNotificationHide(key)
            notificationNonces.remove(key)
            coordinator.send(IslandIntent.Remove(key))
        }
    }

    private fun stateHasKey(state: IslandState, key: String): Boolean = when (state) {
        IslandState.Hidden -> false
        is IslandState.Compact -> state.active.key == key || state.queue.any { it.key == key }
        is IslandState.Expanded -> state.active.key == key || state.queue.any { it.key == key }
        is IslandState.Alert -> state.previous?.key == key || state.queue.any { it.key == key }
        is IslandState.Dismissing ->
            state.active?.key == key || state.nextActive?.key == key || state.queue.any { it.key == key }
    }

    /**
     * A notification pill appears (alert pulse + pill), but it does not stay forever: after
     * [PresencePolicy.NOTIFICATION_STAY_MS] it is removed from the stage and the principals (call, charging,
     * flashlight, music) or the next queued pill take over again. While the user has it expanded as the
     * active card the countdown pauses so it can be read / dismissed / replied calmly.
     */
    private fun scheduleNotificationHide(key: String) {
        cancelNotificationHide(key)
        notificationHideJobs[key] = sessionScope.launch {
            // N2: configurable TTL from the settings (normalized to 2-15 s; default 6.5 s).
            var remaining = graph.settings.value.normalizedNotificationTtlMs
            val step = PresencePolicy.countdownStepMs()
            while (remaining > 0L) {
                delay(step)
                val s = coordinator.state.value
                if (!stateHasKey(s, key)) break
                val expandedActive = (s as? IslandState.Expanded)?.active?.key
                if (!PresencePolicy.isBeingRead(expandedActive, key)) remaining -= step
            }
            notificationHideJobs.remove(key)
            coordinator.send(IslandIntent.Remove(key))
        }
    }

    // --------------------------------------------------------------------------------------------- window

    private fun isEffectivelyHidden(): Boolean {
        // Lock / unlock pulses are allowed on stage even while the system UI reports "hide": the
        // "Unlocked" pulse fires the instant the keyguard is dismissed, before the accessibility window
        // list refreshes (keyguard window still listed → would look like an open shade and be detached).
        val currentState = coordinator.state.value
        val currentAlert = when (currentState) {
            is IslandState.Alert -> currentState.alert
            is IslandState.Compact -> (currentState.active as? NoticeItem)?.alert
            is IslandState.Expanded -> (currentState.active as? NoticeItem)?.alert
            else -> null
        }
        val lockPulse = SystemUiRules.isLockPulse(currentAlert) ||
            SystemClock.uptimeMillis() < unlockBypassUntil
        return appInForeground || OverlayState.replySurface.value || isSuspended() ||
            (OverlayState.systemUi.value.hideIsland && !lockPulse)
    }

    /**
     * Top margin of the island inside the overlay. With the camera-hole fit enabled the capsule stays
     * centred on the physical cutout (user vertical offset is ignored so the hole is never under content).
     */
    private fun topMarginFor(settings: IslandSettings, config: OverlayConfig): Float =
        if (settings.cameraHoleActive) config.topOffsetDp
        else config.topOffsetDp + (settings.normalizedTopOffsetDp - 12f).coerceAtLeast(0f)

    private fun topOffsetDp(): Float = topMarginFor(graph.settings.value, overlayConfig.value)

    private fun refreshConfig() {
        val dm = context.resources.displayMetrics
        overlayConfig.value = OverlayConfig(
            screenWidthDp = dm.widthPixels / dm.density,
            topOffsetDp = computeTopOffsetDp(),
        )
    }

    /** Suspends the capsule on the camera cutout centre when the device has a top cutout; else 8 dp. */
    private fun computeTopOffsetDp(): Float {
        val dm = context.resources.displayMetrics
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cutout = try {
                windowManager.currentWindowMetrics.windowInsets.displayCutout
            } catch (_: Throwable) {
                null
            }
            val rect = cutout?.boundingRects?.firstOrNull { it.top <= 2 && it.height() > 0 }
            if (rect != null) {
                val centerY = rect.exactCenterY()
                val settings = graph.settings.value
                // The capsule grows with a tall hole and stays centred on the cutout.
                val compactHeightDp = IslandDimens.pillHeightFor(
                    holeEnabled = settings.cameraHoleEnabled,
                    holeHeightDp = settings.normalizedCameraHoleHeightDp,
                    customHeightDp = settings.normalizedPillHeightDp,
                )
                return (centerY / dm.density - compactHeightDp / 2f).coerceAtLeast(2f)
            }
        }
        return IslandDimens.TOP_MARGIN
    }

    private fun buildStageView(compactStage: Boolean): ComposeView {
        val appGraph = graph
        return ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val state by coordinator.state.collectAsState()
                val currentState: IslandState = state
                val settings by appGraph.settings.collectAsState()
                val config = overlayConfig.value
                val palette = com.floatingisland.app.ui.theme.islandPaletteFor(settings)
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalIslandSettings provides settings,
                    com.floatingisland.app.ui.theme.LocalIslandPalette provides palette,
                    LocalAppLanguage provides AppLanguages.fromContext(context),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        IslandStage(
                            state = currentState,
                            controller = controller,
                            screenWidthDp = config.screenWidthDp,
                            onIntent = { intent ->
                                // While the lock screen is showing, the island is display-only: taps,
                                // swipes, long-presses and card actions must not open/expand anything.
                                if (isKeyguardLockedNow()) {
                                    Log.i(TAG, "gesture ignored while keyguard locked: $intent")
                                } else {
                                    // Remember where the user was when a pill-browsing gesture starts, so the
                                    // state collector can tell a deliberate swipe to Tailscale Off from an
                                    // automatic hand-over. Gestures that cannot change the front are ignored.
                                    var effective = intent
                                    if (intent is IslandIntent.Cycle) {
                                        val st = coordinator.state.value
                                        val idleInRotation = graph.settings.value.idlePillEnabled
                                        if (st is IslandState.Compact && (
                                                st.queue.isNotEmpty() ||
                                                    (idleInRotation && st.active !is IdleItem)
                                                )
                                        ) {
                                            userPillNavigationFromKey = st.active.key
                                        }
                                        // R56: Idle joins the lateral rotation while its pill is enabled.
                                        if (idleInRotation) {
                                            effective = intent.copy(includeIdle = true, idleItem = idle)
                                        }
                                    } else if (intent is IslandIntent.PromoteQueued) {
                                        val st = coordinator.state.value
                                        if (st is IslandState.Expanded) {
                                            userPillNavigationFromKey = st.active.key
                                        }
                                    }
                                    coordinator.send(effective)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            topMarginDp = if (compactStage) {
                                IslandDimens.CAPSULE_WINDOW_EXTRA
                            } else {
                                topMarginFor(settings, config)
                            },
                            // The compact window is already placed at the chosen anchor on screen.
                            ignoreAnchors = compactStage,
                            interactive = true,
                            callbacks = callbacks,
                            hapticsEnabled = settings.hapticsEnabled,
                            // Single motion driver: fullscreen stage for card/alert/morph/notice (notice pills
                            // can be wider than the tight compact window), compact stage only for the steady
                            // compact pill (no duplicated animations on the shared controller).
                            drivesMotion = if (compactStage) {
                                currentState is IslandState.Compact && currentState.active !is NoticeItem
                            } else {
                                currentState !is IslandState.Compact || currentState.active is NoticeItem
                            },
                            // Shade-close unfold: generation observed by the stage; claimed once so the
                            // window that composes for the reveal animates and later windows do not replay it.
                            revealGeneration = shadeRevealGeneration.intValue,
                            claimReveal = ::claimShadeReveal,
                        )
                    }
                }
            }
        }
    }

    // --------------------------------------------------------------------------------- live camera-hole preview

    /**
     * Pins the real compact pill at the very top of the display (over the real status bar and the physical
     * camera cutout) while the island settings sheet is open. It uses the same geometry, top margin
     * (anchored to the camera cutout), capsule colours and content ([IslandHolePillContent] around the
     * hole, or the classic pill when "Rodear el hueco" is off) as the real overlay, and recomposes from
     * the persisted settings on every slider step: the user calibrates against the actual status bar
     * instead of a picture inside the sheet. The window is a separate, touch-through overlay that does
     * not touch the coordinator state or the regular island windows.
     */
    private fun applyHolePreview(show: Boolean) {
        if (!started || !show) {
            detachHolePreview()
            return
        }
        if (holePreviewAttached) return
        val view = holePreviewView ?: buildHolePreviewView().also { holePreviewView = it }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
                extraWindowFlags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 0
            title = "Luma · hueco de cámara"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        view.visibility = View.VISIBLE
        runCatching { windowManager.addView(view, params) }
            .onSuccess {
                holePreviewAttached = true
                Log.i(TAG, "hole preview attached (windowType=$windowType)")
            }
            .onFailure { Log.w(TAG, "hole preview addView failed", it) }
    }

    private fun detachHolePreview() {
        if (!holePreviewAttached) return
        holePreviewView?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
        holePreviewAttached = false
        Log.i(TAG, "hole preview detached")
    }

    private fun buildHolePreviewView(): ComposeView {
        val appGraph = graph
        val owner = OverlayViewOwner()
        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val settings by appGraph.settings.collectAsState()
                val config = overlayConfig.value
                val palette = islandPaletteFor(settings)
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalIslandSettings provides settings,
                    LocalIslandPalette provides palette,
                    LocalAppLanguage provides AppLanguages.fromContext(context),
                ) {
                    val item = remember { IdleItem(time = "9:41", batteryPercent = 76) }
                    // The preview always shows the real capsule (with the camera hole when enabled) at the
                    // current arrow displacement, so calibration works for cameras located anywhere.
                    val holeEnabled = settings.cameraHoleActive
                    val holeWidthDp = settings.normalizedCameraHoleWidthDp
                    val holeHeightDp = settings.normalizedCameraHoleHeightDp
                    val offsetXDp = settings.normalizedIslandOffsetXDp
                    val offsetYDp = settings.normalizedIslandOffsetYDp
                    val capsuleWidthDp = IslandDimens.pillWidthFor(
                        item = item,
                        holeEnabled = holeEnabled,
                        holeWidthDp = holeWidthDp,
                        customWidthDp = settings.normalizedPillWidthDp,
                        screenWidthDp = config.screenWidthDp,
                    )
                    val capsuleHeightDp = IslandDimens.pillHeightFor(
                        holeEnabled = holeEnabled,
                        holeHeightDp = holeHeightDp,
                        customHeightDp = settings.normalizedPillHeightDp,
                    )
                    val capsuleRadiusDp = IslandDimens.pillRadiusFor(capsuleHeightDp)
                    val glass = settings.pillStyle == PillStyle.LiquidGlass
                    val baseTopDp = if (settings.cameraHoleEnabled) {
                        config.topOffsetDp
                    } else {
                        config.topOffsetDp + (settings.normalizedTopOffsetDp - 12f).coerceAtLeast(0f)
                    }
                    // Calibration preview follows the movement arrows; at offset 0 it is pinned top-centre
                    // over the physical cutout with the red/white hole guide.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = (baseTopDp + offsetYDp).coerceAtLeast(0f).dp, bottom = 24.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = offsetXDp.dp)
                                .requiredSize(capsuleWidthDp.dp, capsuleHeightDp.dp)
                                .clip(RoundedCornerShape(capsuleRadiusDp.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(Modifier.matchParentSize()) {
                                val rect = ComposeRect(0f, 0f, size.width, size.height)
                                if (glass) {
                                    drawLiquidGlassBase(rect, capsuleRadiusDp.dp.toPx(), palette)
                                    drawLiquidGlassOverlay(rect, capsuleRadiusDp.dp.toPx(), 0f, palette)
                                } else {
                                    drawRect(IslandColors.CapsulePill)
                                }
                            }
                            com.floatingisland.app.ui.island.PillCustomizationProvider(key = item.pillCustomKey()) {
                                if (holeEnabled) {
                                    IslandHolePillContent(item = item, holeWidthDp = holeWidthDp)
                                } else {
                                    IslandPillContent(item = item)
                                }
                            }
                            if (holeEnabled) {
                                // Hole guide: red fill + crisp white ring (plus soft halo) showing exactly
                                // the area the calibrated hole occupies on the real pill.
                                Canvas(Modifier.matchParentSize()) {
                                    val holeW = IslandDimens.clampHoleWidth(holeWidthDp).dp.toPx()
                                    val holeH = IslandDimens.clampHoleHeight(holeHeightDp).dp.toPx()
                                    val left = (size.width - holeW) / 2f
                                    val top = (size.height - holeH) / 2f
                                    val corner = minOf(holeW, holeH) / 2f
                                    val ring = 2.dp.toPx()
                                    val halo = ring * 1.9f
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.28f),
                                        topLeft = Offset(left - halo, top - halo),
                                        size = Size(holeW + halo * 2f, holeH + halo * 2f),
                                        cornerRadius = CornerRadius(corner + halo, corner + halo),
                                        style = Stroke(width = ring * 2.4f),
                                    )
                                    drawRoundRect(
                                        color = Color(0xFFFF2438).copy(alpha = 0.90f),
                                        topLeft = Offset(left, top),
                                        size = Size(holeW, holeH),
                                        cornerRadius = CornerRadius(corner, corner),
                                    )
                                    drawRoundRect(
                                        color = Color.White,
                                        topLeft = Offset(left - ring, top - ring),
                                        size = Size(holeW + ring * 2f, holeH + ring * 2f),
                                        cornerRadius = CornerRadius(corner + ring, corner + ring),
                                        style = Stroke(width = ring * 1.15f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        owner.attach(view)
        owner.resume()
        holePreviewOwner = owner
        return view
    }

    private fun createOverlayView() {
        val owner = OverlayViewOwner()
        val view = buildStageView(compactStage = false)
        owner.attach(view)
        owner.resume()
        viewOwner = owner
        composeView = view

        val cOwner = OverlayViewOwner()
        val cView = buildStageView(compactStage = true)
        cOwner.attach(cView)
        cOwner.resume()
        compactOwner = cOwner
        compactView = cView

        if (allowTouchableRegion) {
            touchRegionInstalled = installTouchableRegion(view)
            Log.i(TAG, "touchable region installed=$touchRegionInstalled (windowType=$windowType)")
        }
    }

    /**
     * Registers a hidden-API `ViewTreeObserver.OnComputeInternalInsetsListener` so a fullscreen
     * accessibility overlay only receives touches inside [computeTouchableRect]. If the hidden API is
     * blocked the session falls back to Tight/Fullscreen windows.
     */
    private fun installTouchableRegion(view: View): Boolean = runCatching {
        val listenerClass = Class.forName("android.view.ViewTreeObserver\$OnComputeInternalInsetsListener")
        val insetsClass = Class.forName("android.view.ViewTreeObserver\$InternalInsetsInfo")
        val setTouchableInsets = insetsClass.getMethod("setTouchableInsets", Int::class.javaPrimitiveType)
        val regionField = insetsClass.getDeclaredField("touchableRegion").apply { isAccessible = true }
        val listener = Proxy.newProxyInstance(listenerClass.classLoader, arrayOf(listenerClass)) { proxy, method, args ->
            when (method.name) {
                "onComputeInternalInsets" -> {
                    val info = args?.getOrNull(0)
                    if (info != null) {
                        val region = regionField.get(info) as? Region
                        region?.set(computeTouchableRect())
                        setTouchableInsets.invoke(info, TOUCHABLE_INSETS_REGION)
                    }
                    null
                }
                "equals" -> proxy === args?.getOrNull(0)
                "hashCode" -> System.identityHashCode(proxy)
                "toString" -> "IslandTouchableRegion"
                else -> null
            }
        }
        val observer = view.viewTreeObserver
        val addMethod = observer.javaClass.getMethod("addOnComputeInternalInsetsListener", listenerClass)
        addMethod.invoke(observer, listener)
        true
    }.onFailure { Log.w(TAG, "internal insets reflection unavailable, using window resize fallback", it) }
        .getOrDefault(false)

    private fun computeTouchableRect(): Rect {
        val state = coordinator.state.value
        val dm = context.resources.displayMetrics
        val density = dm.density
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels
        if (isEffectivelyHidden() || state is IslandState.Hidden) return Rect()
        // Lock screen: touch-through, never capture touches over the pill or the keyguard.
        if (isKeyguardLockedNow()) return Rect()
        if (state is IslandState.Expanded || state is IslandState.Dismissing) return Rect(0, 0, screenW, screenH)

        val settings = graph.settings.value
        val holeEnabled = settings.cameraHoleActive
        val holeWidthDp = settings.normalizedCameraHoleWidthDp
        val heightDp = IslandDimens.pillHeightFor(
            holeEnabled = holeEnabled,
            holeHeightDp = settings.normalizedCameraHoleHeightDp,
            customHeightDp = settings.normalizedPillHeightDp,
        )
        val widthDp = when (state) {
            is IslandState.Compact -> IslandDimens.pillWidthFor(
                item = state.active,
                holeEnabled = holeEnabled,
                holeWidthDp = holeWidthDp,
                customWidthDp = settings.normalizedPillWidthDp,
                screenWidthDp = screenW / density,
            )
            is IslandState.Alert -> if (holeEnabled) {
                IslandDimens.alertWidthWithHole(state.alert.title, holeWidthDp, (screenW / density - 16f).coerceAtLeast(90f))
            } else {
                minOf(IslandDimens.alertWidth(state.alert.title), (screenW / density - 16f).coerceAtLeast(90f))
            }
            else -> 100f
        }
        val topDp = topOffsetDp() + settings.normalizedIslandOffsetYDp
        val pad = TOUCH_PADDING_DP * density
        val half = widthDp / 2f * density + pad
        val cx = screenW / 2f + settings.normalizedIslandOffsetXDp * density
        val top = (topDp * density - pad).toInt().coerceAtLeast(0)
        val bottom = ((topDp + heightDp) * density + pad).toInt().coerceAtMost(screenH)
        return Rect(
            (cx - half).toInt().coerceAtLeast(0),
            top,
            (cx + half).toInt().coerceAtMost(screenW),
            bottom,
        )
    }

    // ------------------------------------------------------------------------- dual-window overlay (no shake)
    //
    // The hidden touchable-region API is blocked on current Android builds, so the island is drawn with
    // real windows. Resizing/repositioning ONE window between the tight capsule and the fullscreen card
    // made Android 16 animate the window bounds (a visible slide/shake from left/right on every open and
    // close). To avoid that, each window keeps FIXED bounds for its whole life:
    //   - main window    : always fullscreen (fixed). Visible & touchable while Expanded / Alert /
    //                      Dismissing (it also draws the pill while morphing); while the steady compact
    //                      pill is shown it stays attached but INVISIBLE + FLAG_NOT_TOUCHABLE.
    //   - compact window : always the small Tight capsule window, centred over the camera (fixed).
    // Switching between them only toggles visibility / flags or attaches-detaches at identical bounds,
    // so nothing ever slides. Both views share the same coordinator/controller: the expand/collapse morph
    // is still rendered by the main window while it is on stage.

    private var compactRevealListener: android.view.ViewTreeObserver.OnDrawListener? = null

    private fun applyOverlayWindows() {
        if (touchRegionInstalled) return
        val state = coordinator.state.value
        if (isEffectivelyHidden() || state is IslandState.Hidden) {
            cancelCompactReveal()
            detachCompactWindow()
            detachMainWindow()
            return
        }
        // Never capture touches while the keyguard/lock screen is showing: the compact pill window is made
        // FLAG_NOT_TOUCHABLE (taps pass through to the lock screen and cannot expand the pill) and an
        // expanded card window stays pass-through so unlocking gestures, PIN pad and fingerprint always
        // receive touches.
        val keyguardLocked = isKeyguardLockedNow()
        if (compactParams == null) compactParams = buildLayoutParams(WindowMode.Tight)
        syncCompactTouchability(keyguardLocked)
        // Keep the Tight window wide enough for the pill currently on stage (contact name in a message
        // or a ringing call, flat notification, custom width…). Resize only when the target changes —
        // never per animation frame — and re-centre the window around the camera hole.
        val desiredCompact = buildLayoutParams(WindowMode.Tight)
        val previousCompact = compactParams
        if (previousCompact == null ||
            previousCompact.width != desiredCompact.width ||
            previousCompact.x != desiredCompact.x ||
            previousCompact.y != desiredCompact.y
        ) {
            compactParams = desiredCompact
            if (compactAttached) {
                compactView?.let { view ->
                    runCatching { windowManager.updateViewLayout(view, desiredCompact) }
                }
            }
        }
        // z-order: the compact window is attached first (below) and the main fullscreen window after (above).
        ensureCompactAttached()
        val noticeCompact = state is IslandState.Compact && state.active is NoticeItem
        if (state is IslandState.Compact && !noticeCompact) {
            // Seamless hand-off: the main window (above) still draws the collapsed pill. The compact window
            // below is revealed with the same pill and the main window is only hidden once the compact view
            // has actually drawn its frame -> no gap, no blink, no flicker.
            revealCompactThenHideMain()
        } else {
            cancelCompactReveal()
            // Expanded card: fullscreen touchable (outside taps collapse the card). Compact NoticeItem and
            // exit morphs: visible but touch-through, so the app below keeps receiving every touch (a
            // notice pill is informational and never intercepts taps).
            val mode = if (state is IslandState.Expanded && !keyguardLocked) MainMode.Touchable else MainMode.Passthrough
            showMainWindow(mode)
            // Keep the compact window attached (its composition stays alive) but invisible: the main window
            // above covers the whole screen while expanded / notice / morphing.
            compactView?.let { if (it.visibility != View.INVISIBLE) it.visibility = View.INVISIBLE }
        }
    }

    /**
     * While the keyguard is locked the compact pill stays visible (so lock/unlock pulses and status pills
     * still render) but is FLAG_NOT_TOUCHABLE: taps go straight to the lock screen and can never expand a
     * card. As soon as the keyguard is dismissed the flag is removed and the pill becomes interactive again.
     */
    private fun syncCompactTouchability(keyguardLocked: Boolean) {
        val current = compactParams ?: return
        val hasNotTouchable = (current.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0
        if (hasNotTouchable == keyguardLocked) return
        val next = WindowManager.LayoutParams().apply { copyFrom(current) }
        next.flags = if (keyguardLocked) {
            next.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            next.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        }
        compactParams = next
        if (compactAttached) {
            compactView?.let { view ->
                runCatching { windowManager.updateViewLayout(view, next) }
                    .onSuccess { Log.i(TAG, "compact pill touchable=${!keyguardLocked}") }
                    .onFailure { Log.w(TAG, "updateViewLayout (compact lock flag) failed", it) }
            }
        }
    }

    private fun ensureCompactAttached() {
        if (compactAttached) return
        val view = compactView ?: return
        val params = compactParams ?: buildLayoutParams(WindowMode.Tight).also { compactParams = it }
        view.visibility = View.INVISIBLE
        runCatching { windowManager.addView(view, params) }
            .onSuccess { compactAttached = true }
            .onFailure { Log.w(TAG, "addView compact failed", it) }
    }

    private fun cancelCompactReveal() {
        val listener = compactRevealListener ?: return
        compactRevealListener = null
        runCatching {
            val vto = compactView?.viewTreeObserver
            if (vto != null && vto.isAlive) vto.removeOnDrawListener(listener)
        }
    }

    /**
     * Shows the compact window (below the main one) and hides the main window only after the compact view
     * has drawn its pill frame. While waiting, the main window above already shows the identical compact
     * pill, so the hand-off is pixel-continuous (this replaces the old attach-detach sequence that left a
     * one-frame gap / blink when collapsing).
     */
    private fun revealCompactThenHideMain() {
        val cv = compactView ?: return
        if (!compactAttached) return
        if (compactRevealListener == null && cv.visibility == View.VISIBLE && windowAttached && mainMode == MainMode.Hidden) return
        cancelCompactReveal()
        val listener = object : android.view.ViewTreeObserver.OnDrawListener {
            override fun onDraw() {
                cv.post {
                    if (compactRevealListener === this) {
                        compactRevealListener = null
                        runCatching {
                            val vto = cv.viewTreeObserver
                            if (vto.isAlive) vto.removeOnDrawListener(this)
                        }
                        if (!isEffectivelyHidden() && coordinator.state.value is IslandState.Compact) {
                            showMainWindow(MainMode.Hidden)
                        }
                    }
                }
            }
        }
        compactRevealListener = listener
        cv.viewTreeObserver.addOnDrawListener(listener)
        if (cv.visibility != View.VISIBLE) cv.visibility = View.VISIBLE
        cv.requestLayout()
        cv.invalidate()
    }

    private fun detachCompactWindow() {
        cancelCompactReveal()
        if (compactAttached) {
            compactView?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
            compactAttached = false
        }
    }

    private fun showMainWindow(mode: MainMode) {
        val view = composeView ?: return
        val visible = mode != MainMode.Hidden
        val params = buildLayoutParams(WindowMode.Fullscreen).apply {
            if (mode != MainMode.Touchable) {
                // Hidden: invisible + not touchable. Passthrough: fully visible, every touch goes through.
                flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                alpha = if (visible) 1f else 0f
            } else {
                alpha = 1f
            }
        }
        if (!windowAttached) {
            view.visibility = if (visible) View.VISIBLE else View.INVISIBLE
            runCatching { windowManager.addView(view, params) }
                .onSuccess {
                    windowAttached = true
                    currentParams = params
                    currentMode = WindowMode.Fullscreen
                    mainMode = mode
                }
                .onFailure { Log.w(TAG, "addView failed", it) }
        } else {
            if (mainMode != mode) {
                view.visibility = if (visible) View.VISIBLE else View.INVISIBLE
                runCatching { windowManager.updateViewLayout(view, params) }
                    .onFailure { Log.w(TAG, "updateViewLayout (main mode) failed", it) }
                currentParams = params
                currentMode = WindowMode.Fullscreen
                mainMode = mode
            }
            if (visible) {
                view.requestLayout()
                view.invalidate()
            }
        }
    }

    private fun detachMainWindow() {
        if (windowAttached) {
            composeView?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
            windowAttached = false
        }
        currentParams = null
        currentMode = null
        mainMode = MainMode.Hidden
    }

    // ------------------------------------------------------------------------- legacy single-window / touch region

    private fun applyWindowMode(mode: WindowMode, force: Boolean = false) {
        if (isEffectivelyHidden()) return
        val view = composeView ?: return
        val params = buildLayoutParams(mode)
        val existing = currentParams
        if (!windowAttached || existing == null) {
            runCatching { windowManager.addView(view, params) }
                .onSuccess { windowAttached = true }
                .onFailure { Log.w(TAG, "addView failed", it) }
            currentParams = params
            currentMode = mode
        } else if (currentMode != mode || force) {
            runCatching { windowManager.updateViewLayout(view, params) }
                .onFailure { Log.w(TAG, "updateViewLayout failed", it) }
            currentParams = params
            currentMode = mode
        }
        if (touchRegionInstalled) view.requestLayout()
    }

    private fun hideOverlayWindow() {
        // Keep the window attached so the ViewTreeObserver listener survives; hide visually and publish
        // an empty touchable region.
        composeView?.visibility = View.GONE
        composeView?.requestLayout()
    }

    private fun showOverlayWindow() {
        if (isEffectivelyHidden()) return
        val view = composeView ?: return
        applyWindowMode(WindowMode.AlwaysFullscreen)
        view.visibility = View.VISIBLE
        view.requestLayout()
        view.invalidate()
    }

    private fun detachWindow() {
        if (windowAttached) {
            composeView?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
            windowAttached = false
        }
        currentParams = null
        currentMode = null
    }

    private fun removeWindowPermanently() {
        detachCompactWindow()
        composeView?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
        windowAttached = false
        currentParams = null
        currentMode = null
        mainMode = MainMode.Hidden
    }

    private fun buildLayoutParams(mode: WindowMode): WindowManager.LayoutParams {
        val density = context.resources.displayMetrics.density
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
            extraWindowFlags
        val fullscreen = mode == WindowMode.Fullscreen || mode == WindowMode.AlwaysFullscreen
        val settings = graph.settings.value
        val holeEnabled = settings.cameraHoleActive
        val compactHeightDp = IslandDimens.pillHeightFor(
            holeEnabled = holeEnabled,
            holeHeightDp = settings.normalizedCameraHoleHeightDp,
            customHeightDp = settings.normalizedPillHeightDp,
        )
        val screenW = context.resources.displayMetrics.widthPixels
        val screenWDp = screenW / density
        // Tight window wraps the current compact capsule (contact name, ringing call, flat notification,
        // two-digit idle clock or custom width) plus a small margin. Notice pills render in the fullscreen
        // passthrough window, so they fall back to the idle probe here.
        val currentCompact = (coordinator.state.value as? IslandState.Compact)
            ?.active
            ?.takeIf { it !is NoticeItem }
        val probe = currentCompact ?: IdleItem(time = "10:05")
        val capsuleWidthDp = maxOf(
            100f,
            IslandDimens.pillWidthFor(
                item = probe,
                holeEnabled = holeEnabled,
                holeWidthDp = settings.normalizedCameraHoleWidthDp,
                customWidthDp = settings.normalizedPillWidthDp,
                screenWidthDp = screenWDp,
            ),
        )
        val extraDp = IslandDimens.CAPSULE_WINDOW_EXTRA
        val tightWidthDp = capsuleWidthDp + 2f * extraDp
        val tightHeightDp = compactHeightDp + 2f * extraDp
        // Target top-left of the actual compact capsule on screen: top-centre + arrow displacement.
        val shellLeftDp = ((screenWDp - capsuleWidthDp) / 2f).coerceAtLeast(0f) + settings.normalizedIslandOffsetXDp
        val shellTopDp = topOffsetDp() + settings.normalizedIslandOffsetYDp
        val params = WindowManager.LayoutParams(
            if (fullscreen) WindowManager.LayoutParams.MATCH_PARENT else dp(tightWidthDp, density),
            if (fullscreen) WindowManager.LayoutParams.MATCH_PARENT else dp(tightHeightDp, density),
            windowType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (fullscreen) 0 else ((shellLeftDp - extraDp) * density).roundToInt()
            y = if (fullscreen) 0 else ((shellTopDp - extraDp) * density).roundToInt()
            title = "Luma"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        return params
    }

    private fun dp(value: Float, density: Float): Int = (value * density).roundToInt().coerceAtLeast(1)

    // --------------------------------------------------------------------------------------------- live data

    private fun registerLockReceiverIfNeeded() {
        if (lockReceiverRegistered) return
        lockReceiverRegistered = true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // EXPORTED (system broadcasts only): on Android 14+ USER_PRESENT is not delivered to NOT_EXPORTED
        // receivers, which silently dropped the "Unlocked" pulse while SCREEN_ON/OFF kept working.
        // SCREEN_ON, SCREEN_OFF and USER_PRESENT are protected broadcasts, so no other app can spoof them.
        runCatching {
            ContextCompat.registerReceiver(context, lockReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }.onFailure {
            lockReceiverRegistered = false
            Log.w(TAG, "lock receiver registration failed", it)
        }
    }

    private fun registerBatteryReceiverIfNeeded() {
        if (receiverRegistered) return
        receiverRegistered = true
        val sticky = context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (sticky == null) {
            updateIdleClock()
            coordinator.send(IslandIntent.Focus(idle))
            syncIdleExtras(graph.settings.value, showNew = true)
        }
    }

    private fun handleBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level < 0) return
        val percent = (level * 100f / scale).roundToInt().coerceIn(0, 100)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val temp = if (tempTenths != Int.MIN_VALUE && tempTenths > 0) tempTenths / 10f else 31.5f

        val settings = graph.settings.value
        val wasCharging = charging.isCharging
        val first = firstBatteryEvent
        firstBatteryEvent = false
        val pluggingIn = plugged && (!wasCharging || first)
        charging = charging.copy(
            percent = percent,
            isCharging = plugged,
            tempC = temp,
            minutesToFull = ((100 - percent) * 1.9f).roundToInt().coerceAtLeast(1),
            entranceNonce = if (pluggingIn) ++announceSerial else charging.entranceNonce,
        )
        // Keep the ambient battery level of the Idle capsule wings in sync with the real battery.
        idle = idle.copy(batteryPercent = percent)
        val batteryAlert = batteryAlerts.onBattery(
            percent = percent,
            plugged = plugged,
            fullEnabled = settings.alertFullChargeEnabled,
            lowEnabled = settings.alertLowBatteryEnabled,
        )

        when {
            plugged && (!wasCharging || first) -> {
                // Charging connection is announced by the main charging pill itself (ring + percentage),
                // with its per-pill entrance; full/low battery alerts remain separate (phase 2).
                if (settings.pillChargingEnabled) coordinator.send(IslandIntent.Show(charging))
                emitBatteryAlert(batteryAlert, percent)
            }
            plugged -> {
                coordinator.send(IslandIntent.Update(charging))
                emitBatteryAlert(batteryAlert, percent)
            }

            wasCharging -> {
                coordinator.send(IslandIntent.Remove(charging.key))
                if (settings.pillChargingEnabled) {
                    emitNotice(IslandAlert("Desenchufado", AlertIcon.Info, 0xFF9AD7FF, 1_900L))
                }
                updateIdleClock()
                if (batteryAlert != null) {
                    sessionScope.launch {
                        if (settings.pillChargingEnabled) delay(2_000L)
                        emitBatteryAlert(batteryAlert, percent)
                    }
                }
            }

            first -> {
                updateIdleClock()
                // Session start: the first sticky battery reading only seeds the idle pill. If a real event
                // (resynced notification, media, call…) is already on stage, never overwrite it with idle.
                val st = coordinator.state.value
                val idleOrEmpty = st is IslandState.Hidden || (st is IslandState.Compact && st.active is IdleItem)
                if (idleOrEmpty) coordinator.send(IslandIntent.Focus(idle))
                emitBatteryAlert(batteryAlert, percent)
            }

            else -> emitBatteryAlert(batteryAlert, percent)
        }
        // N16: keep the optional simultaneous Idle widgets in sync with the fresh battery reading and
        // settings (shows new ones after the primary Idle seed, updates existing payloads, removes disabled).
        syncIdleExtras(settings, showNew = true)
    }

    private fun emitBatteryAlert(alert: BatteryAlert?, percent: Int) {
        when (alert) {
            BatteryAlert.Full -> emitNotice(
                IslandAlert("Carga completa", AlertIcon.Check, 0xFFA9E8C6, 2_800L, tickSlot = TickSlot.FullCharge)
            )
            BatteryAlert.Low -> emitNotice(
                IslandAlert("Batería baja · $percent%", AlertIcon.BatteryLow, 0xFFFF7A72, 2_600L, tickSlot = TickSlot.LowBattery)
            )
            null -> Unit
        }
    }

    /**
     * Removes the transient volume HUD after [delayMs] whether it is the active pill or waiting in the queue
     * behind a higher-priority pill (e.g. call / charging); an expanded volume card stays open while read.
     */
    private fun scheduleVolumeHide(delayMs: Long = VOLUME_HUD_HOLD_MS) {
        volumeHudJob?.cancel()
        volumeHudJob = sessionScope.launch {
            delay(delayMs)
            val s = coordinator.state.value
            if (s is IslandState.Expanded && s.active is VolumeItem) return@launch
            if (stateHasKey(s, "volume")) coordinator.send(IslandIntent.Remove("volume"))
        }
    }

    private fun updateIdleClock() {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val language = AppLanguages.fromContext(context)
        idle = idle.copy(
            time = IdleClockFormat.time(hour, minute),
            date = IdleClockFormat.date(
                dayOfWeek = cal.get(Calendar.DAY_OF_WEEK),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                month = cal.get(Calendar.MONTH),
                language = language,
            ),
            greeting = WeatherKit.greetingForHour(hour),
        )
        coordinator.send(IslandIntent.Update(idle))
        pushExtraIdleUpdates()
    }

    private data class OverlayConfig(val screenWidthDp: Float, val topOffsetDp: Float)

    private enum class WindowMode { Tight, Fullscreen, AlwaysFullscreen }

    /** State of the fullscreen main overlay window. */
    private enum class MainMode { Hidden, Passthrough, Touchable }

    companion object {
        private const val TAG = "IslandOverlay"
        private const val TOUCHABLE_INSETS_REGION = 3

        /** Muted slate accent for "off / disconnected" status pulses. */
        private const val STATUS_OFF_ACCENT = 0xFF8E97A8L
        private const val TOUCH_PADDING_DP = 14f
        // Android's own volume panel sits above accessibility overlays for ~3 s after a key press, so the
        // HUD hold intentionally outlasts it: the island's volume pill becomes visible once the system
        // panel fades and stays long enough to read/tap.
        private const val VOLUME_HUD_HOLD_MS = 4_200L
        /** N3: wait for the initial resync before applying the persisted pill selection/order. */
        private const val RECOVERY_SETTLE_MS = 1_200L
        private const val RECOVERY_WAIT_MS = 2_500L
        private const val RECOVERY_POLL_MS = 150L
        private const val RECOVERY_APPLY_MS = 120L
        private const val IDLE_EXTRA_CLOCK_KEY = "idle:clock"
        private const val IDLE_EXTRA_WEATHER_KEY = "idle:weather"
        private val IDLE_EXTRA_KEYS = listOf(IDLE_EXTRA_CLOCK_KEY, IDLE_EXTRA_WEATHER_KEY)
    }
}
