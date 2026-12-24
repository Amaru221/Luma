package com.floatingisland.app.events

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Debug/demo helper for the WhatsApp integration on devices/emulators without WhatsApp installed.
 * All the work is done by [VoipTestSupport]; see there for the message / call flows. The notifications
 * are tagged [WhatsAppKit.MESSAGE_TEST_TAG] / [WhatsAppKit.CALL_TEST_TAG] so [AppGraph] routes them
 * through the real WhatsApp path (same parser, actions and PendingIntents as `com.whatsapp`).
 */
object WhatsAppTest {
    const val TAG_MESSAGE = WhatsAppKit.MESSAGE_TEST_TAG
    const val TAG_CALL = WhatsAppKit.CALL_TEST_TAG
    const val MESSAGE_ID = 2011
    const val CALL_ID = 2012
    const val CHANNEL_MESSAGES = "island_whatsapp_messages_test"
    const val CHANNEL_CALLS = "island_whatsapp_calls_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.WHATSAPP_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.WHATSAPP_TEST.READ"
    const val ACTION_ANSWER = "com.floatingisland.app.action.WHATSAPP_TEST.ANSWER"
    const val ACTION_DECLINE = "com.floatingisland.app.action.WHATSAPP_TEST.DECLINE"
    const val ACTION_HANGUP = "com.floatingisland.app.action.WHATSAPP_TEST.HANGUP"
    const val ACTION_MUTE = "com.floatingisland.app.action.WHATSAPP_TEST.MUTE"
    const val LOG_TAG = "IslandWhatsApp"
    const val DEFAULT_SENDER = "Luc\u00eda"
    const val DEFAULT_TEXT = "\u00bfLlegas a la cena? \uD83D\uDE0A"

    private val support = VoipTestSupport(
        kit = WhatsAppKit,
        receiverClass = WhatsAppTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.WHATSAPP_TEST",
        channelPrefix = "island_whatsapp",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        callId = CALL_ID,
        requestBase = 2200,
        voiceCaller = "Luc\u00eda",
        videoCaller = "Diego",
        testText = DEFAULT_TEXT,
        brandName = "WhatsApp",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    /** Posts an incoming WhatsApp-style call (voice or video); [video] picks a caller and video glyph. */
    fun postCall(context: Context, video: Boolean = false): Boolean = support.postCall(context, video)

    /** True while the test call notification is in the ongoing (answered) phase. */
    fun isCallActive(): Boolean = support.isCallActive()

    internal fun answerCall(context: Context): Boolean = support.answerCall(context)

    internal fun endCall(context: Context) = support.endCall(context)

    internal fun toggleMute(context: Context): Boolean = support.toggleMute(context)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

/** Receives WhatsApp test notification actions: inline replies, mark as read and call controls. */
class WhatsAppTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WhatsAppTest.onReceive(context, intent)
    }
}
