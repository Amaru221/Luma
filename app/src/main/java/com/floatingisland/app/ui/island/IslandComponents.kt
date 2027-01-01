package com.floatingisland.app.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.app.ui.theme.GlassStyle
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.ui.theme.glassPill
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

internal fun ramp(value: Float, start: Float, end: Float): Float =
    if (end <= start) (if (value >= end) 1f else 0f) else ((value - start) / (end - start)).coerceIn(0f, 1f)

internal fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

internal fun formatMinSec(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%d:%02d", total / 60, total % 60)
}

internal fun formatTimer(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
}

/** Press feedback used by every tappable control inside the island and the dock. */
@Composable
internal fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.92f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Organic wavy seek bar shared by the music and flashlight cards. The active portion uses [activeBrush];
 * the rest stays as a quiet white baseline. Dragging updates [onProgressChange] with a 0..1 fraction;
 * when [onProgressCommit] is provided (media seek) the live callback is skipped and only the final
 * fraction on release is committed, avoiding a seek flood for every drag sample while the local knob
 * still follows the finger.
 */
@Composable
fun WaveSlider(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    activeBrush: Brush,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    interactionEnabled: Boolean = true,
    amplitudeDp: Float = 3.6f,
    wavelengthDp: Float = 30f,
    height: Dp = 36.dp,
    phaseDurationMs: Int = 2300,
    onProgressCommit: ((Float) -> Unit)? = null,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val phaseState: State<Float> = if (active) {
        rememberThrottledPhase(durationMs = phaseDurationMs, fps = 30)
    } else {
        remember { mutableFloatStateOf(0.32f) }
    }
    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentOnProgressCommit by rememberUpdatedState(onProgressCommit)
    // Local drag value so the knob follows the finger immediately (even if the parent state updates late)
    // and to know when the control is being modified: while adjusting the filled part is a straight line,
    // at rest the filled (already set) part is wavy and the remaining right part is straight.
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val shown = (dragValue ?: clamped).coerceIn(0f, 1f)
    val interacting = dragValue != null

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(interactionEnabled) {
                if (!interactionEnabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val first = (down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    var lastFraction = first
                    try {
                        down.consume()
                        dragValue = first
                        if (currentOnProgressCommit == null) currentOnProgressChange(first)
                        val completed = drag(down.id) { change ->
                            change.consume()
                            val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            lastFraction = fraction
                            dragValue = fraction
                            if (currentOnProgressCommit == null) currentOnProgressChange(fraction)
                        }
                        if (completed) currentOnProgressCommit?.invoke(lastFraction)
                    } finally {
                        dragValue = null
                    }
                }
            },
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f) return@Canvas
        val phase = phaseState.value
        val amplitude = amplitudeDp.dp.toPx()
        val wavelength = wavelengthDp.dp.toPx().coerceAtLeast(1f)
        val centerY = h / 2f

        fun yAt(x: Float): Float =
            centerY + sin((x / wavelength + phase) * (2f * PI.toFloat())) * amplitude

        val stroke = 3.dp.toPx()
        val knobX = shown * w

        // Remaining (right) side — what can still be increased: always a straight line.
        if (knobX < w - 0.5f) {
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = androidx.compose.ui.geometry.Offset(knobX.coerceAtLeast(0f), centerY),
                end = androidx.compose.ui.geometry.Offset(w, centerY),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }

        // Already set (left) side: straight while the user is adjusting, wavy + animated at rest.
        if (knobX > 0.5f) {
            if (interacting) {
                val straight = Path().apply {
                    moveTo(0f, centerY)
                    lineTo(knobX, centerY)
                }
                drawPath(straight, brush = activeBrush, style = Stroke(stroke * 2.8f, cap = StrokeCap.Round), alpha = 0.16f)
                drawPath(straight, brush = activeBrush, style = Stroke(stroke * 1.12f, cap = StrokeCap.Round))
            } else {
                val wave = Path()
                val overshoot = 4.dp.toPx()
                var x = -overshoot
                wave.moveTo(x, yAt(x))
                val step = 2.dp.toPx().coerceAtLeast(1f)
                while (x <= knobX + overshoot) {
                    x += step
                    val px = minOf(x, knobX)
                    wave.lineTo(px, yAt(px))
                }
                clipRect(left = 0f, top = 0f, right = knobX, bottom = h) {
                    drawPath(wave, brush = activeBrush, style = Stroke(stroke * 2.8f, cap = StrokeCap.Round), alpha = 0.16f)
                    drawPath(wave, brush = activeBrush, style = Stroke(stroke * 1.12f, cap = StrokeCap.Round))
                }
            }
        }

        // Knob: on the straight line while adjusting, riding the wave at rest.
        val knobY = if (interacting) centerY else yAt(knobX)
        drawCircle(color = Color.White, radius = 13.dp.toPx(), center = androidx.compose.ui.geometry.Offset(knobX, knobY), alpha = 0.10f)
        drawCircle(color = Color.White, radius = 6.2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(knobX, knobY))
        drawCircle(color = Color.Black.copy(alpha = 0.12f), radius = 2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(knobX, knobY))
    }
}

