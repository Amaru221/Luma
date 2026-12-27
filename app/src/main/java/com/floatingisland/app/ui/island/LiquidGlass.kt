package com.floatingisland.app.ui.island

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.IslandPalette
import com.floatingisland.app.ui.theme.LocalIslandPalette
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

/** Frosted glass body, theme caustics and liquid sheen filling [rect] (call inside a clip or with [clipPath]). */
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

    // 1. Frosted dark glass body (slightly translucent so the backdrop tints it).
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                LiquidGlass.Top.copy(alpha = 0.90f),
                LiquidGlass.Mid.copy(alpha = 0.85f),
                LiquidGlass.Bottom.copy(alpha = 0.91f),
            ),
            startY = rect.top,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 2. Theme-coloured caustics: cool light top-left, warm light bottom-right.
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.30f),
                palette.primary.copy(alpha = 0.09f),
                Color.Transparent,
            ),
            center = Offset(rect.left + w * 0.16f, rect.top + h * 0.04f),
            radius = maxOf(w * 0.66f, h * 2.0f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.secondary.copy(alpha = 0.24f),
                palette.tertiary.copy(alpha = 0.12f),
                Color.Transparent,
            ),
            center = Offset(rect.left + w * 0.90f, rect.top + h * 0.98f),
            radius = maxOf(w * 0.58f, h * 1.8f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    if (accent != null) {
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0.06f), Color.Transparent),
                center = rect.center,
                radius = maxOf(w * 0.52f, h * 1.4f),
            ),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = corner,
        )
    }

    // 3. Inner shadow pooling at the bottom + diagonal liquid sheen.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFF01030A).copy(alpha = 0.42f)),
            startY = rect.top + h * 0.52f,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.05f),
                Color.Transparent,
                Color.White.copy(alpha = 0.06f),
            ),
            start = rect.topLeft,
            end = Offset(rect.right, rect.top + h * 0.85f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 4. Caustic blobs inside the glass (bleed past the edge on purpose: the shell clips them).
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.07f), Color.Transparent),
            center = Offset(rect.left + w * 0.24f, rect.top + h * 0.18f),
            radius = maxOf(w * 0.22f, h * 0.95f),
        ),
        topLeft = Offset(rect.left + w * 0.03f, rect.top - h * 0.68f),
        size = Size(w * 0.42f, h * 1.75f),
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.primary.copy(alpha = 0.24f), palette.secondary.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(rect.left + w * 0.86f, rect.top + h * 0.86f),
            radius = maxOf(w * 0.24f, h * 1.05f),
        ),
        topLeft = Offset(rect.left + w * 0.64f, rect.top + h * 0.28f),
        size = Size(w * 0.46f, h * 1.25f),
    )
}

