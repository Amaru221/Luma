package com.floatingisland.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Test

class IdleClockFormatTest {
    // Tuesday 29 December 2026: Calendar.DAY_OF_WEEK = 3 (Tuesday), month = 11 (December).
    @Test
    fun `idle date is localized per language and falls back to English`() {
        assertEquals("Tue, 29 Dec", IdleClockFormat.date(3, 29, 11, "en"))
        assertEquals("Mar, 29 dic", IdleClockFormat.date(3, 29, 11, "es"))
        assertEquals("Mar. 29 déc.", IdleClockFormat.date(3, 29, 11, "fr"))
        assertEquals("Ter., 29 dez.", IdleClockFormat.date(3, 29, 11, "pt"))
        // Unsupported languages use the English fallback.
        assertEquals("Tue, 29 Dec", IdleClockFormat.date(3, 29, 11, "de"))
        assertEquals("Sun, 1 Jan", IdleClockFormat.date(1, 1, 0, "en"))
    }

    @Test
    fun `idle time is always 24h`() {
        assertEquals("00:05", IdleClockFormat.time(0, 5))
        assertEquals("09:41", IdleClockFormat.time(9, 41))
        assertEquals("15:32", IdleClockFormat.time(15, 32))
        assertEquals("23:59", IdleClockFormat.time(23, 59))
    }
}
