package com.floatingisland.app.ui.island

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import com.floatingisland.app.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.MessageContactDisplay
import com.floatingisland.app.data.MessageCounter
import com.floatingisland.app.data.hasWeatherFor
import com.floatingisland.app.data.messageContactDisplayFor
import com.floatingisland.app.data.messageContactKeyForBrand
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.tickSlotFor
import com.floatingisland.app.data.tickStyleFor
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandSettings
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
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.motion.IslandDimens
import kotlin.math.roundToInt

/**
 * Compact capsule designed around the calibrated front-camera hole ("bolita"): the hole stays clear in
 * the middle and every item is split into a left wing (glyph) and a right wing (value), so nothing is
 * ever drawn behind the camera. The wings are exactly [IslandDimens.CAMERA_HOLE_WING_WIDTH] dp wide and
 * the capsule width comes from [IslandDimens.compactWidthWithHole].
 */
@Composable
fun IslandHolePillContent(item: IslandItem, holeWidthDp: Float, modifier: Modifier = Modifier) {
    if (item is NoticeItem) {
        // Compact transient notices reuse the symmetric alert layout (icon on the left wing, optional
        // title + animated tick on the right wing) as the main pill around the camera hole.
        IslandHoleAlertPillContent(alert = item.alert, holeWidthDp = holeWidthDp, modifier = modifier)
        return
    }
    val hole = IslandDimens.clampHoleWidth(holeWidthDp)
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = IslandDimens.CAMERA_HOLE_EDGE_PAD.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.CenterStart,
        ) {
            HoleLeftWing(item)
        }
        // Reserved centre gap: the physical camera hole sits here (hole width + clearance on both sides).
        Spacer(Modifier.width((hole + 2f * IslandDimens.CAMERA_HOLE_CLEARANCE).dp))
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            HoleRightWing(item)
        }
    }
}

/**
 * Alert pulse around the hole: the capsule is symmetric about the hole (both wings have the same width)
 * so the hole stays centred under the camera.
 *  - Status pulses (no text): animated icon glyph on the left wing, animated tick on the right wing — one
 *    on each side of the hole.
 *  - Text pulses: icon on the left wing; title + animated tick on the right wing.
 */
