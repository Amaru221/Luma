package com.floatingisland.core.model

/**
 * Every live activity the island can host. [rank] is the base priority used by the state machine:
 * lower value = more urgent. Media paused is demoted by one rank in [priority].
 */
enum class IslandKind(val rank: Int) {
    Call(0),
    Navigation(10),
    /**
     * Compact transient notices (battery, system status, feedback): appear briefly as the main pill,
     * preempting charging/music/notifications but never calls or navigation.
     */
    Notice(15),
    /**
     * Pinned connectivity control (Tailscale): ranks right below calls/navigation while the VPN is
     * connected. When disconnected its effective priority is Idle + 1 (see [priority]) so it never
     * covers the resting Idle pill.
     */
    Tailscale(19),
    Charging(20),
    Flashlight(21),
    Recording(22),
    Timer(23),
    Volume(24),
    Controls(26),
    Barcode(27),
    Music(30),
    Transfer(40),
    Notification(50),
    Notes(55),
    AppSearch(56),
    AppDrawer(57),
    Idle(60),
}

/**
 * Immutable description of what the island is showing. Payloads are immutable snapshots; the coordinator
 * sends [com.floatingisland.core.machine.IslandIntent.Update] to refresh them (timer tick, seek, battery %).
 */
sealed interface IslandItem {
    val key: String
    val kind: IslandKind

    /** Identity used to dedupe queue entries and to decide "update in place" vs "new event". */
    val identity: String get() = key
}

