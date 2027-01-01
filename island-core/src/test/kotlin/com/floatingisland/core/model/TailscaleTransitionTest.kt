package com.floatingisland.core.model

import com.floatingisland.core.machine.PillOrder
import com.floatingisland.core.motion.IslandDimens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TailscaleTransitionTest {

    private val connecting = TailscaleItem(connected = false, pending = TailscaleTransition.Connecting)
    private val disconnecting = TailscaleItem(connected = true, pending = TailscaleTransition.Disconnecting)
    private val connected = TailscaleItem(connected = true)
    private val disconnected = TailscaleItem(connected = false)

    @Test
    fun `effective connected covers connecting and the settled on state`() {
        assertTrue(connecting.effectiveConnected)
        assertTrue(disconnecting.effectiveConnected)
        assertTrue(connected.effectiveConnected)
        assertFalse(disconnected.effectiveConnected)
        assertTrue(connecting.transitioning)
        assertTrue(disconnecting.transitioning)
        assertFalse(connected.transitioning)
    }

    @Test
    fun `connecting keeps the connected priority so it never yields to idle mid transition`() {
        val idle = IdleItem()
        assertEquals(connected.priority(), connecting.priority())
        assertTrue(connecting.priority() < idle.priority())
        assertTrue(disconnecting.priority() < idle.priority())
    }

    @Test
    fun `free pill order follows the same transition rules`() {
        val order = PillOrder.Default
        assertEquals(order.rankOf(connected), order.rankOf(connecting))
        assertEquals(order.rankOf(connecting), order.rankOf(disconnecting))
        assertTrue(order.rankOf(disconnecting) < order.rankOf(IdleItem()))
        assertTrue(order.rankOf(disconnected) > order.rankOf(IdleItem()))
    }

    @Test
    fun `loading transition uses the wider compact pill and keeps the hole capsule width`() {
        assertEquals(96f, IslandDimens.compactWidth(disconnected))
        assertEquals(116f, IslandDimens.compactWidth(connecting))
        assertEquals(116f, IslandDimens.compactWidth(disconnecting))
        assertEquals(
            IslandDimens.compactWidthWithHole(disconnected, 22f),
            IslandDimens.compactWidthWithHole(connecting, 22f),
        )
    }
}
