package com.floatingisland.app.ui.island

import androidx.compose.runtime.Immutable

/** Interactions fired from inside the expanded cards. The host decides what to do (update payload, dismiss…). */
@Immutable
data class IslandCallbacks(
    val onTogglePlay: () -> Unit = {},
    val onSeek: (Float) -> Unit = {},
    val onSkipNext: () -> Unit = {},
    val onSkipPrevious: () -> Unit = {},
    val onShuffleToggle: () -> Unit = {},
    val onRepeatToggle: () -> Unit = {},
    val onBrightness: (Float) -> Unit = {},
    val onPowerToggle: () -> Unit = {},
    val onNotificationReply: () -> Unit = {},
    /** Real inline reply action (RemoteInput): opens the reply surface for this action id. */
    val onNotificationReplyAction: (String) -> Unit = {},
    val onNotificationRead: () -> Unit = {},
    /** Real notification actions (direct PendingIntent actions or "__dismiss"). */
    val onNotificationAction: (String) -> Unit = {},
    val onToggleRecording: () -> Unit = {},
    val onStopRecording: () -> Unit = {},
    val onToggleTimer: () -> Unit = {},
    val onResetTimer: () -> Unit = {},
    val onDismissCard: () -> Unit = {},
    val onLongPress: () -> Unit = {},
    /** Quick controls grid: toggles id (wifi, bluetooth, flashlight, dnd, airplane, dark). */
    val onQuickAction: (String) -> Unit = {},
    val onVolumeChange: (Float) -> Unit = {},
    val onVolumeMuteToggle: () -> Unit = {},
    val onTransferTogglePause: () -> Unit = {},
    val onTransferCancel: () -> Unit = {},
    /** Notes checklist row toggle. */
    val onNoteToggle: (Int) -> Unit = {},
    /** App search quick launch. */
    val onAppLaunch: (String) -> Unit = {},
    /** Long-press app drawer: opens the shortcut identified by its stable id (`tool:...` / `app:...`). */
    val onDrawerEntry: (String) -> Unit = {},
    /** Stopwatch tool widget: pause/resume and reset to 00:00. */
    val onToggleStopwatch: () -> Unit = {},
    val onResetStopwatch: () -> Unit = {},
    /** Weather chip in the Idle card: launches the phone's weather app. */
    val onOpenWeather: () -> Unit = {},
    /** Real phone-call card: answer a ringing call, hang up / reject, toggle microphone mute. */
    val onCallAnswer: () -> Unit = {},
    val onCallHangUp: () -> Unit = {},
    val onCallMuteToggle: () -> Unit = {},
    /** Tailscale control pill: connect / disconnect the VPN and open the Tailscale app. */
    val onTailscaleToggle: () -> Unit = {},
    val onTailscaleOpen: () -> Unit = {},
)
