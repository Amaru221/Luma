package com.floatingisland.app.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.EntranceEffect
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.motion.IslandDimens
import kotlinx.coroutines.delay

private const val PREVIEW_HEIGHT_DP = 152f
private const val PREVIEW_PILL_TOP_DP = 58f
private const val PREVIEW_PILL_WIDTH_DP = 104f
private const val PREVIEW_ALERT_ACCENT = 0xFFA9E8C6

/**
 * Small live preview of the selected entrance flourish: a fake alert capsule near the top of a dark
 * phone-like strip with the real [drawEntranceEffect] animation playing around it (behind the capsule,
 * exactly like on stage). It replays whenever the selection changes and then loops with a short pause,
 * so the user sees what the chosen effect will look like. Only the draw phase invalidates per frame; the
 * animation is idle for [EntranceEffect.None].
 */
@Composable
internal fun EntranceEffectPreview(
    effect: EntranceEffect,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIslandPalette.current
    val glass = LocalIslandSettings.current.pillStyle == PillStyle.LiquidGlass
    val accent = Color(PREVIEW_ALERT_ACCENT.toInt())
    val progress = remember { Animatable(0f) }
    var replay by remember { mutableIntStateOf(0) }

    LaunchedEffect(effect) {
        progress.snapTo(0f)
        replay++
        if (effect == EntranceEffect.None) return@LaunchedEffect
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(ENTRANCE_EFFECT_DURATION_MS, easing = LinearEasing))
            delay(750L)
        }
    }

    val previewAlert = remember {
        IslandAlert(title = "", icon = AlertIcon.Location, accent = PREVIEW_ALERT_ACCENT, holdMs = 1_600L, status = true, active = true)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PREVIEW_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1D2348), Color(0xFF111329), Color(0xFF090A13))
                )
            ),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val pillW = PREVIEW_PILL_WIDTH_DP.dp.toPx()
            val pillH = IslandDimens.COMPACT_HEIGHT.dp.toPx()
            val left = (size.width - pillW) / 2f
            val top = PREVIEW_PILL_TOP_DP.dp.toPx()
            val rect = Rect(left, top, left + pillW, top + pillH)
            val radius = IslandDimens.COMPACT_RADIUS.dp.toPx()
            val t = progress.value
            if (effect != EntranceEffect.None && t > 0f && t < 1f) {
                drawEntranceEffect(
                    effect = effect,
                    t = t,
                    rect = rect,
                    radius = radius,
                    accent = accent,
                    primary = palette.primary,
                    secondary = palette.secondary,
                    tertiary = palette.tertiary,
                )
            }
            // The capsule sits on top of the flourish, just like the real shell over the effect layer.
            if (glass) {
                withRoundedClip(rect, radius) {
                    drawLiquidGlassBase(rect, radius, palette, accent)
                    drawLiquidGlassOverlay(rect, radius, travel = 0f, palette = palette, accent = accent)
                }
            } else {
                drawRoundRect(
                    color = IslandColors.CapsulePill,
                    topLeft = rect.topLeft,
                    size = Size(rect.width, rect.height),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = PREVIEW_PILL_TOP_DP.dp)
                .requiredSize(PREVIEW_PILL_WIDTH_DP.dp, IslandDimens.COMPACT_HEIGHT.dp)
                .clip(RoundedCornerShape(IslandDimens.COMPACT_RADIUS.dp))
                .background(if (glass) Color.Transparent else IslandColors.CapsulePill),
            contentAlignment = Alignment.Center,
        ) {
            key(replay) {
                IslandAlertPillContent(alert = previewAlert)
            }
        }
    }
}
