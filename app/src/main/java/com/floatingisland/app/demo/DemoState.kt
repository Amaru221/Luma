package com.floatingisland.app.demo

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.floatingisland.app.events.WeatherKit
import com.floatingisland.app.events.WeatherReading
import com.floatingisland.app.island.IslandCoordinator
import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.machine.displayItem
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.IslandKind
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TickSlot
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * State of the interactive demo / lab. Holds the live sample payloads (music position, recording timer,
 * battery stats…) and forwards every change to the coordinator as an [IslandIntent.Update], exactly the way
 * real system sources will do in the overlay service.
 */
@Stable
class DemoState(private val scope: CoroutineScope) {

    val coordinator = IslandCoordinator(scope)

    var music by mutableStateOf(
        MusicItem(
            title = "Midnight Drive",
            artist = "Lumen",
            album = "Neon Nights",
            positionMs = 84_000L,
            durationMs = 236_000L,
            isPlaying = true,
            accent = 0xFFFFB27D,
            accentSecondary = 0xFFB0446B,
        )
    )
    var charging by mutableStateOf(
        ChargingItem(percent = 76, isCharging = true, watts = 24.0f, volts = 4.12f, tempC = 31.5f, minutesToFull = 45)
    )
    var flashlight by mutableStateOf(FlashlightItem(brightness = 0.80f, isOn = true))
    var notification by mutableStateOf(
        NotificationItem(
            appLabel = "Messages",
            sender = "Cat",
            message = "Hello, where is my food?",
            timeLabel = "now",
            accent = 0xFF7FD8A4,
            avatarText = "C",
            unreadCount = 1,
        )
    )
    var recording by mutableStateOf(RecordingItem(elapsedMs = 14_000L))
    var stopwatch by mutableStateOf(StopwatchItem(elapsedMs = 0L, isRunning = false))
    var timer by mutableStateOf(TimerItem(remainingMs = 272_000L, totalMs = 300_000L, isRunning = true))
    var quickControls by mutableStateOf(QuickControlsItem())
    var volume by mutableStateOf(VolumeItem())
    var transfer by mutableStateOf(TransferItem())
    var barcode by mutableStateOf(BarcodeItem())
    var notes by mutableStateOf(NotesItem())
    var navigation by mutableStateOf(NavigationItem())
    var appSearch by mutableStateOf(AppSearchItem())
    var appDrawer by mutableStateOf(AppDrawerItem())
    var idle by mutableStateOf(IdleItem(batteryPercent = 76, weatherSource = "Demo"))

    /** Demo | Lab */
    var tab by mutableStateOf(0)
    var debugHud by mutableStateOf(false)
    var slowMotion by mutableStateOf(false)
    var autoCollapse by mutableStateOf(false)

    private var tickCount = 0
    private var chargingTick = 0
    private var fullPulseSent = false
    private var transferCompleteNotified = false

    fun itemFor(kind: IslandKind): IslandItem = when (kind) {
        IslandKind.Music -> music
        IslandKind.Charging -> charging
        IslandKind.Flashlight -> flashlight
        IslandKind.Notification -> notification
        IslandKind.Recording -> recording
        IslandKind.Timer -> timer
        IslandKind.Volume -> volume
        IslandKind.Controls -> quickControls
        IslandKind.Transfer -> transfer
        IslandKind.Barcode -> barcode
        IslandKind.Notes -> notes
        IslandKind.Navigation -> navigation
        IslandKind.AppSearch -> appSearch
        IslandKind.AppDrawer -> appDrawer
        IslandKind.Idle -> idle
        else -> music
    }

    fun controllerFor(kind: IslandKind): IslandKind = kind

    fun focus(kind: IslandKind) {
        coordinator.send(IslandIntent.Focus(itemFor(kind)))
    }

    /**
     * Toggle-chip behaviour of the first dock menu: [present] holds the keys currently active or queued
     * (derived from the state machine). Tapping an enabled option removes it; tapping a disabled option
     * shows it (activating it or queueing it by priority). Idle is the exclusive fallback: enabling it
     * clears the other options, disabling it hides the island.
     */
    fun toggleOption(kind: IslandKind, present: Set<String>) {
        if (kind == IslandKind.Idle) {
            if (idle.key in present) {
                coordinator.send(IslandIntent.Hide)
                return
            }
            val activeKey = coordinator.state.value.displayItem?.key
            val keys = present - idle.key
            keys.filter { it != activeKey }.forEach { coordinator.send(IslandIntent.Remove(it)) }
            activeKey?.takeIf { it in keys }?.let { coordinator.send(IslandIntent.Remove(it)) }
            coordinator.send(IslandIntent.Focus(idle))
            return
        }
        val item = itemFor(kind)
        if (item.key in present) coordinator.send(IslandIntent.Remove(item.key))
        else coordinator.send(IslandIntent.Show(item))
    }

