package com.floatingisland.app.events

import com.floatingisland.core.model.NotificationAction
import com.floatingisland.core.model.VolumeItem

/** Snapshot of a real media session, mapped to [com.floatingisland.core.model.MusicItem] by the overlay. */
data class MediaSnapshot(
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val artworkId: String?,
    val accent: Long,
    val accentSecondary: Long,
    val isShuffled: Boolean = false,
    val repeatMode: Int = 0,
)

/** One real notification after filtering (own app / ongoing / summaries / media style are removed). */
data class GroupedNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val accent: Long,
    val actions: List<NotificationAction>,
    /** Cached contact photo key (sender Person icon / notification large icon) when the app provides one. */
    val avatarPhotoId: String? = null,
)

/** All active notifications of one app collapsed into a single island card. */
data class NotificationGroup(
    val packageName: String,
    val appLabel: String,
    val latest: GroupedNotification,
    val count: Int,
)

/** Real phone/WhatsApp-call state mapped to [com.floatingisland.core.model.CallItem] by the overlay. */
data class CallSnapshot(
    val ringing: Boolean,
    val callerName: String,
    val phoneNumber: String,
    /** Milliseconds since the call went off-hook (0 while ringing). */
    val durationMs: Long = 0L,
    val muted: Boolean = false,
    /** Call source (phone SIM vs WhatsApp voice/video call). */
    val origin: com.floatingisland.core.model.CallOrigin = com.floatingisland.core.model.CallOrigin.Phone,
    val isVideo: Boolean = false,
    /** Stable island item key: "call" for phone calls, "call:whatsapp" for WhatsApp calls. */
    val key: String = "call",
    /** False when the VoIP call notification has no mute/unmute action. */
    val canMute: Boolean = true,
) {
    val displayName: String get() = callerName
}

/** Tailscale availability + real VPN state (TRANSPORT_VPN owned by com.tailscale.ipn). */
data class TailscaleState(
    val installed: Boolean = false,
    val connected: Boolean = false,
    /** Loading transition while a connect/disconnect action is waiting for Tailscale's confirmation. */
    val pending: com.floatingisland.core.model.TailscaleTransition? = null,
)

/** Events emitted by the real sources and consumed by the overlay (and anything else that listens). */
sealed interface IslandEvent {
    /** Tailscale installed / connected state changed (drives the pinned Tailscale control pill). */
    data class TailscaleChanged(
        val installed: Boolean,
        val connected: Boolean,
        val pending: com.floatingisland.core.model.TailscaleTransition? = null,
    ) : IslandEvent
    /** Snapshot = call started/updated; null = ended for [key] ("call" phone, "call:whatsapp" WA). */
    data class CallChanged(val snapshot: CallSnapshot?, val key: String = snapshot?.key ?: "call") : IslandEvent
    data class MediaChanged(val snapshot: MediaSnapshot) : IslandEvent
    data object MediaGone : IslandEvent
    data class NotificationGroupChanged(val group: NotificationGroup, val isNewPost: Boolean) : IslandEvent
    data class NotificationGroupRemoved(val packageName: String) : IslandEvent
    data class TorchChanged(
        val available: Boolean,
        val on: Boolean,
        val brightness: Float = 1f,
        /** True when the device supports variable torch strength (brightness slider works). */
        val brightnessSupported: Boolean = true,
    ) : IslandEvent
    /** The system media volume changed outside the island (hardware keys, system panel). */
    data class VolumeChanged(val item: VolumeItem) : IslandEvent
    /** An inline RemoteInput reply was sent (or failed to send) for [packageName]. */
    data class ReplyFinished(val packageName: String, val success: Boolean) : IslandEvent
    /** The phone's weather app posted a new weather reading. */
    data class WeatherChanged(val reading: WeatherReading) : IslandEvent
    /** A system state changed (Wi-Fi, headphones, Bluetooth, airplane, DND, location, USB…). */
    data class SystemStatusChanged(val status: SystemStatus, val on: Boolean) : IslandEvent
    /** N2: Do Not Disturb state changed (drives notification pill gating in the overlay). */
    data class DndChanged(val active: Boolean) : IslandEvent
}

/** UI-facing live status shown in the "Live" tab. */
data class LiveStatus(
    val notificationAccess: Boolean = false,
    val mediaTitle: String? = null,
    val mediaArtist: String? = null,
    val mediaPlaying: Boolean = false,
    val torchAvailable: Boolean = false,
    val torchOn: Boolean = false,
    val torchBrightness: Float = 1f,
    val torchBrightnessSupported: Boolean = false,
    val notificationsSeen: Int = 0,
    val lastNotificationApp: String? = null,
    val notificationListenerConnected: Boolean = false,
    /** Last text received by the inline-reply test notification (RemoteInput round trip). */
    val lastReply: String? = null,
    /** Latest weather reading synced from the phone's weather app (or the weather test). */
    val weatherTemperatureC: Int? = null,
    val weatherCondition: String? = null,
    val weatherLocation: String? = null,
    val weatherSourceApp: String? = null,
    /** "IP" or "GPS" for Open-Meteo readings; null when the phone weather app supplied the reading. */
    val weatherLocationSource: String? = null,
    /** Phone call source (TelephonyCallback) status. */
    val callPermissionGranted: Boolean = false,
    val callRinging: Boolean = false,
    val callActive: Boolean = false,
    val callCaller: String? = null,
    val callDurationMs: Long = 0L,
    val callMuted: Boolean = false,
    /** Call origin (phone telephony by default, or WhatsApp calls). */
    val callOrigin: com.floatingisland.core.model.CallOrigin = com.floatingisland.core.model.CallOrigin.Phone,
    val callIsVideo: Boolean = false,
    val callCanMute: Boolean = true,
    /** Last text captured by the WhatsApp message test receiver (RemoteInput round trip). */
    val lastWhatsAppReply: String? = null,
    /** Last text captured by the Telegram message test receiver (RemoteInput round trip). */
    val lastTelegramReply: String? = null,
    /** Last text captured by the Signal message test receiver (RemoteInput round trip). */
    val lastSignalReply: String? = null,
    /** Last text captured by the Discord message test receiver (RemoteInput round trip). */
    val lastDiscordReply: String? = null,
    /** Last text captured by the X notification test receiver (RemoteInput round trip). */
    val lastXReply: String? = null,
    /** Last text captured by the Instagram notification test receiver (RemoteInput round trip). */
    val lastInstagramReply: String? = null,
    val lastThreadsReply: String? = null,
    val lastFacebookReply: String? = null,
    val lastTikTokReply: String? = null,
    val lastLinkedInReply: String? = null,
    val lastRedditReply: String? = null,
    val lastPinterestReply: String? = null,
    val lastBlueskyReply: String? = null,
    val lastMastodonReply: String? = null,
    /** Tailscale control pill status. */
    val tailscaleInstalled: Boolean = false,
    val tailscaleConnected: Boolean = false,
    /** N2: current system Do Not Disturb filter (shown in Live so the rule can be verified). */
    val dndActive: Boolean = false,
)
