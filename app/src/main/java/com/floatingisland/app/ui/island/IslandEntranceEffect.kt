package com.floatingisland.app.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.EntranceEffect
import com.floatingisland.core.motion.IslandDimens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** How long the entrance flourish lasts (ms). Shorter than every alert hold, so it always completes. */
internal const val ENTRANCE_EFFECT_DURATION_MS = 1150

/**
 * Entrance flourish played around the capsule when an alert pulse or a card enters the stage.
 *
 * Draw-phase only (the animation progress is read inside the Canvas draw lambda, so there is zero
 * recomposition per frame and zero cost once the animation finished: the canvas draws nothing at t = 1).
 * It is placed behind the shell, so glows/rings emanate from behind the black capsule and the capsule
 * keeps its crisp silhouette while the effect expands around it.
 *
 * The shell geometry comes straight from the shared motion controller, so the effect follows the morph
 * (compact pill → alert pill → card) instead of assuming a fixed rect.
 */
@Composable
internal fun IslandEntranceEffect(
    effect: EntranceEffect,
    trigger: String?,
    controller: IslandStageController,
    topMarginDp: Float,
    expandedWidthDp: Float,
    accent: Color,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    modifier: Modifier = Modifier,
) {
    if (effect == EntranceEffect.None) return
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger, effect) {
        if (trigger == null) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(ENTRANCE_EFFECT_DURATION_MS, easing = LinearEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val travel = controller.effectiveTravel().coerceIn(0f, 1f)
        val travelW = minOf(controller.effectiveWidthTravel(), travel).coerceIn(0f, 1f)
        val w = lerp(controller.compactWidth.value, expandedWidthDp, travelW).dp.toPx()
        val h = lerp(IslandDimens.COMPACT_HEIGHT, controller.expandedHeight.value, travel).dp.toPx()
        val top = topMarginDp.dp.toPx()
        val left = (size.width - w) / 2f
        val rect = Rect(left, top, left + w, top + h)
        val radius = lerp(
            IslandDimens.COMPACT_RADIUS,
            IslandDimens.EXPANDED_RADIUS,
            controller.effectiveRadiusTravel().coerceIn(0f, 1f),
        ).dp.toPx()
        drawEntranceEffect(effect, t, rect, radius, accent, primary, secondary, tertiary)
    }
}

internal fun DrawScope.drawEntranceEffect(
    effect: EntranceEffect,
    t: Float,
    rect: Rect,
    radius: Float,
    accent: Color,
    primary: Color,
    secondary: Color,
    tertiary: Color,
) {
    when (effect) {
        EntranceEffect.Sparks -> drawSparks(t, rect, radius, accent, primary, secondary, tertiary)
        EntranceEffect.Radar -> drawRadar(t, rect, radius, accent, primary)
        EntranceEffect.Wave -> drawWave(t, rect, accent, primary, secondary)
        EntranceEffect.Halo -> drawHalo(t, rect, radius, accent, primary, tertiary)
        EntranceEffect.Pixels -> drawPixels(t, rect, accent, primary, secondary, tertiary)
        EntranceEffect.Vice -> drawVice(t, rect, radius)
        EntranceEffect.Halftone -> drawHalftone(t, rect, accent, primary)
        EntranceEffect.None -> Unit
    }
}

/** "Chispas": small bright sparks shot from the capsule outline, with a short tail and a little gravity. */
private fun DrawScope.drawSparks(
    t: Float,
    rect: Rect,
    radius: Float,
    accent: Color,
    primary: Color,
    secondary: Color,
    tertiary: Color,
) {
    val rnd = Random(20_261_224)
    val palette = listOf(primary, accent.lighten(0.24f), Color.White, secondary, tertiary, primary.lighten(0.3f))
    val maxDist = 62.dp.toPx()
    val gravity = 30.dp.toPx()
    val stroke = 1.6.dp.toPx()
    repeat(46) {
        val side = rnd.nextInt(4)
        val u = rnd.nextFloat()
        val origin = when (side) {
            0 -> Offset(lerp(rect.left + radius, rect.right - radius, u), rect.top)
            1 -> Offset(lerp(rect.left + radius, rect.right - radius, u), rect.bottom)
            2 -> Offset(rect.left, lerp(rect.top + radius, rect.bottom - radius, u))
            else -> Offset(rect.right, lerp(rect.top + radius, rect.bottom - radius, u))
        }
        val dir = when (side) {
            0 -> Offset((u - 0.5f) * 1.15f, -1f)
            1 -> Offset((u - 0.5f) * 1.0f, 0.62f)
            2 -> Offset(-1f, (u - 0.5f) * 0.95f)
            else -> Offset(1f, (u - 0.5f) * 0.95f)
        }
        val norm = dir.getDistance().coerceAtLeast(0.001f)
        val unit = Offset(dir.x / norm, dir.y / norm)
        val speed = maxDist * (0.45f + rnd.nextFloat() * 0.75f)
        val delay = rnd.nextFloat() * 0.16f
        val color = palette[rnd.nextInt(palette.size)]
        val bead = (1.1f + rnd.nextFloat() * 1.3f).dp.toPx()
        if (t < delay) return@repeat
        val lp = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        val e = 1f - (1f - lp).pow(2.6f)
        val alpha = (1f - lp).pow(1.15f)
        val pos = Offset(
            origin.x + unit.x * speed * e,
            origin.y + unit.y * speed * e + gravity * lp * lp,
        )
        // Tail behind the bead along the opposite of the travel direction.
        val tail = speed * 0.16f * e
        drawLine(
            color = color.copy(alpha = alpha * 0.55f),
            start = Offset(pos.x - unit.x * tail, pos.y - unit.y * tail + gravity * 0.10f * lp),
            end = pos,
            strokeWidth = stroke * (0.6f + 0.4f * (1f - lp)),
            cap = StrokeCap.Round,
        )
        drawCircle(color = color.copy(alpha = alpha), radius = bead, center = pos)
    }
}

