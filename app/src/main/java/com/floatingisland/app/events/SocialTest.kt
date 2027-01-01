package com.floatingisland.app.events

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Person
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
 * N28: shared debug/demo helper behind [XTest] and [InstagramTest] so social notification support can
 * be exercised end to end without the real app installed. Posts a MessagingStyle notification tagged
 * with the kit's test tag (routed through the real brand path) with a real RemoteInput Reply action and
 * a direct Mark as read action; replies arrive through the kit's receiver and update LiveStatus.
 */
internal class SocialTestSupport(
    private val kit: SocialKit,
    private val receiverClass: Class<out BroadcastReceiver>,
    private val actionPrefix: String,
    private val channelPrefix: String,
    private val logTag: String,
    private val messageId: Int,
    private val requestBase: Int,
    private val defaultSender: String,
    private val defaultText: String,
    private val brandName: String,
) {
    val tagMessage: String get() = kit.testMessageTag
    val channelMessages: String get() = "${channelPrefix}_messages_test"
    val actionReply: String get() = "$actionPrefix.REPLY"
    val actionMarkRead: String get() = "$actionPrefix.READ"

    fun postMessage(context: Context, sender: String = defaultSender, text: String = defaultText): Boolean =
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            ensureChannel(
                manager,
                channelMessages,
                "$brandName notification test",
                NotificationManager.IMPORTANCE_DEFAULT,
                "Test $brandName notifications routed through the $brandName notification path",
            )
            val replyIntent = pendingBroadcast(context, actionReply, requestBase + 1, mutable = true)
            val remoteInput = RemoteInput.Builder(kit.testReplyResultKey).setLabel("Reply").build()
            val replyAction = Notification.Action.Builder(
                Icon.createWithResource(context, R.drawable.ic_stat_island),
                "Reply",
                replyIntent,
            ).addRemoteInput(remoteInput).build()
            val readIntent = pendingBroadcast(context, actionMarkRead, requestBase + 2, mutable = false)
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

    fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val graph = (context.applicationContext as? FloatingIslandApp)?.graph
        when (action) {
            actionReply -> {
                val results = RemoteInput.getResultsFromIntent(intent)
                val text = results?.getCharSequence(kit.testReplyResultKey)?.toString()?.trim().orEmpty()
                Log.i(logTag, "RemoteInput reply received: \"$text\" (results=${results != null})")
                if (text.isNotEmpty()) {
                    kit.onSocialTestReplyReceived(graph, text)
                    NotificationManagerCompat.from(context).cancel(tagMessage, messageId)
                }
            }

            actionMarkRead -> {
                Log.i(logTag, "Notification marked as read")
                NotificationManagerCompat.from(context).cancel(tagMessage, messageId)
            }
        }
    }

    private fun pendingBroadcast(context: Context, action: String, requestCode: Int, mutable: Boolean): android.app.PendingIntent =
        android.app.PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, receiverClass).setAction(action),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                if (mutable) android.app.PendingIntent.FLAG_MUTABLE else android.app.PendingIntent.FLAG_IMMUTABLE,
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

internal fun SocialKit.onSocialTestReplyReceived(graph: AppGraph?, text: String) {
    when (this) {
        XKit -> graph?.onXReplyReceived(text)
        InstagramKit -> graph?.onInstagramReplyReceived(text)
        ThreadsKit -> graph?.onThreadsReplyReceived(text)
        FacebookKit -> graph?.onFacebookReplyReceived(text)
        TikTokKit -> graph?.onTikTokReplyReceived(text)
        LinkedInKit -> graph?.onLinkedInReplyReceived(text)
        RedditKit -> graph?.onRedditReplyReceived(text)
        PinterestKit -> graph?.onPinterestReplyReceived(text)
        BlueskyKit -> graph?.onBlueskyReplyReceived(text)
        MastodonKit -> graph?.onMastodonReplyReceived(text)
        else -> Unit
    }
}

/** Debug/demo helper for X (Twitter) notifications. */
object XTest {
    const val TAG_MESSAGE = XKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2411
    const val CHANNEL_MESSAGES = "island_x_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.X_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.X_TEST.READ"
    const val LOG_TAG = "IslandX"
    const val DEFAULT_SENDER = "Lucía"
    const val DEFAULT_TEXT = "Te ha mencionado en una publicación"

