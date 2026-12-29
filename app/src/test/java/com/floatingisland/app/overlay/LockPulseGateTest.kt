package com.floatingisland.app.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPulseGateTest {

    @Test
    fun `lock pulse is emitted once per lock and never replayed on wake while still locked`() {
        val gate = LockPulseGate()
        // SCREEN_OFF / keyguard shown -> "Locked" once.
        assertTrue(gate.onLocked())
        // Keyguard accessibility callback and/or SCREEN_ON while still locked -> no duplicate.
        assertFalse(gate.onLocked())
        assertFalse(gate.onLocked())
        // Locking again without unlocking in between is still the same lock session.
        assertFalse(gate.onLocked())
    }

    @Test
    fun `unlock pulse is emitted once even when keyguard callback and USER_PRESENT both report it`() {
        val gate = LockPulseGate()
        assertTrue(gate.onLocked())
        // Keyguard dismissed -> "Unlocked".
        assertTrue(gate.onUnlocked())
        // USER_PRESENT arriving later (no time limit) -> deduplicated.
        assertFalse(gate.onUnlocked())
        // Next lock starts a new cycle.
        assertTrue(gate.onLocked())
        assertTrue(gate.onUnlocked())
        assertFalse(gate.onUnlocked())
    }

    @Test
    fun `first unlock event on a fresh gate is emitted and repeated unlocks are ignored`() {
        val gate = LockPulseGate()
        assertTrue(gate.onUnlocked())
        assertFalse(gate.onUnlocked())
        assertTrue(gate.onLocked())
        assertFalse(gate.onLocked())
    }

    @Test
    fun `reset returns the gate to the unknown state`() {
        val gate = LockPulseGate()
        assertTrue(gate.onLocked())
        gate.reset()
        // After a fresh start the next lock is announced again.
        assertTrue(gate.onLocked())
        assertFalse(gate.onLocked())
    }
}
