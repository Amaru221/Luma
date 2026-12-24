package com.floatingisland.core.motion

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/** A spring expressed the same way Compose does: natural frequency from stiffness, damping ratio ζ. */
data class SpringTokens(val stiffness: Float, val dampingRatio: Float) {
    val overshootFraction: Float get() = overshootFraction(dampingRatio)
}

fun overshootFraction(dampingRatio: Float): Float {
    if (dampingRatio >= 1f) return 0f
    val z = dampingRatio.coerceAtLeast(0.01f)
    return exp(-PI.toFloat() * z / sqrt(1f - z * z))
}

/**
 * Unit step response of a damped spring at [timeMs], equal to the fraction of the distance travelled
 * (may exceed 1 while overshooting).
 */
fun springProgressAt(stiffness: Float, dampingRatio: Float, timeMs: Float): Float {
    if (timeMs <= 0f || stiffness <= 0f) return 0f
    val w0 = sqrt(stiffness.toDouble())
    val t = timeMs / 1000.0
    val z = dampingRatio.toDouble().coerceAtLeast(0.01)
    return if (z < 1.0) {
        val wd = w0 * sqrt(1.0 - z * z)
        (1.0 - exp(-z * w0 * t) * (cos(wd * t) + z / sqrt(1.0 - z * z) * sin(wd * t))).toFloat()
    } else {
        (1.0 - exp(-w0 * t) * (1.0 + w0 * t)).toFloat()
    }
}

/** Time (ms) until the spring first reaches [progress] of its travel. Binary search over [0, 5 s]. */
fun springTimeToProgressMs(stiffness: Float, dampingRatio: Float, progress: Float): Int {
    val target = progress.coerceIn(0f, 1f)
    if (target <= 0f) return 0
    var lo = 0f
    var hi = 5_000f
    repeat(40) {
        val mid = (lo + hi) / 2f
        if (springProgressAt(stiffness, dampingRatio, mid) < target) lo = mid else hi = mid
    }
    return ((lo + hi) / 2f).toInt()
}

/** Time (ms) for the spring envelope to fall under [epsilon] of the total travel. */
fun springSettleTimeMs(stiffness: Float, dampingRatio: Float, epsilon: Float = 0.005f): Int {
    val w0 = sqrt(stiffness.toDouble())
    val z = dampingRatio.toDouble().coerceAtLeast(0.01)
    return (ln(1.0 / epsilon) / (z * w0) * 1000.0).toInt()
}

/**
 * All motion numbers of the island. Ratios / stiffness follow Compose semantics, so the UI can hand
 * them straight to [androidx.compose.animation.core.SpringSpec] without conversion.
 */
object IslandMotionTokens {
    // Geometry springs
    val Expand = SpringTokens(stiffness = 380f, dampingRatio = 0.80f)              // ~1.5 % overshoot
    val CollapseWidth = SpringTokens(stiffness = 300f, dampingRatio = 0.72f)       // ~3.8 % overshoot
    val CollapseHeight = SpringTokens(stiffness = 300f, dampingRatio = 1.00f)      // no bounce
    val ContentSwap = SpringTokens(stiffness = 420f, dampingRatio = 0.82f)         // width change between compact items

    // State springs
    val Appear = SpringTokens(stiffness = 500f, dampingRatio = 0.75f)              // scale + fade in
    val Disappear = SpringTokens(stiffness = 420f, dampingRatio = 1.00f)
    val AlertPulse = SpringTokens(stiffness = 600f, dampingRatio = 0.55f)          // ~12.6 % overshoot
    val DragDismiss = SpringTokens(stiffness = 260f, dampingRatio = 0.90f)
    val DragCancel = SpringTokens(stiffness = 420f, dampingRatio = 0.70f)

    // Content windows as a function of the morph travel (0 = compact, 1 = expanded).
    // Expand: pill content leaves first (0 -> 0.25), card content arrives 0.10 -> 0.90.
    // Collapse is the same curve backwards, so the pill reappears during the last part of the shrink.
    const val PILL_FADE_START = 0.06f
    const val PILL_FADE_END = 0.40f
    const val CARD_FADE_START = 0.14f
    const val CARD_FADE_END = 0.68f
    const val CARD_SCALE_FROM = 0.92f
    const val PILL_SCALE_TO = 0.86f

    // Gesture numbers
    const val DRAG_START_SLOP_DP = 8f
    const val SWIPE_DISMISS_FRACTION = 0.30f
    const val SWIPE_DISMISS_VELOCITY_DP = 900f
    const val DRAG_RESISTANCE = 0.55f
    const val COMPACT_SWIPE_DP = 30f
    const val COMPACT_SWIPE_VELOCITY_DP = 520f

    // Alert hold fallback when an alert does not define its own duration
    const val DEFAULT_ALERT_HOLD_MS = 2_400L
}
