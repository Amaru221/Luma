package com.floatingisland.app.data

import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TickSlot
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.StopwatchItem
import java.util.Locale

/** One of the two wings/sides of a pill. */
enum class PillSide(val label: String) {
    Left("Izquierda"),
    Right("Derecha"),
}

/** How the icon chip is painted: designed/toned default, solid filled chip, or glyph only. */
enum class PillIconFill(val label: String) {
    Toned("Tono"),
    Filled("Relleno"),
    Simple("Simple"),
}

/** Bubble/icon shape for a pill side. */
enum class PillIconShape(val label: String) {
    Circle("Círculo"),
    RoundedSquare("Cuadrado redondeado"),
    Square("Cuadrado"),
    Diamond("Rombo"),
    Soft("Suave"),
}

/** Decorative effect around the icon chip. */
enum class PillIconEffect(val label: String) {
    None("Ninguno"),
    Glow("Brillo"),
    Halo("Halo"),
    Shadow("Sombra"),
}

/** Motion applied to the side's content (pill/side only; zero cost when Static). */
enum class PillContentAnimation(val label: String) {
    Static("Fija"),
    Pulse("Pulso"),
    Shimmer("Brillo"),
}

/** Visual density/prominence of one side's content. Default keeps the designed size. */
enum class PillContentVariant(val label: String) {
    Original("Original"),
    Compact("Compacto"),
    Bold("Destacado"),
}

/** What a message pill shows on its value side: message count (default), contact name or contact photo. */
enum class MessageContactDisplay(val label: String) {
    Count("Contador"),
    Name("Nombre"),
    Photo("Foto"),
}

/**
 * Per-side customization of one pill. Every field has the historical default so an empty style
 * reproduces the designed look bit for bit (goldens unchanged unless the user customizes a pill).
 */
data class PillSideStyle(
    /** Left: glyph option id of the row's icon slot. Right: TickGlyph name when the row has a tick. */
    val glyph: String? = null,
    val color: IconColorOption = IconColorOption.Auto,
    val fill: PillIconFill = PillIconFill.Toned,
    val shape: PillIconShape = PillIconShape.Circle,
    val effect: PillIconEffect = PillIconEffect.None,
    val animation: PillContentAnimation = PillContentAnimation.Static,
    val animationSpeed: Float = 1f,
    val variant: PillContentVariant = PillContentVariant.Original,
) {
    val isDefault: Boolean
        get() = glyph == null && color == IconColorOption.Auto && fill == PillIconFill.Toned &&
            shape == PillIconShape.Circle && effect == PillIconEffect.None &&
            animation == PillContentAnimation.Static && kotlin.math.abs(animationSpeed - 1f) < 0.01f &&
            variant == PillContentVariant.Original
}

data class PillCustomization(
    val left: PillSideStyle = PillSideStyle(),
    val right: PillSideStyle = PillSideStyle(),
    /** Message rows only: count ("1 msg") by default, or the sender's name / contact photo. */
    val contactDisplay: MessageContactDisplay = MessageContactDisplay.Count,
    /**
     * Entrance flourish for this pill: null inherits the global Home choice, an explicit value
     * (including [EntranceEffect.None]) overrides it just for this pill.
     */
    val entranceEffect: EntranceEffect? = null,
    /**
     * Tint for this pill's entrance effect. [IconColorOption.Auto] keeps the alert's own accent (or the
     * theme primary for cards). Vice City ignores it and always keeps its fixed sunset palette.
     */
    val entranceColor: IconColorOption = IconColorOption.Auto,
) {
    val isDefault: Boolean
        get() = left.isDefault && right.isDefault &&
            contactDisplay == MessageContactDisplay.Count &&
            entranceEffect == null && entranceColor == IconColorOption.Auto

    fun side(side: PillSide): PillSideStyle = if (side == PillSide.Left) left else right

    fun withSide(side: PillSide, style: PillSideStyle): PillCustomization =
        if (side == PillSide.Left) copy(left = style) else copy(right = style)
}

/** Stable key of a Home row / pill: icon slot + independent tick owner. */
fun pillCustomKey(slot: IconSlot?, tickSlot: TickSlot?): String =
    "${slot?.name ?: "-"}:${tickSlot?.name ?: "-"}"

fun pillCustomKey(target: IconEditTarget): String = pillCustomKey(target.slot, target.tickSlot)

