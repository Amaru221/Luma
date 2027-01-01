package com.floatingisland.app.ui.island

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.core.model.TailscaleTransition

/**
 * Fixed phase for deterministic golden screenshots of the Tailscale loading ring. Null in the real
 * app (the ring rotates at 30 fps via [rememberThrottledPhase]).
 */
val LocalTailscaleLoadingPhase = compositionLocalOf<Float?> { null }

/** Localized source labels (translated by `i18n.Text`) for the in-flight Tailscale transition. */
internal fun tailscalePendingLabel(pending: TailscaleTransition): String = when (pending) {
    TailscaleTransition.Connecting -> "Conectando…"
    TailscaleTransition.Disconnecting -> "Desconectando…"
}

/** Accent used by the loading transition: green towards connected, calm sky towards disconnected. */
internal fun tailscaleTransitionColor(pending: TailscaleTransition): Color = when (pending) {
    TailscaleTransition.Connecting -> Color(0xFF5BE38F)
    TailscaleTransition.Disconnecting -> Color(0xFF9AD7FF)
}

/**
 * Small rotating arc shown while Tailscale connects or disconnects. The phase is read inside the
 * draw lambda so only drawing is invalidated (no recomposition) and throttled to 30 fps.
 */
@Composable
internal fun TailscaleLoadingRing(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF9AD7FF),
) {
    val fixedPhase = LocalTailscaleLoadingPhase.current
    if (fixedPhase != null) {
        Canvas(modifier) { drawTailscaleLoadingArc(fixedPhase, color) }
    } else {
        val phase = rememberThrottledPhase(durationMs = 950, fps = 30)
        Canvas(modifier) { drawTailscaleLoadingArc(phase.value, color) }
    }
}

private fun DrawScope.drawTailscaleLoadingArc(phase: Float, color: Color) {
    if (size.width <= 0f || size.height <= 0f) return
    val stroke = maxOf(1.35.dp.toPx(), size.minDimension * 0.11f)
    val inset = stroke / 2f
    val arcSize = Size(
        (size.width - stroke).coerceAtLeast(0f),
        (size.height - stroke).coerceAtLeast(0f),
    )
    drawArc(
        color = color.copy(alpha = 0.22f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
    drawArc(
        color = color,
        startAngle = phase * 360f - 90f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
}
