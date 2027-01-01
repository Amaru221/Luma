package com.floatingisland.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageCounterTest {

    @Test
    fun `counter source label uses singular for one and plural for the rest`() {
        assertEquals("1 mensaje", MessageCounter.sourceLabel(1))
        assertEquals("2 mensajes", MessageCounter.sourceLabel(2))
        assertEquals("12 mensajes", MessageCounter.sourceLabel(12))
        // Defensive clamp: a notification group always shows at least one message.
        assertEquals("1 mensaje", MessageCounter.sourceLabel(0))
        assertEquals("1 mensaje", MessageCounter.sourceLabel(-3))
        assertEquals("1 mensaje", MessageCounter.SINGLE_SOURCE)
    }
}
