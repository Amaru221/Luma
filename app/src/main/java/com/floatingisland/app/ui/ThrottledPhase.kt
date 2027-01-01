package com.floatingisland.app.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.isActive

/**
 * Performance helper: a looping 0..1 phase updated at most [fps] times per second instead of on every
 * display refresh. Used only by slow decorative animations (wallpaper blobs, charging hills, waveform,
 * billboard pulses); interactive morphing and gestures keep their full-refresh Compose animations.
 *
 * The state is intended to be read inside a draw/graphicsLayer lambda so updating it invalidates only
 * the draw phase (no recomposition) and pauses naturally when the screen/Composition stops producing
 * frames (screen off, hidden window).
 */
@Composable
fun rememberThrottledPhase(
    durationMs: Int,
    fps: Int = 30,
    enabled: Boolean = true,
    initialValue: Float = 0f,
): State<Float> {
    val state = remember { mutableFloatStateOf(initialValue) }
    LaunchedEffect(durationMs, fps, enabled) {
        if (!enabled || durationMs <= 0) return@LaunchedEffect
        val minIntervalNanos = 1_000_000_000L / fps.coerceAtLeast(1)
        var lastUpdateNanos = 0L
        while (isActive) {
            withInfiniteAnimationFrameNanos { frameTimeNanos ->
                if (lastUpdateNanos == 0L) {
                    lastUpdateNanos = frameTimeNanos
                } else {
                    val elapsed = frameTimeNanos - lastUpdateNanos
                    if (elapsed >= minIntervalNanos) {
                        val delta = elapsed / 1_000_000_000f * (1000f / durationMs)
                        var next = state.floatValue + delta
                        if (next >= 1f) next %= 1f
                        state.floatValue = next
                        lastUpdateNanos = frameTimeNanos
                    }
                }
            }
        }
    }
    return state
}
