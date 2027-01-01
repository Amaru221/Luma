package com.floatingisland.app.data

/**
 * Source strings of the message pill unread counter, localized through the i18n catalog:
 *  - singular: "1 mensaje" -> EN "1 message", FR "1 message", PT "1 mensagem"
 *  - plural template: "{0} mensajes" -> EN "{0} messages", FR "{0} messages", PT "{0} mensagens"
 * The uppercase/language-neutral count is formatted here; [com.floatingisland.app.i18n.Text] applies the
 * current language and plural form.
 */
object MessageCounter {

    const val SINGLE_SOURCE = "1 mensaje"

    /** Spanish source label for [unreadCount] (always >= 1); the i18n catalog translates it. */
    fun sourceLabel(unreadCount: Int): String {
        val count = unreadCount.coerceAtLeast(1)
        return if (count == 1) SINGLE_SOURCE else "$count mensajes"
    }
}
