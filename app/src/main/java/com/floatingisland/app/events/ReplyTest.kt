package com.floatingisland.app.events

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.R

/**
 * Debug/demo helper for inline RemoteInput replies (N1): posts a notification from this app carrying a
 * real "Reply" RemoteInput action, and [ReplyTestReceiver] captures the reply text sent from the island,
 * logs it (`IslandReply`), updates the Live tab and removes the notification.
 *
 * Our own notifications are normally filtered out by [AppGraph]; only notifications tagged [TAG] are
 * allowed through so this round trip can be exercised end-to-end without a third-party messaging app.
 */
object ReplyTest {
    const val TAG = "floating_island_reply_test"
    const val NOTIFICATION_ID = 2001
    const val CHANNEL_ID = "island_reply_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.TEST_REPLY"
    const val RESULT_KEY = "reply_text"
    const val LOG_TAG = "IslandReply"

    /** Posts the test notification; returns false when the system rejected it (e.g. missing permission). */
    fun post(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Inline reply test",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Test notification for inline RemoteInput replies from Luma"
                }
            )
        }
        val replyIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReplyTestReceiver::class.java).setAction(ACTION_REPLY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val remoteInput = RemoteInput.Builder(RESULT_KEY).setLabel("Reply").build()
        val replyAction = Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stat_island),
            "Reply",
            replyIntent,
        ).addRemoteInput(remoteInput).build()
        val text = "Hello, where is my food?"
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle("Cat")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .addAction(replyAction)
            .setAutoCancel(true)
            .build()
        manager.notify(TAG, NOTIFICATION_ID, notification)
        true
    }.getOrDefault(false)
}

/** Receives the RemoteInput result sent by the island's reply surface for [ReplyTest]. */
class ReplyTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val results = RemoteInput.getResultsFromIntent(intent)
        val text = results?.getCharSequence(ReplyTest.RESULT_KEY)?.toString()?.trim().orEmpty()
        Log.i(ReplyTest.LOG_TAG, "RemoteInput reply received: \"$text\" (results=${results != null})")
        if (text.isEmpty()) return
        (context.applicationContext as? FloatingIslandApp)?.graph?.onTestReplyReceived(text)
        NotificationManagerCompat.from(context).cancel(ReplyTest.TAG, ReplyTest.NOTIFICATION_ID)
    }
}
