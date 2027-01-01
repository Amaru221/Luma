package com.floatingisland.app.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import com.floatingisland.app.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.events.WeatherKit
import com.floatingisland.app.events.WeatherTone
import com.floatingisland.app.data.CardFinish
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.cardCustomization
import com.floatingisland.app.data.cardKind
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.MessageContactDisplay
import com.floatingisland.app.data.hasWeatherFor
import com.floatingisland.app.data.messageContactDisplayFor
import com.floatingisland.app.data.messageContactKeyForBrand
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.app.ui.theme.GlassStyle
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.app.ui.theme.drawGlassGlowDot
import com.floatingisland.app.ui.theme.drawGlassSurface
import com.floatingisland.app.ui.theme.glassCard
import com.floatingisland.app.ui.theme.glassPill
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
import com.floatingisland.core.model.TailscaleTransition
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Extra top padding injected into the content of every expanded card so its text/icons clear the
 * front-camera hole while the card background stays full-bleed from the top of the shell (no black strip).
 * 0 dp in the base layouts (goldens) and in non-hole rendering.
 */
internal val LocalCardTopInset = compositionLocalOf { 0.dp }

/** Card background opacity: 1 in Normal (opaque artwork), ~0.34 in Liquid Glass so the glass shows through. */
internal val LocalCardGlassAlpha = compositionLocalOf { 1f }

/** Per-card accent override chosen from Home → Tarjetas y widgets; null keeps the card's own colours. */
internal val LocalCardAccent = compositionLocalOf<Color?> { null }

/** Expanded card dispatcher. Cards are laid out at the final expanded size; the stage clips them while morphing. */
@Composable
fun IslandCardContent(
    item: IslandItem,
    callbacks: IslandCallbacks,
    modifier: Modifier = Modifier,
    topInsetDp: Float = 0f,
) {
    val settings = LocalIslandSettings.current
    val cardKind = item.cardKind()
    val custom = cardKind?.let { settings.cardCustomization(it) }
    val styleGlassAlpha = if (settings.pillStyle == PillStyle.LiquidGlass) 0.34f else 1f
    val glassAlpha = when (custom?.finish) {
        CardFinish.Solid -> 1f
        CardFinish.Glass -> 0.34f
        else -> styleGlassAlpha
    }
    val accent = custom?.accent?.argb?.let { Color(it) }
    Box(modifier = modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalCardTopInset provides topInsetDp.dp,
            LocalCardGlassAlpha provides glassAlpha,
            LocalCardAccent provides accent,
        ) {
            when (item) {
                is CallItem -> CallCard(item, callbacks, Modifier.fillMaxSize())
                is TailscaleItem -> TailscaleCard(item, callbacks, Modifier.fillMaxSize())
                is MusicItem -> MusicCard(item, callbacks, Modifier.fillMaxSize())
                is ChargingItem -> ChargingCard(item, Modifier.fillMaxSize())
                is FlashlightItem -> FlashlightCard(item, callbacks, Modifier.fillMaxSize())
                is NotificationItem -> NotificationCard(item, callbacks, Modifier.fillMaxSize())
                is RecordingItem -> RecordingCard(item, callbacks, Modifier.fillMaxSize())
                is TimerItem -> TimerCard(item, callbacks, Modifier.fillMaxSize())
                is StopwatchItem -> StopwatchCard(item, callbacks, Modifier.fillMaxSize())
                is QuickControlsItem -> QuickControlsCard(item, callbacks, Modifier.fillMaxSize())
                is VolumeItem -> VolumeCard(item, callbacks, Modifier.fillMaxSize())
                is TransferItem -> TransferCard(item, callbacks, Modifier.fillMaxSize())
                is BarcodeItem -> BarcodeCard(item, Modifier.fillMaxSize())
                is NotesItem -> NotesCard(item, callbacks, Modifier.fillMaxSize())
                is NavigationItem -> NavigationCard(item, callbacks, Modifier.fillMaxSize())
                is NoticeItem -> NoticeCard(item, Modifier.fillMaxSize())
                is AppSearchItem -> AppSearchCard(item, callbacks, Modifier.fillMaxSize())
                is AppDrawerItem -> AppDrawerCard(item, callbacks, Modifier.fillMaxSize())
                is IdleItem -> IdleCard(item, callbacks, Modifier.fillMaxSize())
            }
        }
        if (accent != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        drawContent()
                        val radius = CornerRadius(36.dp.toPx())
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                                center = Offset(size.width * 0.08f, 0f),
                                radius = size.width * 0.85f,
                            ),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.18f), Color.Transparent),
                                center = Offset(size.width * 0.96f, size.height),
                                radius = size.width * 0.72f,
                            ),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            color = accent.copy(alpha = 0.55f),
                            cornerRadius = radius,
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    },
            )
        }
    }
}

/** Fallback card for compact transient notices (notices are non-expandable in the overlay). */
@Composable
private fun NoticeCard(item: NoticeItem, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val alert = item.alert
    val accent = Color(alert.accent)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.42f * glassBgAlpha), Color(0xFF0A0E1A).copy(alpha = glassBgAlpha)),
                    )
                )
            }
            .padding(start = 20.dp, end = 20.dp, top = 18.dp + LocalCardTopInset.current, bottom = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AlertGlyph(alert = alert, size = 30.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = alert.title,
                    style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (alert.status) "Estado" else "Aviso",
                    style = TextStyle(color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp),
                )
            }
        }
    }
}

private val TimeText = TextStyle(
    color = Color.White.copy(alpha = 0.62f),
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
)

private val Tabular = TextStyle(fontFeatureSettings = "tnum")

// ------------------------------------------------------------------------------------------------ Call