/** Resolves the customization key of a concrete pill/alert so the real overlay uses the panel look. */
fun IslandItem.pillCustomKey(): String? = when (this) {
    is ChargingItem -> pillCustomKey(IconSlot.Charging, TickSlot.Charging)
    is FlashlightItem -> pillCustomKey(IconSlot.Flashlight, null)
    is VolumeItem -> pillCustomKey(IconSlot.Volume, null)
    is IdleItem -> pillCustomKey(IconSlot.IdleWeather, null)
    is TailscaleItem -> pillCustomKey(IconSlot.Tailscale, null)
    is NotificationItem -> pillCustomKey(
        IconSlot.Message,
        when (brand) {
            ChatBrand.WhatsApp -> TickSlot.WhatsAppMessages
            ChatBrand.Telegram -> TickSlot.TelegramMessages
            ChatBrand.Signal -> TickSlot.SignalMessages
            ChatBrand.Discord -> TickSlot.DiscordMessages
            ChatBrand.X -> TickSlot.XNotifications
            ChatBrand.Instagram -> TickSlot.InstagramNotifications
            ChatBrand.Threads -> TickSlot.ThreadsNotifications
            ChatBrand.Facebook -> TickSlot.FacebookNotifications
            ChatBrand.TikTok -> TickSlot.TikTokNotifications
            ChatBrand.LinkedIn -> TickSlot.LinkedInNotifications
            ChatBrand.Reddit -> TickSlot.RedditNotifications
            ChatBrand.Pinterest -> TickSlot.PinterestNotifications
            ChatBrand.Bluesky -> TickSlot.BlueskyNotifications
            ChatBrand.Mastodon -> TickSlot.MastodonNotifications
            null -> TickSlot.Notifications
        },
    )
    is CallItem -> pillCustomKey(
        IconSlot.Call,
        when (origin) {
            CallOrigin.WhatsApp -> TickSlot.WhatsAppCalls
            CallOrigin.Telegram -> TickSlot.TelegramCalls
            CallOrigin.Signal -> TickSlot.SignalCalls
            CallOrigin.Discord -> TickSlot.DiscordCalls
            CallOrigin.Phone -> TickSlot.Calls
        },
    )
    is TimerItem -> pillCustomKey(IconSlot.Timer, null)
    is StopwatchItem -> pillCustomKey(IconSlot.Timer, null)
    is RecordingItem -> pillCustomKey(IconSlot.Recording, null)
    is TransferItem -> pillCustomKey(IconSlot.Transfer, null)
    is BarcodeItem -> pillCustomKey(IconSlot.Barcode, null)
    is NotesItem -> pillCustomKey(IconSlot.Notes, null)
    is NavigationItem -> pillCustomKey(IconSlot.Navigation, TickSlot.Navigation)
    is NoticeItem -> null
    is AppSearchItem -> pillCustomKey(IconSlot.Search, null)
    is AppDrawerItem -> null
    is MusicItem, is QuickControlsItem -> null
}

/** Resolved customization of a pill key (defaults when the user has not customized it). */
fun IslandSettings.pillCustomization(key: String): PillCustomization =
    pillCustomizations[key] ?: PillCustomization()

fun IslandSettings.pillSideStyle(key: String, side: PillSide): PillSideStyle =
    pillCustomization(key).side(side)

/** Stores one side style for [key]; a fully default side/pill clears the entry to keep prefs tidy. */
fun IslandSettings.withPillSide(key: String, side: PillSide, style: PillSideStyle): IslandSettings {
    val next = pillCustomization(key).withSide(side, style)
    return copy(
        pillCustomizations = if (next.isDefault) pillCustomizations - key else pillCustomizations + (key to next),
    )
}

/** Transform variant used by the panel: edits only the selected side and keeps both wings tidy. */
fun IslandSettings.withPillSide(
    key: String,
    side: PillSide,
    transform: (PillSideStyle) -> PillSideStyle,
): IslandSettings = withPillSide(key, side, transform(pillSideStyle(key, side)))

fun IslandSettings.resetPillCustomization(key: String): IslandSettings =
    copy(pillCustomizations = pillCustomizations - key)

/**
 * Stores this pill's entrance effect. Vice City keeps its fixed colours, so switching to it clears any
 * custom tint; a fully default customization clears the entry to keep prefs tidy.
 */
fun IslandSettings.withPillEntranceEffect(key: String, effect: EntranceEffect?): IslandSettings {
    val current = pillCustomization(key)
    val next = current.copy(
        entranceEffect = effect,
        entranceColor = if (effect == EntranceEffect.Vice || effect == EntranceEffect.None) {
            IconColorOption.Auto
        } else {
            current.entranceColor
        },
    )
    return copy(
        pillCustomizations = if (next.isDefault) pillCustomizations - key else pillCustomizations + (key to next),
    )
}

/** Stores this pill's entrance tint; Vice City always resolves to Auto (fixed colours). */
fun IslandSettings.withPillEntranceColor(key: String, color: IconColorOption): IslandSettings {
    val current = pillCustomization(key)
    if (current.entranceEffect == EntranceEffect.Vice && color != IconColorOption.Auto) return this
    val next = current.copy(entranceColor = color)
    return copy(
        pillCustomizations = if (next.isDefault) pillCustomizations - key else pillCustomizations + (key to next),
    )
}

