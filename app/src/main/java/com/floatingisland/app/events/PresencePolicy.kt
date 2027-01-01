package com.floatingisland.app.events

import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.model.priority

/**
 * Pure policy for how long each pill stays on the island and how the different kinds coexist.
 *
 *  - **Principals (permanent while the source is active):** phone call, charging, flashlight and music.
 *    They never auto-dismiss: charging stays while plugged, flashlight stays until turned off (so its
 *    card can always be reopened to control it), music stays while a session is active and the call
 *    stays until it ends.
 *  - **Transient (appear, notify, give way):** notifications (message pills) and the volume HUD.
 *    Notifications stay briefly and then release the stage back to the principals or the next queued
 *    pill; the volume HUD does the same after [VOLUME_HUD_MS]. Expanding a transient card pauses the
 *    notification countdown while the user is reading it.
 *  - **Priority order** comes from [priority] (lower wins): call (0) < navigation (10) < charging (20)
 *    < flashlight (21) < … < volume (24) < music (30) < … < notification (50) < idle (60).
 */
object PresencePolicy {

    /** How long a notification pill remains on stage after being announced (expanded reading pauses it). */
    const val NOTIFICATION_STAY_MS = 6_500L

    /** Volume HUD hold before it hands the stage back to the previous principal pill. */
    const val VOLUME_HUD_MS = 4_200L

    /** Alert pulse used when an incoming call starts ringing. */
    const val INCOMING_CALL_ALERT_MS = 2_200L

    private const val COUNTDOWN_STEP_MS = 250L

    /** Pills that stay while their real source is active and never auto-dismiss on their own. */
    fun isPrincipal(item: IslandItem): Boolean = when (item) {
        is CallItem, is MusicItem, is ChargingItem, is FlashlightItem -> true
        // The Tailscale control is a pinned principal while its Home switch is on: it stays in the pill
        // rotation (never auto-dismissed, not dismissible from the stack) so it can toggle the VPN anytime.
        is com.floatingisland.core.model.TailscaleItem -> true
        else -> false
    }

    /** Pills that only appear briefly and then release the stage. */
    fun isTransient(item: IslandItem): Boolean = item is NotificationItem || item is VolumeItem || item is NoticeItem

    /**
     * Milliseconds a pill may stay on stage before auto-releasing it, or null when it is persistent
     * (principals and every other live/demo card keep their previous behaviour).
     */
    fun autoReleaseMs(item: IslandItem, notificationStayMs: Long = NOTIFICATION_STAY_MS): Long? = when (item) {
        is NotificationItem -> notificationStayMs
        is VolumeItem -> VOLUME_HUD_MS
        is NoticeItem -> item.alert.holdMs
        else -> null
    }

    /** Priority value used by the reducer (lower wins): calls always preempt everything else. */
    fun priorityOf(item: IslandItem): Int = item.priority()

    /**
     * Tailscale Off vs. the other active pills (R35/R36). Given a disconnected [active] Tailscale pill on
     * stage, returns the item the overlay should hand the front over to with `FocusKeeping`, or null to
     * leave Tailscale Off on stage:
     *  - connected Tailscale is a normal principal → null (nothing to reconcile);
     *  - [chosenByUser] (the pill was swiped/promoted on purpose): stays while there is another queued
     *    pill to browse back to; with an empty queue it falls back to Idle when Idle is enabled, so the
     *    user can never get stuck on Tailscale Off after the other pill disappears (e.g. unplugging);
     *  - automatic Tailscale Off always yields to the best queued pill, or to Idle when enabled.
     */
    fun tailscaleHandover(
        active: TailscaleItem,
        firstQueued: IslandItem?,
        idlePillEnabled: Boolean,
        chosenByUser: Boolean,
    ): IslandItem? = when {
        active.effectiveConnected -> null
        chosenByUser && firstQueued != null -> null
        firstQueued != null -> firstQueued
        idlePillEnabled -> com.floatingisland.core.model.IdleItem()
        else -> null
    }

    /**
     * True when [item] must take the front briefly over the active principal [active] using
     * `FocusKeeping` (the principal stays queued and returns after the transient hold):
     *  - the volume HUD is always shown on top of anything except an active call/navigation;
     *  - notifications briefly replace charging/music/flashlight/connected Tailscale (and the demo
     *    recording/timer) so the message pill is readable, while calls/navigation keep priority;
     *  - the flashlight still takes the front over charging so its control is immediately visible.
     */
    fun takesFrontOverPrincipal(item: IslandItem, active: IslandItem): Boolean = when {
        active is CallItem || active is NavigationItem -> false
        item is VolumeItem -> true
        item is NotificationItem -> active is ChargingItem || active is MusicItem ||
            active is FlashlightItem || active is TailscaleItem ||
            active is RecordingItem || active is TimerItem || active is StopwatchItem
        item is FlashlightItem -> active is ChargingItem
        else -> false
    }

    /** True when a [state]'s active notification equals [key] and the user is reading it expanded. */
    fun isBeingRead(expandedActiveKey: String?, key: String): Boolean = expandedActiveKey == key

    /** Countdown step used by the overlay's notification timer (also exposed for tests). */
    fun countdownStepMs(): Long = COUNTDOWN_STEP_MS
}
