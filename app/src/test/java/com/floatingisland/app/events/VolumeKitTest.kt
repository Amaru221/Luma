package com.floatingisland.app.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure logic of the real system media volume integration (N12). */
class VolumeKitTest {

    @Test
    fun `level and index convert both ways and clamp`() {
        assertEquals(0f, VolumeKit.levelFromIndex(0, 25), 0f)
        assertEquals(1f, VolumeKit.levelFromIndex(25, 25), 0f)
        assertEquals(0.4f, VolumeKit.levelFromIndex(10, 25), 0f)
        assertEquals(0f, VolumeKit.levelFromIndex(5, 0), 0f)
        assertEquals(1f, VolumeKit.levelFromIndex(99, 25), 0f)
        assertEquals(0, VolumeKit.indexFromLevel(0f, 25))
        assertEquals(25, VolumeKit.indexFromLevel(1f, 25))
        assertEquals(25, VolumeKit.indexFromLevel(3f, 25))
        assertEquals(0, VolumeKit.indexFromLevel(-1f, 25))
        assertEquals(10, VolumeKit.indexFromLevel(0.4f, 25))
        assertEquals(13, VolumeKit.indexFromLevel(0.5f, 25)) // 12.5 rounds up
        assertEquals(0, VolumeKit.indexFromLevel(0.5f, 0))
        // Quantising to the stream grid stays within one step of the requested level.
        for (level in listOf(0.1f, 0.33f, 0.5f, 0.87f, 1f)) {
            val back = VolumeKit.levelFromIndex(VolumeKit.indexFromLevel(level, 15), 15)
            assertTrue("level=$level back=$back", kotlin.math.abs(back - level) <= 0.5f / 15f + 0.0001f)
        }
    }

    @Test
    fun `stream is muted when index is zero or the system reports mute`() {
        assertFalse(VolumeKit.isMuted(8, systemMute = false))
        assertTrue(VolumeKit.isMuted(0, systemMute = false))
        assertTrue(VolumeKit.isMuted(8, systemMute = true))
        assertTrue(VolumeKit.isMuted(-1, systemMute = false))
    }

    @Test
    fun `toggle mute stores and restores the last audible index`() {
        // Audible -> mute remembers the current index.
        assertEquals(0 to 10, VolumeKit.toggleMute(currentIndex = 10, lastAudibleIndex = 10, maxIndex = 25))
        // Muted (0) -> unmute restores the remembered index.
        assertEquals(10 to 10, VolumeKit.toggleMute(currentIndex = 0, lastAudibleIndex = 10, maxIndex = 25))
        // Unknown last audible -> half of the max index.
        assertEquals(12 to 12, VolumeKit.toggleMute(currentIndex = 0, lastAudibleIndex = 0, maxIndex = 25))
        // Out-of-range saved values are clamped to the stream range.
        assertEquals(25 to 25, VolumeKit.toggleMute(currentIndex = 0, lastAudibleIndex = 99, maxIndex = 25))
        assertEquals(0 to 1, VolumeKit.toggleMute(currentIndex = 10, lastAudibleIndex = 10, maxIndex = 0))
    }

    @Test
    fun `percent labels round and clamp`() {
        assertEquals("0%", VolumeKit.percentLabel(0f))
        assertEquals("40%", VolumeKit.percentLabel(0.4f))
        assertEquals("65%", VolumeKit.percentLabel(0.65f))
        assertEquals("100%", VolumeKit.percentLabel(1f))
        assertEquals("100%", VolumeKit.percentLabel(2f))
        assertEquals("0%", VolumeKit.percentLabel(-0.5f))
    }

    @Test
    fun `echo guard suppresses our own programmatic writes only`() {
        val guard = VolumeEchoGuard(windowMs = 200L)
        // No pending write: system changes are external.
        assertTrue(guard.shouldApplyExternal(8, 100))
        guard.noteProgrammaticSet(10, 1_000)
        // Broadcast echo of our own set within the window is ignored (repeated echoes too).
        assertFalse(guard.shouldApplyExternal(10, 1_020))
        assertFalse(guard.shouldApplyExternal(10, 1_100))
        assertFalse(guard.shouldApplyExternal(10, 1_200))
        // After the window the same index counts as a real (external) change again.
        assertTrue(guard.shouldApplyExternal(10, 1_201))
        // A different index during the window is external (e.g. hardware key right after a write).
        guard.noteProgrammaticSet(8, 2_000)
        assertTrue(guard.shouldApplyExternal(12, 2_050))
        // The external change ended the suppression window.
        assertTrue(guard.shouldApplyExternal(8, 2_060))
        // reset() drops a pending write (e.g. when the service restarts).
        guard.noteProgrammaticSet(4, 3_000)
        guard.reset()
        assertTrue(guard.shouldApplyExternal(4, 3_010))
    }
}
