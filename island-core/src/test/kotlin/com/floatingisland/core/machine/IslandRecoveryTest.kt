package com.floatingisland.core.machine

import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IdleWidgetStyle
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.VolumeItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IslandRecoveryTest {

    private val notification = NotificationItem(sender = "Cat", message = "Hi")
    private val call = CallItem(callerName = "Ana", state = CallState.Active, durationMs = 12_000L)
    private val charging = ChargingItem(percent = 76)
    private val music = MusicItem(
        title = "Midnight Drive", artist = "Lumen", positionMs = 84_000, durationMs = 236_000,
        isPlaying = true, accent = 0xFFE58B5A, accentSecondary = 0xFF8E3B46,
    )
    private val flashlight = FlashlightItem()
    private val tailscale = TailscaleItem(connected = true)
    private val volume = VolumeItem(level = 0.4f)
    private val idle = IdleItem()
    private val notice = NoticeItem(alert = IslandAlert("Desenchufado", AlertIcon.Info, 0xFF9AD7FF, 1_900L))

    @Test
    fun `snapshot keeps the active pill and queue order while skipping transient and fallback pills`() {
        val snap = IslandRecovery.snapshotOf(
            IslandState.Compact(notification, listOf(charging, music, call))
        )
        assertEquals("notification:cat", snap!!.activeKey)
        assertEquals(listOf("charging", "music", "call"), snap.queueKeys)
        assertEquals(listOf("notification:cat", "charging", "music", "call"), snap.orderKeys)

        // A transient notice on top does not replace the underlying real queue.
        val noticeSnap = IslandRecovery.snapshotOf(IslandState.Compact(notice, listOf(charging, music)))
        assertEquals("charging", noticeSnap!!.activeKey)
        assertEquals(listOf("music"), noticeSnap.queueKeys)

        // Volume HUD and Idle are never persisted.
        assertEquals("charging", IslandRecovery.snapshotOf(IslandState.Compact(volume, listOf(charging)))!!.activeKey)
        assertNull(IslandRecovery.snapshotOf(IslandState.Compact(idle)))
        assertNull(IslandRecovery.snapshotOf(IslandState.Hidden))
    }

    @Test
    fun `snapshot handles expanded alert and dismissing states without duplicating keys`() {
        assertEquals("notification:cat", IslandRecovery.snapshotOf(IslandState.Expanded(notification, listOf(charging)))!!.activeKey)
        val alertSnap = IslandRecovery.snapshotOf(IslandState.Alert(notice.alert, previous = music, queue = listOf(charging)))
        assertEquals("music", alertSnap!!.activeKey)
        assertEquals(listOf("charging"), alertSnap.queueKeys)
        // Exit toward Hidden clears the snapshot; exit to Compact keeps the incoming pill + queue.
        assertNull(IslandRecovery.snapshotOf(IslandState.Dismissing(notification, listOf(charging), DismissTarget.Hidden)))
        val dismissing = IslandRecovery.snapshotOf(
            IslandState.Dismissing(notification, listOf(music), DismissTarget.Compact, nextActive = charging)
        )
        assertEquals("charging", dismissing!!.activeKey)
        assertEquals(listOf("music"), dismissing.queueKeys)
        // Duplicate snapshots (same key twice) are collapsed.
        val deduped = IslandRecovery.snapshotOf(IslandState.Compact(charging, listOf(charging.copy(percent = 70), music)))
        assertEquals("charging", deduped!!.activeKey)
        assertEquals(listOf("music"), deduped.queueKeys)
    }

    @Test
    fun `restore brings back the persisted active pill and queue order over the resynced priority order`() {
        // After resync charging (higher priority) would sit in front with notification/music queued.
        val resynced = IslandState.Compact(charging, listOf(music, notification))
        val restored = IslandReducer.reduce(
            resynced,
            IslandIntent.Restore(
                activeKey = "notification:cat",
                queueKeys = listOf("music", "charging"),
            ),
        )
        assertEquals(
            IslandState.Compact(notification, listOf(music, charging)),
            restored,
        )
    }

    @Test
    fun `restore ignores missing keys keeps newly arrived items and never duplicates`() {
        val resynced = IslandState.Compact(charging, listOf(music, flashlight))
        val restored = IslandReducer.reduce(
            resynced,
            IslandIntent.Restore(
                activeKey = "call",
                queueKeys = listOf("music", "notification:cat", "charging"),
            ),
        )
        // Saved active (call) is gone -> current resynced active (charging) stays in front; queue follows
        // the saved order for present keys (music) and keeps the new item (flashlight) at the end.
        assertEquals(IslandState.Compact(charging, listOf(music, flashlight)), restored)
        // Saved active present in the queue is promoted exactly once.
        val promoted = IslandReducer.reduce(
            resynced,
            IslandIntent.Restore(activeKey = "music", queueKeys = listOf("charging", "flashlight")),
        )
        assertEquals(IslandState.Compact(music, listOf(charging, flashlight)), promoted)
    }

    @Test
    fun `restore leaves hidden and idle-only states untouched and keeps expanded kind`() {
        val hiddenResult = IslandReducer.reduce(IslandState.Hidden, IslandIntent.Restore("charging", listOf("music")))
        assertEquals(IslandState.Hidden, hiddenResult)
        val idleState = IslandState.Compact(idle)
        assertEquals(idleState, IslandReducer.reduce(idleState, IslandIntent.Restore("charging", emptyList())))
        val expanded = IslandReducer.reduce(
            IslandState.Expanded(charging, listOf(music, tailscale)),
            IslandIntent.Restore(activeKey = "tailscale", queueKeys = listOf("music", "charging")),
        )
        assertEquals(IslandState.Expanded(tailscale, listOf(music, charging)), expanded)
    }

    @Test
    fun `N16 snapshot keeps extra idle widgets only alongside real pills`() {
        val clock = IdleItem(key = "idle:clock", widgetStyle = IdleWidgetStyle.Clock)
        // Extra Idle widgets alone are recreated by the idle source: never persisted on their own.
        assertNull(IslandRecovery.snapshotOf(IslandState.Compact(idle, listOf(clock))))
        val snap = IslandRecovery.snapshotOf(IslandState.Compact(charging, listOf(clock)))
        assertEquals("charging", snap!!.activeKey)
        assertEquals(listOf("idle:clock"), snap.queueKeys)
    }

    @Test
    fun `snapshot freshness rejects stale or invalid timestamps`() {
        val now = 100_000_000L
        assertTrue(IslandRecovery.isFresh(now, now))
        assertTrue(IslandRecovery.isFresh(now - 1_000L, now))
        assertTrue(IslandRecovery.isFresh(now - IslandRecovery.DEFAULT_MAX_AGE_MS, now))
        assertFalse(IslandRecovery.isFresh(now - IslandRecovery.DEFAULT_MAX_AGE_MS - 1L, now))
        assertFalse(IslandRecovery.isFresh(0L, now))
        assertFalse(IslandRecovery.isFresh(now + 1L, now))
        assertFalse(IslandRecovery.isFresh(now - 500L, now, maxAgeMs = 100L))
    }
}