data class MusicItem(
    override val key: String = "music",
    val title: String,
    val artist: String,
    val album: String = "",
    val positionMs: Long,
    val durationMs: Long,
    val isPlaying: Boolean,
    val accent: Long,
    val accentSecondary: Long,
    /** Opaque key into the app-side artwork store (real album art). Null = generated vinyl fallback. */
    val artworkId: String? = null,
    /** Local shuffle mode toggle (the framework MediaController exposes no shuffle getter). */
    val isShuffled: Boolean = false,
    /** Local repeat mode cycle: 0 = off, 1 = repeat all, 2 = repeat one. */
    val repeatMode: Int = 0,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Music
    val progress: Float get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

/** In-flight Tailscale action shown as a loading transition until the VPN state confirms it. */
enum class TailscaleTransition { Connecting, Disconnecting }

/**
 * Tailscale control pill: a pinned principal control that stays available while the Home switch is on.
 * [connected] mirrors the real VPN state (ConnectivityManager TRANSPORT_VPN owned by
 * com.tailscale.ipn); tapping connect / disconnect sends Tailscale's automation broadcasts and sets
 * [pending] while the VPN acknowledges the action (the widget shows a loading transition until the
 * real state changes or the timeout clears it).
 * While disconnected it ranks below Idle (see [priority]), so with the Idle pill enabled the island rests
 * on Idle and Tailscale Off stays in the queue until the user swipes or opens the stack to connect it.
 * While connecting it keeps the connected rank so the loading widget never yields to Idle mid-transition.
 */
data class TailscaleItem(
    override val key: String = "tailscale",
    val connected: Boolean = false,
    val pending: TailscaleTransition? = null,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Tailscale

    /** Connected for presence/priority purposes: also true while a connect action is in flight. */
    val effectiveConnected: Boolean get() = connected || pending == TailscaleTransition.Connecting

    /** True while the widget must show the loading transition instead of the settled state. */
    val transitioning: Boolean get() = pending != null
}

/** Phone call phase shown by the call pill. */
enum class CallState { Ringing, Active }

/**
 * Where the call comes from: the phone/SIM telephony stack or a VoIP app (WhatsApp, Telegram).
 * [accent] is the brand colour used by the call card/pill identity and the incoming call pulse;
 * [shortLabel] is the compact tag shown on the right wing while ringing for phone calls. VoIP origins
 * (WhatsApp, Telegram) keep these aliases for compatibility but render their brand icon instead of "WA"/"TG".
 */
enum class CallOrigin(val label: String, val accent: Long, val shortLabel: String) {
    Phone("Teléfono", 0xFF66E09AL, "Tlf"),
    WhatsApp("WhatsApp", 0xFF25D366L, "WA"),
    Telegram("Telegram", 0xFF2AABEEL, "TG"),
    Signal("Signal", 0xFF3A76F0L, "SG"),
    Discord("Discord", 0xFF5865F2L, "DC"),
}

/**
 * Real phone/WhatsApp call pill (TelephonyCallback or WhatsApp call notification): shows a handset or
 * video glyph + caller / elapsed time while the call lasts. Rank 0 like a call: preempts every other
 * item and stays until the call ends; expanding it offers answer / hang up / mute controls (it never
 * auto-dismisses).
 */
data class CallItem(
    override val key: String = "call",
    val callerName: String = "",
    val phoneNumber: String = "",
    val state: CallState = CallState.Active,
    val durationMs: Long = 0L,
    val muted: Boolean = false,
    val origin: CallOrigin = CallOrigin.Phone,
    val isVideo: Boolean = false,
    /** False when the VoIP call notification offers no mute/unmute action (hide the Mute button). */
    val canMute: Boolean = true,
    /** Bumped when a new incoming call starts ringing, so the compact pill replays its entrance once. */
    val entranceNonce: Long = 0L,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Call
    val displayName: String
        get() = callerName.ifBlank {
            phoneNumber.ifBlank {
                when {
                    origin != CallOrigin.Phone && state == CallState.Ringing -> "Llamada entrante de ${origin.label}"
                    origin != CallOrigin.Phone -> "Llamada de ${origin.label}"
                    state == CallState.Ringing -> "Llamada entrante"
                    else -> "Llamada telefónica"
                }
            }
        }

    /** Short caller label shown on the compact ringing pill (name, number or generic origin label). */
    val ringingLabel: String
        get() = callerName.trim().ifBlank {
            phoneNumber.trim().ifBlank { origin.label }
        }
}

data class ChargingItem(
    override val key: String = "charging",
    val percent: Int,
    val isCharging: Boolean = true,
    val watts: Float = 24.0f,
    val volts: Float = 4.12f,
    val tempC: Float = 31.5f,
    val minutesToFull: Int = 45,
    val batteryTempC: Float = 31.5f,
    /** Bumped when the charger is connected, so the compact pill replays its entrance once. */
    val entranceNonce: Long = 0L,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Charging
}

data class FlashlightItem(
    override val key: String = "flashlight",
    val brightness: Float = 0.8f,
    val isOn: Boolean = true,
    /** False when the flash HAL reports a single strength level (no lumen/brightness control). */
    val brightnessAdjustable: Boolean = true,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Flashlight
}

/** Chat/social apps with a known brand glyph (drawn by default on their message/call pills). */
enum class ChatBrand {
    WhatsApp, Telegram, Signal, Discord, X, Instagram,
    Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky, Mastodon,
}

/**
 * Independent right-hand tick owners: every pill / alert row customizes its own tick glyph, chip shape
 * and colour (persisted per slot in DataStore), so e.g. the WhatsApp message tick and the Telegram
 * message tick can look different.
 */
enum class TickSlot {
    Charging, FullCharge, LowBattery,
    WhatsAppMessages, TelegramMessages, SignalMessages, DiscordMessages,
    XNotifications, InstagramNotifications,
    ThreadsNotifications, FacebookNotifications, TikTokNotifications, LinkedInNotifications,
    RedditNotifications, PinterestNotifications, BlueskyNotifications, MastodonNotifications,
    Calls, WhatsAppCalls, TelegramCalls, SignalCalls, DiscordCalls,
    Notifications, Browser, Navigation, LockPulse,
    Volume, Timer,
    Wifi, Headphones, Bluetooth, Airplane, Dnd, Location, Usb, Hotspot, Nfc, PowerSave, Silent, Vibrate, MobileData,
}

data class NotificationItem(
    override val key: String = "notification:cat",
    val appLabel: String = "Messages",
    val sender: String,
    val message: String,
    val timeLabel: String = "ahora",
    val accent: Long = 0xFF7FD8A4,
    val avatarText: String = sender.take(1).uppercase(),
    val unreadCount: Int = 1,
    /**
     * Real notification actions (direct intents only, never RemoteInput). Empty = demo reply flow
     * (simulated "Reply" / "Mark as read"); non-empty = rendered as real action pills.
     */
    val actions: List<NotificationAction> = emptyList(),
    /** WhatsApp / Telegram / Signal / Discord identity: their brand logo replaces the sender initial in pill and card. */
    val brand: ChatBrand? = null,
    /** Key of a contact photo in the in-memory artwork store (null when the notification carries no image). */
    val avatarPhotoId: String? = null,
    /** True when the compact pill displays the sender's name on its right wing (grows the capsule to fit it). */
    val pillShowsSenderName: Boolean = false,
    /**
     * True when the compact camera-hole pill shows the unread message counter ("1 mensaje" /
     * "N mensajes" localized) on its right wing. The geometry widens both wings for the longest
     * supported language so the label is never ellipsized; Name/Photo modes set it to false.
     */
    val pillShowsCounter: Boolean = true,
    /** Bumped for each new post, so the compact pill replays its entrance animation on every new message. */
    val entranceNonce: Long = 0L,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Notification
}

data class NotificationAction(
    val id: String,
    val label: String,
    /** True when the action carries a RemoteInput: tapping it opens the inline reply surface (N1). */
    val isReply: Boolean = false,
)

data class RecordingItem(
    override val key: String = "recording",
    val elapsedMs: Long,
    val isPaused: Boolean = false,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Recording
}

data class TimerItem(
    override val key: String = "timer",
    val remainingMs: Long,
    val totalMs: Long,
    val isRunning: Boolean = true,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Timer
    val progress: Float get() = if (totalMs <= 0L) 0f else (1f - remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
}

/** Stopwatch tool widget: elapsed time counting up with pause/resume and reset. */
data class StopwatchItem(
    override val key: String = "stopwatch",
    val elapsedMs: Long = 0L,
    val isRunning: Boolean = true,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Timer
}

data class IdleItem(
    override val key: String = "idle",
    val time: String = "9:41",
    val date: String = "Mar, 23 dic",
    val temperatureC: Int = 22,
    val condition: String = "Despejado",
    val weatherLocation: String = "Newcastle",
    /** Real battery level shown on the right wing of the camera-hole capsule when known. */
    val batteryPercent: Int? = null,
    /** Time-of-day greeting shown on the clock line (updated with the real clock in the overlay). */
    val greeting: String = "Buenas noches",
    /** Weather-card details; synced from the phone's weather app notification when available. */
    val feelsLikeC: Int? = 22,
    val highC: Int? = 25,
    val lowC: Int? = 15,
    val humidityPercent: Int? = 54,
    val windKmh: Int? = 8,
    val uvIndex: Int? = 3,
    val uvLabel: String? = "Moderado",
    /** App label that supplied the weather (e.g. "Weather"), null = built-in demo data. */
    val weatherSource: String? = null,
    /**
     * Day/night flag from the weather provider (Open-Meteo `is_day`). Null when the source does not
     * report it (phone weather notifications, Demo); the card then derives night from [time].
     */
    val isDay: Boolean? = null,
    /**
     * N16: optional per-widget content override. Null = use the main settings Idle style; extra
     * simultaneous Idle widgets (keys "idle:clock" / "idle:weather") carry their own style so they render
     * as dedicated Clock / Weather widgets in the same stage/queue.
     */
    val widgetStyle: IdleWidgetStyle? = null,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Idle
}

/** Quick controls grid. [activeToggles] uses ids: wifi, bluetooth, flashlight, dnd, airplane, dark. */
data class QuickControlsItem(
    override val key: String = "controls",
    val activeToggles: Set<String> = setOf("wifi", "bluetooth"),
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Controls
}

/** Media volume state. [level] is 0..1; [muted] silences it without losing the level. */
data class VolumeItem(
    override val key: String = "volume",
    val level: Float = 0.65f,
    val muted: Boolean = false,
    val outputLabel: String = "Phone speaker",
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Volume
    val effectiveLevel: Float get() = if (muted) 0f else level.coerceIn(0f, 1f)
}

/** Download / transfer progress. */
data class TransferItem(
    override val key: String = "transfer",
    val appLabel: String = "Google Play Store",
    val fileName: String = "Skyline Racer",
    val progress: Float = 0.42f,
    val speedLabel: String = "3.2 MB/s",
    val etaLabel: String = "51 s left",
    val paused: Boolean = false,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Transfer
    val safeProgress: Float get() = progress.coerceIn(0f, 1f)
    val isComplete: Boolean get() = safeProgress >= 1f
}

/** Barcode / QR style card (drawn procedurally from [code]). */
data class BarcodeItem(
    override val key: String = "barcode",
    val title: String = "Boarding pass",
    val subtitle: String = "LIS → MAD · Seat 14A",
    val code: String = "ISL 2026 0042 7",
    val badge: String = "Gate B12",
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Barcode
    val shortCode: String get() = code.filter { it.isLetterOrDigit() }.takeLast(4)
}

data class NoteEntry(val text: String, val done: Boolean = false)

/** Checklist widget with togglable rows. */
data class NotesItem(
    override val key: String = "notes",
    val title: String = "Groceries",
    val entries: List<NoteEntry> = listOf(
        NoteEntry("Milk", done = true),
        NoteEntry("Bread", done = true),
        NoteEntry("Butter"),
        NoteEntry("Cheese"),
    ),
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Notes
    val doneCount: Int get() = entries.count { it.done }
}

/** Turn-by-turn navigation card. */
data class NavigationItem(
    override val key: String = "navigation",
    val maneuver: String = "Turn right",
    val road: String = "Av. de la Constitución",
    val distance: String = "350 m",
    val totalKm: Float = 4.2f,
    val remainingMin: Int = 8,
    val eta: String = "12:48",
    val progress: Float = 0.58f,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Navigation
    val safeProgress: Float get() = progress.coerceIn(0f, 1f)
    val remainingKm: Float get() = (totalKm * (1f - safeProgress)).coerceAtLeast(0f)
}

data class AppShortcut(
    val id: String,
    val label: String,
    val accent: Long,
    val iconKey: String,
)

/** App search / quick launch card with a simulated query field and suggested apps. */
data class AppSearchItem(
    override val key: String = "search",
    val query: String = "bo",
    val shortcuts: List<AppShortcut> = listOf(
        AppShortcut("music", "Music", 0xFF9BE8BD, "music"),
        AppShortcut("maps", "Maps", 0xFF9AD7FF, "map"),
        AppShortcut("photos", "Photos", 0xFFFFB27D, "photo"),
        AppShortcut("notes", "Notes", 0xFFFFD27D, "note"),
        AppShortcut("browser", "Browser", 0xFFC7B8FF, "browser"),
    ),
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.AppSearch
}

/**
 * A short attention pulse rendered at compact size (charger plugged, low battery, volume…).
 *
 * Two families:
 *  - **Text pulse** ([status] = false): icon bubble on the left, [title] in the middle and the animated
 *    tick on the right (e.g. "Charger connected").
 *  - **Status pulse** ([status] = true): no text — the icon glyph sits on one wing and the animated tick
 *    on the opposite wing (lock/unlock, Wi-Fi, headphones, Bluetooth, airplane, DND, location, USB…).
 *    [active] tells whether the state was turned on / connected (true) or turned off / disconnected.
 */
data class IslandAlert(
    val title: String,
    val icon: AlertIcon,
    val accent: Long,
    val holdMs: Long = 2_400L,
    val status: Boolean = false,
    val active: Boolean = true,
    /**
     * Optional per-emission serial. When non-zero it makes [contentKey] unique for this pulse, so a repeated
     * pulse (e.g. "Locked" re-emitted when the phone wakes still locked, or "Unlocked" right after) is a new
     * alert for the state machine: its hold timer restarts and the padlock, tick and entrance effect replay.
     */
    val serial: Long = 0L,
    /** WhatsApp / Telegram identity so their message pulse shows the brand logo instead of a plain chat glyph. */
    val brand: ChatBrand? = null,
    val tickSlot: TickSlot? = null,
) {
    /** Stable identity of the pulse content (status pulses have no title, so icon + state identify them). */
    val contentKey: String
        get() {
            val base = if (status || title.isEmpty()) "status:${icon.name}:$active" else "text:$title:$icon"
            return if (serial != 0L) "$base:$serial" else base
        }
}

enum class AlertIcon {
    Bolt, BatteryFull, BatteryLow, Volume, Check, Timer, Info, Message, Phone, Lock, Unlock,
    // System status pulses (on / off pairs).
    Wifi, WifiOff,
    Headphones, HeadphonesOff,
    Bluetooth, BluetoothOff,
    Airplane, AirplaneOff,
    Dnd, DndOff,
    Location, LocationOff,
    Usb, UsbOff,
    Hotspot, HotspotOff,
    Nfc, NfcOff,
    PowerSave, PowerSaveOff,
    Silent, Vibrate,
    MobileData, MobileDataOff,
}

/**
 * Phase 2 main-pill replacement for the old secondary alert pulse: a transient compact pill carrying
 * the same [IslandAlert] payload (icon, optional title, accent, tick slot, status/active) and rendered
 * with the existing alert pill glyphs/tick. One fixed key so consecutive notices update in place and
 * replay their tick/entrance through [entranceNonce].
 */
data class NoticeItem(
    override val key: String = "notice",
    val alert: IslandAlert,
    val entranceNonce: Long = 0L,
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.Notice
}
