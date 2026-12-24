package com.floatingisland.app.events

/**
 * Pure helpers for the real system media volume integration (N12): quantisation between the system's
 * integer stream index and the 0..1 slider, mute toggle bookkeeping and echo suppression for our own
 * programmatic writes. Android-free on purpose so the logic is unit tested in `app/src/test`.
 */
object VolumeKit {
    /** 0..1 level for an integer stream volume index. */
    fun levelFromIndex(index: Int, maxIndex: Int): Float {
        if (maxIndex <= 0) return 0f
        return (index.toFloat() / maxIndex).coerceIn(0f, 1f)
    }

    /** Nearest integer stream index for a 0..1 slider value. */
    fun indexFromLevel(level: Float, maxIndex: Int): Int {
        if (maxIndex <= 0) return 0
        return Math.round(level.coerceIn(0f, 1f) * maxIndex).coerceIn(0, maxIndex)
    }

    /** True when the stream should be shown as muted (system mute flag or zero index). */
    fun isMuted(index: Int, systemMute: Boolean): Boolean = systemMute || index <= 0

    /**
     * Mute toggle. Returns `(newIndex, newLastAudibleIndex)`:
     *  - audible index (> 0) -> mute at 0, remembering the current index;
     *  - 0 -> restore the remembered index, or half of [maxIndex] when unknown.
     */
    fun toggleMute(currentIndex: Int, lastAudibleIndex: Int, maxIndex: Int): Pair<Int, Int> {
        val max = maxIndex.coerceAtLeast(1)
        if (currentIndex > 0) return 0 to currentIndex.coerceIn(1, max)
        val restore = if (lastAudibleIndex > 0) lastAudibleIndex.coerceIn(1, max) else (max / 2).coerceAtLeast(1)
        return restore to restore
    }

    /** Compact "60%" / "0%" label for pills and Live rows. */
    fun percentLabel(level: Float): String = "${Math.round(level.coerceIn(0f, 1f) * 100)}%"
}

/**
 * Suppresses the echo of our own programmatic `setStreamVolume` calls: every write makes the system
 * broadcast a volume change, which must update the cached state without re-showing the HUD. A different
 * index, or any refresh after [windowMs], is treated as an external change.
 */
class VolumeEchoGuard(private val windowMs: Long = 250L) {
    private var pendingIndex: Int? = null
    private var pendingAt = 0L

    fun noteProgrammaticSet(index: Int, nowMs: Long) {
        pendingIndex = index
        pendingAt = nowMs
    }

    fun shouldApplyExternal(index: Int, nowMs: Long): Boolean {
        val pending = pendingIndex
        if (pending != null && index == pending && nowMs - pendingAt in 0..windowMs) return false
        pendingIndex = null
        return true
    }

    fun reset() {
        pendingIndex = null
    }
}
