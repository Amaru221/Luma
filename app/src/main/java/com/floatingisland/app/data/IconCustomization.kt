package com.floatingisland.app.data

import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.TickSlot

/** Visual style of the right-hand tick: glyph inside the chip, chip shape and colour (Auto = theme). */
data class TickStyle(
    val glyph: TickGlyph = TickGlyph.Check,
    val shape: TickShape = TickShape.Circle,
    val color: IconColorOption = IconColorOption.Auto,
)

/**
 * Colour choices for the customizable icons (tick + every pill/alert glyph). [Auto] keeps each icon's
 * designed colour (brand colours for charging / flashlight / WhatsApp…, the alert accent for status
 * pulses, the active island palette for the tick); every other entry overrides the glyph and its chip
 * with a fixed bright colour that reads well on the pure-black capsules.
 */
enum class IconColorOption(val label: String, val argb: Long?) {
    Auto("Automático", null),
    White("Blanco", 0xFFFFFFFF),
    Mint("Menta", 0xFFA9E8C6),
    Green("Verde", 0xFF5BE38F),
    Lime("Lima", 0xFFB8F26B),
    Yellow("Amarillo", 0xFFFFE066),
    Amber("Ámbar", 0xFFFFC26B),
    Coral("Coral", 0xFFFF8E86),
    Red("Rojo", 0xFFFF5A66),
    Pink("Rosa", 0xFFFFB3D1),
    Violet("Violeta", 0xFFC7B8FF),
    Indigo("Índigo", 0xFF8C9EFF),
    Blue("Azul", 0xFF8FC7FF),
    Sky("Cielo", 0xFF7FE3F0),
    Teal("Turquesa", 0xFF45D6C4),
    Grey("Gris", 0xFFB0B4C8),
}

/** Glyph drawn inside the right-hand tick chip of every alert pulse. */
enum class TickGlyph(val label: String) {
    Check("Tic"),
    Alert("Alerta"),
    Exclamation("Exclamación"),
    Cross("Cruz"),
    Sparkle("Destello"),
    Star("Estrella"),
    Heart("Corazón"),
    Bolt("Rayo"),
    Bell("Campana"),
    DoubleCheck("Doble tic"),
    ThumbUp("Pulgar"),
}

/** Shape of the chip (cuadro) behind the right-hand tick. */
enum class TickShape(val label: String) {
    Circle("Redondo"),
    RoundedSquare("Cuadrado redondeado"),
    Square("Cuadrado"),
    Diamond("Rombo"),
    None("Sin cuadro"),
}

/** One selectable icon for a slot: [id] is persisted, [label] is the Spanish name shown in the picker. */
data class IconOption(val id: String, val label: String)

/**
 * Every customizable icon slot. Each slot has several glyph options (the first one, [defaultOption], is
 * what Luma has always drawn) and its own colour override, so the user can restyle the whole compact
 * island without losing the automatic defaults.
 *
 * Slots cover the compact pills, the alert pulses and the matching card header glyphs. Flow/decoration
 * icons (play/pause, close, arrows, media controls…) are intentionally not customizable.
 */
