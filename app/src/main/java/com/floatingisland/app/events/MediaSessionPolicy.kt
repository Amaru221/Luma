package com.floatingisland.app.events

import android.media.session.PlaybackState
import android.view.KeyEvent

/**
 * Pure rules for picking and controlling the active media session (JVM-testable).
 *
 * Music apps are not the only media: YouTube, Flow and other video players publish a MediaSession too,
 * but they behave differently from music players:
 *  - while a video starts / rebuffers the state is [PlaybackState.STATE_BUFFERING] (not only PLAYING);
 *  - some video apps publish a session with no [android.media.MediaMetadata] at all (title/artwork null);
 *  - some ignore `MediaController.TransportControls` (or only implement part of the actions) and expect
 *    media key events instead, which is why pause / play / next / previous used to "do nothing" on video.
 *
 * So the updater picks the first usable playing/buffering session (even without metadata), keeps paused
 * sessions only when they still have metadata, and treats BUFFERING as playing so the pause button pauses
 * instead of sending a redundant play(). The source then verifies the result and falls back to
 * [AudioManager.dispatchMediaKeyEvent] keys when the transport call had no effect.
 */
object MediaSessionPolicy {

    /** States that mean "media is running right now" (playing, buffering the next frame, fast-forwarding). */
    fun isActivePlayback(state: Int?): Boolean =
        state == PlaybackState.STATE_PLAYING ||
            state == PlaybackState.STATE_BUFFERING ||
            state == PlaybackState.STATE_FAST_FORWARDING

    /** A session worth showing: not stopped/error, and either playing (may lack metadata, e.g. video) or has metadata. */
    fun isUsable(state: Int?, hasMetadata: Boolean): Boolean {
        val s = state ?: return false
        if (s == PlaybackState.STATE_NONE || s == PlaybackState.STATE_STOPPED || s == PlaybackState.STATE_ERROR) return false
        return hasMetadata || isActivePlayback(s)
    }

    /**
     * Index of the session to show / control among `getActiveSessions` (already ordered by priority):
     *  1. first usable session in an active playback state (playing, buffering, fast-forwarding);
     *  2. otherwise the first usable session that still has metadata (paused music / paused video).
     * Returns null when nothing is usable.
     */
    fun selectSession(states: List<Int?>, hasMetadata: List<Boolean>): Int? {
        val count = minOf(states.size, hasMetadata.size)
        for (i in 0 until count) {
            if (isUsable(states[i], hasMetadata[i]) && isActivePlayback(states[i])) return i
        }
        for (i in 0 until count) {
            if (isUsable(states[i], hasMetadata[i])) return i
        }
        return null
    }

    /** Transport action to send for the current state: pause when running, play when paused. */
    fun transportAction(playing: Boolean): Long =
        if (playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY

    /**
     * True when the session advertises [action] in its PlaybackState actions mask. `actions == 0` means the
     * app did not publish a mask at all: try the transport call anyway (many apps still handle it).
     */
    fun supportsAction(actions: Long, action: Long): Boolean =
        actions == 0L || (actions and action) != 0L

    /** Whether a session state after the transport call matches the expected result (paused ↔ playing). */
    fun stateChangedAsExpected(wasPlaying: Boolean, after: Int?): Boolean =
        if (wasPlaying) !isActivePlayback(after) else isActivePlayback(after)

    /** Explicit media key used as fallback when transport controls are ignored (pause or play). */
    fun fallbackKey(wasPlaying: Boolean): Int =
        if (wasPlaying) KeyEvent.KEYCODE_MEDIA_PAUSE else KeyEvent.KEYCODE_MEDIA_PLAY

    /** Media key fallback for skipping tracks / videos. */
    fun skipKey(next: Boolean): Int =
        if (next) KeyEvent.KEYCODE_MEDIA_NEXT else KeyEvent.KEYCODE_MEDIA_PREVIOUS

    /** Tolerance used to consider a requested seek reached while the player catches up. */
    const val SEEK_SETTLE_TOLERANCE_MS = 1_500L

    /** Retry cadence for a seek that the active player did not act on yet (e.g. stale controller). */
    const val SEEK_RETRY_AFTER_MS = 450L

    /** Maximum number of transports seeks sent for one progress-bar gesture (initial + retries). */
    const val SEEK_MAX_ATTEMPTS = 3

    /** Extra wait granted while the player is buffering a previous seek (capped per request). */
    const val SEEK_BUFFER_EXTENSION_MS = 1_500L

    /** Hard cap for how long one seek may stay optimistically pending while buffering. */
    const val SEEK_MAX_DURATION_MS = 8_000L

    /** True when a seek should be re-sent: not settled, within deadline, not buffering, attempts left. */
    fun shouldRetrySeek(
        attempts: Int,
        sinceLastAttemptMs: Long,
        settled: Boolean,
        expired: Boolean,
        buffering: Boolean,
        maxAttempts: Int = SEEK_MAX_ATTEMPTS,
        retryAfterMs: Long = SEEK_RETRY_AFTER_MS,
    ): Boolean = !settled && !expired && !buffering &&
        attempts in 1 until maxAttempts && sinceLastAttemptMs >= retryAfterMs.coerceAtLeast(0L)

    /**
     * Extends the optimistic seek deadline while the player reports BUFFERING, up to
     * [SEEK_MAX_DURATION_MS] from the seek start so a stuck buffer cannot hold the bar forever.
     */
    fun extendedSeekDeadline(
        nowMs: Long,
        deadlineMs: Long,
        startedAtMs: Long,
        buffering: Boolean,
        extensionMs: Long = SEEK_BUFFER_EXTENSION_MS,
        maxDurationMs: Long = SEEK_MAX_DURATION_MS,
    ): Long = if (!buffering) deadlineMs else {
        val hardCap = startedAtMs + maxDurationMs.coerceAtLeast(0L)
        minOf(hardCap, maxOf(deadlineMs, nowMs + extensionMs.coerceAtLeast(0L)))
    }

    /** Converts a 0..1 progress-bar fraction into a target position in milliseconds. */
    fun seekTargetMs(fraction: Float, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return (fraction.coerceIn(0f, 1f) * durationMs).toLong().coerceIn(0L, durationMs)
    }

    /** True once the player reports a position close enough to the requested seek target. */
    fun isSeekSettled(
        targetMs: Long,
        actualMs: Long,
        toleranceMs: Long = SEEK_SETTLE_TOLERANCE_MS,
    ): Boolean = kotlin.math.abs(actualMs - targetMs) <= toleranceMs.coerceAtLeast(0L)
}
