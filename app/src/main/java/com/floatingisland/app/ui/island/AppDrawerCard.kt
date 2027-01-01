package com.floatingisland.app.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.i18n.Text
import com.floatingisland.app.ui.AppIconImage
import com.floatingisland.app.ui.theme.GlassStyle
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.app.ui.theme.drawGlassSurface
import com.floatingisland.app.ui.theme.glassCard
import com.floatingisland.core.model.AppDrawerEntry
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppDrawerTool
import com.floatingisland.core.motion.IslandDimens

/**
 * Clean headerless app drawer: just the user-selected apps/tools in a responsive grid (1-4 entries
 * on one row, 5-6 in 3x2, 7-8 in 4x2 with the last row centred). It follows the island theme: the
 * black capsule style gets a matching deep-black surface with vivid tool containers, while Liquid
 * Glass keeps the translucent frosted look. No title, count or header chrome is drawn.
 */
@Composable
internal fun AppDrawerCard(
    item: AppDrawerItem,
    callbacks: IslandCallbacks,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalIslandSettings.current.pillStyle == com.floatingisland.app.data.PillStyle.LiquidGlass
    val glassBgAlpha = LocalCardGlassAlpha.current
    val entries = item.visibleEntries
    val labelColor = if (glass) scheme.onSurface else Color(0xFFF5F6FA)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (glass) {
                    // Reference glass card: indigo scrim + 135° white sheen + vivid theme spot.
                    drawRect(Color(0xFF0F1021).copy(alpha = 0.30f * glassBgAlpha))
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f)),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(scheme.primary.copy(alpha = 0.24f * glassBgAlpha), Color.Transparent),
                            center = Offset(size.width * 0.18f, size.height * 0.22f),
                            radius = size.width * 0.70f,
                        ),
                    )
                } else {
                    // Black capsule theme: deep neutral black matching the rest of the island cards.
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF101119), Color(0xFF050609))))
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(scheme.primary.copy(alpha = 0.12f), Color.Transparent),
                            center = Offset(size.width * 0.10f, 0f),
                            radius = size.width * 0.72f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(IslandColors.Mint.copy(alpha = 0.06f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height),
                            radius = size.width * 0.55f,
                        ),
                    )
                }
            }
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = IslandDimens.APP_DRAWER_TOP.dp + LocalCardTopInset.current,
                bottom = IslandDimens.APP_DRAWER_BOTTOM.dp,
            ),
    ) {
        if (entries.isEmpty()) {
            EmptyDrawerState(
                glass = glass,
                labelColor = labelColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IslandDimens.APP_DRAWER_EMPTY.dp),
            )
        } else {
            AppDrawerGrid(
                entries = entries,
                glass = glass,
                labelColor = labelColor,
                onEntry = callbacks.onDrawerEntry,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AppDrawerGrid(
    entries: List<AppDrawerEntry>,
    glass: Boolean,
    labelColor: Color,
    onEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = IslandDimens.appDrawerColumns(entries.size)
    val gap = IslandDimens.APP_DRAWER_ROW_GAP.dp
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        // Cap single/short rows so one shortcut stays a tidy tile instead of stretching across the card.
        val cellWidth = minOf(
            (maxWidth - gap * (columns - 1)) / columns,
            104.dp,
        )
        val rows = entries.chunked(columns)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.width(cellWidth * row.size + gap * (row.size - 1)),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    row.forEach { entry ->
                        key(entry.id) {
                            AppDrawerTile(
                                entry = entry,
                                glass = glass,
                                labelColor = labelColor,
                                onClick = { onEntry(entry.id) },
                                modifier = Modifier
                                    .width(cellWidth)
                                    .height(IslandDimens.APP_DRAWER_CELL.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppDrawerTile(
    entry: AppDrawerEntry,
    glass: Boolean,
    labelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = if (glass) {
            modifier.glassCard(cornerDp = 20.dp, style = GlassStyle.Card, shadowElevation = 0.dp)
        } else {
            modifier
        },
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        contentColor = labelColor,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val tool = entry.tool
            if (tool != null) {
                val accent = toolAccent(tool)
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(shape)
                        .then(
                            if (glass) {
                                Modifier.drawBehind {
                                    drawGlassSurface(
                                        rect = Rect(0f, 0f, size.width, size.height),
                                        cornerRadius = 14.dp.toPx(),
                                        style = GlassStyle.Pill,
                                        accent = accent,
                                        active = true,
                                        scrimAlpha = 0.18f,
                                    )
                                }
                            } else {
                                Modifier
                                    .background(accent.copy(alpha = 0.18f))
                                    .border(1.dp, accent.copy(alpha = 0.28f), shape)
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = toolVisual(tool),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                AppIconImage(
                    packageName = entry.packageName.orEmpty(),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp)),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = entry.label,
                style = TextStyle(
                    color = labelColor,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun toolAccent(tool: AppDrawerTool): Color = when (tool) {
    AppDrawerTool.Flashlight -> IslandColors.Amber
    AppDrawerTool.Recorder -> IslandColors.Coral
    AppDrawerTool.Stopwatch -> IslandColors.Blue
}

private fun toolVisual(tool: AppDrawerTool): ImageVector = when (tool) {
    AppDrawerTool.Flashlight -> Icons.Rounded.FlashlightOn
    AppDrawerTool.Recorder -> Icons.Rounded.Mic
    AppDrawerTool.Stopwatch -> Icons.Rounded.Timer
}

@Composable
private fun EmptyDrawerState(
    glass: Boolean,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val tint = if (glass) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.62f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Sin accesos",
            style = TextStyle(
                color = labelColor.copy(alpha = 0.86f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}
