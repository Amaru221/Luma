package com.floatingisland.app.ui.island

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.PillContentAnimation
import com.floatingisland.app.data.PillContentVariant
import com.floatingisland.app.data.PillCustomization
import com.floatingisland.app.data.PillIconEffect
import com.floatingisland.app.data.PillIconFill
import com.floatingisland.app.data.PillIconShape
import com.floatingisland.app.data.PillSide
import com.floatingisland.app.data.PillSideStyle
import com.floatingisland.app.data.TickGlyph
import com.floatingisland.app.data.TickShape
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.pillCustomKey
import com.floatingisland.app.data.pillCustomization
import com.floatingisland.app.data.tickSlotFor
import com.floatingisland.app.data.tickStyleFor
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.TailscaleTransition
import com.floatingisland.core.model.TickSlot
import kotlin.math.abs

/** Customization key of an alert pulse (alert glyph slot + its independent tick owner). */
fun alertPillCustomKey(alert: IslandAlert): String =
    pillCustomKey(alertSlot(alert.icon), tickSlotFor(alert))

/** Icon slot paired with a tick owner on Home; used to match alerts whose glyph has no own slot (Info). */
private fun tickSlotIconSlot(tick: TickSlot): IconSlot? = when (tick) {
    TickSlot.Charging -> IconSlot.Charging
    TickSlot.FullCharge -> null
    TickSlot.LowBattery -> IconSlot.LowBattery
    TickSlot.WhatsAppMessages, TickSlot.TelegramMessages, TickSlot.SignalMessages, TickSlot.DiscordMessages,
    TickSlot.XNotifications, TickSlot.InstagramNotifications,
    TickSlot.ThreadsNotifications, TickSlot.FacebookNotifications, TickSlot.TikTokNotifications,
    TickSlot.LinkedInNotifications, TickSlot.RedditNotifications, TickSlot.PinterestNotifications,
    TickSlot.BlueskyNotifications, TickSlot.MastodonNotifications,
    TickSlot.Notifications, TickSlot.Browser -> IconSlot.Message
    TickSlot.Calls, TickSlot.WhatsAppCalls, TickSlot.TelegramCalls, TickSlot.SignalCalls, TickSlot.DiscordCalls -> IconSlot.Call
    TickSlot.Navigation -> IconSlot.Navigation
    TickSlot.LockPulse -> IconSlot.LockPulse
    TickSlot.Volume -> IconSlot.Volume
    TickSlot.Timer -> IconSlot.Timer
    TickSlot.Wifi -> IconSlot.Wifi
    TickSlot.Headphones -> IconSlot.Headphones
    TickSlot.Bluetooth -> IconSlot.Bluetooth
    TickSlot.Airplane -> IconSlot.Airplane
    TickSlot.Dnd -> IconSlot.Dnd
    TickSlot.Location -> IconSlot.Location
    TickSlot.Usb -> IconSlot.Usb
    TickSlot.Hotspot -> IconSlot.Hotspot
    TickSlot.Nfc -> IconSlot.Nfc
    TickSlot.PowerSave -> IconSlot.PowerSave
    TickSlot.Silent -> IconSlot.Silent
    TickSlot.Vibrate -> IconSlot.Vibrate
    TickSlot.MobileData -> IconSlot.MobileData
}

/**
 * Resolves the customization key used to paint an alert: its own glyph + tick first, then the Home
 * row's slot + tick when the alert uses a generic glyph (navigation/browser alerts use Info).
 */
fun alertPillCustomKey(alert: IslandAlert, settings: IslandSettings): String {
    val direct = alertPillCustomKey(alert)
    if (settings.pillCustomizations.containsKey(direct)) return direct
    val tick = tickSlotFor(alert) ?: return direct
    val rowKey = pillCustomKey(tickSlotIconSlot(tick), tick)
    return if (rowKey != direct && settings.pillCustomizations.containsKey(rowKey)) rowKey else direct
}

