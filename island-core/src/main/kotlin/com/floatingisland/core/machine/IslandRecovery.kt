package com.floatingisland.core.machine

import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.VolumeItem

/**
 * Small, payload-free description of the real pills that were on stage: which pill was in front and
 * the order of the queue behind it (keys only). Payloads are always refreshed by the real sources' resync
 * after a process death, so only selection + order need to survive (N3).
 */
data class IslandRecoverySnapshot(
    val activeKey: String,
    val queueKeys: List<String> = emptyList(),
) {
    val orderKeys: List<String> get() = listOf(activeKey) + queueKeys
}

/**
 * Pure persistence/recovery policy (N3):
 *  - [snapshotOf] extracts the restorable real pills from a state, skipping transient notices, the
 *    volume HUD and the Idle fallback;
 *  - [isFresh] discards stale snapshots after [DEFAULT_MAX_AGE_MS] so an old queue is never resurrected;
 *  - the actual reordering is applied by [IslandIntent.Restore] in [IslandReducer.restore], which keeps
 *    only keys that the resync actually brought back and never duplicates a pill.
 */
object IslandRecovery {
    /** Snapshots older than this are ignored (defensive cap for abandoned sessions). */
    const val DEFAULT_MAX_AGE_MS: Long = 24L * 60L * 60L * 1_000L

    fun isRestorable(item: IslandItem): Boolean =
        item !is NoticeItem && item !is VolumeItem && item !is AppDrawerItem && item !is StopwatchItem &&
            !(item is IdleItem && item.key == "idle")

    /** True when [savedAtMs] is a valid recent timestamp (non-zero, not in the future, within the cap). */
    fun isFresh(
        savedAtMs: Long,
        nowMs: Long,
        maxAgeMs: Long = DEFAULT_MAX_AGE_MS,
    ): Boolean = savedAtMs > 0L && nowMs >= savedAtMs && nowMs - savedAtMs <= maxAgeMs

    /**
     * Snapshot of the pills in [state], or null when there is nothing restorable (Hidden, only Idle, only
     * transient notices/volume, or an exit toward Hidden). Queue order is preserved; duplicates are dropped.
     */
    fun snapshotOf(state: IslandState): IslandRecoverySnapshot? {
        val ordered: List<IslandItem> = when (state) {
            IslandState.Hidden -> emptyList()
            is IslandState.Compact -> listOf(state.active) + state.queue
            is IslandState.Expanded -> listOf(state.active) + state.queue
            is IslandState.Alert -> listOfNotNull(state.previous) + state.queue
            is IslandState.Dismissing -> when (state.target) {
                DismissTarget.Hidden -> emptyList()
                DismissTarget.Compact -> listOfNotNull(state.nextActive ?: state.active) + state.queue
            }
        }
        val restorable = ordered.filter(::isRestorable).distinctBy { it.key }
        // N16: an Idle-only stage (main widget + simultaneous clock/weather widgets) is re-created by
        // the idle source itself, so never persist it; extra Idle widgets are only kept alongside real pills.
        if (restorable.isEmpty() || restorable.all { it is IdleItem }) return null
        return IslandRecoverySnapshot(
            activeKey = restorable.first().key,
            queueKeys = restorable.drop(1).map { it.key },
        )
    }
}