// (WaveSlider fills the width via Modifier.fillMaxWidth() and owns its height.)

/** Animated mini equalizer shown in the compact music pill. */
@Composable
fun EqualizerBars(
    active: Boolean,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(Color.White),
    barWidth: Dp = 2.5.dp,
    gap: Dp = 2.5.dp,
    maxHeight: Dp = 13.dp,
    barCount: Int = 4,
) {
    val phases: List<State<Float>> = if (active) {
        val durations = intArrayOf(520, 400, 640, 470, 560, 430)
        List(barCount) { index ->
            // Reverse 0.22 -> 1 -> 0.22 takes two durations; update at 30 fps.
            rememberThrottledPhase(durationMs = durations[index % durations.size] * 2, fps = 30)
        }
    } else {
        emptyList()
    }

    Canvas(modifier.size(width = barWidth * barCount + gap * (barCount - 1), height = maxHeight)) {
        val bw = barWidth.toPx()
        val gp = gap.toPx()
        val maxH = size.height
        val pattern = floatArrayOf(0.34f, 0.62f, 0.48f, 0.28f, 0.40f, 0.56f)
        for (i in 0 until barCount) {
            val value = if (active) {
                val pulse = 1f - kotlin.math.abs(phases[i].value * 2f - 1f)
                0.22f + 0.78f * pulse
            } else {
                pattern[i % pattern.size]
            }
            val h = value.coerceIn(0.12f, 1f) * maxH
            drawRoundRect(
                color = colors[i % colors.size],
                topLeft = androidx.compose.ui.geometry.Offset(i * (bw + gp), (maxH - h) / 2f),
                size = androidx.compose.ui.geometry.Size(bw, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw / 2f, bw / 2f),
            )
        }
    }
}

/** Circular icon button used across the expanded cards. */
@Composable
fun CardIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    container: Color = Color.White.copy(alpha = 0.10f),
    tint: Color = Color.White,
    iconSize: Dp = 20.dp,
    borderColor: Color? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    // Liquid Glass widget finish: round controls become reference glass keys / primary pills.
    if (LocalCardGlassAlpha.current < 0.999f) {
        val palette = LocalIslandPalette.current
        val isWhite = container.alpha > 0.95f && container.red > 0.95f && container.green > 0.95f && container.blue > 0.95f
        val isNeutral = container.alpha < 0.30f
        val style = if (isWhite) GlassStyle.Primary else GlassStyle.Pill
        val accent = when {
            isWhite -> palette.primary
            isNeutral -> null
            else -> container
        }
        val active = !isWhite && !isNeutral
        val resolvedTint = if (isWhite) Color.White else tint
        Box(
            modifier = modifier
                .size(size)
                .glassPill(
                    interactionSource = interaction,
                    accent = accent,
                    style = style,
                    active = active,
                    pressedScale = 0.90f,
                    liftDp = 2f,
                    shadowElevation = 4.dp,
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) resolvedTint else resolvedTint.copy(alpha = 0.4f),
                modifier = Modifier.size(iconSize),
            )
        }
        return
    }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction, pressedScale = 0.88f)
            .clip(CircleShape)
            .background(container)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(iconSize),
        )
    }
}
