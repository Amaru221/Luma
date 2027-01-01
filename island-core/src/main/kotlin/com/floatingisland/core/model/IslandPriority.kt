package com.floatingisland.core.model

/** Priority of an item at this instant. Lower value wins. */
fun IslandItem.priority(): Int = when (this) {
    is CallItem -> IslandKind.Call.rank
    // Tailscale is a top principal only while the VPN is connected. Disconnected it is just an idle
    // control: it ranks below Idle (60) and every real pill, so with the Idle pill enabled the resting
    // island stays on Idle and Tailscale Off waits in the queue (one swipe / tap on the stack away).
    is TailscaleItem -> if (effectiveConnected) IslandKind.Tailscale.rank else IslandKind.Idle.rank + 1
    is MusicItem -> if (isPlaying) IslandKind.Music.rank else IslandKind.Music.rank + 1
    is ChargingItem -> if (isCharging) IslandKind.Charging.rank else IslandKind.Charging.rank + 1
    is FlashlightItem -> if (isOn) IslandKind.Flashlight.rank else IslandKind.Flashlight.rank + 1
    is RecordingItem -> if (isPaused) IslandKind.Recording.rank + 1 else IslandKind.Recording.rank
    is TimerItem -> if (isRunning) IslandKind.Timer.rank else IslandKind.Timer.rank + 1
    is StopwatchItem -> if (isRunning) IslandKind.Timer.rank else IslandKind.Timer.rank + 1
    is VolumeItem -> IslandKind.Volume.rank
    is QuickControlsItem -> IslandKind.Controls.rank
    is BarcodeItem -> IslandKind.Barcode.rank
    is TransferItem -> if (paused || isComplete) IslandKind.Transfer.rank + 1 else IslandKind.Transfer.rank
    is NavigationItem -> IslandKind.Navigation.rank
    is NoticeItem -> IslandKind.Notice.rank
    is NotesItem -> IslandKind.Notes.rank
    is AppSearchItem -> IslandKind.AppSearch.rank
    is AppDrawerItem -> IslandKind.AppDrawer.rank
    is NotificationItem -> IslandKind.Notification.rank
    // N16: the primary fallback Idle keeps its rank; extra simultaneous Idle widgets queue right behind
    // it (and behind Tailscale Off) so they never displace the main resting widget.
    is IdleItem -> if (key == "idle") IslandKind.Idle.rank else IslandKind.Idle.rank + 2
}
