package com.floatingisland.app.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass design language translated from the reference HTML/CSS demo:
 *
 *  - card: `linear-gradient(135deg, rgba(255,255,255,.16), rgba(255,255,255,.05))`,
 *    `border: 1px solid rgba(255,255,255,.28)`, outer `0 24px 50px rgba(0,0,0,.35)`,
 *    `inset 0 1px 1px rgba(255,255,255,.65)` and `inset 0 -1px 2px rgba(255,255,255,.15)`;
 *  - keys/pills: vertical white glass `.22 → .08`, border `.30`, top inset highlight `.70`,
 *    bottom dark lip `.15`; pressed squashes (scale .96, translateY 2 dp) with an accent glow;
 *  - primary pill: diagonal white `.35 →` accent `.35` with a `.50` white border;
 *  - status bar: black `.20` surface with subtle `.14` border; active state brightens to white `.12`
 *    with a `.42` border and a glowing accent dot.
 *
 * Every helper draws in the draw phase only, so it costs nothing for static widgets and never
 * triggers recomposition while scrolling.
 */
internal object GlassTokens {
    val FillTop = Color.White.copy(alpha = 0.16f)
    val FillMid = Color.White.copy(alpha = 0.10f)
    val FillBottom = Color.White.copy(alpha = 0.05f)
    val KeyTop = Color.White.copy(alpha = 0.22f)
    val KeyBottom = Color.White.copy(alpha = 0.08f)
    val PressedFill = Color.White.copy(alpha = 0.34f)
    val Border = Color.White.copy(alpha = 0.28f)
    val BorderStrong = Color.White.copy(alpha = 0.50f)
    val BorderSubtle = Color.White.copy(alpha = 0.14f)
    val BorderActive = Color.White.copy(alpha = 0.42f)
    val InsetTop = Color.White.copy(alpha = 0.65f)
    val InsetBottom = Color.White.copy(alpha = 0.15f)
    val InsetLip = Color.Black.copy(alpha = 0.15f)
    val StatusFill = Color.Black.copy(alpha = 0.20f)
    val StatusActive = Color.White.copy(alpha = 0.12f)
    /** Purple glow from the reference pressed key (`rgba(168, 85, 247, 0.45)`). */
    val Glow = Color(0xFFA855F7)
    /** Deep indigo page/gradient base of the reference (`#0f1021`). */
    val Base = Color(0xFF0F1021)
}

internal enum class GlassStyle {
    /** Large frosted card: 135° diagonal white sheen. */
    Card,

    /** Compact pill/key/button: vertical white glass with bottom lip. */
    Pill,

    /** Primary call-to-action: diagonal white → accent tint. */
    Primary,

    /** Status strip: dark translucent well with soft border. */
    Status,
}

