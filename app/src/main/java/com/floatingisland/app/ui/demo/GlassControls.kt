package com.floatingisland.app.ui.demo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import com.floatingisland.app.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.ui.island.pressScale
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import kotlin.math.roundToInt

/** Slim custom slider used by the Lab (scrub progress, spring tuning). */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = IslandColors.Mint,
) {
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
        label = "sliderFraction",
    )
    val thumbScale by animateFloatAsState(if (enabled) 1f else 0.82f, label = "sliderThumbScale")

    Canvas(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(enabled, valueRange) {
                if (enabled) {
                    detectTapGestures { offset ->
                        val pad = 10.dp.toPx()
                        val span = (size.width - pad * 2f).coerceAtLeast(1f)
                        val f = ((offset.x - pad) / span).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                    }
                }
            }
            .pointerInput(enabled, valueRange) {
                if (enabled) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val pad = 10.dp.toPx()
                        val span = (size.width - pad * 2f).coerceAtLeast(1f)
                        val f = ((change.position.x - pad) / span).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                    }
                }
            }
    ) {
        val cy = size.height / 2f
        val pad = 10.dp.toPx()
        val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
        val trackH = 6.dp.toPx()
        drawRoundRect(
            color = Color.White.copy(alpha = if (enabled) 0.14f else 0.07f),
            topLeft = androidx.compose.ui.geometry.Offset(pad, cy - trackH / 2f),
            size = androidx.compose.ui.geometry.Size(trackW, trackH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2f, trackH / 2f),
        )
        val activeW = trackW * animated.coerceIn(0f, 1f)
        if (enabled && activeW > trackH / 2f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), accent)),
                topLeft = androidx.compose.ui.geometry.Offset(pad, cy - trackH / 2f),
                size = androidx.compose.ui.geometry.Size(activeW, trackH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2f, trackH / 2f),
            )
        }
        val cx = pad + trackW * animated.coerceIn(0f, 1f)
        drawCircle(
            color = Color.Black.copy(alpha = if (enabled) 0.28f else 0.12f),
            radius = 9.dp.toPx() * thumbScale,
            center = androidx.compose.ui.geometry.Offset(cx, cy + 1.5.dp.toPx()),
        )
        drawCircle(
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.42f),
            radius = 8.5.dp.toPx() * thumbScale,
            center = androidx.compose.ui.geometry.Offset(cx, cy),
        )
        if (enabled) {
            drawCircle(color = accent, radius = 3.dp.toPx() * thumbScale, center = androidx.compose.ui.geometry.Offset(cx, cy))
        }
    }
}

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    val palette = LocalIslandPalette.current
    val resolvedAccent = accent ?: palette.primary
    val trackColor by animateColorAsState(
        targetValue = if (checked) resolvedAccent else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(180),
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "switchThumb",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .clickable(interactionSource = interaction, indication = null, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .graphicsLayer {
                    shadowElevation = 5.dp.toPx()
                    shape = CircleShape
                    clip = true
                }
                .background(if (checked) palette.onPrimary else Color.White.copy(alpha = 0.92f)),
        )
    }
}

enum class DockButtonStyle { Primary, Amber, Neutral, Outline, Active, Danger }

@Composable
fun DockButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DockButtonStyle = DockButtonStyle.Neutral,
    enabled: Boolean = true,
    height: Dp = 44.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val palette = LocalIslandPalette.current
    val container: Color
    val content: Color
    val border: Color?
    when (style) {
        DockButtonStyle.Primary -> { container = palette.primary; content = palette.onPrimary; border = null }
        DockButtonStyle.Amber -> { container = palette.secondaryBase.copy(alpha = 0.16f); content = palette.secondary; border = palette.secondaryBase.copy(alpha = 0.24f) }
        DockButtonStyle.Neutral -> { container = Color.White.copy(alpha = 0.08f); content = IslandColors.TextPrimary; border = null }
        DockButtonStyle.Outline -> { container = Color.White.copy(alpha = 0.05f); content = Color.White.copy(alpha = 0.90f); border = Color.White.copy(alpha = 0.14f) }
        DockButtonStyle.Active -> { container = palette.primary.copy(alpha = 0.17f); content = palette.primary; border = palette.primary.copy(alpha = 0.32f) }
        DockButtonStyle.Danger -> { container = IslandColors.Red.copy(alpha = 0.16f); content = Color(0xFFFF9AA1); border = IslandColors.Red.copy(alpha = 0.24f) }
    }
    Row(
        modifier = modifier
            .height(height)
            .pressScale(interaction, pressedScale = 0.96f)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) container else container.copy(alpha = 0.4f))
            .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(50)) else Modifier)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) content else content.copy(alpha = 0.45f),
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = TextStyle(
                color = if (enabled) content else content.copy(alpha = 0.45f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ContentChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) bringIntoView.bringIntoView()
    }
    val bg = if (selected) IslandColors.TextPrimary else Color.White.copy(alpha = 0.07f)
    val fg = if (selected) Color(0xFF15121F) else Color.White.copy(alpha = 0.80f)
    // The selected chip reserves trailing room so bringIntoView scrolls it clear of the right-edge fade.
    Box(
        modifier = modifier
            .bringIntoViewRequester(bringIntoView)
            .padding(end = if (selected) 24.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .height(36.dp)
                .pressScale(interaction, pressedScale = 0.95f)
                .clip(RoundedCornerShape(50))
                .background(bg)
                .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(text = label, style = TextStyle(color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
    }
}

@Composable
fun SegmentedTabs(
    tabs: List<Pair<String, ImageVector>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(4.dp)
    ) {
        val tabWidth = (maxWidth - 0.dp) / tabs.size
        val offset by animateDpAsState(
            targetValue = tabWidth * selected,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
            label = "tabOffset",
        )
        Box(
            modifier = Modifier
                .offset(x = offset)
                .width(tabWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    shadowElevation = 6.dp.toPx()
                    shape = RoundedCornerShape(50)
                    clip = true
                }
                .background(IslandColors.TextPrimary),
        )
        Row(Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, (label, icon) ->
                val isSelected = index == selected
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(index) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) Color(0xFF15121F) else Color.White.copy(alpha = 0.66f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = TextStyle(
                            color = if (isSelected) Color(0xFF15121F) else Color.White.copy(alpha = 0.78f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}

/** Small selectable toggle chip used in the Lab ("Cámara lenta", "HUD"…). */
@Composable
fun ToggleChip(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val palette = LocalIslandPalette.current
    val bg = if (checked) palette.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f)
    val fg = if (checked) palette.primary else Color.White.copy(alpha = 0.74f)
    Row(
        modifier = modifier
            .height(30.dp)
            .pressScale(interaction, pressedScale = 0.95f)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .then(if (checked) Modifier.border(1.dp, palette.primary.copy(alpha = 0.30f), RoundedCornerShape(50)) else Modifier)
            .clickable(interactionSource = interaction, indication = null, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(3.dp))
        Text(text = label, style = TextStyle(color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
    }
}

@Composable
fun LabLabel(text: String, value: String, modifier: Modifier = Modifier, valueColor: Color = IslandColors.MintBright) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = text, style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium), maxLines = 1, softWrap = false)
        Spacer(Modifier.width(6.dp))
        Text(
            text = value,
            style = TextStyle(color = valueColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Compact stats shown in the debug HUD. */
@Composable
fun HudLine(text: String, color: Color = Color(0xFF9CF0C8)) {
    Text(
        text = text,
        style = TextStyle(
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            lineHeight = 14.sp,
        ),
        maxLines = 1,
    )
}
