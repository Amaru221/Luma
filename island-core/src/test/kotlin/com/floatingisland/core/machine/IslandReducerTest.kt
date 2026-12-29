package com.floatingisland.core.machine

import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class IslandReducerTest {

    private val music = MusicItem(
        title = "Midnight Drive", artist = "Lumen", positionMs = 84_000, durationMs = 236_000,
        isPlaying = true, accent = 0xFFE58B5A, accentSecondary = 0xFF8E3B46,
    )
    private val musicPaused = music.copy(isPlaying = false)
    private val charging = ChargingItem(percent = 76)
    private val flashlight = FlashlightItem()
    private val notification = NotificationItem(sender = "Cat", message = "Hello, where is my food?")
    private val recording = RecordingItem(elapsedMs = 14_000)
    private val timer = TimerItem(remainingMs = 272_000, totalMs = 300_000)
    private val idle = IdleItem()

    private fun reduce(state: IslandState, vararg intents: IslandIntent): IslandState =
        intents.fold(state) { acc, intent -> IslandReducer.reduce(acc, intent) }

    // ------------------------------------------------------------ Show / priority

    @Test
    fun `show from hidden creates compact`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Show(music))
        assertEquals(IslandState.Compact(music), state)
    }

    @Test
    fun `higher priority preempts compact and queues previous active`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Show(charging),
        )
        assertEquals(IslandState.Compact(charging, listOf(music)), state)
    }

    @Test
    fun `lower priority queues without changing active`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(charging),
            IslandIntent.Show(music),
            IslandIntent.Show(notification),
        )
        val compact = assertIs<IslandState.Compact>(state)
        assertEquals(charging, compact.active)
        assertEquals(listOf(music, notification), compact.queue)
    }

    @Test
    fun `same key updates payload without queueing`() {
        val loud = music.copy(positionMs = 120_000)
        val state = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.Show(loud))
        assertEquals(IslandState.Compact(loud), state)
    }

    @Test
    fun `idle is fallback only and never queues over live content`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Show(idle),
        )
        assertEquals(IslandState.Compact(music), state)
    }

    @Test
    fun `paused music is demoted below playing music`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(musicPaused),
            IslandIntent.Show(flashlight),
        )
        assertEquals(IslandState.Compact(flashlight, listOf(musicPaused)), state)
    }

    @Test
    fun `equal priority newest notification wins and old one waits in queue`() {
        val other = NotificationItem(key = "notification:dog", sender = "Dog", message = "Walk?")
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(notification),
            IslandIntent.Show(other),
        )
        assertEquals(IslandState.Compact(other, listOf(notification)), state)
    }

    @Test
    fun `update refreshes queued item payload`() {
        val ticking = recording.copy(elapsedMs = 15_000)
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(flashlight),
            IslandIntent.Show(recording),
            IslandIntent.Update(ticking),
        )
        assertEquals(IslandState.Compact(flashlight, listOf(ticking)), state)
    }

    @Test
    fun `update ignores unknown keys`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.Update(charging))
        assertEquals(IslandState.Compact(music), state)
    }

    // ------------------------------------------------------------ Tap / expand / collapse

    @Test
    fun `tap expands compact preserving queue`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(notification),
            IslandIntent.Show(music),
            IslandIntent.Tap,
        )
        assertEquals(IslandState.Expanded(music, listOf(notification)), state)
    }

    @Test
    fun `collapse goes through dismissing then settles in compact`() {
        val dismissing = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Tap,
            IslandIntent.Collapse,
        )
        assertEquals(
            IslandState.Dismissing(music, emptyList(), DismissTarget.Compact, music),
            dismissing,
        )
        assertEquals(
            IslandState.Compact(music),
            reduce(dismissing, IslandIntent.TransitionFinished),
        )
    }

    @Test
    fun `tap on expanded collapses`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.Tap, IslandIntent.Tap)
        assertIs<IslandState.Dismissing>(state)
        assertEquals(DismissTarget.Compact, (state as IslandState.Dismissing).target)
    }

    @Test
    fun `tap during dismissing to compact reverses back to expanded`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Tap,
            IslandIntent.Collapse,
            IslandIntent.Tap,
        )
        assertEquals(IslandState.Expanded(music), state)
    }

    @Test
    fun `show during dismissing reverses to compact with new event winning by priority`() {
        val dismissing = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Tap,
            IslandIntent.Collapse,
        )
        val reversed = IslandReducer.reduce(dismissing, IslandIntent.Show(charging))
        assertEquals(IslandState.Compact(charging), reversed)
    }

    @Test
    fun `swipe up dismiss collapses keeping active item`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.Tap, IslandIntent.SwipeUpDismiss)
        assertEquals(IslandState.Dismissing(music, emptyList(), DismissTarget.Compact, music), state)
    }

    // ------------------------------------------------------------ Queue, cycle, dismiss

    @Test
    fun `horizontal cycle rotates compact active and queue`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(notification),
            IslandIntent.Show(charging),
            IslandIntent.Show(music),
        )
        // active charging, queue [music(30), notification(50)]
        assertEquals(IslandState.Compact(charging, listOf(music, notification)), state)
        val next = IslandReducer.reduce(state, IslandIntent.Cycle(SwipeDirection.Next))
        assertEquals(IslandState.Compact(music, listOf(notification, charging)), next)
        val previous = IslandReducer.reduce(state, IslandIntent.Cycle(SwipeDirection.Previous))
        assertEquals(IslandState.Compact(notification, listOf(charging, music)), previous)
    }

    @Test
    fun `cycle with single item is a no-op`() {
        val state = reduce(IslandState.Hidden, IslandIntent.Show(music))
        assertEquals(state, IslandReducer.reduce(state, IslandIntent.Cycle(SwipeDirection.Next)))
    }

    @Test
    fun `dismiss active expanded promotes next queued item to compact`() {
        val dismissing = reduce(
            IslandState.Hidden,
            IslandIntent.Show(notification),
            IslandIntent.Show(music),
            IslandIntent.Tap,
            IslandIntent.DismissActive,
        )
        assertEquals(
            IslandState.Dismissing(music, emptyList(), DismissTarget.Compact, notification),
            dismissing,
        )
        assertEquals(
            IslandState.Compact(notification),
            reduce(dismissing, IslandIntent.TransitionFinished),
        )
    }

    @Test
    fun `dismiss last active item falls back to idle`() {
        val dismissing = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Tap,
            IslandIntent.DismissActive,
        )
        assertEquals(IslandState.Dismissing(music, emptyList(), DismissTarget.Compact, IdleItem()), dismissing)
        val settled = reduce(dismissing, IslandIntent.TransitionFinished)
        assertEquals(IslandState.Compact(IdleItem()), settled)
    }

    @Test
    fun `dismiss idle expanded hides the island`() {
        val dismissing = reduce(
            IslandState.Hidden,
            IslandIntent.Show(idle),
            IslandIntent.Tap,
            IslandIntent.DismissActive,
        )
        assertEquals(IslandState.Dismissing(idle, emptyList(), DismissTarget.Hidden, null), dismissing)
        assertEquals(IslandState.Hidden, reduce(dismissing, IslandIntent.TransitionFinished))
    }

    @Test
    fun `dismiss compact promotes queued item or falls back to idle`() {
        val two = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Show(charging),
            IslandIntent.DismissActive,
        )
        assertEquals(IslandState.Compact(music), two)

        val one = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.DismissActive)
        assertEquals(IslandState.Compact(IdleItem()), one)
    }

    // ------------------------------------------------------------ Alerts

    @Test
    fun `pulse enters alert holding previous content and returns after hold timeout`() {
        val alert = IslandAlert("Charging", AlertIcon.Bolt, 0xFFFFC857)
        val pulsing = reduce(
            IslandState.Hidden,
            IslandIntent.Show(notification),
            IslandIntent.Show(music),
            IslandIntent.Pulse(alert),
        )
        assertEquals(IslandState.Alert(alert, music, listOf(notification)), pulsing)
        val back = IslandReducer.reduce(pulsing, IslandIntent.Timeout(TimeoutKind.AlertHold))
        assertEquals(IslandState.Compact(music, listOf(notification)), back)
    }

    @Test
    fun `pulse from expanded returns to compact after hold`() {
        val alert = IslandAlert("Low battery", AlertIcon.BatteryLow, 0xFFFF6B6B)
        val pulsing = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.Tap, IslandIntent.Pulse(alert))
        assertEquals(IslandState.Alert(alert, music, emptyList()), pulsing)
        assertEquals(
            IslandState.Compact(music),
            IslandReducer.reduce(pulsing, IslandIntent.Timeout(TimeoutKind.AlertHold)),
        )
    }

    @Test
    fun `tap on alert returns to compact immediately`() {
        val alert = IslandAlert("Volume", AlertIcon.Volume, 0xFF8AB4F8)
        val pulsing = reduce(IslandState.Hidden, IslandIntent.Show(charging), IslandIntent.Pulse(alert))
        assertEquals(
            IslandState.Compact(charging),
            IslandReducer.reduce(pulsing, IslandIntent.Tap),
        )
    }

    @Test
    fun `new event during alert is queued and surfaced only if no previous`() {
        val alert = IslandAlert("Bolt", AlertIcon.Bolt, 0xFFFFC857)
        val pulsing = IslandState.Alert(alert, previous = null, queue = emptyList())
        val withEvent = IslandReducer.reduce(pulsing, IslandIntent.Show(music))
        assertEquals(IslandState.Alert(alert, null, listOf(music)), withEvent)
        assertEquals(
            IslandState.Compact(music),
            IslandReducer.reduce(withEvent, IslandIntent.Timeout(TimeoutKind.AlertHold)),
        )
    }

    // ------------------------------------------------------------ Auto collapse, hide, remove, focus

    @Test
    fun `auto collapse timeout only affects expanded`() {
        val expanded = reduce(IslandState.Hidden, IslandIntent.Show(charging), IslandIntent.Tap)
        val collapsed = IslandReducer.reduce(expanded, IslandIntent.Timeout(TimeoutKind.AutoCollapse))
        assertEquals(IslandState.Dismissing(charging, emptyList(), DismissTarget.Compact, charging), collapsed)
        val compact = IslandState.Compact(charging)
        assertEquals(compact, IslandReducer.reduce(compact, IslandIntent.Timeout(TimeoutKind.AutoCollapse)))
    }

    @Test
    fun `hide from compact animates out and settles hidden`() {
        val dismissing = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.Hide)
        assertEquals(IslandState.Dismissing(music, emptyList(), DismissTarget.Hidden, null), dismissing)
        assertEquals(
            IslandState.Hidden,
            IslandReducer.reduce(dismissing, IslandIntent.TransitionFinished),
        )
    }

    @Test
    fun `show while hiding reverses to compact`() {
        val dismissing = reduce(IslandState.Hidden, IslandIntent.Show(music), IslandIntent.Hide)
        assertEquals(
            IslandState.Compact(music),
            IslandReducer.reduce(dismissing, IslandIntent.Show(music)),
        )
    }

    @Test
    fun `remove active compact promotes next queued item`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(notification),
            IslandIntent.Show(music),
            IslandIntent.Remove(music.key),
        )
        assertEquals(IslandState.Compact(notification), state)
    }

    @Test
    fun `remove active expanded promotes queued item into expanded`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(timer),
            IslandIntent.Show(recording),
            IslandIntent.Tap,
            IslandIntent.Remove(recording.key),
        )
        assertEquals(IslandState.Expanded(timer), state)
    }

    @Test
    fun `remove last live activity expanded collapses into idle pill`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(timer),
            IslandIntent.Tap,
            IslandIntent.Remove(timer.key),
        )
        assertEquals(IslandState.Dismissing(timer, emptyList(), DismissTarget.Compact, IdleItem()), state)
    }

    @Test
    fun `focus replaces active regardless of priority and clears it from queue`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(charging),
            IslandIntent.Show(music),
            IslandIntent.Focus(notification),
        )
        assertEquals(IslandState.Compact(notification, listOf(music)), state)
    }

    @Test
    fun `focusKeeping hands the front to the new item but keeps the old active in the queue`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(charging),
            IslandIntent.FocusKeeping(notification),
        )
        // The charging pill is still alive behind the notification: swipe cycles back to it.
        assertEquals(IslandState.Compact(notification, listOf(charging)), state)
        val cycled = IslandReducer.reduce(state, IslandIntent.Cycle(SwipeDirection.Next))
        assertEquals(IslandState.Compact(charging, listOf(notification)), cycled)
    }

    @Test
    fun `focusKeeping while expanded swaps card and keeps the previous card in the stack`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(charging),
            IslandIntent.Tap,
            IslandIntent.FocusKeeping(music),
        )
        assertEquals(IslandState.Expanded(music, listOf(charging)), state)
    }

    @Test
    fun `promoting a queued item to the front never leaves a duplicate copy in the queue`() {
        // Swipe to notification (music waits in the queue), then a fresh music snapshot wins the front again.
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(charging),
            IslandIntent.Show(music),
            IslandIntent.Show(notification),
            IslandIntent.Cycle(SwipeDirection.Previous),
            IslandIntent.Show(music.copy(positionMs = 99_000L)),
        )
        val compact = assertIs<IslandState.Compact>(state)
        assertEquals("music", compact.active.key)
        assertEquals(listOf("charging", notification.key), compact.queue.map { it.key })
    }

    @Test
    fun `focusKeeping never queues Idle and replaces same-key snapshots`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.FocusKeeping(IdleItem()),
            IslandIntent.FocusKeeping(music),
            IslandIntent.FocusKeeping(music.copy(isPlaying = false)),
        )
        assertEquals(IslandState.Compact(music.copy(isPlaying = false)), state)
    }

    @Test
    fun `focus while expanded swaps card content in place`() {
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(music),
            IslandIntent.Tap,
            IslandIntent.Focus(charging),
        )
        assertEquals(IslandState.Expanded(charging), state)
    }

    @Test
    fun `paused recording is demoted but still live`() {
        val paused = recording.copy(isPaused = true)
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Show(flashlight),
            IslandIntent.Show(paused),
        )
        val compact = assertIs<IslandState.Compact>(state)
        assertEquals(flashlight, compact.active)
        assertTrue(compact.queue.contains(paused))
    }

    // ------------------------------------------------------------ Tailscale Off vs Idle (R35)

    @Test
    fun `disconnected tailscale does not cover idle and waits in the queue`() {
        val tailscaleOff = TailscaleItem(connected = false)
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Focus(idle),
            IslandIntent.Show(tailscaleOff),
        )
        // Idle stays in front; Tailscale Off is queued behind it instead of replacing it.
        assertEquals(IslandState.Compact(idle, listOf(tailscaleOff)), state)
        // The user can still reach Tailscale Off with a swipe (or the expanded stack) and connect it.
        val swiped = reduce(state, IslandIntent.Cycle(SwipeDirection.Next))
        assertEquals(IslandState.Compact(tailscaleOff, listOf(idle)), swiped)
    }

    @Test
    fun `connected tailscale takes the front over idle and disconnected falls back below it`() {
        val tailscaleOn = TailscaleItem(connected = true)
        val tailscaleOff = TailscaleItem(connected = false)
        // Connecting while Idle is in front: Tailscale On preempts Idle (which is never queued).
        val on = reduce(IslandState.Hidden, IslandIntent.Focus(idle), IslandIntent.Show(tailscaleOn))
        assertEquals(IslandState.Compact(tailscaleOn), on)
        // Disconnecting is an in-place Update; once the overlay hands over, Idle returns in front with
        // Tailscale Off queued (FocusKeeping does not queue the Idle it replaces).
        val updated = reduce(on, IslandIntent.Update(tailscaleOff))
        assertEquals(IslandState.Compact(tailscaleOff), updated)
        val backToIdle = reduce(updated, IslandIntent.FocusKeeping(idle))
        assertEquals(IslandState.Compact(idle, listOf(tailscaleOff)), backToIdle)
    }

    @Test
    fun `a queued tailscale on outranks lower-priority pills once promoted with focusKeeping`() {
        val tailscaleOff = TailscaleItem(connected = false)
        val tailscaleOn = TailscaleItem(connected = true)
        val queued = reduce(
            IslandState.Hidden,
            IslandIntent.Focus(idle),
            IslandIntent.Show(tailscaleOff),
            IslandIntent.Update(tailscaleOn),
        )
        // Update re-sorts the queue snapshot (On is now 19) but keeps the active content until the
        // overlay promotes the best queued pill; FocusKeeping then swaps without dropping anything.
        val promoted = reduce(queued, IslandIntent.FocusKeeping(tailscaleOn))
        assertEquals(IslandState.Compact(tailscaleOn), promoted)
    }

    @Test
    fun `R56 cycle with includeIdle rotates Tailscale On, charging and the real Idle snapshot`() {
        val tailscaleOn = TailscaleItem(connected = true)
        val liveIdle = IdleItem(time = "13:20", batteryPercent = 47)
        val state = reduce(
            IslandState.Hidden,
            IslandIntent.Focus(liveIdle),
            IslandIntent.Show(tailscaleOn),
            IslandIntent.Show(charging),
        )
        // Tailscale On is active, charging queued, Idle is not queued (the resting fallback is implicit).
        assertEquals(IslandState.Compact(tailscaleOn, listOf(charging)), state)
        val toCharging = reduce(state, IslandIntent.Cycle(SwipeDirection.Next, includeIdle = true, idleItem = liveIdle))
        assertEquals(IslandState.Compact(charging, listOf(liveIdle, tailscaleOn)), toCharging)
        val toIdle = reduce(toCharging, IslandIntent.Cycle(SwipeDirection.Next, includeIdle = true, idleItem = liveIdle))
        assertEquals(IslandState.Compact(liveIdle, listOf(tailscaleOn, charging)), toIdle)
        val backToTailscale = reduce(toIdle, IslandIntent.Cycle(SwipeDirection.Next, includeIdle = true, idleItem = liveIdle))
        assertEquals(IslandState.Compact(tailscaleOn, listOf(charging, liveIdle)), backToTailscale)
        // Previous from Tailscale On lands straight on the clock.
        val previous = reduce(state, IslandIntent.Cycle(SwipeDirection.Previous, includeIdle = true, idleItem = liveIdle))
        assertEquals(IslandState.Compact(liveIdle, listOf(tailscaleOn, charging)), previous)
    }

    @Test
    fun `R56 cycle without includeIdle keeps the old behaviour and includeIdle never duplicates Idle`() {
        val tailscaleOn = TailscaleItem(connected = true)
        val state = reduce(IslandState.Hidden, IslandIntent.Focus(IdleItem(time = "13:20")), IslandIntent.Show(tailscaleOn))
        // Single active item, Idle excluded by default -> no-op (legacy behaviour).
        assertEquals(state, reduce(state, IslandIntent.Cycle(SwipeDirection.Next)))
        // includeIdle with Idle already in the queue does not add a second Idle entry.
        val queuedIdle = IslandState.Compact(tailscaleOn, listOf(IdleItem(time = "13:20"), charging))
        val cycled = reduce(
            queuedIdle,
            IslandIntent.Cycle(SwipeDirection.Next, includeIdle = true, idleItem = IdleItem(time = "13:21")),
        )
        assertEquals(IslandState.Compact(IdleItem(time = "13:20"), listOf(charging, tailscaleOn)), cycled)
        val cycledCompact = cycled as IslandState.Compact
        assertEquals(1, (listOf(cycledCompact.active) + cycledCompact.queue).count { it is IdleItem })
    }
}
