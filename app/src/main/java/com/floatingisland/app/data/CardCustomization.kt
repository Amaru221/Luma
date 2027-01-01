package com.floatingisland.app.data

import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem

/** Background finish of an expanded card. [Auto] follows the global pill style. */
enum class CardFinish(val label: String) {
    Auto("Automático"),
    Solid("Sólida"),
    Glass("Cristal"),
}

/**
 * Independently customizable expanded cards/widgets. Each entry maps to a real card rendered by
 * [com.floatingisland.app.ui.island.IslandCardContent]; the defaults reproduce the designed card bit
 * for bit so untouched installs (and goldens) stay unchanged.
 */
enum class CardKind(val label: String) {
    Idle("Widget en reposo"),
    Charging("Tarjeta de carga"),
    Call("Tarjeta de llamada"),
    Music("Tarjeta de música"),
    Flashlight("Tarjeta de linterna"),
    Volume("Tarjeta de volumen"),
    Notification("Tarjeta de notificación"),
    Navigation("Tarjeta de navegación"),
    Tailscale("Tarjeta de Tailscale"),
    Timer("Temporizador y cronómetro"),
    Recording("Grabación"),
    Transfer("Transferencia"),
    ;

    companion object {
        fun fromKey(key: String?): CardKind? = entries.firstOrNull { it.name == key }
    }
}

/**
 * Look of one expanded card: [finish] chooses the background opacity and [accent] adds an optional
 * accent light over the card plus tints its main accent where the card supports it.
 */
data class CardCustomization(
    val finish: CardFinish = CardFinish.Auto,
    val accent: IconColorOption = IconColorOption.Auto,
) {
    val isDefault: Boolean get() = finish == CardFinish.Auto && accent == IconColorOption.Auto
}

/** Which card customization a concrete island item uses; null for cards without panel entry. */
fun IslandItem.cardKind(): CardKind? = when (this) {
    is IdleItem -> CardKind.Idle
    is ChargingItem -> CardKind.Charging
    is CallItem -> CardKind.Call
    is MusicItem -> CardKind.Music
    is FlashlightItem -> CardKind.Flashlight
    is VolumeItem -> CardKind.Volume
    is NotificationItem -> CardKind.Notification
    is NavigationItem -> CardKind.Navigation
    is TailscaleItem -> CardKind.Tailscale
    is TimerItem, is StopwatchItem -> CardKind.Timer
    is RecordingItem -> CardKind.Recording
    is TransferItem -> CardKind.Transfer
    is NoticeItem, is BarcodeItem, is NotesItem, is QuickControlsItem,
    is AppSearchItem, is AppDrawerItem -> null
}

/** Resolved customization of [kind] (defaults when the user has not customized this card). */
fun IslandSettings.cardCustomization(kind: CardKind): CardCustomization =
    cardCustomizations[kind.name] ?: CardCustomization()

/** Stores one card customization; a default entry is removed to keep prefs tidy. */
fun IslandSettings.withCardCustomization(kind: CardKind, transform: (CardCustomization) -> CardCustomization): IslandSettings {
    val next = transform(cardCustomization(kind))
    return copy(
        cardCustomizations = if (next.isDefault) {
            cardCustomizations - kind.name
        } else {
            cardCustomizations + (kind.name to next)
        },
    )
}

fun IslandSettings.resetCardCustomization(kind: CardKind): IslandSettings =
    copy(cardCustomizations = cardCustomizations - kind.name)

/** Encodes every card customization into one compact DataStore string. */
fun encodeCardCustomizations(map: Map<String, CardCustomization>): String =
    map.filterValues { !it.isDefault }.entries
        .filter { CardKind.fromKey(it.key) != null }
        .joinToString(";") { (key, custom) -> "$key|${custom.finish.name}|${custom.accent.name}" }

fun decodeCardCustomizations(raw: String): Map<String, CardCustomization> {
    if (raw.isBlank()) return emptyMap()
    val out = LinkedHashMap<String, CardCustomization>()
    for (entry in raw.split(';')) {
        if (entry.isBlank()) continue
        val parts = entry.split('|')
        if (parts.size < 3) continue
        val kind = CardKind.fromKey(parts[0]) ?: continue
        val finish = CardFinish.entries.firstOrNull { it.name == parts[1] } ?: CardFinish.Auto
        val accent = IconColorOption.entries.firstOrNull { it.name == parts[2] } ?: IconColorOption.Auto
        val custom = CardCustomization(finish = finish, accent = accent)
        if (!custom.isDefault) out[kind.name] = custom
    }
    return out
}