/** Clears the entrance override of this pill (back to the global Home choice and automatic tint). */
fun IslandSettings.resetPillEntrance(key: String): IslandSettings {
    val next = pillCustomization(key).copy(entranceEffect = null, entranceColor = IconColorOption.Auto)
    return copy(
        pillCustomizations = if (next.isDefault) pillCustomizations - key else pillCustomizations + (key to next),
    )
}

/** Effective entrance effect for a pill: its own override, or the global Home choice. */
fun IslandSettings.resolvedEntranceEffect(key: String?): EntranceEffect =
    if (key == null) entranceEffect else pillCustomization(key).entranceEffect ?: entranceEffect

/** Effective entrance tint for a pill; Vice City always keeps its fixed palette (Auto). */
fun IslandSettings.resolvedEntranceColor(key: String?): IconColorOption {
    if (key == null) return IconColorOption.Auto
    val custom = pillCustomization(key)
    if (resolvedEntranceEffect(key) == EntranceEffect.Vice) return IconColorOption.Auto
    return custom.entranceColor
}

/** Stores the message value display (count / name / photo) for [key]; clears the entry when default. */
fun IslandSettings.withMessageContactDisplay(key: String, display: MessageContactDisplay): IslandSettings {
    val next = pillCustomization(key).copy(contactDisplay = display)
    return copy(
        pillCustomizations = if (next.isDefault) pillCustomizations - key else pillCustomizations + (key to next),
    )
}

/** Keys of the message rows: the contact count/name/photo choice only applies to them. */
fun messageContactKeyForBrand(brand: ChatBrand?): String? = when (brand) {
    ChatBrand.WhatsApp -> pillCustomKey(IconSlot.Message, TickSlot.WhatsAppMessages)
    ChatBrand.Telegram -> pillCustomKey(IconSlot.Message, TickSlot.TelegramMessages)
    ChatBrand.Signal -> pillCustomKey(IconSlot.Message, TickSlot.SignalMessages)
    ChatBrand.Discord -> pillCustomKey(IconSlot.Message, TickSlot.DiscordMessages)
    ChatBrand.X -> pillCustomKey(IconSlot.Message, TickSlot.XNotifications)
    ChatBrand.Instagram -> pillCustomKey(IconSlot.Message, TickSlot.InstagramNotifications)
    ChatBrand.Threads -> pillCustomKey(IconSlot.Message, TickSlot.ThreadsNotifications)
    ChatBrand.Facebook -> pillCustomKey(IconSlot.Message, TickSlot.FacebookNotifications)
    ChatBrand.TikTok -> pillCustomKey(IconSlot.Message, TickSlot.TikTokNotifications)
    ChatBrand.LinkedIn -> pillCustomKey(IconSlot.Message, TickSlot.LinkedInNotifications)
    ChatBrand.Reddit -> pillCustomKey(IconSlot.Message, TickSlot.RedditNotifications)
    ChatBrand.Pinterest -> pillCustomKey(IconSlot.Message, TickSlot.PinterestNotifications)
    ChatBrand.Bluesky -> pillCustomKey(IconSlot.Message, TickSlot.BlueskyNotifications)
    ChatBrand.Mastodon -> pillCustomKey(IconSlot.Message, TickSlot.MastodonNotifications)
    null -> null
}

/** Resolved value display of a message pill (Count by default). */
fun IslandSettings.messageContactDisplayFor(key: String?): MessageContactDisplay =
    if (key == null) MessageContactDisplay.Count else pillCustomization(key).contactDisplay

/**
 * Rows whose secondary alert pulse was removed in phase 1 (messages/notifications, calls and charging).
 * Their compact pill carries the announcement itself (icon + value/name/photo), so the animated alert
 * tick is not shown for these rows; the panel hides its tick controls while keeping stored data intact.
 */
private val PHASE1_COMPACT_ONLY_TICKS = setOf(
    TickSlot.Charging,
    TickSlot.WhatsAppMessages, TickSlot.TelegramMessages, TickSlot.SignalMessages, TickSlot.DiscordMessages,
    TickSlot.XNotifications, TickSlot.InstagramNotifications,
    TickSlot.ThreadsNotifications, TickSlot.FacebookNotifications, TickSlot.TikTokNotifications,
    TickSlot.LinkedInNotifications, TickSlot.RedditNotifications, TickSlot.PinterestNotifications,
    TickSlot.BlueskyNotifications, TickSlot.MastodonNotifications,
    TickSlot.Notifications, TickSlot.Browser,
    TickSlot.Calls, TickSlot.WhatsAppCalls, TickSlot.TelegramCalls, TickSlot.SignalCalls, TickSlot.DiscordCalls,
)

fun TickSlot?.isPhase1CompactOnly(): Boolean = this != null && this in PHASE1_COMPACT_ONLY_TICKS

