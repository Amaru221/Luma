package com.floatingisland.app.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import com.floatingisland.app.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.data.hasWeatherFor
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.motion.IslandDimens
import java.util.Locale
import kotlin.math.roundToInt

private data class StackSummary(val icon: ImageVector, val accent: Color, val title: String, val subtitle: String)

@Composable
private fun stackSummary(item: IslandItem): StackSummary = when (item) {
    is NoticeItem -> StackSummary(
        Icons.Rounded.Info,
        Color(item.alert.accent),
        item.alert.title.ifBlank { "Estado" },
        "Aviso",
    )
    is TailscaleItem -> {
        val pending = item.pending
        StackSummary(
            if (item.effectiveConnected) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            when {
                pending != null -> tailscaleTransitionColor(pending)
                item.connected -> Color(0xFF5BE38F)
                else -> Color(0xFF9AA0A6)
            },
            "Tailscale",
            pending?.let { tailscalePendingLabel(it) }
                ?: if (item.connected) "Connected · VPN active" else "Disconnected · tap to connect",
        )
    }
    is CallItem -> {
        val voip = item.origin != CallOrigin.Phone
        val label = item.origin.label
        StackSummary(
            if (item.isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
            Color(item.origin.accent),
            when {
                voip && item.state == CallState.Ringing ->
                    if (item.isVideo) "Videollamada entrante de $label" else "Llamada entrante de $label"
                voip -> if (item.isVideo) "Videollamada de $label" else "Llamada de $label"
                item.state == CallState.Ringing -> "Llamada entrante"
                else -> "En llamada"
            },
            item.displayName +
                if (item.state == CallState.Ringing) "" else " \u00b7 ${formatTimer(item.durationMs)}" +
                    if (item.muted) " \u00b7 silenciado" else "",
        )
    }
    is MusicItem -> StackSummary(
        Icons.Rounded.MusicNote, Color(item.accent), item.title, "${item.artist} · ${if (item.isPlaying) "Playing" else "Paused"}",
    )
    is ChargingItem -> StackSummary(
        Icons.Rounded.Bolt, IslandColors.Mint, "Charging · ${item.percent}%",
        "${String.format(Locale.US, "%.1f W", item.watts)} · ${item.minutesToFull} min left",
    )
    is FlashlightItem -> StackSummary(
        Icons.Rounded.FlashlightOn, IslandColors.Amber, "Flashlight · ${if (item.isOn) "On" else "Off"}",
        "${(item.brightness.coerceIn(0f, 1f) * 100).roundToInt()}% brightness",
    )
    is NotificationItem -> StackSummary(Icons.Rounded.ChatBubble, Color(item.accent), item.sender, item.message)
    is RecordingItem -> StackSummary(
        Icons.Rounded.FiberManualRecord, IslandColors.Red, "Recording",
        formatTimer(item.elapsedMs) + if (item.isPaused) " · paused" else "",
    )
    is TimerItem -> StackSummary(
        Icons.Rounded.Timer, IslandColors.Blue, "Focus session",
        formatTimer(item.remainingMs) + if (item.isRunning) "" else " · paused",
    )
    is StopwatchItem -> StackSummary(
        Icons.Rounded.Timer, IslandColors.Blue, "Cronómetro",
        formatTimer(item.elapsedMs) + if (item.isRunning) "" else " · paused",
    )
    is VolumeItem -> StackSummary(
        if (item.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, IslandColors.Sky, "Volume",
        if (item.muted) "Muted · ${item.outputLabel}" else "${(item.level.coerceIn(0f, 1f) * 100).roundToInt()}% · ${item.outputLabel}",
    )
    is QuickControlsItem -> StackSummary(Icons.Rounded.Tune, IslandColors.Violet, "Quick controls", "${item.activeToggles.size} active")
    is BarcodeItem -> StackSummary(Icons.Rounded.QrCode2, IslandColors.MintBright, item.title, "${item.subtitle} · ${item.badge}")
    is TransferItem -> StackSummary(
        Icons.Rounded.Download, IslandColors.Mint,
        when {
            item.isComplete -> "Download complete"
            item.paused -> "Download paused"
            else -> "Downloading"
        },
        "${(item.safeProgress * 100).roundToInt()}% · ${item.fileName}",
    )
    is NavigationItem -> StackSummary(Icons.Rounded.TurnRight, IslandColors.Sky, "${item.distance} · ${item.maneuver}", item.road)
    is NotesItem -> StackSummary(Icons.Rounded.Checklist, IslandColors.Mint, item.title, "${item.doneCount}/${item.entries.size} done")
    is AppSearchItem -> StackSummary(Icons.Rounded.Search, IslandColors.Violet, "App search", "\u201C${item.query}\u201D")
    is AppDrawerItem -> StackSummary(Icons.Rounded.Apps, IslandColors.Violet, "Accesos rápidos", "${item.visibleEntries.size}/8")
    is IdleItem -> {
        val settings = LocalIslandSettings.current
        val hasWeather = item.hasWeatherFor(settings)
        val style = item.widgetStyle ?: settings.idleWidget
        // N16: simultaneous Idle widgets (extra Clock/Weather) get a distinct title so the stack makes
        // clear which one is active; the main Idle widget keeps the original resting summary.
        val title = when {
            style == IdleWidgetStyle.Clock -> "Reloj · ${item.time}"
            style == IdleWidgetStyle.Weather && hasWeather -> "Tiempo · ${item.temperatureC}°"
            style == IdleWidgetStyle.Weather -> "Reloj · ${item.time}"
            else -> "En reposo · ${item.time}"
        }
        StackSummary(
            Icons.Rounded.WbSunny,
            IslandColors.Amber,
            title,
            if (hasWeather && style != IdleWidgetStyle.Clock) {
                "${item.temperatureC}° ${item.condition} · ${item.weatherLocation}"
            } else {
                item.greeting
            },
        )
    }
}

/**
 * One independent stacked pill widget shown below the active card (space between widgets, each with its
 * own dark capsule). Tapping the widget promotes the item to the front; the trailing X removes it from
 * the stage — every stacked pill is fully manageable.
 */
@Composable
internal fun IslandStackCard(item: IslandItem, onClick: () -> Unit, onDismiss: (() -> Unit)? = null) {
    val summary = stackSummary(item)
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(23.dp)
    val glass = LocalIslandSettings.current.pillStyle == PillStyle.LiquidGlass
    val palette = LocalIslandPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IslandDimens.STACK_MINI_HEIGHT.dp)
            .pressScale(interaction, pressedScale = 0.97f)
            .clip(shape)
            .then(
                if (glass) {
                    Modifier.drawBehind {
                        val rect = Rect(0f, 0f, size.width, size.height)
                        drawLiquidGlassBase(rect, 23.dp.toPx(), palette)
                        drawLiquidGlassOverlay(rect, 23.dp.toPx(), travel = 1f, palette = palette)
                    }
                } else {
                    Modifier.background(Brush.verticalGradient(listOf(Color(0xFF1B1C24), Color(0xFF101116))))
                }
            )
            .then(if (glass) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), shape))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(summary.accent.lighten(0.16f), summary.accent))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = summary.icon,
                contentDescription = null,
                tint = Color(0xFF0B0D12),
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = summary.title,
                style = TextStyle(color = IslandColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary.subtitle,
                style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ExpandLess,
            contentDescription = "Bring ${summary.title} to front",
            tint = Color.White.copy(alpha = 0.42f),
            modifier = Modifier.size(17.dp),
        )
        if (onDismiss != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove ${summary.title}",
                    tint = Color.White.copy(alpha = 0.62f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
