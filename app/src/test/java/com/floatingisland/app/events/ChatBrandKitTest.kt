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
    fun `other apps keep no chat brand`() {
        assertNull(chatBrandForPackage("com.android.shell"))
        assertNull(chatBrandForPackage("com.google.android.apps.messaging"))
        assertNull(chatBrandForPackage("notification:cat"))
        assertNull(chatBrandForPackage(""))
    }
}
