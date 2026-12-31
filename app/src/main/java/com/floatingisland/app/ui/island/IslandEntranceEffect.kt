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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.EntranceEffect
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.motion.IslandDimens
import kotlin.math.PI
import kotlin.math.abs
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
    offsetXDp: Float = 0f,
    offsetYDp: Float = 0f,
    compactHeightDp: Float = IslandDimens.COMPACT_HEIGHT,
    compactRadiusDp: Float = IslandDimens.COMPACT_RADIUS,
) {
    if (effect == EntranceEffect.None) return
    val progress = remember { Animatable(1f) }
    // Remember the previous trigger so the compact pill that returns after an alert or after collapsing
    // its own card does not replay the flourish as a fresh entrance.
    val previousTrigger = remember { arrayOfNulls<String>(1) }
    LaunchedEffect(trigger, effect) {
        val prev = previousTrigger[0]
        previousTrigger[0] = trigger
        if (trigger == null) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val returningFromStage = when {
            prev != null && prev.startsWith("alert:") && trigger.startsWith("compact:") -> {
                val previousKey = prev.substringAfter('|', "")
                previousKey.isNotEmpty() &&
                    trigger.removePrefix("compact:").substringBeforeLast(':') == previousKey
            }
            prev != null && prev.startsWith("expanded:") && trigger.startsWith("compact:") -> {
                trigger.removePrefix("compact:").substringBeforeLast(':') == prev.removePrefix("expanded:")
            }
            // Returning from a transient compact notice to the pill underneath is not a fresh entrance.
            prev != null && prev.startsWith("compact:notice:") && trigger.startsWith("compact:") &&
                !trigger.startsWith("compact:notice:") -> true
            else -> false
        }
        if (returningFromStage) {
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
        val h = lerp(compactHeightDp, controller.expandedHeight.value, travel).dp.toPx()
        // The pill displacement fades out with travel, matching the placement of expanded cards (centred).
        val offsetFactor = 1f - travel.coerceIn(0f, 1f)
        val top = topMarginDp.dp.toPx() + offsetYDp.dp.toPx() * offsetFactor
        val left = (size.width - w) / 2f + offsetXDp.dp.toPx() * offsetFactor
        val rect = Rect(left, top, left + w, top + h)
        val radius = lerp(
            compactRadiusDp,
            IslandDimens.EXPANDED_RADIUS,
            controller.effectiveRadiusTravel().coerceIn(0f, 1f),
        ).dp.toPx()
        drawEntranceEffect(effect, t, rect, radius, accent, primary, secondary, tertiary)
    }
}

/** Default Automatic accent for a compact pill's entrance: its own brand/state colour, or theme primary. */
internal fun itemEntranceAccent(item: IslandItem?, fallback: Color): Color = when (item) {
    is NotificationItem -> Color(item.accent)
    is CallItem -> Color(item.origin.accent)
    is ChargingItem -> Color(0xFF5BE38F)
    is NoticeItem -> Color(item.alert.accent)
    else -> fallback
}

/** Resolved four-colour palette of an entrance flourish. */
internal data class EntranceColors(
    val accent: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
)

/**
 * Resolves the palette for one entrance effect. [IconColorOption.Auto] keeps the alert's own accent
 * (or the theme primary for cards) and the palette's secondary/tertiary tones; an explicit colour tints
 * the whole flourish with tonal variants so gradients keep depth. Vice City ignores the choice and
 * always keeps its fixed pink/cyan/orange/purple palette.
 */
internal fun entranceEffectColors(
    effect: EntranceEffect,
    accent: Color,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    colorChoice: IconColorOption,
): EntranceColors {
    val argb = colorChoice.argb
    if (effect == EntranceEffect.Vice || colorChoice == IconColorOption.Auto || argb == null) {
        return EntranceColors(accent, primary, secondary, tertiary)
    }
    val base = Color(argb)
    return EntranceColors(
        accent = base,
        primary = base,
        secondary = base.lighten(0.32f),
        tertiary = lerpColor(base, Color.Black, 0.22f),
    )
}

/** Short human description shared by the Home selector and the per-pill entrance tab. */
internal fun entranceEffectDescription(effect: EntranceEffect): String = when (effect) {
    EntranceEffect.None -> "Ninguna: solo el morph de siempre, como hasta ahora."
    EntranceEffect.Sparks -> "Chispas: estallido de brasas con cola, halo, destellos en cruz y polvo que sube desde la cápsula."
    EntranceEffect.Radar -> "Radar: anillos que se expanden, haz barrido con estela, aguja luminosa y ecos que se encienden a su paso."
    EntranceEffect.Wave -> "Ondulado: olas sinusoidales con halo, brillo en las crestas y cuentas de luz que se alejan por arriba y por abajo."
    EntranceEffect.Halo -> "Halo: halos de luz suaves con un anillo fino que respiran hacia fuera."
    EntranceEffect.Pixels -> "Pixels: polvo de píxeles que sale empujado desde los bordes de la píldora."
    EntranceEffect.Vice -> "Vice City: neón rosa y cian, resplandor atardecer y estelas de velocidad ochenteras."
    EntranceEffect.Halftone -> "Halftone: trama de puntos tipo cómic, más grandes cerca de la cápsula y difuminados hacia fuera."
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

/**
 * "Chispas": a quick radial glow plus sparks shot from the capsule outline. Bigger embers carry a
 * three-step fading tail, a soft halo and (every few) a four-point twinkle; fine dust drifts up.
 */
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
    val maxDist = 74.dp.toPx()
    val gravity = 34.dp.toPx()
    val stroke = 1.5.dp.toPx()
    val cx = rect.center.x
    val cy = rect.center.y

    // Warm radial pulse behind the capsule, like a match catching.
    val ease = 1f - (1f - t).pow(2.2f)
    val haloAlpha = (1f - t).pow(1.7f) * 0.22f
    if (haloAlpha > 0.01f) {
        val rx = rect.width * 0.5f + 20.dp.toPx() * ease
        val ry = rect.height * 0.5f + 15.dp.toPx() * ease
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = haloAlpha), accent.copy(alpha = haloAlpha * 0.32f), Color.Transparent),
                center = Offset(cx, cy),
                radius = maxOf(rx, ry) * 1.12f,
            ),
            topLeft = Offset(cx - rx * 1.12f, cy - ry * 1.12f),
            size = Size(rx * 2.24f, ry * 2.24f),
        )
    }

    repeat(58) { index ->
        val side = rnd.nextInt(4)
        val u = rnd.nextFloat()
        val origin = when (side) {
            0 -> Offset(lerp(rect.left + radius, rect.right - radius, u), rect.top)
            1 -> Offset(lerp(rect.left + radius, rect.right - radius, u), rect.bottom)
            2 -> Offset(rect.left, lerp(rect.top + radius, rect.bottom - radius, u))
            else -> Offset(rect.right, lerp(rect.top + radius, rect.bottom - radius, u))
        }
        val dir = when (side) {
            0 -> Offset((u - 0.5f) * 1.35f, -1f)
            1 -> Offset((u - 0.5f) * 1.05f, 0.72f)
            2 -> Offset(-1f, (u - 0.5f) * 1.05f)
            else -> Offset(1f, (u - 0.5f) * 1.05f)
        }
        val norm = dir.getDistance().coerceAtLeast(0.001f)
        val unit = Offset(dir.x / norm, dir.y / norm)
        val speed = maxDist * (0.38f + rnd.nextFloat() * 0.86f)
        val delay = rnd.nextFloat() * 0.20f
        val swirl = (rnd.nextFloat() - 0.5f) * 0.55f
        val color = palette[rnd.nextInt(palette.size)]
        val isStar = index % 7 == 0
        val bead = (if (isStar) 1.7f + rnd.nextFloat() * 1.2f else 1.0f + rnd.nextFloat() * 1.2f).dp.toPx()
        if (t < delay) return@repeat
        val lp = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        val e = 1f - (1f - lp).pow(2.4f)
        val alpha = (1f - lp).pow(1.25f)
        val travel = speed * e
        val perp = Offset(-unit.y, unit.x)
        val pos = Offset(
            origin.x + unit.x * travel + perp.x * swirl * 12.dp.toPx() * lp,
            origin.y + unit.y * travel + perp.y * swirl * 12.dp.toPx() * lp + gravity * lp * lp,
        )
        // Layered tail: three fading segments trailing behind the ember.
        val tail = travel * (if (isStar) 0.32f else 0.22f)
        for (seg in 1..3) {
            val f0 = (seg - 1) / 3f
            val f1 = seg / 3f
            val a = alpha * 0.62f * (1f - f1 * 0.72f)
            drawLine(
                color = color.copy(alpha = a),
                start = Offset(pos.x - unit.x * tail * f1 + perp.x * swirl * 3.dp.toPx() * f1, pos.y - unit.y * tail * f1),
                end = Offset(pos.x - unit.x * tail * f0 + perp.x * swirl * 3.dp.toPx() * f0, pos.y - unit.y * tail * f0),
                strokeWidth = stroke * (1.15f - f1 * 0.75f),
                cap = StrokeCap.Round,
            )
        }
        // Soft halo + hot core.
        drawCircle(color = color.copy(alpha = alpha * 0.20f), radius = bead * 2.6f, center = pos)
        drawCircle(color = color.copy(alpha = alpha), radius = bead, center = pos)
        if (isStar) {
            val arm = bead * (3.4f + 1.6f * (1f - lp))
            val glint = Color.White.copy(alpha = (alpha * 0.88f).coerceIn(0f, 1f))
            drawLine(glint, Offset(pos.x - arm, pos.y), Offset(pos.x + arm, pos.y), strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
            drawLine(glint, Offset(pos.x, pos.y - arm), Offset(pos.x, pos.y + arm), strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = alpha), radius = bead * 0.55f, center = pos)
        }
    }

    // Fine upward embers: tiny twinkling dust for depth.
    repeat(20) {
        val u = rnd.nextFloat()
        val delay = rnd.nextFloat() * 0.30f
        val rise = (26f + rnd.nextFloat() * 30f).dp.toPx()
        val drift = (rnd.nextFloat() - 0.5f) * 24.dp.toPx()
        val fromTop = rnd.nextBoolean()
        val baseX = lerp(rect.left + radius * 0.6f, rect.right - radius * 0.6f, u)
        val baseY = if (fromTop) rect.top else rect.bottom
        val dirY = if (fromTop) -1f else 1f
        val dot = (0.6f + rnd.nextFloat() * 0.9f).dp.toPx()
        val color = palette[rnd.nextInt(palette.size)]
        if (t < delay) return@repeat
        val lp = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (lp >= 1f) return@repeat
        val e = 1f - (1f - lp).pow(2f)
        val twinkle = 0.55f + 0.45f * sin(lp * PI.toFloat() * 3f + u * 9f)
        val x = baseX + drift * e
        val y = baseY + dirY * rise * e
        val a = ((1f - lp).pow(1.2f) * twinkle * 0.85f).coerceIn(0f, 1f)
        drawCircle(color = color.copy(alpha = a * 0.25f), radius = dot * 2.8f, center = Offset(x, y))
        drawCircle(color = color.copy(alpha = a), radius = dot, center = Offset(x, y))
    }
}

