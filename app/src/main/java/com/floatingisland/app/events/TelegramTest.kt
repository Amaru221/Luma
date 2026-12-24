package com.floatingisland.app.events

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Debug/demo helper for the Telegram integration on devices/emulators without Telegram installed.
 * All the work is done by [VoipTestSupport]; see there for the message / call flows. The notifications
 * are tagged [TelegramKit.MESSAGE_TEST_TAG] / [TelegramKit.CALL_TEST_TAG] so [AppGraph] routes them
 * through the real Telegram path (same parser, actions and PendingIntents as `org.telegram.messenger`).
 */
object TelegramTest {
    const val TAG_MESSAGE = TelegramKit.MESSAGE_TEST_TAG
    const val TAG_CALL = TelegramKit.CALL_TEST_TAG
    const val MESSAGE_ID = 2111
    const val CALL_ID = 2112
    const val CHANNEL_MESSAGES = "island_telegram_messages_test"
    const val CHANNEL_CALLS = "island_telegram_calls_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.TELEGRAM_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.TELEGRAM_TEST.READ"
    const val ACTION_ANSWER = "com.floatingisland.app.action.TELEGRAM_TEST.ANSWER"
    const val ACTION_DECLINE = "com.floatingisland.app.action.TELEGRAM_TEST.DECLINE"
    const val ACTION_HANGUP = "com.floatingisland.app.action.TELEGRAM_TEST.HANGUP"
    const val ACTION_MUTE = "com.floatingisland.app.action.TELEGRAM_TEST.MUTE"
    const val LOG_TAG = "IslandTelegram"
    const val DEFAULT_SENDER = "Marta"
    const val DEFAULT_TEXT = "\u00bfVienes a la quedada? \uD83C\uDF89"

    private val support = VoipTestSupport(
        kit = TelegramKit,
        receiverClass = TelegramTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.TELEGRAM_TEST",
        channelPrefix = "island_telegram",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        callId = CALL_ID,
        requestBase = 2300,
        voiceCaller = "Marta",
        videoCaller = "Javier",
        testText = DEFAULT_TEXT,
        brandName = "Telegram",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    /** Posts an incoming Telegram-style call (voice or video); [video] picks a caller and video glyph. */
    fun postCall(context: Context, video: Boolean = false): Boolean = support.postCall(context, video)

    /** True while the test call notification is in the ongoing (answered) phase. */
    fun isCallActive(): Boolean = support.isCallActive()

    internal fun answerCall(context: Context): Boolean = support.answerCall(context)

    internal fun endCall(context: Context) = support.endCall(context)

    internal fun toggleMute(context: Context): Boolean = support.toggleMute(context)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

/** Receives Telegram test notification actions: inline replies, mark as read and call controls. */
class TelegramTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TelegramTest.onReceive(context, intent)
    }
}
