package com.floatingisland.app.ui.island

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.floatingisland.core.motion.IslandDimens

/**
 * Green charging contour drawn around the island capsule (P6.1): while a [ChargingItem] is the active
 * content, a luminous green line starts at the top centre of the capsule and sweeps clockwise toward
 * the right (right side -> bottom -> left side), growing with the battery percentage and closing into a
 * full ring at 100 % (its end meets the start at the top centre from the left). A soft highlight travels
 * along the drawn arc while charging.
 *
 * Efficiency: the infinite shimmer phase and the progress/size reads happen inside the Canvas draw
 * lambda, so the animation only invalidates drawing of this overlay (no recomposition per frame). The
 * infinite transition is only composed while charging; otherwise nothing here runs.
 */
@Composable
fun ChargingRing(
    progress: Float,
    modifier: Modifier = Modifier,
    radiusTravel: () -> Float = { 0f },
    phaseOverride: Float? = null,
    compactRadiusDp: Float = IslandDimens.COMPACT_RADIUS,
) {
    val phaseState: State<Float> = if (phaseOverride != null) {
        remember(phaseOverride) { mutableFloatStateOf(phaseOverride) }
    } else {
        rememberInfiniteTransition(label = "chargingRing").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1700, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ringPhase",
        )
    }
    // Retargets smoothly when the battery percentage ticks (once a second at most); read in draw only.
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "ringProgress",
    )
    Canvas(modifier) {
        drawChargingRing(
            progress = animatedProgress,
            phase = phaseState.value,
            radiusTravel = radiusTravel(),
            compactRadiusDp = compactRadiusDp,
        )
    }
}

private val RingCore = Color(0xFF66F2A2)
private val RingGlow = Color(0xFF55EE9B)
private val RingShimmer = Color(0xFFEBFFF4)

private fun DrawScope.drawChargingRing(
    progress: Float,
    phase: Float,
    radiusTravel: Float,
    compactRadiusDp: Float = IslandDimens.COMPACT_RADIUS,
) {
    if (progress <= 0.001f || size.width <= 0f || size.height <= 0f) return

    val inset = 1.6.dp.toPx()
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height - inset
    val w = right - left
    val h = bottom - top
    if (w <= 0f || h <= 0f) return

    val shellRadius = lerp(
        compactRadiusDp,
        IslandDimens.EXPANDED_RADIUS,
        radiusTravel.coerceIn(0f, 1f),
    ).dp.toPx()
    val r = (shellRadius - inset).coerceIn(0f, minOf(w, h) / 2f)
    val cx = size.width / 2f

    // Rounded-rect perimeter starting at bottom centre and going clockwise (up the LEFT side to the top
    // centre is [0, P/2]; from the top centre down the RIGHT side back to bottom centre is [P/2, P]).
    val path = Path().apply {
        moveTo(cx, bottom)
        lineTo(left + r, bottom)
        arcTo(Rect(left, bottom - 2f * r, left + 2f * r, bottom), 90f, 90f, false)
        lineTo(left, top + r)
        arcTo(Rect(left, top, left + 2f * r, top + 2f * r), 180f, 90f, false)
        lineTo(right - r, top)
        arcTo(Rect(right - 2f * r, top, right, top + 2f * r), 270f, 90f, false)
        lineTo(right, bottom - r)
        arcTo(Rect(right - 2f * r, bottom - 2f * r, right, bottom), 0f, 90f, false)
        lineTo(cx, bottom)
        close()
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    val perimeter = measure.length
    if (perimeter <= 0f) return

    // The path starts at the bottom centre, so the TOP centre sits exactly half the perimeter in. The
    // charging line starts at the top centre and sweeps clockwise toward the right: top centre -> right
    // side -> bottom -> left side, finishing at the top centre from the left. At 100 % it closes into a
    // complete ring around the capsule.
    val topCenter = perimeter / 2f
    val arcLen = perimeter * progress.coerceIn(0f, 1f)
    if (arcLen < 0.5f) return

    fun addArc(from: Float, to: Float, dest: Path) {
        val start = (topCenter + from) % perimeter
        val stop = start + (to - from)
        if (stop <= perimeter) {
            measure.getSegment(start, stop, dest, true)
        } else {
            measure.getSegment(start, perimeter, dest, true)
            measure.getSegment(0f, stop - perimeter, dest, true)
        }
    }

    val segments = Path()
    addArc(0f, arcLen, segments)

    // Layered glow + crisp green core.
    drawPath(
        path = segments,
        color = RingGlow.copy(alpha = 0.10f),
        style = Stroke(width = 9.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = segments,
        color = RingGlow.copy(alpha = 0.24f),
        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = segments,
        color = RingCore,
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Travelling highlight running from the top centre along the drawn arc toward the growing head.
    val shimmerHalf = 8.dp.toPx()
    val shimmerLen = minOf(arcLen, shimmerHalf * 2f)
    if (shimmerLen > 1f) {
        val pos = (phase * arcLen).coerceIn(0f, arcLen)
        val a = (pos - shimmerLen / 2f).coerceAtLeast(0f)
        val b = (pos + shimmerLen / 2f).coerceAtMost(arcLen)
        if (b - a > 1f) {
            val fadeIn = (arcLen / (shimmerHalf * 2f)).coerceIn(0.35f, 1f)
            val shimmer = Path()
            addArc(a, b, shimmer)
            drawPath(
                path = shimmer,
                color = RingShimmer.copy(alpha = 0.92f * fadeIn),
                style = Stroke(width = 2.35.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
