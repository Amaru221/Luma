package com.floatingisland.app.data

import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.AlertIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardCustomizationTest {

    @Test
    fun `defaults keep every card untouched`() {
        assertTrue(CardCustomization().isDefault)
        assertTrue(IslandSettings.DEFAULTS.cardCustomizations.isEmpty())
        CardKind.entries.forEach { kind ->
            val custom = IslandSettings.DEFAULTS.cardCustomization(kind)
            assertTrue(custom.isDefault)
            assertEquals(CardFinish.Auto, custom.finish)
            assertEquals(IconColorOption.Auto, custom.accent)
        }
    }

    @Test
    fun `each card stores its finish and accent independently and clears when reset`() {
        val settings = IslandSettings.DEFAULTS
            .withCardCustomization(CardKind.Call) { it.copy(finish = CardFinish.Glass, accent = IconColorOption.Amber) }
            .withCardCustomization(CardKind.Music) { it.copy(accent = IconColorOption.Pink) }

        assertEquals(CardFinish.Glass, settings.cardCustomization(CardKind.Call).finish)
        assertEquals(IconColorOption.Amber, settings.cardCustomization(CardKind.Call).accent)
        assertEquals(CardFinish.Auto, settings.cardCustomization(CardKind.Music).finish)
        assertEquals(IconColorOption.Pink, settings.cardCustomization(CardKind.Music).accent)
        assertTrue(settings.cardCustomization(CardKind.Charging).isDefault)
        assertEquals(setOf(CardKind.Call.name, CardKind.Music.name), settings.cardCustomizations.keys)

        val resetCall = settings.resetCardCustomization(CardKind.Call)
        assertTrue(resetCall.cardCustomization(CardKind.Call).isDefault)
        assertFalse(resetCall.cardCustomization(CardKind.Music).isDefault)

        val backToDefault = resetCall.withCardCustomization(CardKind.Music) { CardCustomization() }
        assertTrue(backToDefault.cardCustomizations.isEmpty())
    }

    @Test
    fun `encoding roundtrips and tolerates stale or malformed entries`() {
        val map = mapOf(
            CardKind.Idle.name to CardCustomization(CardFinish.Glass, IconColorOption.Sky),
            CardKind.Notification.name to CardCustomization(CardFinish.Solid, IconColorOption.Mint),
            CardKind.Timer.name to CardCustomization(finish = CardFinish.Solid),
        )
        val encoded = encodeCardCustomizations(map)
        assertTrue(encoded.startsWith("Idle|Glass|Sky;"))
        assertEquals(map, decodeCardCustomizations(encoded))
        assertEquals(emptyMap<String, CardCustomization>(), decodeCardCustomizations(encodeCardCustomizations(mapOf(CardKind.Call.name to CardCustomization()))))
        assertEquals(emptyMap<String, CardCustomization>(), decodeCardCustomizations(""))
        val decoded = decodeCardCustomizations("Unknown|Glass|Mint;Call|Bogus|Bogus;Music|Auto|Auto;Idle|Glass|Sky;bad")
        assertEquals(mapOf(CardKind.Idle.name to CardCustomization(CardFinish.Glass, IconColorOption.Sky)), decoded)
    }

    @Test
    fun `items resolve to their card kind`() {
        assertEquals(CardKind.Charging, ChargingItem(percent = 50).cardKind())
        assertEquals(CardKind.Call, CallItem(callerName = "Ana").cardKind())
        assertEquals(CardKind.Music, MusicItem(title = "Song", artist = "Artist", positionMs = 0L, durationMs = 1_000L, isPlaying = true, accent = 0xFFFF8FB3, accentSecondary = 0xFF8FC7FF).cardKind())
        assertEquals(CardKind.Idle, IdleItem().cardKind())
        assertEquals(CardKind.Timer, TimerItem(remainingMs = 1_000L, totalMs = 2_000L).cardKind())
        assertEquals(CardKind.Timer, StopwatchItem(elapsedMs = 1_000L).cardKind())
        assertNull(NoticeItem(alert = IslandAlert(title = "Aviso", icon = AlertIcon.Check, accent = 0xFFA9E8C6)).cardKind())
        assertNull(BarcodeItem().cardKind())
    }
}