/** "Radar": three rounded pings expanding from the capsule plus a rotating sweep beam behind it. */
private fun DrawScope.drawRadar(
    t: Float,
    rect: Rect,
    radius: Float,
    accent: Color,
    primary: Color,
) {
    val cx = rect.center.x
    val cy = rect.center.y
    val maxInflate = 46.dp.toPx()
    val ping = 1.7.dp.toPx()
    for (i in 0..2) {
        val lp = ((t - i * 0.13f) / 0.74f).coerceIn(0f, 1f)
        if (lp <= 0f || lp >= 1f) continue
        val e = 1f - (1f - lp).pow(2f)
        val inflate = maxInflate * e
        val color = if (i == 0) accent else primary
        val alpha = (1f - lp).pow(1.1f) * 0.62f
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(rect.left - inflate, rect.top - inflate),
            size = Size(rect.width + 2f * inflate, rect.height + 2f * inflate),
            cornerRadius = CornerRadius(radius + inflate, radius + inflate),
            style = Stroke(width = ping * (0.55f + 0.45f * (1f - lp)), cap = StrokeCap.Round),
        )
    }
    // Sweep beam: a wedge around the capsule centre using a sweep gradient for the trailing fade.
    val beamR = maxInflate * 1.5f + maxOf(rect.width, rect.height) * 0.5f
    val angle = -90f + 396f * t
    val half = 32f
    val alpha = (1f - t).pow(1.05f) * 0.46f
    if (alpha > 0.01f) {
        val wedge = Path().apply {
            moveTo(cx, cy)
            arcTo(Rect(cx - beamR, cy - beamR, cx + beamR, cy + beamR), angle - half, half * 2f, false)
            close()
        }
        drawPath(
            path = wedge,
            brush = Brush.sweepGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = alpha * 0.55f), accent.copy(alpha = alpha)),
                center = Offset(cx, cy),
            ),
        )
        val rad = angle * PI.toFloat() / 180f
        drawLine(
            color = accent.copy(alpha = alpha * 1.6f),
            start = Offset(cx + cos(rad) * (rect.width * 0.36f), cy + sin(rad) * (rect.height * 0.36f)),
            end = Offset(cx + cos(rad) * beamR, cy + sin(rad) * beamR),
            strokeWidth = ping * 0.8f,
            cap = StrokeCap.Round,
        )
    }
}

/** "Ondulado": three sinusoidal ripples travelling outward above and below the capsule. */
private fun DrawScope.drawWave(
    t: Float,
    rect: Rect,
    accent: Color,
    primary: Color,
    secondary: Color,
) {
    val stroke = 1.8.dp.toPx()
    val wavelength = 26.dp.toPx()
    val step = 3.dp.toPx()
    val colors = listOf(primary, accent, secondary)
    for (layer in 0..2) {
        val delay = layer * 0.13f
        if (t < delay) continue
        val lp = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (lp >= 1f) continue
        val e = 1f - (1f - lp).pow(2.1f)
        val alpha = (1f - lp) * 0.80f
        val amp = (3.3f * (0.40f + 0.60f * (1f - lp))).dp.toPx()
        val spread = 30.dp.toPx() * e
        val color = colors[layer]
        for (topSide in booleanArrayOf(true, false)) {
            val baseY = if (topSide) rect.top - 5.dp.toPx() - spread * 0.55f else rect.bottom + 5.dp.toPx() + spread * 0.55f
            val dirAmp = if (topSide) -1f else 1f
            val leftX = rect.left - 12.dp.toPx() - spread * 0.38f
            val rightX = rect.right + 12.dp.toPx() + spread * 0.38f
            val path = Path()
            var x = leftX
            var first = true
            while (x <= rightX) {
                val phase = ((x - rect.left) / wavelength) * 2f * PI.toFloat() + lp * 10f + layer * 1.7f
                val y = baseY + sin(phase) * amp * dirAmp
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += step
            }
            val waveBrush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = alpha), Color.Transparent),
                startX = leftX,
                endX = rightX,
            )
            // Soft glow under the crisp ripple so it reads on light and dark wallpapers alike.
            drawPath(
                path = path,
                brush = waveBrush,
                style = Stroke(width = stroke * 2.6f, cap = StrokeCap.Round),
                alpha = 0.34f,
            )
            drawPath(
                path = path,
                brush = waveBrush,
                style = Stroke(width = stroke * (1f - 0.25f * layer) * 1.25f, cap = StrokeCap.Round),
            )
        }
    }
}

