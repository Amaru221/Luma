package com.floatingisland.app.events

import com.floatingisland.app.data.IslandSettings
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.NotificationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalDiscordKitTest {

    private val allOn = IslandSettings.DEFAULTS.copy(
        whatsappMessagesEnabled = true,
        whatsappCallsEnabled = true,
        telegramMessagesEnabled = true,
        telegramCallsEnabled = true,
        signalMessagesEnabled = true,
        signalCallsEnabled = true,
        discordMessagesEnabled = true,
        discordCallsEnabled = true,
    )

    @Test
    fun `signal and discord expose their packages, brands and call identities`() {
        assertEquals(listOf("org.thoughtcrime.securesms"), SignalKit.packages)
        assertEquals(listOf("com.discord"), DiscordKit.packages)
        assertEquals("Signal", SignalKit.label)
        assertEquals("Discord", DiscordKit.label)
        assertEquals(CallOrigin.Signal, SignalKit.origin)
        assertEquals(CallOrigin.Discord, DiscordKit.origin)
        assertEquals("call:signal", SignalKit.callKey)
        assertEquals("call:discord", DiscordKit.callKey)
        assertEquals(ChatBrand.Signal, chatBrandForPackage("org.thoughtcrime.securesms"))
        assertEquals(ChatBrand.Discord, chatBrandForPackage("com.discord"))
        assertNull(chatBrandForPackage("com.example.chat"))
        assertTrue(VoipKits.forSource("org.thoughtcrime.securesms", null) === SignalKit)
        assertTrue(VoipKits.forSource("com.discord", null) === DiscordKit)
        assertTrue(VoipKits.forSource("com.floatingisland.app", SignalKit.CALL_TEST_TAG) === SignalKit)
        assertTrue(VoipKits.forSource("com.floatingisland.app", DiscordKit.MESSAGE_TEST_TAG) === DiscordKit)
        assertTrue(VoipKits.forCallKey("call:signal") === SignalKit)
        assertTrue(VoipKits.forCallKey("call:discord") === DiscordKit)
        assertTrue(VoipKits.forOrigin(CallOrigin.Signal) === SignalKit)
        assertTrue(VoipKits.forOrigin(CallOrigin.Discord) === DiscordKit)
    }

    @Test
    fun `message sender and preview extraction works for signal and discord`() {
        listOf(SignalKit to "Signal", DiscordKit to "Discord").forEach { (kit, label) ->
            assertEquals("Emma", kit.messageSender(null, "Emma", "Emma", label))
            assertEquals("Equipo", kit.messageSender("Equipo", label, "Alex", label))
            assertEquals(label, kit.messageSender(label, label, label, label))
            assertEquals("Hola", kit.messageText("Hola", "Hola grande", "Hola", null))
            assertEquals("Big", kit.messageText(null, "Big", "Short", null))
            assertEquals("Nuevo mensaje", kit.messageText(null, null, null, null))
        }
    }

    @Test
    fun `signal incoming voice and video calls are parsed with caller and controls`() {
        val voice = SignalKit.parseCall(
            packageName = "org.thoughtcrime.securesms",
            tag = null,
            category = "call",
            styleName = "android.app.Notification\$CallStyle",
            hasFullScreenIntent = true,
            isOngoing = false,
            hasReplyRemoteInput = false,
            callTypeIncoming = true,
            callIsVideo = false,
            callPersonName = "Emma",
            title = "Signal call",
            text = "Incoming Signal call",
            actionLabels = listOf("Answer", "Decline"),
        )
        assertNotNull(voice)
        assertTrue(voice!!.ringing)
        assertEquals("Emma", voice.callerName)
        assertFalse(voice.isVideo)

        val video = SignalKit.parseCall(
            packageName = "com.floatingisland.app",
            tag = SignalKit.CALL_TEST_TAG,
            category = "call",
            styleName = "android.app.Notification\$CallStyle",
            hasFullScreenIntent = true,
            isOngoing = false,
            hasReplyRemoteInput = false,
            callTypeIncoming = true,
            callIsVideo = true,
            callPersonName = "Lucas",
            title = "Signal video call",
            text = "Lucas is video calling",
            actionLabels = listOf("Answer", "Decline"),
        )
        assertNotNull(video)
        assertEquals("Lucas", video!!.callerName)
        assertTrue(video.isVideo)
        assertEquals(VoipCallAction.Answer, SignalKit.callActionOf("Contestar"))
        assertEquals(VoipCallAction.Decline, SignalKit.callActionOf("Rechazar"))
        assertEquals(VoipCallAction.HangUp, SignalKit.callActionOf("Colgar"))
        assertEquals(VoipCallAction.Unmute, SignalKit.callActionOf("Unmute"))
    }

    @Test
    fun `discord incoming and ongoing calls are parsed and call-log or messages are rejected`() {
        val ringing = DiscordKit.parseCall(
            packageName = "com.discord",
            tag = null,
            category = "call",
            styleName = "android.app.Notification\$CallStyle",
            hasFullScreenIntent = true,
            isOngoing = false,
            hasReplyRemoteInput = false,
            callTypeIncoming = true,
            callIsVideo = false,
            callPersonName = "Alex",
            title = "Discord call",
            text = "Incoming Discord call",
            actionLabels = listOf("Answer", "Decline"),
        )
        assertNotNull(ringing)
        assertTrue(ringing!!.ringing)
        assertEquals("Alex", ringing.callerName)

        val ongoing = DiscordKit.parseCall(
            packageName = "com.discord",
            tag = null,
            category = "call",
            styleName = "android.app.Notification\$CallStyle",
            hasFullScreenIntent = false,
            isOngoing = true,
            hasReplyRemoteInput = false,
            callTypeIncoming = false,
            callIsVideo = false,
            callPersonName = "Alex",
            title = "Discord voice call",
            text = "Ongoing call",
            actionLabels = listOf("Hang up", "Mute"),
        )
        assertNotNull(ongoing)
        assertFalse(ongoing!!.ringing)
        assertEquals(false, DiscordKit.mutedHint(listOf("Hang up", "Mute")))
        assertEquals(true, DiscordKit.mutedHint(listOf("Hang up", "Unmute")))

        // A chat message whose reply button says "Responder" is not a call.
        assertNull(
            DiscordKit.parseCall(
                packageName = "com.discord",
                tag = null,
                category = "msg",
                styleName = "android.app.Notification\$BigTextStyle",
                hasFullScreenIntent = false,
                isOngoing = false,
                hasReplyRemoteInput = true,
                callTypeIncoming = null,
                callIsVideo = null,
                callPersonName = null,
                title = "Alex",
                text = "¿Entras?",
                actionLabels = listOf("Reply", "Mark as read"),
            )
        )
        // Missed call log entries never become live call pills.
        assertNull(
            DiscordKit.parseCall(
                packageName = "com.discord",
                tag = null,
                category = "call",
                styleName = null,
                hasFullScreenIntent = false,
                isOngoing = false,
                hasReplyRemoteInput = false,
                callTypeIncoming = null,
                callIsVideo = null,
                callPersonName = null,
                title = "Discord",
                text = "Missed voice call",
                actionLabels = listOf("Call back"),
            )
        )
    }

    @Test
    fun `callstyle platform extras keep signal and discord calls answerable without action titles`() {
        listOf(SignalKit to "org.thoughtcrime.securesms", DiscordKit to "com.discord").forEach { (kit, pkg) ->
            val incoming = kit.parseCall(
                packageName = pkg,
                tag = null,
                category = "call",
                styleName = "android.app.Notification\$CallStyle",
                hasFullScreenIntent = true,
                isOngoing = false,
                hasReplyRemoteInput = false,
                callTypeIncoming = true,
                callIsVideo = true,
                callPersonName = "Alex",
                title = "${kit.label} video call",
                text = "",
                actionLabels = emptyList(),
                hasAnswerIntent = true,
                hasEndIntent = true,
            )
            assertNotNull(incoming)
            assertTrue(incoming!!.ringing)
            assertTrue(incoming.isVideo)
            assertEquals("Alex", incoming.callerName)

            val ongoing = kit.parseCall(
                packageName = pkg,
                tag = null,
                category = "call",
                styleName = "android.app.Notification\$CallStyle",
                hasFullScreenIntent = false,
                isOngoing = true,
                hasReplyRemoteInput = false,
                callTypeIncoming = false,
                callIsVideo = false,
                callPersonName = "Alex",
                title = "${kit.label} call",
                text = "",
                actionLabels = emptyList(),
                hasEndIntent = true,
            )
            assertNotNull(ongoing)
            assertFalse(ongoing!!.ringing)
        }
    }

    @Test
    fun `signal and discord switches gate their own messages and calls independently`() {
        assertTrue(PillPolicy.notificationAllowed("org.thoughtcrime.securesms", allOn))
        assertTrue(PillPolicy.notificationAllowed("com.discord", allOn))
        assertFalse(PillPolicy.notificationAllowed("org.thoughtcrime.securesms", allOn.copy(signalMessagesEnabled = false)))
        assertFalse(PillPolicy.notificationAllowed("com.discord", allOn.copy(discordMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("com.discord", allOn.copy(signalMessagesEnabled = false)))
        assertTrue(PillPolicy.isChatPackage("org.thoughtcrime.securesms"))
        assertTrue(PillPolicy.isChatPackage("com.discord"))

        val signalMessage = NotificationItem(key = "notification:org.thoughtcrime.securesms", sender = "Emma", message = "Hola", brand = ChatBrand.Signal)
        val discordCall = CallItem(key = "call:discord", origin = CallOrigin.Discord, state = CallState.Ringing)
        assertTrue(PillPolicy.isItemEnabled(signalMessage, allOn))
        assertFalse(PillPolicy.isItemEnabled(signalMessage, allOn.copy(signalMessagesEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(signalMessage, allOn.copy(discordMessagesEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(discordCall, allOn.copy(discordCallsEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(discordCall, allOn.copy(discordMessagesEnabled = false)))
        // Other pills keep working independently.
        assertTrue(PillPolicy.isItemEnabled(ChargingItem(percent = 50), allOn.copy(signalCallsEnabled = false, discordCallsEnabled = false)))
        // Calls are opt-in by default, messages are on by default.
        assertTrue(PillPolicy.isItemEnabled(signalMessage, IslandSettings.DEFAULTS))
        assertFalse(PillPolicy.isItemEnabled(discordCall, IslandSettings.DEFAULTS))
    }
}