fun IconEditTarget.isPhase1CompactOnly(): Boolean = tickSlot.isPhase1CompactOnly()

/**
 * Phase 2 rows whose old secondary alert is now a compact transient [NoticeItem] (battery alerts,
 * lock/unlock and system status pulses). Their tick is still shown inside the notice pill itself.
 */
private val PHASE2_NOTICE_TICKS = setOf(
    TickSlot.FullCharge, TickSlot.LowBattery, TickSlot.LockPulse,
    TickSlot.Wifi, TickSlot.Headphones, TickSlot.Bluetooth, TickSlot.Airplane, TickSlot.Dnd,
    TickSlot.Location, TickSlot.Usb, TickSlot.Hotspot, TickSlot.Nfc, TickSlot.PowerSave,
    TickSlot.Silent, TickSlot.Vibrate, TickSlot.MobileData,
)

fun TickSlot?.isNoticePill(): Boolean = this != null && this in PHASE2_NOTICE_TICKS

fun IconEditTarget.isNoticePill(): Boolean = tickSlot.isNoticePill()

/** Encodes every pill customization into one compact DataStore string. */
fun encodePillCustomizations(map: Map<String, PillCustomization>): String =
    map.filterValues { !it.isDefault }.entries.joinToString(";") { (key, custom) ->
        "$key,${encodeSide(custom.left)},${encodeSide(custom.right)},${custom.contactDisplay.name}," +
            "${custom.entranceEffect?.name.orEmpty()},${custom.entranceColor.name}"
    }

private fun encodeSide(s: PillSideStyle): String = listOf(
    s.glyph.orEmpty(),
    s.color.name,
    s.fill.name,
    s.shape.name,
    s.effect.name,
    s.animation.name,
    String.format(Locale.US, "%.2f", s.animationSpeed),
    s.variant.name,
).joinToString("|")

fun decodePillCustomizations(raw: String): Map<String, PillCustomization> {
    if (raw.isBlank()) return emptyMap()
    val out = LinkedHashMap<String, PillCustomization>()
    for (entry in raw.split(';')) {
        if (entry.isBlank()) continue
        val parts = entry.split(',')
        if (parts.size < 3) continue
        val key = parts[0]
        if (key.isBlank()) continue
        val left = decodeSide(parts[1])
        val right = decodeSide(parts[2])
        // Entries saved before contact display existed have only 3 comma-separated fields: keep Count.
        val contactDisplay = parts.getOrNull(3)
            ?.let { name -> MessageContactDisplay.entries.firstOrNull { it.name == name } }
            ?: MessageContactDisplay.Count
        // Entries saved before per-pill entrance effects have no fields 4/5: inherit global + Auto.
        val entranceEffect = parts.getOrNull(4)
            ?.takeIf { it.isNotEmpty() && it != "Inherit" }
            ?.let { name -> EntranceEffect.entries.firstOrNull { it.name == name } }
        val entranceColor = parts.getOrNull(5)
            ?.let { name -> IconColorOption.entries.firstOrNull { it.name == name } }
            ?.takeIf { entranceEffect != EntranceEffect.Vice }
            ?: IconColorOption.Auto
        val custom = PillCustomization(left, right, contactDisplay, entranceEffect, entranceColor)
        if (!custom.isDefault) out[key] = custom
    }
    return out
}

private fun decodeSide(raw: String): PillSideStyle {
    val p = raw.split('|')
    if (p.size < 2) return PillSideStyle()
    fun <T : Enum<T>> enumOr(entries: Array<T>, index: Int, default: T): T =
        entries.firstOrNull { it.name == p.getOrNull(index) } ?: default
    val color = enumOr(IconColorOption.entries.toTypedArray(), 1, IconColorOption.Auto)
    val fill = enumOr(PillIconFill.entries.toTypedArray(), 2, PillIconFill.Toned)
    val shape = enumOr(PillIconShape.entries.toTypedArray(), 3, PillIconShape.Circle)
    val effect = enumOr(PillIconEffect.entries.toTypedArray(), 4, PillIconEffect.None)
    val animation = enumOr(PillContentAnimation.entries.toTypedArray(), 5, PillContentAnimation.Static)
    val speed = p.getOrElse(6) { "1.00" }.toFloatOrNull()?.coerceIn(0.5f, 2f) ?: 1f
    // Entries saved before content variants existed have only 7 fields: keep Original.
    val variant = enumOr(PillContentVariant.entries.toTypedArray(), 7, PillContentVariant.Original)
    return PillSideStyle(
        glyph = p.getOrNull(0)?.takeIf { it.isNotEmpty() },
        color = color,
        fill = fill,
        shape = shape,
        effect = effect,
        animation = animation,
        animationSpeed = speed,
        variant = variant,
    )
}
