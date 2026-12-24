package com.floatingisland.app.ui.island

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.UsbOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeMute
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WifiTetheringOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.motion.IslandDimens
import kotlin.math.roundToInt

/** Content of the compact capsule (34 dp tall). Every variant is designed for its compact width token. */
@Composable
fun IslandPillContent(item: IslandItem, modifier: Modifier = Modifier) {
    when (item) {
        is CallItem -> CallPill(item, modifier)
        is TailscaleItem -> TailscalePill(item, modifier)
        is MusicItem -> MusicPill(item, modifier)
        is ChargingItem -> ChargingPill(item, modifier)
        is FlashlightItem -> FlashlightPill(item, modifier)
        is NotificationItem -> NotificationPill(item, modifier)
        is RecordingItem -> RecordingPill(item, modifier)
        is TimerItem -> TimerPill(item, modifier)
        is VolumeItem -> VolumePill(item, modifier)
        is QuickControlsItem -> QuickControlsPill(item, modifier)
        is BarcodeItem -> BarcodePill(item, modifier)
        is TransferItem -> TransferPill(item, modifier)
        is NotesItem -> NotesPill(item, modifier)
        is NavigationItem -> NavigationPill(item, modifier)
        is AppSearchItem -> AppSearchPill(item, modifier)
        is IdleItem -> IdlePill(item, modifier)
    }
}

/**
 * Alert pulse (no camera hole): icon bubble on the left, optional title, and the animated tick on the
 * right. Status pulses ([IslandAlert.status]) carry no text: icon on one side, tick on the other.
 */
@Composable
fun IslandAlertPillContent(alert: IslandAlert, modifier: Modifier = Modifier) {
    val hasText = !alert.status && alert.title.isNotEmpty()
    PillRow(modifier, horizontalPadding = 10.dp) {
        AlertGlyph(alert = alert, size = if (alert.status) 24.dp else 22.dp)
        if (hasText) {
            Spacer(Modifier.width(7.dp))
            Text(
                text = alert.title,
                style = TextStyle(color = IslandColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(6.dp))
        } else {
            Spacer(Modifier.weight(1f))
        }
        // New alert content → fresh tick animation (pop + trim) even when replacing another pulse.
        key(alert.contentKey) {
            AnimatedTick(
                tint = alertTickTint(alert),
                modifier = Modifier.size(IslandDimens.ALERT_TICK_SIZE.dp),
            )
        }
    }
}

/**
 * Icon of an alert pulse: green bolt for charging, the animated padlock for lock/unlock, and a tinted
 * bubble with the status glyph for everything else. Themed through the alert accent.
 */
@Composable
internal fun AlertGlyph(alert: IslandAlert, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    when (alert.icon) {
        AlertIcon.Bolt -> Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = Color(0xFF5BE38F),
            modifier = modifier.size(size - 3.dp),
        )
        AlertIcon.Lock, AlertIcon.Unlock -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(alert.color().copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedPadlock(
                locked = alert.icon == AlertIcon.Lock,
                modifier = Modifier.size(size - 6.dp),
                lockedTint = Color(0xFF9AD7FF),
                unlockedTint = Color(0xFFA9E8C6),
            )
        }
        else -> IconBubble(
            icon = alert.icon.vector(),
            tint = alert.color().lighten(if (alert.status && !alert.active) 0.05f else 0.14f),
            container = alert.color().copy(alpha = if (alert.status && !alert.active) 0.16f else 0.26f),
            size = size,
            iconSize = size * 0.60f,
        )
    }
}

/**
 * Colour of the animated tick: the island theme primary ([com.floatingisland.app.ui.theme.LocalIslandPalette])
 * so it always matches the active palette (Material You or the chosen accent), dimmed for "off" status pulses.
 */
@Composable
internal fun alertTickTint(alert: IslandAlert): Color {
    val palette = LocalIslandPalette.current
    return if (alert.status && !alert.active) palette.primary.copy(alpha = 0.50f) else palette.primary
}

@Composable
private fun PillRow(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 10.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        content = content,
    )
}

