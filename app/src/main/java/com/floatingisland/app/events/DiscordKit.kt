package com.floatingisland.app.events

import com.floatingisland.core.model.CallOrigin

/**
 * Discord implementation of [VoipKit] (blurple identity #5865F2, package `com.discord`, plus the in-app
 * test tags that travel this exact path). Direct-message notifications and voice/video call
 * notifications share the generic [VoipKit] parsing rules with WhatsApp, Telegram and Signal.
 */
object DiscordKit : VoipKit {
    const val PACKAGE = "com.discord"
    const val MESSAGE_TEST_TAG = "floating_island_discord_message_test"
    const val CALL_TEST_TAG = "floating_island_discord_call_test"
    const val DISCORD_BLURPLE = 0xFF5865F2L
    const val CALL_KEY = "call:discord"
    const val TEST_REPLY_RESULT_KEY = "floating_island_discord_reply"

    override val id: String = "discord"
    override val label: String = "Discord"
    override val accent: Long = DISCORD_BLURPLE
    override val callKey: String = CALL_KEY
    override val origin: CallOrigin = CallOrigin.Discord
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = MESSAGE_TEST_TAG
    override val testCallTag: String = CALL_TEST_TAG
    override val appWords: List<String> = listOf("discord")
    override val genericNames: Set<String> = setOf(
        "discord", "discord call", "discord voice call", "discord video call", "incoming call",
        "incoming discord call", "call", "calling", "phone", "messages", "message", "llamada",
        "llamada entrante", "llamada de discord", "videollamada", "mensajes", "mensaje",
    )

    fun isDiscordPackage(packageName: String): Boolean = isAppPackage(packageName)

    /** True for the real Discord package and for the in-app Discord test notifications. */
    fun isDiscordSource(packageName: String, tag: String?): Boolean = isSource(packageName, tag)

    /** Virtual package used for test notifications so they travel the real Discord code path. */
    fun virtualPackage(packageName: String, tag: String?): String = virtualPackageFor(packageName, tag)
}
