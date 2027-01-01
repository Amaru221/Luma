package com.floatingisland.app.events

import com.floatingisland.core.model.ChatBrand
import java.util.Locale

/**
 * N28/N29: notification identity for social apps (X/Twitter, Instagram, Threads, Facebook, TikTok,
 * LinkedIn, Reddit, Pinterest, Bluesky and the official Mastodon client). These apps do not expose a
 * VoIP call path in Luma, so they are kept separate from [VoipKit]: only brand identity, package/test
 * detection and sender/message extraction are modeled here and reused by `AppGraph.mapNotification`.
 */
interface SocialKit {
    val id: String
    val label: String
    val accent: Long
    val brand: ChatBrand
    val packages: List<String>
    val virtualPackage: String
    val testMessageTag: String
    val testReplyResultKey: String
    val genericNames: Set<String>

    fun isAppPackage(packageName: String): Boolean = packageName in packages

    fun isTestMessageTag(tag: String?): Boolean = tag == testMessageTag

    /** True for the real app packages and for the in-app test notifications of this app. */
    fun isSource(packageName: String, tag: String?): Boolean =
        isAppPackage(packageName) || isTestMessageTag(tag)

    /** Package used in the island models: test notifications map to the virtual (real) package. */
    fun virtualPackageFor(packageName: String, tag: String?): String =
        if (isTestMessageTag(tag)) virtualPackage else packageName

    fun appLabel(packageName: String): String = label

    fun isGenericName(value: String): Boolean {
        val v = value.trim().lowercase(Locale.US)
        return v.isEmpty() || v in genericNames
    }

    /** Chat/sender title for a message or social notification. */
    fun messageSender(
        conversationTitle: String?,
        title: String?,
        latestSender: String?,
        fallback: String = label,
    ): String {
        val candidates = listOf(conversationTitle, title, latestSender)
        return candidates.firstOrNull { !it.isNullOrBlank() && !isGenericName(it) }?.trim() ?: fallback
    }

    /** Message/notification preview text: richest/newest payload first. */
    fun messageText(
        latestMessage: String?,
        bigText: String?,
        shortText: String?,
        lines: String?,
    ): String =
        listOf(latestMessage, bigText, shortText, lines)
            .firstOrNull { !it.isNullOrBlank() }?.trim()
            ?: "Nueva notificación"
}

/** X (Twitter) notification identity: package `com.twitter.android` (+ Lite) and its in-app test tag. */
object XKit : SocialKit {
    const val PACKAGE = "com.twitter.android"
    const val PACKAGE_LITE = "com.twitter.android.lite"
    const val TEST_MESSAGE_TAG = "floating_island_x_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_x_reply"
    /** Current X identity is white-on-black; brightened for dark capsules. */
    const val X_LIGHT = 0xFFE7E9EAL

    override val id: String = "x"
    override val label: String = "X"
    override val accent: Long = X_LIGHT
    override val brand: ChatBrand = ChatBrand.X
    override val packages: List<String> = listOf(PACKAGE, PACKAGE_LITE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "x", "twitter", "x notification", "x notifications", "new notification", "notification",
        "notificación", "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )

    fun isXPackage(packageName: String): Boolean = isAppPackage(packageName)

    fun isXSource(packageName: String, tag: String?): Boolean = isSource(packageName, tag)

    fun virtualPackage(packageName: String, tag: String?): String = virtualPackageFor(packageName, tag)
}

/** Instagram notification identity: package `com.instagram.android` (+ Lite) and its in-app test tag. */
object InstagramKit : SocialKit {
    const val PACKAGE = "com.instagram.android"
    const val PACKAGE_LITE = "com.instagram.lite"
    const val TEST_MESSAGE_TAG = "floating_island_instagram_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_instagram_reply"
    const val INSTAGRAM_PINK = 0xFFE1306CL

    override val id: String = "instagram"
    override val label: String = "Instagram"
    override val accent: Long = INSTAGRAM_PINK
    override val brand: ChatBrand = ChatBrand.Instagram
    override val packages: List<String> = listOf(PACKAGE, PACKAGE_LITE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "instagram", "instagram notification", "instagram notifications", "new notification",
        "notification", "notificación", "notificaciones", "nuevo mensaje", "mensaje", "messages",
        "message",
    )

    fun isInstagramPackage(packageName: String): Boolean = isAppPackage(packageName)

    fun isInstagramSource(packageName: String, tag: String?): Boolean = isSource(packageName, tag)

    fun virtualPackage(packageName: String, tag: String?): String = virtualPackageFor(packageName, tag)
}

/** Threads (Meta) notification identity. */
object ThreadsKit : SocialKit {
    const val PACKAGE = "com.instagram.barcelona"
    const val TEST_MESSAGE_TAG = "floating_island_threads_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_threads_reply"
    const val THREADS_LIGHT = 0xFFE7E9EAL

