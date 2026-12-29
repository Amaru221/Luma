package com.floatingisland.app.events

import com.floatingisland.core.model.ChatBrand

/**
 * Maps a (virtualised) notification package to its chat brand so WhatsApp / Telegram / Signal / Discord
 * message pills, pulses and cards show the app logo by default. Any other package keeps the sender-initial avatar.
 */
fun chatBrandForPackage(packageName: String): ChatBrand? = when {
    WhatsAppKit.isWhatsAppPackage(packageName) -> ChatBrand.WhatsApp
    TelegramKit.isTelegramPackage(packageName) -> ChatBrand.Telegram
    SignalKit.isSignalPackage(packageName) -> ChatBrand.Signal
    DiscordKit.isDiscordPackage(packageName) -> ChatBrand.Discord
    else -> null
}