enum class IconSlot(
    val label: String,
    val hint: String,
    val defaultOption: String,
    val options: List<IconOption>,
) {
    Charging(
        "Carga", "Rayo de la píldora de carga y del aviso al enchufar",
        "bolt", iconOptions("bolt" to "Rayo", "electric" to "Eléctrico", "flash" to "Destello", "battery" to "Batería cargando", "station" to "Estación de carga"),
    ),
    LowBattery(
        "Batería baja", "Icono del aviso de batería baja",
        "battery_alert", iconOptions("battery_alert" to "Batería baja", "battery_1" to "1 barra", "battery_2" to "2 barras", "battery_3" to "3 barras"),
    ),
    Flashlight(
        "Linterna", "Icono de la linterna en píldoras, tarjeta y controles",
        "flashlight_on", iconOptions("flashlight_on" to "Linterna", "highlight" to "Foco", "lightbulb" to "Bombilla", "sun" to "Sol", "flash" to "Destello"),
    ),
    Volume(
        "Volumen", "Altavoz de la píldora, la tarjeta y los avisos de volumen",
        "volume_up", iconOptions("volume_up" to "Altavoz", "equalizer" to "Ecualizador", "speaker" to "Parlante", "headphones" to "Auriculares", "campaign" to "Megáfono"),
    ),
    Timer(
        "Temporizador", "Icono de la píldora, la tarjeta y los avisos de tiempo",
        "timer", iconOptions("timer" to "Cronómetro", "hourglass" to "Reloj de arena", "alarm" to "Alarma", "schedule" to "Reloj", "avtimer" to "Cronógrafo"),
    ),
    Recording(
        "Grabación", "Pulso rojo o icono de la grabación en curso",
        "pulse", iconOptions("pulse" to "Pulso rojo", "record" to "Punto", "mic" to "Micrófono", "radio" to "Círculo", "video" to "Cámara"),
    ),
    Transfer(
        "Transferencia", "Icono de descarga y progreso",
        "download", iconOptions("download" to "Descarga", "file_download" to "Archivo", "cloud_download" to "Nube", "arrow_down" to "Flecha abajo"),
    ),
    Navigation(
        "Navegación", "Flecha de la píldora y de la tarjeta de ruta",
        "turn_right", iconOptions("turn_right" to "Giro a la derecha", "turn_left" to "Giro a la izquierda", "straight" to "Recto", "fork_right" to "Bifurcación", "near_me" to "GPS", "navigation" to "Flecha"),
    ),
    Barcode(
        "Código QR / barras", "Icono del código y de la tarjeta",
        "qr", iconOptions("qr" to "QR", "qr_code" to "QR clásico", "scanner" to "Escáner", "doc_scanner" to "Documento"),
    ),
    Notes(
        "Notas", "Icono de la lista y de la tarjeta de notas",
        "checklist", iconOptions("checklist" to "Lista", "list" to "Viñetas", "notes" to "Notas", "task" to "Tarea", "sticky" to "Pósit"),
    ),
    Search(
        "Búsqueda", "Lupa de la píldora y de la tarjeta de apps",
        "search", iconOptions("search" to "Lupa", "travel" to "Explorar", "manage" to "Gestionar", "saved" to "Búsqueda guardada"),
    ),
    IdleWeather(
        "Clima en reposo", "Icono del tiempo en la píldora en reposo",
        "sun", iconOptions("sun" to "Sol", "light" to "Luz", "cloud" to "Nube", "thermostat" to "Temperatura", "night" to "Luna"),
    ),
    Message(
        "Mensaje", "Icono de los avisos de mensaje y notificación",
        "chat", iconOptions("chat" to "Burbuja", "notifications" to "Campana", "sms" to "SMS", "mail" to "Sobre", "forum" to "Foro"),
    ),
    Call(
        "Llamada", "Icono de las llamadas de voz y del aviso de teléfono",
        "call", iconOptions("call" to "Teléfono", "phone_in_talk" to "En llamada", "phone_enabled" to "Responder", "ring_volume" to "Sonando", "support" to "Soporte"),
    ),
    Tailscale(
        "Tailscale", "Candado o icono de la píldora y de la tarjeta de Tailscale",
        "padlock_anim", lockOptions(),
    ),
    LockPulse(
        "Bloqueo y desbloqueo", "Icono del aviso al bloquear o desbloquear",
        "padlock_anim", lockOptions(),
    ),
    Wifi(
        "Wi‑Fi", "Icono de los avisos y controles de Wi‑Fi",
        "wifi", iconOptions("wifi" to "Wi‑Fi", "wifi_1" to "1 barra", "wifi_2" to "2 barras", "tethering" to "Compartir"),
    ),
    Bluetooth(
        "Bluetooth", "Icono de los avisos y controles de Bluetooth",
        "bluetooth", iconOptions("bluetooth" to "Bluetooth", "connected" to "Conectado", "searching" to "Buscando", "audio" to "Audio", "drive" to "Coche"),
    ),
    Headphones(
        "Auriculares", "Icono del aviso de auriculares",
        "headphones", iconOptions("headphones" to "Auriculares", "headset" to "Diadema", "hearing" to "Audífono", "audio" to "Pista", "speaker" to "Parlante"),
    ),
    Airplane(
        "Modo avión", "Icono del aviso de modo avión",
        "airplane", iconOptions("airplane" to "Avión", "flight" to "Vuelo", "takeoff" to "Despegue", "landing" to "Aterrizaje"),
    ),
    Dnd(
        "No molestar", "Icono de los avisos y controles de No molestar",
        "dnd_on", iconOptions("dnd_on" to "No molestar", "dnd" to "Silencio", "night" to "Luna", "bedtime" to "Dormir", "dark" to "Modo oscuro"),
    ),
    Location(
        "Ubicación", "Icono de los avisos de ubicación",
        "my_location", iconOptions("my_location" to "Mi ubicación", "location" to "Pin", "place" to "Marcador", "near_me" to "GPS", "explore" to "Brújula"),
    ),
    Usb(
        "USB", "Icono del aviso de conexión USB",
        "usb", iconOptions("usb" to "USB", "cable" to "Cable"),
    ),
    Hotspot(
        "Punto de acceso", "Icono del aviso de zona Wi‑Fi",
        "tethering", iconOptions("tethering" to "Zona Wi‑Fi", "router" to "Router"),
    ),
    Nfc(
        "NFC", "Icono del aviso de NFC",
        "nfc", iconOptions("nfc" to "NFC", "contactless" to "Sin contacto"),
    ),
    PowerSave(
        "Ahorro de batería", "Icono del aviso de ahorro de energía",
        "saver", iconOptions("saver" to "Ahorro", "leaf" to "Hoja"),
    ),
    Silent(
        "Silencio", "Icono del aviso de modo silencio",
        "mute", iconOptions("mute" to "Silencio", "off" to "Sin sonido", "bell_off" to "Campana tachada"),
    ),
    Vibrate(
        "Vibración", "Icono del aviso de modo vibración",
        "vibrate", iconOptions("vibrate" to "Vibración", "phone" to "Teléfono", "ringing" to "Campana sonando"),
    ),
    MobileData(
        "Datos móviles", "Icono del aviso de datos móviles",
        "signal", iconOptions("signal" to "Señal", "full" to "Cobertura", "cell" to "Red", "alt2" to "2 barras"),
    );

    /** Option currently resolved for [id]; unknown/stale ids fall back to the designed default. */
    fun option(id: String?): IconOption = options.firstOrNull { it.id == id } ?: options.first { it.id == defaultOption }
}

