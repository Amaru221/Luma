package com.floatingisland.app.events

/**
 * Decides when a polled [MediaSnapshot] is worth emitting. Position-only updates are throttled to one per
 * second while playing; metadata, play/pause, duration, artwork or palette changes always emit.
 * Passing `null` emits exactly once when a session disappears.
 */
class MediaChangeDetector {

    private var last: MediaSnapshot? = null
    private var lastPositionSecond: Long = -1L

    fun shouldEmit(next: MediaSnapshot?): Boolean {
        val previous = last
        if (next == null) {
            last = null
            lastPositionSecond = -1L
            return previous != null
        }
        last = next
        if (previous == null) {
            if (next.isPlaying) lastPositionSecond = next.positionMs / 1000L
            return true
        }
        val metadataChanged = previous.title != next.title ||
            previous.artist != next.artist ||
            previous.album != next.album ||
            previous.durationMs != next.durationMs ||
            previous.isPlaying != next.isPlaying ||
            previous.artworkId != next.artworkId ||
            previous.accent != next.accent ||
            previous.accentSecondary != next.accentSecondary ||
            previous.isShuffled != next.isShuffled ||
            previous.repeatMode != next.repeatMode
        if (metadataChanged) {
            lastPositionSecond = if (next.isPlaying) next.positionMs / 1000L else -1L
            return true
        }
        // Explicit seeks (progress bar drags) change position by a large jump, also while paused and
        // even when the target lands inside the same second bucket: always emit those.
        val positionJumped = kotlin.math.abs(next.positionMs - previous.positionMs) >= SEEK_JUMP_MS
        if (!next.isPlaying) {
            if (positionJumped) {
                lastPositionSecond = -1L
                return true
            }
            return false
        }
        val second = next.positionMs / 1000L
        if (second != lastPositionSecond) {
            lastPositionSecond = second
            return true
        }
        if (positionJumped) {
            lastPositionSecond = second
            return true
        }
        return false
    }

    private companion object {
        /** Minimum position delta treated as an explicit seek rather than normal playback drift. */
        const val SEEK_JUMP_MS = 500L
    }

    fun reset() {
        last = null
        lastPositionSecond = -1L
    }
}
