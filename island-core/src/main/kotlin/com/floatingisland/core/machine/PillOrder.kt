package com.floatingisland.core.machine

import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.IslandKind
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem

/**
 * Free ordering of pills/widgets (N16): a user-orderable list of [IslandKind]s used by the reducer
 * instead of the fixed kind rank. The default list is the existing recommended priority order, so
 * untouched installs behave exactly as before. Each kind gets a 100-point band (index * 100) and the
 * existing per-item state offsets (paused music +1, charging-off +1, extra Idle +2.) stay inside the
 * band, so reordering a kind (e.g. moving Idle to the top) keeps its state variants next to it instead
 * of leaking into the next kind's band.
 */
data class PillOrder(val kinds: List<IslandKind> = DEFAULT_KINDS) {

    val isDefault: Boolean get() = kinds == DEFAULT_KINDS

    /** Rank used by the reducer (lower wins). Unknown kinds fall back to their default position. */
    fun rankOf(item: IslandItem): Int {
        val (kind, offset) = when (item) {
            is CallItem -> IslandKind.Call to 0
            is NavigationItem -> IslandKind.Navigation to 0
            is NoticeItem -> IslandKind.Notice to 0
            is TailscaleItem -> if (item.effectiveConnected) IslandKind.Tailscale to 0 else IslandKind.Idle to 1
            is ChargingItem -> IslandKind.Charging to if (item.isCharging) 0 else 1
            is FlashlightItem -> IslandKind.Flashlight to if (item.isOn) 0 else 1
            is RecordingItem -> IslandKind.Recording to if (item.isPaused) 1 else 0
            is TimerItem -> IslandKind.Timer to if (item.isRunning) 0 else 1
            is com.floatingisland.core.model.StopwatchItem -> IslandKind.Timer to if (item.isRunning) 0 else 1
            is VolumeItem -> IslandKind.Volume to 0
            is QuickControlsItem -> IslandKind.Controls to 0
            is BarcodeItem -> IslandKind.Barcode to 0
            is MusicItem -> IslandKind.Music to if (item.isPlaying) 0 else 1
            is TransferItem -> IslandKind.Transfer to if (item.paused || item.isComplete) 1 else 0
            is NotificationItem -> IslandKind.Notification to 0
            is NotesItem -> IslandKind.Notes to 0
            is AppSearchItem -> IslandKind.AppSearch to 0
            is com.floatingisland.core.model.AppDrawerItem -> IslandKind.AppDrawer to 0
            is IdleItem -> IslandKind.Idle to if (item.key == "idle") 0 else 2
        }
        val index = kinds.indexOf(kind).let { if (it >= 0) it else DEFAULT_KINDS.indexOf(kind) }
        return index.coerceAtLeast(0) * RANK_BAND + offset
    }

    companion object {
        /** Distance between consecutive kinds; state offsets (+1/+2) always stay inside a band. */
        private const val RANK_BAND = 100

        /** Existing recommended priority order (Call > Navigation > Notice > Tailscale > Charging...). */
        val DEFAULT_KINDS: List<IslandKind> = IslandKind.entries.sortedBy { it.rank }

        val Default = PillOrder(DEFAULT_KINDS)

        /** Decodes persisted kind names, dropping unknown/duplicate names and appending missing kinds. */
        fun normalized(saved: List<String>): PillOrder {
            if (saved.isEmpty()) return Default
            val picked = ArrayList<IslandKind>(IslandKind.entries.size)
            saved.forEach { name ->
                val kind = runCatching { IslandKind.valueOf(name) }.getOrNull() ?: return@forEach
                if (kind !in picked) picked.add(kind)
            }
            DEFAULT_KINDS.forEach { kind -> if (kind !in picked) picked.add(kind) }
            return PillOrder(picked)
        }

        /** Moves [kind] by [delta] positions inside the list, clamped to the ends. */
        fun moved(order: PillOrder, kind: IslandKind, delta: Int): PillOrder {
            val list = order.kinds.toMutableList()
            val from = list.indexOf(kind)
            if (from < 0) return order
            val to = (from + delta).coerceIn(0, list.lastIndex)
            if (to == from) return order
            list.removeAt(from)
            list.add(to, kind)
            return PillOrder(list)
        }
    }
}