/** Expanded phone / WhatsApp call card: caller, live timer and answer / hang up / mute controls. */
@Composable
private fun CallCard(item: CallItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val ringing = item.state == CallState.Ringing
    val voip = item.origin != CallOrigin.Phone
    val accent = LocalCardAccent.current ?: when (item.origin) {
        CallOrigin.WhatsApp -> Color(0xFF5BE38F)
        CallOrigin.Telegram -> Color(0xFF62C8FF)
        CallOrigin.Signal -> Color(0xFF7EAEFF)
        CallOrigin.Discord -> Color(0xFF9AA4FF)
        CallOrigin.Phone -> if (ringing) Color(0xFF8BE9A8) else Color(0xFF7CD6FF)
    }
    val bubbleGradient = when (item.origin) {
        CallOrigin.WhatsApp -> listOf(Color(0xFFA9F5C0), Color(0xFF25D366))
        CallOrigin.Telegram -> listOf(Color(0xFF8FD9FF), Color(0xFF2AABEE))
        CallOrigin.Signal -> listOf(Color(0xFFA6C8FF), Color(0xFF3A76F0))
        CallOrigin.Discord -> listOf(Color(0xFFB4BCFF), Color(0xFF5865F2))
        CallOrigin.Phone -> listOf(Color(0xFF9FF0B8), Color(0xFF3BB273))
    }
    val bubbleInk = if (item.origin == CallOrigin.Telegram) Color(0xFF06131F) else Color(0xFF07130C)
    val backdrop = when (item.origin) {
        CallOrigin.Telegram -> listOf(Color(0xFF0B1726), Color(0xFF06090F))
        CallOrigin.Signal -> listOf(Color(0xFF0B1428), Color(0xFF060810))
        CallOrigin.Discord -> listOf(Color(0xFF12142C), Color(0xFF070812))
        else -> listOf(Color(0xFF0D1A14), Color(0xFF070A09))
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(backdrop.map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.02f),
                        radius = size.width * 0.80f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(item.origin.accent).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.94f, size.height * 0.96f),
                        radius = size.width * 0.55f,
                    )
                )
            }
            .padding(start = 18.dp, end = 18.dp, top = 15.dp + LocalCardTopInset.current, bottom = 15.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(bubbleGradient)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            item.isVideo -> Icons.Rounded.Videocam
                            ringing -> Icons.Rounded.Call
                            else -> Icons.Rounded.CallEnd
                        },
                        contentDescription = null,
                        tint = bubbleInk,
                        modifier = Modifier.size(23.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = TextStyle(
                            color = IslandColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            when {
                                voip -> {
                                    val brand = item.origin.label
                                    append(
                                        when {
                                            item.isVideo && ringing -> "Videollamada entrante de $brand"
                                            item.isVideo -> "Videollamada en curso de $brand"
                                            ringing -> "Llamada entrante de $brand"
                                            else -> "Llamada en curso de $brand"
                                        }
                                    )
                                }
                                else -> {
                                    append(if (ringing) "Llamada entrante" else "Llamada en curso")
                                    if (item.isVideo) append(" (vídeo)")
                                }
                            }
                            if (item.callerName.isNotBlank() && item.phoneNumber.isNotBlank()) append(" \u00b7 ${item.phoneNumber}")
                        },
                        style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (ringing) "Sonando" else formatTimer(item.durationMs),
                    style = TextStyle(
                        color = accent,
                        fontSize = if (ringing) 13.sp else 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }

            Spacer(Modifier.weight(1f))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (ringing) {
                    CallActionButton(
                        label = "Rechazar llamada",
                        icon = Icons.Rounded.CallEnd,
                        container = Color(0xFFC7443E),
                        tint = Color.White,
                        onClick = callbacks.onCallHangUp,
                        modifier = Modifier.weight(1f),
                    )
                    CallActionButton(
                        label = "Responder llamada",
                        icon = Icons.Rounded.Call,
                        container = Color(0xFF66E09A),
                        tint = Color(0xFF07130C),
                        onClick = callbacks.onCallAnswer,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    if (item.canMute) {
                        CallActionButton(
                            label = if (item.muted) "Quitar silencio" else "Silenciar",
                            icon = if (item.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            container = if (item.muted) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.09f),
                            tint = Color.White,
                            onClick = callbacks.onCallMuteToggle,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    CallActionButton(
                        label = "Colgar llamada",
                        icon = Icons.Rounded.CallEnd,
                        container = Color(0xFFD54B44),
                        tint = Color.White,
                        onClick = callbacks.onCallHangUp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CallActionButton(
    label: String,
    icon: ImageVector,
    container: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    val glass = LocalCardGlassAlpha.current < 0.999f
    val tonal = container.alpha < 0.60f
    val buttonModifier = if (glass) {
        modifier.glassPill(
            interactionSource = interaction,
            accent = if (tonal) Color.White else container,
            style = if (tonal) GlassStyle.Pill else GlassStyle.Primary,
            active = tonal && container.alpha > 0.14f,
            pressedScale = 0.95f,
            liftDp = 2f,
            shadowElevation = 4.dp,
        )
    } else {
        modifier
            .pressScale(interaction, pressedScale = 0.95f)
            .clip(shape)
            .background(container)
    }
    Row(
        modifier = buttonModifier
            .height(42.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = TextStyle(color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
    }
}

// ------------------------------------------------------------------------------------------------ Tailscale

/** Tailscale control card: live VPN state + Connect / Disconnect (Tailscale automation broadcast) + Open app. */
@Composable
private fun TailscaleCard(item: TailscaleItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val on = item.connected
    val pending = item.pending
    val busy = pending != null
    // During a loading transition the glyph/colours morph towards the target state while the ring spins.
    val targetOn = when (pending) {
        TailscaleTransition.Connecting -> true
        TailscaleTransition.Disconnecting -> false
        null -> on
    }
    val tsSettings = LocalIslandSettings.current
    val tsOption = tsSettings.iconOptionId(IconSlot.Tailscale)
    val tsCustom = tsSettings.iconColorOption(IconSlot.Tailscale).argb?.let { Color(it) }
    // Accent: the user's icon colour (if any), the loading transition colour, connected green, or the
    // calm blue of the disconnected state.
    val accent = when {
        pending != null -> tsCustom?.let { if (targetOn) it else it.copy(alpha = 0.80f) }
            ?: tailscaleTransitionColor(pending)
        tsCustom != null -> if (on) tsCustom else tsCustom.copy(alpha = 0.62f)
        on -> Color(0xFF5BE38F)
        else -> Color(0xFF9AD7FF)
    }
    val primaryInteraction = remember { MutableInteractionSource() }
    val openInteraction = remember { MutableInteractionSource() }
    val ink = if (busy) Color(0xFF07130C) else if (on) Color.White else Color(0xFF07130C)
    val glyphTint = if (tsCustom != null) {
        if (targetOn) tsCustom else tsCustom.copy(alpha = 0.72f)
    } else if (targetOn) {
        Color(0xFF07130C)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val headerRingColor = when {
        tsCustom != null -> if (targetOn) tsCustom else tsCustom.copy(alpha = 0.80f)
        targetOn -> Color.White.copy(alpha = 0.92f)
        else -> tailscaleTransitionColor(TailscaleTransition.Disconnecting)
    }

    val glass = glassBgAlpha < 0.999f
    val toggleAccent = when {
        busy -> accent
        on -> Color(0xFFD54B44)
        else -> Color(0xFF66E09A)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0C1712), Color(0xFF070A09)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = if (targetOn) 0.18f else 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.08f, 0f),
                        radius = size.width * 0.62f,
                    )
                )
            }
            // Minimal layout (R36): compact 30 dp header + slimmer 36 dp actions; no dead middle gap and no
            // redundant On/Off chip - the status dot + one-line state already say everything.
            .padding(start = 14.dp, end = 14.dp, top = 11.dp + LocalCardTopInset.current, bottom = 11.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                tsCustom != null -> Brush.linearGradient(
                                    listOf(
                                        tsCustom.copy(alpha = if (targetOn) 0.30f else 0.16f),
                                        tsCustom.copy(alpha = if (targetOn) 0.14f else 0.08f),
                                    )
                                )
                                targetOn -> Brush.linearGradient(listOf(Color(0xFF9FF0B8), Color(0xFF3BB273)))
                                else -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f)))
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (tsOption == "padlock_anim") {
                        // Padlock animates shut on connect and springs open on disconnect.
                        AnimatedPadlock(
                            locked = targetOn,
                            modifier = Modifier.size(17.dp),
                            lockedTint = if (tsCustom != null) glyphTint else if (targetOn) Color(0xFF07130C) else Color.White.copy(alpha = 0.85f),
                            unlockedTint = if (tsCustom != null) tsCustom.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.85f),
                        )
                    } else {
                        Icon(
                            imageVector = slotVectorFor(IconSlot.Tailscale, tsOption, off = !targetOn),
                            contentDescription = null,
                            tint = glyphTint,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (busy) {
                        TailscaleLoadingRing(modifier = Modifier.size(30.dp), color = headerRingColor)
                    }
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Tailscale",
                        style = TextStyle(
                            color = IslandColors.TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(1.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = pending?.let { tailscalePendingLabel(it) }
                                ?: if (on) "VPN conectada" else "VPN desconectada",
                            style = TextStyle(
                                color = if (busy || on) accent else Color.White.copy(alpha = 0.58f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Slim primary action (36 dp): Conectar / Desconectar (or the loading transition label).
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .then(
                            if (glass) {
                                Modifier.glassPill(
                                    interactionSource = primaryInteraction,
                                    accent = toggleAccent,
                                    style = GlassStyle.Primary,
                                    pressedScale = 0.96f,
                                    liftDp = 2f,
                                    shadowElevation = 4.dp,
                                )
                            } else {
                                Modifier
                                    .pressScale(primaryInteraction, pressedScale = 0.96f)
                                    .clip(RoundedCornerShape(50))
                                    .background(toggleAccent)
                            }
                        )
                        .clickable(
                            interactionSource = primaryInteraction,
                            indication = null,
                            enabled = !busy,
                            role = Role.Button,
                            onClick = callbacks.onTailscaleToggle,
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (busy) {
                        TailscaleLoadingRing(modifier = Modifier.size(15.dp), color = ink)
                    } else {
                        Icon(
                            imageVector = if (on) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = pending?.let { tailscalePendingLabel(it) }
                            ?: if (on) "Desconectar" else "Conectar",
                        style = TextStyle(color = ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Quiet secondary action: "Abrir app" as a low-key chip instead of a second big filled button.
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .then(
                            if (glass) {
                                Modifier.glassPill(
                                    interactionSource = openInteraction,
                                    pressedScale = 0.96f,
                                    liftDp = 2f,
                                    shadowElevation = 3.dp,
                                )
                            } else {
                                Modifier
                                    .pressScale(openInteraction, pressedScale = 0.96f)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.07f))
                            }
                        )
                        .clickable(
                            interactionSource = openInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = callbacks.onTailscaleOpen,
                        )
                        .padding(horizontal = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Abrir app",
                        style = TextStyle(color = Color.White.copy(alpha = 0.86f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Music

@Composable
private fun MusicCard(item: MusicItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val accent = LocalCardAccent.current ?: Color(item.accent)
    val accentSecondary = LocalCardAccent.current ?: Color(item.accentSecondary)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF21141A), Color(0xFF0A090C)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accentSecondary.copy(alpha = 0.58f), Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.02f),
                        radius = size.width * 0.85f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.96f, size.height * 0.98f),
                        radius = size.width * 0.62f,
                    )
                )
            }
            .padding(start = 18.dp, end = 18.dp, top = 15.dp + LocalCardTopInset.current, bottom = 15.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtworkThumb(
                    accent = item.accent,
                    accentSecondary = item.accentSecondary,
                    size = 54.dp,
                    radius = 16.dp,
                    artworkId = item.artworkId,
                )
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = TextStyle(
                            color = IslandColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = listOf(item.artist, item.album).filter { it.isNotBlank() }.joinToString(" · "),
                        style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.09f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            WaveSlider(
                progress = item.progress,
                onProgressChange = {},
                onProgressCommit = callbacks.onSeek,
                activeBrush = Brush.horizontalGradient(
                    listOf(accentSecondary.lighten(0.22f), accent.lighten(0.12f), Color.White)
                ),
                active = item.isPlaying,
                interactionEnabled = true,
                amplitudeDp = 3.6f,
                wavelengthDp = 32f,
                height = 32.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatMinSec(item.positionMs), style = TimeText)
                Text("-${formatMinSec((item.durationMs - item.positionMs).coerceAtLeast(0L))}", style = TimeText)
            }

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CardIconButton(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = if (item.isShuffled) "Shuffle on" else "Shuffle off",
                    onClick = callbacks.onShuffleToggle,
                    size = 38.dp,
                    container = if (item.isShuffled) accent.copy(alpha = 0.18f) else Color.Transparent,
                    tint = if (item.isShuffled) accent.lighten(0.25f) else Color.White.copy(alpha = 0.62f),
                    iconSize = 20.dp,
                )
                CardIconButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    onClick = callbacks.onSkipPrevious,
                    size = 42.dp,
                    container = Color.Transparent,
                    iconSize = 26.dp,
                )
                CardIconButton(
                    icon = if (item.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (item.isPlaying) "Pause" else "Play",
                    onClick = callbacks.onTogglePlay,
                    size = 46.dp,
                    container = Color.White,
                    tint = Color(0xFF0A0A0D),
                    iconSize = 26.dp,
                )
                CardIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    onClick = callbacks.onSkipNext,
                    size = 42.dp,
                    container = Color.Transparent,
                    iconSize = 26.dp,
                )
                CardIconButton(
                    icon = if (item.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = when (item.repeatMode) {
                        1 -> "Repeat all"
                        2 -> "Repeat one"
                        else -> "Repeat off"
                    },
                    onClick = callbacks.onRepeatToggle,
                    size = 38.dp,
                    container = if (item.repeatMode != 0) accent.copy(alpha = 0.18f) else Color.Transparent,
                    tint = if (item.repeatMode != 0) accent.lighten(0.25f) else Color.White.copy(alpha = 0.62f),
                    iconSize = 20.dp,
                )
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Charging

@Composable
private fun ChargingCard(item: ChargingItem, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    // Slow decorative hills: 20 fps is visually identical to full refresh and much cheaper.
    val phaseState = rememberThrottledPhase(durationMs = 14_000, fps = 20)
    val animatedPercent by animateFloatAsState(
        targetValue = item.percent / 100f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 180f),
        label = "percent",
    )
    val wattsText = String.format(Locale.US, "%.1f W", item.watts)
    val voltsText = String.format(Locale.US, "%.2f V", item.volts)
    val tempText = String.format(Locale.US, "%.1f °C", item.tempC)
    val minutesText = "${item.minutesToFull} min"

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                // Brushes, colors and the three ridge Paths are allocated once per size (not per frame);
                // the hills animation only rewrites the cached Paths and throttles at 20 fps.
                val baseBrush = Brush.verticalGradient(
                    listOf(Color(0xFF0C1B13), Color(0xFF07120C)).map { it.copy(alpha = it.alpha * glassBgAlpha) },
                )
                val greenGlow = Brush.radialGradient(
                    colors = listOf(Color(0xFF8CE07F).copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.05f),
                    radius = w * 0.62f,
                )
                val amberGlow = Brush.radialGradient(
                    colors = listOf(IslandColors.Amber.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.05f, h * 0.95f),
                    radius = w * 0.5f,
                )
                val backBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2B6A44), Color(0xFF123522)),
                    startY = h * 0.45f,
                    endY = h,
                )
                val midBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF3F8F57), Color(0xFF153A25)),
                    startY = h * 0.58f,
                    endY = h,
                )
                val frontBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF56B36A), Color(0xFF1C4A2E)),
                    startY = h * 0.74f,
                    endY = h,
                )
                val step = 2.dp.toPx()
                val backPath = Path()
                val midPath = Path()
                val frontPath = Path()
                val backAmp = 13.dp.toPx()
                val midAmp = 11.dp.toPx()
                val frontAmp = 8.dp.toPx()
                val speckRadii = FloatArray(5) { (1.5f + (it % 2) * 0.8f).dp.toPx() }
                fun buildHills(path: Path, baseY: Float, amp: Float, wavelength: Float, shift: Float, second: Float) {
                    path.reset()
                    var x = -step
                    path.moveTo(x, baseY + sin(shift) * amp)
                    while (x <= w + step) {
                        x += step
                        val y = baseY +
                            sin(x / wavelength + shift) * amp +
                            sin(x / (wavelength * 0.55f) + shift * 1.6f + 1.3f) * amp * second
                        path.lineTo(x, y)
                    }
                    path.lineTo(w + step, h)
                    path.lineTo(-step, h)
                    path.close()
                }
                onDrawBehind {
                    drawRect(baseBrush)
                    drawRect(greenGlow)
                    drawRect(amberGlow)

                    val phase = phaseState.value
                    val shift = (phase * 2f * PI.toFloat())
                    // Back ridge
                    buildHills(backPath, h * 0.60f, backAmp, w * 0.42f, shift, 0.32f)
                    drawPath(path = backPath, brush = backBrush)
                    // Mid ridge
                    buildHills(midPath, h * 0.72f, midAmp, w * 0.34f, shift * 1.25f + 1.1f, 0.28f)
                    drawPath(path = midPath, brush = midBrush)
                    // Front ridge
                    buildHills(frontPath, h * 0.86f, frontAmp, w * 0.28f, shift * 1.6f + 2.4f, 0.22f)
                    drawPath(path = frontPath, brush = frontBrush)
                    // tiny floating light specks
                    repeat(5) { i ->
                        val t = (phase + i * 0.23f) % 1f
                        val cx = w * (0.12f + i * 0.19f)
                        val cy = h * (0.55f - t * 0.35f)
                        drawCircle(
                            color = Color(0xFFD9FFC4).copy(alpha = (1f - t) * 0.35f),
                            radius = speckRadii[i],
                            center = Offset(cx, cy),
                        )
                    }
                }
            }
            .padding(start = 18.dp, end = 18.dp, top = 15.dp + LocalCardTopInset.current, bottom = 15.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlotIconBubble(
                    slot = IconSlot.Charging,
                    defaultTint = IslandColors.AmberInk,
                    defaultContainer = IslandColors.Amber,
                    defaultGradient = Brush.linearGradient(listOf(Color(0xFFFFE09A), IslandColors.AmberDeep)),
                    size = 34.dp,
                    iconSize = 19.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (item.isCharging) "Charging" else "Not charging",
                        style = TextStyle(color = IslandColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = if (item.isCharging) "Fast charging · ${wattsText}" else "Plug in to charge",
                        style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(IslandColors.MintBright),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Live",
                        style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${item.percent}",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-1.6).sp,
                                fontFeatureSettings = "tnum",
                                lineHeight = 40.sp,
                            ),
                        )
                        Text(
                            text = "%",
                            modifier = Modifier.padding(bottom = 5.dp, start = 1.dp),
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.66f),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .width(154.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedPercent.coerceIn(0.02f, 1f))
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(IslandColors.Amber, IslandColors.MintBright))),
                        )
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val chargeSettings = LocalIslandSettings.current
                        ChargingStat(
                            slotVectorFor(IconSlot.Charging, chargeSettings.iconOptionId(IconSlot.Charging)),
                            wattsText,
                            Modifier.width(86.dp),
                        )
                        ChargingStat(
                            icon = null,
                            text = voltsText,
                            modifier = Modifier.width(78.dp),
                            dotColor = IslandColors.Amber,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChargingStat(Icons.Rounded.DeviceThermostat, tempText, Modifier.width(86.dp))
                        ChargingStat(
                            icon = Icons.Rounded.Timer,
                            text = minutesText,
                            modifier = Modifier.width(78.dp),
                            tint = IslandColors.MintBright,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChargingStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = IslandColors.Amber,
    dotColor: Color? = null,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        } else if (dotColor != null) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor.copy(alpha = 0.85f)))
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = TextStyle(
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------------------------------ Flashlight

@Composable
private fun FlashlightCard(item: FlashlightItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val on = item.isOn
    val brightness = item.brightness.coerceIn(0f, 1f)
    val glow by animateFloatAsState(if (on) 1f else 0f, tween(320), label = "torchGlow")
    val sliderAlpha by animateFloatAsState(if (on) 1f else 0.62f, tween(260), label = "torchSliderAlpha")
    val amplitude by animateFloatAsState(3.0f + brightness * 3.4f, spring(dampingRatio = 0.8f, stiffness = 300f), label = "torchAmplitude")
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF16120C), Color(0xFF070605)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFFFB74D).copy(alpha = 0.20f * glow), Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.98f),
                        radius = size.width * 0.82f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Amber.copy(alpha = 0.10f * glow), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = size.width * 0.45f,
                    )
                )
            }
            .padding(start = 18.dp, end = 18.dp, top = 15.dp + LocalCardTopInset.current, bottom = 15.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Flashlight",
                        style = TextStyle(color = IslandColors.TextPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (on) "${(brightness * 100).roundToInt()}% brightness" else "Off",
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                val glass = glassBgAlpha < 0.999f
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .then(
                            if (glass) {
                                Modifier.glassPill(
                                    interactionSource = interaction,
                                    accent = if (on) Color(0xFFFF8376) else null,
                                    style = if (on) GlassStyle.Primary else GlassStyle.Pill,
                                    active = on,
                                    pressedScale = 0.90f,
                                    liftDp = 2f,
                                    shadowElevation = 4.dp,
                                )
                            } else {
                                Modifier
                                    .pressScale(interaction, pressedScale = 0.88f)
                                    .clip(CircleShape)
                                    .then(
                                        if (on) Modifier.background(Brush.linearGradient(listOf(Color(0xFFFF8376), Color(0xFFE4473F))))
                                        else Modifier.background(Color.White.copy(alpha = 0.10f))
                                    )
                                    .then(if (on) Modifier.border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape) else Modifier)
                            }
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = callbacks.onPowerToggle,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = if (on) "Turn off flashlight" else "Turn on flashlight",
                        tint = if (on) Color.White else Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (item.brightnessAdjustable) {
                WaveSlider(
                    progress = brightness,
                    onProgressChange = callbacks.onBrightness,
                    activeBrush = Brush.horizontalGradient(listOf(Color(0xFFFFE0A6), Color(0xFFFFB25C), Color(0xFFFF8A4C))),
                    active = on,
                    interactionEnabled = on,
                    amplitudeDp = amplitude,
                    wavelengthDp = 34f,
                    height = 34.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = 0.62f + 0.38f * sliderAlpha },
                )
                Spacer(Modifier.height(2.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Dim", style = TextStyle(color = Color.White.copy(alpha = 0.36f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium))
                    Text("Max", style = TextStyle(color = Color.White.copy(alpha = 0.36f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium))
                }
            } else {
                // Flash HAL reports a single strength level (maxStrength = 1): the public API cannot dim the
                // torch, so show an honest note instead of a slider that would do nothing.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (glassBgAlpha < 0.999f) {
                                Modifier.drawBehind {
                                    drawGlassSurface(
                                        rect = Rect(0f, 0f, size.width, size.height),
                                        cornerRadius = size.minDimension / 2f,
                                        style = GlassStyle.Status,
                                    )
                                }
                            } else {
                                Modifier.background(Color.White.copy(alpha = 0.06f))
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Brightness fixed on this phone",
                        style = TextStyle(color = Color.White.copy(alpha = 0.68f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Notification

@Composable
private fun NotificationCard(item: NotificationItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    var replied by remember(item.key) { mutableStateOf(false) }
    val accent = LocalCardAccent.current ?: Color(item.accent)
    val brand = item.brand

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF101512), Color(0xFF070908)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.06f, 0f),
                        radius = size.width * 0.62f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val contactDisplay = LocalIslandSettings.current
                    .messageContactDisplayFor(messageContactKeyForBrand(brand))
                val avatarAccent = if (brand != null) brandTint(brand) else accent
                if (contactDisplay == MessageContactDisplay.Photo) {
                    ContactPhotoAvatar(
                        photoId = item.avatarPhotoId,
                        fallbackText = item.avatarText,
                        accent = avatarAccent,
                        size = 40.dp,
                        fontSize = 16.sp,
                    )
                } else if (brand != null) {
                    BrandAvatarBubble(brand = brand, size = 40.dp)
                } else {
                    AvatarBubble(text = item.avatarText, accent = accent, size = 40.dp, fontSize = 16.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.sender,
                            style = TextStyle(color = IslandColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = item.appLabel,
                            style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = item.timeLabel,
                            style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.message,
                        style = TextStyle(color = Color.White.copy(alpha = 0.86f), fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.actions.isNotEmpty()) {
                    // Real notification: up to two actions. A RemoteInput reply action comes first (primary
                    // mint button) and opens the inline reply surface; the rest are direct intents / Dismiss.
                    item.actions.take(2).forEachIndexed { index, action ->
                        if (index > 0) Spacer(Modifier.width(8.dp))
                        val primary = index == 0
                        NotificationPillButton(
                            label = action.label,
                            container = if (primary) IslandColors.MintBright else Color.White.copy(alpha = 0.09f),
                            content = if (primary) IslandColors.MintInk else Color.White.copy(alpha = 0.90f),
                            onClick = {
                                if (action.isReply) callbacks.onNotificationReplyAction(action.id)
                                else callbacks.onNotificationAction(action.id)
                            },
                        )
                    }
                } else AnimatedContent(
                    targetState = replied,
                    transitionSpec = {
                        (fadeIn(tween(190)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f))) togetherWith
                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.96f))
                    },
                    label = "replyState",
                ) { sent ->
                    if (!sent) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NotificationPillButton(
                                label = "Responder",
                                container = IslandColors.MintBright,
                                content = IslandColors.MintInk,
                                onClick = {
                                    replied = true
                                    callbacks.onNotificationReply()
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            NotificationPillButton(
                                label = "Marcar como leída",
                                container = Color.White.copy(alpha = 0.09f),
                                content = Color.White.copy(alpha = 0.90f),
                                onClick = callbacks.onNotificationRead,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(IslandColors.Mint.copy(alpha = 0.18f))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = IslandColors.MintBright, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Respuesta enviada",
                                style = TextStyle(color = IslandColors.MintBright, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPillButton(
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val glass = LocalCardGlassAlpha.current < 0.999f
    val primary = container.alpha > 0.90f
    val modifier = if (glass) {
        Modifier.glassPill(
            interactionSource = interaction,
            accent = LocalIslandPalette.current.primary,
            style = if (primary) GlassStyle.Primary else GlassStyle.Pill,
            pressedScale = 0.94f,
            liftDp = 2f,
            shadowElevation = 4.dp,
        )
    } else {
        Modifier
            .pressScale(interaction, pressedScale = 0.94f)
            .clip(RoundedCornerShape(50))
            .background(container)
    }
    Box(
        modifier = modifier
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = TextStyle(color = content, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold))
    }
}

// ------------------------------------------------------------------------------------------------ Recording

@Composable
private fun RecordingCard(item: RecordingItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val paused = item.isPaused
    val pulsePhase = rememberThrottledPhase(durationMs = 1_360, fps = 30)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1B0E11), Color(0xFF090607)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Red.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.92f, 0f),
                        radius = size.width * 0.55f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(IslandColors.Red.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .graphicsLayer {
                                val pulse = 0.55f + 0.45f * (1f - kotlin.math.abs(pulsePhase.value * 2f - 1f))
                                alpha = if (paused) 0.35f else pulse
                                val s = if (paused) 0.82f else 0.86f + pulse * 0.14f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(IslandColors.Red),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (paused) "Recording paused" else "Recording",
                        style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = formatTimer(item.elapsedMs),
                        style = TextStyle(
                            color = IslandColors.TextPrimary,
                            fontSize = 29.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            letterSpacing = (-0.6).sp,
                            lineHeight = 32.sp,
                        ),
                    )
                }
                CardIconButton(
                    icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (paused) "Resume recording" else "Pause recording",
                    onClick = callbacks.onToggleRecording,
                    size = 38.dp,
                    container = Color.White.copy(alpha = 0.10f),
                    iconSize = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                CardIconButton(
                    icon = Icons.Rounded.Stop,
                    contentDescription = "Stop recording",
                    onClick = callbacks.onStopRecording,
                    size = 42.dp,
                    container = Color.White,
                    tint = Color(0xFF0A0A0D),
                    iconSize = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                CardIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close card",
                    onClick = callbacks.onDismissCard,
                    size = 34.dp,
                    container = Color.White.copy(alpha = 0.08f),
                    iconSize = 16.dp,
                )
            }
            Spacer(Modifier.weight(1f))
            LiveWaveform(
                active = !paused,
                modifier = Modifier.fillMaxWidth().height(28.dp),
                colors = listOf(Color(0xFFFF4D5E), Color(0xFFFF7A6A), Color(0xFFFFB16B)),
            )
        }
    }
}

@Composable
private fun LiveWaveform(
    active: Boolean,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(Color(0xFFFF4D5E), Color(0xFFFFB16B)),
) {
    val phaseState = if (active) {
        rememberThrottledPhase(durationMs = 1_200, fps = 30)
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.42f) }
    }

    Canvas(modifier) {
        val phase = phaseState.value
        val barWidth = 2.6.dp.toPx()
        val gap = 2.6.dp.toPx()
        val unit = barWidth + gap
        val count = (size.width / unit).toInt().coerceAtLeast(1)
        val centerY = size.height / 2f
        val maxHalf = size.height * 0.46f
        for (i in 0 until count) {
            val x = i * unit + barWidth / 2f
            val t = i * 0.67f
            val envelope = sin((i.toFloat() / (count - 1).coerceAtLeast(1)) * PI.toFloat()).coerceAtLeast(0.12f)
            val base = if (active) {
                val a = sin(t + phase * 2f * PI.toFloat() * 2f)
                val b = sin(t * 0.43f - phase * 2f * PI.toFloat() * 3f + 1.4f)
                val c = sin(t * 1.9f + 0.8f)
                (0.42f + 0.34f * a + 0.2f * b + 0.12f * c).coerceIn(0.10f, 1f)
            } else {
                (0.5f + 0.35f * sin(t * 1.3f + 0.6f) * abs(sin(t * 0.31f + 0.2f))).coerceIn(0.18f, 0.85f)
            }
            val half = (base * envelope).coerceAtLeast(0.08f) * maxHalf
            val fraction = i.toFloat() / count
            val color = if (fraction < 0.5f) {
                lerpColor(colors.first(), colors.getOrElse(1) { colors.last() }, fraction * 2f)
            } else {
                lerpColor(colors.getOrElse(1) { colors.last() }, colors.last(), (fraction - 0.5f) * 2f)
            }
            drawRoundRect(
                color = color.copy(alpha = if (active) 0.95f else 0.45f),
                topLeft = Offset(x - barWidth / 2f, centerY - half),
                size = Size(barWidth, half * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)

// ------------------------------------------------------------------------------------------------ Timer

@Composable
private fun TimerCard(item: TimerItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val progress = item.progress
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 160f),
        label = "timerProgress",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1426), Color(0xFF070A14)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Blue.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.10f, 0f),
                        radius = size.width * 0.62f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Mint.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.94f, size.height * 0.95f),
                        radius = size.width * 0.5f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(IslandColors.Blue, IslandColors.Sky, IslandColors.Mint, IslandColors.Blue),
                                center = center,
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                    SlotIcon(
                        slot = IconSlot.Timer,
                        defaultTint = if (item.isRunning) Color.White.copy(alpha = 0.9f) else IslandColors.Amber,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (item.isRunning) "Focus session" else "Paused",
                        style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatTimer(item.remainingMs),
                        style = TextStyle(
                            color = IslandColors.TextPrimary,
                            fontSize = 29.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            letterSpacing = (-0.6).sp,
                            lineHeight = 32.sp,
                        ),
                    )
                }
                CardIconButton(
                    icon = if (item.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (item.isRunning) "Pause timer" else "Resume timer",
                    onClick = callbacks.onToggleTimer,
                    size = 38.dp,
                    container = Color.White.copy(alpha = 0.10f),
                    iconSize = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                CardIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Reset timer",
                    onClick = callbacks.onResetTimer,
                    size = 36.dp,
                    container = Color.White.copy(alpha = 0.08f),
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                CardIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close card",
                    onClick = callbacks.onDismissCard,
                    size = 34.dp,
                    container = Color.White.copy(alpha = 0.08f),
                    iconSize = 16.dp,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${formatTimer(item.totalMs)} total",
                    style = TextStyle(color = Color.White.copy(alpha = 0.48f), fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "${(progress * 100).roundToInt()}% elapsed",
                    style = TextStyle(color = Color.White.copy(alpha = 0.48f), fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(IslandColors.Blue, IslandColors.Sky, IslandColors.Mint))),
                )
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Stopwatch

@Composable
private fun StopwatchCard(item: StopwatchItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    // One-minute sweep ring: gives motion while running without inventing a total duration.
    val progress = ((item.elapsedMs % 60_000L).coerceAtLeast(0L)) / 60_000f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 160f),
        label = "stopwatchProgress",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1726), Color(0xFF070A14)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Blue.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.10f, 0f),
                        radius = size.width * 0.62f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Violet.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.94f, size.height * 0.95f),
                        radius = size.width * 0.5f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                        if (item.isRunning) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(IslandColors.Blue, IslandColors.Sky, IslandColors.Mint, IslandColors.Blue),
                                    center = center,
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress.coerceIn(0f, 1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round),
                            )
                        }
                    }
                    SlotIcon(
                        slot = IconSlot.Timer,
                        defaultTint = if (item.isRunning) Color.White.copy(alpha = 0.9f) else IslandColors.Amber,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (item.isRunning) "Cronómetro" else "Pausado",
                        style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatTimer(item.elapsedMs),
                        style = TextStyle(
                            color = IslandColors.TextPrimary,
                            fontSize = 29.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            letterSpacing = (-0.6).sp,
                            lineHeight = 32.sp,
                        ),
                    )
                }
                CardIconButton(
                    icon = if (item.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (item.isRunning) "Pause stopwatch" else "Resume stopwatch",
                    onClick = callbacks.onToggleStopwatch,
                    size = 38.dp,
                    container = Color.White.copy(alpha = 0.10f),
                    iconSize = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                CardIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Reset stopwatch",
                    onClick = callbacks.onResetStopwatch,
                    size = 36.dp,
                    container = Color.White.copy(alpha = 0.08f),
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                CardIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close card",
                    onClick = callbacks.onDismissCard,
                    size = 34.dp,
                    container = Color.White.copy(alpha = 0.08f),
                    iconSize = 16.dp,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Tiempo transcurrido",
                    style = TextStyle(color = Color.White.copy(alpha = 0.48f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                )
                Text(
                    text = if (item.isRunning) "En marcha" else "En pausa",
                    style = TextStyle(color = Color.White.copy(alpha = 0.48f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(if (item.isRunning) animatedProgress.coerceIn(0.02f, 1f) else 0.02f)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(IslandColors.Blue, IslandColors.Sky, IslandColors.Mint))),
                )
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Quick controls

private data class QuickControl(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
)

private val QUICK_CONTROLS = listOf(
    QuickControl("wifi", "Wi-Fi", Icons.Rounded.Wifi, IslandColors.Mint),
    QuickControl("bluetooth", "Bluetooth", Icons.Rounded.Bluetooth, IslandColors.Blue),
    QuickControl("flashlight", "Torch", Icons.Rounded.FlashlightOn, IslandColors.Amber),
    QuickControl("dnd", "DND", Icons.Rounded.DoNotDisturbOn, IslandColors.Coral),
    QuickControl("airplane", "Airplane", Icons.Rounded.AirplanemodeActive, IslandColors.Violet),
    QuickControl("dark", "Dark", Icons.Rounded.DarkMode, IslandColors.Pink),
)

/** Icon slot that styles a quick-control tile, or null for tiles that stay as designed. */
private fun quickControlSlot(id: String): IconSlot? = when (id) {
    "wifi" -> IconSlot.Wifi
    "bluetooth" -> IconSlot.Bluetooth
    "flashlight" -> IconSlot.Flashlight
    "dnd" -> IconSlot.Dnd
    "airplane" -> IconSlot.Airplane
    else -> null
}

@Composable
private fun QuickControlsCard(item: QuickControlsItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val activeCount = QUICK_CONTROLS.count { it.id in item.activeToggles }
    // Resolve the customizable tiles with the user's icon glyph + colour (Dark stays as designed).
    val qcSettings = LocalIslandSettings.current
    val controls = QUICK_CONTROLS.map { control ->
        val slot = quickControlSlot(control.id) ?: return@map control
        control.copy(
            icon = slotVectorFor(slot, qcSettings.iconOptionId(slot)),
            accent = qcSettings.iconColorOption(slot).argb?.let { Color(it) } ?: control.accent,
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF11131B), Color(0xFF06070B)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Mint.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = size.width * 0.58f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Violet.copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(size.width, size.height),
                        radius = size.width * 0.62f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Quick controls",
                        style = TextStyle(color = IslandColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
                    )
                    Text(
                        text = "Tap a tile to toggle",
                        style = TextStyle(color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    )
                }
                val glass = glassBgAlpha < 0.999f
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (glass) {
                                Modifier.drawBehind {
                                    drawGlassSurface(
                                        rect = Rect(0f, 0f, size.width, size.height),
                                        cornerRadius = size.minDimension / 2f,
                                        style = GlassStyle.Status,
                                        active = true,
                                    )
                                }
                            } else {
                                Modifier.background(Color.White.copy(alpha = 0.09f))
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (glass) 12.dp else 6.dp)
                            .then(
                                if (glass) {
                                    Modifier.drawBehind {
                                        drawGlassGlowDot(center = center, radius = 2.4.dp.toPx(), color = IslandColors.MintBright)
                                    }
                                } else {
                                    Modifier.clip(CircleShape).background(IslandColors.MintBright)
                                }
                            ),
                    )
                    Spacer(Modifier.width(if (glass) 1.dp else 5.dp))
                    Text(
                        text = "$activeCount active",
                        style = TextStyle(color = Color.White.copy(alpha = 0.86f), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            for (row in 0..1) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (column in 0..2) {
                        val control = controls[row * 3 + column]
                        QuickControlTile(
                            control = control,
                            active = control.id in item.activeToggles,
                            onClick = { callbacks.onQuickAction(control.id) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
                if (row == 0) Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun QuickControlTile(
    control: QuickControl,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val glass = LocalCardGlassAlpha.current < 0.999f
    Column(
        modifier = modifier
            .then(
                if (glass) {
                    Modifier.glassCard(
                        cornerDp = 18.dp,
                        accent = if (active) control.accent else null,
                        active = active,
                        style = GlassStyle.Pill,
                        shadowElevation = 0.dp,
                    )
                } else {
                    Modifier
                        .pressScale(interaction, pressedScale = 0.93f)
                        .clip(RoundedCornerShape(18.dp))
                }
            )
            .clickable(interactionSource = interaction, indication = null, role = Role.Checkbox, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .then(
                    when {
                        active -> Modifier
                            .background(Brush.linearGradient(listOf(control.accent.lighten(0.18f), control.accent)))
                            .border(1.dp, Color.White.copy(alpha = if (glass) 0.40f else 0.26f), CircleShape)
                        glass -> Modifier.glassCard(cornerDp = 21.dp, style = GlassStyle.Pill, shadowElevation = 0.dp)
                        else -> Modifier.background(Color.White.copy(alpha = 0.08f))
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = control.icon,
                contentDescription = null,
                tint = if (active) Color(0xFF0F1015) else Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = control.label,
            style = TextStyle(
                color = if (active) Color.White else Color.White.copy(alpha = 0.62f),
                fontSize = 10.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------------------------------ Volume

@Composable
private fun VolumeCard(item: VolumeItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val level = item.level.coerceIn(0f, 1f)
    val muted = item.muted || level <= 0.001f
    val amplitude by animateFloatAsState(
        targetValue = if (muted) 2.0f else 2.2f + level * 3.0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "volumeAmplitude",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF111324), Color(0xFF07070F)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Sky.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.08f, 0f),
                        radius = size.width * 0.72f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Violet.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.96f, size.height),
                        radius = size.width * 0.55f,
                    )
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 13.dp + LocalCardTopInset.current, bottom = 13.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlotIconBubble(
                    slot = IconSlot.Volume,
                    defaultTint = if (muted) Color.White.copy(alpha = 0.75f) else Color(0xFF0B0D12),
                    defaultContainer = IslandColors.Sky,
                    defaultGradient = if (muted) null else Brush.linearGradient(listOf(IslandColors.Sky, IslandColors.Violet)),
                    size = 34.dp,
                    iconSize = 18.dp,
                    vector = if (muted) Icons.Rounded.VolumeOff else null,
                    off = muted,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Volume",
                        style = TextStyle(color = IslandColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "${item.outputLabel} · Media",
                        style = TextStyle(color = Color.White.copy(alpha = 0.58f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (muted) "Muted" else "${(level * 100).roundToInt()}%",
                    style = TextStyle(
                        color = if (muted) IslandColors.Amber else Color.White,
                        fontSize = if (muted) 18.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        letterSpacing = (-0.4).sp,
                    ),
                )
            }

            Spacer(Modifier.weight(1f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                CardIconButton(
                    icon = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = if (muted) "Unmute" else "Mute",
                    onClick = callbacks.onVolumeMuteToggle,
                    size = 38.dp,
                    container = if (muted) IslandColors.Amber.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.10f),
                    tint = if (muted) Color(0xFFFFD38C) else Color.White,
                    iconSize = 19.dp,
                )
                Spacer(Modifier.width(10.dp))
                WaveSlider(
                    progress = if (muted) 0f else level,
                    onProgressChange = callbacks.onVolumeChange,
                    activeBrush = Brush.horizontalGradient(listOf(IslandColors.Sky, IslandColors.Violet.lighten(0.12f))),
                    active = !muted,
                    interactionEnabled = true,
                    amplitudeDp = amplitude,
                    wavelengthDp = 28f,
                    height = 34.dp,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(1.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Silent", style = TextStyle(color = Color.White.copy(alpha = 0.36f), fontSize = 10.sp, fontWeight = FontWeight.Medium))
                Text("Loud", style = TextStyle(color = Color.White.copy(alpha = 0.36f), fontSize = 10.sp, fontWeight = FontWeight.Medium))
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Transfer

@Composable
private fun TransferCard(item: TransferItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val progress = item.safeProgress
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 180f),
        label = "transferProgress",
    )
    val complete = item.isComplete
    val title = when {
        complete -> "Download complete"
        item.paused -> "Paused"
        else -> "Downloading"
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0C1714), Color(0xFF060B09)).map { it.copy(alpha = it.alpha * glassBgAlpha) }))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Mint.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = size.width * 0.62f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(IslandColors.Sky.copy(alpha = 0.10f), Color.Transparent),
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
                    slot = IconSlot.Transfer,
                    defaultTint = IslandColors.MintInk,
                    defaultContainer = IslandColors.Mint,
                    defaultGradient = Brush.linearGradient(listOf(IslandColors.MintBright, IslandColors.MintDeep)),
                    size = 38.dp,
                    iconSize = 20.dp,
                    vector = if (complete) Icons.Rounded.Check else null,
                )
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = TextStyle(color = IslandColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                    Text(
                        text = "${item.appLabel} · ${item.fileName}",
                        style = TextStyle(color = Color.White.copy(alpha = 0.58f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!complete) {
                    CardIconButton(
                        icon = if (item.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (item.paused) "Resume download" else "Pause download",
                        onClick = callbacks.onTransferTogglePause,
                        size = 38.dp,
                        container = Color.White.copy(alpha = 0.10f),
                        iconSize = 20.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                CardIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Cancel download",
                    onClick = callbacks.onTransferCancel,
                    size = 34.dp,
                    container = Color.White.copy(alpha = 0.08f),
                    iconSize = 16.dp,
                )
            }

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${(progress * 100).roundToInt()}%",
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        letterSpacing = (-0.6).sp,
                        lineHeight = 28.sp,
                    ),
                )
                Text(
                    text = "${item.speedLabel} · ${item.etaLabel}",
                    modifier = Modifier.padding(bottom = 3.dp),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                        .graphicsLayer { alpha = if (item.paused && !complete) 0.55f else 1f }
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(IslandColors.Mint, IslandColors.Sky, IslandColors.Violet.lighten(0.12f)))),
                )
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Idle

@Composable
private fun IdleCard(item: IdleItem, callbacks: IslandCallbacks, modifier: Modifier = Modifier) {
    val glassBgAlpha = LocalCardGlassAlpha.current
    val settings = com.floatingisland.app.ui.theme.LocalIslandSettings.current
    val style = item.widgetStyle ?: settings.idleWidget
    val hasWeather = item.hasWeatherFor(settings)
    val showWeather = hasWeather && style != IdleWidgetStyle.Clock
    // A Weather-only card without real weather gracefully falls back to the clock.
    val showClock = style != IdleWidgetStyle.Weather || !hasWeather
    val tone = if (hasWeather) WeatherKit.toneFor(item.condition) else WeatherTone.Cloudy
    // Night uses the provider's is_day flag when present (Open-Meteo) or the real 24 h clock shown by
    // the pill; the daytime landscape and palette stay exactly as before.
    val night = showWeather && WeatherKit.isNight(item.time, item.isDay)
    val palette = if (showWeather) {
        idlePalette(tone, night)
    } else {
        idlePalette(WeatherTone.Cloudy, false).copy(cloudAlpha = 0f, halo = Color.Transparent)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                drawRect(
                    Brush.linearGradient(
                        colors = palette.gradient.map { it.copy(alpha = it.alpha * glassBgAlpha) },
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    )
                )
                if (showWeather) {
                val haloCenter = Offset(w * 0.83f, h * 0.30f)
                if (night) {
                    // Nocturnal landscape: moon glow, crescent moon, horizon mist and a quiet star field.
                    val moonCenter = Offset(w * 0.82f, h * 0.29f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.halo.copy(alpha = 0.44f),
                                palette.halo.copy(alpha = 0.10f),
                                Color.Transparent,
                            ),
                            center = moonCenter,
                            radius = w * 0.46f,
                        ),
                        radius = w * 0.46f,
                        center = moonCenter,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, palette.halo.copy(alpha = 0.10f), Color.Transparent),
                            startY = h * 0.46f,
                            endY = h * 0.86f,
                        ),
                        topLeft = Offset(0f, h * 0.46f),
                        size = Size(w, h * 0.40f),
                    )
                    // Deterministic stars (no per-frame randomness; goldens stay stable).
                    for (i in 0 until 30) {
                        val sx = w * (((i * 37 + 13) % 97) / 100f)
                        val sy = h * (0.06f + ((i * 53 + 7) % 61) / 100f * 0.66f)
                        val dx = sx - moonCenter.x
                        val dy = sy - moonCenter.y
                        if (dx * dx + dy * dy < (w * 0.17f) * (w * 0.17f)) continue
                        val radius = (0.55f + (i % 4) * 0.28f).dp.toPx()
                        val alpha = 0.24f + (i % 5) * 0.10f
                        val starColor = if (i % 6 == 0) palette.halo.copy(alpha = alpha) else Color.White.copy(alpha = alpha)
                        drawCircle(starColor, radius = radius, center = Offset(sx, sy))
                        if (i % 9 == 0) {
                            val arm = radius * 3.2f
                            val glint = starColor.copy(alpha = alpha * 0.7f)
                            drawLine(glint, Offset(sx - arm, sy), Offset(sx + arm, sy), 0.8.dp.toPx(), StrokeCap.Round)
                            drawLine(glint, Offset(sx, sy - arm), Offset(sx, sy + arm), 0.8.dp.toPx(), StrokeCap.Round)
                        }
                    }
                    // Crescent moon: outer disc minus an offset disc.
                    val moonR = 18.dp.toPx()
                    val outer = Path().apply {
                        addOval(Rect(moonCenter.x - moonR, moonCenter.y - moonR, moonCenter.x + moonR, moonCenter.y + moonR))
                    }
                    val biteCx = moonCenter.x - 8.dp.toPx()
                    val biteCy = moonCenter.y - 5.dp.toPx()
                    val biteR = 16.dp.toPx()
                    val bite = Path().apply {
                        addOval(Rect(biteCx - biteR, biteCy - biteR, biteCx + biteR, biteCy + biteR))
                    }
                    val crescent = Path().apply { op(outer, bite, PathOperation.Difference) }
                    drawPath(crescent, color = palette.halo.copy(alpha = 0.96f))
                } else if (tone == WeatherTone.Sunny || tone == WeatherTone.PartlyCloudy) {
                    // warm sun halo + disc placed below the top pills
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.halo.copy(alpha = 0.85f), palette.halo.copy(alpha = 0f)),
                            center = haloCenter,
                            radius = w * 0.44f,
                        ),
                        radius = w * 0.44f,
                        center = haloCenter,
                    )
                    drawCircle(
                        color = palette.halo,
                        radius = if (tone == WeatherTone.Sunny) 20.dp.toPx() else 17.dp.toPx(),
                        center = haloCenter,
                        alpha = 0.95f,
                    )
                } else {
                    // soft atmospheric glow for overcast / rain / storm / snow / fog
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.halo.copy(alpha = 0.30f), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.06f),
                            radius = w * 0.58f,
                        ),
                        radius = w * 0.58f,
                        center = Offset(w * 0.85f, h * 0.06f),
                    )
                }
                if (palette.cloudAlpha > 0f) {
                    val cloud = Color.White.copy(alpha = palette.cloudAlpha)
                    val cx = w * 0.84f
                    val cy = h * 0.25f
                    val r = w * 0.07f
                    drawCircle(cloud, r * 1.15f, Offset(cx - r * 1.15f, cy + r * 0.25f))
                    drawCircle(cloud, r * 1.50f, Offset(cx, cy))
                    drawCircle(cloud, r * 1.05f, Offset(cx + r * 1.35f, cy + r * 0.30f))
                    drawRoundRect(
                        color = cloud,
                        topLeft = Offset(cx - r * 2.10f, cy + r * 0.25f),
                        size = Size(r * 4.55f, r * 1.05f),
                        cornerRadius = CornerRadius(r * 0.52f, r * 0.52f),
                    )
                }
                when (tone) {
                    WeatherTone.Rain, WeatherTone.Storm -> {
                        val rain = Color(0xFFBFE1FF).copy(alpha = 0.36f)
                        val sw = 2.dp.toPx()
                        val baseY = h * 0.37f
                        for (i in 0 until 7) {
                            val x = w * (0.58f + i * 0.058f)
                            val y = baseY + (i % 3) * 6.dp.toPx()
                            drawLine(rain, Offset(x, y), Offset(x - 4.dp.toPx(), y + 13.dp.toPx()), sw, StrokeCap.Round)
                        }
                    }
                    WeatherTone.Snow -> {
                        val flake = Color.White.copy(alpha = 0.62f)
                        for (i in 0 until 9) {
                            val x = w * (0.54f + ((i * 47) % 41) / 100f)
                            val y = h * (0.30f + ((i * 37) % 23) / 100f)
                            drawCircle(flake, radius = (1.4f + (i % 3) * 0.5f).dp.toPx(), center = Offset(x, y))
                        }
                    }
                    WeatherTone.Fog -> {
                        val band = Color.White.copy(alpha = 0.10f)
                        for (i in 0 until 3) {
                            drawRoundRect(
                                color = band,
                                topLeft = Offset(w * (0.52f + i * 0.03f), h * (0.26f + i * 0.055f)),
                                size = Size(w * 0.42f, 5.dp.toPx()),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            )
                        }
                    }
                    else -> Unit
                }
                }
                // distant ridge silhouettes
                val step = 2.dp.toPx()
                fun ridge(baseY: Float, amp: Float, wavelength: Float, shift: Float): Path {
                    val path = Path()
                    var x = -step
                    path.moveTo(x, baseY + sin(shift) * amp)
                    while (x <= w + step) {
                        x += step
                        val y = baseY + sin(x / wavelength + shift) * amp + sin(x / (wavelength * 0.5f) + shift * 1.4f) * amp * 0.3f
                        path.lineTo(x, y)
                    }
                    path.lineTo(w + step, h)
                    path.lineTo(-step, h)
                    path.close()
                    return path
                }
                drawPath(
                    path = ridge(h * 0.80f, 14.dp.toPx(), w * 0.36f, 0.8f),
                    color = if (night) Color(0xFF050A1C).copy(alpha = 0.80f) else Color(0xFF0D1233).copy(alpha = 0.50f),
                )
                drawPath(
                    path = ridge(h * 0.91f, 10.dp.toPx(), w * 0.26f, 2.1f),
                    color = if (night) Color(0xFF02050E).copy(alpha = 0.94f) else Color(0xFF080B24).copy(alpha = 0.72f),
                )
            }
            .padding(start = 20.dp, end = 20.dp, top = 18.dp + LocalCardTopInset.current, bottom = 18.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (showWeather) {
                    WeatherChip(item = item, tone = tone, night = night, showOpenHint = showClock, onClick = callbacks.onOpenWeather)
                } else {
                    Spacer(Modifier.weight(1f))
                }
                IdlePill(text = item.date)
            }

            Spacer(Modifier.weight(1f))

            if (showClock) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = item.time,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 60.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2.2).sp,
                            lineHeight = 62.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Spacer(Modifier.weight(1f))
                    if (showWeather) {
                        WeatherRange(highC = item.highC, lowC = item.lowC, modifier = Modifier.padding(bottom = 8.dp))
                    }
                }
                Spacer(Modifier.height(1.dp))
                val subtitle = buildString {
                    append(item.greeting)
                    if (showWeather && item.weatherLocation.isNotBlank()) append(" · ${item.weatherLocation}")
                }
                Text(
                    text = subtitle,
                    style = TextStyle(color = Color.White.copy(alpha = 0.74f), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${item.temperatureC}°",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2.0).sp,
                            lineHeight = 66.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
                        Text(
                            text = item.condition,
                            style = TextStyle(color = Color.White.copy(alpha = 0.92f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Sensación ${item.feelsLikeC ?: item.temperatureC}°",
                            style = TextStyle(color = Color.White.copy(alpha = 0.66f), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                    WeatherRange(
                        highC = item.highC,
                        lowC = item.lowC,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                Spacer(Modifier.height(1.dp))
                val subtitle = listOfNotNull(
                    item.weatherLocation.takeIf { it.isNotBlank() },
                    item.weatherSource?.takeIf { it.isNotBlank() }?.let { "vía $it" },
                ).joinToString(" · ")
                Text(
                    text = subtitle.ifBlank { item.greeting },
                    style = TextStyle(color = Color.White.copy(alpha = 0.74f), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (showWeather) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IdleStat(
                        label = "Índice UV",
                        value = item.uvIndex?.let { idx -> "$idx · ${item.uvLabel ?: WeatherKit.uvLabel(idx)}" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    IdleStat(
                        label = "Viento",
                        value = item.windKmh?.let { "$it km/h" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    IdleStat(
                        label = "Humedad",
                        value = item.humidityPercent?.let { "$it%" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherChip(item: IdleItem, tone: WeatherTone, night: Boolean, showOpenHint: Boolean, onClick: () -> Unit) {
    val palette = idlePalette(tone, night)
    val glass = LocalCardGlassAlpha.current < 0.999f
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (glass) {
                    Modifier.drawBehind {
                        drawGlassSurface(
                            rect = Rect(0f, 0f, size.width, size.height),
                            cornerRadius = size.minDimension / 2f,
                            style = GlassStyle.Pill,
                        )
                    }
                } else {
                    Modifier
                        .background(Color(0xFF0B1020).copy(alpha = 0.28f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Without an explicit choice the weather chip keeps its condition-aware glyph (sun, cloud, rain…);
        // picking any option in the "Clima en reposo" slot forces that glyph everywhere.
        if (LocalIslandSettings.current.iconChoices[IconSlot.IdleWeather] == null) {
            Icon(
                imageVector = weatherIcon(tone, night),
                contentDescription = null,
                tint = palette.glyphTint,
                modifier = Modifier.size(14.dp),
            )
        } else {
            SlotIcon(
                slot = IconSlot.IdleWeather,
                defaultTint = palette.glyphTint,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = "${item.temperatureC}° ${item.condition}",
            style = TextStyle(color = Color.White.copy(alpha = 0.94f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showOpenHint) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Abrir app del tiempo",
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

@Composable
private fun IdlePill(text: String) {
    val glass = LocalCardGlassAlpha.current < 0.999f
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (glass) {
                    Modifier.drawBehind {
                        drawGlassSurface(
                            rect = Rect(0f, 0f, size.width, size.height),
                            cornerRadius = size.minDimension / 2f,
                            style = GlassStyle.Status,
                        )
                    }
                } else {
                    Modifier
                        .background(Color(0xFF0B1020).copy(alpha = 0.28f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                }
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(color = Color.White.copy(alpha = 0.90f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

@Composable
private fun WeatherRange(highC: Int?, lowC: Int?, modifier: Modifier = Modifier) {
    if (highC == null && lowC == null) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        highC?.let { WeatherRangeItem("H", it) }
        lowC?.let { WeatherRangeItem("L", it) }
    }
}

@Composable
private fun WeatherRangeItem(label: String, value: Int) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = label,
            style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = "$value°",
            style = TextStyle(
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

private data class IdlePalette(
    val gradient: List<Color>,
    val halo: Color,
    val glyphTint: Color,
    val cloudAlpha: Float,
)

private fun idlePalette(tone: WeatherTone, night: Boolean = false): IdlePalette {
    if (night) {
        // Deep-blue night sky, pale moonlight halo and cooler, darker atmospheric tones per condition.
        return when (tone) {
            WeatherTone.Sunny -> IdlePalette(
                gradient = listOf(Color(0xFF050817), Color(0xFF0B1430), Color(0xFF14274D), Color(0xFF243C66)),
                halo = Color(0xFFE9EFFF),
                glyphTint = Color(0xFFDCE6FF),
                cloudAlpha = 0f,
            )
            WeatherTone.PartlyCloudy -> IdlePalette(
                gradient = listOf(Color(0xFF060A1C), Color(0xFF0E1834), Color(0xFF192B52), Color(0xFF31496F)),
                halo = Color(0xFFDCE7FF),
                glyphTint = Color(0xFFD3DFFF),
                cloudAlpha = 0.10f,
            )
            WeatherTone.Cloudy -> IdlePalette(
                gradient = listOf(Color(0xFF080D1B), Color(0xFF121D31), Color(0xFF1E2D47), Color(0xFF32445D)),
                halo = Color(0xFFBFD1EC),
                glyphTint = Color(0xFFC9D8F0),
                cloudAlpha = 0.14f,
            )
            WeatherTone.Rain -> IdlePalette(
                gradient = listOf(Color(0xFF040812), Color(0xFF0A1526), Color(0xFF12263B), Color(0xFF1E3A53)),
                halo = Color(0xFF8FB8E2),
                glyphTint = Color(0xFFA7D2FF),
                cloudAlpha = 0.16f,
            )
            WeatherTone.Storm -> IdlePalette(
                gradient = listOf(Color(0xFF080515), Color(0xFF160F2A), Color(0xFF261B44), Color(0xFF3A2B5C)),
                halo = Color(0xFFB8A7FF),
                glyphTint = Color(0xFFC7B8FF),
                cloudAlpha = 0.14f,
            )
            WeatherTone.Snow -> IdlePalette(
                gradient = listOf(Color(0xFF07101F), Color(0xFF132642), Color(0xFF254062), Color(0xFF426285)),
                halo = Color(0xFFE2EDFF),
                glyphTint = Color(0xFFE8F2FF),
                cloudAlpha = 0.16f,
            )
            WeatherTone.Fog -> IdlePalette(
                gradient = listOf(Color(0xFF0B1019), Color(0xFF182231), Color(0xFF283444), Color(0xFF415064)),
                halo = Color(0xFFC2D0E2),
                glyphTint = Color(0xFFD3DFEE),
                cloudAlpha = 0.10f,
            )
        }
    }
    return when (tone) {
    WeatherTone.Sunny -> IdlePalette(
        gradient = listOf(Color(0xFF1B2566), Color(0xFF3A3185), Color(0xFF7C4A80), Color(0xFFD27A6D)),
        halo = Color(0xFFFFE7C2),
        glyphTint = Color(0xFFFFD27D),
        cloudAlpha = 0f,
    )
    WeatherTone.PartlyCloudy -> IdlePalette(
        gradient = listOf(Color(0xFF1D2B5C), Color(0xFF3C4884), Color(0xFF7C6494), Color(0xFFD48E72)),
        halo = Color(0xFFFFE2BE),
        glyphTint = Color(0xFFFFD27D),
        cloudAlpha = 0.14f,
    )
    WeatherTone.Cloudy -> IdlePalette(
        gradient = listOf(Color(0xFF1A2438), Color(0xFF33455F), Color(0xFF5B6C82), Color(0xFF93A2B2)),
        halo = Color(0xFFD8E4F2),
        glyphTint = Color(0xFFDCE8F4),
        cloudAlpha = 0.20f,
    )
    WeatherTone.Rain -> IdlePalette(
        gradient = listOf(Color(0xFF0C1929), Color(0xFF19324B), Color(0xFF2A4C69), Color(0xFF4A708B)),
        halo = Color(0xFFB6D8F0),
        glyphTint = Color(0xFF9FD4FF),
        cloudAlpha = 0.20f,
    )
    WeatherTone.Storm -> IdlePalette(
        gradient = listOf(Color(0xFF130F24), Color(0xFF281D49), Color(0xFF443067), Color(0xFF6A4A86)),
        halo = Color(0xFFDDD0FF),
        glyphTint = Color(0xFFC7B8FF),
        cloudAlpha = 0.18f,
    )
    WeatherTone.Snow -> IdlePalette(
        gradient = listOf(Color(0xFF18273E), Color(0xFF38526F), Color(0xFF7897B8), Color(0xFFC5DBEF)),
        halo = Color(0xFFFFFFFF),
        glyphTint = Color(0xFFE8F4FF),
        cloudAlpha = 0.24f,
    )
    WeatherTone.Fog -> IdlePalette(
        gradient = listOf(Color(0xFF222936), Color(0xFF414A5C), Color(0xFF697383), Color(0xFFA3ACB8)),
        halo = Color(0xFFE4EAF2),
        glyphTint = Color(0xFFDCE4EE),
        cloudAlpha = 0.16f,
    )
    }
}

private fun weatherIcon(tone: WeatherTone, night: Boolean = false): ImageVector = if (night) {
    // Night: the sun becomes a crescent moon; partly cloudy shows the moon with a cloud.
    when (tone) {
        WeatherTone.Sunny -> Icons.Rounded.DarkMode
        WeatherTone.PartlyCloudy -> Icons.Rounded.NightsStay
        WeatherTone.Cloudy -> Icons.Rounded.Cloud
        WeatherTone.Rain -> Icons.Rounded.Grain
        WeatherTone.Storm -> Icons.Rounded.Thunderstorm
        WeatherTone.Snow -> Icons.Rounded.AcUnit
        WeatherTone.Fog -> Icons.Rounded.Dehaze
    }
} else when (tone) {
    WeatherTone.Sunny -> Icons.Rounded.WbSunny
    WeatherTone.PartlyCloudy, WeatherTone.Cloudy -> Icons.Rounded.Cloud
    WeatherTone.Rain -> Icons.Rounded.Grain
    WeatherTone.Storm -> Icons.Rounded.Thunderstorm
    WeatherTone.Snow -> Icons.Rounded.AcUnit
    WeatherTone.Fog -> Icons.Rounded.Dehaze
}

@Composable
private fun IdleStat(label: String, value: String, modifier: Modifier = Modifier) {
    val glass = LocalCardGlassAlpha.current < 0.999f
    Column(
        modifier = modifier
            .then(
                if (glass) {
                    Modifier.glassCard(
                        cornerDp = 14.dp,
                        style = GlassStyle.Status,
                        shadowElevation = 0.dp,
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                }
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 10.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
