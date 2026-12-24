package com.floatingisland.core.model

/** Priority of an item at this instant. Lower value wins. */
fun IslandItem.priority(): Int = when (this) {
    is CallItem -> IslandKind.Call.rank
    is TailscaleItem -> IslandKind.Tailscale.rank
    is MusicItem -> if (isPlaying) IslandKind.Music.rank else IslandKind.Music.rank + 1
    is ChargingItem -> if (isCharging) IslandKind.Charging.rank else IslandKind.Charging.rank + 1
    is FlashlightItem -> if (isOn) IslandKind.Flashlight.rank else IslandKind.Flashlight.rank + 1
    is RecordingItem -> if (isPaused) IslandKind.Recording.rank + 1 else IslandKind.Recording.rank
    is TimerItem -> if (isRunning) IslandKind.Timer.rank else IslandKind.Timer.rank + 1
    is VolumeItem -> IslandKind.Volume.rank
    is QuickControlsItem -> IslandKind.Controls.rank
    is BarcodeItem -> IslandKind.Barcode.rank
    is TransferItem -> if (paused || isComplete) IslandKind.Transfer.rank + 1 else IslandKind.Transfer.rank
    is NavigationItem -> IslandKind.Navigation.rank
    is NotesItem -> IslandKind.Notes.rank
    is AppSearchItem -> IslandKind.AppSearch.rank
    is NotificationItem -> IslandKind.Notification.rank
    is IdleItem -> IslandKind.Idle.rank
}