@Composable
private fun CallPill(item: CallItem, modifier: Modifier) {
    val voip = item.origin != CallOrigin.Phone
    val gradient = when (item.origin) {
        CallOrigin.WhatsApp -> Brush.linearGradient(listOf(Color(0xFF8CF0B0), Color(0xFF25D366)))
        CallOrigin.Telegram -> Brush.linearGradient(listOf(Color(0xFF7FD4FF), Color(0xFF2AABEE)))
        CallOrigin.Phone -> Brush.linearGradient(listOf(Color(0xFFA9F5C0), Color(0xFF3BB273)))
    }
    val ink = if (item.origin == CallOrigin.Telegram) Color(0xFF06131F) else Color(0xFF06170D)
    val labelColor = when (item.origin) {
        CallOrigin.WhatsApp -> Color(0xFF7BE89F)
        CallOrigin.Telegram -> Color(0xFF7FD0FF)
        CallOrigin.Phone -> Color(0xFF8BE9A8)
    }
    PillRow(modifier, horizontalPadding = if (voip) 7.dp else 9.dp) {
        IconBubble(
            icon = if (item.isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
            tint = ink,
            container = Color(0xFF66E09A),
            size = 22.dp,
            iconSize = 13.dp,
            gradient = gradient,
        )
        Spacer(Modifier.width(if (voip) 4.dp else 6.dp))
        Text(
            text = when {
                item.state != CallState.Ringing -> formatTimer(item.durationMs)
                voip -> item.origin.label
                else -> "Llamada"
            },
            style = TextStyle(
                color = labelColor,
                fontSize = if (voip && item.state == CallState.Ringing) 10.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun TailscalePill(item: TailscaleItem, modifier: Modifier) {
    val tint = if (item.connected) Color(0xFF5BE38F) else Color.White.copy(alpha = 0.62f)
    PillRow(modifier, horizontalPadding = 9.dp) {
        AnimatedPadlock(
            locked = item.connected,
            modifier = Modifier.size(17.dp),
            lockedTint = Color(0xFF5BE38F),
            unlockedTint = Color.White.copy(alpha = 0.62f),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = if (item.connected) "Tailscale On" else "Tailscale Off",
            style = TextStyle(color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

@Composable
private fun MusicPill(item: MusicItem, modifier: Modifier) {
    PillRow(modifier) {
        ArtworkThumb(
            accent = item.accent,
            accentSecondary = item.accentSecondary,
            size = 24.dp,
            artworkId = item.artworkId,
        )
        Spacer(Modifier.weight(1f))
        EqualizerBars(
            active = item.isPlaying,
            colors = listOf(Color.White, IslandColors.MintBright, Color.White, IslandColors.Amber),
            barWidth = 2.4.dp,
            gap = 2.4.dp,
            maxHeight = 13.dp,
            barCount = 4,
        )
    }
}

@Composable
private fun ChargingPill(item: ChargingItem, modifier: Modifier) {
    PillRow(modifier) {
        // Clean green bolt glyph (no circular amber badge) matching the camera-hole pill.
        Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = "Charging",
            tint = Color(0xFF5BE38F),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "${item.percent}%",
            style = TextStyle(
                color = IslandColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                letterSpacing = (-0.2).sp,
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (item.isCharging) IslandColors.Mint else Color.White.copy(alpha = 0.25f)),
        )
    }
}

@Composable
private fun FlashlightPill(item: FlashlightItem, modifier: Modifier) {
    val on = item.isOn
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = Icons.Rounded.FlashlightOn,
            tint = if (on) IslandColors.AmberInk else Color.White.copy(alpha = 0.72f),
            container = if (on) IslandColors.Amber else Color.White.copy(alpha = 0.14f),
            size = 22.dp,
            iconSize = 13.dp,
            gradient = if (on) Brush.linearGradient(listOf(Color(0xFFFFD98A), IslandColors.AmberDeep)) else null,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (on) "On" else "Off",
            style = TextStyle(color = IslandColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        if (on) {
            Text(
                text = "${(item.brightness * 100).toInt()}%",
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NotificationPill(item: NotificationItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 8.dp) {
        AvatarBubble(text = item.avatarText, accent = Color(item.accent), size = 22.dp, fontSize = 11.sp)
        Spacer(Modifier.width(6.dp))
        Text(
            text = item.sender,
            style = TextStyle(color = IslandColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "· ${item.message}",
            style = TextStyle(color = Color.White.copy(alpha = 0.52f), fontSize = 11.5.sp, fontWeight = FontWeight.Normal),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RecordingPill(item: RecordingItem, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "recDot")
    val pulse by transition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(620), RepeatMode.Reverse),
        label = "pulse",
    )
    PillRow(modifier, horizontalPadding = 8.dp) {
        Box(
            modifier = Modifier.size(22.dp).clip(CircleShape).background(IslandColors.Red.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        alpha = if (item.isPaused) 0.35f else pulse
                        val s = if (item.isPaused) 0.8f else 0.88f + pulse * 0.12f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(IslandColors.Red),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = formatTimer(item.elapsedMs),
            style = TextStyle(
                color = IslandColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        if (item.isPaused) {
            Text(
                text = "II",
                style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun TimerPill(item: TimerItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = Icons.Rounded.Timer,
            tint = IslandColors.Blue,
            container = IslandColors.Blue.copy(alpha = 0.18f),
            size = 22.dp,
            iconSize = 13.dp,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = formatTimer(item.remainingMs),
            style = TextStyle(
                color = IslandColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        if (!item.isRunning) {
            Text(
                text = "II",
                style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun QuickControlsPill(item: QuickControlsItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        MiniToggleBubble(icon = Icons.Rounded.Wifi, active = "wifi" in item.activeToggles, accent = IslandColors.Mint)
        Spacer(Modifier.width(4.dp))
        MiniToggleBubble(icon = Icons.Rounded.Bluetooth, active = "bluetooth" in item.activeToggles, accent = IslandColors.Blue)
        Spacer(Modifier.width(4.dp))
        MiniToggleBubble(icon = Icons.Rounded.DoNotDisturbOn, active = "dnd" in item.activeToggles, accent = IslandColors.Coral)
    }
}

@Composable
private fun MiniToggleBubble(icon: ImageVector, active: Boolean, accent: Color) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (active) accent else Color.White.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color(0xFF0B0D12) else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(12.5.dp),
        )
    }
}

@Composable
private fun VolumePill(item: VolumeItem, modifier: Modifier) {
    val muted = item.muted || item.level <= 0.001f
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            tint = if (muted) Color.White.copy(alpha = 0.72f) else Color(0xFF0B0D12),
            container = Color.White.copy(alpha = 0.13f),
            size = 22.dp,
            iconSize = 13.dp,
            gradient = if (muted) null else Brush.linearGradient(listOf(IslandColors.Sky, IslandColors.Violet)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (muted) "Muted" else "${(item.level.coerceIn(0f, 1f) * 100).roundToInt()}%",
            style = TextStyle(
                color = if (muted) IslandColors.Amber else IslandColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun TransferPill(item: TransferItem, modifier: Modifier) {
    val pct = (item.safeProgress * 100).roundToInt()
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = if (item.isComplete) Icons.Rounded.Check else Icons.Rounded.Download,
            tint = IslandColors.MintInk,
            container = IslandColors.Mint,
            size = 22.dp,
            iconSize = 13.dp,
            gradient = Brush.linearGradient(listOf(IslandColors.MintBright, IslandColors.MintDeep)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = when {
                item.isComplete -> "Done"
                item.paused -> "Paused"
                else -> "$pct%"
            },
            style = TextStyle(
                color = if (item.paused && !item.isComplete) IslandColors.Amber else IslandColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.15f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(item.safeProgress.coerceIn(0.1f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (item.paused) IslandColors.Amber else IslandColors.Mint),
            )
        }
    }
}

@Composable
private fun BarcodePill(item: BarcodeItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = Icons.Rounded.QrCode2,
            tint = Color(0xFF0B0D12),
            container = IslandColors.MintBright,
            size = 22.dp,
            iconSize = 13.dp,
            gradient = Brush.linearGradient(listOf(Color.White, IslandColors.MintBright)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = item.shortCode,
            style = TextStyle(
                color = IslandColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                letterSpacing = 0.6.sp,
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun NotesPill(item: NotesItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = Icons.Rounded.Checklist,
            tint = IslandColors.MintInk,
            container = IslandColors.Mint,
            size = 22.dp,
            iconSize = 13.dp,
            gradient = Brush.linearGradient(listOf(IslandColors.MintBright, IslandColors.MintDeep)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "${item.doneCount}/${item.entries.size}",
            style = TextStyle(
                color = IslandColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun NavigationPill(item: NavigationItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = Icons.Rounded.TurnRight,
            tint = Color(0xFF06131F),
            container = IslandColors.Sky,
            size = 22.dp,
            iconSize = 14.dp,
            gradient = Brush.linearGradient(listOf(IslandColors.Sky, Color(0xFF5FA8FF))),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = item.distance,
            style = TextStyle(
                color = IslandColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun AppSearchPill(item: AppSearchItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = Icons.Rounded.Search,
            tint = Color(0xFF0B0D12),
            container = IslandColors.Violet,
            size = 22.dp,
            iconSize = 13.dp,
            gradient = Brush.linearGradient(listOf(IslandColors.Sky, IslandColors.Violet)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Search",
            style = TextStyle(color = IslandColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun IdlePill(item: IdleItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 8.dp) {
        Icon(
            imageVector = Icons.Rounded.WbSunny,
            contentDescription = null,
            tint = IslandColors.Amber,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = item.time,
            style = TextStyle(
                color = IslandColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "${item.temperatureC}°",
            style = TextStyle(
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------------------------------ pieces

@Composable
internal fun IconBubble(
    icon: ImageVector,
    tint: Color,
    container: Color,
    size: Dp = 22.dp,
    iconSize: Dp = 13.dp,
    gradient: Brush? = null,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(if (gradient != null) Modifier.background(gradient) else Modifier.background(container)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
internal fun AvatarBubble(text: String, accent: Color, size: Dp, fontSize: androidx.compose.ui.unit.TextUnit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.95f).lighten(0.18f),
                        accent.copy(alpha = 0.95f).darken(0.18f),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(color = Color(0xFF0B1F16), fontSize = fontSize, fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
        )
    }
}

/** Album art: real bitmap when the music session provides one, otherwise a generated vinyl gradient. */
@Composable
internal fun ArtworkThumb(
    accent: Long,
    accentSecondary: Long,
    size: Dp,
    radius: Dp = 8.dp,
    artworkId: String? = null,
) {
    val primary = Color(accent)
    val secondary = Color(accentSecondary)
    val bitmap = remember(artworkId) { com.floatingisland.app.events.IslandArtworkStore.get(artworkId) }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(Brush.linearGradient(listOf(primary, secondary))),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val r = this.size.minDimension
                drawCircle(color = Color.White.copy(alpha = 0.22f), radius = r * 0.34f, center = center)
                drawCircle(color = Color(0xFF0A0A0D).copy(alpha = 0.55f), radius = r * 0.20f, center = center)
                drawCircle(color = Color.White.copy(alpha = 0.92f), radius = r * 0.055f, center = center)
                drawCircle(
                    color = primary.copy(alpha = 0.75f),
                    radius = r * 0.72f,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.045f),
                )
            }
        }
    }
}

internal fun AlertIcon.vector(): ImageVector = when (this) {
    AlertIcon.Bolt -> Icons.Rounded.Bolt
    AlertIcon.BatteryLow -> Icons.Rounded.BatteryAlert
    AlertIcon.Volume -> Icons.Rounded.VolumeUp
    AlertIcon.Check -> Icons.Rounded.CheckCircle
    AlertIcon.Timer -> Icons.Rounded.Timer
    AlertIcon.Info -> Icons.Rounded.Info
    AlertIcon.Message -> Icons.Rounded.ChatBubble
    AlertIcon.Phone -> Icons.Rounded.Call
    AlertIcon.Lock -> Icons.Rounded.Lock
    AlertIcon.Unlock -> Icons.Rounded.LockOpen
    AlertIcon.Wifi -> Icons.Rounded.Wifi
    AlertIcon.WifiOff -> Icons.Rounded.WifiOff
    AlertIcon.Headphones -> Icons.Rounded.Headphones
    AlertIcon.HeadphonesOff -> Icons.Rounded.HeadsetOff
    AlertIcon.Bluetooth -> Icons.Rounded.Bluetooth
    AlertIcon.BluetoothOff -> Icons.Rounded.BluetoothDisabled
    AlertIcon.Airplane -> Icons.Rounded.AirplanemodeActive
    AlertIcon.AirplaneOff -> Icons.Rounded.AirplanemodeInactive
    AlertIcon.Dnd -> Icons.Rounded.DoNotDisturbOn
    AlertIcon.DndOff -> Icons.Rounded.DoNotDisturbOff
    AlertIcon.Location -> Icons.Rounded.MyLocation
    AlertIcon.LocationOff -> Icons.Rounded.LocationOff
    AlertIcon.Usb -> Icons.Rounded.Usb
    AlertIcon.UsbOff -> Icons.Rounded.UsbOff
    AlertIcon.Hotspot -> Icons.Rounded.WifiTethering
    AlertIcon.HotspotOff -> Icons.Rounded.WifiTetheringOff
    AlertIcon.Nfc -> Icons.Rounded.Nfc
    AlertIcon.NfcOff -> Icons.Rounded.Nfc
    AlertIcon.PowerSave -> Icons.Rounded.BatterySaver
    AlertIcon.PowerSaveOff -> Icons.Rounded.BatterySaver
    AlertIcon.Silent -> Icons.Rounded.VolumeMute
    AlertIcon.Vibrate -> Icons.Rounded.Vibration
    AlertIcon.MobileData -> Icons.Rounded.SignalCellularAlt
    AlertIcon.MobileDataOff -> Icons.Rounded.SignalCellularOff
}

internal fun IslandAlert.color(): Color = Color(accent)

internal fun Color.lighten(fraction: Float): Color = Color(
    red = red + (1f - red) * fraction,
    green = green + (1f - green) * fraction,
    blue = blue + (1f - blue) * fraction,
    alpha = alpha,
)

internal fun Color.darken(fraction: Float): Color = Color(
    red = red * (1f - fraction),
    green = green * (1f - fraction),
    blue = blue * (1f - fraction),
    alpha = alpha,
)
