package com.floatingisland.app.events

import com.floatingisland.core.model.NotificationAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationGrouperTest {

    private fun notification(
        key: String,
        pkg: String = "com.example.chat",
        title: String = "Cat",
        text: String = "Hello",
        postedAt: Long = 1_000L,
        appLabel: String = "Chat",
    ) = GroupedNotification(
        key = key,
        packageName = pkg,
        appLabel = appLabel,
        title = title,
        text = text,
        postedAt = postedAt,
        accent = 0xFF7FD8A4,
        actions = listOf(NotificationAction("__dismiss", "Dismiss")),
    )

    @Test
    fun `posting one notification creates a group of one`() {
        val grouper = NotificationGrouper()
        val group = grouper.onPosted(notification("k1"))
        assertEquals("com.example.chat", group.packageName)
        assertEquals(1, group.count)
        assertEquals("Cat", group.latest.title)
        assertEquals("Hello", group.latest.text)
    }

    @Test
    fun `newer notification of same app becomes latest and count grows`() {
        val grouper = NotificationGrouper()
        grouper.onPosted(notification("k1", title = "Cat", text = "First", postedAt = 1_000L))
        val group = grouper.onPosted(notification("k2", title = "Cat", text = "Second", postedAt = 2_000L))
        assertEquals(2, group.count)
        assertEquals("Second", group.latest.text)
        assertEquals("k2", group.latest.key)
    }

    @Test
    fun `older notification arriving late does not replace latest`() {
        val grouper = NotificationGrouper()
        grouper.onPosted(notification("k2", text = "Second", postedAt = 2_000L))
        val group = grouper.onPosted(notification("k1", text = "First", postedAt = 1_000L))
        assertEquals(2, group.count)
        assertEquals("Second", group.latest.text)
    }

    @Test
    fun `update with same key replaces payload without increasing count`() {
        val grouper = NotificationGrouper()
        grouper.onPosted(notification("k1", text = "Hello", postedAt = 1_000L))
        val group = grouper.onPosted(notification("k1", text = "Hello again", postedAt = 1_500L))
        assertEquals(1, group.count)
        assertEquals("Hello again", group.latest.text)
    }

    @Test
    fun `removing one of two keeps the group and promotes the remaining notification`() {
        val grouper = NotificationGrouper()
        grouper.onPosted(notification("k1", text = "First", postedAt = 1_000L))
        grouper.onPosted(notification("k2", text = "Second", postedAt = 2_000L))
        val removed = grouper.onRemoved("k2")
        assertNotNull(removed)
        assertEquals("com.example.chat", removed!!.packageName)
        val remaining = removed.remaining
        assertNotNull(remaining)
        assertEquals(1, remaining!!.count)
        assertEquals("First", remaining.latest.text)
    }

    @Test
    fun `removing the last notification removes the group`() {
        val grouper = NotificationGrouper()
        grouper.onPosted(notification("k1"))
        val removed = grouper.onRemoved("k1")
        assertNotNull(removed)
        assertNull(removed!!.remaining)
        assertTrue(grouper.snapshot().isEmpty())
    }

    @Test
    fun `removing unknown key is ignored`() {
        val grouper = NotificationGrouper()
        assertNull(grouper.onRemoved("nope"))
    }

    @Test
    fun `different packages stay in separate groups`() {
        val grouper = NotificationGrouper()
        grouper.onPosted(notification("a1", pkg = "com.a", appLabel = "A"))
        grouper.onPosted(notification("b1", pkg = "com.b", appLabel = "B"))
        grouper.onPosted(notification("a2", pkg = "com.a", appLabel = "A", postedAt = 3_000L))
        val groups = grouper.snapshot().associateBy { it.packageName }
        assertEquals(2, groups.size)
        assertEquals(2, groups["com.a"]!!.count)
        assertEquals(1, groups["com.b"]!!.count)
    }

    @Test
    fun `clearPackage returns active keys and forgets the group`() {
        val grouper = NotificationGrouper()
        grouper.onPosted(notification("k1", pkg = "com.a"))
        grouper.onPosted(notification("k2", pkg = "com.a"))
        grouper.onPosted(notification("k3", pkg = "com.b"))
        val keys = grouper.clearPackage("com.a")
        assertEquals(listOf("k1", "k2"), keys)
        assertNull(grouper.onRemoved("k1"))
        assertEquals(listOf("com.b"), grouper.snapshot().map { it.packageName })
        assertEquals(listOf("k3"), grouper.activeKeys("com.b"))
    }
}
