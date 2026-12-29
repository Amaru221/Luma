package com.floatingisland.app.ui.island

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.pillCustomKey
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.IslandPalette
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.motion.IslandDimens

/**
 * Liquid Glass finish for the island capsule (user-selectable alternative to the mirror-black pill).
 *
 * Everything is drawn in the draw phase with Compose gradients/paths over the shell's own [rect], so
 * it costs nothing when the pill is idle and follows every morph (pill → alert → card) with no
 * recomposition. The glass is intentionally translucent (alpha ~0.86): on the overlay the app or
 * wallpaper behind the capsule subtly tints the glass, while the dark frost keeps white text legible
 * on any backdrop. The look is built from four layers:
 *  1. frosted dark glass body (vertical tint) with theme-coloured caustics (primary top-left,
 *     secondary/tertiary bottom-right, optional alert accent glow in the centre);
 *  2. a diagonal liquid sheen plus a soft inner shadow pooling at the bottom;
 *  3. drifting caustic blobs clipped by the capsule outline;
 *  4. a luminous refractive rim (gradient stroke), an inner thickness line, a top gloss band, two
 *     specular dashes and a coloured "lens" light pooling along the lower edge.
 */
internal object LiquidGlass {
    val Top = Color(0xFF26324D)
    val Mid = Color(0xFF111827)
    val Bottom = Color(0xFF070A12)
}

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * Real iOS/Astro-style clear liquid glass body: a light neutral frosted veil (much more transparent and
 * less saturated than a dark tinted capsule), subtle theme reflections, milky sheen, soft centre veil for
 * legibility and small liquid droplets. Combined with the platform window backdrop blur (API 31+) the app
 * or wallpaper behind shows through blurred, exactly like system control-centre glass.
 */
internal fun DrawScope.drawLiquidGlassBase(
    rect: Rect,
    radiusPx: Float,
    palette: IslandPalette,
    accent: Color? = null,
) {
    val w = rect.width
    val h = rect.height
    if (w <= 0f || h <= 0f) return
    val corner = CornerRadius(radiusPx, radiusPx)

    // 1. Clear neutral frosted glass: light cool white at the top, translucent grey-blue below.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF3F7FF).copy(alpha = 0.44f),
                Color(0xFFC3CCDA).copy(alpha = 0.28f),
                Color(0xFF59657A).copy(alpha = 0.30f),
                Color(0xFF121A28).copy(alpha = 0.44f),
            ),
            startY = rect.top,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 2. Gentle theme reflections (the blurred backdrop provides the real colour; keep the glass neutral).
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(palette.primary.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(rect.left + w * 0.14f, rect.top),
            radius = maxOf(w * 0.70f, h * 2.0f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(palette.secondary.copy(alpha = 0.16f), palette.tertiary.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(rect.left + w * 0.92f, rect.top + h),
            radius = maxOf(w * 0.62f, h * 1.9f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    if (accent != null) {
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.18f), Color.Transparent),
                center = rect.center,
                radius = maxOf(w * 0.55f, h * 1.5f),
            ),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = corner,
        )
    }

    // 3. Milky diagonal sheen + soft dark centre veil so white text stays readable over light glass.
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.02f),
                Color.White.copy(alpha = 0.12f),
            ),
            start = rect.topLeft,
            end = Offset(rect.right, rect.top + h * 0.9f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF06101F).copy(alpha = 0.24f), Color.Transparent),
            center = rect.center,
            radius = maxOf(w * 0.55f, h * 1.7f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 4. Inner shadow pooling at the bottom gives thickness to the glass.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFF020712).copy(alpha = 0.28f)),
            startY = rect.top + h * 0.60f,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 5. Liquid caustics: soft white blob top-left, subtle themed refraction bottom-right, droplets.
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(rect.left + w * 0.22f, rect.top + h * 0.10f),
            radius = maxOf(w * 0.26f, h * 1.0f),
        ),
        topLeft = Offset(rect.left + w * 0.02f, rect.top - h * 0.72f),
        size = Size(w * 0.44f, h * 1.80f),
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.primary.copy(alpha = 0.24f), palette.secondary.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(rect.left + w * 0.88f, rect.top + h * 0.88f),
            radius = maxOf(w * 0.27f, h * 1.15f),
        ),
        topLeft = Offset(rect.left + w * 0.62f, rect.top + h * 0.24f),
        size = Size(w * 0.50f, h * 1.32f),
    )
    val dropX = rect.left + w * 0.17f
    val dropY = rect.top + h * 0.24f
    drawCircle(Color.White.copy(alpha = 0.36f), radius = h * 0.065f, center = Offset(dropX, dropY))
    drawCircle(Color.White.copy(alpha = 0.85f), radius = h * 0.032f, center = Offset(dropX - h * 0.01f, dropY - h * 0.01f))
}

/**
 * Real liquid-glass finishing: bright crisp white rim with a soft outer bloom, glass thickness lines,
 * top gloss band, specular dashes, droplet glints and a subtle bottom light refraction.
 */