    /**
     * Alerts cycled by the Pulse dock button: text pulses first, then every status pulse (no text: icon +
     * animated tick) so the lock/VPN/system-status layouts can be previewed in one tap each.
     */
    private val demoPulses = listOf(
        IslandAlert("Charger connected", AlertIcon.Bolt, 0xFFFFC26B, 2_200L),
        IslandAlert("15%", AlertIcon.BatteryLow, 0xFFFF7A72, 2_600L, tickSlot = TickSlot.LowBattery),
        IslandAlert("", AlertIcon.Lock, 0xFF9AD7FF, 1_600L, status = true, active = true),
        IslandAlert("", AlertIcon.Unlock, 0xFFA9E8C6, 1_600L, status = true, active = true),
        IslandAlert("", AlertIcon.Wifi, 0xFF7FE3F0, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.WifiOff, 0xFF8E97A8, 1_500L, status = true, active = false),
        IslandAlert("", AlertIcon.Headphones, 0xFFC7B8FF, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.HeadphonesOff, 0xFF8E97A8, 1_500L, status = true, active = false),
        IslandAlert("", AlertIcon.Bluetooth, 0xFF8FC7FF, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.BluetoothOff, 0xFF8E97A8, 1_500L, status = true, active = false),
        IslandAlert("", AlertIcon.Airplane, 0xFFFFC26B, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.AirplaneOff, 0xFF8E97A8, 1_500L, status = true, active = false),
        IslandAlert("", AlertIcon.Dnd, 0xFFFFB3D1, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.DndOff, 0xFF8E97A8, 1_500L, status = true, active = false),
        IslandAlert("", AlertIcon.Location, 0xFFA9E8C6, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.LocationOff, 0xFF8E97A8, 1_500L, status = true, active = false),
        IslandAlert("", AlertIcon.Usb, 0xFF7FE3F0, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.UsbOff, 0xFF8E97A8, 1_500L, status = true, active = false),
        IslandAlert("", AlertIcon.Hotspot, 0xFFFFC26B, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.Nfc, 0xFFC7B8FF, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.PowerSave, 0xFFA9E8C6, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.Silent, 0xFFC7B8FF, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.Vibrate, 0xFF7FE3F0, 1_500L, status = true, active = true),
        IslandAlert("", AlertIcon.MobileData, 0xFF8FC7FF, 1_500L, status = true, active = true),
    )

    /** Cycles the demo pulses used by the Pulse dock button. */
    fun triggerPulse() {
        val index = (pulseToggleIndex++ % demoPulses.size + demoPulses.size) % demoPulses.size
        coordinator.send(IslandIntent.Pulse(demoPulses[index]))
    }

    private var pulseToggleIndex = 0

    /** Shows music, then charging (higher priority) and a notification (queued) to exercise priority + queue. */
    fun queueDemo() {
        scope.launch {
            coordinator.send(IslandIntent.Focus(music))
            delay(160)
            coordinator.send(IslandIntent.Show(charging))
            delay(160)
            coordinator.send(IslandIntent.Show(notification))
        }
    }

    /**
     * Builds a compact queue (charging active; timer, music + notification queued) and expands it so
     * the card stack with every active pill underneath appears (three mini-cards, no cap).
     */
    fun stackDemo() {
        scope.launch {
            when (coordinator.state.value) {
                is IslandState.Expanded, is IslandState.Alert, is IslandState.Dismissing -> {
                    coordinator.send(IslandIntent.Collapse)
                    delay(680)
                }
                else -> Unit
            }
            coordinator.send(IslandIntent.Focus(music))
            delay(160)
            coordinator.send(IslandIntent.Show(charging))
            delay(160)
            coordinator.send(IslandIntent.Show(notification))
            delay(160)
            coordinator.send(IslandIntent.Show(timer))
            delay(420)
            if (coordinator.state.value is IslandState.Compact) {
                coordinator.send(IslandIntent.Tap)
            }
        }
    }

