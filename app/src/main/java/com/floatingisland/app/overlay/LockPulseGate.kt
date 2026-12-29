package com.floatingisland.app.overlay

/**
 * Deduplicates the lock/unlock status pulses so every transition is announced exactly once:
 *  - "Locked" when the phone becomes locked (screen off or keyguard shown). Waking the screen while it is
 *    still locked must NOT replay it.
 *  - "Unlocked" when the keyguard is dismissed / USER_PRESENT arrives. Both callbacks can report the same
 *    unlock, so only the first one emits the pulse.
 */
class LockPulseGate {
    private enum class State { Unknown, Locked, Unlocked }

    private var state = State.Unknown

    /** Returns true only on the unlocked -> locked transition (or the first reading). */
    fun onLocked(): Boolean {
        if (state == State.Locked) return false
        state = State.Locked
        return true
    }

    /** Returns true only on the locked -> unlocked transition (or the first reading). */
    fun onUnlocked(): Boolean {
        if (state == State.Unlocked) return false
        state = State.Unlocked
        return true
    }

    fun reset() {
        state = State.Unknown
    }
}
