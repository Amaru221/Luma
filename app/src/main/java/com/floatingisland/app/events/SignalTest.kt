package com.floatingisland.app.events

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Debug/demo helper for the Signal integration on devices/emulators without Signal installed.
 * All the work is done by [VoipTestSupport]; the notifications are tagged
 * [SignalKit.MESSAGE_TEST_TAG] / [SignalKit.CALL_TEST_TAG] so [AppGraph] routes them through the
 * real Signal path (same parser, actions and PendingIntents as `org.thoughtcrime.securesms`).
 */
object SignalTest {
    const val TAG_MESSAGE = SignalKit.MESSAGE_TEST_TAG
    const val TAG_CALL = SignalKit.CALL_TEST_TAG
    const val MESSAGE_ID = 2211
    const val CALL_ID = 2212
    const val CHANNEL_MESSAGES = "island_signal_messages_test"
    const val CHANNEL_CALLS = "island_signal_calls_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.SIGNAL_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.SIGNAL_TEST.READ"
    const val ACTION_ANSWER = "com.floatingisland.app.action.SIGNAL_TEST.ANSWER"
    const val ACTION_DECLINE = "com.floatingisland.app.action.SIGNAL_TEST.DECLINE"
    const val ACTION_HANGUP = "com.floatingisland.app.action.SIGNAL_TEST.HANGUP"
    const val ACTION_MUTE = "com.floatingisland.app.action.SIGNAL_TEST.MUTE"
    const val LOG_TAG = "IslandSignal"
    const val DEFAULT_SENDER = "Emma"
    const val DEFAULT_TEXT = "¿Nos vemos esta tarde?"

    private val support = VoipTestSupport(
        kit = SignalKit,
        receiverClass = SignalTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.SIGNAL_TEST",
        channelPrefix = "island_signal",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        callId = CALL_ID,
        requestBase = 2400,
        voiceCaller = "Emma",
        videoCaller = "Lucas",
        testText = DEFAULT_TEXT,
        brandName = "Signal",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    /** Posts an incoming Signal-style call (voice or video); [video] picks a caller and video glyph. */
    fun postCall(context: Context, video: Boolean = false): Boolean = support.postCall(context, video)

    fun isCallActive(): Boolean = support.isCallActive()

    internal fun answerCall(context: Context): Boolean = support.answerCall(context)

    internal fun endCall(context: Context) = support.endCall(context)

    internal fun toggleMute(context: Context): Boolean = support.toggleMute(context)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

/** Receives Signal test notification actions: inline replies, mark as read and call controls. */
class SignalTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SignalTest.onReceive(context, intent)
    }
}