    /** Collapses (if needed) and expands again so the tuned spring can be felt immediately. */
    fun replayExpand() {
        scope.launch {
            when (coordinator.state.value) {
                is IslandState.Expanded -> {
                    coordinator.send(IslandIntent.Collapse)
                    delay(650)
                }
                is IslandState.Alert -> {
                    coordinator.send(IslandIntent.Collapse)
                    delay(450)
                }
                IslandState.Hidden -> {
                    coordinator.send(IslandIntent.Focus(music))
                    delay(550)
                }
                else -> Unit
            }
            coordinator.send(IslandIntent.Tap)
        }
    }

    fun show(kind: IslandKind) {
        coordinator.send(IslandIntent.Show(itemFor(kind)))
    }

    fun updateMusic(transform: (MusicItem) -> MusicItem) {
        music = transform(music)
        coordinator.send(IslandIntent.Update(music))
    }

    fun updateCharging(transform: (ChargingItem) -> ChargingItem) {
        charging = transform(charging)
        coordinator.send(IslandIntent.Update(charging))
    }

    fun updateFlashlight(transform: (FlashlightItem) -> FlashlightItem) {
        flashlight = transform(flashlight)
        coordinator.send(IslandIntent.Update(flashlight))
    }

    fun updateRecording(transform: (RecordingItem) -> RecordingItem) {
        recording = transform(recording)
        coordinator.send(IslandIntent.Update(recording))
    }

    fun updateStopwatch(transform: (StopwatchItem) -> StopwatchItem) {
        stopwatch = transform(stopwatch)
        coordinator.send(IslandIntent.Update(stopwatch))
    }

    fun updateTimer(transform: (TimerItem) -> TimerItem) {
        timer = transform(timer)
        coordinator.send(IslandIntent.Update(timer))
    }

    fun updateIdle(transform: (IdleItem) -> IdleItem) {
        idle = transform(idle)
        coordinator.send(IslandIntent.Update(idle))
    }

    fun updateControls(transform: (QuickControlsItem) -> QuickControlsItem) {
        quickControls = transform(quickControls)
        coordinator.send(IslandIntent.Update(quickControls))
    }

    /** N12: mirrors the real system media volume into the demo card and the coordinator state. */
    fun syncVolume(item: VolumeItem) {
        if (volume == item) return
        volume = item
        coordinator.send(IslandIntent.Update(item))
    }

    /** Weather-app sync: copies real weather fields into the demo Idle item/card. */
    fun syncWeather(reading: WeatherReading) {
        val next = WeatherKit.applyToIdle(idle, reading)
        if (next == idle) return
        idle = next
        coordinator.send(IslandIntent.Update(idle))
    }

    fun updateTransfer(transform: (TransferItem) -> TransferItem) {
        transfer = transform(transfer)
        coordinator.send(IslandIntent.Update(transfer))
    }

    fun updateNotes(transform: (NotesItem) -> NotesItem) {
        notes = transform(notes)
        coordinator.send(IslandIntent.Update(notes))
    }

    fun updateNavigation(transform: (NavigationItem) -> NavigationItem) {
        navigation = transform(navigation)
        coordinator.send(IslandIntent.Update(navigation))
    }

    fun pulseChargingConnected() {
        coordinator.send(IslandIntent.Pulse(IslandAlert("Charger connected", AlertIcon.Bolt, 0xFFFFC26B, 2_200L)))
    }

    fun pulseLowBattery() {
        coordinator.send(IslandIntent.Pulse(IslandAlert("15%", AlertIcon.BatteryLow, 0xFFFF7A72, 2_600L, tickSlot = TickSlot.LowBattery)))
    }

    fun togglePlaybackShortcut() {
        updateMusic { it.copy(isPlaying = !it.isPlaying) }
    }

    /** Keys currently active or queued in the coordinator, so off-scene items are not re-emitted. */
    private fun presentKeys(): Set<String> = when (val state = coordinator.state.value) {
        IslandState.Hidden -> emptySet()
        is IslandState.Compact -> (listOf(state.active) + state.queue).map { it.key }.toSet()
        is IslandState.Expanded -> (listOf(state.active) + state.queue).map { it.key }.toSet()
        is IslandState.Alert -> (listOfNotNull(state.previous) + state.queue).map { it.key }.toSet()
        is IslandState.Dismissing ->
            (listOfNotNull(state.active, state.nextActive) + state.queue).map { it.key }.toSet()
    }

