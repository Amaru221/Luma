package com.floatingisland.app.events

import com.floatingisland.core.model.ChatBrand

/**
 * Maps a (virtualised) notification package to its brand so WhatsApp / Telegram / Signal / Discord /
 * X / Instagram message pills, pulses and cards show the app logo by default. Any other package keeps
 * the sender-initial avatar.
 */
fun chatBrandForPackage(packageName: String): ChatBrand? = when {
    WhatsAppKit.isWhatsAppPackage(packageName) -> ChatBrand.WhatsApp
    TelegramKit.isTelegramPackage(packageName) -> ChatBrand.Telegram
    SignalKit.isSignalPackage(packageName) -> ChatBrand.Signal
    DiscordKit.isDiscordPackage(packageName) -> ChatBrand.Discord
    XKit.isXPackage(packageName) -> ChatBrand.X
    InstagramKit.isInstagramPackage(packageName) -> ChatBrand.Instagram
    ThreadsKit.isAppPackage(packageName) -> ChatBrand.Threads
    FacebookKit.isAppPackage(packageName) -> ChatBrand.Facebook
    TikTokKit.isAppPackage(packageName) -> ChatBrand.TikTok
    LinkedInKit.isAppPackage(packageName) -> ChatBrand.LinkedIn
    RedditKit.isAppPackage(packageName) -> ChatBrand.Reddit
    PinterestKit.isAppPackage(packageName) -> ChatBrand.Pinterest
    BlueskyKit.isAppPackage(packageName) -> ChatBrand.Bluesky
    MastodonKit.isAppPackage(packageName) -> ChatBrand.Mastodon
    else -> null
}
