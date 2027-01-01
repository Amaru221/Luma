package com.floatingisland.app.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppKitTest {

    private fun parse(
        packageName: String = WhatsAppKit.PACKAGE,
        tag: String? = null,
        category: String? = "call",
        styleName: String? = "android.app.Notification\$CallStyle",
        hasFullScreenIntent: Boolean = false,
        isOngoing: Boolean = false,
        hasReplyRemoteInput: Boolean = false,
        callTypeIncoming: Boolean? = null,
        callIsVideo: Boolean? = null,
        callPersonName: String? = null,
        title: String = "WhatsApp call",
        text: String = "",
        actionLabels: List<String> = emptyList(),
        hasAnswerIntent: Boolean = false,
        hasEndIntent: Boolean = false,
    ): WhatsAppCallDraft? = WhatsAppKit.parseCall(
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
    fun `recognizes whatsapp and business packages plus the in-app test tags`() {
        assertTrue(WhatsAppKit.isWhatsAppPackage("com.whatsapp"))
        assertTrue(WhatsAppKit.isWhatsAppPackage("com.whatsapp.w4b"))
        assertFalse(WhatsAppKit.isWhatsAppPackage("com.whatsapp.fake"))
        assertFalse(WhatsAppKit.isWhatsAppPackage("com.example.chat"))

        assertTrue(WhatsAppKit.isWhatsAppSource("com.whatsapp", null))
        assertTrue(WhatsAppKit.isWhatsAppSource("com.whatsapp.w4b", null))
        assertFalse(WhatsAppKit.isWhatsAppSource("com.example.chat", "tag"))

        assertTrue(WhatsAppKit.isTestMessageTag(WhatsAppKit.MESSAGE_TEST_TAG))
        assertTrue(WhatsAppKit.isTestCallTag(WhatsAppKit.CALL_TEST_TAG))
        assertTrue(WhatsAppKit.isWhatsAppSource("com.floatingisland.app", WhatsAppKit.MESSAGE_TEST_TAG))
        assertTrue(WhatsAppKit.isWhatsAppSource("com.floatingisland.app", WhatsAppKit.CALL_TEST_TAG))
        assertFalse(WhatsAppKit.isWhatsAppSource("com.floatingisland.app", "floating_island_reply_test"))

        // Test notifications ride the real WhatsApp package path; real WhatsApp Business keeps its package.
        assertEquals(WhatsAppKit.PACKAGE, WhatsAppKit.virtualPackage("com.floatingisland.app", WhatsAppKit.MESSAGE_TEST_TAG))
        assertEquals(WhatsAppKit.PACKAGE, WhatsAppKit.virtualPackage("com.floatingisland.app", WhatsAppKit.CALL_TEST_TAG))
        assertEquals("com.whatsapp.w4b", WhatsAppKit.virtualPackage("com.whatsapp.w4b", null))
        assertEquals("WhatsApp", WhatsAppKit.appLabel("com.whatsapp"))
        assertEquals("WhatsApp Business", WhatsAppKit.appLabel("com.whatsapp.w4b"))
        assertEquals("WhatsApp", WhatsAppKit.appLabel("com.floatingisland.app"))
    }

    @Test
    fun `maps english and spanish call action labels to canonical actions`() {
        assertEquals(WhatsAppCallAction.Answer, WhatsAppKit.callActionOf("Answer"))
        assertEquals(WhatsAppCallAction.Answer, WhatsAppKit.callActionOf("Contestar"))
        assertEquals(WhatsAppCallAction.Answer, WhatsAppKit.callActionOf("Responder llamada"))
        assertEquals(WhatsAppCallAction.Decline, WhatsAppKit.callActionOf("Decline"))
        assertEquals(WhatsAppCallAction.Decline, WhatsAppKit.callActionOf("Reject"))
        assertEquals(WhatsAppCallAction.Decline, WhatsAppKit.callActionOf("Rechazar"))
        assertEquals(WhatsAppCallAction.HangUp, WhatsAppKit.callActionOf("Hang up"))
        assertEquals(WhatsAppCallAction.HangUp, WhatsAppKit.callActionOf("End call"))
        assertEquals(WhatsAppCallAction.HangUp, WhatsAppKit.callActionOf("Colgar"))
        assertEquals(WhatsAppCallAction.Mute, WhatsAppKit.callActionOf("Mute"))
        assertEquals(WhatsAppCallAction.Mute, WhatsAppKit.callActionOf("Silenciar"))
        assertEquals(WhatsAppCallAction.Unmute, WhatsAppKit.callActionOf("Unmute"))
        assertEquals(WhatsAppCallAction.Unmute, WhatsAppKit.callActionOf("Quitar silencio"))
        assertNull(WhatsAppKit.callActionOf("Reply"))
        assertNull(WhatsAppKit.callActionOf(""))
    }

    @Test
    fun `CallStyle notifications without action titles still parse and ring from platform extras`() {
        // Android CallStyle renders Answer / Decline / Hang up buttons itself and stores the real
        // PendingIntents in extras; the notification action titles can be null/empty.
        val incoming = parse(
            callTypeIncoming = true,
            callIsVideo = true,
            callPersonName = "Ana",
            title = "WhatsApp video call",
            text = "",
            actionLabels = emptyList(),
            hasAnswerIntent = true,
            hasEndIntent = true,
        )
        assertNotNull(incoming)
        assertTrue(incoming!!.ringing)
        assertTrue(incoming.isVideo)
        assertEquals("Ana", incoming.callerName)

        val ongoing = parse(
            isOngoing = true,
            callTypeIncoming = false,
            callPersonName = "Luis",
            title = "WhatsApp call",
            actionLabels = emptyList(),
            hasEndIntent = true,
        )
        assertNotNull(ongoing)
        assertFalse(ongoing!!.ringing)
        assertEquals("Luis", ongoing.callerName)
    }

    @Test
    fun `maps french and portuguese call action labels too`() {
        assertEquals(WhatsAppCallAction.Answer, WhatsAppKit.callActionOf("Atender"))
        assertEquals(WhatsAppCallAction.Answer, WhatsAppKit.callActionOf("Aceitar"))
        assertEquals(WhatsAppCallAction.Answer, WhatsAppKit.callActionOf("Répondre"))
        assertEquals(WhatsAppCallAction.Answer, WhatsAppKit.callActionOf("Accepter"))
        assertEquals(WhatsAppCallAction.Decline, WhatsAppKit.callActionOf("Recusar"))
        assertEquals(WhatsAppCallAction.Decline, WhatsAppKit.callActionOf("Rejeitar"))
        assertEquals(WhatsAppCallAction.Decline, WhatsAppKit.callActionOf("Refuser"))
        assertEquals(WhatsAppCallAction.HangUp, WhatsAppKit.callActionOf("Encerrar"))
        assertEquals(WhatsAppCallAction.HangUp, WhatsAppKit.callActionOf("Desligar"))
        assertEquals(WhatsAppCallAction.HangUp, WhatsAppKit.callActionOf("Raccrocher"))
        assertEquals(WhatsAppCallAction.Mute, WhatsAppKit.callActionOf("Couper le micro"))
        assertEquals(WhatsAppCallAction.Unmute, WhatsAppKit.callActionOf("Desmutar"))
        assertEquals(WhatsAppCallAction.Unmute, WhatsAppKit.callActionOf("Ativar microfone"))
        assertNull(WhatsAppKit.callActionOf("Devolver llamada"))
    }

    @Test
    fun `parses incoming CallStyle voice call with person and answer action`() {
        val draft = parse(
            callTypeIncoming = true,
            callIsVideo = false,
            callPersonName = "Ana",
            title = "WhatsApp call",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(draft)
        assertTrue(draft!!.ringing)
        assertEquals("Ana", draft.callerName)
        assertFalse(draft.isVideo)
        assertFalse(WhatsAppKit.mutedHint(listOf("Decline", "Answer")) == true)
    }

    @Test
    fun `parses ongoing CallStyle video call with hang up and mute actions`() {
        val draft = parse(
            isOngoing = true,
            callTypeIncoming = false,
            callIsVideo = true,
            callPersonName = "Luis",
            title = "WhatsApp video call",
            actionLabels = listOf("Hang up", "Mute"),
        )
        assertNotNull(draft)
        assertFalse(draft!!.ringing)
        assertEquals("Luis", draft.callerName)
        assertTrue(draft.isVideo)
        assertEquals(false, WhatsAppKit.mutedHint(listOf("Hang up", "Mute")))
        assertEquals(true, WhatsAppKit.mutedHint(listOf("Hang up", "Unmute")))
        assertNull(WhatsAppKit.mutedHint(listOf("Hang up")))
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
            text = "WhatsApp",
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
            title = "WhatsApp call",
            text = "Ana is calling\u2026",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(draft)
        assertTrue(draft!!.ringing)
        assertEquals("Ana", draft.callerName)
    }

    @Test
    fun `rejects chat message notifications that merely mention a call`() {
        val draft = parse(
            category = "msg",
            styleName = "android.app.Notification\$MessagingStyle",
            hasReplyRemoteInput = true,
            callTypeIncoming = null,
            callIsVideo = null,
            title = "Ana",
            text = "I will call you later",
            actionLabels = listOf("Reply", "Mark as read"),
        )
        assertNull(draft)
    }

    @Test
    fun `spanish message with a Responder reply action is a message, never an incoming call`() {
        // Real WhatsApp messages in Spanish expose the inline-reply action as "Responder" (Reply). The
        // old heuristic read that label as Answer and turned ordinary messages into incoming-call pills.
        val replyBlocked = parse(
            category = "msg",
            styleName = "android.app.Notification\$MessagingStyle",
            hasReplyRemoteInput = true,
            title = "Ana",
            text = "¿Vienes a cenar?",
            actionLabels = listOf("Responder", "Marcar como leída"),
        )
        assertNull(replyBlocked)
        // Even without a RemoteInput, a lone "Responder" button (no decline / hang-up, no explicit call
        // marker) is not enough evidence to call it a call.
        val loneResponder = parse(
            category = "msg",
            styleName = "android.app.Notification\$MessagingStyle",
            hasReplyRemoteInput = false,
            title = "Ana",
            text = "Llámame cuando puedas",
            actionLabels = listOf("Responder"),
        )
        assertNull(loneResponder)
        // A Spanish call with answer + decline labels is still recognized even without CallStyle/category.
        val realCall = parse(
            category = null,
            styleName = null,
            title = "Llamada entrante de Marta",
            text = "WhatsApp",
            actionLabels = listOf("Rechazar", "Responder"),
        )
        assertNotNull(realCall)
        assertTrue(realCall!!.ringing)
    }

    @Test
    fun `missed call and call log notifications are not treated as active calls`() {
        // A missed-call notification often keeps category "call" but has no live call behind it.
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
                text = "Missed voice call",
                actionLabels = emptyList(),
            )
        )
        assertNull(
            parse(
                category = "call",
                styleName = null,
                isOngoing = false,
                title = "Marta",
                text = "Llamada de voz perdida",
                actionLabels = listOf("Responder"),
            )
        )
        // A real ongoing call with call wording is unaffected.
        val ongoing = parse(
            category = "call",
            styleName = "android.app.Notification\$CallStyle",
            isOngoing = true,
            callTypeIncoming = false,
            title = "WhatsApp call",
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
                title = "WhatsApp",
                text = "Connected",
                actionLabels = emptyList(),
            )
        )
        // A reply RemoteInput alone is a messaging notification, never a call.
        assertNull(
            parse(
                category = null,
                styleName = null,
                isOngoing = true,
                hasReplyRemoteInput = true,
                title = "Ana",
                text = "Call me when you can",
                actionLabels = listOf("Reply"),
            )
        )
    }

    @Test
    fun `accepts whatsapp business and in-app call test tag`() {
        val business = parse(
            packageName = "com.whatsapp.w4b",
            callTypeIncoming = true,
            callPersonName = "Empresa",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(business)
        assertTrue(business!!.ringing)

        val testCall = parse(
            packageName = "com.floatingisland.app",
            tag = WhatsAppKit.CALL_TEST_TAG,
            callTypeIncoming = true,
            callPersonName = "Luc\u00eda",
            actionLabels = listOf("Decline", "Answer"),
        )
        assertNotNull(testCall)
        assertEquals("Luc\u00eda", testCall!!.callerName)

        // The same notification under an unrelated tag/package is ignored.
        assertNull(
            parse(
                packageName = "com.floatingisland.app",
                tag = "floating_island_reply_test",
                callTypeIncoming = true,
                callPersonName = "Luc\u00eda",
                actionLabels = listOf("Decline", "Answer"),
            )
        )
    }

    @Test
    fun `extracts whatsapp message sender and preview`() {
        assertEquals("Family", WhatsAppKit.messageSender("Family", "WhatsApp", "Ana"))
        assertEquals("Ana", WhatsAppKit.messageSender(null, "WhatsApp", "Ana"))
        assertEquals("Ana", WhatsAppKit.messageSender("WhatsApp", "WhatsApp", "Ana"))
        assertEquals("WhatsApp", WhatsAppKit.messageSender(null, null, null))
        assertEquals("Hola", WhatsAppKit.messageText("Hola", "Big", "Hola", null))
        assertEquals("Big", WhatsAppKit.messageText(null, "Big", "Short", null))
        assertEquals("Short", WhatsAppKit.messageText(null, null, "Short", null))
        assertEquals("Nuevo mensaje", WhatsAppKit.messageText(null, null, null, null))
    }
}