    /** Sends an Update only when the item is active or queued (off-scene demo data stays local). */
    private fun publishIfInScene(item: IslandItem, keys: Set<String>) {
        if (item.key in keys) coordinator.send(IslandIntent.Update(item))
    }

    /** Advances the simulated live data once per second. */
    fun onTick() {
        tickCount++
        // Snapshot once per tick; every Update below is gated to items actually on scene/queue so an
        // idle or hidden island receives no per-second intents from the Demo.
        val keys = presentKeys()
        // Music playback position
        if (music.isPlaying) {
            val next = music.positionMs + 1_000L
            music = music.copy(positionMs = if (next >= music.durationMs) 0L else next)
            publishIfInScene(music, keys)
        }
        // Recording elapsed time
        if (!recording.isPaused) {
            recording = recording.copy(elapsedMs = recording.elapsedMs + 1_000L)
            publishIfInScene(recording, keys)
        }
        // Stopwatch elapsed time
        if (stopwatch.isRunning) {
            stopwatch = stopwatch.copy(elapsedMs = stopwatch.elapsedMs + 1_000L)
            publishIfInScene(stopwatch, keys)
        }
        // Timer countdown
        if (timer.isRunning && timer.remainingMs > 0L) {
            val next = (timer.remainingMs - 1_000L).coerceAtLeast(0L)
            timer = timer.copy(remainingMs = next, isRunning = next > 0L)
            publishIfInScene(timer, keys)
            if (next == 0L) {
                coordinator.send(IslandIntent.Pulse(IslandAlert("Timer finished", AlertIcon.Timer, 0xFFA9E8C6, 2_800L)))
            }
        }
        // Navigation route advance
        if (navigation.safeProgress < 1f) {
            val next = (navigation.progress + 0.004f).coerceAtMost(1f)
            navigation = navigation.copy(progress = next)
            publishIfInScene(navigation, keys)
        }

        // Transfer progress (~0.6 %/s) with live speed / ETA until completion.
        if (!transfer.isComplete && !transfer.paused) {
            val nextProgress = (transfer.progress + 0.006f).coerceAtMost(1f)
            val done = nextProgress >= 1f
            val remainingSeconds = ((1f - nextProgress) / 0.006f).toInt().coerceAtLeast(1)
            val speed = 3.2f + sin(tickCount * 0.8f) * 0.4f
            transfer = transfer.copy(
                progress = nextProgress,
                speedLabel = if (done) "Complete" else String.format(Locale.US, "%.1f MB/s", speed.coerceAtLeast(0.6f)),
                etaLabel = if (done) "100%" else "$remainingSeconds s left",
            )
            publishIfInScene(transfer, keys)
            if (done && !transferCompleteNotified) {
                transferCompleteNotified = true
                coordinator.send(IslandIntent.Pulse(IslandAlert("Download complete", AlertIcon.Check, 0xFFA9E8C6, 2_400L)))
            }
        }

        // Charging stats drift every 6 seconds while the battery is still filling up.
        if (charging.isCharging && charging.percent < 100) {
            chargingTick++
            if (chargingTick % 6 == 0) {
                val t = chargingTick / 3.0
                val nextPercent = (charging.percent + 1).coerceAtMost(100)
                val watts = (24.0 + sin(t * 1.7) * 0.8 + Random.nextDouble(-0.15, 0.15)).toFloat().coerceIn(18f, 28f)
                val temp = (31.5 + sin(t * 0.9) * 0.9).toFloat()
                val volts = (4.08 + sin(t * 0.6) * 0.06).toFloat()
                val minutes = ((100 - nextPercent) * 1.9).roundToInt().coerceAtLeast(1)
                charging = charging.copy(
                    percent = nextPercent,
                    watts = ((watts * 10).roundToInt() / 10f),
                    volts = ((volts * 100).roundToInt() / 100f),
                    tempC = ((temp * 10).roundToInt() / 10f),
                    minutesToFull = minutes,
                )
                publishIfInScene(charging, keys)
                if (nextPercent == 100 && !fullPulseSent) {
                    fullPulseSent = true
                    coordinator.send(IslandIntent.Pulse(IslandAlert("100%", AlertIcon.BatteryFull, 0xFFA9E8C6, 2_800L, tickSlot = TickSlot.FullCharge)))
                }
            }
        }
    }
}
