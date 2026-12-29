package com.floatingisland.app.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.floatingisland.app.data.PillContentAnimation
import com.floatingisland.app.data.PillContentVariant
import com.floatingisland.app.data.PillIconEffect
import com.floatingisland.app.data.PillIconFill
import com.floatingisland.app.data.TickGlyph
import com.floatingisland.app.data.TickShape
import kotlin.math.pow

/**
 * Elegant animated tick shown on the right side of every alert pulse (and next to the icon of status
 * pulses). Draw-phase only: the glyph pops in with a soft overshoot, a faint halo ring expands once it
 * lands, and the stroke uses a light tint gradient over a chip tinted with the island theme colour.
 *
 * The default look (check glyph + round chip) trims the check mark in exactly as before. Users can
 * personalize [glyph] (sparkle, star, heart, bolt, bell, double check, thumb) and [shape] (round,
 * rounded square, square, diamond or no chip); the chip/halo follow [tint].
 *
 * One-shot (not infinite), so it settles to a deterministic end state (golden-test friendly).
 */
@Composable
internal fun AnimatedTick(
    tint: Color,
    modifier: Modifier = Modifier,
    /** Draws the soft chip + hairline behind the glyph (alert pills); off for bare ticks. */
    chip: Boolean = true,
    glyph: TickGlyph = TickGlyph.Check,
    shape: TickShape = TickShape.Circle,
    fillStyle: PillIconFill = PillIconFill.Toned,
    effect: PillIconEffect = PillIconEffect.None,
    animation: PillContentAnimation = PillContentAnimation.Static,
    animationSpeed: Float = 1f,
    variant: PillContentVariant = PillContentVariant.Original,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 700, easing = LinearEasing))
    }
    val decorated = modifier
        .pillVariant(variant)
        .pillContentAnimation(animation, animationSpeed)
        .pillIconEffectModifier(effect, tint, shape.toChipShape())
    Box(decorated, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            if (s <= 0f) return@Canvas
            val t = progress.value.coerceIn(0f, 1f)
            val c = center
            val glyphTint = if (fillStyle == PillIconFill.Filled) Color(0xFF0B0D12) else tint

            if (chip && shape != TickShape.None && fillStyle != PillIconFill.Simple) {
                val chipIn = ramp(t, 0f, 0.22f)
                val filled = fillStyle == PillIconFill.Filled
                val fill = if (filled) tint.copy(alpha = 0.96f * chipIn) else tint.copy(alpha = 0.15f * chipIn)
                val stroke = if (filled) Color.White.copy(alpha = 0.32f * chipIn) else tint.copy(alpha = 0.36f * chipIn)
                val strokeWidth = s * 0.05f
                when (shape) {
                    TickShape.Circle -> {
                        // Original drawing, kept identical so the default tick stays pixel-perfect.
                        drawCircle(color = fill, radius = s * 0.5f, center = c)
                        drawCircle(
                            color = stroke,
                            radius = s * 0.5f - s * 0.03f,
                            center = c,
                            style = Stroke(width = strokeWidth),
                        )
                    }
                    TickShape.RoundedSquare, TickShape.Square -> {
                        val corner = if (shape == TickShape.RoundedSquare) s * 0.28f else s * 0.12f
                        val half = s * 0.5f
                        drawRoundRect(
                            color = fill,
                            topLeft = Offset(c.x - half, c.y - half),
                            size = Size(s, s),
                            cornerRadius = CornerRadius(corner, corner),
                        )
                        val inset = s * 0.03f
                        drawRoundRect(
                            color = stroke,
                            topLeft = Offset(c.x - half + inset, c.y - half + inset),
                            size = Size(s - inset * 2f, s - inset * 2f),
                            cornerRadius = CornerRadius((corner - inset).coerceAtLeast(0f), (corner - inset).coerceAtLeast(0f)),
                            style = Stroke(width = strokeWidth),
                        )
                    }
                    TickShape.Diamond -> {
                        val half = s * 0.5f
                        val diamond = Path().apply {
                            moveTo(c.x, c.y - half)
                            lineTo(c.x + half, c.y)
                            lineTo(c.x, c.y + half)
                            lineTo(c.x - half, c.y)
                            close()
                        }
                        drawPath(diamond, color = fill)
                        // Slightly inset hairline so the diamond outline stays inside the bounds.
                        val inner = s * 0.46f
                        val outline = Path().apply {
                            moveTo(c.x, c.y - inner)
                            lineTo(c.x + inner, c.y)
                            lineTo(c.x, c.y + inner)
                            lineTo(c.x - inner, c.y)
                            close()
                        }
                        drawPath(outline, color = stroke, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
                    }
                    TickShape.None -> Unit
                }
            }

            // Expanding halo ring once the glyph has landed (fades to nothing by t = 1).
            val halo = ramp(t, 0.44f, 1f)
            if (halo > 0f && halo < 1f) {
                drawCircle(
                    color = tint.copy(alpha = (1f - halo) * 0.40f),
                    radius = s * (0.5f + 0.26f * halo),
                    center = c,
                    style = Stroke(width = s * 0.075f * (1f - halo * 0.55f)),
                )
            }

            // The original trimmed check mark (also used for the other shapes when glyph == Check).
            if (glyph == TickGlyph.Check) {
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
                if (fillStyle != PillIconFill.Filled) {
                    drawPath(
                        path = segment,
                        color = glyphTint.copy(alpha = 0.30f * draw),
                        style = Stroke(width = width * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                drawPath(
                    path = segment,
                    brush = Brush.linearGradient(
                        colors = listOf(glyphTint.lighten(0.42f), glyphTint),
                        start = Offset(left, top),
                        end = Offset(left + box, top + box),
                    ),
                    style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }

        // Alternative glyphs: Material vector that pops in with the same easeOutBack overshoot while the
        // chip and halo above animate on the draw phase.
        if (glyph != TickGlyph.Check) {
            val t = progress.value.coerceIn(0f, 1f)
            val appear = ramp(t, 0.08f, 0.56f)
            if (appear > 0f) {
                val x = ramp(t, 0f, 0.44f)
                val back = 1f + 2.70158f * (x - 1f).pow(3) + 1.70158f * (x - 1f).pow(2)
                val pop = 0.58f + 0.42f * back
                val fraction = if (shape == TickShape.None) 0.66f else 0.52f
                Icon(
                    imageVector = tickGlyphVector(glyph),
                    contentDescription = null,
                    tint = if (fillStyle == PillIconFill.Filled) Color(0xFF0B0D12) else tint.lighten(0.12f),
                    modifier = Modifier
                        .fillMaxSize(fraction)
                        .graphicsLayer {
                            alpha = appear
                            scaleX = pop
                            scaleY = pop
                        },
                )
            }
        }
    }
}

private fun TickShape.toChipShape(): androidx.compose.ui.graphics.Shape = when (this) {
    TickShape.Circle -> androidx.compose.foundation.shape.CircleShape
    TickShape.RoundedSquare -> androidx.compose.foundation.shape.RoundedCornerShape(percent = 30)
    TickShape.Square -> androidx.compose.foundation.shape.RoundedCornerShape(percent = 14)
    TickShape.Diamond -> androidx.compose.foundation.shape.CircleShape
    TickShape.None -> androidx.compose.foundation.shape.CircleShape
}
