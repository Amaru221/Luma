package com.floatingisland.app.events

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Debug/demo helper for the Discord integration on devices/emulators without Discord installed.
 * All the work is done by [VoipTestSupport]; the notifications are tagged
 * [DiscordKit.MESSAGE_TEST_TAG] / [DiscordKit.CALL_TEST_TAG] so [AppGraph] routes them through the
 * real Discord path (same parser, actions and PendingIntents as `com.discord`).
 */
object DiscordTest {
    const val TAG_MESSAGE = DiscordKit.MESSAGE_TEST_TAG
    const val TAG_CALL = DiscordKit.CALL_TEST_TAG
    const val MESSAGE_ID = 2311
    const val CALL_ID = 2312
    const val CHANNEL_MESSAGES = "island_discord_messages_test"
    const val CHANNEL_CALLS = "island_discord_calls_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.DISCORD_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.DISCORD_TEST.READ"
    const val ACTION_ANSWER = "com.floatingisland.app.action.DISCORD_TEST.ANSWER"
    const val ACTION_DECLINE = "com.floatingisland.app.action.DISCORD_TEST.DECLINE"
    const val ACTION_HANGUP = "com.floatingisland.app.action.DISCORD_TEST.HANGUP"
    const val ACTION_MUTE = "com.floatingisland.app.action.DISCORD_TEST.MUTE"
    const val LOG_TAG = "IslandDiscord"
    const val DEFAULT_SENDER = "Alex"
    const val DEFAULT_TEXT = "¿Entras a la llamada?"

    private val support = VoipTestSupport(
        kit = DiscordKit,
        receiverClass = DiscordTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.DISCORD_TEST",
        channelPrefix = "island_discord",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        callId = CALL_ID,
        requestBase = 2500,
        voiceCaller = "Alex",
        videoCaller = "Nora",
        testText = DEFAULT_TEXT,
        brandName = "Discord",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    /** Posts an incoming Discord-style call (voice or video); [video] picks a caller and video glyph. */
    fun postCall(context: Context, video: Boolean = false): Boolean = support.postCall(context, video)

    fun isCallActive(): Boolean = support.isCallActive()

    internal fun answerCall(context: Context): Boolean = support.answerCall(context)

    internal fun endCall(context: Context) = support.endCall(context)

    internal fun toggleMute(context: Context): Boolean = support.toggleMute(context)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

/** Receives Discord test notification actions: inline replies, mark as read and call controls. */
class DiscordTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DiscordTest.onReceive(context, intent)
    }
}