/** Luminous rim, thickness line, gloss band, specular dashes and coloured bottom lens light over [rect]. */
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
    val inset = 0.9.dp.toPx().coerceAtMost(minOf(w, h) * 0.1f)
    val stroke = 1.25.dp.toPx().coerceAtMost(minOf(w, h) * 0.12f)
    val innerR = (radiusPx - inset).coerceAtLeast(0f)

    // Top gloss band: clear liquid highlight hugging the upper edge, softer on expanded cards so their
    // own dark artwork keeps its contrast.
    val glossAlpha = lerpF(0.36f, 0.15f, travel.coerceIn(0f, 1f))
    val glossInset = inset + stroke * 0.6f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = glossAlpha),
                Color.White.copy(alpha = glossAlpha * 0.28f),
                Color.Transparent,
            ),
            startY = rect.top,
            endY = rect.top + h * lerpF(0.60f, 0.44f, travel.coerceIn(0f, 1f)),
        ),
        topLeft = Offset(rect.left + glossInset, rect.top + glossInset),
        size = Size((w - 2f * glossInset).coerceAtLeast(0f), (h - 2f * glossInset).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radiusPx - glossInset).coerceAtLeast(0f), (radiusPx - glossInset).coerceAtLeast(0f)),
    )

    // Luminous rim: white hot top-left → theme primary → mid sheen → theme secondary → white bottom-right.
    val rimColors = listOf(
        Color.White.copy(alpha = 0.96f),
        palette.primary.copy(alpha = 0.62f),
        Color.White.copy(alpha = 0.20f),
        palette.secondary.copy(alpha = 0.62f),
        Color.White.copy(alpha = 0.84f),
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

    // Inner dark refraction line just under the rim gives the glass thickness.
    val innerInset = inset + stroke * 1.7f
    if (w > innerInset * 2f && h > innerInset * 2f) {
        drawRoundRect(
            color = Color(0xFF02050C).copy(alpha = 0.42f),
            topLeft = Offset(rect.left + innerInset, rect.top + innerInset),
            size = Size(w - 2f * innerInset, h - 2f * innerInset),
            cornerRadius = CornerRadius((radiusPx - innerInset).coerceAtLeast(0f), (radiusPx - innerInset).coerceAtLeast(0f)),
            style = Stroke(width = stroke * 0.55f),
        )
    }

    // Specular dashes: bright top-left glint and a cool palette glint bottom-right.
    val dashInset = radiusPx * 1.15f
    val dashLen = w * 0.16f
    if (w > dashInset * 2f + dashLen * 0.5f) {
        val yTop = rect.top + 3.1.dp.toPx().coerceAtMost(h * 0.22f)
        val topFade = 1f - 0.45f * travel.coerceIn(0f, 1f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f * topFade), Color.Transparent),
                startX = rect.left + dashInset,
                endX = rect.left + dashInset + dashLen,
            ),
            start = Offset(rect.left + dashInset, yTop),
            end = Offset(rect.left + dashInset + dashLen, yTop),
            strokeWidth = 1.4.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        val yBottom = rect.bottom - 3.1.dp.toPx().coerceAtMost(h * 0.22f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, palette.secondary.copy(alpha = 0.55f * topFade)),
                startX = rect.right - dashInset - dashLen * 0.8f,
                endX = rect.right - dashInset,
            ),
            start = Offset(rect.right - dashInset - dashLen * 0.8f, yBottom),
            end = Offset(rect.right - dashInset, yBottom),
            strokeWidth = 1.2.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }

    // Coloured lens light pooling along the bottom edge (theme + alert accent).
    val lensY = rect.bottom - inset - 1.1.dp.toPx()
    val lensStart = rect.left + radiusPx * 0.8f
    val lensEnd = rect.right - radiusPx * 0.8f
    if (lensEnd > lensStart + 2f) {
        val lensColors = listOf(
            Color.Transparent,
            palette.tertiary.copy(alpha = 0.26f),
            (accent ?: palette.primary).copy(alpha = 0.40f),
            palette.secondary.copy(alpha = 0.24f),
            Color.Transparent,
        )
        drawLine(
            brush = Brush.horizontalGradient(colors = lensColors, startX = lensStart, endX = lensEnd),
            start = Offset(lensStart, lensY),
            end = Offset(lensEnd, lensY),
            strokeWidth = 1.6.dp.toPx(),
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
    val previewItem = IdleItem(time = "9:41", batteryPercent = 76)
    val holeDp = 22f
    val pillWidthDp = IslandDimens.compactWidthWithHole(previewItem, holeDp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center,
    ) {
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
        val pillRadiusDp = IslandDimens.COMPACT_RADIUS
        Canvas(
            Modifier
                .align(Alignment.Center)
                .size(pillWidthDp.dp, IslandDimens.COMPACT_HEIGHT.dp)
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
                .size(pillWidthDp.dp, IslandDimens.COMPACT_HEIGHT.dp)
        ) {
            IslandHolePillContent(item = previewItem, holeWidthDp = holeDp)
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
