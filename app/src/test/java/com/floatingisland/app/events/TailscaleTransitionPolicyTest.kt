package com.floatingisland.app.events

import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TailscaleTransition
import com.floatingisland.core.model.priority
import com.floatingisland.core.model.IdleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TailscaleTransitionPolicyTest {

    @Test
    fun `pending transition matches the requested target`() {
        assertEquals(TailscaleTransition.Connecting, TailscaleTransitionPolicy.pendingFor(true))
        assertEquals(TailscaleTransition.Disconnecting, TailscaleTransitionPolicy.pendingFor(false))
        assertTrue(TailscaleTransitionPolicy.targetConnected(TailscaleTransition.Connecting))
        assertFalse(TailscaleTransitionPolicy.targetConnected(TailscaleTransition.Disconnecting))
    }

    @Test
    fun `connecting stays pending until the VPN connects`() {
        val pending = TailscaleTransition.Connecting
        assertEquals(pending, TailscaleTransitionPolicy.resolve(pending, connected = false))
        assertNull(TailscaleTransitionPolicy.resolve(pending, connected = true))
    }

    @Test
    fun `disconnecting stays pending until the VPN disconnects`() {
        val pending = TailscaleTransition.Disconnecting
        assertEquals(pending, TailscaleTransitionPolicy.resolve(pending, connected = true))
        assertNull(TailscaleTransitionPolicy.resolve(pending, connected = false))
    }

    @Test
    fun `no pending transition stays null and timeout is finite`() {
        assertNull(TailscaleTransitionPolicy.resolve(null, connected = false))
        assertNull(TailscaleTransitionPolicy.resolve(null, connected = true))
        assertTrue(TailscaleTransitionPolicy.TIMEOUT_MS > 0L)
    }

    @Test
    fun `connecting item keeps connected presence and outranks idle while loading`() {
        val connecting = TailscaleItem(key = "tailscale", connected = false, pending = TailscaleTransition.Connecting)
        val idle = IdleItem()
        assertTrue(connecting.effectiveConnected)
        assertTrue(connecting.transitioning)
        assertTrue(connecting.priority() < idle.priority())
        assertTrue(PresencePolicy.tailscaleHandover(connecting, null, idlePillEnabled = true, chosenByUser = false) == null)
    }

    @Test
    fun `disconnecting item stays connected for presence until the real state changes`() {
        val disconnecting = TailscaleItem(key = "tailscale", connected = true, pending = TailscaleTransition.Disconnecting)
        assertTrue(disconnecting.effectiveConnected)
        assertTrue(disconnecting.transitioning)
        assertNull(PresencePolicy.tailscaleHandover(disconnecting, IdleItem(), idlePillEnabled = true, chosenByUser = false))
        val settledOff = disconnecting.copy(connected = false, pending = null)
        assertFalse(settledOff.effectiveConnected)
        assertFalse(settledOff.transitioning)
    }
}
