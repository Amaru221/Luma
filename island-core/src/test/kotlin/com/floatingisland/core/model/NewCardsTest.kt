package com.floatingisland.core.model

import com.floatingisland.core.motion.IslandDimens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NewCardsTest {

    private val volume = VolumeItem()
    private val controls = QuickControlsItem()
    private val transfer = TransferItem()

    @Test
    fun `priority order places volume and controls above music and transfer below`() {
        assertEquals(24, volume.priority())
        assertEquals(26, controls.priority())
        assertEquals(40, transfer.priority())
        assertTrue(volume.priority() < controls.priority())
        assertTrue(controls.priority() < IslandKind.Music.rank)
        assertTrue(transfer.priority() > IslandKind.Music.rank)
        assertTrue(transfer.priority() < IslandKind.Notification.rank)
    }

    @Test
    fun `paused or completed transfer is demoted`() {
        assertEquals(41, transfer.copy(paused = true).priority())
        assertEquals(41, transfer.copy(progress = 1f).priority())
    }

    @Test
    fun `volume effective level respects mute`() {
        assertEquals(0.65f, volume.effectiveLevel)
        assertEquals(0f, volume.copy(muted = true).effectiveLevel)
        assertEquals(1f, volume.copy(level = 2f).effectiveLevel)
    }

    @Test
    fun `transfer progress is clamped and complete flag follows it`() {
        assertEquals(0f, transfer.copy(progress = -1f).safeProgress)
        assertEquals(1f, transfer.copy(progress = 3f).safeProgress)
        assertTrue(transfer.copy(progress = 1f).isComplete)
        assertTrue(!transfer.isComplete)
    }

    @Test
    fun `new cards have sensible compact and expanded geometry`() {
        for ((item, compactW, cardH) in listOf(
            Triple(volume, 96f, 156f),
            Triple(controls, 92f, 196f),
            Triple(transfer, 104f, 148f),
        )) {
            assertEquals(compactW, IslandDimens.compactWidth(item))
            assertEquals(cardH, IslandDimens.expandedHeight(item))
            assertTrue(IslandDimens.compactWidth(item) >= IslandDimens.COMPACT_MIN_WIDTH)
            assertTrue(IslandDimens.expandedHeight(item) > IslandDimens.COMPACT_HEIGHT)
        }
    }
}
