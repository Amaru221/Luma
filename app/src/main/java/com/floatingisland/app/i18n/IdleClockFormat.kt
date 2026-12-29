package com.floatingisland.app.i18n

import java.util.Locale

/**
 * Locale-aware day/month abbreviations and 24 h clock for the Idle pill and card (en/es/fr/pt).
 * The tables are explicit so the labels are identical on every device/Android version.
 */
object IdleClockFormat {
    private data class Labels(
        val days: List<String>,
        val months: List<String>,
        val dayMonthPattern: String,
    )

    private val EN = Labels(
        days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"),
        months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
        dayMonthPattern = "%s, %d %s",
    )
    private val ES = Labels(
        days = listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"),
        months = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"),
        dayMonthPattern = "%s, %d %s",
    )
    private val FR = Labels(
        days = listOf("Dim.", "Lun.", "Mar.", "Mer.", "Jeu.", "Ven.", "Sam."),
        months = listOf("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."),
        dayMonthPattern = "%s %d %s",
    )
    private val PT = Labels(
        days = listOf("Dom.", "Seg.", "Ter.", "Qua.", "Qui.", "Sex.", "Sáb."),
        months = listOf("jan.", "fev.", "mar.", "abr.", "mai.", "jun.", "jul.", "ago.", "set.", "out.", "nov.", "dez."),
        dayMonthPattern = "%s, %d %s",
    )

    private fun labels(language: String?): Labels = when (AppLanguages.resolve(language)) {
        "es" -> ES
        "fr" -> FR
        "pt" -> PT
        else -> EN
    }

    /**
     * Formats an Idle date badge. [dayOfWeek] uses [java.util.Calendar] constants (1 = Sunday … 7 = Saturday)
     * and [month] is 0-based (0 = January … 11 = December).
     */
    fun date(dayOfWeek: Int, dayOfMonth: Int, month: Int, language: String?): String {
        val l = labels(language)
        val day = l.days[((dayOfWeek - 1).coerceIn(0, 6))]
        val monthName = l.months[(month.coerceIn(0, 11))]
        return String.format(Locale.ROOT, l.dayMonthPattern, day, dayOfMonth.coerceIn(1, 31), monthName)
    }

    /** 24 h time used by the Idle pill/card in every supported language. */
    fun time(hour24: Int, minute: Int): String =
        String.format(Locale.ROOT, "%02d:%02d", hour24.coerceIn(0, 23), minute.coerceIn(0, 59))
}
