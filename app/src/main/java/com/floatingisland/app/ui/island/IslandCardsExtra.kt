package com.floatingisland.app.ui.island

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material3.Icon
import com.floatingisland.app.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.AppShortcut
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoteEntry
import com.floatingisland.core.model.NotesItem
import java.util.Locale
import kotlin.math.roundToInt

// ------------------------------------------------------------------------------------------------ Barcode

@Composable
internal fun BarcodeCard(item: BarcodeItem, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF101218), Color(0xFF07080B)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Mint.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.92f, 0f),
                        radius = size.width * 0.6f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = TextStyle(color = IslandColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
                    )
                    Text(
                        text = item.subtitle,
                        style = TextStyle(color = Color.White.copy(alpha = 0.58f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = item.badge,
                        style = TextStyle(color = Color.White.copy(alpha = 0.90f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFF6F2E8))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Canvas(Modifier.fillMaxWidth().height(36.dp)) {
                        if (size.width <= 0f) return@Canvas
                        val bars = ArrayList<Pair<Int, Int>>()
                        fun addCode(charCode: Int) {
                            val seed = (charCode * 1103515245 + 12345) and 0x7fffffff
                            val bar = 1 + (seed % 3)
                            val gap = 1 + ((seed / 7) % 3)
                            bars.add(bar to gap)
                        }
                        addCode(104)
                        for (ch in item.code) if (ch != ' ') addCode(ch.code)
                        addCode(105)
                        val totalUnits = bars.sumOf { (bar, gap) -> bar + gap } + 2
                        val unit = size.width / totalUnits
                        var x = unit
                        for ((bar, gap) in bars) {
                            drawRect(
                                color = Color(0xFF17191F),
                                topLeft = Offset(x, 0f),
                                size = Size(unit * bar, size.height),
                            )
                            x += unit * (bar + gap)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.code,
                        style = TextStyle(
                            color = Color(0xFF1B1D24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.4.sp,
                        ),
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Notes / checklist

@Composable
internal fun NotesCard(item: NotesItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val ink = Color(0xFF10231A)
    val green = Color(0xFF1E6B45)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0D1A14), Color(0xFF070C0A)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Mint.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = size.width * 0.6f,
                    )
                )
            }
            .padding(start = 12.dp, end = 12.dp, top = 12.dp + LocalCardTopInset.current, bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFE4F7E8), Color(0xFFCFEDD6))))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SlotIcon(slot = IconSlot.Notes, defaultTint = green, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = item.title,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
                    )
                    Text(
                        text = "${item.doneCount}/${item.entries.size}",
                        style = TextStyle(
                            color = ink.copy(alpha = 0.55f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                Spacer(Modifier.height(3.dp))
                item.entries.take(4).forEachIndexed { index, entry ->
                    NoteRow(
                        entry = entry,
                        ink = ink,
                        green = green,
                        onClick = { callbacks.onNoteToggle(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteRow(
    entry: NoteEntry,
    ink: Color,
    green: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Checkbox, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .clip(CircleShape)
                .then(
                    if (entry.done) Modifier.background(green)
                    else Modifier.border(1.7.dp, green.copy(alpha = 0.55f), CircleShape)
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (entry.done) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFFE8F8EC),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = entry.text,
            style = TextStyle(
                color = ink.copy(alpha = if (entry.done) 0.48f else 0.92f),
                fontSize = 13.5.sp,
                fontWeight = if (entry.done) FontWeight.Medium else FontWeight.SemiBold,
                textDecoration = if (entry.done) TextDecoration.LineThrough else null,
            ),
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------------------------------ Navigation

@Composable
internal fun NavigationCard(item: NavigationItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val animatedProgress by animateFloatAsState(
        targetValue = item.safeProgress,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 160f),
        label = "navProgress",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0C1D2E), Color(0xFF060D15)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Sky.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.05f, 0f),
                        radius = size.width * 0.65f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Mint.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width, size.height),
                        radius = size.width * 0.55f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlotIconBubble(
                    slot = IconSlot.Navigation,
                    defaultTint = Color(0xFF06131F),
                    defaultContainer = IslandColors.Sky,
                    defaultGradient = Brush.linearGradient(listOf(IslandColors.Sky, Color(0xFF5FA8FF))),
                    size = 44.dp,
                    iconSize = 24.dp,
                )
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = item.distance,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                lineHeight = 23.sp,
                            ),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = item.maneuver,
                            modifier = Modifier.padding(bottom = 2.dp),
                            style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        )
                    }
                    Text(
                        text = item.road,
                        style = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = item.eta,
                        style = TextStyle(color = IslandColors.MintBright, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = "${item.remainingMin} min",
                        style = TextStyle(color = Color.White.copy(alpha = 0.56f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    )
                }
                Spacer(Modifier.width(8.dp))
                CardIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Exit navigation",
                    onClick = callbacks.onDismissCard,
                    size = 32.dp,
                    container = Color.White.copy(alpha = 0.08f),
                    iconSize = 15.dp,
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(IslandColors.Sky, IslandColors.Mint, IslandColors.Violet.lighten(0.1f)))),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = String.format(Locale.US, "%.1f km left · %d min · ETA %s", item.remainingKm, item.remainingMin, item.eta),
                    style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                )
                // Real Google Maps link: opens navigation (Maps app if installed, browser fallback).
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(IslandColors.Sky.copy(alpha = 0.24f))
                        .clickable(role = Role.Button, onClick = { callbacks.onAppLaunch("maps") })
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Google Maps",
                        style = TextStyle(color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ App search

@Composable
internal fun AppSearchCard(item: AppSearchItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val transition = rememberInfiniteTransition(label = "searchCursor")
    val cursorAlpha by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "cursorAlpha",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF11121C), Color(0xFF07070C)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Violet.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.92f, 0f),
                        radius = size.width * 0.6f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Sky.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(0f, size.height),
                        radius = size.width * 0.55f,
                    )
                )
            }
            .padding(start = 14.dp, end = 14.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SlotIcon(
                    slot = IconSlot.Search,
                    defaultTint = Color.White.copy(alpha = 0.66f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = item.query,
                    style = TextStyle(color = IslandColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                )
                Spacer(Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(18.dp)
                        .graphicsLayer { alpha = cursorAlpha }
                        .background(IslandColors.MintBright),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Search apps",
                    style = TextStyle(color = Color.White.copy(alpha = 0.35f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Suggested",
                style = TextStyle(color = Color.White.copy(alpha = 0.48f), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                item.shortcuts.take(5).forEach { shortcut ->
                    AppShortcutChip(
                        shortcut = shortcut,
                        onClick = { callbacks.onAppLaunch(shortcut.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppShortcutChip(shortcut: AppShortcut, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val accent = Color(shortcut.accent)
    Column(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.93f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent.lighten(0.18f), accent))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = appIcon(shortcut.iconKey),
                contentDescription = null,
                tint = Color(0xFF0D0F14),
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = shortcut.label,
            style = TextStyle(color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

private fun appIcon(key: String): ImageVector = when (key) {
    "music" -> Icons.Rounded.MusicNote
    "map" -> Icons.Rounded.Map
    "photo" -> Icons.Rounded.PhotoCamera
    "note" -> Icons.Rounded.Edit
    else -> Icons.Rounded.Public
}

@Suppress("unused")
private fun percentText(value: Float): String = "${(value.coerceIn(0f, 1f) * 100).roundToInt()}%"