// Top-level builders (not in the enum companion, which is not initialized yet while enum entries run).
private fun iconOptions(vararg pairs: Pair<String, String>): List<IconOption> =
    pairs.map { IconOption(it.first, it.second) }

private fun lockOptions(): List<IconOption> = iconOptions(
    "padlock_anim" to "Candado animado",
    "lock" to "Candado clásico",
    "shield" to "Escudo",
    "vpn_key" to "Llave VPN",
    "key" to "Llave",
)

/**
 * Slots editable inline from the Home pill/alert switches: every real pill or alert row edits its own
 * icon there (tap the icon bubble) together with the right-hand tick where applicable.
 */
val HOME_EDITABLE_SLOTS: Set<IconSlot> by lazy {
    setOf(
    IconSlot.Charging,
    IconSlot.LowBattery,
    IconSlot.Flashlight,
    IconSlot.Volume,
    IconSlot.Navigation,
    IconSlot.IdleWeather,
    IconSlot.Message,
    IconSlot.Call,
    IconSlot.Tailscale,
    IconSlot.LockPulse,
    IconSlot.Wifi,
    IconSlot.Headphones,
    IconSlot.Bluetooth,
    IconSlot.Airplane,
    IconSlot.Dnd,
    IconSlot.Location,
    IconSlot.Usb,
    IconSlot.Hotspot,
    IconSlot.Nfc,
    IconSlot.PowerSave,
    IconSlot.Silent,
    IconSlot.Vibrate,
    IconSlot.MobileData,
    )
}

/** Slots without a Home switch (Lab/demo-only pills, media art…): listed under «Otros iconos» in Settings. */
val OTHER_ICON_SLOTS: List<IconSlot> by lazy { IconSlot.entries.filter { it !in HOME_EDITABLE_SLOTS } }

/**
 * What the per-pill editor opened from a Home row must show: the row's own [slot] (icon + colour) and/or
 * its own right-hand [tickSlot] section (glyph, chip shape, colour). Every tick-bearing row has its own
 * independent [TickSlot], so ticks are customized per pill (never globally in Appearance).
 */
data class IconEditTarget(
    val slot: IconSlot? = null,
    val tickSlot: TickSlot? = null,
) {
    val isValid: Boolean get() = slot != null || tickSlot != null
}