/** Style currently painted for the left (icon/glyph) side of a pill, or null outside a customization. */
val LocalPillLeftStyle = compositionLocalOf<PillSideStyle?> { null }

/** Style currently painted for the right (value/tick) side of a pill, or null outside a customization. */
val LocalPillRightStyle = compositionLocalOf<PillSideStyle?> { null }

/**
 * Provides both side styles of [key] to every pill composable inside [content]: left colours/glyph/fill
 * reach the icon bubble, right colours/shape/fill/effect reach the animated tick and right-wing values.
 * A null [key] (Music, Quick controls, Demo-only previews) keeps the uncustomized composition.
 */
@Composable
fun PillCustomizationProvider(
    key: String?,
    customization: PillCustomization,
    content: @Composable () -> Unit,
) {
    if (key == null) {
        content()
        return
    }
    CompositionLocalProvider(
        LocalPillLeftStyle provides customization.left,
        LocalPillRightStyle provides customization.right,
        content = content,
    )
}

/** Convenience provider reading the pill customization for [key] from the current settings. */
@Composable
fun PillCustomizationProvider(
    key: String?,
    content: @Composable () -> Unit,
) {
    val settings = LocalIslandSettings.current
    val customization = remember(settings.pillCustomizations, key) {
        if (key == null) PillCustomization() else settings.pillCustomization(key)
    }
    PillCustomizationProvider(key = key, customization = customization, content = content)
}

private val DiamondShape: Shape = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width / 2f, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

private val SoftShape: Shape = RoundedCornerShape(topStart = 46f, topEnd = 30f, bottomEnd = 46f, bottomStart = 30f)

fun PillIconShape.toShape(): Shape = when (this) {
    PillIconShape.Circle -> CircleShape
    PillIconShape.RoundedSquare -> RoundedCornerShape(percent = 32)
    PillIconShape.Square -> RoundedCornerShape(percent = 14)
    PillIconShape.Diamond -> DiamondShape
    PillIconShape.Soft -> SoftShape
}

/** Maps the panel's five chip shapes to the tick chip shapes (Soft falls back to a rounded square). */
fun PillIconShape.toTickShape(): TickShape = when (this) {
    PillIconShape.Circle -> TickShape.Circle
    PillIconShape.RoundedSquare, PillIconShape.Soft -> TickShape.RoundedSquare
    PillIconShape.Square -> TickShape.Square
    PillIconShape.Diamond -> TickShape.Diamond
}

/** Effect decoration applied on top of the icon chip (glow/halo/shadow). */
fun Modifier.pillIconEffectModifier(effect: PillIconEffect, accent: Color, shape: Shape = CircleShape): Modifier = when (effect) {
    PillIconEffect.None -> this
    PillIconEffect.Glow -> this.shadow(
        elevation = 8.dp,
        shape = shape,
        clip = false,
        ambientColor = accent,
        spotColor = accent,
    )
    PillIconEffect.Halo -> this.shadow(
        elevation = 3.dp,
        shape = shape,
        clip = false,
        ambientColor = accent,
        spotColor = accent,
    )
    PillIconEffect.Shadow -> this.shadow(elevation = 7.dp, shape = shape, clip = false)
}

/** Subtle side-content motion: Static keeps zero-cost, Pulse gently scales/alpha-breathes, Shimmer sweeps. */
fun Modifier.pillContentAnimation(animation: PillContentAnimation, speed: Float): Modifier = composed {
    if (animation == PillContentAnimation.Static) return@composed this
    val duration = (1600 / speed.coerceIn(0.5f, 2f)).toInt().coerceAtLeast(300)
    val phase = rememberThrottledPhase(durationMs = duration * 2, fps = 30)
    when (animation) {
        PillContentAnimation.Pulse -> graphicsLayer {
            val value = 1f - abs(phase.value * 2f - 1f)
            val s = 1f + 0.06f * value
            scaleX = s
            scaleY = s
            alpha = 0.86f + 0.14f * (1f - value)
        }
        PillContentAnimation.Shimmer -> graphicsLayer {
            val value = 1f - abs(phase.value * 2f - 1f)
            translationX = (value - 0.5f) * 4f
            alpha = 0.72f + 0.28f * (1f - abs(value * 2f - 1f))
        }
        PillContentAnimation.Static -> this
    }
}

