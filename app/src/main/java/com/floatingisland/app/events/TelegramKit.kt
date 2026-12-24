package com.floatingisland.app.events

import com.floatingisland.core.model.CallOrigin

/**
 * Telegram implementation of [VoipKit]: Telegram (official, beta, web), Telegram X and Plus Messenger,
 * with the Telegram blue identity (#2AABEE) and the same message / VoIP-call parsing rules shared with
 * [WhatsAppKit]. In-app test notifications (tags below) travel this exact path so the feature can be
 * exercised end to end on devices without Telegram installed.
 */
object TelegramKit : VoipKit {
    const val PACKAGE = "org.telegram.messenger"
    const val PACKAGE_BETA = "org.telegram.messenger.beta"
    const val PACKAGE_WEB = "org.telegram.messenger.web"
    const val PACKAGE_X = "org.thunderdog.challegram"
    const val PACKAGE_PLUS = "org.telegram.plus"
    const val MESSAGE_TEST_TAG = "floating_island_telegram_message_test"
    const val CALL_TEST_TAG = "floating_island_telegram_call_test"
    const val TELEGRAM_BLUE = 0xFF2AABEEL
    const val CALL_KEY = "call:telegram"
    const val TEST_REPLY_RESULT_KEY = "floating_island_telegram_reply"

    override val id: String = "telegram"
    override val label: String = "Telegram"
    override val accent: Long = TELEGRAM_BLUE
    override val callKey: String = CALL_KEY
    override val origin: CallOrigin = CallOrigin.Telegram
    override val packages: List<String> = listOf(PACKAGE, PACKAGE_BETA, PACKAGE_WEB, PACKAGE_X, PACKAGE_PLUS)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = MESSAGE_TEST_TAG
    override val testCallTag: String = CALL_TEST_TAG
    override val appWords: List<String> = listOf("telegram")
    override val genericNames: Set<String> = setOf(
        "telegram", "telegram x", "plus messenger", "telegram call", "telegram voice call",
        "telegram video call", "incoming call", "incoming telegram call", "call", "calling", "phone",
        "messages", "message", "llamada", "llamada entrante", "llamada de telegram", "videollamada",
        "mensajes", "mensaje",
    )

    override fun appLabel(packageName: String): String = when (packageName) {
        PACKAGE_X -> "Telegram X"
        PACKAGE_PLUS -> "Plus Messenger"
        else -> "Telegram"
    }

    fun isTelegramPackage(packageName: String): Boolean = isAppPackage(packageName)

    /** True for real Telegram packages and for the in-app Telegram test notifications. */
    fun isTelegramSource(packageName: String, tag: String?): Boolean = isSource(packageName, tag)

    /** Virtual package used for test notifications so they travel the real Telegram code path. */
    fun virtualPackage(packageName: String, tag: String?): String = virtualPackageFor(packageName, tag)
}
