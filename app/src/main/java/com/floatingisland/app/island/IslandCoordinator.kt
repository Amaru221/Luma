package com.floatingisland.app.island

import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandReducer
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.machine.PillOrder
import com.floatingisland.core.machine.TimeoutKind
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Single writer around the pure [IslandReducer]. Serialises intents through a channel (so two gestures in
 * the same frame can never race) and owns the hold / auto-collapse timers.
 */
class IslandCoordinator(private val scope: CoroutineScope) {

    private val _state = MutableStateFlow<IslandState>(IslandState.Hidden)
    val state: StateFlow<IslandState> = _state.asStateFlow()

    private val intents = Channel<IslandIntent>(Channel.UNLIMITED)
    private var timerJob: Job? = null
    private var timerKey: String? = null
    /** Monotonic id of the timer on duty; stale [IslandIntent.Timeout]s carrying an older id are ignored. */
    private var timerToken = 0L

    /** Demo keeps cards open while exploring; the overlay turns this on. */
    var autoCollapseEnabled: Boolean = false

    /** When > 0 replaces the per-type auto-collapse duration (driven by the settings sheet). */
    var autoCollapseMsOverride: Long = 0L

    /** N16: free order of pill kinds used by the reducer (default = the original recommended priority). */
    var pillOrder: PillOrder = PillOrder.Default

    init {
        scope.launch {
            for (intent in intents) handle(intent)
        }
    }

    fun send(intent: IslandIntent) {
        intents.trySend(intent)
    }

    private fun handle(intent: IslandIntent) {
        // A timeout only applies to the timer that is still on duty. A stale hold timeout from an alert
        // that was just replaced by a fresh pulse (e.g. "Locked" re-emitted on wake, "Unlocked" on
        // dismissal) must never collapse the new pulse a few milliseconds after it appears.
        if (intent is IslandIntent.Timeout && intent.token != 0L && intent.token != timerToken) return
        val previous = _state.value
        val next = IslandReducer.reduce(previous, intent, pillOrder)
        if (next == previous) {
            // An explicit Pulse that repeats the alert already on stage refreshes its hold timer.
            if (intent is IslandIntent.Pulse && next is IslandState.Alert) scheduleTimers(next, force = true)
            return
        }
        _state.value = next
        scheduleTimers(next)
    }

    /**
     * Schedules (or keeps) the hold/auto-collapse timer of [state]. The timer is identified by [timerKey]:
     * payload refreshes of the same alert or the same expanded card (music position ticking every second,
     * battery %, slider drags…) must NOT restart the countdown, otherwise a playing song would postpone an
     * alert hold or the auto-collapse forever and the pulse/card would stay stuck on screen.
     */
    private fun scheduleTimers(state: IslandState, force: Boolean = false) {
        val collapseMs = if (state is IslandState.Expanded && autoCollapseEnabled) {
            if (autoCollapseMsOverride > 0L) autoCollapseMsOverride else autoCollapseMs(state.active)
        } else {
            0L
        }
        val key = when {
            state is IslandState.Alert -> "alert:${state.alert.contentKey}|${state.alert.holdMs}"
            state is IslandState.Expanded && collapseMs > 0L -> "collapse:${state.active.key}:$collapseMs"
            else -> null
        }
        if (!force && key == timerKey) return
        timerJob?.cancel()
        timerJob = null
        timerKey = key
        when {
            key == null -> Unit
            state is IslandState.Alert -> {
                val holdMs = state.alert.holdMs
                val token = ++timerToken
                timerJob = scope.launch {
                    delay(holdMs)
                    timerKey = null
                    timerJob = null
                    intents.send(IslandIntent.Timeout(TimeoutKind.AlertHold, token))
                }
            }
            state is IslandState.Expanded -> {
                val token = ++timerToken
                timerJob = scope.launch {
                    delay(collapseMs)
                    timerKey = null
                    timerJob = null
                    intents.send(IslandIntent.Timeout(TimeoutKind.AutoCollapse, token))
                }
            }
        }
    }

    private fun autoCollapseMs(item: IslandItem): Long = when (item) {
        is com.floatingisland.core.model.CallItem -> 0L
        is com.floatingisland.core.model.TailscaleItem -> 0L
        is MusicItem -> 8_000L
        is ChargingItem -> 6_500L
        is FlashlightItem -> 6_000L
        is NotificationItem -> 7_000L
        is RecordingItem -> 0L
        is TimerItem -> 0L
        is StopwatchItem -> 0L
        is VolumeItem -> 6_000L
        is QuickControlsItem -> 0L
        is TransferItem -> 0L
        is BarcodeItem -> 0L
        is NotesItem -> 0L
        is NavigationItem -> 0L
        is NoticeItem -> 0L
        is AppSearchItem -> 5_000L
        is AppDrawerItem -> 0L
        is IdleItem -> 0L
    }
}
