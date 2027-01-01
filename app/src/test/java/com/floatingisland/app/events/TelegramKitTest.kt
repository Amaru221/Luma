package com.floatingisland.app.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramKitTest {

    private fun parse(
        packageName: String = TelegramKit.PACKAGE,
        tag: String? = null,
        category: String? = "call",
        styleName: String? = "android.app.Notification\$CallStyle",
        hasFullScreenIntent: Boolean = false,
        isOngoing: Boolean = false,
        hasReplyRemoteInput: Boolean = false,
        callTypeIncoming: Boolean? = null,
        callIsVideo: Boolean? = null,
        callPersonName: String? = null,
        title: String = "Telegram call",
        text: String = "",
        actionLabels: List<String> = emptyList(),
        hasAnswerIntent: Boolean = false,
        hasEndIntent: Boolean = false,
    ): VoipCallDraft? = TelegramKit.parseCall(
        packageName = packageName,
        tag = tag,
        category = category,
        styleName = styleName,
        hasFullScreenIntent = hasFullScreenIntent,
        isOngoing = isOngoing,
        hasReplyRemoteInput = hasReplyRemoteInput,
        callTypeIncoming = callTypeIncoming,
        callIsVideo = callIsVideo,
        callPersonName = callPersonName,
        title = title,
        text = text,
        actionLabels = actionLabels,
        hasAnswerIntent = hasAnswerIntent,
        hasEndIntent = hasEndIntent,
    )

    @Test
    fun `recognizes telegram packages plus the in-app test tags`() {
        assertTrue(TelegramKit.isTelegramPackage("org.telegram.messenger"))
        assertTrue(TelegramKit.isTelegramPackage("org.telegram.messenger.beta"))
        assertTrue(TelegramKit.isTelegramPackage("org.telegram.messenger.web"))
        assertTrue(TelegramKit.isTelegramPackage("org.thunderdog.challegram"))
        assertTrue(TelegramKit.isTelegramPackage("org.telegram.plus"))
        assertFalse(TelegramKit.isTelegramPackage("org.telegram.fake"))
        assertFalse(TelegramKit.isTelegramPackage("com.whatsapp"))

        assertTrue(TelegramKit.isTelegramSource("org.telegram.messenger", null))
        assertFalse(TelegramKit.isTelegramSource("com.example.chat", "tag"))
        assertTrue(TelegramKit.isTestMessageTag(TelegramKit.MESSAGE_TEST_TAG))
        assertTrue(TelegramKit.isTestCallTag(TelegramKit.CALL_TEST_TAG))
        assertTrue(TelegramKit.isTelegramSource("com.floatingisland.app", TelegramKit.MESSAGE_TEST_TAG))
        assertTrue(TelegramKit.isTelegramSource("com.floatingisland.app", TelegramKit.CALL_TEST_TAG))
        assertFalse(TelegramKit.isTelegramSource("com.floatingisland.app", WhatsAppKit.MESSAGE_TEST_TAG))

        // Test notifications ride the real Telegram package path; variants keep their package and label.
        assertEquals(TelegramKit.PACKAGE, TelegramKit.virtualPackage("com.floatingisland.app", TelegramKit.MESSAGE_TEST_TAG))
        assertEquals(TelegramKit.PACKAGE, TelegramKit.virtualPackage("com.floatingisland.app", TelegramKit.CALL_TEST_TAG))
        assertEquals("org.thunderdog.challegram", TelegramKit.virtualPackage("org.thunderdog.challegram", null))
        assertEquals("Telegram", TelegramKit.appLabel("org.telegram.messenger"))
        assertEquals("Telegram", TelegramKit.appLabel("org.telegram.messenger.beta"))
        assertEquals("Telegram X", TelegramKit.appLabel("org.thunderdog.challegram"))
        assertEquals("Plus Messenger", TelegramKit.appLabel("org.telegram.plus"))
        assertEquals("Telegram", TelegramKit.appLabel("com.floatingisland.app"))
        // Brand identity + call key of the Telegram kit.
        assertEquals(0xFF2AABEE, TelegramKit.accent)
        assertEquals("call:telegram", TelegramKit.callKey)
        assertEquals("telegram", TelegramKit.id)
    }

    @Test
    fun `maps english and spanish call action labels to canonical actions`() {
        assertEquals(VoipCallAction.Answer, TelegramKit.callActionOf("Answer"))
        assertEquals(VoipCallAction.Answer, TelegramKit.callActionOf("Contestar"))
        assertEquals(VoipCallAction.Answer, TelegramKit.callActionOf("Responder llamada"))
        assertEquals(VoipCallAction.Decline, TelegramKit.callActionOf("Decline"))
        assertEquals(VoipCallAction.Decline, TelegramKit.callActionOf("Rechazar"))
        assertEquals(VoipCallAction.HangUp, TelegramKit.callActionOf("Hang up"))
        assertEquals(VoipCallAction.HangUp, TelegramKit.callActionOf("Colgar"))
        assertEquals(VoipCallAction.Mute, TelegramKit.callActionOf("Mute"))
        assertEquals(VoipCallAction.Mute, TelegramKit.callActionOf("Silenciar"))
        assertEquals(VoipCallAction.Unmute, TelegramKit.callActionOf("Unmute"))
        assertEquals(VoipCallAction.Unmute, TelegramKit.callActionOf("Quitar silencio"))
        assertNull(TelegramKit.callActionOf("Reply"))
        assertNull(TelegramKit.callActionOf(""))
    }

    @Test
    fun `parses incoming CallStyle voice call from platform extras without action titles`() {
        val draft = parse(
            callTypeIncoming = true,
            callIsVideo = false,
            callPersonName = "Marta",
            title = "Telegram call",
            actionLabels = emptyList(),
            hasAnswerIntent = true,
            hasEndIntent = true,
        )
        assertNotNull(draft)
        assertTrue(draft!!.ringing)
        assertEquals("Marta", draft.callerName)

        val ongoing = parse(
            isOngoing = true,
            callTypeIncoming = false,
            callPersonName = "Marta",
            title = "Telegram call",
            actionLabels = emptyList(),
            hasEndIntent = true,
        )
        assertNotNull(ongoing)
        assertFalse(ongoing!!.ringing)
    }

    @Test
    fun `parses incoming CallStyle voice call with person and answer action`() {
        val draft = parse(
            callTypeIncoming = true,
            callIsVideo = false,
            callPersonName = "Marta",
            title = "Telegram call",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(draft)
        assertTrue(draft!!.ringing)
        assertEquals("Marta", draft.callerName)
        assertFalse(draft.isVideo)
        assertFalse(TelegramKit.mutedHint(listOf("Decline", "Answer")) == true)
    }

    @Test
    fun `parses ongoing CallStyle video call with hang up and mute actions`() {
        val draft = parse(
            isOngoing = true,
            callTypeIncoming = false,
            callIsVideo = true,
            callPersonName = "Javier",
            title = "Telegram video call",
            actionLabels = listOf("Hang up", "Mute"),
        )
        assertNotNull(draft)
        assertFalse(draft!!.ringing)
        assertEquals("Javier", draft.callerName)
        assertTrue(draft.isVideo)
        assertEquals(false, TelegramKit.mutedHint(listOf("Hang up", "Mute")))
        assertEquals(true, TelegramKit.mutedHint(listOf("Hang up", "Unmute")))
        assertNull(TelegramKit.mutedHint(listOf("Hang up")))
    }

    @Test
    fun `parses localized legacy incoming call and extracts caller from phrase`() {
        val draft = parse(
            styleName = null,
            isOngoing = false,
            callTypeIncoming = null,
            callIsVideo = null,
            callPersonName = null,
            title = "Llamada entrante de Marta",
            text = "Telegram",
            actionLabels = listOf("Rechazar", "Contestar"),
        )
        assertNotNull(draft)
        assertTrue(draft!!.ringing)
        assertEquals("Marta", draft.callerName)
        assertFalse(draft.isVideo)
    }

    @Test
    fun `parses incoming call from full screen intent action set and calling sentence`() {
        val draft = parse(
            styleName = null,
            category = null,
            hasFullScreenIntent = true,
            isOngoing = false,
            callTypeIncoming = null,
            callIsVideo = null,
            title = "Telegram call",
            text = "Javier is calling\u2026",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(draft)
        assertTrue(draft!!.ringing)
        assertEquals("Javier", draft.callerName)
    }

    @Test
    fun `rejects chat message notifications that merely mention a call`() {
        val draft = parse(
            category = "msg",
            styleName = "android.app.Notification\$MessagingStyle",
            hasReplyRemoteInput = true,
            callTypeIncoming = null,
            callIsVideo = null,
            title = "Marta",
            text = "I will call you later",
            actionLabels = listOf("Reply", "Mark as read"),
        )
        assertNull(draft)
    }

    @Test
    fun `spanish telegram message with a Responder reply action is a message, never an incoming call`() {
        // Telegram messages in Spanish also label the inline-reply action "Responder" (Reply): that must
        // never be read as answering a call.
        assertNull(
            parse(
                category = "msg",
                styleName = "android.app.Notification\$MessagingStyle",
                hasReplyRemoteInput = true,
                title = "Marta",
                text = "¿Vienes a la quedada?",
                actionLabels = listOf("Responder", "Marcar como leído"),
            )
        )
        assertNull(
            parse(
                category = "msg",
                styleName = "android.app.Notification\$MessagingStyle",
                hasReplyRemoteInput = false,
                title = "Marta",
                text = "Te escribo luego",
                actionLabels = listOf("Responder"),
            )
        )
        // A localized legacy call (no CallStyle/category) still needs and gets answer + decline/hang-up.
        val realCall = parse(
            category = null,
            styleName = null,
            title = "Llamada entrante de Marta",
            text = "Telegram",
            actionLabels = listOf("Rechazar", "Responder"),
        )
        assertNotNull(realCall)
        assertTrue(realCall!!.ringing)
    }

    @Test
    fun `missed telegram calls and call logs are not treated as active calls`() {
        assertNull(
            parse(
                category = "call",
                styleName = null,
                isOngoing = false,
                title = "Marta",
                text = "Llamada perdida",
                actionLabels = listOf("Devolver llamada"),
            )
        )
        assertNull(
            parse(
                category = "call",
                styleName = "android.app.Notification\$CallStyle",
                isOngoing = false,
                title = "Marta",
                text = "Missed video call",
                actionLabels = emptyList(),
            )
        )
        // A real ongoing Telegram call with call wording is unaffected.
        val ongoing = parse(
            category = "call",
            styleName = "android.app.Notification\$CallStyle",
            isOngoing = true,
            callTypeIncoming = false,
            title = "Telegram video call",
            actionLabels = listOf("Colgar", "Silenciar"),
        )
        assertNotNull(ongoing)
        assertFalse(ongoing!!.ringing)
    }

    @Test
    fun `rejects generic ongoing notifications with no call signals`() {
        assertNull(
            parse(
                category = null,
                styleName = null,
                isOngoing = true,
                title = "Telegram",
                text = "Connected",
                actionLabels = emptyList(),
            )
        )
        assertNull(
            parse(
                category = null,
                styleName = null,
                isOngoing = true,
                hasReplyRemoteInput = true,
                title = "Marta",
                text = "Call me when you can",
                actionLabels = listOf("Reply"),
            )
        )
    }

    @Test
    fun `accepts telegram variants and in-app call test tag`() {
        val x = parse(
            packageName = "org.thunderdog.challegram",
            callTypeIncoming = true,
            callPersonName = "Marta",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(x)
        assertTrue(x!!.ringing)

        val plus = parse(
            packageName = "org.telegram.plus",
            callTypeIncoming = true,
            callPersonName = "Javier",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(plus)
        assertTrue(plus!!.ringing)

        val testCall = parse(
            packageName = "com.floatingisland.app",
            tag = TelegramKit.CALL_TEST_TAG,
            callTypeIncoming = true,
            callPersonName = "Marta",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(testCall)
        assertEquals("Marta", testCall!!.callerName)

        // The same notification under an unrelated tag / a WhatsApp package is ignored by this kit.
        assertNull(
            parse(
                packageName = "com.floatingisland.app",
                tag = WhatsAppKit.CALL_TEST_TAG,
                callTypeIncoming = true,
                callPersonName = "Marta",
                actionLabels = listOf("Decline", "Answer"),
            )
        )
        assertNull(
            parse(
                packageName = "com.whatsapp",
                callTypeIncoming = true,
                callPersonName = "Marta",
                actionLabels = listOf("Decline", "Answer"),
            )
        )
    }

    @Test
    fun `extracts telegram message sender and preview`() {
        assertEquals("Piso compartido", TelegramKit.messageSender("Piso compartido", "Telegram", "Marta"))
        assertEquals("Marta", TelegramKit.messageSender(null, "Telegram", "Marta"))
        assertEquals("Marta", TelegramKit.messageSender("Telegram", "Telegram", "Marta"))
        assertEquals("Telegram", TelegramKit.messageSender(null, null, null))
        // Generic variant names are never taken as the sender.
        assertEquals("Marta", TelegramKit.messageSender("Telegram X", "Plus Messenger", "Marta"))
        assertEquals("Hola", TelegramKit.messageText("Hola", "Big", "Hola", null))
        assertEquals("Big", TelegramKit.messageText(null, "Big", "Short", null))
        assertEquals("Short", TelegramKit.messageText(null, null, "Short", null))
        assertEquals("Nuevo mensaje", TelegramKit.messageText(null, null, null, null))
    }

    @Test
    fun `registry resolves all chat apps by source, call key and origin`() {
        assertEquals(4, VoipKits.all.size)
        assertEquals(WhatsAppKit, VoipKits.forSource("com.whatsapp", null))
        assertEquals(WhatsAppKit, VoipKits.forSource("com.floatingisland.app", WhatsAppKit.CALL_TEST_TAG))
        assertEquals(TelegramKit, VoipKits.forSource("org.telegram.messenger", null))
        assertEquals(TelegramKit, VoipKits.forSource("org.thunderdog.challegram", null))
        assertEquals(TelegramKit, VoipKits.forSource("com.floatingisland.app", TelegramKit.MESSAGE_TEST_TAG))
        assertEquals(SignalKit, VoipKits.forSource("org.thoughtcrime.securesms", null))
        assertEquals(SignalKit, VoipKits.forSource("com.floatingisland.app", SignalKit.MESSAGE_TEST_TAG))
        assertEquals(DiscordKit, VoipKits.forSource("com.discord", null))
        assertEquals(DiscordKit, VoipKits.forSource("com.floatingisland.app", DiscordKit.CALL_TEST_TAG))
        assertNull(VoipKits.forSource("com.android.chrome", null))
        assertEquals(TelegramKit, VoipKits.forCallKey("call:telegram"))
        assertEquals(WhatsAppKit, VoipKits.forCallKey("call:whatsapp"))
        assertEquals(SignalKit, VoipKits.forCallKey("call:signal"))
        assertEquals(DiscordKit, VoipKits.forCallKey("call:discord"))
        assertNull(VoipKits.forCallKey("call"))
        assertEquals(TelegramKit, VoipKits.forOrigin(com.floatingisland.core.model.CallOrigin.Telegram))
        assertEquals(WhatsAppKit, VoipKits.forOrigin(com.floatingisland.core.model.CallOrigin.WhatsApp))
        assertEquals(SignalKit, VoipKits.forOrigin(com.floatingisland.core.model.CallOrigin.Signal))
        assertEquals(DiscordKit, VoipKits.forOrigin(com.floatingisland.core.model.CallOrigin.Discord))
        assertNull(VoipKits.forOrigin(com.floatingisland.core.model.CallOrigin.Phone))
    }
}
