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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryFull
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
import com.floatingisland.app.i18n.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.MessageContactDisplay
import com.floatingisland.app.data.PillContentAnimation
import com.floatingisland.app.data.messageContactDisplayFor
import com.floatingisland.app.data.messageContactKeyForBrand
import com.floatingisland.app.data.hasWeatherFor
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.tickSlotFor
import com.floatingisland.app.data.tickStyleFor
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppDrawerItem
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
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TailscaleTransition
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
        is StopwatchItem -> StopwatchPill(item, modifier)
        is VolumeItem -> VolumePill(item, modifier)
        is QuickControlsItem -> QuickControlsPill(item, modifier)
        is BarcodeItem -> BarcodePill(item, modifier)
        is TransferItem -> TransferPill(item, modifier)
        is NotesItem -> NotesPill(item, modifier)
        is NavigationItem -> NavigationPill(item, modifier)
        is NoticeItem -> IslandAlertPillContent(alert = item.alert, modifier = modifier)
        is AppSearchItem -> AppSearchPill(item, modifier)
        is AppDrawerItem -> AppDrawerPill(item, modifier)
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
    val percentTitle = alert.title.endsWith("%")
    PillRow(modifier, horizontalPadding = 10.dp) {
        AlertGlyph(alert = alert, size = if (alert.status) 24.dp else 22.dp)
        if (hasText) {
            Spacer(Modifier.width(if (percentTitle) 6.dp else 7.dp))
            Text(
                text = alert.title,
                style = TextStyle(
                    color = IslandColors.TextPrimary,
                    fontSize = if (percentTitle) 15.sp else 13.5.sp,
                    fontWeight = if (percentTitle) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = if (percentTitle) "tnum" else null,
                ),
                textAlign = if (percentTitle) TextAlign.Center else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = percentTitle),
            )
            Spacer(Modifier.width(6.dp))
        } else {
            Spacer(Modifier.weight(1f))
        }
        // New alert content → fresh tick animation (pop + trim) even when replacing another pulse. The
        // glyph, chip shape, colour, fill, effect and motion follow the pill's right-side customization.
        val tickLook = effectiveTickLook(tickSlotFor(alert))
        val tickGlyph = alertTickGlyph(alert, tickLook)
        key(alert.contentKey) {
            AnimatedTick(
                tint = alertTickTint(alert),
                modifier = Modifier.size(IslandDimens.ALERT_TICK_SIZE.dp),
                glyph = tickGlyph,
                shape = tickLook.shape,
                fillStyle = tickLook.fill,
                effect = tickLook.effect,
                animation = tickLook.animation,
                animationSpeed = tickLook.animationSpeed,
                variant = tickLook.variant,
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
    val settings = LocalIslandSettings.current
    val left = LocalPillLeftStyle.current
    val slot = alertSlot(alert.icon)
    val off = alertIconOff(alert.icon)
    val dim = alert.status && !alert.active
    val brand = alert.brand
    fun sideOption(slot: IconSlot): String =
        left?.glyph?.takeIf { id -> slot.options.any { it.id == id } } ?: settings.iconOptionId(slot)
    fun sideCustom(slot: IconSlot): Color? =
        left?.color?.takeIf { it != IconColorOption.Auto }?.argb?.let { Color(it) }
            ?: settings.iconColorOption(slot).argb?.let { Color(it) }
    val sideUsesIcon = left != null && (
        left.glyph != null || left.color != IconColorOption.Auto ||
            left.fill != com.floatingisland.app.data.PillIconFill.Toned || left.shape != com.floatingisland.app.data.PillIconShape.Circle ||
            left.effect != com.floatingisland.app.data.PillIconEffect.None
        )
    when {
        // WhatsApp / Telegram message pulses: the app's own icon is the default choice and stays the
        // brand icon under colour/fill/shape/effect customization; a generic Message glyph swaps it.
        alert.icon == AlertIcon.Message && brand != null && slot != null &&
            effectiveMessageOption(brand) == messageBrandOptionId(brand) -> {
            SlotBrandIcon(brand = brand, size = size, alert = true, dimmed = dim)
        }
        // Charging bolt: bare glyph, green by default; a custom colour tints the bolt itself.
        alert.icon == AlertIcon.Bolt && !sideUsesIcon -> {
            val custom = if (left == null) settings.iconColorOption(IconSlot.Charging).argb?.let { Color(it) } else sideCustom(IconSlot.Charging)
            Icon(
                imageVector = slotVectorFor(IconSlot.Charging, settings.iconOptionId(IconSlot.Charging)),
                contentDescription = null,
                tint = custom ?: Color(0xFF5BE38F),
                modifier = modifier
                    .size(size - 3.dp)
                    .then(if (left != null) Modifier.pillVariant(left.variant) else Modifier),
            )
        }
        // Lock / unlock: animated padlock by default; other glyph options (classic lock, shield, keys) are static.
        (alert.icon == AlertIcon.Lock || alert.icon == AlertIcon.Unlock) && !sideUsesIcon -> {
            val option = settings.iconOptionId(IconSlot.LockPulse)
            val custom = if (left == null) settings.iconColorOption(IconSlot.LockPulse).argb?.let { Color(it) } else sideCustom(IconSlot.LockPulse)
            if (option == "padlock_anim") {
                Box(
                    modifier = modifier
                        .size(size)
                        .clip(CircleShape)
                        .background((custom ?: alert.color()).copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedPadlock(
                        locked = alert.icon == AlertIcon.Lock,
                        modifier = Modifier.size(size - 6.dp),
                        lockedTint = custom ?: Color(0xFF9AD7FF),
                        unlockedTint = custom?.copy(alpha = 0.82f) ?: Color(0xFFA9E8C6),
                    )
                }
            } else {
                val locked = alert.icon == AlertIcon.Lock
                val base = custom ?: if (locked) Color(0xFF9AD7FF) else Color(0xFFA9E8C6)
                IconBubble(
                    icon = slotVectorFor(IconSlot.LockPulse, option, off = !locked),
                    tint = base.lighten(0.10f),
                    container = base.copy(alpha = 0.24f),
                    size = size,
                    iconSize = size * 0.58f,
                )
            }
        }
        // Every semantic slot (battery, volume, timer, message, call, Wi‑Fi, Bluetooth, DND, location…).
        slot != null -> {
            val look = effectiveSlotLook(
                slot = slot,
                defaultTint = alert.color().lighten(if (dim) 0.05f else 0.14f),
                defaultContainer = alert.color().copy(alpha = if (dim) 0.16f else 0.26f),
                defaultGradient = null,
                off = off,
                dimmed = dim,
            )
            IconBubble(
                icon = slotVectorFor(slot, look.optionId, off),
                tint = look.tint,
                container = look.container,
                size = size,
                iconSize = size * 0.60f,
                fillOverride = look.fill,
                shapeOverride = look.shape,
                effectOverride = look.effect,
                animationOverride = look.animation,
                animationSpeedOverride = look.animationSpeed,
                variantOverride = look.variant,
            )
        }
        else -> {
            // Generic glyphs without an IconSlot (navigation/browser Info, plain Check): still honour the
            // panel's colour, fill, shape, effect and motion through the shared bubble.
            val leftFill = left?.fill ?: com.floatingisland.app.data.PillIconFill.Toned
            val custom = left?.color?.takeIf { it != IconColorOption.Auto }?.argb?.let { Color(it) }
            val base = custom ?: alert.color().lighten(if (dim) 0.05f else 0.14f)
            val tint = when (leftFill) {
                com.floatingisland.app.data.PillIconFill.Filled -> Color(0xFF0B0D12)
                com.floatingisland.app.data.PillIconFill.Simple -> base
                com.floatingisland.app.data.PillIconFill.Toned -> base
            }
            val container = when (leftFill) {
                com.floatingisland.app.data.PillIconFill.Filled -> custom ?: alert.color()
                com.floatingisland.app.data.PillIconFill.Simple -> Color.Transparent
                com.floatingisland.app.data.PillIconFill.Toned -> custom?.copy(alpha = if (dim) 0.14f else 0.24f)
                    ?: alert.color().copy(alpha = if (dim) 0.16f else 0.26f)
            }
            IconBubble(
                icon = alert.icon.vector(),
                tint = tint,
                container = container,
                size = size,
                iconSize = size * 0.60f,
                fillOverride = leftFill,
            )
        }
    }
}

/**
 * Colour of the animated tick: the user's tick colour override when set, otherwise the island theme
 * primary ([com.floatingisland.app.ui.theme.LocalIslandPalette]) so it matches the active palette
 * (Material You or the chosen accent); dimmed for "off" status pulses.
 */
@Composable
internal fun alertTickTint(alert: IslandAlert): Color {
    val palette = LocalIslandPalette.current
    val custom = effectiveTickLook(tickSlotFor(alert)).color.argb?.let { Color(it) }
    val offStatus = alert.status && !alert.active
    // Off/disconnected status pulses use the same muted slate accent as their crossed-out icon.
    val base = custom ?: if (alert.icon == AlertIcon.BatteryLow || offStatus) alert.color() else palette.primary
    return if (offStatus && custom == null) base.copy(alpha = 0.85f) else base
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
        CallOrigin.Signal -> Brush.linearGradient(listOf(Color(0xFFA6C8FF), Color(0xFF3A76F0)))
        CallOrigin.Discord -> Brush.linearGradient(listOf(Color(0xFFB4BCFF), Color(0xFF5865F2)))
        CallOrigin.Phone -> Brush.linearGradient(listOf(Color(0xFFA9F5C0), Color(0xFF3BB273)))
    }
    val ink = if (item.origin == CallOrigin.Telegram) Color(0xFF06131F) else Color(0xFF06170D)
    val labelColor = when (item.origin) {
        CallOrigin.WhatsApp -> Color(0xFF7BE89F)
        CallOrigin.Telegram -> Color(0xFF7FD0FF)
        CallOrigin.Signal -> Color(0xFF8FB6FF)
        CallOrigin.Discord -> Color(0xFFAAB2FF)
        CallOrigin.Phone -> Color(0xFF8BE9A8)
    }
    PillRow(modifier, horizontalPadding = if (voip) 7.dp else 9.dp) {
        SlotIconBubble(
            slot = IconSlot.Call,
            defaultTint = ink,
            defaultContainer = Color(0xFF66E09A),
            defaultGradient = gradient,
            size = 22.dp,
            iconSize = 13.dp,
            vector = if (item.isVideo) Icons.Rounded.Videocam else null,
        )
        Spacer(Modifier.width(if (voip) 4.dp else 6.dp))
        // Ringing: caller name (or number / origin label) on the compact pill; active: elapsed timer.
        Text(
            text = if (item.state == CallState.Ringing) item.ringingLabel else formatTimer(item.durationMs),
            modifier = Modifier.weight(1f),
            style = TextStyle(
                color = labelColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TailscalePill(item: TailscaleItem, modifier: Modifier) {
    val custom = leftSlotColorOverride(IconSlot.Tailscale)
    val pending = item.pending
    val tint = when {
        pending != null -> custom?.let {
            if (pending == TailscaleTransition.Connecting) it else it.copy(alpha = 0.82f)
        } ?: tailscaleTransitionColor(pending)
        custom != null -> if (item.connected) custom else custom.copy(alpha = 0.62f)
        item.connected -> Color(0xFF5BE38F)
        else -> Color.White.copy(alpha = 0.62f)
    }
    val right = LocalPillRightStyle.current
    val rightColor = right?.color?.takeIf { it != IconColorOption.Auto }?.argb?.let { Color(it) }
    PillRow(modifier, horizontalPadding = 9.dp) {
        TailscaleSlotIcon(
            connected = item.connected,
            pending = pending,
            bareSize = 17.dp,
            bubbleSize = 22.dp,
            iconSize = 13.dp,
            unlockedAlpha = 0.62f,
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = pending?.let { tailscalePendingLabel(it) }
                ?: if (item.connected) "Tailscale On" else "Tailscale Off",
            modifier = Modifier
                .then(if (right != null) Modifier.pillVariant(right.variant) else Modifier)
                .then(
                    if (right != null && right.animation != PillContentAnimation.Static) {
                        Modifier.pillContentAnimation(right.animation, right.animationSpeed)
                    } else Modifier
                ),
            style = TextStyle(color = rightColor ?: tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
        // Clean green bolt glyph (no circular amber badge) matching the camera-hole pill. Glyph and
        // colour are customizable through the "Carga" icon slot.
        SlotIcon(
            slot = IconSlot.Charging,
            defaultTint = Color(0xFF5BE38F),
            modifier = Modifier.size(18.dp),
            bubbleSize = 22.dp,
            iconSize = 13.dp,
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
        SlotIconBubble(
            slot = IconSlot.Flashlight,
            defaultTint = if (on) IslandColors.AmberInk else Color.White.copy(alpha = 0.72f),
            defaultContainer = if (on) IslandColors.Amber else Color.White.copy(alpha = 0.14f),
            defaultGradient = if (on) Brush.linearGradient(listOf(Color(0xFFFFD98A), IslandColors.AmberDeep)) else null,
            size = 22.dp,
            iconSize = 13.dp,
            off = !on,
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
    val brand = item.brand
    PillRow(modifier, horizontalPadding = 8.dp) {
        when {
            brand != null && effectiveMessageOption(brand) == messageBrandOptionId(brand) -> {
                // Default WhatsApp / Telegram choice (also keeps the brand icon when the user only
                // changes its colour, fill, shape or effect).
                SlotBrandIcon(brand = brand, size = 22.dp)
            }
            brand != null || leftSlotOverridesBrand(IconSlot.Message) -> {
                // Panel customization with a generic Message glyph replaces the brand logo/initial
                // with the same semantic icon chip used by alerts and the rest of the pills.
                SlotIconBubble(
                    slot = IconSlot.Message,
                    defaultTint = if (brand != null) Color(0xFF0B0D12) else Color.White,
                    defaultContainer = if (brand != null) brandTint(brand) else Color(item.accent),
                    defaultGradient = null,
                    size = 22.dp,
                    iconSize = 13.dp,
                )
            }
            else -> AvatarBubble(text = item.avatarText, accent = Color(item.accent), size = 22.dp, fontSize = 11.sp)
        }
        val settings = LocalIslandSettings.current
        val display = settings.messageContactDisplayFor(messageContactKeyForBrand(brand))
        val accent = if (brand != null) brandTint(brand) else Color(item.accent)
        when (display) {
            MessageContactDisplay.Count -> {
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
            MessageContactDisplay.Name -> {
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = item.sender,
                    style = TextStyle(color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            MessageContactDisplay.Photo -> {
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                ContactPhotoAvatar(
                    photoId = item.avatarPhotoId,
                    fallbackText = item.avatarText,
                    accent = accent,
                    size = 22.dp,
                )
            }
        }
    }
}

@Composable
private fun RecordingPill(item: RecordingItem, modifier: Modifier) {
    val pulsePhase = rememberThrottledPhase(durationMs = 1_240, fps = 30)
    val settings = LocalIslandSettings.current
    val slotOption = settings.iconOptionId(IconSlot.Recording)
    val recColor = settings.iconColorOption(IconSlot.Recording).argb?.let { Color(it) } ?: IslandColors.Red
    PillRow(modifier, horizontalPadding = 8.dp) {
        if (slotOption == "pulse") {
            // Designed default: pulsing red dot (the colour override tints the dot and its chip).
            Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(recColor.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer {
                            val pulse = 0.62f + 0.38f * (1f - kotlin.math.abs(pulsePhase.value * 2f - 1f))
                            alpha = if (item.isPaused) 0.35f else pulse
                            val s = if (item.isPaused) 0.8f else 0.88f + pulse * 0.12f
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .background(recColor),
                )
            }
        } else {
            IconBubble(
                icon = slotVectorFor(IconSlot.Recording, slotOption),
                tint = recColor,
                container = recColor.copy(alpha = 0.20f),
                size = 22.dp,
                iconSize = 13.dp,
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
        SlotIconBubble(
            slot = IconSlot.Timer,
            defaultTint = IslandColors.Blue,
            defaultContainer = IslandColors.Blue.copy(alpha = 0.18f),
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
private fun StopwatchPill(item: StopwatchItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        SlotIconBubble(
            slot = IconSlot.Timer,
            defaultTint = IslandColors.Blue,
            defaultContainer = IslandColors.Blue.copy(alpha = 0.18f),
            size = 22.dp,
            iconSize = 13.dp,
        )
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
    val settings = LocalIslandSettings.current
    PillRow(modifier, horizontalPadding = 9.dp) {
        MiniToggleBubble(
            icon = slotVectorFor(IconSlot.Wifi, settings.iconOptionId(IconSlot.Wifi)),
            active = "wifi" in item.activeToggles,
            accent = settings.iconColorOption(IconSlot.Wifi).argb?.let { Color(it) } ?: IslandColors.Mint,
        )
        Spacer(Modifier.width(4.dp))
        MiniToggleBubble(
            icon = slotVectorFor(IconSlot.Bluetooth, settings.iconOptionId(IconSlot.Bluetooth)),
            active = "bluetooth" in item.activeToggles,
            accent = settings.iconColorOption(IconSlot.Bluetooth).argb?.let { Color(it) } ?: IslandColors.Blue,
        )
        Spacer(Modifier.width(4.dp))
        MiniToggleBubble(
            icon = slotVectorFor(IconSlot.Dnd, settings.iconOptionId(IconSlot.Dnd)),
            active = "dnd" in item.activeToggles,
            accent = settings.iconColorOption(IconSlot.Dnd).argb?.let { Color(it) } ?: IslandColors.Coral,
        )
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
        SlotIconBubble(
            slot = IconSlot.Volume,
            defaultTint = if (muted) Color.White.copy(alpha = 0.72f) else Color(0xFF0B0D12),
            defaultContainer = Color.White.copy(alpha = 0.13f),
            defaultGradient = if (muted) null else Brush.linearGradient(listOf(IslandColors.Sky, IslandColors.Violet)),
            size = 22.dp,
            iconSize = 13.dp,
            vector = if (muted) Icons.Rounded.VolumeOff else null,
            off = muted,
            defaultAccent = IslandColors.Sky,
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
        SlotIconBubble(
            slot = IconSlot.Transfer,
            defaultTint = IslandColors.MintInk,
            defaultContainer = IslandColors.Mint,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.MintBright, IslandColors.MintDeep)),
            size = 22.dp,
            iconSize = 13.dp,
            vector = if (item.isComplete) Icons.Rounded.Check else null,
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
        SlotIconBubble(
            slot = IconSlot.Barcode,
            defaultTint = Color(0xFF0B0D12),
            defaultContainer = IslandColors.MintBright,
            defaultGradient = Brush.linearGradient(listOf(Color.White, IslandColors.MintBright)),
            size = 22.dp,
            iconSize = 13.dp,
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
        SlotIconBubble(
            slot = IconSlot.Notes,
            defaultTint = IslandColors.MintInk,
            defaultContainer = IslandColors.Mint,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.MintBright, IslandColors.MintDeep)),
            size = 22.dp,
            iconSize = 13.dp,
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
        SlotIconBubble(
            slot = IconSlot.Navigation,
            defaultTint = Color(0xFF06131F),
            defaultContainer = IslandColors.Sky,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.Sky, Color(0xFF5FA8FF))),
            size = 22.dp,
            iconSize = 14.dp,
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
        SlotIconBubble(
            slot = IconSlot.Search,
            defaultTint = Color(0xFF0B0D12),
            defaultContainer = IslandColors.Violet,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.Sky, IslandColors.Violet)),
            size = 22.dp,
            iconSize = 13.dp,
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
private fun AppDrawerPill(item: AppDrawerItem, modifier: Modifier) {
    PillRow(modifier, horizontalPadding = 9.dp) {
        IconBubble(
            icon = appDrawerGridIcon(),
            tint = Color(0xFF0B0D12),
            container = IslandColors.Violet,
            size = 22.dp,
            iconSize = 13.dp,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Apps",
            style = TextStyle(color = IslandColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}

private fun appDrawerGridIcon(): ImageVector = Icons.Rounded.Apps

@Composable
private fun IdlePill(item: IdleItem, modifier: Modifier) {
    val settings = LocalIslandSettings.current
    val hasWeather = item.hasWeatherFor(settings)
    val style = item.widgetStyle ?: settings.idleWidget
    val showWeather = hasWeather && style != IdleWidgetStyle.Clock
    PillRow(modifier, horizontalPadding = 8.dp) {
        when {
            showWeather && style == IdleWidgetStyle.Weather -> {
                // Weather style: weather icon + temperature + condition (never the clock).
                SlotIcon(
                    slot = IconSlot.IdleWeather,
                    defaultTint = IslandColors.Amber,
                    modifier = Modifier.size(15.dp),
                    bubbleSize = 17.dp,
                    iconSize = 10.dp,
                    defaultAccent = IslandColors.Amber,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${item.temperatureC}°",
                    style = TextStyle(
                        color = IslandColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = item.condition,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.66f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            showWeather -> {
                // Both style with real weather: clock + temperature.
                SlotIcon(
                    slot = IconSlot.IdleWeather,
                    defaultTint = IslandColors.Amber,
                    modifier = Modifier.size(15.dp),
                    bubbleSize = 17.dp,
                    iconSize = 10.dp,
                    defaultAccent = IslandColors.Amber,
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
            else -> {
                // Clock style, or no real weather data: just the time (honest, no demo weather).
                Text(
                    text = item.time,
                    style = TextStyle(
                        color = IslandColors.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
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
    fillOverride: com.floatingisland.app.data.PillIconFill? = null,
    shapeOverride: com.floatingisland.app.data.PillIconShape? = null,
    effectOverride: com.floatingisland.app.data.PillIconEffect? = null,
    animationOverride: com.floatingisland.app.data.PillContentAnimation? = null,
    animationSpeedOverride: Float? = null,
    variantOverride: com.floatingisland.app.data.PillContentVariant? = null,
) {
    // Every bubble resolves its chip look from the left-side panel style by itself, so alerts, cards
    // and brand/pill call sites all react to the customization without extra plumbing.
    val leftStyle = LocalPillLeftStyle.current
    val fill = fillOverride ?: leftStyle?.fill ?: com.floatingisland.app.data.PillIconFill.Toned
    val shape = (shapeOverride ?: leftStyle?.shape ?: com.floatingisland.app.data.PillIconShape.Circle).toShape()
    val shapeEffect = effectOverride ?: leftStyle?.effect ?: com.floatingisland.app.data.PillIconEffect.None
    val anim = animationOverride ?: leftStyle?.animation ?: com.floatingisland.app.data.PillContentAnimation.Static
    val speed = animationSpeedOverride ?: leftStyle?.animationSpeed ?: 1f
    val variant = variantOverride ?: leftStyle?.variant ?: com.floatingisland.app.data.PillContentVariant.Original
    val effectiveContainer = if (fill == com.floatingisland.app.data.PillIconFill.Simple) Color.Transparent else container
    val effectiveGradient = if (fill == com.floatingisland.app.data.PillIconFill.Toned) gradient else null
    val mod = Modifier
        .size(size)
        .then(Modifier.pillVariant(variant))
        .then(if (anim != com.floatingisland.app.data.PillContentAnimation.Static) Modifier.pillContentAnimation(anim, speed) else Modifier)
        .then(
            if (fill != com.floatingisland.app.data.PillIconFill.Simple) {
                Modifier.pillIconEffectModifier(shapeEffect, container, shape)
            } else Modifier,
        )
        .clip(shape)
        .then(if (effectiveGradient != null) Modifier.background(effectiveGradient) else Modifier.background(effectiveContainer))
    Box(modifier = mod, contentAlignment = Alignment.Center) {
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
    AlertIcon.BatteryFull -> Icons.Rounded.BatteryFull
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