/** Spanish name of each independent tick owner (editor title / reset label). */
val TickSlot.label: String
    get() = when (this) {
        TickSlot.Charging -> "Carga"
        TickSlot.FullCharge -> "Aviso de carga completa"
        TickSlot.LowBattery -> "Aviso de batería baja"
        TickSlot.WhatsAppMessages -> "Mensajes de WhatsApp"
        TickSlot.TelegramMessages -> "Mensajes de Telegram"
        TickSlot.SignalMessages -> "Mensajes de Signal"
        TickSlot.DiscordMessages -> "Mensajes de Discord"
        TickSlot.XNotifications -> "Notificaciones de X"
        TickSlot.InstagramNotifications -> "Notificaciones de Instagram"
        TickSlot.ThreadsNotifications -> "Notificaciones de Threads"
        TickSlot.FacebookNotifications -> "Notificaciones de Facebook"
        TickSlot.TikTokNotifications -> "Notificaciones de TikTok"
        TickSlot.LinkedInNotifications -> "Notificaciones de LinkedIn"
        TickSlot.RedditNotifications -> "Notificaciones de Reddit"
        TickSlot.PinterestNotifications -> "Notificaciones de Pinterest"
        TickSlot.BlueskyNotifications -> "Notificaciones de Bluesky"
        TickSlot.MastodonNotifications -> "Notificaciones de Mastodon"
        TickSlot.Calls -> "Llamadas"
        TickSlot.WhatsAppCalls -> "Llamadas de WhatsApp"
        TickSlot.TelegramCalls -> "Llamadas de Telegram"
        TickSlot.SignalCalls -> "Llamadas de Signal"
        TickSlot.DiscordCalls -> "Llamadas de Discord"
        TickSlot.Notifications -> "Notificaciones"
        TickSlot.Browser -> "Navegador"
        TickSlot.Navigation -> "Navegación"
        TickSlot.LockPulse -> "Bloqueo y desbloqueo"
        TickSlot.Volume -> "Volumen"
        TickSlot.Timer -> "Temporizador"
        TickSlot.Wifi -> "Wi-Fi"
        TickSlot.Headphones -> "Auriculares"
        TickSlot.Bluetooth -> "Bluetooth"
        TickSlot.Airplane -> "Modo avión"
        TickSlot.Dnd -> "No molestar"
        TickSlot.Location -> "Ubicación (GPS)"
        TickSlot.Usb -> "USB"
        TickSlot.Hotspot -> "Punto de acceso"
        TickSlot.Nfc -> "NFC"
        TickSlot.PowerSave -> "Ahorro de batería"
        TickSlot.Silent -> "Modo silencio"
        TickSlot.Vibrate -> "Modo vibración"
        TickSlot.MobileData -> "Datos móviles"
    }

/** Glyph a tick owner uses before the user customizes it (low battery defaults to an alert symbol). */
val TickSlot.defaultTickGlyph: TickGlyph
    get() = when (this) {
        TickSlot.LowBattery -> TickGlyph.Alert
        else -> TickGlyph.Check
    }

/** Base tick style of a tick owner (designed default glyph in a round chip with automatic colour). */
fun TickSlot.defaultTickStyle(): TickStyle = TickStyle(glyph = defaultTickGlyph)

/** Resolved tick style for [tickSlot]: its own stored override, otherwise the slot default or legacy tick. */
fun IslandSettings.tickStyleFor(tickSlot: TickSlot?): TickStyle {
    val global = TickStyle(tickGlyph, tickShape, tickColor)
    if (tickSlot == null) return global
    tickStyles[tickSlot]?.let { return it }
    // Legacy global customisation still applies to every slot; an untouched global look lets each slot
    // keep its designed default (e.g. alert/exclamation on the low-battery notice).
    return if (global == TickStyle()) tickSlot.defaultTickStyle() else global
}

/** Stores [style] as the independent tick override of [tickSlot] (a default style clears it). */
fun IslandSettings.withTickStyle(tickSlot: TickSlot, style: TickStyle): IslandSettings = copy(
    tickStyles = if (style == tickSlot.defaultTickStyle()) tickStyles - tickSlot else tickStyles + (tickSlot to style),
)

/** Clears the tick override of [tickSlot] back to the slot default look. */
fun IslandSettings.resetTick(tickSlot: TickSlot): IslandSettings = copy(tickStyles = tickStyles - tickSlot)

/** True when [tickSlot]'s resolved tick differs from its designed default look. */
fun IslandSettings.isTickCustomized(tickSlot: TickSlot): Boolean =
    tickStyleFor(tickSlot) != tickSlot.defaultTickStyle()

