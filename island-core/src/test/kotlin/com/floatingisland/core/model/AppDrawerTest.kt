package com.floatingisland.core.model

import com.floatingisland.core.machine.DismissTarget
import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandReducer
import com.floatingisland.core.machine.TimeoutKind
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.motion.IslandDimens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppDrawerTest {

    private val music = MusicItem(
        title = "Midnight Drive", artist = "Lumen", positionMs = 0, durationMs = 200_000,
        isPlaying = true, accent = 0xFFFFB27D, accentSecondary = 0xFFB0446B,
    )
    private val charging = ChargingItem(percent = 76)
    private val flashlight = FlashlightItem(isOn = true)
    private val entries = AppDrawerTool.entries.map { AppDrawerEntry(id = AppDrawer.toolId(it), label = it.id, tool = it) }
    private val drawer = AppDrawerItem(entries = entries)

    @Test
    fun `drawer caps visible entries at eight and keeps selection order`() {
        val nine = (1..9).map { AppDrawerEntry(id = "app:pkg$it", label = "App $it", packageName = "pkg$it") }
        val item = AppDrawerItem(entries = nine)
        assertEquals(8, item.visibleEntries.size)
        assertEquals((1..8).map { "pkg$it" }, item.visibleEntries.map { it.packageName })
        assertEquals(9, AppDrawer.MAX_ENTRIES + 1)
    }

    @Test
    fun `drawer priority sits between app search and idle`() {
        assertTrue(drawer.priority() > AppSearchItem().priority())
        assertTrue(drawer.priority() < IdleItem().priority())
        assertEquals(IslandKind.AppDrawer.rank, drawer.priority())
    }

    @Test
    fun `drawer grid is balanced and responsive to the number of entries`() {
        assertEquals(1, IslandDimens.appDrawerColumns(0))
        assertEquals(1, IslandDimens.appDrawerColumns(1))
        assertEquals(2, IslandDimens.appDrawerColumns(2))
        assertEquals(3, IslandDimens.appDrawerColumns(3))
        assertEquals(4, IslandDimens.appDrawerColumns(4))
        assertEquals(3, IslandDimens.appDrawerColumns(5))
        assertEquals(3, IslandDimens.appDrawerColumns(6))
        assertEquals(4, IslandDimens.appDrawerColumns(7))
        assertEquals(4, IslandDimens.appDrawerColumns(8))
        // 1-4 entries fit one row; 5-8 need two rows (5-6 in 3 cols, 7-8 in 4 cols). Headerless grid:
        // 14 dp top + grid + 14 dp bottom.
        assertEquals(IslandDimens.appDrawerHeight(0), IslandDimens.expandedHeight(AppDrawerItem()))
        assertEquals(84f, IslandDimens.appDrawerHeight(0))
        assertEquals(108f, IslandDimens.appDrawerHeight(1))
        assertEquals(108f, IslandDimens.appDrawerHeight(4))
        assertEquals(196f, IslandDimens.appDrawerHeight(5))
        assertEquals(196f, IslandDimens.appDrawerHeight(8))
        assertEquals(96f, IslandDimens.compactWidth(drawer))
        assertEquals(IslandDimens.appDrawerHeight(entries.size), IslandDimens.expandedHeight(drawer))
        assertEquals(108f, IslandDimens.expandedHeight(drawer))
    }

    @Test
    fun `closing the drawer returns to the previous pill instead of leaving a drawer pill`() {
        val expanded = IslandState.Expanded(drawer, listOf(music, charging))
        val collapsed = IslandReducer.reduce(expanded, IslandIntent.Collapse)
        assertEquals(
            IslandState.Dismissing(drawer, listOf(charging), DismissTarget.Compact, music),
            collapsed,
        )
        val swiped = IslandReducer.reduce(expanded, IslandIntent.SwipeUpDismiss)
        assertEquals(collapsed, swiped)
        val timedOut = IslandReducer.reduce(expanded, IslandIntent.Timeout(TimeoutKind.AutoCollapse))
        assertEquals(collapsed, timedOut)
        val idleClose = IslandReducer.reduce(IslandState.Expanded(drawer), IslandIntent.Collapse)
        assertEquals(
            IslandState.Dismissing(drawer, emptyList(), DismissTarget.Compact, IdleItem()),
            idleClose,
        )
        // The compact drawer still expands on tap and dismissActive also promotes the queue.
        assertEquals(
            IslandState.Dismissing(drawer, emptyList(), DismissTarget.Compact, charging),
            IslandReducer.reduce(IslandState.Expanded(drawer, listOf(charging)), IslandIntent.DismissActive),
        )
    }

    @Test
    fun `tools opened from the drawer return to the open drawer when closed`() {
        val drawerOpen = IslandState.Expanded(drawer, listOf(music))
        // FocusKeeping on the tool keeps the drawer first in the queue behind it.
        val toolOpen = IslandReducer.reduce(drawerOpen, IslandIntent.FocusKeeping(flashlight))
        assertEquals(IslandState.Expanded(flashlight, listOf(drawer, music)), toolOpen)

        // Turning the tool off (Remove) returns to the drawer with the previous pill still queued.
        assertEquals(
            IslandState.Expanded(drawer, listOf(music)),
            IslandReducer.reduce(toolOpen, IslandIntent.Remove(flashlight.key)),
        )
        // Closing the tool card (back/outside tap) returns to the drawer and keeps the live tool queued.
        val expectedBack = IslandState.Expanded(drawer, listOf(flashlight, music))
        assertEquals(expectedBack, IslandReducer.reduce(toolOpen, IslandIntent.Collapse))
        assertEquals(expectedBack, IslandReducer.reduce(toolOpen, IslandIntent.SwipeUpDismiss))
        assertEquals(expectedBack, IslandReducer.reduce(toolOpen, IslandIntent.Timeout(TimeoutKind.AutoCollapse)))
        // Explicit close removes the tool and returns to the drawer.
        assertEquals(
            IslandState.Expanded(drawer, listOf(music)),
            IslandReducer.reduce(toolOpen, IslandIntent.DismissActive),
        )
        // Closing the drawer itself still dismisses it back to the previous pill.
        assertEquals(
            IslandState.Dismissing(drawer, emptyList(), DismissTarget.Compact, music),
            IslandReducer.reduce(drawerOpen, IslandIntent.Collapse),
        )
    }

    @Test
    fun `stopwatch uses the timer kind and dimensions`() {
        val stopwatch = StopwatchItem()
        assertEquals(IslandKind.Timer, stopwatch.kind)
        assertEquals(IslandKind.Timer.rank, stopwatch.priority())
        assertEquals(IslandKind.Timer.rank + 1, stopwatch.copy(isRunning = false).priority())
        assertEquals(92f, IslandDimens.compactWidth(stopwatch))
        assertEquals(144f, IslandDimens.expandedHeight(stopwatch))
        assertEquals(StopwatchItem(), IslandState.Compact(stopwatch).active)
    }
}
