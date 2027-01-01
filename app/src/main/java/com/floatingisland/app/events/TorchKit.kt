package com.floatingisland.app.events

import kotlin.math.roundToInt

/** Pure brightness -> torch strength level mapping used by the real flashlight pill. */
object TorchKit {

    /** One camera with a flash unit and the torch strength levels its HAL advertises. */
    data class CameraCandidate(
        val id: String,
        val maxStrength: Int,
        val rear: Boolean,
    )

    /**
     * Picks the flash camera to control: the one with the highest advertised strength range (some
     * phones expose several flash cameras and only one supports torch strength levels), preferring
     * a rear camera on ties and preserving the platform order afterwards.
     */
    fun bestCamera(candidates: List<CameraCandidate>): CameraCandidate? =
        candidates.sortedWith(
            compareByDescending<CameraCandidate> { it.maxStrength }.thenByDescending { it.rear }
        ).firstOrNull()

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