/** Resolves which pill/row owns the tick of [alert] (explicit field first, then icon + brand). */
fun tickSlotFor(alert: IslandAlert): TickSlot? = when {
    alert.tickSlot != null -> alert.tickSlot
    alert.icon == AlertIcon.Bolt -> TickSlot.Charging
    alert.icon == AlertIcon.BatteryFull -> TickSlot.FullCharge
    alert.icon == AlertIcon.BatteryLow -> TickSlot.LowBattery
    alert.icon == AlertIcon.Message -> when (alert.brand) {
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
    }
    alert.icon == AlertIcon.Phone -> when (alert.brand) {
        ChatBrand.WhatsApp -> TickSlot.WhatsAppCalls
        ChatBrand.Telegram -> TickSlot.TelegramCalls
        ChatBrand.Signal -> TickSlot.SignalCalls
        ChatBrand.Discord -> TickSlot.DiscordCalls
        else -> TickSlot.Calls
    }
    alert.icon == AlertIcon.Check -> {
        val t = alert.title.lowercase()
        if (t.contains("carga") || t.contains("charged")) TickSlot.FullCharge else null
    }
    alert.icon == AlertIcon.Lock || alert.icon == AlertIcon.Unlock -> TickSlot.LockPulse
    alert.icon == AlertIcon.Volume -> TickSlot.Volume
    alert.icon == AlertIcon.Timer -> TickSlot.Timer
    alert.icon == AlertIcon.Wifi || alert.icon == AlertIcon.WifiOff -> TickSlot.Wifi
    alert.icon == AlertIcon.Headphones || alert.icon == AlertIcon.HeadphonesOff -> TickSlot.Headphones
    alert.icon == AlertIcon.Bluetooth || alert.icon == AlertIcon.BluetoothOff -> TickSlot.Bluetooth
    alert.icon == AlertIcon.Airplane || alert.icon == AlertIcon.AirplaneOff -> TickSlot.Airplane
    alert.icon == AlertIcon.Dnd || alert.icon == AlertIcon.DndOff -> TickSlot.Dnd
    alert.icon == AlertIcon.Location || alert.icon == AlertIcon.LocationOff -> TickSlot.Location
    alert.icon == AlertIcon.Usb || alert.icon == AlertIcon.UsbOff -> TickSlot.Usb
    alert.icon == AlertIcon.Hotspot || alert.icon == AlertIcon.HotspotOff -> TickSlot.Hotspot
    alert.icon == AlertIcon.Nfc || alert.icon == AlertIcon.NfcOff -> TickSlot.Nfc
    alert.icon == AlertIcon.PowerSave || alert.icon == AlertIcon.PowerSaveOff -> TickSlot.PowerSave
    alert.icon == AlertIcon.Silent -> TickSlot.Silent
    alert.icon == AlertIcon.Vibrate -> TickSlot.Vibrate
    alert.icon == AlertIcon.MobileData || alert.icon == AlertIcon.MobileDataOff -> TickSlot.MobileData
    else -> null
}

/** Resolved glyph id for [slot] (persisted override or the slot default). */
fun IslandSettings.iconOptionId(slot: IconSlot): String = slot.option(iconChoices[slot]).id

/** Resolved colour override for [slot]; [IconColorOption.Auto] means "keep the designed colour". */
fun IslandSettings.iconColorOption(slot: IconSlot): IconColorOption = iconColors[slot] ?: IconColorOption.Auto

/** True when [slot] uses anything other than its designed glyph + automatic colour. */
fun IslandSettings.isSlotCustomized(slot: IconSlot): Boolean =
    iconOptionId(slot) != slot.defaultOption || iconColorOption(slot) != IconColorOption.Auto

/** True when the tick differs from the original check-in-a-circle look. */
fun IslandSettings.isTickCustomized(): Boolean =
    tickGlyph != TickGlyph.Check || tickShape != TickShape.Circle || tickColor != IconColorOption.Auto

/** Clears a single slot override (glyph + colour) back to its designed defaults. */
fun IslandSettings.resetSlot(slot: IconSlot): IslandSettings = copy(
    iconChoices = iconChoices - slot,
    iconColors = iconColors - slot,
)

/** Clears every icon + tick customization without touching any other setting. */
fun IslandSettings.resetIconCustomization(): IslandSettings = copy(
    tickGlyph = TickGlyph.Check,
    tickShape = TickShape.Circle,
    tickColor = IconColorOption.Auto,
    tickStyles = emptyMap(),
    iconChoices = emptyMap(),
    iconColors = emptyMap(),
    pillCustomizations = emptyMap(),
)