@Composable
fun IslandHoleAlertPillContent(alert: IslandAlert, holeWidthDp: Float, modifier: Modifier = Modifier) {
    val hole = IslandDimens.clampHoleWidth(holeWidthDp)
    val hasText = !alert.status && alert.title.isNotEmpty()
    val percentTitle = alert.title.endsWith("%")
    val tickLook = effectiveTickLook(tickSlotFor(alert))
    val tickGlyph = alertTickGlyph(alert, tickLook)
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = IslandDimens.CAMERA_HOLE_EDGE_PAD.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            AlertGlyph(alert = alert, size = if (alert.status) 24.dp else 22.dp)
        }
        // Reserved centre gap: the physical camera hole sits here (hole width + clearance on both sides).
        Spacer(Modifier.width((hole + 2f * IslandDimens.CAMERA_HOLE_CLEARANCE).dp))
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = if (hasText) Alignment.CenterStart else Alignment.CenterEnd,
        ) {
            if (hasText) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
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
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    key(alert.contentKey) {
                        AnimatedTick(
                            tint = alertTickTint(alert),
                            modifier = Modifier.size((IslandDimens.ALERT_TICK_SIZE - 1f).dp),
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
            } else {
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
    }
}

// ------------------------------------------------------------------------------------------------ wings

@Composable
private fun HoleLeftWing(item: IslandItem) {
    when (item) {
        // NoticeItem is rendered by IslandHoleAlertPillContent before reaching the wings.
        is NoticeItem -> Unit
        is CallItem -> SlotIconBubble(
            slot = IconSlot.Call,
            defaultTint = if (item.origin == CallOrigin.Telegram) Color(0xFF06131F) else Color(0xFF06170D),
            defaultContainer = Color(0xFF66E09A),
            defaultGradient = when (item.origin) {
                CallOrigin.WhatsApp -> Brush.linearGradient(listOf(Color(0xFF8CF0B0), Color(0xFF25D366)))
                CallOrigin.Telegram -> Brush.linearGradient(listOf(Color(0xFF7FD4FF), Color(0xFF2AABEE)))
                CallOrigin.Signal -> Brush.linearGradient(listOf(Color(0xFFA6C8FF), Color(0xFF3A76F0)))
                CallOrigin.Discord -> Brush.linearGradient(listOf(Color(0xFFB4BCFF), Color(0xFF5865F2)))
                CallOrigin.Phone -> Brush.linearGradient(listOf(Color(0xFFA9F5C0), Color(0xFF3BB273)))
            },
            size = 22.dp,
            iconSize = 13.dp,
            vector = if (item.isVideo) Icons.Rounded.Videocam else null,
        )

        // Tailscale control: animated padlock (closes on connect, opens on disconnect), green when on;
        // the "Tailscale" icon slot can swap it for a classic lock, shield or key and recolor it.
        is TailscaleItem -> TailscaleSlotIcon(
            connected = item.connected,
            pending = item.pending,
            bareSize = 17.dp,
            bubbleSize = 22.dp,
            iconSize = 13.dp,
            unlockedAlpha = 0.60f,
        )

        is MusicItem -> ArtworkThumb(
            accent = item.accent,
            accentSecondary = item.accentSecondary,
            size = 24.dp,
            radius = 8.dp,
            artworkId = item.artworkId,
        )

        // Clean green bolt: no circular bubble, no amber button — just an elegant green glyph.
        is ChargingItem -> SlotIcon(
            slot = IconSlot.Charging,
            defaultTint = Color(0xFF5BE38F),
            modifier = Modifier.size(18.dp),
            bubbleSize = 22.dp,
            iconSize = 13.dp,
        )

        is FlashlightItem -> {
            val on = item.isOn
            SlotIconBubble(
                slot = IconSlot.Flashlight,
                defaultTint = if (on) IslandColors.AmberInk else Color.White.copy(alpha = 0.72f),
                defaultContainer = if (on) IslandColors.Amber else Color.White.copy(alpha = 0.14f),
                defaultGradient = if (on) Brush.linearGradient(listOf(Color(0xFFFFD98A), IslandColors.AmberDeep)) else null,
                size = 22.dp,
                iconSize = 13.dp,
                off = !on,
            )
        }

        is NotificationItem -> {
            val brand = item.brand
            when {
                brand != null && effectiveMessageOption(brand) == messageBrandOptionId(brand) -> {
                    SlotBrandIcon(brand = brand, size = 24.dp)
                }
                brand != null || leftSlotOverridesBrand(IconSlot.Message) -> {
                    SlotIconBubble(
                        slot = IconSlot.Message,
                        defaultTint = if (brand != null) Color(0xFF0B0D12) else Color.White,
                        defaultContainer = if (brand != null) brandTint(brand) else Color(item.accent),
                        defaultGradient = null,
                        size = 24.dp,
                        iconSize = 13.dp,
                    )
                }
                else -> AvatarBubble(
                    text = item.avatarText,
                    accent = Color(item.accent),
                    size = 24.dp,
                    fontSize = 11.sp,
                )
            }
        }

        is RecordingItem -> {
            val settings = LocalIslandSettings.current
            val slotOption = settings.iconOptionId(IconSlot.Recording)
            val recColor = settings.iconColorOption(IconSlot.Recording).argb?.let { Color(it) } ?: IslandColors.Red
            if (slotOption == "pulse") {
                val pulsePhase = rememberThrottledPhase(durationMs = 1_240, fps = 30)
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
        }

        is TimerItem -> SlotIconBubble(
            slot = IconSlot.Timer,
            defaultTint = IslandColors.Blue,
            defaultContainer = IslandColors.Blue.copy(alpha = 0.18f),
            size = 22.dp,
            iconSize = 13.dp,
        )

        is StopwatchItem -> SlotIconBubble(
            slot = IconSlot.Timer,
            defaultTint = IslandColors.Blue,
            defaultContainer = IslandColors.Blue.copy(alpha = 0.18f),
            size = 22.dp,
            iconSize = 13.dp,
        )

        is VolumeItem -> {
            val muted = item.muted || item.level <= 0.001f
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
        }

        is QuickControlsItem -> {
            val settings = LocalIslandSettings.current
            Row(verticalAlignment = Alignment.CenterVertically) {
                HoleMiniToggle(
                    icon = slotVectorFor(IconSlot.Wifi, settings.iconOptionId(IconSlot.Wifi)),
                    active = "wifi" in item.activeToggles,
                    accent = settings.iconColorOption(IconSlot.Wifi).argb?.let { Color(it) } ?: IslandColors.Mint,
                )
                Spacer(Modifier.width(3.dp))
                HoleMiniToggle(
                    icon = slotVectorFor(IconSlot.Bluetooth, settings.iconOptionId(IconSlot.Bluetooth)),
                    active = "bluetooth" in item.activeToggles,
                    accent = settings.iconColorOption(IconSlot.Bluetooth).argb?.let { Color(it) } ?: IslandColors.Blue,
                )
            }
        }

        is TransferItem -> SlotIconBubble(
            slot = IconSlot.Transfer,
            defaultTint = IslandColors.MintInk,
            defaultContainer = IslandColors.Mint,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.MintBright, IslandColors.MintDeep)),
            size = 22.dp,
            iconSize = 13.dp,
            vector = if (item.isComplete) Icons.Rounded.Check else null,
        )

        is BarcodeItem -> SlotIconBubble(
            slot = IconSlot.Barcode,
            defaultTint = Color(0xFF0B0D12),
            defaultContainer = IslandColors.MintBright,
            defaultGradient = Brush.linearGradient(listOf(Color.White, IslandColors.MintBright)),
            size = 22.dp,
            iconSize = 13.dp,
        )

        is NotesItem -> SlotIconBubble(
            slot = IconSlot.Notes,
            defaultTint = IslandColors.MintInk,
            defaultContainer = IslandColors.Mint,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.MintBright, IslandColors.MintDeep)),
            size = 22.dp,
            iconSize = 13.dp,
        )

        is NavigationItem -> SlotIconBubble(
            slot = IconSlot.Navigation,
            defaultTint = Color(0xFF06131F),
            defaultContainer = IslandColors.Sky,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.Sky, Color(0xFF5FA8FF))),
            size = 22.dp,
            iconSize = 14.dp,
        )

        is AppSearchItem -> SlotIconBubble(
            slot = IconSlot.Search,
            defaultTint = Color(0xFF0B0D12),
            defaultContainer = IslandColors.Violet,
            defaultGradient = Brush.linearGradient(listOf(IslandColors.Sky, IslandColors.Violet)),
            size = 22.dp,
            iconSize = 13.dp,
        )

        is AppDrawerItem -> IconBubble(
            icon = Icons.Rounded.Apps,
            tint = Color(0xFF0B0D12),
            container = IslandColors.Violet,
            size = 22.dp,
            iconSize = 13.dp,
        )

        is IdleItem -> {
            val settings = LocalIslandSettings.current
            val hasWeather = item.hasWeatherFor(settings)
            // Weather style shows temperature on the left wing (with the battery on the right wing);
            // without real weather data it falls back to the clock.
            val style = item.widgetStyle ?: settings.idleWidget
            if (hasWeather && style == IdleWidgetStyle.Weather) {
                WingValue(
                    text = "${item.temperatureC}°",
                    color = IslandColors.TextPrimary,
                    fontSize = 12.5f,
                    weight = FontWeight.SemiBold,
                )
            } else {
                WingValue(
                    text = item.time,
                    color = IslandColors.TextPrimary,
                    fontSize = 12.5f,
                )
            }
        }
    }
}