/** Content variant: changes the prominence of a side without touching the pill geometry. */
fun PillContentVariant.scale(): Float = when (this) {
    PillContentVariant.Original -> 1f
    PillContentVariant.Compact -> 0.88f
    PillContentVariant.Bold -> 1.12f
}

/** Applies the side's content variant scale around the centre of the composable. */
fun Modifier.pillVariant(variant: PillContentVariant): Modifier = graphicsLayer {
    val s = variant.scale()
    scaleX = s
    scaleY = s
}

/** Combined icon look: resolved glyph, tint, container and gradient for one slot under the current side. */
data class SlotLook(
    val optionId: String,
    val tint: Color,
    val container: Color,
    val gradient: Brush?,
    val fill: PillIconFill,
    val shape: PillIconShape,
    val effect: PillIconEffect,
    val animation: PillContentAnimation,
    val animationSpeed: Float,
    val variant: PillContentVariant,
)

/**
 * Resolves a semantic slot's painted look from the active left-side customization (if any), falling
 * back to the legacy per-slot icon choice/colour. With the default style the values are bit-for-bit the
 * caller's designed defaults, so existing goldens do not change.
 */
@Composable
fun effectiveSlotLook(
    slot: IconSlot,
    defaultTint: Color,
    defaultContainer: Color,
    defaultGradient: Brush?,
    off: Boolean = false,
    allowColorOverride: Boolean = true,
    dimmed: Boolean = false,
    /** Solid accent used when Filled/Simple has no explicit colour and the designed chip is translucent. */
    defaultAccent: Color? = null,
): SlotLook {
    val settings = LocalIslandSettings.current
    val side = LocalPillLeftStyle.current
    val sideColor = if (allowColorOverride) {
        side?.color?.takeIf { it != IconColorOption.Auto }?.argb?.let { Color(it) }
    } else null
    val legacyColor = if (allowColorOverride) settings.iconColorOption(slot).argb?.let { Color(it) } else null
    val custom = sideColor ?: legacyColor
    val fill = side?.fill ?: PillIconFill.Toned
    val shape = side?.shape ?: PillIconShape.Circle
    val optionId = side?.glyph?.takeIf { id -> slot.options.any { it.id == id } } ?: settings.iconOptionId(slot)
    val readableTint = defaultTint.alpha >= 0.6f && (defaultTint.red + defaultTint.green + defaultTint.blue) / 3f > 0.35f
    val solidAccent = defaultAccent ?: when {
        defaultContainer.alpha >= 0.8f -> defaultContainer
        readableTint -> defaultTint.copy(alpha = 1f)
        else -> Color(0xFFE9EDF7)
    }
    val inkOnSolid = Color(0xFF0B0D12)
    val tint = when (fill) {
        PillIconFill.Filled -> when {
            custom != null -> inkOnSolid
            // Opaque designed chips already have their own dark/bright ink pair (calls, flashlight, nav…).
            defaultContainer.alpha >= 0.8f -> defaultTint
            else -> inkOnSolid
        }
        PillIconFill.Simple -> when {
            custom != null -> custom
            readableTint -> defaultTint
            else -> solidAccent
        }
        PillIconFill.Toned -> when {
            custom != null -> if (dimmed) custom.copy(alpha = 0.58f) else if (off) custom.copy(alpha = 0.62f) else custom
            else -> defaultTint
        }
    }
    val container = when (fill) {
        PillIconFill.Filled -> custom ?: solidAccent
        PillIconFill.Simple -> Color.Transparent
        PillIconFill.Toned -> when {
            custom != null -> custom.copy(alpha = if (dimmed) 0.14f else if (off) 0.13f else 0.24f)
            else -> defaultContainer
        }
    }
    val gradient = when (fill) {
        PillIconFill.Toned -> if (custom != null) null else defaultGradient
        else -> null
    }
    return SlotLook(
        optionId = optionId,
        tint = tint,
        container = container,
        gradient = gradient,
        fill = fill,
        shape = shape,
        effect = side?.effect ?: PillIconEffect.None,
        animation = side?.animation ?: PillContentAnimation.Static,
        animationSpeed = side?.animationSpeed ?: 1f,
        variant = side?.variant ?: PillContentVariant.Original,
    )
}

