package com.floatingisland.app.events

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaChangeDetectorTest {

    private fun snapshot(
        title: String = "Midnight Drive",
        artist: String = "Lumen",
        positionMs: Long = 10_000L,
        playing: Boolean = true,
        artworkId: String? = null,
        durationMs: Long = 200_000L,
        shuffled: Boolean = false,
        repeatMode: Int = 0,
    ) = MediaSnapshot(
        title = title,
        artist = artist,
        album = "Neon Nights",
        durationMs = durationMs,
        positionMs = positionMs,
        isPlaying = playing,
        artworkId = artworkId,
        accent = 0xFFFFB27D,
        accentSecondary = 0xFFB0446B,
        isShuffled = shuffled,
        repeatMode = repeatMode,
    )

    @Test
    fun `first snapshot always emits`() {
        val detector = MediaChangeDetector()
        assertTrue(detector.shouldEmit(snapshot()))
    }

    @Test
    fun `position ticks within the same second are throttled while playing`() {
        val detector = MediaChangeDetector()
        assertTrue(detector.shouldEmit(snapshot(positionMs = 10_100L)))
        assertFalse(detector.shouldEmit(snapshot(positionMs = 10_500L)))
        assertFalse(detector.shouldEmit(snapshot(positionMs = 10_900L)))
        assertTrue(detector.shouldEmit(snapshot(positionMs = 11_000L)))
    }

    @Test
    fun `paused small drift never emits but explicit seeks do`() {
        val detector = MediaChangeDetector()
        assertTrue(detector.shouldEmit(snapshot(playing = false, positionMs = 10_000L)))
        assertFalse(detector.shouldEmit(snapshot(playing = false, positionMs = 10_100L)))
        assertFalse(detector.shouldEmit(snapshot(playing = false, positionMs = 10_200L)))
        // Dragging the progress bar while paused jumps the playhead: it must update the UI.
        assertTrue(detector.shouldEmit(snapshot(playing = false, positionMs = 95_000L)))
        assertFalse(detector.shouldEmit(snapshot(playing = false, positionMs = 95_000L)))
        assertTrue(detector.shouldEmit(snapshot(playing = false, positionMs = 20_000L)))
    }

    @Test
    fun `large seek jumps emit even within the same second while playing`() {
        val detector = MediaChangeDetector()
        assertTrue(detector.shouldEmit(snapshot(playing = true, positionMs = 10_000L)))
        assertFalse(detector.shouldEmit(snapshot(playing = true, positionMs = 10_100L)))
        assertTrue(detector.shouldEmit(snapshot(playing = true, positionMs = 10_900L)))
    }

    @Test
    fun `play pause toggle emits immediately`() {
        val detector = MediaChangeDetector()
        assertTrue(detector.shouldEmit(snapshot(playing = true)))
        assertTrue(detector.shouldEmit(snapshot(playing = false)))
        assertTrue(detector.shouldEmit(snapshot(playing = true, positionMs = 10_000L)))
    }

    @Test
    fun `metadata or artwork changes emit within the same second`() {
        val detector = MediaChangeDetector()
        assertTrue(detector.shouldEmit(snapshot(artworkId = "art:1")))
        assertTrue(detector.shouldEmit(snapshot(artworkId = "art:2")))
        assertTrue(detector.shouldEmit(snapshot(title = "Another Song", artworkId = "art:2")))
    }

    @Test
    fun `shuffle and repeat toggles emit within the same second`() {
        val detector = MediaChangeDetector()
        assertTrue(detector.shouldEmit(snapshot(positionMs = 10_000L, shuffled = false, repeatMode = 0)))
        assertTrue(detector.shouldEmit(snapshot(positionMs = 10_100L, shuffled = true, repeatMode = 0)))
        assertTrue(detector.shouldEmit(snapshot(positionMs = 10_200L, shuffled = true, repeatMode = 1)))
        assertTrue(detector.shouldEmit(snapshot(positionMs = 10_300L, shuffled = true, repeatMode = 2)))
        assertTrue(detector.shouldEmit(snapshot(positionMs = 10_400L, shuffled = false, repeatMode = 0)))
        assertFalse(detector.shouldEmit(snapshot(positionMs = 10_500L, shuffled = false, repeatMode = 0)))
    }

    @Test
    fun `null emits only once when a session disappears`() {
        val detector = MediaChangeDetector()
        assertFalse(detector.shouldEmit(null))
        assertTrue(detector.shouldEmit(snapshot()))
        assertTrue(detector.shouldEmit(null))
        assertFalse(detector.shouldEmit(null))
        assertTrue(detector.shouldEmit(snapshot()))
    }
}
