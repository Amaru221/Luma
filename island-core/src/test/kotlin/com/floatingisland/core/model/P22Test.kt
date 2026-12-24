package com.floatingisland.core.model

import com.floatingisland.core.machine.DismissTarget
import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandReducer
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.motion.IslandDimens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class P22Test {

    private val music = MusicItem(
        title = "Midnight Drive", artist = "Lumen", positionMs = 0, durationMs = 200_000,
        isPlaying = true, accent = 0xFFFFB27D, accentSecondary = 0xFFB0446B,
    )
    private val charging = ChargingItem(percent = 76)
    private val notification = NotificationItem(sender = "Cat", message = "Hello")
    private val idle = IdleItem()
    private val barcode = BarcodeItem()
    private val notes = NotesItem()
    private val navigation = NavigationItem()
    private val search = AppSearchItem()

    @Test
    fun `priorities of p22 items follow the contract`() {
        assertEquals(10, navigation.priority())
        assertEquals(27, barcode.priority())
        assertEquals(55, notes.priority())
        assertEquals(56, search.priority())
        assertTrue(navigation.priority() < charging.priority())
        assertTrue(barcode.priority() < music.priority())
        assertTrue(notes.priority() < search.priority())
        assertTrue(search.priority() < idle.priority())
    }

    @Test
    fun `barcode short code keeps last four alphanumerics`() {
        assertEquals("0427", BarcodeItem(code = "ISL 2026 0042 7").shortCode)
        assertEquals("A1B2", BarcodeItem(code = "x-A1B2!").shortCode)
    }

    @Test
    fun `notes done count and navigation remaining distance`() {
        assertEquals(2, notes.doneCount)
        val withEggs = notes.copy(entries = notes.entries + NoteEntry("Eggs"))
        assertEquals(5, withEggs.entries.size)
        assertEquals(2, withEggs.doneCount)
        assertEquals(4, notes.copy(entries = notes.entries.map { it.copy(done = true) }).doneCount)
        assertTrue(navigation.remainingKm > 0f && navigation.remainingKm < navigation.totalKm)
        assertEquals(0f, navigation.copy(progress = 2f).remainingKm)
        assertEquals(4.2f, navigation.copy(progress = -1f).remainingKm, 0.001f)
    }

    @Test
    fun `p22 geometry tokens are sane`() {
        assertEquals(98f, IslandDimens.compactWidth(barcode))
        assertEquals(164f, IslandDimens.expandedHeight(barcode))
        assertEquals(92f, IslandDimens.compactWidth(notes))
        assertEquals(212f, IslandDimens.expandedHeight(notes))
        assertEquals(100f, IslandDimens.compactWidth(navigation))
        assertEquals(152f, IslandDimens.expandedHeight(navigation))
        assertEquals(96f, IslandDimens.compactWidth(search))
        assertEquals(176f, IslandDimens.expandedHeight(search))
    }

    @Test
    fun `stack extra height accounts for gaps and caps visible mini cards`() {
        val mini = IslandDimens.STACK_MINI_HEIGHT
        val gap = IslandDimens.STACK_GAP
        val top = IslandDimens.STACK_TOP_GAP
        val bottom = IslandDimens.STACK_BOTTOM_PAD
        assertEquals(0f, IslandDimens.stackExtraHeight(0))
        assertEquals(top + mini + bottom, IslandDimens.stackExtraHeight(1))
        assertEquals(top + 2 * mini + gap + bottom, IslandDimens.stackExtraHeight(2))
        // Every queued item is shown (no cap at two mini-cards anymore).
        assertEquals(top + 5 * mini + 4 * gap + bottom, IslandDimens.stackExtraHeight(5))
    }

    @Test
    fun `promoteQueued swaps active with chosen and moves old active to queue front`() {
        val state = IslandState.Expanded(charging, listOf(music, notification))
        val promoted = IslandReducer.reduce(state, IslandIntent.PromoteQueued(1))
        assertEquals(
            IslandState.Expanded(notification, listOf(charging, music)),
            promoted,
        )
        val first = IslandReducer.reduce(state, IslandIntent.PromoteQueued(0))
        assertEquals(IslandState.Expanded(music, listOf(charging, notification)), first)
    }

    @Test
    fun `promoteQueued ignores invalid indices and non expanded states`() {
        val state = IslandState.Expanded(charging, listOf(music))
        assertEquals(state, IslandReducer.reduce(state, IslandIntent.PromoteQueued(-1)))
        assertEquals(state, IslandReducer.reduce(state, IslandIntent.PromoteQueued(1)))
        val compact = IslandState.Compact(charging, listOf(music))
        assertEquals(compact, IslandReducer.reduce(compact, IslandIntent.PromoteQueued(0)))
        val alert = IslandState.Alert(IslandAlert("Hi", AlertIcon.Info, 0xFF9AD7FF), music, listOf(notification))
        assertEquals(alert, IslandReducer.reduce(alert, IslandIntent.PromoteQueued(0)))
        val dismissing = IslandState.Dismissing(charging, listOf(music), DismissTarget.Compact, charging)
        assertEquals(dismissing, IslandReducer.reduce(dismissing, IslandIntent.PromoteQueued(0)))
    }

    @Test
    fun `promoting from an expanded idle drops idle instead of queueing it`() {
        val state = IslandState.Expanded(idle, listOf(music, notification))
        val promoted = IslandReducer.reduce(state, IslandIntent.PromoteQueued(1))
        assertEquals(IslandState.Expanded(notification, listOf(music)), promoted)
    }
}
