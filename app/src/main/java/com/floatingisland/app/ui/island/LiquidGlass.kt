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
 * Liquid Glass body following the reference CSS recipe:
 *  - deep indigo legibility scrim (`#0f1021`) with vivid theme colour spots (primary top-left,
 *    secondary top-right, tertiary bottom-centre) like the CSS body backdrop;
 *  - the reference card fill `linear-gradient(135deg, white .16, white .05)`;
 *  - soft top gloss and bottom thickening shadow, plus restrained liquid droplets.
 * Combined with the platform window backdrop blur (API 31+) the app or wallpaper behind shows through.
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

    // 1. Legibility scrim: deep indigo glass base so white text stays crisp over any backdrop.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F1021).copy(alpha = 0.30f),
                Color(0xFF0B0C1A).copy(alpha = 0.36f),
                Color(0xFF070812).copy(alpha = 0.44f),
            ),
            startY = rect.top,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 2. Reference card fill: 135° white glass gradient (.16 → .05).
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.05f),
            ),
            start = rect.topLeft,
            end = Offset(rect.right, rect.bottom),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 3. Vivid theme spots bleeding through the glass (violet 20/25, cyan 80/30, pink 60/80).
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(palette.primary.copy(alpha = 0.28f), palette.primary.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(rect.left + w * 0.16f, rect.top + h * 0.12f),
            radius = maxOf(w * 0.42f, h * 1.45f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(palette.secondary.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(rect.left + w * 0.86f, rect.top + h * 0.20f),
            radius = maxOf(w * 0.40f, h * 1.40f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(palette.tertiary.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(rect.left + w * 0.52f, rect.top + h * 0.92f),
            radius = maxOf(w * 0.48f, h * 1.55f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    if (accent != null) {
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.08f), Color.Transparent),
                center = rect.center,
                radius = maxOf(w * 0.56f, h * 1.55f),
            ),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = corner,
        )
    }

    // 4. Soft top gloss (inset highlight feel) + gentle dark centre veil for legibility.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.06f),
                Color.Transparent,
            ),
            startY = rect.top,
            endY = rect.top + h * 0.46f,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF060A18).copy(alpha = 0.16f), Color.Transparent),
            center = rect.center,
            radius = maxOf(w * 0.55f, h * 1.7f),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 5. Bottom thickening shadow.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFF02040C).copy(alpha = 0.26f)),
            startY = rect.top + h * 0.58f,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 6. Restrained liquid droplets: top-left glint and a small lower-right reflection.
    val dropX = rect.left + w * 0.16f
    val dropY = rect.top + h * 0.24f
    drawCircle(Color.White.copy(alpha = 0.26f), radius = h * 0.060f, center = Offset(dropX, dropY))
    drawCircle(Color.White.copy(alpha = 0.78f), radius = h * 0.028f, center = Offset(dropX - h * 0.01f, dropY - h * 0.01f))
    drawCircle(Color.White.copy(alpha = 0.18f), radius = h * 0.032f, center = Offset(rect.right - w * 0.12f, rect.bottom - h * 0.70f))
}