/** Draws the glass fill, border, inner highlight/lip and pressed glow inside [rect]. */
internal fun DrawScope.drawGlassSurface(
    rect: Rect,
    cornerRadius: Float,
    style: GlassStyle = GlassStyle.Card,
    accent: Color? = null,
    active: Boolean = false,
    pressed: Boolean = false,
    glow: Color = accent ?: GlassTokens.Glow,
    scrimAlpha: Float = 0f,
) {
    val w = rect.width
    val h = rect.height
    if (w <= 0f || h <= 0f) return
    val corner = CornerRadius(cornerRadius, cornerRadius)

    // 0. Optional deep indigo scrim for glass floating over busy or bright backdrops.
    if (scrimAlpha > 0f) {
        drawRoundRect(
            color = GlassTokens.Base.copy(alpha = scrimAlpha.coerceIn(0f, 1f)),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = corner,
        )
    }

    // 1. Fill.
    when {
        style == GlassStyle.Status -> drawRoundRect(
            color = if (active) GlassTokens.StatusActive else GlassTokens.StatusFill,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = corner,
        )
        style == GlassStyle.Primary -> drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (pressed) 0.45f else 0.35f),
                    (accent ?: GlassTokens.Glow).copy(alpha = if (pressed) 0.48f else 0.35f),
                ),
                start = rect.topLeft,
                end = rect.bottomRight,
            ),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = corner,
        )
        style == GlassStyle.Pill -> {
            if (pressed) {
                drawRoundRect(
                    color = GlassTokens.PressedFill,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
            } else {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(GlassTokens.KeyTop, GlassTokens.KeyBottom),
                        startY = rect.top,
                        endY = rect.bottom,
                    ),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
            }
            if (active && accent != null) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(rect.left + w * 0.5f, rect.top + h * 0.15f),
                        radius = maxOf(w, h) * 0.72f,
                    ),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = corner,
                )
            }
        }
        else -> drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(GlassTokens.FillTop, GlassTokens.FillMid, GlassTokens.FillBottom),
                start = rect.topLeft,
                end = Offset(rect.right, rect.bottom),
            ),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = corner,
        )
    }

    // 2. Border.
    val borderColor = when {
        pressed -> Color.White.copy(alpha = 0.55f)
        style == GlassStyle.Primary -> GlassTokens.BorderStrong
        active && accent != null -> accent.copy(alpha = 0.42f)
        active -> GlassTokens.BorderActive
        style == GlassStyle.Status -> if (active) GlassTokens.BorderActive else GlassTokens.BorderSubtle
        else -> GlassTokens.Border
    }
    val border = 1.dp.toPx()
    val inset = border / 2f
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(rect.left + inset, rect.top + inset),
        size = Size(w - border, h - border),
        cornerRadius = CornerRadius((cornerRadius - inset).coerceAtLeast(0f), (cornerRadius - inset).coerceAtLeast(0f)),
        style = Stroke(border),
    )

    // 3. Inset top highlight + bottom reflection (the `inset` box-shadows of the reference).
    if (style != GlassStyle.Status) {
        val innerInset = inset + border * 0.9f
        if (w > innerInset * 2f && h > innerInset * 2f) {
            val innerRadius = (cornerRadius - innerInset).coerceAtLeast(0f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlassTokens.InsetTop,
                        Color.White.copy(alpha = 0.05f),
                        Color.White.copy(alpha = 0.03f),
                        GlassTokens.InsetBottom,
                    ),
                    startY = rect.top,
                    endY = rect.bottom,
                ),
                topLeft = Offset(rect.left + innerInset, rect.top + innerInset),
                size = Size(w - 2f * innerInset, h - 2f * innerInset),
                cornerRadius = CornerRadius(innerRadius, innerRadius),
                style = Stroke(width = border * 0.9f),
            )
            val lipInset = innerInset + border
            if (w > lipInset * 2f && h > lipInset * 2f) {
                val lipRadius = (cornerRadius - lipInset).coerceAtLeast(0f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, GlassTokens.InsetLip),
                        startY = rect.top,
                        endY = rect.bottom,
                    ),
                    topLeft = Offset(rect.left + lipInset, rect.top + lipInset),
                    size = Size(w - 2f * lipInset, h - 2f * lipInset),
                    cornerRadius = CornerRadius(lipRadius, lipRadius),
                    style = Stroke(width = border),
                )
            }
        }
    }

    // 4. Pressed glow: inner luminous rim + soft accent bloom (reference `0 0 14px accent`).
    if (pressed) {
        val innerInset = border * 2f
        if (w > innerInset * 2f && h > innerInset * 2f) {
            val innerRadius = (cornerRadius - innerInset).coerceAtLeast(0f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        glow.copy(alpha = 0.30f),
                        Color.Transparent,
                        glow.copy(alpha = 0.22f),
                    ),
                    startY = rect.top,
                    endY = rect.bottom,
                ),
                topLeft = Offset(rect.left + innerInset, rect.top + innerInset),
                size = Size(w - 2f * innerInset, h - 2f * innerInset),
                cornerRadius = CornerRadius(innerRadius, innerRadius),
                style = Stroke(width = border * 2.4f),
            )
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.18f), Color.Transparent),
                    center = rect.center,
                    radius = maxOf(w, h) * 0.65f,
                ),
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = corner,
            )
        }
    }
}

/** Glowing status dot (reference `.status-dot`: solid dot + halo). */
internal fun DrawScope.drawGlassGlowDot(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.18f), Color.Transparent),
            center = center,
            radius = radius * 3.2f,
        ),
        radius = radius * 3.2f,
        center = center,
    )
    drawCircle(color = color, radius = radius, center = center)
}

/** Static frosted glass card (no press animation). */
@Composable
internal fun Modifier.glassCard(
    cornerDp: Dp,
    accent: Color? = null,
    active: Boolean = false,
    style: GlassStyle = GlassStyle.Card,
    shadowElevation: Dp = 16.dp,
    scrimAlpha: Float = 0f,
): Modifier {
    val shape: Shape = RoundedCornerShape(cornerDp)
    // Platform elevation shadows render an inner rectangle artefact on translucent large layers,
    // so glass cards rely on the border/inset highlight (and the page contrast) for depth instead.
    return this
        .graphicsLayer {
            this.shape = shape
            clip = true
        }
        .drawBehind {
            drawGlassSurface(
                rect = Rect(0f, 0f, size.width, size.height),
                cornerRadius = cornerDp.toPx(),
                style = style,
                accent = accent,
                active = active,
                scrimAlpha = scrimAlpha,
            )
        }
}

/** Interactive glass pill/key: press squashes, lifts and lights up its accent glow. */
@Composable
internal fun Modifier.glassPill(
    interactionSource: MutableInteractionSource,
    accent: Color? = null,
    style: GlassStyle = GlassStyle.Pill,
    active: Boolean = false,
    pressedScale: Float = 0.96f,
    liftDp: Float = 2f,
    shadowElevation: Dp = 6.dp,
    glow: Color = accent ?: GlassTokens.Glow,
    scrimAlpha: Float = 0f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "glassPressScale",
    )
    val lift by animateDpAsState(
        targetValue = if (pressed) liftDp.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "glassPressLift",
    )
    val shape: Shape = RoundedCornerShape(50)
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = lift.toPx()
            this.shadowElevation = shadowElevation.toPx()
            this.shape = shape
            clip = false
        }
        .clip(shape)
        .drawBehind {
            drawGlassSurface(
                rect = Rect(0f, 0f, size.width, size.height),
                cornerRadius = size.minDimension / 2f,
                style = style,
                accent = accent,
                active = active,
                pressed = pressed,
                glow = glow,
                scrimAlpha = scrimAlpha,
            )
        }
}