/** Point on the rounded-rect outline inflated by [inflate] along [angleDeg] from the centre. */
private fun pointOnExpandedCapsule(rect: Rect, inflate: Float, angleDeg: Float): Offset {
    val rad = angleDeg * PI / 180.0
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val hx = rect.width / 2f + inflate
    val hy = rect.height / 2f + inflate
    val tx = if (abs(c) < 1e-4f) Float.MAX_VALUE else hx / abs(c)
    val ty = if (abs(s) < 1e-4f) Float.MAX_VALUE else hy / abs(s)
    val k = minOf(tx, ty)
    return Offset(rect.center.x + c * k, rect.center.y + s * k)
}

/**
 * "Radar": four rounded pings expanding from the capsule, a rotating sweep built from trailing wedges
 * (so the fade follows the beam), a bright sweep needle with a head glow and sonar blips that light up
 * as the beam passes over them.
 */
private fun DrawScope.drawRadar(
    t: Float,
    rect: Rect,
    radius: Float,
    accent: Color,
    primary: Color,
) {
    val cx = rect.center.x
    val cy = rect.center.y
    val maxInflate = 54.dp.toPx()
    val ping = 1.7.dp.toPx()
    val fade = (1f - t).pow(0.9f)

    // Soft radar screen glow behind the capsule.
    val glowRx = rect.width * 0.5f + 24.dp.toPx()
    val glowRy = rect.height * 0.5f + 22.dp.toPx()
    if (fade > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.16f * fade), accent.copy(alpha = 0.05f * fade), Color.Transparent),
                center = Offset(cx, cy),
                radius = maxOf(glowRx, glowRy),
            ),
            topLeft = Offset(cx - glowRx, cy - glowRy),
            size = Size(glowRx * 2f, glowRy * 2f),
        )
    }

    for (i in 0..3) {
        val delay = i * 0.10f
        val lp = ((t - delay) / 0.74f).coerceIn(0f, 1f)
        if (lp <= 0f || lp >= 1f) continue
        val e = 1f - (1f - lp).pow(2.3f)
        val inflate = maxInflate * e
        val color = if (i == 0) accent else primary
        val alpha = (1f - lp).pow(1.05f) * (if (i == 0) 0.74f else 0.46f)
        val topLeft = Offset(rect.left - inflate, rect.top - inflate)
        val size = Size(rect.width + 2f * inflate, rect.height + 2f * inflate)
        // Outer glow ring + crisp inner ring.
        drawRoundRect(
            color = color.copy(alpha = alpha * 0.24f),
            topLeft = topLeft,
            size = size,
            cornerRadius = CornerRadius(radius + inflate, radius + inflate),
            style = Stroke(width = ping * 3.2f, cap = StrokeCap.Round),
        )
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = topLeft,
            size = size,
            cornerRadius = CornerRadius(radius + inflate, radius + inflate),
            style = Stroke(width = ping * (0.45f + 0.55f * (1f - lp)), cap = StrokeCap.Round),
        )
        // Blip riding each ping.
        val blipAngle = -62f + i * 83f + t * 170f
        val blip = pointOnExpandedCapsule(rect, inflate, blipAngle)
        val blipR = (1.5f + 1.1f * (1f - lp)).dp.toPx()
        drawCircle(color.copy(alpha = alpha * 0.30f), blipR * 2.8f, blip)
        drawCircle(Color.White.copy(alpha = (alpha * 1.25f).coerceIn(0f, 1f)), blipR, blip)
    }

    // Sweep beam: trailing wedges behind the needle so the fade rotates with it.
    val beamR = maxInflate * 1.9f + maxOf(rect.width, rect.height) * 0.56f
    val angle = -90f + 432f * t
    val beamAlpha = (1f - t).pow(1.0f)
    if (beamAlpha > 0.01f) {
        val beamRect = Rect(cx - beamR, cy - beamR, cx + beamR, cy + beamR)
        val wedges = 16
        for (k in 0 until wedges) {
            val frac = 1f - k / (wedges - 1f)
            val a = (frac * frac).pow(1.5f) * 0.26f * beamAlpha
            if (a < 0.005f) continue
            val a0 = angle - (k + 1) * 3.2f
            drawArc(
                color = accent.copy(alpha = a),
                startAngle = a0,
                sweepAngle = 3.5f,
                useCenter = true,
                topLeft = beamRect.topLeft,
                size = beamRect.size,
            )
        }
        // Needle: from the capsule edge out to the sweep radius.
        val rad = angle * PI.toFloat() / 180f
        val ux = cos(rad)
        val uy = sin(rad)
        val startK = minOf(
            if (abs(ux) < 1e-4f) Float.MAX_VALUE else (rect.width / 2f) / abs(ux),
            if (abs(uy) < 1e-4f) Float.MAX_VALUE else (rect.height / 2f) / abs(uy),
        )
        val start = Offset(cx + ux * startK, cy + uy * startK)
        val end = Offset(cx + ux * beamR, cy + uy * beamR)
        drawLine(
            color = accent.copy(alpha = 0.18f * beamAlpha),
            start = start,
            end = end,
            strokeWidth = ping * 4.4f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = accent.copy(alpha = (0.90f * beamAlpha).coerceIn(0f, 1f)),
            start = start,
            end = end,
            strokeWidth = ping * 0.85f,
            cap = StrokeCap.Round,
        )
        // Bright head at the tip of the needle.
        drawCircle(accent.copy(alpha = 0.28f * beamAlpha), 5.2.dp.toPx(), end)
        drawCircle(Color.White.copy(alpha = (0.95f * beamAlpha).coerceIn(0f, 1f)), 1.8.dp.toPx(), end)

        // Sonar blips on the outer ring that flare as the beam sweeps over them.
        val outerInflate = maxInflate * 0.82f
        val blips = listOf(-145f, -35f, 38f, 112f, 196f)
        blips.forEachIndexed { idx, blipAngle ->
            val delta = ((angle - blipAngle) % 360f + 360f) % 360f
            val flare = (1f - delta / 70f).coerceIn(0f, 1f).pow(1.6f)
            val base = 0.30f + 0.70f * flare
            val pos = pointOnExpandedCapsule(rect, outerInflate, blipAngle)
            val r = (1.3f + 1.5f * flare).dp.toPx()
            val c = if (idx % 2 == 0) accent else primary
            drawCircle(c.copy(alpha = (0.26f * base * beamAlpha).coerceIn(0f, 1f)), r * 3f, pos)
            drawCircle(c.copy(alpha = (base * beamAlpha).coerceIn(0f, 1f)), r, pos)
        }
    }
}