/** WhatsApp / Telegram message rows: the brand logo is the default icon option of the Message slot. */
fun messageBrandForTick(tick: TickSlot?): ChatBrand? = when (tick) {
    TickSlot.WhatsAppMessages -> ChatBrand.WhatsApp
    TickSlot.TelegramMessages -> ChatBrand.Telegram
    TickSlot.SignalMessages -> ChatBrand.Signal
    TickSlot.DiscordMessages -> ChatBrand.Discord
    TickSlot.XNotifications -> ChatBrand.X
    TickSlot.InstagramNotifications -> ChatBrand.Instagram
    TickSlot.ThreadsNotifications -> ChatBrand.Threads
    TickSlot.FacebookNotifications -> ChatBrand.Facebook
    TickSlot.TikTokNotifications -> ChatBrand.TikTok
    TickSlot.LinkedInNotifications -> ChatBrand.LinkedIn
    TickSlot.RedditNotifications -> ChatBrand.Reddit
    TickSlot.PinterestNotifications -> ChatBrand.Pinterest
    TickSlot.BlueskyNotifications -> ChatBrand.Bluesky
    TickSlot.MastodonNotifications -> ChatBrand.Mastodon
    else -> null
}

/** Persisted glyph id of the app's own icon (selectable in the Message customization panel). */
fun messageBrandOptionId(brand: ChatBrand): String = when (brand) {
    ChatBrand.WhatsApp -> "brand_whatsapp"
    ChatBrand.Telegram -> "brand_telegram"
    ChatBrand.Signal -> "brand_signal"
    ChatBrand.Discord -> "brand_discord"
    ChatBrand.X -> "brand_x"
    ChatBrand.Instagram -> "brand_instagram"
    ChatBrand.Threads -> "brand_threads"
    ChatBrand.Facebook -> "brand_facebook"
    ChatBrand.TikTok -> "brand_tiktok"
    ChatBrand.LinkedIn -> "brand_linkedin"
    ChatBrand.Reddit -> "brand_reddit"
    ChatBrand.Pinterest -> "brand_pinterest"
    ChatBrand.Bluesky -> "brand_bluesky"
    ChatBrand.Mastodon -> "brand_mastodon"
}

fun isMessageBrandOptionId(id: String?): Boolean =
    id == "brand_whatsapp" || id == "brand_telegram" || id == "brand_signal" ||
        id == "brand_discord" || id == "brand_x" || id == "brand_instagram" ||
        id == "brand_threads" || id == "brand_facebook" || id == "brand_tiktok" ||
        id == "brand_linkedin" || id == "brand_reddit" || id == "brand_pinterest" ||
        id == "brand_bluesky" || id == "brand_mastodon"

/**
 * Resolves the effective Message glyph for a WhatsApp/Telegram pill: the explicit panel choice, the
 * legacy per-slot choice, or the app's own brand icon by default. Plain notifications (no brand) keep
 * using [leftSlotOverridesBrand]/legacy options instead.
 */
