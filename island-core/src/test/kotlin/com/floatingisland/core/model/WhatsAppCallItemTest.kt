package com.floatingisland.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppCallItemTest {

    @Test
    fun `whatsapp call items keep call rank and origin-aware fallback names`() {
        val ringing = CallItem(key = "call:whatsapp", origin = CallOrigin.WhatsApp, state = CallState.Ringing)
        val active = CallItem(key = "call:whatsapp", origin = CallOrigin.WhatsApp, state = CallState.Active)
        val video = CallItem(
            key = "call:whatsapp",
            origin = CallOrigin.WhatsApp,
            state = CallState.Ringing,
            isVideo = true,
            canMute = false,
        )
        assertEquals("Llamada entrante de WhatsApp", ringing.displayName)
        assertEquals("Llamada de WhatsApp", active.displayName)
        assertTrue(video.isVideo)
        assertTrue(!video.canMute)
        assertEquals(IslandKind.Call, ringing.kind)
        assertEquals(IslandKind.Call.rank, active.priority())
        // Phone calls keep their original labels.
        assertEquals("Llamada entrante", CallItem(state = CallState.Ringing).displayName)
        assertEquals("Llamada telefónica", CallItem(state = CallState.Active).displayName)
        assertEquals("Teléfono", CallOrigin.Phone.label)
        assertEquals("WhatsApp", CallOrigin.WhatsApp.label)
    }
}
