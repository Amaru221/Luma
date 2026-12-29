package com.floatingisland.app.events

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.MainActivity
import com.floatingisland.app.R

/**
 * Shared debug/demo helper behind [WhatsAppTest] and [TelegramTest], so every supported chat app
 * (WhatsApp, Telegram…) can be exercised end to end on devices/emulators without the real app installed:
 *
 *  - [postMessage] posts a MessagingStyle notification tagged `kit.testMessageTag` with a real
 *    RemoteInput "Reply" action and a direct "Mark as read" action. [AppGraph] maps it through the exact
 *    same path as the real app package (brand identity, sender/message, inline reply) and the reply is
 *    delivered to the app's receiver.
 *  - [postCall] posts an incoming call notification tagged `kit.testCallTag` (CallStyle on API 31+,
 *    category call fallback below) with Answer / Decline actions. Answering re-posts an ongoing call
 *    notification with Hang up / Mute actions; Mute toggles Mute<->Unmute; Decline / Hang up cancels the
 *    notification. Everything happens through real PendingIntents so the island's call actions are
 *    exercised end to end.
 */
internal class VoipTestSupport(
    private val kit: VoipKit,
    private val receiverClass: Class<out BroadcastReceiver>,
    private val actionPrefix: String,
    private val channelPrefix: String,
    private val logTag: String,
    private val messageId: Int,
    private val callId: Int,
    private val requestBase: Int,
    private val voiceCaller: String,
    private val videoCaller: String,
    private val testText: String,
    /** Brand wording used in the call notification text, e.g. "WhatsApp" / "Telegram". */
    private val brandName: String,
) {
    val tagMessage: String get() = kit.testMessageTag
    val tagCall: String get() = kit.testCallTag
    val channelMessages: String get() = "${channelPrefix}_messages_test"
    val channelCalls: String get() = "${channelPrefix}_calls_test"
    val actionReply: String get() = "$actionPrefix.REPLY"
    val actionMarkRead: String get() = "$actionPrefix.READ"
    val actionAnswer: String get() = "$actionPrefix.ANSWER"
    val actionDecline: String get() = "$actionPrefix.DECLINE"
    val actionHangup: String get() = "$actionPrefix.HANGUP"
    val actionMute: String get() = "$actionPrefix.MUTE"

    private var callActive = false
    private var callVideo = false
    private var callMuted = false

    fun postMessage(
        context: Context,
        sender: String = kit.defaultTestSender(),
        text: String = testText,
    ): Boolean = runCatching {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        ensureChannel(
            manager,
            channelMessages,
            "$brandName message test",
            NotificationManager.IMPORTANCE_DEFAULT,
            "Test message notification routed through the $brandName message path",
        )
        val replyIntent = PendingIntent.getBroadcast(
            context,
            requestBase + 1,
            Intent(context, receiverClass).setAction(actionReply),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val remoteInput = RemoteInput.Builder(kit.testReplyResultKey()).setLabel("Reply").build()
        val replyAction = Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stat_island),
            "Reply",
            replyIntent,
        ).addRemoteInput(remoteInput).build()
        val readIntent = PendingIntent.getBroadcast(
            context,
            requestBase + 2,
            Intent(context, receiverClass).setAction(actionMarkRead),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val readAction = Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stat_island),
            "Mark as read",
            readIntent,
        ).build()
        val now = System.currentTimeMillis()
        val builder = Notification.Builder(context, channelMessages)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(sender)
            .setContentText(text)
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .addAction(replyAction)
            .addAction(readAction)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val me = Person.Builder().setName("You").setImportant(true).build()
            val them = Person.Builder().setName(sender).setImportant(true).build()
            builder.setStyle(
                Notification.MessagingStyle(me)
                    .setConversationTitle(sender)
                    .addMessage(text, now, them)
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setStyle(
                Notification.MessagingStyle("You")
                    .setConversationTitle(sender)
                    .addMessage(text, now, sender)
            )
        }
        manager.notify(tagMessage, messageId, builder.build())
        true
    }.onFailure { Log.w(logTag, "postMessage failed", it) }.getOrDefault(false)

    /** Posts an incoming [brandName]-style call (voice or video); [video] picks a caller and video glyph. */
    fun postCall(context: Context, video: Boolean = false): Boolean = runCatching {
        callActive = false
        callVideo = video
        callMuted = false
        postIncoming(context)
    }.onFailure { Log.w(logTag, "postCall failed", it) }.getOrDefault(false)

    /** True while the test call notification is in the ongoing (answered) phase. */
    fun isCallActive(): Boolean = callActive

    internal fun answerCall(context: Context): Boolean = runCatching {
        callActive = true
        callMuted = false
        postOngoing(context)
    }.getOrDefault(false)

    internal fun endCall(context: Context) {
        callActive = false
        callMuted = false
        runCatching { NotificationManagerCompat.from(context).cancel(tagCall, callId) }
    }

    internal fun toggleMute(context: Context): Boolean = runCatching {
        callMuted = !callMuted
        postOngoing(context)
    }.getOrDefault(false)

    /** Handles a broadcast sent to the app's receiver (reply, mark as read, call actions). */
    fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val graph = (context.applicationContext as? FloatingIslandApp)?.graph
        when (action) {
            actionReply -> {
                val results = RemoteInput.getResultsFromIntent(intent)
                val text = results?.getCharSequence(kit.testReplyResultKey())?.toString()?.trim().orEmpty()
                Log.i(logTag, "RemoteInput reply received: \"$text\" (results=${results != null})")
                if (text.isNotEmpty()) {
                    kit.onTestReplyReceived(graph, text)
                    NotificationManagerCompat.from(context).cancel(tagMessage, messageId)
                }
            }

            actionMarkRead -> {
                Log.i(logTag, "Message marked as read")
                NotificationManagerCompat.from(context).cancel(tagMessage, messageId)
            }

            actionAnswer -> {
                Log.i(logTag, "Call action: Answer")
                answerCall(context)
            }

            actionDecline -> {
                Log.i(logTag, "Call action: Decline")
                endCall(context)
            }

            actionHangup -> {
                Log.i(logTag, "Call action: Hang up")
                endCall(context)
            }

            actionMute -> {
                Log.i(logTag, "Call action: Mute toggle")
                toggleMute(context)
            }
        }
    }

    private fun callerName(video: Boolean): String = if (video) videoCaller else voiceCaller

    private fun postIncoming(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        ensureChannel(
            manager,
            channelCalls,
            "$brandName call test",
            NotificationManager.IMPORTANCE_HIGH,
            "Test $brandName call notifications (Answer / Decline / Hang up / Mute)",
        )
        val name = callerName(callVideo)
        val answer = actionIntent(context, actionAnswer, requestBase + 11)
        val decline = actionIntent(context, actionDecline, requestBase + 12)
        val builder = Notification.Builder(context, channelCalls)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(name)
            .setContentText(if (callVideo) "$brandName video call" else "$brandName voice call")
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenIntent(context), true)
            .addExtras(Bundle().apply { putBoolean("android.callIsVideo", callVideo) })
            .addAction(callAction(context, "Decline", decline))
            .addAction(callAction(context, "Answer", answer))
        // The plain category-call notification (same actions/extras) is the fallback when the platform
        // rejects CallStyle because full-screen-intent access is not granted (e.g. fresh emulator).
        val fallback = builder.build()
        return notifyCall(context, manager, builder, fallback, name)
    }

    private fun postOngoing(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        ensureChannel(
            manager,
            channelCalls,
            "$brandName call test",
            NotificationManager.IMPORTANCE_HIGH,
            "Test $brandName call notifications (Answer / Decline / Hang up / Mute)",
        )
        val name = callerName(callVideo)
        val hangup = actionIntent(context, actionHangup, requestBase + 13)
        val mute = actionIntent(context, actionMute, requestBase + 14)
        val builder = Notification.Builder(context, channelCalls)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(name)
            .setContentText(if (callVideo) "$brandName video call" else "$brandName voice call")
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenIntent(context), true)
            .addExtras(Bundle().apply { putBoolean("android.callIsVideo", callVideo) })
            .addAction(callAction(context, "Hang up", hangup))
            .addAction(callAction(context, if (callMuted) "Unmute" else "Mute", mute))
        val fallback = builder.build()
        return notifyCall(context, manager, builder, fallback, name)
    }

    /**
     * Posts a CallStyle notification when API 31+ and the platform accepts it (requires full-screen
     * intent access for non-calling apps); otherwise falls back to the plain category-call notification.
     */
    private fun notifyCall(
        context: Context,
        manager: NotificationManager,
        builder: Notification.Builder,
        fallback: Notification,
        name: String,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val person = Person.Builder().setName(name).setImportant(true).build()
            if (callActive) {
                val hangup = actionIntent(context, actionHangup, requestBase + 13)
                builder.setStyle(Notification.CallStyle.forOngoingCall(person, hangup).setIsVideo(callVideo))
            } else {
                val answer = actionIntent(context, actionAnswer, requestBase + 11)
                val decline = actionIntent(context, actionDecline, requestBase + 12)
                builder.setStyle(
                    Notification.CallStyle.forIncomingCall(person, decline, answer).setIsVideo(callVideo)
                )
            }
            val styled = builder.build()
            val styledOk = runCatching { manager.notify(tagCall, callId, styled) }.isSuccess
            if (styledOk) return true
            Log.w(logTag, "CallStyle rejected (no full-screen intent access); posting category-call fallback")
        }
        manager.notify(tagCall, callId, fallback)
        return true
    }

    private fun callAction(context: Context, label: String, intent: PendingIntent): Notification.Action =
        Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stat_island),
            label,
            intent,
        ).build()

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, receiverClass).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** CallStyle requires a foreground service, a user-initiated job or a full-screen intent. */
    private fun fullScreenIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestBase + 30,
            Intent(context, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun ensureChannel(
        manager: NotificationManager,
        id: String,
        name: String,
        importance: Int,
        description: String,
    ) {
        if (manager.getNotificationChannel(id) != null) return
        manager.createNotificationChannel(
            NotificationChannel(id, name, importance).apply { this.description = description }
        )
    }
}

/** Per-kit hooks the generic [VoipTestSupport] needs without knowing about Android graphs. */
internal fun VoipKit.defaultTestSender(): String = when (this) {
    TelegramKit -> "Marta"
    SignalKit -> "Emma"
    DiscordKit -> "Alex"
    else -> "Luc\u00eda"
}

internal fun VoipKit.testReplyResultKey(): String = when (this) {
    TelegramKit -> TelegramKit.TEST_REPLY_RESULT_KEY
    SignalKit -> SignalKit.TEST_REPLY_RESULT_KEY
    DiscordKit -> DiscordKit.TEST_REPLY_RESULT_KEY
    else -> WhatsAppKit.TEST_REPLY_RESULT_KEY
}

internal fun VoipKit.onTestReplyReceived(graph: AppGraph?, text: String) {
    when (this) {
        TelegramKit -> graph?.onTelegramReplyReceived(text)
        SignalKit -> graph?.onSignalReplyReceived(text)
        DiscordKit -> graph?.onDiscordReplyReceived(text)
        else -> graph?.onWhatsAppReplyReceived(text)
    }
}
