package com.floatingisland.app.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp as lerpColor

/**
 * Padlock glyph with a closing / opening animation: the shackle swings up and lifts out of the body
 * (open) or swings down into it (closed). Used by the lock / unlock alerts (lockscreen) and by the
 * Tailscale pill / card (VPN connected = closed, disconnected = open).
 *
 *  - [locked] true → animates to closed; false → animates to open.
 *  - On first appearance it always starts from the opposite state, so an alert that pops up visibly
 *    closes or opens its padlock, and the Tailscale pill "snaps" shut/open whenever its state changes.
 *  - The whole drawing (colour interpolation, shackle transform) happens in the draw phase / draw
 *    lambda, so the animation never recomposes surrounding content per frame.
 */
@Composable
internal fun AnimatedPadlock(
    locked: Boolean,
    modifier: Modifier = Modifier,
    lockedTint: Color = Color(0xFF5BE38F),
    unlockedTint: Color = Color(0xFFB8C0C8),
) {
    // 0f = fully open (shackle lifted & swung out), 1f = fully closed (shackle seated in the body).
    val progress = remember { Animatable(if (locked) 0f else 1f) }
    LaunchedEffect(locked) {
        progress.animateTo(
            targetValue = if (locked) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (locked) 460 else 380,
                easing = FastOutSlowInEasing,
            ),
        )
    }
    Canvas(modifier) {
        val p = progress.value.coerceIn(0f, 1f)
        val open = 1f - p
        val color = lerpColor(unlockedTint, lockedTint, p)
        val s = size.minDimension
        val cx = size.width / 2f

        val bodyW = s * 0.58f
        val bodyH = s * 0.40f
        val bodyLeft = cx - bodyW / 2f
        val bodyTop = size.height * 0.52f

        // Body: rounded rectangle with a small keyhole dot.
        drawRoundRect(
            color = color,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(s * 0.11f, s * 0.11f),
        )
        drawCircle(
            color = Color(0xFF07130C).copy(alpha = 0.55f),
            radius = s * 0.052f,
            center = Offset(cx, bodyTop + bodyH * 0.44f),
        )

        // Shackle: inverted U whose legs meet the body top when closed.
        val r = s * 0.165f
        val baseY = bodyTop + s * 0.01f
        val arcCenterY = bodyTop - s * 0.09f - r
        val path = Path().apply {
            moveTo(cx - r, baseY)
            lineTo(cx - r, arcCenterY + r)
            arcTo(
                rect = Rect(cx - r, arcCenterY, cx + r, arcCenterY + 2f * r),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false,
            )
            lineTo(cx + r, baseY - s * 0.02f)
        }
        val stroke = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        withTransform({
            // Open: shackle lifted up and swung out to the right (hinged on the left leg).
            translate(left = s * 0.09f * open, top = -s * 0.22f * open)
            rotate(degrees = 26f * open, pivot = Offset(cx - r, baseY))
        }) {
            drawPath(path = path, color = color, style = stroke)
        }
    }
}
