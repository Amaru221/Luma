package com.floatingisland.app.ui.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.floatingisland.app.ui.rememberThrottledPhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * "Apricot Dusk": the demo wallpaper. A warm pastel top makes the black capsule pop; the lower half
 * falls into deep indigo so the glass dock sits on a rich, calm base. Thin orbit lines and grain give it
 * the editorial, Material 3 Expressive feel of the reference store art. Blobs drift very slowly.
 * Demo chrome only - the real overlay never draws a wallpaper.
 *
 * Performance (optimization plan): the static base gradient and the static orbit/grain/vignette layers
 * are separate Canvases that never read the animated phase, so Compose does not redraw them per frame.
 * Only the small middle layer with the drifting blobs follows the phase, throttled to ~30 fps instead
 * of the display refresh rate. When [animated] is false (inactive/paused screen, static previews) the
 * phase stays fixed and no frame loop runs.
 */
@Composable
fun ApricotDuskWallpaper(modifier: Modifier = Modifier, animated: Boolean = true) {
    val phaseState = rememberThrottledPhase(
        durationMs = 30_000,
        fps = 30,
        enabled = animated,
        initialValue = if (animated) 0f else 0.18f,
    )
    Box(modifier) {
        // Layer 1: static base dusk gradient.
        Canvas(Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color(0xFFFADBBE),
                    0.20f to Color(0xFFF5BAA4),
                    0.44f to Color(0xFFD29DCE),
                    0.68f to Color(0xFF836BC0),
                    0.86f to Color(0xFF42358B),
                    1.00f to Color(0xFF211B4D),
                )
            )
        }

        // Layer 2: moving soft blobs (only this layer redraws while the wallpaper is visible).
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val t = phaseState.value * 2f * PI.toFloat()

            // Mint glow, top-left
            val mintCenter = Offset(w * 0.02f + sin(t) * w * 0.035f, h * 0.07f + cos(t * 0.8f) * h * 0.014f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFDDFBEB).copy(alpha = 0.95f), Color(0xFFCBEFE1).copy(alpha = 0.38f), Color.Transparent),
                    center = mintCenter,
                    radius = w * 0.86f,
                ),
                radius = w * 0.86f,
                center = mintCenter,
            )

            // Sky blue glow, right
            val skyCenter = Offset(w * 1.02f + cos(t * 0.9f) * w * 0.03f, h * 0.19f + sin(t * 1.1f) * h * 0.02f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFC8E5FF).copy(alpha = 0.76f), Color.Transparent),
                    center = skyCenter,
                    radius = w * 0.68f,
                ),
                radius = w * 0.68f,
                center = skyCenter,
            )

            // Peach bloom, center-left
            val peachCenter = Offset(w * 0.16f + cos(t * 0.7f + 1f) * w * 0.04f, h * 0.41f + sin(t * 0.9f + 0.4f) * h * 0.025f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD1A8).copy(alpha = 0.66f), Color.Transparent),
                    center = peachCenter,
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = peachCenter,
            )

            // Rose blob, right-middle
            val roseCenter = Offset(w * 0.88f + sin(t * 0.8f + 2f) * w * 0.04f, h * 0.62f + cos(t * 1.2f) * h * 0.02f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF9FB4).copy(alpha = 0.44f), Color.Transparent),
                    center = roseCenter,
                    radius = w * 0.66f,
                ),
                radius = w * 0.66f,
                center = roseCenter,
            )

            // Violet aura, lower-left
            val violetCenter = Offset(w * 0.08f + sin(t * 0.6f + 1.6f) * w * 0.03f, h * 0.80f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF8F7CE6).copy(alpha = 0.55f), Color.Transparent),
                    center = violetCenter,
                    radius = w * 0.74f,
                ),
                radius = w * 0.74f,
                center = violetCenter,
            )

            // Thin editorial orbit lines (slow horizontal drift, kept in the animated layer).
            val orbit = 1.4f * density
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = w * 0.92f,
                center = Offset(-w * 0.22f + sin(t * 0.5f) * w * 0.012f, h * 0.17f),
                style = Stroke(width = orbit),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.17f),
                radius = w * 0.72f,
                center = Offset(w * 1.10f + cos(t * 0.5f) * w * 0.012f, h * 0.24f),
                style = Stroke(width = orbit),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = w * 0.62f,
                center = Offset(w * 1.04f, h * 0.78f),
                style = Stroke(width = orbit),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.20f),
                startAngle = 205f,
                sweepAngle = 58f,
                useCenter = false,
                topLeft = Offset(-w * 0.55f, h * 0.02f),
                size = androidx.compose.ui.geometry.Size(w * 1.35f, h * 0.55f),
                style = Stroke(width = orbit, cap = StrokeCap.Round),
            )
        }

        // Layer 3: static film grain and bottom vignette (never redrawn per frame).
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            for (i in 0 until 150) {
                val fx = ((i * 0.6180339887f) % 1f)
                val fy = ((i * 0.4142135623f + 0.13f) % 1f)
                val radius = (0.7f + ((i * 37) % 10) / 12f) * density * 0.5f
                val light = i % 3 != 0
                drawCircle(
                    color = if (light) Color.White.copy(alpha = 0.05f + ((i * 13) % 5) * 0.012f)
                    else Color(0xFF1A1233).copy(alpha = 0.035f),
                    radius = radius,
                    center = Offset(fx * w, fy * h),
                )
            }

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF16123A).copy(alpha = 0.36f)),
                    startY = h * 0.72f,
                    endY = h,
                )
            )
        }
    }
}