/**
 * "Ondulado": four sinusoidal ripples travelling outward above and below the capsule. Each ripple
 * tapers at its ends (sine envelope), carries a wide soft glow plus a bright core across a horizontal
 * fade, shifts its wavelength as it expands and leaves little glowing crest beads on the first layers.
 */
private fun DrawScope.drawWave(
    t: Float,
    rect: Rect,
    accent: Color,
    primary: Color,
    secondary: Color,
) {
    val stroke = 1.9.dp.toPx()
    val step = 2.5.dp.toPx()
    val colors = listOf(primary, accent, secondary, accent.lighten(0.28f))
    for (layer in 0..3) {
        val delay = layer * 0.085f
        if (t < delay) continue
        val lp = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (lp >= 1f) continue
        val e = 1f - (1f - lp).pow(2.4f)
        val alpha = (1f - lp).pow(1.05f) * (if (layer == 0) 0.94f else 0.72f)
        val wavelength = (21f + layer * 7f).dp.toPx() * (0.72f + 0.50f * lp)
        val amp = (4.8f * (0.32f + 0.68f * (1f - lp))).dp.toPx() * (1f - 0.11f * layer)
        val spread = (34.dp.toPx() + layer * 7.5.dp.toPx()) * e
        val color = colors[layer]
        val halfW = rect.width / 2f + 15.dp.toPx() + spread * 0.36f
        val leftX = rect.center.x - halfW
        val rightX = rect.center.x + halfW
        val waveBrush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                color.copy(alpha = alpha * 0.30f),
                color.copy(alpha = alpha),
                color.copy(alpha = alpha * 0.30f),
                Color.Transparent,
            ),
            startX = leftX,
            endX = rightX,
        )
        for (topSide in booleanArrayOf(true, false)) {
            val baseY = if (topSide) {
                rect.top - 4.dp.toPx() - spread * 0.55f
            } else {
                rect.bottom + 4.dp.toPx() + spread * 0.55f
            }
            val dirAmp = if (topSide) -1f else 1f
            val phaseDir = if (topSide) 1f else -1f
            val path = Path()
            var x = leftX
            var first = true
            while (x <= rightX) {
                val u = ((x - leftX) / (rightX - leftX)).coerceIn(0f, 1f)
                val envelope = sin(u * PI.toFloat()).coerceAtLeast(0f).pow(0.72f)
                val phase = ((x - rect.center.x) / wavelength) * 2f * PI.toFloat() +
                    lp * 11f * phaseDir + layer * 1.9f
                val y = baseY + sin(phase) * amp * dirAmp * envelope
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += step
            }
            // Soft halo, mid glow and crisp core.
            drawPath(
                path = path,
                brush = waveBrush,
                style = Stroke(width = stroke * 4.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                alpha = 0.22f,
            )
            drawPath(
                path = path,
                brush = waveBrush,
                style = Stroke(width = stroke * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                alpha = 0.42f,
            )
            drawPath(
                path = path,
                brush = waveBrush,
                style = Stroke(width = stroke * (1f - 0.16f * layer), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            // Crest beads riding the first two ripples.
            if (layer <= 1) {
                val beads = 6
                for (b in 0 until beads) {
                    val bu = (b + 0.5f) / beads
                    val bx = leftX + bu * (rightX - leftX)
                    val env = sin(bu * PI.toFloat()).coerceAtLeast(0f).pow(0.72f)
                    val phase = ((bx - rect.center.x) / wavelength) * 2f * PI.toFloat() +
                        lp * 11f * phaseDir + layer * 1.9f
                    val by = baseY + sin(phase) * amp * dirAmp * env
                    val dotR = (1.0f + 1.1f * env).dp.toPx() * (1f - lp * 0.35f)
                    val beadAlpha = (alpha * env * 0.92f).coerceIn(0f, 1f)
                    drawCircle(color.copy(alpha = beadAlpha * 0.24f), dotR * 2.8f, Offset(bx, by))
                    drawCircle(Color.White.copy(alpha = beadAlpha * 0.85f), dotR * 0.62f, Offset(bx, by))
                    drawCircle(color.copy(alpha = beadAlpha), dotR, Offset(bx, by))
                }
            }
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