/** "Halo": three soft radial glows with a thin luminous ring each, breathing out from the capsule. */
private fun DrawScope.drawHalo(
    t: Float,
    rect: Rect,
    radius: Float,
    accent: Color,
    primary: Color,
    tertiary: Color,
) {
    val cx = rect.center.x
    val cy = rect.center.y
    val baseRx = rect.width / 2f
    val baseRy = rect.height / 2f
    val pairs = listOf(primary to accent, accent to primary, tertiary to primary)
    val ringStroke = 1.4.dp.toPx()
    for (i in 0..2) {
        val delay = i * 0.11f
        if (t < delay) continue
        val lp = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (lp >= 1f) continue
        val e = 1f - (1f - lp).pow(2.3f)
        val inflate = (8f + 24f * i).dp.toPx() * e
        val alpha = (1f - lp).pow(1.35f) * (if (i == 0) 0.36f else 0.24f)
        val (glow, ring) = pairs[i]
        val rx = baseRx + inflate
        val ry = baseRy + inflate
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = alpha), glow.copy(alpha = alpha * 0.38f), Color.Transparent),
                center = Offset(cx, cy),
                radius = maxOf(rx, ry),
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
        )
        val ringInflate = inflate * 0.45f
        drawRoundRect(
            color = ring.copy(alpha = alpha * 1.5f),
            topLeft = Offset(rect.left - ringInflate, rect.top - ringInflate),
            size = Size(rect.width + 2f * ringInflate, rect.height + 2f * ringInflate),
            cornerRadius = CornerRadius(radius + ringInflate, radius + ringInflate),
            style = Stroke(width = ringStroke, cap = StrokeCap.Round),
        )
    }
}

/** "Pixels": deterministic pixel dust pushed away from the capsule edges, each square fading on its own beat. */
private fun DrawScope.drawPixels(
    t: Float,
    rect: Rect,
    accent: Color,
    primary: Color,
    secondary: Color,
    tertiary: Color,
) {
    val rnd = Random(77_031)
    val cell = 8.dp.toPx()
    val pad = 30.dp.toPx()
    val area = Rect(rect.left - pad, rect.top - pad, rect.right + pad, rect.bottom + pad)
    val cols = (area.width / cell).roundToInt().coerceAtLeast(1)
    val rows = (area.height / cell).roundToInt().coerceAtLeast(1)
    val palette = listOf(primary, accent, secondary, Color.White, tertiary)
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val roll = rnd.nextFloat()
            val speed = 0.55f + rnd.nextFloat() * 0.85f
            val delay = rnd.nextFloat() * 0.14f
            val color = palette[rnd.nextInt(palette.size)]
            if (roll > 0.36f) continue
            val x = area.left + (c + 0.5f) * cell
            val y = area.top + (r + 0.5f) * cell
            val dx = maxOf(rect.left - x, 0f, x - rect.right)
            val dy = maxOf(rect.top - y, 0f, y - rect.bottom)
            val dist = sqrt(dx * dx + dy * dy)
            if (dist <= 0f) continue
            if (t < delay) continue
            val lp = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
            if (lp >= 1f) continue
            val e = 1f - (1f - lp).pow(2.1f)
            val nx = when {
                x < rect.left -> -1f
                x > rect.right -> 1f
                else -> 0f
            }
            val ny = when {
                y < rect.top -> -1f
                y > rect.bottom -> 1f
                else -> 0f
            }
            val push = dist * 0.85f * e * speed
            val ox = x + nx * push
            val oy = y + ny * push
            val side = cell * (0.46f + 0.34f * (1f - lp)) * (0.72f + 0.28f * speed.coerceAtMost(1.3f))
            val alpha = ((1f - lp) * 0.92f).coerceIn(0f, 1f)
            drawRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(ox - side / 2f, oy - side / 2f),
                size = Size(side, side),
            )
        }
    }
}