internal fun DrawScope.drawLiquidGlassOverlay(
    rect: Rect,
    radiusPx: Float,
    travel: Float,
    palette: IslandPalette,
    accent: Color? = null,
) {
    val w = rect.width
    val h = rect.height
    if (w <= 0f || h <= 0f) return
    val inset = 0.8.dp.toPx().coerceAtMost(minOf(w, h) * 0.1f)
    val stroke = 1.4.dp.toPx().coerceAtMost(minOf(w, h) * 0.13f)
    val innerR = (radiusPx - inset).coerceAtLeast(0f)
    val t = travel.coerceIn(0f, 1f)

    // Top gloss band: bright liquid highlight hugging the upper edge (softer on expanded cards).
    val glossAlpha = lerpF(0.46f, 0.20f, t)
    val glossInset = inset + stroke * 0.5f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = glossAlpha),
                Color.White.copy(alpha = glossAlpha * 0.26f),
                Color.Transparent,
            ),
            startY = rect.top,
            endY = rect.top + h * lerpF(0.60f, 0.44f, t),
        ),
        topLeft = Offset(rect.left + glossInset, rect.top + glossInset),
        size = Size((w - 2f * glossInset).coerceAtLeast(0f), (h - 2f * glossInset).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radiusPx - glossInset).coerceAtLeast(0f), (radiusPx - glossInset).coerceAtLeast(0f)),
    )

    // Bright neutral white rim with subtle theme reflections (like iOS control-centre glass edges).
    val rimColors = listOf(
        Color.White.copy(alpha = 0.98f),
        Color.White.copy(alpha = 0.74f),
        palette.primary.copy(alpha = 0.55f).compositeOver(Color.White.copy(alpha = 0.62f)),
        Color.White.copy(alpha = 0.42f),
        palette.secondary.copy(alpha = 0.50f).compositeOver(Color.White.copy(alpha = 0.58f)),
        Color.White.copy(alpha = 0.92f),
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = rimColors.map { it.copy(alpha = it.alpha * 0.26f) },
            start = rect.topLeft,
            end = rect.bottomRight,
        ),
        topLeft = Offset(rect.left + inset, rect.top + inset),
        size = Size((w - 2f * inset).coerceAtLeast(0f), (h - 2f * inset).coerceAtLeast(0f)),
        cornerRadius = CornerRadius(innerR, innerR),
        style = Stroke(width = stroke * 3.2f),
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = rimColors,
            start = rect.topLeft,
            end = rect.bottomRight,
        ),
        topLeft = Offset(rect.left + inset, rect.top + inset),
        size = Size((w - 2f * inset).coerceAtLeast(0f), (h - 2f * inset).coerceAtLeast(0f)),
        cornerRadius = CornerRadius(innerR, innerR),
        style = Stroke(width = stroke),
    )

    // Inner refraction pair under the rim: thin dark edge + bright reflected light line.
    val innerInset = inset + stroke * 1.8f
    if (w > innerInset * 2f && h > innerInset * 2f) {
        drawRoundRect(
            color = Color(0xFF020A18).copy(alpha = 0.24f),
            topLeft = Offset(rect.left + innerInset, rect.top + innerInset),
            size = Size(w - 2f * innerInset, h - 2f * innerInset),
            cornerRadius = CornerRadius((radiusPx - innerInset).coerceAtLeast(0f), (radiusPx - innerInset).coerceAtLeast(0f)),
            style = Stroke(width = stroke * 0.5f),
        )
        val reflectedInset = innerInset + stroke * 1.0f
        if (w > reflectedInset * 2f && h > reflectedInset * 2f) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.24f),
                    ),
                    start = rect.topLeft,
                    end = rect.bottomRight,
                ),
                topLeft = Offset(rect.left + reflectedInset, rect.top + reflectedInset),
                size = Size(w - 2f * reflectedInset, h - 2f * reflectedInset),
                cornerRadius = CornerRadius(
                    (radiusPx - reflectedInset).coerceAtLeast(0f),
                    (radiusPx - reflectedInset).coerceAtLeast(0f),
                ),
                style = Stroke(width = stroke * 0.42f),
            )
        }
    }

    // Specular dashes + droplet glint.
    val dashInset = radiusPx * 1.05f
    val dashLen = w * 0.24f
    if (w > dashInset * 2f + dashLen * 0.5f) {
        val fade = 1f - 0.40f * t
        val yTop = rect.top + 2.8.dp.toPx().coerceAtMost(h * 0.20f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White.copy(alpha = 0.98f * fade), Color.White.copy(alpha = 0.32f * fade), Color.Transparent),
                startX = rect.left + dashInset,
                endX = rect.left + dashInset + dashLen,
            ),
            start = Offset(rect.left + dashInset, yTop),
            end = Offset(rect.left + dashInset + dashLen, yTop),
            strokeWidth = 1.8.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        val yBottom = rect.bottom - 2.8.dp.toPx().coerceAtMost(h * 0.20f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.45f * fade), Color.White.copy(alpha = 0.70f * fade)),
                startX = rect.right - dashInset - dashLen * 0.8f,
                endX = rect.right - dashInset,
            ),
            start = Offset(rect.right - dashInset - dashLen * 0.8f, yBottom),
            end = Offset(rect.right - dashInset, yBottom),
            strokeWidth = 1.4.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        val glintX = rect.left + dashInset + dashLen * 0.12f
        val glintY = rect.top + h * 0.26f
        val glintR = 1.25f.dp.toPx().coerceAtMost(h * 0.08f)
        drawCircle(Color.White.copy(alpha = 0.28f * fade), radius = glintR * 2.6f, center = Offset(glintX, glintY))
        drawCircle(Color.White.copy(alpha = 0.90f * fade), radius = glintR, center = Offset(glintX, glintY))
    }

    // Subtle bottom refraction light (mostly white with a hint of theme/accent).
    val lensY = rect.bottom - inset - 1.2.dp.toPx()
    val lensStart = rect.left + radiusPx * 0.75f
    val lensEnd = rect.right - radiusPx * 0.75f
    if (lensEnd > lensStart + 2f) {
        val lensColors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = 0.30f),
            (accent ?: palette.primary).copy(alpha = 0.42f).compositeOver(Color.White.copy(alpha = 0.42f)),
            palette.secondary.copy(alpha = 0.32f).compositeOver(Color.White.copy(alpha = 0.40f)),
            Color.White.copy(alpha = 0.30f),
            Color.Transparent,
        )
        drawLine(
            brush = Brush.horizontalGradient(colors = lensColors, startX = lensStart, endX = lensEnd),
            start = Offset(lensStart, lensY),
            end = Offset(lensEnd, lensY),
            strokeWidth = 1.7.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

/**
 * Live preview of the selected capsule finish over a colourful abstract wallpaper, so the translucent
 * glass (caustics, rim light and backdrop tint) is easy to compare against the flat black capsule.
 */
@Composable
internal fun PillStylePreview(style: PillStyle, modifier: Modifier = Modifier) {
    val palette = LocalIslandPalette.current
    val settings = LocalIslandSettings.current
    val previewItem = IdleItem(time = "9:41", batteryPercent = 76)
    val holeDp = settings.normalizedCameraHoleWidthDp
    val holeEnabled = settings.cameraHoleEnabled
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Keep the preview pill inside the available width (never clipped on narrow screens).
        val pillWidthDp = IslandDimens.pillWidthFor(
            item = previewItem,
            holeEnabled = holeEnabled,
            holeWidthDp = holeDp,
            customWidthDp = settings.normalizedPillWidthDp,
            screenWidthDp = maxWidth.value + 16f,
        )
        val pillHeightDp = IslandDimens.pillHeightFor(
            holeEnabled = holeEnabled,
            holeHeightDp = settings.normalizedCameraHoleHeightDp,
            customHeightDp = settings.normalizedPillHeightDp,
        )
        Canvas(Modifier.matchParentSize()) {
            // Colourful wallpaper-like backdrop behind the capsule.
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF3358C8), Color(0xFF8A4DB8), Color(0xFFF08A63)),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                )
            )
            drawCircle(Color(0xFFFFD58A).copy(alpha = 0.80f), radius = size.height * 0.66f, center = Offset(size.width * 0.16f, size.height * 0.06f))
            drawCircle(Color(0xFF63E6C4).copy(alpha = 0.52f), radius = size.height * 0.58f, center = Offset(size.width * 0.87f, size.height * 0.92f))
            drawCircle(Color(0xFFFF93BE).copy(alpha = 0.42f), radius = size.height * 0.40f, center = Offset(size.width * 0.52f, size.height * 1.04f))
            drawCircle(Color.White.copy(alpha = 0.16f), radius = size.height * 0.30f, center = Offset(size.width * 0.68f, size.height * 0.16f))
        }
        val pillRadiusDp = IslandDimens.pillRadiusFor(pillHeightDp)
        Canvas(
            Modifier
                .align(Alignment.Center)
                .size(pillWidthDp.dp, pillHeightDp.dp)
                .clip(RoundedCornerShape(pillRadiusDp.dp))
        ) {
            val rect = Rect(0f, 0f, size.width, size.height)
            if (style == PillStyle.LiquidGlass) {
                drawLiquidGlassBase(rect, pillRadiusDp.dp.toPx(), palette)
                drawLiquidGlassOverlay(rect, pillRadiusDp.dp.toPx(), travel = 0f, palette = palette)
            } else {
                drawRect(IslandColors.CapsulePill)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(pillWidthDp.dp, pillHeightDp.dp),
            contentAlignment = Alignment.Center,
        ) {
            PillCustomizationProvider(key = previewItem.pillCustomKey()) {
                if (holeEnabled) {
                    IslandHolePillContent(item = previewItem, holeWidthDp = holeDp)
                } else {
                    IslandPillContent(item = previewItem)
                }
            }
        }
    }
}

/** Draws a rounded-rect clip path around [rect] so glass caustics never leak outside the capsule. */
internal fun DrawScope.withRoundedClip(rect: Rect, radiusPx: Float, block: DrawScope.() -> Unit) {
    val path = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(rect, CornerRadius(radiusPx, radiusPx)))
    }
    clipPath(path) { block() }
}
