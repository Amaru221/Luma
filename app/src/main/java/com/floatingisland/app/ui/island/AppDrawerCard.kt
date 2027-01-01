package com.floatingisland.app.ui.island

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.model.AppDrawerEntry
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppDrawerTool
import com.floatingisland.core.motion.IslandDimens

/**
 * Material 3 card of the long-press app drawer: a compact header (title, count and close button) over a
 * responsive grid of user-selected shortcuts. The column count comes from [IslandDimens.appDrawerColumns]
 * so 1-4 entries stay on one balanced row, 5-6 use 3x2 and 7-8 use 4x2 with the last row centred.
 * Tool entries use tonal Material 3 icon containers; installed apps show their real icon.
 */
@Composable
internal fun AppDrawerCard(
    item: AppDrawerItem,
    callbacks: IslandCallbacks,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val glassBgAlpha = LocalCardGlassAlpha.current
    val entries = item.visibleEntries
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(scheme.surfaceContainerHigh, scheme.surfaceContainerLow)
                            .map { it.copy(alpha = it.alpha * glassBgAlpha) },
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = 0.16f * glassBgAlpha), Color.Transparent),
                        center = Offset(size.width * 0.12f, 0f),
                        radius = size.width * 0.68f,
                    ),
                )
            }
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = IslandDimens.APP_DRAWER_TOP.dp + LocalCardTopInset.current,
                bottom = IslandDimens.APP_DRAWER_BOTTOM.dp,
            ),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IslandDimens.APP_DRAWER_HEADER.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(30.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Accesos rápidos",
                        style = TextStyle(
                            color = scheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Toca para abrir",
                        style = TextStyle(
                            color = scheme.onSurfaceVariant,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${entries.size}/${AppDrawer.MAX_ENTRIES}",
                    style = TextStyle(
                        color = scheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(
                    onClick = callbacks.onDismissCard,
                    modifier = Modifier.size(30.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(26.dp),
                        shape = RoundedCornerShape(50),
                        color = scheme.surfaceContainerHighest.copy(alpha = 0.9f),
                        contentColor = scheme.onSurfaceVariant,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar",
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(IslandDimens.APP_DRAWER_HEADER_GAP.dp))
            if (entries.isEmpty()) {
                EmptyDrawerState(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IslandDimens.APP_DRAWER_EMPTY.dp),
                )
            } else {
                AppDrawerGrid(
                    entries = entries,
                    onEntry = callbacks.onDrawerEntry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AppDrawerGrid(
    entries: List<AppDrawerEntry>,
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = scheme.surfaceContainerHighest.copy(alpha = 0.74f),
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val tool = entry.tool
            if (tool != null) {
                val visual = toolVisual(tool, scheme)
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = visual.container,
                    contentColor = visual.content,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = null,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.09f),
                    contentColor = scheme.onSurfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AppIconImage(
                            packageName = entry.packageName.orEmpty(),
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp)),
                        )
                    }
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = entry.label,
                style = TextStyle(
                    color = scheme.onSurface,
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class ToolVisual(
    val icon: ImageVector,
    val container: Color,
    val content: Color,
)

@Composable
private fun toolVisual(tool: AppDrawerTool, scheme: androidx.compose.material3.ColorScheme): ToolVisual =
    when (tool) {
        AppDrawerTool.Flashlight -> ToolVisual(
            icon = Icons.Rounded.FlashlightOn,
            container = scheme.tertiaryContainer,
            content = scheme.onTertiaryContainer,
        )
        AppDrawerTool.Recorder -> ToolVisual(
            icon = Icons.Rounded.Mic,
            container = scheme.primaryContainer,
            content = scheme.onPrimaryContainer,
        )
        AppDrawerTool.Stopwatch -> ToolVisual(
            icon = Icons.Rounded.Timer,
            container = scheme.secondaryContainer,
            content = scheme.onSecondaryContainer,
        )
    }

@Composable
private fun EmptyDrawerState(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = null,
            tint = scheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Sin accesos",
            style = TextStyle(color = scheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
        Text(
            text = "Añade apps o herramientas en Inicio",
            style = TextStyle(color = scheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
