package com.floatingisland.app.ui.island

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.core.motion.IslandDimens

/**
 * Green charging contour drawn around the island capsule (P6.1): while a [ChargingItem] is the active
 * content, a luminous green line starts at the top centre of the capsule and sweeps clockwise toward
 * the right (right side -> bottom -> left side), growing with the battery percentage and closing into a
 * full ring at 100 % (its end meets the start at the top centre from the left). A soft highlight travels
 * along the drawn arc while charging.
 *
 * Efficiency: the contour path and [PathMeasure] are built once in [drawWithCache] (rebuilt only when
 * the capsule size/radius changes, e.g. during the morph) and reused by the draw phase; only the
 * segment/highlight paths are rebuilt inside draw. The shimmer phase is throttled to 30 fps and read in
 * draw, so no recomposition happens per frame. Nothing runs while [phaseOverride] is fixed.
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
        // Decorative travelling shimmer: 30 fps keeps it smooth while cutting frame work by ~3x.
        rememberThrottledPhase(durationMs = 1_700, fps = 30)
    }
    // Retargets smoothly when the battery percentage ticks (once a second at most); read in draw only.
    val progressState: State<Float> = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "ringProgress",
    )
    Spacer(
        modifier.drawWithCache {
            val geometry = buildRingGeometry(size, radiusTravel(), compactRadiusDp)
            val segments = Path()
            val shimmer = Path()
            onDrawBehind {
                drawChargingRing(
                    geometry = geometry,
                    progress = progressState.value,
                    phase = phaseState.value,
                    segments = segments,
                    shimmer = shimmer,
                )
            }
        }
    )
}

private val RingCore = Color(0xFF66F2A2)
private val RingGlow = Color(0xFF55EE9B)
private val RingShimmer = Color(0xFFEBFFF4)

/** Cached capsule contour + its [PathMeasure]; reused across frames until the capsule geometry changes. */
private class RingGeometry(
    val measure: PathMeasure,
    val perimeter: Float,
    val topCenter: Float,
)

private fun Density.buildRingGeometry(
    size: Size,
    radiusTravel: Float,
    compactRadiusDp: Float,
): RingGeometry? {
    if (size.width <= 0f || size.height <= 0f) return null
    val inset = 1.6.dp.toPx()
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height - inset
    val w = right - left
    val h = bottom - top
    if (w <= 0f || h <= 0f) return null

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
    if (perimeter <= 0f) return null
    return RingGeometry(measure = measure, perimeter = perimeter, topCenter = perimeter / 2f)
}

private fun DrawScope.drawChargingRing(
    geometry: RingGeometry?,
    progress: Float,
    phase: Float,
    segments: Path,
    shimmer: Path,
) {
    if (progress <= 0.001f || geometry == null) return
    val perimeter = geometry.perimeter
    val measure = geometry.measure
    val topCenter = geometry.topCenter

    // The path starts at the bottom centre, so the TOP centre sits exactly half the perimeter in. The
    // charging line starts at the top centre and sweeps clockwise toward the right: top centre -> right
    // side -> bottom -> left side, finishing at the top centre from the left. At 100 % it closes into a
    // complete ring around the capsule.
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

    segments.reset()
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
            shimmer.reset()
            addArc(a, b, shimmer)
            drawPath(
                path = shimmer,
                color = RingShimmer.copy(alpha = 0.92f * fadeIn),
                style = Stroke(width = 2.35.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