@Composable
fun effectiveMessageOption(brand: ChatBrand): String {
    val brandId = messageBrandOptionId(brand)
    val sideGlyph = LocalPillLeftStyle.current?.glyph
    if (sideGlyph == brandId) return brandId
    if (sideGlyph != null && IconSlot.Message.options.any { it.id == sideGlyph }) return sideGlyph
    val legacy = LocalIslandSettings.current.iconChoices[IconSlot.Message]
    if (legacy != null && legacy != IconSlot.Message.defaultOption && IconSlot.Message.options.any { it.id == legacy }) {
        return legacy
    }
    return brandId
}

/** True when the left side asks for a chip (fill/shape/effect) instead of a bare glyph. */
@Composable
fun leftStyleHasChip(): Boolean {
    val side = LocalPillLeftStyle.current ?: return false
    return side.fill != PillIconFill.Toned || side.shape != PillIconShape.Circle || side.effect != PillIconEffect.None
}

/**
 * True when a pill that normally draws a brand logo or initial avatar (messages, notifications) must
 * switch to the customizable semantic icon chip: the panel's left glyph/colour/fill/shape/effect or a
 * legacy per-slot choice/colour is set. With the default style the brand/avatar art stays untouched.
 */
@Composable
fun leftSlotOverridesBrand(slot: IconSlot): Boolean {
    val side = LocalPillLeftStyle.current
    if (side != null && (
            side.glyph != null || side.color != IconColorOption.Auto ||
                side.fill != PillIconFill.Toned || side.shape != PillIconShape.Circle ||
                side.effect != PillIconEffect.None
            )
    ) return true
    val settings = LocalIslandSettings.current
    return settings.iconOptionId(slot) != slot.defaultOption || settings.iconColorOption(slot) != IconColorOption.Auto
}

/** Resolved colour override of the active left side (or legacy slot colour), null when automatic. */
@Composable
fun leftSlotColorOverride(slot: IconSlot): Color? {
    val side = LocalPillLeftStyle.current
    return side?.color?.takeIf { it != IconColorOption.Auto }?.argb?.let { Color(it) }
        ?: LocalIslandSettings.current.iconColorOption(slot).argb?.let { Color(it) }
}

/** Resolved glyph option of the active left side (or legacy slot option). */
@Composable
fun leftSlotOptionId(slot: IconSlot): String {
    val side = LocalPillLeftStyle.current
    return side?.glyph?.takeIf { id -> slot.options.any { it.id == id } }
        ?: LocalIslandSettings.current.iconOptionId(slot)
}

/**
 * Left glyph of the Tailscale pill: designed bare animated padlock by default, tinted/shaped by the
 * panel when customized. A chip style (Filled/Simple/shape/effect) wraps the lock in a styled bubble.
 */
