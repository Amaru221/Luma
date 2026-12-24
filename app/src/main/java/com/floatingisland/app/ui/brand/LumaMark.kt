package com.floatingisland.app.ui.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Luma brand mark: the island capsule (glossy near-black pill) with an aurora spark (the "luma") and a
 * mint beacon dot, floating over a midnight aurora squircle. Mirrors the launcher icon
 * (`ic_launcher_foreground` + `ic_launcher_background`) so the in-app header and the home-screen icon
 * share the same identity. Pure Canvas, scales to any size.
 */
@Composable
fun LumaMark(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF171E46), Color(0xFF0C0F26), Color(0xFF1C0F36)),
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Aurora glows: mint top-left, violet bottom-right, sky on the right edge.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x80A9E8C6), Color(0x22A9E8C6), Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.16f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.22f, h * 0.16f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x80C7B8FF), Color(0x22C7B8FF), Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.90f),
                    radius = w * 0.66f,
                ),
                radius = w * 0.66f,
                center = Offset(w * 0.86f, h * 0.90f),
            )
            // Capsule: glossy near-black pill with a hairline rim.
            val pillW = w * 0.68f
            val pillH = h * 0.28f
            val left = (w - pillW) / 2f
            val top = (h - pillH) / 2f
            val radius = CornerRadius(pillH / 2f, pillH / 2f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1D2645), Color(0xFF0A0D1A), Color(0xFF04060B)),
                    startY = top,
                    endY = top + pillH,
                ),
                topLeft = Offset(left, top),
                size = Size(pillW, pillH),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(left, top),
                size = Size(pillW, pillH),
                cornerRadius = radius,
                style = Stroke(width = (w * 0.014f).coerceAtLeast(1f)),
            )
            // Aurora spark (the luma): four-point star, mint -> sky -> violet.
            val c = Offset(left + pillH * 0.66f, top + pillH * 0.5f)
            val s = pillH * 0.36f
            val spark = Path().apply {
                moveTo(c.x, c.y - s * 1.25f)
                quadraticBezierTo(c.x + s * 0.24f, c.y - s * 0.24f, c.x + s * 1.25f, c.y)
                quadraticBezierTo(c.x + s * 0.24f, c.y + s * 0.24f, c.x, c.y + s * 1.25f)
                quadraticBezierTo(c.x - s * 0.24f, c.y + s * 0.24f, c.x - s * 1.25f, c.y)
                quadraticBezierTo(c.x - s * 0.24f, c.y - s * 0.24f, c.x, c.y - s * 1.25f)
                close()
            }
            drawPath(
                path = spark,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFE9FCF2), Color(0xFF9DEBF5), Color(0xFFB9A8FF)),
                    start = Offset(c.x - s, c.y - s),
                    end = Offset(c.x + s, c.y + s),
                ),
            )
            // Mint beacon dot with a soft halo.
            val dot = Offset(left + pillW - pillH * 0.56f, top + pillH * 0.5f)
            drawCircle(color = Color(0xFF5BE38F).copy(alpha = 0.35f), radius = pillH * 0.27f, center = dot)
            drawCircle(color = Color(0xFF5BE38F), radius = pillH * 0.13f, center = dot)
        }
    }
}
