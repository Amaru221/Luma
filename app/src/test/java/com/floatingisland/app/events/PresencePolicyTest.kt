package com.floatingisland.app.events

import com.floatingisland.app.data.IslandSettings
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.model.priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresencePolicyTest {

    private val call = CallItem(callerName = "Ana", state = CallState.Active, durationMs = 12_000L)
    private val ringing = CallItem(callerName = "Ana", state = CallState.Ringing)
    private val charging = ChargingItem(percent = 60)
    private val torch = FlashlightItem(brightness = 0.8f, isOn = true)
    private val music = MusicItem(title = "Song", artist = "Artist", positionMs = 0, durationMs = 180_000, isPlaying = true, accent = 0, accentSecondary = 0)
    private val notification = NotificationItem(sender = "Cat", message = "Hi")
    private val volume = VolumeItem(level = 0.5f)
    private val idle = IdleItem()
    private val tailscaleOn = TailscaleItem(connected = true)
    private val tailscaleOff = TailscaleItem(connected = false)

    @Test
    fun `call music charging and flashlight are principals and never auto release`() {
        listOf(call, ringing, music, charging, torch, tailscaleOn, tailscaleOff).forEach {
            assertTrue("${it.key} must be principal", PresencePolicy.isPrincipal(it))
            assertNull("${it.key} must not auto release", PresencePolicy.autoReleaseMs(it))
            assertFalse(PresencePolicy.isTransient(it))
        }
    }

    @Test
    fun `notifications and volume are transient with a bounded stay`() {
        assertTrue(PresencePolicy.isTransient(notification))
        assertEquals(PresencePolicy.NOTIFICATION_STAY_MS, PresencePolicy.autoReleaseMs(notification))
        // N2: the notification TTL is configurable; explicit value overrides the default stay.
        assertEquals(10_000L, PresencePolicy.autoReleaseMs(notification, notificationStayMs = 10_000L))
        assertTrue(PresencePolicy.isTransient(volume))
        assertEquals(PresencePolicy.VOLUME_HUD_MS, PresencePolicy.autoReleaseMs(volume))
        // other cards (demo widgets, navigation, notes…) keep their previous behaviour
        listOf(idle).forEach {
            assertFalse(PresencePolicy.isPrincipal(it))
            assertFalse(PresencePolicy.isTransient(it))
            assertNull(PresencePolicy.autoReleaseMs(it))
        }
        assertNotNull(PresencePolicy.autoReleaseMs(notification))
    }

    @Test
    fun `priority order keeps calls above every other pill and principals above notifications`() {
        // Tailscale On is a top principal right above charging; Tailscale Off (R35) ranks below Idle so it
        // never covers the resting Idle pill (it stays reachable with a swipe / the expanded stack).
        val ordered = listOf(ringing, call, tailscaleOn, charging, torch, music, notification, idle, tailscaleOff)
        ordered.forEachIndexed { i, a ->
            ordered.drop(i + 1).forEach { b ->
                assertTrue("${a.key} (${a.priority()}) should win over ${b.key} (${b.priority()})", a.priority() <= b.priority())
            }
        }
        assertEquals(0, call.priority())
        assertEquals(0, ringing.priority())
        assertTrue(charging.priority() < music.priority())
        assertTrue(torch.priority() < music.priority())
        assertTrue(music.priority() < notification.priority())
        assertTrue(notification.priority() < idle.priority())
        assertTrue(idle.priority() < tailscaleOff.priority())
    }

    @Test
    fun `expanded notification pauses its countdown only while it is the active card being read`() {
        assertTrue(PresencePolicy.isBeingRead("notification:cat", "notification:cat"))
        assertFalse(PresencePolicy.isBeingRead("notification:dog", "notification:cat"))
        assertFalse(PresencePolicy.isBeingRead(null, "notification:cat"))
        assertTrue(PresencePolicy.countdownStepMs() in 100L..1_000L)
    }

    @Test
    fun `calls pill switch gates only the call item`() {
        val on = IslandSettings.DEFAULTS
        assertTrue(PillPolicy.isItemEnabled(call, on))
        assertFalse(PillPolicy.isItemEnabled(call, on.copy(pillCallsEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(music, on.copy(pillCallsEnabled = false)))
    }

    @Test
    fun `tailscale control is a principal gated only by its own switch`() {
        assertTrue(PresencePolicy.isPrincipal(tailscaleOn))
        assertTrue(PresencePolicy.isPrincipal(tailscaleOff))
        assertNull(PresencePolicy.autoReleaseMs(tailscaleOn))
        // R48: Tailscale is opt-in by default; enabling the switch shows it.
        assertFalse(PillPolicy.isItemEnabled(tailscaleOn, IslandSettings.DEFAULTS))
        val tailscaleOnSettings = IslandSettings.DEFAULTS.copy(tailscalePillEnabled = true)
        assertTrue(PillPolicy.isItemEnabled(tailscaleOn, tailscaleOnSettings))
        assertFalse(PillPolicy.isItemEnabled(tailscaleOn, tailscaleOnSettings.copy(tailscalePillEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(charging, IslandSettings.DEFAULTS.copy(tailscalePillEnabled = false)))
        assertTrue(call.priority() < tailscaleOn.priority())
        assertTrue(tailscaleOn.priority() < charging.priority())
        // Disconnected Tailscale is still pinned (never auto-dismissed) but never outranks Idle.
        assertTrue(tailscaleOff.priority() > idle.priority())
        assertTrue(tailscaleOff.priority() > notification.priority())
    }

    @Test
    fun `tailscale off handover lets the user browse to it with a swipe and never gets stuck`() {
        // Automatic Tailscale Off always yields to a real queued pill, even with Idle enabled.
        assertEquals(charging, PresencePolicy.tailscaleHandover(tailscaleOff, charging, idlePillEnabled = true, chosenByUser = false))
        // Automatic Tailscale Off with an empty queue falls back to Idle when enabled, or stays if Idle is off.
        assertEquals(idle, PresencePolicy.tailscaleHandover(tailscaleOff, null, idlePillEnabled = true, chosenByUser = false))
        assertNull(PresencePolicy.tailscaleHandover(tailscaleOff, null, idlePillEnabled = false, chosenByUser = false))

        // The user swiped/promoted Tailscale Off on purpose (R36): it stays in front while there is another
        // queued pill to swipe back to (charging, music, Idle…), so every active pill can be viewed.
        assertNull(PresencePolicy.tailscaleHandover(tailscaleOff, charging, idlePillEnabled = true, chosenByUser = true))
        assertNull(PresencePolicy.tailscaleHandover(tailscaleOff, idle, idlePillEnabled = true, chosenByUser = true))
        // If that queue empties (e.g. unplugging removes charging), it yields to Idle instead of trapping the user.
        assertEquals(idle, PresencePolicy.tailscaleHandover(tailscaleOff, null, idlePillEnabled = true, chosenByUser = true))
        assertNull(PresencePolicy.tailscaleHandover(tailscaleOff, null, idlePillEnabled = false, chosenByUser = true))

        // Connected Tailscale is a normal principal: nothing to hand over.
        assertNull(PresencePolicy.tailscaleHandover(tailscaleOn, charging, idlePillEnabled = true, chosenByUser = false))
    }

    @Test
    fun `notifications and the volume HUD take the front over principals but never over calls or navigation`() {
        // R62 (E6): notifications briefly replace charging, music, flashlight and connected Tailscale.
        assertTrue(PresencePolicy.takesFrontOverPrincipal(notification, charging))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(notification, music))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(notification, torch))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(notification, tailscaleOn))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(notification, RecordingItem(elapsedMs = 1_000)))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(notification, TimerItem(remainingMs = 1_000, totalMs = 2_000)))
        assertFalse(PresencePolicy.takesFrontOverPrincipal(notification, call))
        assertFalse(PresencePolicy.takesFrontOverPrincipal(notification, NavigationItem()))
        // A notification never displaces another notification (Show keeps the newest-first rule).
        assertFalse(PresencePolicy.takesFrontOverPrincipal(notification, notification.copy(sender = "Other")))

        // The volume HUD is always visible except over calls / navigation (including over flashlight/timer).
        assertTrue(PresencePolicy.takesFrontOverPrincipal(volume, charging))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(volume, music))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(volume, torch))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(volume, tailscaleOn))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(volume, RecordingItem(elapsedMs = 1_000)))
        assertTrue(PresencePolicy.takesFrontOverPrincipal(volume, TimerItem(remainingMs = 1_000, totalMs = 2_000)))
        assertFalse(PresencePolicy.takesFrontOverPrincipal(volume, call))
        assertFalse(PresencePolicy.takesFrontOverPrincipal(volume, NavigationItem()))

        // The flashlight still takes the front over charging, but not over a call.
        assertTrue(PresencePolicy.takesFrontOverPrincipal(torch, charging))
        assertFalse(PresencePolicy.takesFrontOverPrincipal(torch, call))
    }
}