@Composable
fun TailscaleSlotIcon(
    connected: Boolean,
    pending: TailscaleTransition? = null,
    bareSize: Dp = 17.dp,
    bubbleSize: Dp = 22.dp,
    iconSize: Dp = 13.dp,
    unlockedAlpha: Float = 0.60f,
) {
    val left = LocalPillLeftStyle.current
    val option = leftSlotOptionId(IconSlot.Tailscale)
    val custom = leftSlotColorOverride(IconSlot.Tailscale)
    // During a loading transition the glyph morphs towards the target state while the ring spins.
    val targetConnected = when (pending) {
        TailscaleTransition.Connecting -> true
        TailscaleTransition.Disconnecting -> false
        null -> connected
    }
    val ringColor = when {
        custom != null -> if (targetConnected) custom else custom.copy(alpha = 0.82f)
        pending != null -> tailscaleTransitionColor(pending)
        else -> Color(0xFF5BE38F)
    }
    if (leftStyleHasChip()) {
        Box(modifier = Modifier.size(bubbleSize), contentAlignment = Alignment.Center) {
            SlotIconBubble(
                slot = IconSlot.Tailscale,
                defaultTint = if (targetConnected) Color(0xFF5BE38F) else Color.White.copy(alpha = unlockedAlpha),
                defaultContainer = if (targetConnected) Color(0xFF5BE38F).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f),
                defaultGradient = null,
                size = bubbleSize,
                iconSize = iconSize,
                off = !targetConnected,
                defaultAccent = if (targetConnected) Color(0xFF5BE38F) else Color.White.copy(alpha = 0.82f),
            )
            if (pending != null) {
                TailscaleLoadingRing(modifier = Modifier.size(bubbleSize), color = ringColor)
            }
        }
        return
    }
    val decorated = Modifier
        .size(bareSize)
        .then(if (left != null) Modifier.pillVariant(left.variant) else Modifier)
        .then(
            if (left != null && left.animation != PillContentAnimation.Static) {
                Modifier.pillContentAnimation(left.animation, left.animationSpeed)
            } else Modifier
        )
    if (pending != null) {
        Box(modifier = decorated, contentAlignment = Alignment.Center) {
            val inner = Modifier.size(bareSize * 0.70f)
            if (option == "padlock_anim") {
                AnimatedPadlock(
                    locked = targetConnected,
                    modifier = inner,
                    lockedTint = custom ?: Color(0xFF5BE38F),
                    unlockedTint = custom?.copy(alpha = unlockedAlpha) ?: Color.White.copy(alpha = unlockedAlpha),
                )
            } else {
                Icon(
                    imageVector = slotVectorFor(IconSlot.Tailscale, option, off = !targetConnected),
                    contentDescription = null,
                    tint = custom?.let { if (targetConnected) it else it.copy(alpha = unlockedAlpha) }
                        ?: if (targetConnected) Color(0xFF5BE38F) else Color.White.copy(alpha = unlockedAlpha),
                    modifier = inner,
                )
            }
            TailscaleLoadingRing(modifier = Modifier.size(bareSize), color = ringColor)
        }
        return
    }
    if (option == "padlock_anim") {
        AnimatedPadlock(
            locked = connected,
            modifier = decorated,
            lockedTint = custom ?: Color(0xFF5BE38F),
            unlockedTint = custom?.copy(alpha = unlockedAlpha) ?: Color.White.copy(alpha = unlockedAlpha),
        )
    } else {
        Icon(
            imageVector = slotVectorFor(IconSlot.Tailscale, option, off = !connected),
            contentDescription = null,
            tint = custom?.let { if (connected) it else it.copy(alpha = unlockedAlpha) }
                ?: if (connected) Color(0xFF5BE38F) else Color.White.copy(alpha = unlockedAlpha),
            modifier = decorated,
        )
    }
}

/** Fully resolved tick look after merging the stored per-pill tick with the right-side panel style. */
data class EffectiveTickLook(
    val glyph: TickGlyph,
    val shape: TickShape,
    val color: IconColorOption,
    val fill: PillIconFill,
    val effect: PillIconEffect,
    val animation: PillContentAnimation,
    val animationSpeed: Float,
    val variant: PillContentVariant,
)

@Composable
fun effectiveTickLook(tickSlot: TickSlot?): EffectiveTickLook {
    val base = LocalIslandSettings.current.tickStyleFor(tickSlot)
    val right = LocalPillRightStyle.current
    val glyph = right?.glyph?.let { name -> TickGlyph.entries.firstOrNull { it.name == name } } ?: base.glyph
    val shape = if (right != null && right.shape != PillIconShape.Circle) right.shape.toTickShape() else base.shape
    val color = if (right != null && right.color != IconColorOption.Auto) right.color else base.color
    return EffectiveTickLook(
        glyph = glyph,
        shape = shape,
        color = color,
        fill = right?.fill ?: PillIconFill.Toned,
        effect = right?.effect ?: PillIconEffect.None,
        animation = right?.animation ?: PillContentAnimation.Static,
        animationSpeed = right?.animationSpeed ?: 1f,
        variant = right?.variant ?: PillContentVariant.Original,
    )
}

/** True when [this] side has any stored override. */
fun PillSideStyle.isCustomized(): Boolean = !isDefault
