package com.floatingisland.core.machine

import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IdleWidgetStyle
import com.floatingisland.core.model.IslandAlert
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
import com.floatingisland.core.model.priority
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PillOrderTest {

    private val call = CallItem(callerName = "Ana")
    private val navigation = NavigationItem()
    private val notice = NoticeItem(alert = IslandAlert("Aviso", AlertIcon.Info, 0xFF9AD7FF, 1_800L))
    private val tailscaleOn = TailscaleItem(connected = true)
    private val tailscaleOff = TailscaleItem(connected = false)
    private val charging = ChargingItem(percent = 76)
    private val flashlight = FlashlightItem()
    private val recording = RecordingItem(elapsedMs = 14_000)
    private val timer = TimerItem(remainingMs = 272_000, totalMs = 300_000)
    private val volume = VolumeItem(level = 0.4f)
    private val controls = QuickControlsItem()
    private val barcode = BarcodeItem()
    private val music = MusicItem(
        title = "Drive", artist = "Lumen", positionMs = 12_000, durationMs = 180_000,
        isPlaying = true, accent = 0xFFE58B5A, accentSecondary = 0xFF8E3B46,
    )
    private val transfer = TransferItem()
    private val notification = NotificationItem(sender = "Cat", message = "Hi")
    private val notes = NotesItem()
    private val search = AppSearchItem()
    private val idle = IdleItem()
    private val extraClock = IdleItem(key = "idle:clock", widgetStyle = IdleWidgetStyle.Clock)
    private val extraWeather = IdleItem(key = "idle:weather", widgetStyle = IdleWidgetStyle.Weather)

    @Test
    fun `default order matches the legacy fixed priority ranking`() {
        val items: List<IslandItem> = listOf(
            call, navigation, notice, tailscaleOn, tailscaleOff, charging, flashlight, recording,
            timer, volume, controls, barcode, music, music.copy(isPlaying = false), transfer,
            notification, notes, search, idle, extraClock, extraWeather,
        )
        assertEquals(
            items.sortedBy { it.priority() }.map { it.key },
            items.sortedBy { PillOrder.Default.rankOf(it) }.map { it.key },
        )
        // Extra Idle widgets stay behind the primary Idle and behind disconnected Tailscale.
        assertTrue(PillOrder.Default.rankOf(idle) < PillOrder.Default.rankOf(extraClock))
        assertTrue(PillOrder.Default.rankOf(tailscaleOff) < PillOrder.Default.rankOf(extraClock))
        assertEquals(IslandKind.entries.size, PillOrder.DEFAULT_KINDS.size)
        assertEquals(IslandKind.entries.map { it.name }, PillOrder.DEFAULT_KINDS.map { it.name })
    }

    @Test
    fun `normalized decodes saved names dropping unknowns and appending missing kinds`() {
        val decoded = PillOrder.normalized(listOf("Charging", "Bogus", "Charging", "Call"))
        assertEquals(IslandKind.entries.size, decoded.kinds.size)
        assertEquals(IslandKind.Charging, decoded.kinds[0])
        assertEquals(IslandKind.Call, decoded.kinds[1])
        assertFalse(decoded.isDefault)
        assertEquals(setOf<IslandKind>(*IslandKind.entries.toTypedArray()), decoded.kinds.toSet())
        // Unknown-only or empty saved lists fall back to the recommended order.
        assertTrue(PillOrder.normalized(emptyList()).isDefault)
        assertTrue(PillOrder.normalized(listOf("Nope")).isDefault)
        // Reordering every kind is preserved verbatim.
        val reversed = IslandKind.entries.reversed().map { it.name }
        assertEquals(IslandKind.entries.reversed(), PillOrder.normalized(reversed).kinds)
    }

    @Test
    fun `moved shifts a kind one position and clamps at the ends`() {
        val movedUp = PillOrder.moved(PillOrder.Default, IslandKind.Charging, -1)
        val idxCharging = PillOrder.DEFAULT_KINDS.indexOf(IslandKind.Charging)
        assertEquals(IslandKind.Charging, movedUp.kinds[idxCharging - 1])
        assertEquals(IslandKind.Tailscale, movedUp.kinds[idxCharging])
        val movedDown = PillOrder.moved(movedUp, IslandKind.Charging, 1)
        assertEquals(PillOrder.DEFAULT_KINDS, movedDown.kinds)
        // Out-of-range moves clamp and become no-ops.
        val top = PillOrder.moved(PillOrder.Default, PillOrder.DEFAULT_KINDS.first(), -1)
        assertTrue(top.isDefault)
        val bottom = PillOrder.moved(PillOrder.Default, PillOrder.DEFAULT_KINDS.last(), 1)
        assertTrue(bottom.isDefault)
        // Missing kind is ignored.
        val custom = PillOrder(listOf(IslandKind.Call))
        assertEquals(custom, PillOrder.moved(custom, IslandKind.Music, 1))
    }

    @Test
    fun `custom order changes which pill preempts the active one`() {
        // User moves Notifications above Calls.
        val order = PillOrder.moved(
            PillOrder.moved(PillOrder.Default, IslandKind.Notification, -13),
            IslandKind.Call,
            1,
        )
        assertTrue(order.rankOf(notification) < order.rankOf(call))
        val state = reduce(IslandState.Hidden, IslandIntent.Show(call))
        val preempted = reduce(state, IslandIntent.Show(notification), order)
        assertEquals(IslandState.Compact(notification, listOf(call)), preempted)
        // Default order keeps the call in front and queues the notification.
        val fallback = reduce(state, IslandIntent.Show(notification))
        assertEquals(IslandState.Compact(call, listOf(notification)), fallback)
    }

    @Test
    fun `custom order sorts new queued items without touching the active one`() {
        // User moves Music above Charging (Music already ranks below Charging in the default list).
        val musicIdx = PillOrder.DEFAULT_KINDS.indexOf(IslandKind.Music)
        val chargingIdx = PillOrder.DEFAULT_KINDS.indexOf(IslandKind.Charging)
        var order = PillOrder.Default
        repeat(musicIdx - chargingIdx) { order = PillOrder.moved(order, IslandKind.Music, -1) }
        assertTrue(order.rankOf(music) < order.rankOf(charging))

        val callState = reduce(IslandState.Hidden, IslandIntent.Show(call))
        val withCharging = reduce(callState, IslandIntent.Show(charging), order)
        val withMusic = reduce(withCharging, IslandIntent.Show(music), order)
        assertEquals(IslandState.Compact(call, listOf(music, charging)), withMusic)
        // Default order queues charging before music.
        val defaultState = IslandReducer.reduce(
            IslandReducer.reduce(IslandReducer.reduce(IslandState.Hidden, IslandIntent.Show(call)), IslandIntent.Show(charging)),
            IslandIntent.Show(music),
        )
        assertEquals(IslandState.Compact(call, listOf(charging, music)), defaultState)
    }

    @Test
    fun `idle moved above charging keeps resting idle in front and extras stay in its band`() {
        var order = PillOrder.Default
        repeat(PillOrder.DEFAULT_KINDS.indexOf(IslandKind.Idle)) {
            order = PillOrder.moved(order, IslandKind.Idle, -1)
        }
        assertEquals(IslandKind.Idle, order.kinds.first())
        assertTrue(order.rankOf(call) < order.rankOf(charging))
        assertTrue(order.rankOf(extraClock) < order.rankOf(call))

        // Idle ranked above Charging: charging queues behind instead of preempting the resting pill.
        val resting = reduce(
            reduce(IslandState.Hidden, IslandIntent.Focus(idle), order),
            IslandIntent.Show(charging),
            order,
        )
        assertEquals(IslandState.Compact(idle, listOf(charging)), resting)
        // A simultaneous Idle widget joins the same band right after the primary Idle, before charging.
        val withExtras = reduce(resting, IslandIntent.Show(extraClock), order)
        assertEquals(IslandState.Compact(idle, listOf(extraClock, charging)), withExtras)
        // Default order keeps the original behaviour: charging preempts the resting Idle.
        val default = reduce(reduce(IslandState.Hidden, IslandIntent.Focus(idle)), IslandIntent.Show(charging))
        assertEquals(IslandState.Compact(charging, emptyList()), default)

        // N3 Restore respects the custom order: the resting Idle keeps the front over a saved charging pill.
        val resynced = reduce(withExtras, IslandIntent.Restore("charging", listOf("charging")), order)
        assertEquals(IslandState.Compact(idle, listOf(charging)), reduce(IslandState.Compact(idle, listOf(charging)), IslandIntent.Restore("charging", emptyList()), order))
        assertTrue(resynced is IslandState.Compact && resynced.active == idle)
        // Default order still restores the saved pill over the resting Idle.
        val defaultRestored = reduce(
            IslandState.Compact(idle, listOf(charging)),
            IslandIntent.Restore("charging", emptyList()),
        )
        assertEquals(IslandState.Compact(charging, emptyList()), defaultRestored)
    }

    @Test
    fun `extra idle widgets queue behind the primary idle and never displace it`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Focus(idle))
        val withClock = reduce(state, IslandIntent.Show(extraClock))
        assertEquals(IslandState.Compact(idle, listOf(extraClock)), withClock)
        val withWeather = reduce(withClock, IslandIntent.Show(extraWeather))
        assertEquals(IslandState.Compact(idle, listOf(extraClock, extraWeather)), withWeather)

        // A real pill still preempts the resting pill; the extra Idle widgets wait in the queue.
        val withCharging = reduce(withWeather, IslandIntent.Show(charging))
        assertEquals(IslandState.Compact(charging, listOf(extraClock, extraWeather)), withCharging)

        // When the real pill ends, the primary resting Idle comes back in front and the extras stay queued.
        val backToRest = reduce(withCharging, IslandIntent.Remove("charging"))
        assertEquals(IslandState.Compact(idle, listOf(extraClock, extraWeather)), backToRest)
    }

    @Test
    fun `extra idle widgets rotate with lateral swipes and expanded stack`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Focus(idle))
        val withExtras = reduce(
            reduce(state, IslandIntent.Show(extraClock)),
            IslandIntent.Show(extraWeather),
        )
        val cycled = reduce(
            withExtras,
            IslandIntent.Cycle(SwipeDirection.Next, includeIdle = true, idleItem = idle),
        )
        assertEquals(IslandState.Compact(extraClock, listOf(extraWeather, idle)), cycled)
        // Primary Idle is only injected once even with simultaneous Idle widgets present.
        val fromCall = reduce(IslandState.Hidden, IslandIntent.Show(call))
        val queuedIdle = reduce(
            reduce(fromCall, IslandIntent.Show(extraClock)),
            IslandIntent.Cycle(SwipeDirection.Next, includeIdle = true, idleItem = idle),
        )
        assertEquals(IslandState.Compact(extraClock, listOf(idle, call)), queuedIdle)
        // Promoting an extra Idle from the expanded stack works like any queued widget.
        val expanded = reduce(withExtras, IslandIntent.Tap)
        val promoted = reduce(expanded, IslandIntent.PromoteQueued(0))
        assertEquals(IslandState.Expanded(extraClock, listOf(extraWeather)), promoted)
    }

    @Test
    fun `dismissing an extra idle falls back to the primary idle`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Focus(idle))
        val withExtras = reduce(
            reduce(state, IslandIntent.Show(extraClock)),
            IslandIntent.Show(extraWeather),
        )
        // Active primary Idle + extras queued: dismissing the resting pill still hides the island.
        val dismissed = reduce(withExtras, IslandIntent.DismissActive)
        assertTrue(dismissed is IslandState.Dismissing)
        assertEquals(DismissTarget.Hidden, (dismissed as IslandState.Dismissing).target)
        // Removing the primary fallback never promotes an extra Idle over it.
        val removedMain = reduce(withExtras, IslandIntent.Remove("idle"))
        assertEquals(IslandState.Compact(idle, listOf(extraClock, extraWeather)), removedMain)
    }

    private fun reduce(
        state: IslandState,
        intent: IslandIntent,
        order: PillOrder = PillOrder.Default,
    ): IslandState = IslandReducer.reduce(state, intent, order)
}
