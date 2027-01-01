package com.floatingisland.core.machine

import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem

enum class SwipeDirection { Next, Previous }

enum class TimeoutKind { AlertHold, AutoCollapse }

/** Everything that can happen to the island. The reducer is a pure function of (state, intent). */
sealed interface IslandIntent {
    /** A new event from the system (notification, music, charging…). Respects priority and queue. */
    data class Show(val item: IslandItem) : IslandIntent

    /** Payload refresh for an item already on stage or queued (same key). Never restarts geometry. */
    data class Update(val item: IslandItem) : IslandIntent

    /** Explicit content selection from the playground / lab: replaces the active item without priority rules. */
    data class Focus(val item: IslandItem) : IslandIntent

    /**
     * Real-overlay hand-over: [item] becomes the active content without priority rules, but the item that
     * was active is NOT discarded — it moves to the queue so the user can still swipe/stack back to it
     * (e.g. the persistent charging pill while music or a notification takes the front).
     */
    data class FocusKeeping(val item: IslandItem) : IslandIntent

    /** Short transient pulse at compact size; returns to the previous content afterwards. */
    data class Pulse(val alert: IslandAlert) : IslandIntent

    /** Removes an event that ended (unplugged, playback stopped, recording stopped…). */
    data class Remove(val key: String) : IslandIntent

    /**
     * Recovery after a process death / service reconnect (N3): reorders the items already re-populated
     * by the sources' resync so the persisted active pill and queue order win, ignoring saved keys that
     * are no longer active and keeping newly arrived items. No-op on Hidden / idle-only states.
     */
    data class Restore(
        val activeKey: String?,
        val queueKeys: List<String> = emptyList(),
    ) : IslandIntent

    /** Brings the queued item at [index] (0 = first mini-card in the stack) to the front, keeping the old active behind it. */
    data class PromoteQueued(val index: Int) : IslandIntent

    data object Tap : IslandIntent
    data object Collapse : IslandIntent
    data object SwipeUpDismiss : IslandIntent
    data object DismissActive : IslandIntent
    /**
     * Lateral swipe between the compact pills. When [includeIdle] is true the resting Idle pill takes
     * part in the rotation (using [idleItem] as its live payload) even though it is not queued, so the
     * clock is always one swipe away while the Idle pill is enabled.
     */
    data class Cycle(
        val direction: SwipeDirection,
        val includeIdle: Boolean = false,
        val idleItem: IdleItem? = null,
    ) : IslandIntent
    data object LongPress : IslandIntent
    data object Hide : IslandIntent
    /**
     * Timer elapsed. [token] identifies the timer that fired (0 = untokened); the coordinator ignores a
     * token that no longer matches the timer on duty, so a stale hold timeout can never cut short a fresh
     * pulse that replaced the previous alert.
     */
    data class Timeout(val kind: TimeoutKind, val token: Long = 0L) : IslandIntent
    data object TransitionFinished : IslandIntent
}
