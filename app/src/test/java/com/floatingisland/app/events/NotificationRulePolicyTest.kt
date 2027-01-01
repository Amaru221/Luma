package com.floatingisland.app.events

import com.floatingisland.app.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRulePolicyTest {

    @Test
    fun `dnd includes priority none and alarms filters but not all or unknown`() {
        assertFalse(NotificationRulePolicy.isDndFilter(NotificationRulePolicy.INTERRUPTION_FILTER_UNKNOWN))
        assertFalse(NotificationRulePolicy.isDndFilter(NotificationRulePolicy.INTERRUPTION_FILTER_ALL))
        assertTrue(NotificationRulePolicy.isDndFilter(NotificationRulePolicy.INTERRUPTION_FILTER_PRIORITY))
        assertTrue(NotificationRulePolicy.isDndFilter(NotificationRulePolicy.INTERRUPTION_FILTER_NONE))
        assertTrue(NotificationRulePolicy.isDndFilter(NotificationRulePolicy.INTERRUPTION_FILTER_ALARMS))
    }

    @Test
    fun `notification gate combines package switches and the optional dnd rule`() {
        val defaults = IslandSettings.DEFAULTS
        assertTrue(NotificationRulePolicy.notificationAllowed("com.whatsapp", defaults, dndActive = false))
        assertFalse(NotificationRulePolicy.notificationAllowed("com.whatsapp", defaults, dndActive = true))
        // Turning the rule off lets notifications through during DND.
        assertTrue(
            NotificationRulePolicy.notificationAllowed(
                "com.whatsapp",
                defaults.copy(respectDndEnabled = false),
                dndActive = true,
            )
        )
        // Package/app switches still apply regardless of DND.
        assertFalse(
            NotificationRulePolicy.notificationAllowed(
                "com.whatsapp",
                defaults.copy(whatsappMessagesEnabled = false),
                dndActive = false,
            )
        )
        val genericOn = defaults.copy(pillNotificationsEnabled = true)
        assertTrue(NotificationRulePolicy.notificationAllowed("com.example.news", genericOn, dndActive = false))
        assertFalse(NotificationRulePolicy.notificationAllowed("com.example.news", genericOn, dndActive = true))
        assertTrue(
            NotificationRulePolicy.notificationAllowed(
                "com.example.news",
                genericOn.copy(respectDndEnabled = false),
                dndActive = true,
            )
        )
    }

    @Test
    fun `options and normalization keep ttl and cooldown within readable bounds`() {
        assertEquals(listOf(0, 15, 30, 60), NotificationRulePolicy.COOLDOWN_OPTIONS_SECONDS)
        assertEquals(listOf(3_000L, 5_000L, 6_500L, 10_000L), NotificationRulePolicy.TTL_OPTIONS_MS)
        assertEquals(6_500L, NotificationRulePolicy.DEFAULT_TTL_MS)
        assertEquals(0L, NotificationRulePolicy.cooldownMs(0))
        assertEquals(30_000L, NotificationRulePolicy.cooldownMs(30))
        assertEquals(0L, NotificationRulePolicy.cooldownMs(-5))
        assertEquals(300_000L, NotificationRulePolicy.cooldownMs(9_999))
        assertEquals(2_000L, NotificationRulePolicy.normalizeTtlMs(500L))
        assertEquals(6_500L, NotificationRulePolicy.normalizeTtlMs(6_500L))
        assertEquals(15_000L, NotificationRulePolicy.normalizeTtlMs(99_000L))
    }

    @Test
    fun `per-app cooldown suppresses repeats only inside the window and is independent per package`() {
        val cooldown = NotificationCooldown()
        assertTrue(cooldown.tryAnnounce("com.a", nowMs = 1_000L, cooldownMs = 30_000L))
        assertFalse(cooldown.tryAnnounce("com.a", nowMs = 15_000L, cooldownMs = 30_000L))
        assertFalse(cooldown.tryAnnounce("com.a", nowMs = 30_999L, cooldownMs = 30_000L))
        // A suppressed attempt does not extend the window: 31 s from the actually announced post is allowed.
        assertTrue(cooldown.tryAnnounce("com.a", nowMs = 31_000L, cooldownMs = 30_000L))
        assertEquals(31_000L, cooldown.lastAnnouncementMs("com.a"))
        // Another package has its own window.
        assertTrue(cooldown.tryAnnounce("com.b", nowMs = 15_000L, cooldownMs = 30_000L))
        assertFalse(cooldown.tryAnnounce("com.b", nowMs = 20_000L, cooldownMs = 30_000L))
        assertTrue(cooldown.tryAnnounce("com.c", nowMs = 1_000L, cooldownMs = 30_000L))
        cooldown.clear()
        assertNull(cooldown.lastAnnouncementMs("com.a"))
        assertTrue(cooldown.tryAnnounce("com.a", nowMs = 1_000L, cooldownMs = 30_000L))
    }

    @Test
    fun `disabled cooldown never blocks and a clock reset does not trap announcements`() {
        val cooldown = NotificationCooldown()
        assertTrue(cooldown.tryAnnounce("com.a", nowMs = 1_000L, cooldownMs = 0L))
        assertTrue(cooldown.tryAnnounce("com.a", nowMs = 1_000L, cooldownMs = 0L))
        assertNull(cooldown.lastAnnouncementMs("com.a"))

        cooldown.noteAnnounced("com.x", nowMs = 100_000L)
        assertFalse(cooldown.shouldAnnounce("com.x", nowMs = 110_000L, cooldownMs = 60_000L))
        // Clock went backwards (e.g. reboot): do not block forever.
        assertTrue(cooldown.shouldAnnounce("com.x", nowMs = 500L, cooldownMs = 60_000L))
    }
}
