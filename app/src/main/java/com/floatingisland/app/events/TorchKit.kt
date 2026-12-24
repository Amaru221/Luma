package com.floatingisland.app.events

import kotlin.math.roundToInt

/** Pure brightness → torch strength level mapping used by the real flashlight pill. */
object TorchKit {
    /** Maps a 0..1 brightness fraction to a 1..[maxLevel] torch strength level. */
    fun strengthLevel(brightness: Float, maxLevel: Int): Int {
        val max = maxLevel.coerceAtLeast(1)
        if (max == 1) return 1
        return (brightness.coerceIn(0.05f, 1f) * max).roundToInt().coerceIn(1, max)
    }

    /** Maps a torch strength level back to a 0..1 brightness fraction. */
    fun brightnessFor(level: Int, maxLevel: Int): Float {
        val max = maxLevel.coerceAtLeast(1)
        if (max == 1) return 1f
        return (level.coerceIn(1, max).toFloat() / max.toFloat()).coerceIn(0.05f, 1f)
    }
}