    override val id: String = "threads"
    override val label: String = "Threads"
    override val accent: Long = THREADS_LIGHT
    override val brand: ChatBrand = ChatBrand.Threads
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "threads", "threads notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** Facebook (main app and Lite) notification identity. */
object FacebookKit : SocialKit {
    const val PACKAGE = "com.facebook.katana"
    const val PACKAGE_LITE = "com.facebook.lite"
    const val TEST_MESSAGE_TAG = "floating_island_facebook_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_facebook_reply"
    const val FACEBOOK_BLUE = 0xFF1877F2L

    override val id: String = "facebook"
    override val label: String = "Facebook"
    override val accent: Long = FACEBOOK_BLUE
    override val brand: ChatBrand = ChatBrand.Facebook
    override val packages: List<String> = listOf(PACKAGE, PACKAGE_LITE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "facebook", "facebook notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** TikTok notification identity (global and international packages). */
object TikTokKit : SocialKit {
    const val PACKAGE = "com.zhiliaoapp.musically"
    const val PACKAGE_TR = "com.ss.android.ugc.trill"
    const val TEST_MESSAGE_TAG = "floating_island_tiktok_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_tiktok_reply"
    const val TIKTOK_PINK = 0xFFFE2C55L

    override val id: String = "tiktok"
    override val label: String = "TikTok"
    override val accent: Long = TIKTOK_PINK
    override val brand: ChatBrand = ChatBrand.TikTok
    override val packages: List<String> = listOf(PACKAGE, PACKAGE_TR)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "tiktok", "tiktok notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** LinkedIn notification identity. */
object LinkedInKit : SocialKit {
    const val PACKAGE = "com.linkedin.android"
    const val TEST_MESSAGE_TAG = "floating_island_linkedin_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_linkedin_reply"
    const val LINKEDIN_BLUE = 0xFF0A66C2L

    override val id: String = "linkedin"
    override val label: String = "LinkedIn"
    override val accent: Long = LINKEDIN_BLUE
    override val brand: ChatBrand = ChatBrand.LinkedIn
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "linkedin", "linkedin notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** Reddit notification identity. */
object RedditKit : SocialKit {
    const val PACKAGE = "com.reddit.frontpage"
    const val TEST_MESSAGE_TAG = "floating_island_reddit_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_reddit_reply"
    const val REDDIT_ORANGE = 0xFFFF4500L

    override val id: String = "reddit"
    override val label: String = "Reddit"
    override val accent: Long = REDDIT_ORANGE
    override val brand: ChatBrand = ChatBrand.Reddit
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "reddit", "reddit notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** Pinterest notification identity. */
object PinterestKit : SocialKit {
    const val PACKAGE = "com.pinterest"
    const val TEST_MESSAGE_TAG = "floating_island_pinterest_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_pinterest_reply"
    const val PINTEREST_RED = 0xFFE60023L

    override val id: String = "pinterest"
    override val label: String = "Pinterest"
    override val accent: Long = PINTEREST_RED
    override val brand: ChatBrand = ChatBrand.Pinterest
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "pinterest", "pinterest notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** Bluesky notification identity. */
object BlueskyKit : SocialKit {
    const val PACKAGE = "xyz.blueskyweb.app"
    const val TEST_MESSAGE_TAG = "floating_island_bluesky_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_bluesky_reply"
    const val BLUESKY_BLUE = 0xFF1185FEL

    override val id: String = "bluesky"
    override val label: String = "Bluesky"
    override val accent: Long = BLUESKY_BLUE
    override val brand: ChatBrand = ChatBrand.Bluesky
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "bluesky", "bluesky notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** Official Mastodon Android client notification identity. */
object MastodonKit : SocialKit {
    const val PACKAGE = "org.joinmastodon.android"
    const val TEST_MESSAGE_TAG = "floating_island_mastodon_notification_test"
    const val TEST_REPLY_RESULT_KEY = "floating_island_mastodon_reply"
    const val MASTODON_PURPLE = 0xFF6364FFL

    override val id: String = "mastodon"
    override val label: String = "Mastodon"
    override val accent: Long = MASTODON_PURPLE
    override val brand: ChatBrand = ChatBrand.Mastodon
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = TEST_MESSAGE_TAG
    override val testReplyResultKey: String = TEST_REPLY_RESULT_KEY
    override val genericNames: Set<String> = setOf(
        "mastodon", "mastodon notification", "new notification", "notification", "notificación",
        "notificaciones", "nuevo mensaje", "mensaje", "messages", "message",
    )
}

/** Registry of supported social notification sources (N28/N29). */
object SocialKits {
    val all: List<SocialKit> = listOf(
        XKit, InstagramKit,
        ThreadsKit, FacebookKit, TikTokKit, LinkedInKit,
        RedditKit, PinterestKit, BlueskyKit, MastodonKit,
    )

    fun forSource(packageName: String, tag: String?): SocialKit? =
        all.firstOrNull { it.isSource(packageName, tag) }
}
