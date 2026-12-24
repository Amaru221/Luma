package com.floatingisland.app.events

import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NotificationItem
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
    fun isTransient(item: IslandItem): Boolean = item is NotificationItem || item is VolumeItem

    /**
     * Milliseconds a pill may stay on stage before auto-releasing it, or null when it is persistent
     * (principals and every other live/demo card keep their previous behaviour).
     */
    fun autoReleaseMs(item: IslandItem): Long? = when (item) {
        is NotificationItem -> NOTIFICATION_STAY_MS
        is VolumeItem -> VOLUME_HUD_MS
        else -> null
    }

    /** Priority value used by the reducer (lower wins): calls always preempt everything else. */
    fun priorityOf(item: IslandItem): Int = item.priority()

    /** True when a [state]'s active notification equals [key] and the user is reading it expanded. */
    fun isBeingRead(expandedActiveKey: String?, key: String): Boolean = expandedActiveKey == key

    /** Countdown step used by the overlay's notification timer (also exposed for tests). */
    fun countdownStepMs(): Long = COUNTDOWN_STEP_MS
}
