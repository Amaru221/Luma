package com.floatingisland.app.events

import com.floatingisland.app.data.IslandSettings

/**
 * Pure notification rules (N2): Do Not Disturb gating, per-app announcement cooldown and configurable
 * notification TTL. Android-free so every rule is unit tested in `app/src/test`.
 */
object NotificationRulePolicy {
    // Values of android.app.NotificationManager.INTERRUPTION_FILTER_* kept as literals to stay JVM-pure.
    const val INTERRUPTION_FILTER_UNKNOWN = 0
    const val INTERRUPTION_FILTER_ALL = 1
    const val INTERRUPTION_FILTER_PRIORITY = 2
    const val INTERRUPTION_FILTER_NONE = 3
    const val INTERRUPTION_FILTER_ALARMS = 4

    const val DEFAULT_TTL_MS = 6_500L
    const val MIN_TTL_MS = 2_000L
    const val MAX_TTL_MS = 15_000L
    const val MIN_COOLDOWN_SECONDS = 0
    const val MAX_COOLDOWN_SECONDS = 300

    /** Choice values offered by Home for the per-app cooldown (0 = disabled). */
    val COOLDOWN_OPTIONS_SECONDS = listOf(0, 15, 30, 60)

    /** Choice values offered by Home for the notification pill TTL. */
    val TTL_OPTIONS_MS = listOf(3_000L, 5_000L, 6_500L, 10_000L)

    /** Priority, None and Alarms interruption filters are all "Do Not Disturb" states. */
    fun isDndFilter(filter: Int): Boolean =
        filter != INTERRUPTION_FILTER_UNKNOWN && filter != INTERRUPTION_FILTER_ALL

    /** True when notification pills must be silenced right now because DND is on and the user enabled the rule. */
    fun suppressedByDnd(settings: IslandSettings, dndActive: Boolean): Boolean =
        settings.respectDndEnabled && dndActive

    /** Combined pure gate: package switch/category policy and the optional DND rule. */
    fun notificationAllowed(packageName: String, settings: IslandSettings, dndActive: Boolean): Boolean =
        PillPolicy.notificationAllowed(packageName, settings) && !suppressedByDnd(settings, dndActive)

    /** Per-app cooldown in milliseconds from the persisted seconds value (clamped to a sane range). */
    fun cooldownMs(seconds: Int): Long = normalizeCooldownSeconds(seconds) * 1_000L

    fun normalizeCooldownSeconds(seconds: Int): Int =
        seconds.coerceIn(MIN_COOLDOWN_SECONDS, MAX_COOLDOWN_SECONDS)

    fun normalizeTtlMs(ms: Long): Long = ms.coerceIn(MIN_TTL_MS, MAX_TTL_MS)
}

/**
 * Per-app announcement cooldown. The first post of an app is announced and recorded; further posts of
 * the same package are suppressed until [cooldownMs] has elapsed since the last announced post.
 * Payload updates of an app already on stage are still applied by the overlay without re-announcing.
 */
class NotificationCooldown {
    private val lastAnnouncedAt = HashMap<String, Long>()

    fun lastAnnouncementMs(packageName: String): Long? = lastAnnouncedAt[packageName]

    fun shouldAnnounce(packageName: String, nowMs: Long, cooldownMs: Long): Boolean {
        if (cooldownMs <= 0L) return true
        val last = lastAnnouncedAt[packageName] ?: return true
        // A non-monotonic clock (e.g. after a reboot) never blocks forever.
        if (nowMs < last) return true
        return nowMs - last >= cooldownMs
    }

    /** Returns true when the package may be announced now and records the announcement time. */
    fun tryAnnounce(packageName: String, nowMs: Long, cooldownMs: Long): Boolean {
        if (!shouldAnnounce(packageName, nowMs, cooldownMs)) return false
        if (cooldownMs > 0L) lastAnnouncedAt[packageName] = nowMs
        return true
    }

    /** Marks an announcement that was actually shown (e.g. a resync) so later posts respect the window. */
    fun noteAnnounced(packageName: String, nowMs: Long) {
        lastAnnouncedAt[packageName] = nowMs
    }

    fun clear() = lastAnnouncedAt.clear()
}