@Composable
private fun HoleRightWing(item: IslandItem) {
    when (item) {
        // NoticeItem is rendered by IslandHoleAlertPillContent before reaching the wings.
        is NoticeItem -> Unit
        is CallItem -> {
            val ringing = item.state == CallState.Ringing
            // Ringing: caller name (or number / origin label) on the right wing; active: elapsed timer.
            WingValue(
                text = if (ringing) item.ringingLabel else formatTimer(item.durationMs),
                color = when (item.origin) {
                    CallOrigin.WhatsApp -> Color(0xFF5BE38F)
                    CallOrigin.Telegram -> Color(0xFF62C8FF)
                    CallOrigin.Signal -> Color(0xFF7EAEFF)
                    CallOrigin.Discord -> Color(0xFF9AA4FF)
                    CallOrigin.Phone -> Color(0xFF8BE9A8)
                },
                fontSize = 11.5f,
                weight = FontWeight.Bold,
            )
        }

        is TailscaleItem -> {
            val pending = item.pending
            if (pending != null) {
                val right = LocalPillRightStyle.current
                val sideColor = right?.color
                    ?.takeIf { it != com.floatingisland.app.data.IconColorOption.Auto }
                    ?.argb?.let { Color(it) }
                Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
                    TailscaleLoadingRing(
                        modifier = Modifier.size(14.dp),
                        color = sideColor ?: tailscaleTransitionColor(pending),
                    )
                }
            } else {
                WingValue(
                    text = if (item.connected) "On" else "Off",
                    color = if (item.connected) Color(0xFF5BE38F) else Color.White.copy(alpha = 0.58f),
                    fontSize = 11.5f,
                    weight = FontWeight.SemiBold,
                )
            }
        }

        is MusicItem -> EqualizerBars(
            active = item.isPlaying,
            colors = listOf(Color.White, IslandColors.MintBright, Color.White),
            barWidth = 2.2.dp,
            gap = 2.dp,
            maxHeight = 12.dp,
            barCount = 3,
        )

        is ChargingItem -> WingValue(
            text = "${item.percent}%",
            color = IslandColors.TextPrimary,
            fontSize = 11.5f,
            weight = FontWeight.Bold,
        )

        is FlashlightItem -> WingValue(
            text = if (item.isOn) "${(item.brightness * 100).roundToInt()}%" else "Off",
            color = if (item.isOn) IslandColors.Amber else Color.White.copy(alpha = 0.55f),
            fontSize = 11.5f,
        )

        is NotificationItem -> {
            val settings = LocalIslandSettings.current
            val display = settings.messageContactDisplayFor(messageContactKeyForBrand(item.brand))
            val accent = item.brand?.let { brandTint(it) } ?: Color(item.accent).lighten(0.16f)
            when (display) {
                MessageContactDisplay.Count -> MessageCounterChip(
                    count = item.unreadCount.coerceAtLeast(1),
                    accent = accent,
                )
                MessageContactDisplay.Name -> WingValue(
                    text = item.sender.ifBlank { item.avatarText },
                    color = accent,
                    fontSize = 11.5f,
                    weight = FontWeight.Bold,
                )
                // Contact name pills grow through IslandDimens.contactNameWingExtra so the full name fits.
                MessageContactDisplay.Photo -> ContactPhotoAvatar(
                    photoId = item.avatarPhotoId,
                    fallbackText = item.avatarText,
                    accent = accent,
                    size = 24.dp,
                )
            }
        }

        is RecordingItem -> WingValue(
            text = formatTimer(item.elapsedMs),
            color = if (item.isPaused) Color.White.copy(alpha = 0.5f) else IslandColors.TextPrimary,
            fontSize = 11.5f,
        )

        is TimerItem -> WingValue(
            text = formatTimer(item.remainingMs),
            color = if (item.isRunning) IslandColors.TextPrimary else Color.White.copy(alpha = 0.52f),
            fontSize = 11.5f,
        )

        is StopwatchItem -> WingValue(
            text = formatTimer(item.elapsedMs),
            color = if (item.isRunning) IslandColors.TextPrimary else Color.White.copy(alpha = 0.52f),
            fontSize = 11.5f,
        )

        is VolumeItem -> {
            val muted = item.muted || item.level <= 0.001f
            WingValue(
                text = if (muted) "Muted" else "${(item.level.coerceIn(0f, 1f) * 100).roundToInt()}%",
                color = if (muted) IslandColors.Amber else IslandColors.TextPrimary,
                fontSize = 11.5f,
            )
        }

        is QuickControlsItem -> WingValue(
            text = if (item.activeToggles.isEmpty()) "Off" else "${item.activeToggles.size} on",
            color = if (item.activeToggles.isEmpty()) Color.White.copy(alpha = 0.5f) else IslandColors.TextPrimary,
            fontSize = 11.5f,
        )

        is TransferItem -> WingValue(
            text = when {
                item.isComplete -> "Done"
                item.paused -> "Paused"
                else -> "${(item.safeProgress * 100).roundToInt()}%"
            },
            color = if (item.paused && !item.isComplete) IslandColors.Amber else IslandColors.TextPrimary,
            fontSize = 11.5f,
        )

        is BarcodeItem -> WingValue(
            text = item.shortCode,
            color = IslandColors.TextPrimary,
            fontSize = 11.5f,
            weight = FontWeight.SemiBold,
        )

        is NotesItem -> WingValue(
            text = "${item.doneCount}/${item.entries.size}",
            color = IslandColors.TextPrimary,
            fontSize = 12f,
        )

        is NavigationItem -> WingValue(
            text = item.distance,
            color = IslandColors.TextPrimary,
            fontSize = 11.0f,
        )

        is AppSearchItem -> WingValue(
            text = "Search",
            color = IslandColors.TextPrimary,
            fontSize = 11f,
        )

        is AppDrawerItem -> WingValue(
            text = "Apps",
            color = IslandColors.TextPrimary,
            fontSize = 11f,
        )

        is IdleItem -> {
            val settings = LocalIslandSettings.current
            val hasWeather = item.hasWeatherFor(settings)
            val style = item.widgetStyle ?: settings.idleWidget
            val weatherOnly = hasWeather && style == IdleWidgetStyle.Weather
            val battery = item.batteryPercent
            when {
                battery != null -> {
                    val low = battery <= 20
                    WingValue(
                        text = "$battery%",
                        color = if (low) IslandColors.Amber else Color.White.copy(alpha = 0.82f),
                        fontSize = 11.5f,
                        weight = FontWeight.SemiBold,
                    )
                }
                // Weather-only style with no battery: small condition glyph on the right wing.
                weatherOnly -> SlotIcon(
                    slot = IconSlot.IdleWeather,
                    defaultTint = IslandColors.Amber,
                    modifier = Modifier.size(14.dp),
                    bubbleSize = 16.dp,
                    iconSize = 10.dp,
                    defaultAccent = IslandColors.Amber,
                )
                // Both style without battery: weather glyph + temperature as before (only with real data).
                hasWeather && style == IdleWidgetStyle.Both -> Row(verticalAlignment = Alignment.CenterVertically) {
                    SlotIcon(
                        slot = IconSlot.IdleWeather,
                        defaultTint = IslandColors.Amber,
                        modifier = Modifier.size(14.dp),
                        bubbleSize = 16.dp,
                        iconSize = 10.dp,
                        defaultAccent = IslandColors.Amber,
                    )
                    Spacer(Modifier.width(2.dp))
                    WingValue(
                        text = "${item.temperatureC}°",
                        color = Color.White.copy(alpha = 0.66f),
                        fontSize = 11f,
                        weight = FontWeight.Medium,
                    )
                }
                else -> Unit
            }
        }
    }
}

