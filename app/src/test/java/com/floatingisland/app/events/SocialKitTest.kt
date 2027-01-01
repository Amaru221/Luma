package com.floatingisland.app.events

import com.floatingisland.app.data.IslandSettings
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.NotificationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialKitTest {

    @Test
    fun `x and instagram expose their packages, brand identities and test sources`() {
        assertEquals(listOf("com.twitter.android", "com.twitter.android.lite"), XKit.packages)
        assertEquals(listOf("com.instagram.android", "com.instagram.lite"), InstagramKit.packages)
        assertEquals("X", XKit.label)
        assertEquals("Instagram", InstagramKit.label)
        assertEquals(ChatBrand.X, XKit.brand)
        assertEquals(ChatBrand.Instagram, InstagramKit.brand)
        assertEquals(ChatBrand.X, chatBrandForPackage("com.twitter.android"))
        assertEquals(ChatBrand.X, chatBrandForPackage("com.twitter.android.lite"))
        assertEquals(ChatBrand.Instagram, chatBrandForPackage("com.instagram.android"))
        assertEquals(ChatBrand.Instagram, chatBrandForPackage("com.instagram.lite"))
        assertNull(chatBrandForPackage("com.example.social"))

        assertTrue(SocialKits.forSource("com.twitter.android", null) === XKit)
        assertTrue(SocialKits.forSource("com.instagram.android", null) === InstagramKit)
        assertTrue(SocialKits.forSource("com.floatingisland.app", XKit.TEST_MESSAGE_TAG) === XKit)
        assertTrue(SocialKits.forSource("com.floatingisland.app", InstagramKit.TEST_MESSAGE_TAG) === InstagramKit)
        assertNull(SocialKits.forSource("com.floatingisland.app", "floating_island_unknown"))
        assertEquals("com.twitter.android", XKit.virtualPackageFor("com.floatingisland.app", XKit.TEST_MESSAGE_TAG))
        assertEquals("com.instagram.android", InstagramKit.virtualPackageFor("com.floatingisland.app", InstagramKit.TEST_MESSAGE_TAG))
        assertEquals("com.instagram.android", InstagramKit.virtualPackageFor("com.instagram.android", null))
    }

    @Test
    fun `x and instagram sender and preview extraction works with sensible fallbacks`() {
        listOf(XKit to "X", InstagramKit to "Instagram").forEach { (kit, label) ->
            assertEquals("Lucía", kit.messageSender(null, "Lucía", "Lucía", label))
            assertEquals("Amigos", kit.messageSender("Amigos", label, "Marta", label))
            assertEquals(label, kit.messageSender(label, label, label, label))
            assertEquals("Mensaje", kit.messageText("Mensaje", "Mensaje largo", "Mensaje", null))
            assertEquals("Big", kit.messageText(null, "Big", "Short", null))
            assertEquals("Nueva notificación", kit.messageText(null, null, null, null))
            assertTrue(kit.isGenericName(label))
            assertTrue(kit.isGenericName(label.lowercase()))
            assertFalse(kit.isGenericName("Lucía"))
        }
    }

    @Test
    fun `additional social networks expose unique identities and packages`() {
        val expected = listOf(
            Triple(ThreadsKit, ChatBrand.Threads, listOf("com.instagram.barcelona")),
            Triple(FacebookKit, ChatBrand.Facebook, listOf("com.facebook.katana", "com.facebook.lite")),
            Triple(TikTokKit, ChatBrand.TikTok, listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
            Triple(LinkedInKit, ChatBrand.LinkedIn, listOf("com.linkedin.android")),
            Triple(RedditKit, ChatBrand.Reddit, listOf("com.reddit.frontpage")),
            Triple(PinterestKit, ChatBrand.Pinterest, listOf("com.pinterest")),
            Triple(BlueskyKit, ChatBrand.Bluesky, listOf("xyz.blueskyweb.app")),
            Triple(MastodonKit, ChatBrand.Mastodon, listOf("org.joinmastodon.android")),
        )
        assertEquals(10, SocialKits.all.size)
        assertEquals(10, SocialKits.all.map { it.id }.toSet().size)
        assertEquals(10, SocialKits.all.map { it.testMessageTag }.toSet().size)
        assertEquals(10, SocialKits.all.map { it.testReplyResultKey }.toSet().size)
        assertEquals(10, SocialKits.all.map { it.virtualPackage }.toSet().size)
        val allPackages = SocialKits.all.flatMap { it.packages }
        assertEquals(allPackages.size, allPackages.toSet().size)

        expected.forEach { (kit, brand, packages) ->
            assertEquals(kit, SocialKits.forSource(packages.first(), null))
            assertEquals(kit, SocialKits.forSource("com.floatingisland.app", kit.testMessageTag))
            assertEquals(packages.first(), kit.virtualPackageFor("com.floatingisland.app", kit.testMessageTag))
            assertEquals(brand, kit.brand)
            packages.forEach { pkg ->
                assertEquals(brand, chatBrandForPackage(pkg))
                assertTrue(PillPolicy.isChatPackage(pkg))
            }
            assertEquals(kit.label, kit.messageSender(kit.label, kit.label, null, kit.label))
            assertTrue(kit.accent != 0L)
        }
    }

    @Test
    fun `additional social switches gate their own notifications independently`() {
        val defaults = IslandSettings.DEFAULTS
        data class Case(
            val pkg: String,
            val off: (IslandSettings) -> IslandSettings,
        )
        val cases = listOf(
            Case("com.instagram.barcelona") { it.copy(threadsNotificationsEnabled = false) },
            Case("com.facebook.katana") { it.copy(facebookNotificationsEnabled = false) },
            Case("com.facebook.lite") { it.copy(facebookNotificationsEnabled = false) },
            Case("com.zhiliaoapp.musically") { it.copy(tiktokNotificationsEnabled = false) },
            Case("com.ss.android.ugc.trill") { it.copy(tiktokNotificationsEnabled = false) },
            Case("com.linkedin.android") { it.copy(linkedinNotificationsEnabled = false) },
            Case("com.reddit.frontpage") { it.copy(redditNotificationsEnabled = false) },
            Case("com.pinterest") { it.copy(pinterestNotificationsEnabled = false) },
            Case("xyz.blueskyweb.app") { it.copy(blueskyNotificationsEnabled = false) },
            Case("org.joinmastodon.android") { it.copy(mastodonNotificationsEnabled = false) },
        )
        assertTrue(defaults.threadsNotificationsEnabled)
        assertTrue(defaults.facebookNotificationsEnabled)
        assertTrue(defaults.tiktokNotificationsEnabled)
        assertTrue(defaults.linkedinNotificationsEnabled)
        assertTrue(defaults.redditNotificationsEnabled)
        assertTrue(defaults.pinterestNotificationsEnabled)
        assertTrue(defaults.blueskyNotificationsEnabled)
        assertTrue(defaults.mastodonNotificationsEnabled)
        cases.forEach { case ->
            assertTrue(PillPolicy.notificationAllowed(case.pkg, defaults))
            assertTrue(PillPolicy.notificationAllowed(case.pkg, defaults.copy(pillNotificationsEnabled = false)))
            assertFalse(PillPolicy.notificationAllowed(case.pkg, case.off(defaults)))
            // Other social networks and chats stay unaffected.
            assertTrue(PillPolicy.notificationAllowed("com.twitter.android", case.off(defaults)))
            assertTrue(PillPolicy.notificationAllowed("com.whatsapp", case.off(defaults)))
        }
        val threadsItem = NotificationItem(key = "notification:com.instagram.barcelona", sender = "L", message = "H", brand = ChatBrand.Threads)
        assertTrue(PillPolicy.isItemEnabled(threadsItem, defaults))
        assertFalse(PillPolicy.isItemEnabled(threadsItem, defaults.copy(threadsNotificationsEnabled = false)))
    }

    @Test
    fun `x and instagram switches gate their own notifications independently`() {
        val defaults = IslandSettings.DEFAULTS
        assertTrue(defaults.xNotificationsEnabled)
        assertTrue(defaults.instagramNotificationsEnabled)
        assertTrue(PillPolicy.notificationAllowed("com.twitter.android", defaults))
        assertTrue(PillPolicy.notificationAllowed("com.instagram.android", defaults))
        assertTrue(PillPolicy.notificationAllowed("com.twitter.android.lite", defaults))
        assertTrue(PillPolicy.notificationAllowed("com.instagram.lite", defaults))

        // Dedicated switches never depend on the generic Notifications toggle.
        val genericOff = defaults.copy(pillNotificationsEnabled = false)
        assertTrue(PillPolicy.notificationAllowed("com.twitter.android", genericOff))
        assertTrue(PillPolicy.notificationAllowed("com.instagram.android", genericOff))

        val xOff = defaults.copy(xNotificationsEnabled = false)
        assertFalse(PillPolicy.notificationAllowed("com.twitter.android", xOff))
        assertFalse(PillPolicy.notificationAllowed("com.twitter.android.lite", xOff))
        assertTrue(PillPolicy.notificationAllowed("com.instagram.android", xOff))
        assertTrue(PillPolicy.notificationAllowed("com.whatsapp", xOff))
        assertTrue(PillPolicy.notificationAllowed("com.android.shell", defaults.copy(pillNotificationsEnabled = true, xNotificationsEnabled = false)))

        val igOff = defaults.copy(instagramNotificationsEnabled = false)
        assertFalse(PillPolicy.notificationAllowed("com.instagram.android", igOff))
        assertFalse(PillPolicy.notificationAllowed("com.instagram.lite", igOff))
        assertTrue(PillPolicy.notificationAllowed("com.twitter.android", igOff))

        assertTrue(PillPolicy.isChatPackage("com.twitter.android"))
        assertTrue(PillPolicy.isChatPackage("com.instagram.android"))
        assertFalse(PillPolicy.isChatPackage("com.android.shell"))

        val xItem = NotificationItem(key = "notification:com.twitter.android", sender = "Lucía", message = "Hola", brand = ChatBrand.X)
        val igItem = NotificationItem(key = "notification:com.instagram.android", sender = "Marta", message = "Hola", brand = ChatBrand.Instagram)
        assertTrue(PillPolicy.isItemEnabled(xItem, defaults))
        assertTrue(PillPolicy.isItemEnabled(igItem, defaults))
        assertFalse(PillPolicy.isItemEnabled(xItem, defaults.copy(xNotificationsEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(igItem, defaults.copy(xNotificationsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(igItem, defaults.copy(instagramNotificationsEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(xItem, defaults.copy(instagramNotificationsEnabled = false)))
    }
}