/** "Vice": Vice City sunset — hot pink + cyan neon outlines, purple/sunset glow and speed streaks. */
private fun DrawScope.drawVice(t: Float, rect: Rect, radius: Float) {
    val rnd = Random(1986)
    val pink = Color(0xFFFF2E93)
    val cyan = Color(0xFF22E4FF)
    val orange = Color(0xFFFF9A3D)
    val purple = Color(0xFF8B5CFF)
    val e = 1f - (1f - t).pow(2.2f)
    val fade = (1f - t).pow(1.15f)
    val cx = rect.center.x

    // Sunset gradient glow behind the capsule: pink → purple → cyan.
    val glowInflate = (12f + 22f * e).dp.toPx()
    val glowRect = Rect(
        rect.left - glowInflate,
        rect.top - glowInflate,
        rect.right + glowInflate,
        rect.bottom + glowInflate,
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                pink.copy(alpha = 0.34f * fade),
                purple.copy(alpha = 0.18f * fade),
                cyan.copy(alpha = 0.30f * fade),
            ),
            startY = glowRect.top,
            endY = glowRect.bottom,
        ),
        topLeft = glowRect.topLeft,
        size = glowRect.size,
        cornerRadius = CornerRadius(radius + glowInflate, radius + glowInflate),
    )
    // Neon outlines: pink outside, cyan inside, both expanding and fading.
    val outer = 15.dp.toPx() * e
    drawRoundRect(
        color = pink.copy(alpha = 0.88f * fade),
        topLeft = Offset(rect.left - outer, rect.top - outer),
        size = Size(rect.width + 2f * outer, rect.height + 2f * outer),
        cornerRadius = CornerRadius(radius + outer, radius + outer),
        style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round),
    )
    val inner = 7.dp.toPx() * e
    drawRoundRect(
        color = cyan.copy(alpha = 0.88f * fade),
        topLeft = Offset(rect.left - inner, rect.top - inner),
        size = Size(rect.width + 2f * inner, rect.height + 2f * inner),
        cornerRadius = CornerRadius(radius + inner, radius + inner),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
    )
    // Retro speed streaks shooting left and right from the capsule.
    repeat(14) {
        val yFrac = rnd.nextFloat()
        val len = (18f + rnd.nextFloat() * 36f).dp.toPx()
        val y = lerp(rect.top - 12.dp.toPx(), rect.bottom + 12.dp.toPx(), yFrac)
        val leftSide = rnd.nextBoolean()
        val dir = if (leftSide) -1f else 1f
        val travel = (rect.width / 2f + 24.dp.toPx() + rnd.nextFloat() * 30.dp.toPx()) * e
        val startX = cx + dir * travel
        val endX = startX + dir * len * (0.35f + 0.65f * e)
        val c = when (rnd.nextInt(3)) {
            0 -> pink
            1 -> cyan
            else -> orange
        }
        drawLine(
            color = c.copy(alpha = (0.85f * fade).coerceIn(0f, 1f)),
            start = Offset(startX, y),
            end = Offset(endX, y),
            strokeWidth = (1.4f + rnd.nextFloat() * 1.2f).dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/** "Halftone": comic-style dot field around the capsule; dots are bigger near the edge and fade outward. */
private fun DrawScope.drawHalftone(
    t: Float,
    rect: Rect,
    accent: Color,
    primary: Color,
) {
    val e = 1f - (1f - t).pow(2f)
    val fade = (1f - t).pow(1.2f)
    val spacing = 8.5.dp.toPx()
    val reach = 42.dp.toPx()
    val reachWithPad = reach + 14.dp.toPx()
    val cols = (rect.width / spacing).roundToInt() + 14
    val rows = (rect.height / spacing).roundToInt() + 14
    val originX = rect.center.x - cols * spacing / 2f
    val originY = rect.center.y - rows * spacing / 2f
    val maxRadius = 3.6.dp.toPx()
    val minRadius = 0.55.dp.toPx()
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val x = originX + (c + 0.5f) * spacing + if (r % 2 == 1) spacing / 2f else 0f
            val y = originY + (r + 0.5f) * spacing
            val dx = maxOf(rect.left - x, 0f, x - rect.right)
            val dy = maxOf(rect.top - y, 0f, y - rect.bottom)
            val dist = sqrt(dx * dx + dy * dy)
            if (dist <= 0f || dist > reachWithPad) continue
            val near = (1f - dist / reachWithPad).coerceIn(0f, 1f)
            val radius = maxRadius * near * e + minRadius * near
            val alpha = (fade * (0.25f + 0.75f * near) * 0.9f).coerceIn(0f, 1f)
            val color = if ((r + c) % 5 == 0) accent else primary
            drawCircle(color = color.copy(alpha = alpha), radius = radius, center = Offset(x, y))
        }
    }
}
