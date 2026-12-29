package com.floatingisland.app.events

import com.floatingisland.core.model.CallOrigin

/**
 * Signal implementation of [VoipKit] (blue identity #3A76F0, package `org.thoughtcrime.securesms`, plus
 * the in-app test tags that travel this exact path). Message and call parsing rules live in [VoipKit]
 * and are shared with WhatsApp, Telegram and Discord.
 */
object SignalKit : VoipKit {
    const val PACKAGE = "org.thoughtcrime.securesms"
    const val MESSAGE_TEST_TAG = "floating_island_signal_message_test"
    const val CALL_TEST_TAG = "floating_island_signal_call_test"
    const val SIGNAL_BLUE = 0xFF3A76F0L
    const val CALL_KEY = "call:signal"
    const val TEST_REPLY_RESULT_KEY = "floating_island_signal_reply"

    override val id: String = "signal"
    override val label: String = "Signal"
    override val accent: Long = SIGNAL_BLUE
    override val callKey: String = CALL_KEY
    override val origin: CallOrigin = CallOrigin.Signal
    override val packages: List<String> = listOf(PACKAGE)
    override val virtualPackage: String = PACKAGE
    override val testMessageTag: String = MESSAGE_TEST_TAG
    override val testCallTag: String = CALL_TEST_TAG
    override val appWords: List<String> = listOf("signal")
    override val genericNames: Set<String> = setOf(
        "signal", "signal call", "signal voice call", "signal video call", "incoming call",
        "incoming signal call", "call", "calling", "phone", "messages", "message", "llamada",
        "llamada entrante", "llamada de signal", "videollamada", "mensajes", "mensaje",
    )

    fun isSignalPackage(packageName: String): Boolean = isAppPackage(packageName)

    /** True for the real Signal package and for the in-app Signal test notifications. */
    fun isSignalSource(packageName: String, tag: String?): Boolean = isSource(packageName, tag)

    /** Virtual package used for test notifications so they travel the real Signal code path. */
    fun virtualPackage(packageName: String, tag: String?): String = virtualPackageFor(packageName, tag)
}