/**
 * Reference card finishing: crisp 1 px `rgba(255,255,255,.28)` border, `inset 0 1px 1px white .65`
 * top highlight and `inset 0 -1px 2px white .15` bottom reflection, soft top gloss band, short
 * specular dashes and a restrained theme-coloured lens line along the lower edge.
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
    val stroke = 1.2.dp.toPx().coerceAtMost(minOf(w, h) * 0.13f)
    val innerR = (radiusPx - inset).coerceAtLeast(0f)
    val t = travel.coerceIn(0f, 1f)

    // 1. Top gloss band: contained white sheen (reference inset highlight, softer on expanded cards).
    val glossAlpha = lerpF(0.26f, 0.12f, t)
    val glossInset = inset + stroke * 0.6f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = glossAlpha),
                Color.White.copy(alpha = glossAlpha * 0.28f),
                Color.Transparent,
            ),
            startY = rect.top,
            endY = rect.top + h * lerpF(0.46f, 0.36f, t),
        ),
        topLeft = Offset(rect.left + glossInset, rect.top + glossInset),
        size = Size((w - 2f * glossInset).coerceAtLeast(0f), (h - 2f * glossInset).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radiusPx - glossInset).coerceAtLeast(0f), (radiusPx - glossInset).coerceAtLeast(0f)),
    )

    // 2. Crisp border: white .28 with a faint theme refraction around the middle (reference 1px border).
    val rimColors = listOf(
        Color.White.copy(alpha = 0.34f),
        Color.White.copy(alpha = 0.28f),
        palette.primary.copy(alpha = 0.30f).compositeOver(Color.White.copy(alpha = 0.26f)),
        Color.White.copy(alpha = 0.24f),
        palette.secondary.copy(alpha = 0.26f).compositeOver(Color.White.copy(alpha = 0.26f)),
        Color.White.copy(alpha = 0.32f),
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

    // 3. Inset top highlight + bottom reflection (inset 0 1px 1px white .65 / inset 0 -1px 2px white .15).
    val innerInset = inset + stroke * 1.4f
    if (w > innerInset * 2f && h > innerInset * 2f) {
        val innerRadius = (radiusPx - innerInset).coerceAtLeast(0f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.65f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.03f),
                    Color.White.copy(alpha = 0.15f),
                ),
                startY = rect.top,
                endY = rect.bottom,
            ),
            topLeft = Offset(rect.left + innerInset, rect.top + innerInset),
            size = Size(w - 2f * innerInset, h - 2f * innerInset),
            cornerRadius = CornerRadius(innerRadius, innerRadius),
            style = Stroke(width = stroke * 0.9f),
        )
        val lipInset = innerInset + stroke
        if (w > lipInset * 2f && h > lipInset * 2f) {
            val lipRadius = (radiusPx - lipInset).coerceAtLeast(0f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.15f)),
                    startY = rect.top,
                    endY = rect.bottom,
                ),
                topLeft = Offset(rect.left + lipInset, rect.top + lipInset),
                size = Size(w - 2f * lipInset, h - 2f * lipInset),
                cornerRadius = CornerRadius(lipRadius, lipRadius),
                style = Stroke(width = stroke),
            )
        }
    }

    // 4. Specular dashes + glint (short white highlights like the CSS inset glow).
    val dashInset = radiusPx * 1.05f
    val dashLen = w * 0.22f
    if (w > dashInset * 2f + dashLen * 0.5f) {
        val fade = 1f - 0.40f * t
        val yTop = rect.top + 2.4.dp.toPx().coerceAtMost(h * 0.20f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White.copy(alpha = 0.90f * fade), Color.White.copy(alpha = 0.28f * fade), Color.Transparent),
                startX = rect.left + dashInset,
                endX = rect.left + dashInset + dashLen,
            ),
            start = Offset(rect.left + dashInset, yTop),
            end = Offset(rect.left + dashInset + dashLen, yTop),
            strokeWidth = 1.6.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        val yBottom = rect.bottom - 2.4.dp.toPx().coerceAtMost(h * 0.20f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.36f * fade), Color.White.copy(alpha = 0.58f * fade)),
                startX = rect.right - dashInset - dashLen * 0.8f,
                endX = rect.right - dashInset,
            ),
            start = Offset(rect.right - dashInset - dashLen * 0.8f, yBottom),
            end = Offset(rect.right - dashInset, yBottom),
            strokeWidth = 1.3.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        val glintX = rect.left + dashInset + dashLen * 0.10f
        val glintY = rect.top + h * 0.24f
        val glintR = 1.15f.dp.toPx().coerceAtMost(h * 0.08f)
        drawCircle(Color.White.copy(alpha = 0.24f * fade), radius = glintR * 2.6f, center = Offset(glintX, glintY))
        drawCircle(Color.White.copy(alpha = 0.86f * fade), radius = glintR, center = Offset(glintX, glintY))
    }

    // 5. Bottom lens line: mostly white with a hint of the active accent / theme.
    val lensY = rect.bottom - inset - 1.1.dp.toPx()
    val lensStart = rect.left + radiusPx * 0.75f
    val lensEnd = rect.right - radiusPx * 0.75f
    if (lensEnd > lensStart + 2f) {
        val lensColors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = 0.26f),
            (accent ?: palette.primary).copy(alpha = 0.30f).compositeOver(Color.White.copy(alpha = 0.34f)),
            palette.secondary.copy(alpha = 0.22f).compositeOver(Color.White.copy(alpha = 0.32f)),
            Color.White.copy(alpha = 0.26f),
            Color.Transparent,
        )
        drawLine(
            brush = Brush.horizontalGradient(colors = lensColors, startX = lensStart, endX = lensEnd),
            start = Offset(lensStart, lensY),
            end = Offset(lensEnd, lensY),
            strokeWidth = 1.5.dp.toPx(),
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
            // Vibrant backdrop copied from the reference demo: #0f1021 page with violet (20/25),
            // cyan (80/30) and pink (60/80) radial glows so the clear glass reads properly.
            drawRect(Color(0xFF0F1021))
            val w = size.width
            val h = size.height
            val radius = maxOf(w, h) * 0.58f
            fun blob(color: Color, x: Float, y: Float) {
                val c = Offset(w * x, h * y)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.45f), Color.Transparent),
                        center = c,
                        radius = radius,
                    ),
                    radius = radius,
                    center = c,
                )
            }
            blob(Color(0xFFA855F7), 0.20f, 0.25f)
            blob(Color(0xFF06B6D4), 0.80f, 0.30f)
            blob(Color(0xFFEC4899), 0.60f, 0.80f)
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
