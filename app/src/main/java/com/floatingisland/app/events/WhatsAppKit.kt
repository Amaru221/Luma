package com.floatingisland.app.events

import com.floatingisland.core.model.CallOrigin

/** Legacy names kept for the WhatsApp-specific callers/tests: they are aliases of the shared VoIP types. */
typealias WhatsAppCallAction = VoipCallAction
typealias WhatsAppCallDraft = VoipCallDraft

/**
 * WhatsApp / WhatsApp Business implementation of [VoipKit] (green identity, `com.whatsapp` and
 * `com.whatsapp.w4b`, plus the in-app test tags that travel this exact path). All parsing rules live in
 * [VoipKit] and are shared with [TelegramKit].
 */
object WhatsAppKit : VoipKit {
    const val PACKAGE = "com.whatsapp"
    const val PACKAGE_BUSINESS = "com.whatsapp.w4b"
    const val MESSAGE_TEST_TAG = "floating_island_whatsapp_message_test"
    const val CALL_TEST_TAG = "floating_island_whatsapp_call_test"
    const val WHATSAPP_GREEN = 0xFF25D366L
    const val CALL_KEY = "call:whatsapp"
    const val TEST_REPLY_RESULT_KEY = "floating_island_whatsapp_reply"

    override val id: String = "whatsapp"
    override val label: String = "WhatsApp"
    override val accent: Long = WHATSAPP_GREEN
    override val callKey: String = CALL_KEY
    override val origin: CallOrigin = CallOrigin.WhatsApp
    override val packages: List<String> = listOf(PACKAGE, PACKAGE_BUSINESS)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = MESSAGE_TEST_TAG
    override val testCallTag: String = CALL_TEST_TAG
    override val appWords: List<String> = listOf("whatsapp")
    override val genericNames: Set<String> = setOf(
        "whatsapp", "whatsapp business", "whatsapp call", "whatsapp voice call", "whatsapp video call",
        "incoming call", "incoming whatsapp call", "call", "calling", "phone", "messages", "message",
        "llamada", "llamada entrante", "llamada de whatsapp", "videollamada", "mensajes", "mensaje",
    )

    override fun appLabel(packageName: String): String = when (packageName) {
        PACKAGE_BUSINESS -> "WhatsApp Business"
        else -> "WhatsApp"
    }

    fun isWhatsAppPackage(packageName: String): Boolean = isAppPackage(packageName)

    /** True for real WhatsApp packages and for the in-app WhatsApp test notifications. */
    fun isWhatsAppSource(packageName: String, tag: String?): Boolean = isSource(packageName, tag)

    /** Virtual package used for test notifications so they travel the real WhatsApp code path. */
    fun virtualPackage(packageName: String, tag: String?): String = virtualPackageFor(packageName, tag)
}