/**
 * Unread-message counter chip shown on the right wing in "Counter" mode. It is language-aware through
 * [MessageCounter.sourceLabel] + the i18n [Text] wrapper (proper singular/plural in ES/EN/FR/PT) and
 * styled as a small tonal capsule tied to the app brand colour. Geometry in `IslandDimens` widens both
 * wings for the longest supported language, so the chip never truncates (old "1 me...").
 */
@Composable
private fun MessageCounterChip(
    count: Int,
    accent: Color,
) {
    val right = LocalPillRightStyle.current
    val sideColor = right?.color
        ?.takeIf { it != com.floatingisland.app.data.IconColorOption.Auto }
        ?.argb
        ?.let { Color(it) }
    val tint = sideColor ?: accent
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .then(if (right != null) Modifier.pillVariant(right.variant) else Modifier)
            .then(
                if (right != null &&
                    right.animation != com.floatingisland.app.data.PillContentAnimation.Static
                ) {
                    Modifier.pillContentAnimation(right.animation, right.animationSpeed)
                } else {
                    Modifier
                },
            )
            .height(20.dp)
            .clip(shape)
            .background(tint.copy(alpha = 0.22f))
            .border(0.6.dp, tint.copy(alpha = 0.40f), shape)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = MessageCounter.sourceLabel(count),
            style = TextStyle(
                color = sideColor ?: Color.White.copy(alpha = 0.94f),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun WingValue(
    text: String,
    color: Color,
    fontSize: Float,
    weight: FontWeight = FontWeight.SemiBold,
) {
    val right = LocalPillRightStyle.current
    val sideColor = right?.color?.takeIf { it != com.floatingisland.app.data.IconColorOption.Auto }?.argb?.let { Color(it) }
    Text(
        text = text,
        modifier = Modifier
            .then(if (right != null) Modifier.pillVariant(right.variant) else Modifier)
            .then(
                if (right != null && right.animation != com.floatingisland.app.data.PillContentAnimation.Static) {
                    Modifier.pillContentAnimation(right.animation, right.animationSpeed)
                } else Modifier
            ),
        style = TextStyle(
            color = sideColor ?: color,
            fontSize = fontSize.sp,
            fontWeight = weight,
            fontFeatureSettings = "tnum",
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun HoleMiniToggle(icon: ImageVector, active: Boolean, accent: Color) {
    Box(
        modifier = Modifier
            .size(19.dp)
            .clip(CircleShape)
            .background(if (active) accent else Color.White.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color(0xFF0B0D12) else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(11.dp),
        )
    }
}
