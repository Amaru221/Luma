package com.floatingisland.app.events

import android.media.session.PlaybackState
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSessionPolicyTest {

    @Test
    fun `buffering and fast-forwarding count as active playback alongside playing`() {
        assertTrue(MediaSessionPolicy.isActivePlayback(PlaybackState.STATE_PLAYING))
        assertTrue(MediaSessionPolicy.isActivePlayback(PlaybackState.STATE_BUFFERING))
        assertTrue(MediaSessionPolicy.isActivePlayback(PlaybackState.STATE_FAST_FORWARDING))
        assertFalse(MediaSessionPolicy.isActivePlayback(PlaybackState.STATE_PAUSED))
        assertFalse(MediaSessionPolicy.isActivePlayback(PlaybackState.STATE_STOPPED))
        assertFalse(MediaSessionPolicy.isActivePlayback(PlaybackState.STATE_NONE))
        assertFalse(MediaSessionPolicy.isActivePlayback(null))
    }

    @Test
    fun `a video session without metadata is usable while running but not when stopped`() {
        // YouTube / Flow style: playing or buffering with no MediaMetadata.
        assertTrue(MediaSessionPolicy.isUsable(PlaybackState.STATE_PLAYING, hasMetadata = false))
        assertTrue(MediaSessionPolicy.isUsable(PlaybackState.STATE_BUFFERING, hasMetadata = false))
        assertFalse(MediaSessionPolicy.isUsable(PlaybackState.STATE_PAUSED, hasMetadata = false))
        assertFalse(MediaSessionPolicy.isUsable(PlaybackState.STATE_NONE, hasMetadata = false))
        assertFalse(MediaSessionPolicy.isUsable(PlaybackState.STATE_STOPPED, hasMetadata = false))
        assertFalse(MediaSessionPolicy.isUsable(PlaybackState.STATE_ERROR, hasMetadata = false))
        assertFalse(MediaSessionPolicy.isUsable(null, hasMetadata = true))
        // Paused music with metadata stays visible.
        assertTrue(MediaSessionPolicy.isUsable(PlaybackState.STATE_PAUSED, hasMetadata = true))
    }

    @Test
    fun `selection prefers an active session even without metadata over paused sessions with metadata`() {
        val states = listOf(
            PlaybackState.STATE_PAUSED, // paused music with metadata
            PlaybackState.STATE_NONE, // dead session
            PlaybackState.STATE_BUFFERING, // active video, no metadata
            PlaybackState.STATE_PLAYING, // second active session
        )
        val metadata = listOf(true, true, false, true)
        assertEquals(2, MediaSessionPolicy.selectSession(states, metadata))
    }

    @Test
    fun `selection falls back to a paused session with metadata or returns null`() {
        assertEquals(
            1,
            MediaSessionPolicy.selectSession(
                listOf(PlaybackState.STATE_STOPPED, PlaybackState.STATE_PAUSED),
                listOf(true, true),
            ),
        )
        assertNull(
            MediaSessionPolicy.selectSession(
                listOf(PlaybackState.STATE_PAUSED, PlaybackState.STATE_ERROR, null),
                listOf(false, true, true),
            ),
        )
        assertNull(MediaSessionPolicy.selectSession(emptyList(), emptyList()))
        // Mismatched lists never throw.
        assertNull(MediaSessionPolicy.selectSession(listOf(null), emptyList()))
    }

    @Test
    fun `pause is sent while buffering and play when paused`() {
        assertEquals(PlaybackState.ACTION_PAUSE, MediaSessionPolicy.transportAction(playing = true))
        assertEquals(PlaybackState.ACTION_PLAY, MediaSessionPolicy.transportAction(playing = false))
    }

    @Test
    fun `missing actions mask tries transport anyway and explicit masks are respected`() {
        assertTrue(MediaSessionPolicy.supportsAction(0L, PlaybackState.ACTION_PAUSE))
        assertTrue(MediaSessionPolicy.supportsAction(PlaybackState.ACTION_PAUSE, PlaybackState.ACTION_PAUSE))
        assertFalse(MediaSessionPolicy.supportsAction(PlaybackState.ACTION_PLAY, PlaybackState.ACTION_PAUSE))
        assertFalse(MediaSessionPolicy.supportsAction(PlaybackState.ACTION_PAUSE, PlaybackState.ACTION_SKIP_TO_NEXT))
    }

    @Test
    fun `state change verification treats buffering as still playing`() {
        assertTrue(MediaSessionPolicy.stateChangedAsExpected(wasPlaying = true, PlaybackState.STATE_PAUSED))
        assertTrue(MediaSessionPolicy.stateChangedAsExpected(wasPlaying = true, PlaybackState.STATE_STOPPED))
        assertFalse(MediaSessionPolicy.stateChangedAsExpected(wasPlaying = true, PlaybackState.STATE_BUFFERING))
        assertFalse(MediaSessionPolicy.stateChangedAsExpected(wasPlaying = true, PlaybackState.STATE_PLAYING))
        assertTrue(MediaSessionPolicy.stateChangedAsExpected(wasPlaying = false, PlaybackState.STATE_BUFFERING))
        assertTrue(MediaSessionPolicy.stateChangedAsExpected(wasPlaying = false, PlaybackState.STATE_PLAYING))
        assertFalse(MediaSessionPolicy.stateChangedAsExpected(wasPlaying = false, PlaybackState.STATE_PAUSED))
    }

    @Test
    fun `fallback keys pause or play and skip next or previous`() {
        assertEquals(KeyEvent.KEYCODE_MEDIA_PAUSE, MediaSessionPolicy.fallbackKey(wasPlaying = true))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PLAY, MediaSessionPolicy.fallbackKey(wasPlaying = false))
        assertEquals(KeyEvent.KEYCODE_MEDIA_NEXT, MediaSessionPolicy.skipKey(next = true))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PREVIOUS, MediaSessionPolicy.skipKey(next = false))
    }

    @Test
    fun `seek target converts progress fractions and clamps to the media duration`() {
        assertEquals(0L, MediaSessionPolicy.seekTargetMs(0f, 120_000L))
        assertEquals(60_000L, MediaSessionPolicy.seekTargetMs(0.5f, 120_000L))
        assertEquals(30_000L, MediaSessionPolicy.seekTargetMs(0.25f, 120_000L))
        assertEquals(120_000L, MediaSessionPolicy.seekTargetMs(1.5f, 120_000L))
        assertEquals(0L, MediaSessionPolicy.seekTargetMs(-1f, 120_000L))
        assertEquals(0L, MediaSessionPolicy.seekTargetMs(0.5f, 0L))
    }

    @Test
    fun `pending seek settles only when the player reports a position near the target`() {
        assertTrue(MediaSessionPolicy.isSeekSettled(60_000L, 60_000L))
        assertTrue(MediaSessionPolicy.isSeekSettled(60_000L, 61_200L))
        assertTrue(MediaSessionPolicy.isSeekSettled(60_000L, 58_800L))
        assertFalse(MediaSessionPolicy.isSeekSettled(60_000L, 40_000L))
        assertTrue(MediaSessionPolicy.isSeekSettled(60_000L, 55_000L, toleranceMs = 5_000L))
        assertFalse(MediaSessionPolicy.isSeekSettled(60_000L, 40_000L, toleranceMs = -1L))
    }

    @Test
    fun `unsettled seek retries after the delay until attempts are exhausted`() {
        // First attempt sent; once the retry delay passes an ignored seek gets another try.
        assertTrue(
            MediaSessionPolicy.shouldRetrySeek(
                attempts = 1,
                sinceLastAttemptMs = 450L,
                settled = false,
                expired = false,
                buffering = false,
            )
        )
        // Too soon: wait for the retry window instead of flooding the player.
        assertFalse(
            MediaSessionPolicy.shouldRetrySeek(
                attempts = 1,
                sinceLastAttemptMs = 200L,
                settled = false,
                expired = false,
                buffering = false,
            )
        )
        // Settled, expired, buffering or attempts exhausted never retry.
        assertFalse(MediaSessionPolicy.shouldRetrySeek(1, 600L, settled = true, expired = false, buffering = false))
        assertFalse(MediaSessionPolicy.shouldRetrySeek(1, 600L, settled = false, expired = true, buffering = false))
        assertFalse(MediaSessionPolicy.shouldRetrySeek(1, 600L, settled = false, expired = false, buffering = true))
        assertFalse(
            MediaSessionPolicy.shouldRetrySeek(
                attempts = MediaSessionPolicy.SEEK_MAX_ATTEMPTS,
                sinceLastAttemptMs = 600L,
                settled = false,
                expired = false,
                buffering = false,
            )
        )
    }

    @Test
    fun `seek deadline extends while buffering and stops at the hard cap`() {
        val started = 10_000L
        val baseDeadline = started + 3_500L
        // Not buffering: keep the original deadline.
        assertEquals(
            baseDeadline,
            MediaSessionPolicy.extendedSeekDeadline(
                nowMs = 14_000L,
                deadlineMs = baseDeadline,
                startedAtMs = started,
                buffering = false,
            ),
        )
        // Buffering near the deadline pushes it forward by the extension window.
        assertEquals(
            14_000L + MediaSessionPolicy.SEEK_BUFFER_EXTENSION_MS,
            MediaSessionPolicy.extendedSeekDeadline(
                nowMs = 14_000L,
                deadlineMs = baseDeadline,
                startedAtMs = started,
                buffering = true,
            ),
        )
        // A never-ending buffer cannot hold the optimistic bar past the hard cap.
        val cap = started + MediaSessionPolicy.SEEK_MAX_DURATION_MS
        assertEquals(
            cap,
            MediaSessionPolicy.extendedSeekDeadline(
                nowMs = 25_000L,
                deadlineMs = 20_000L,
                startedAtMs = started,
                buffering = true,
            ),
        )
    }
}