    private val support = SocialTestSupport(
        kit = XKit,
        receiverClass = XTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.X_TEST",
        channelPrefix = "island_x",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 2600,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "X",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

/** Receives X test notification actions: inline replies and mark as read. */
class XTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        XTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for Instagram notifications. */
object InstagramTest {
    const val TAG_MESSAGE = InstagramKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2421
    const val CHANNEL_MESSAGES = "island_instagram_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.INSTAGRAM_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.INSTAGRAM_TEST.READ"
    const val LOG_TAG = "IslandInstagram"
    const val DEFAULT_SENDER = "Marta"
    const val DEFAULT_TEXT = "Le ha gustado tu publicación"

    private val support = SocialTestSupport(
        kit = InstagramKit,
        receiverClass = InstagramTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.INSTAGRAM_TEST",
        channelPrefix = "island_instagram",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 2700,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "Instagram",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

/** Receives Instagram test notification actions: inline replies and mark as read. */
class InstagramTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        InstagramTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for Threads notifications. */
object ThreadsTest {
    const val TAG_MESSAGE = ThreadsKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2431
    const val CHANNEL_MESSAGES = "island_threads_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.THREADS_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.THREADS_TEST.READ"
    const val LOG_TAG = "IslandThreads"
    const val DEFAULT_SENDER = "Lucía"
    const val DEFAULT_TEXT = "Ha respondido a tu hilo"

    private val support = SocialTestSupport(
        kit = ThreadsKit,
        receiverClass = ThreadsTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.THREADS_TEST",
        channelPrefix = "island_threads",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 2800,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "Threads",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class ThreadsTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ThreadsTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for Facebook notifications. */
object FacebookTest {
    const val TAG_MESSAGE = FacebookKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2441
    const val CHANNEL_MESSAGES = "island_facebook_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.FACEBOOK_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.FACEBOOK_TEST.READ"
    const val LOG_TAG = "IslandFacebook"
    const val DEFAULT_SENDER = "Carlos"
    const val DEFAULT_TEXT = "Le ha gustado tu publicación"

    private val support = SocialTestSupport(
        kit = FacebookKit,
        receiverClass = FacebookTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.FACEBOOK_TEST",
        channelPrefix = "island_facebook",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 2900,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "Facebook",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class FacebookTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        FacebookTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for TikTok notifications. */
object TikTokTest {
    const val TAG_MESSAGE = TikTokKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2451
    const val CHANNEL_MESSAGES = "island_tiktok_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.TIKTOK_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.TIKTOK_TEST.READ"
    const val LOG_TAG = "IslandTikTok"
    const val DEFAULT_SENDER = "Sofía"
    const val DEFAULT_TEXT = "Ha comentado tu vídeo"

    private val support = SocialTestSupport(
        kit = TikTokKit,
        receiverClass = TikTokTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.TIKTOK_TEST",
        channelPrefix = "island_tiktok",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 3000,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "TikTok",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class TikTokTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TikTokTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for LinkedIn notifications. */
object LinkedInTest {
    const val TAG_MESSAGE = LinkedInKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2461
    const val CHANNEL_MESSAGES = "island_linkedin_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.LINKEDIN_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.LINKEDIN_TEST.READ"
    const val LOG_TAG = "IslandLinkedIn"
    const val DEFAULT_SENDER = "Elena"
    const val DEFAULT_TEXT = "Te ha enviado una invitación"

    private val support = SocialTestSupport(
        kit = LinkedInKit,
        receiverClass = LinkedInTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.LINKEDIN_TEST",
        channelPrefix = "island_linkedin",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 3100,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "LinkedIn",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class LinkedInTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        LinkedInTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for Reddit notifications. */
object RedditTest {
    const val TAG_MESSAGE = RedditKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2471
    const val CHANNEL_MESSAGES = "island_reddit_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.REDDIT_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.REDDIT_TEST.READ"
    const val LOG_TAG = "IslandReddit"
    const val DEFAULT_SENDER = "Alex"
    const val DEFAULT_TEXT = "Ha respondido a tu comentario"

    private val support = SocialTestSupport(
        kit = RedditKit,
        receiverClass = RedditTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.REDDIT_TEST",
        channelPrefix = "island_reddit",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 3200,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "Reddit",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class RedditTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        RedditTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for Pinterest notifications. */
object PinterestTest {
    const val TAG_MESSAGE = PinterestKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2481
    const val CHANNEL_MESSAGES = "island_pinterest_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.PINTEREST_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.PINTEREST_TEST.READ"
    const val LOG_TAG = "IslandPinterest"
    const val DEFAULT_SENDER = "Nora"
    const val DEFAULT_TEXT = "Ha guardado tu idea"

    private val support = SocialTestSupport(
        kit = PinterestKit,
        receiverClass = PinterestTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.PINTEREST_TEST",
        channelPrefix = "island_pinterest",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 3300,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "Pinterest",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class PinterestTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PinterestTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for Bluesky notifications. */
object BlueskyTest {
    const val TAG_MESSAGE = BlueskyKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2491
    const val CHANNEL_MESSAGES = "island_bluesky_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.BLUESKY_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.BLUESKY_TEST.READ"
    const val LOG_TAG = "IslandBluesky"
    const val DEFAULT_SENDER = "Marta"
    const val DEFAULT_TEXT = "Te ha mencionado en una publicación"

    private val support = SocialTestSupport(
        kit = BlueskyKit,
        receiverClass = BlueskyTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.BLUESKY_TEST",
        channelPrefix = "island_bluesky",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 3400,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "Bluesky",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class BlueskyTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        BlueskyTest.onReceive(context, intent)
    }
}

/** Debug/demo helper for official Mastodon client notifications. */
object MastodonTest {
    const val TAG_MESSAGE = MastodonKit.TEST_MESSAGE_TAG
    const val MESSAGE_ID = 2501
    const val CHANNEL_MESSAGES = "island_mastodon_messages_test"
    const val ACTION_REPLY = "com.floatingisland.app.action.MASTODON_TEST.REPLY"
    const val ACTION_MARK_READ = "com.floatingisland.app.action.MASTODON_TEST.READ"
    const val LOG_TAG = "IslandMastodon"
    const val DEFAULT_SENDER = "Diego"
    const val DEFAULT_TEXT = "Ha respondido a tu publicación"

    private val support = SocialTestSupport(
        kit = MastodonKit,
        receiverClass = MastodonTestReceiver::class.java,
        actionPrefix = "com.floatingisland.app.action.MASTODON_TEST",
        channelPrefix = "island_mastodon",
        logTag = LOG_TAG,
        messageId = MESSAGE_ID,
        requestBase = 3500,
        defaultSender = DEFAULT_SENDER,
        defaultText = DEFAULT_TEXT,
        brandName = "Mastodon",
    )

    fun postMessage(context: Context, sender: String = DEFAULT_SENDER, text: String = DEFAULT_TEXT): Boolean =
        support.postMessage(context, sender, text)

    internal fun onReceive(context: Context, intent: Intent) = support.onReceive(context, intent)
}

class MastodonTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MastodonTest.onReceive(context, intent)
    }
}
