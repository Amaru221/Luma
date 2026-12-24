package com.floatingisland.app.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.pow

/**
 * Elegant animated tick shown on the right side of every alert pulse (and next to the icon of status
 * pulses). Draw-phase only: the check mark is trimmed in with a soft overshoot pop, a faint halo ring
 * expands once it lands, and the stroke uses a light tint gradient over a rounded chip tinted with the
 * island theme colour so it always matches the palette.
 *
 * One-shot (not infinite), so it settles to a deterministic end state (golden-test friendly).
 */
@Composable
internal fun AnimatedTick(
    tint: Color,
    modifier: Modifier = Modifier,
    /** Draws the soft circular chip + hairline behind the check (alert pills); off for bare ticks. */
    chip: Boolean = true,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 700, easing = LinearEasing))
    }
    Canvas(modifier) {
        val s = size.minDimension
        if (s <= 0f) return@Canvas
        val t = progress.value.coerceIn(0f, 1f)
        val c = center

        if (chip) {
            val chipIn = ramp(t, 0f, 0.22f)
            drawCircle(color = tint.copy(alpha = 0.15f * chipIn), radius = s * 0.5f, center = c)
            drawCircle(
                color = tint.copy(alpha = 0.36f * chipIn),
                radius = s * 0.5f - s * 0.03f,
                center = c,
                style = Stroke(width = s * 0.05f),
            )
        }

        // Expanding halo ring once the check has landed (fades to nothing by t = 1).
        val halo = ramp(t, 0.44f, 1f)
        if (halo > 0f && halo < 1f) {
            drawCircle(
                color = tint.copy(alpha = (1f - halo) * 0.40f),
                radius = s * (0.5f + 0.26f * halo),
                center = c,
                style = Stroke(width = s * 0.075f * (1f - halo * 0.55f)),
            )
        }

        val draw = ramp(t, 0.08f, 0.56f)
        if (draw <= 0f) return@Canvas
        // easeOutBack pop: starts small, overshoots slightly, settles at 1.
        val x = ramp(t, 0f, 0.44f)
        val back = 1f + 2.70158f * (x - 1f).pow(3) + 1.70158f * (x - 1f).pow(2)
        val pop = 0.58f + 0.42f * back

        val box = s * 0.54f * pop
        val left = c.x - box / 2f
        val top = c.y - box / 2f
        val p1 = Offset(left + box * 0.04f, top + box * 0.54f)
        val p2 = Offset(left + box * 0.36f, top + box * 0.86f)
        val p3 = Offset(left + box * 1.00f, top + box * 0.14f)
        val full = Path().apply {
            moveTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
        }
        val measure = PathMeasure()
        measure.setPath(full, false)
        val segment = Path()
        measure.getSegment(0f, measure.length * draw, segment, true)

        val width = (s * 0.13f * (0.72f + 0.28f * pop)).coerceAtLeast(1f)
        // Soft glow under the stroke, then the crisp tint gradient check.
        drawPath(
            path = segment,
            color = tint.copy(alpha = 0.30f * draw),
            style = Stroke(width = width * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = segment,
            brush = Brush.linearGradient(
                colors = listOf(tint.lighten(0.42f), tint),
                start = Offset(left, top),
                end = Offset(left + box, top + box),
            ),
            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
