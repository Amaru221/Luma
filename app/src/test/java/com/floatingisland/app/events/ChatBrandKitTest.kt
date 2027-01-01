package com.floatingisland.app.events

import com.floatingisland.core.model.ChatBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatBrandKitTest {

    @Test
    fun `whatsapp packages map to the whatsapp brand`() {
        assertEquals(ChatBrand.WhatsApp, chatBrandForPackage("com.whatsapp"))
        assertEquals(ChatBrand.WhatsApp, chatBrandForPackage("com.whatsapp.w4b"))
    }

    @Test
    fun `telegram packages map to the telegram brand`() {
        listOf(
            "org.telegram.messenger",
            "org.telegram.messenger.beta",
            "org.telegram.messenger.web",
            "org.thunderdog.challegram",
            "org.telegram.plus",
        ).forEach { assertEquals("$it should be Telegram", ChatBrand.Telegram, chatBrandForPackage(it)) }
    }

    @Test
    fun `x and instagram packages map to their own brands`() {
        assertEquals(ChatBrand.X, chatBrandForPackage("com.twitter.android"))
        assertEquals(ChatBrand.X, chatBrandForPackage("com.twitter.android.lite"))
        assertEquals(ChatBrand.Instagram, chatBrandForPackage("com.instagram.android"))
        assertEquals(ChatBrand.Instagram, chatBrandForPackage("com.instagram.lite"))
    }

    @Test
    fun `all social network packages map to their own brands`() {
        SocialKits.all.forEach { kit ->
            kit.packages.forEach { pkg ->
                assertEquals("$pkg should be ${kit.label}", kit.brand, chatBrandForPackage(pkg))
            }
        }
        assertEquals(ChatBrand.Threads, chatBrandForPackage("com.instagram.barcelona"))
        assertEquals(ChatBrand.Facebook, chatBrandForPackage("com.facebook.katana"))
        assertEquals(ChatBrand.TikTok, chatBrandForPackage("com.zhiliaoapp.musically"))
        assertEquals(ChatBrand.LinkedIn, chatBrandForPackage("com.linkedin.android"))
        assertEquals(ChatBrand.Reddit, chatBrandForPackage("com.reddit.frontpage"))
        assertEquals(ChatBrand.Pinterest, chatBrandForPackage("com.pinterest"))
        assertEquals(ChatBrand.Bluesky, chatBrandForPackage("xyz.blueskyweb.app"))
        assertEquals(ChatBrand.Mastodon, chatBrandForPackage("org.joinmastodon.android"))
    }

    @Test
    fun `other apps keep no chat brand`() {
        assertNull(chatBrandForPackage("com.android.shell"))
        assertNull(chatBrandForPackage("com.google.android.apps.messaging"))
        assertNull(chatBrandForPackage("notification:cat"))
        assertNull(chatBrandForPackage(""))
    }
}
