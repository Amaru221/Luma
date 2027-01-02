package com.floatingisland.app.data

import com.floatingisland.core.model.TickSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IconCustomizationTest {

    @Test
    fun `every slot offers several glyph options and a valid default`() {
        IconSlot.entries.forEach { slot ->
            assertTrue("${slot.name} must have several options", slot.options.size >= 2)
            assertTrue("${slot.name} default must exist", slot.options.any { it.id == slot.defaultOption })
            assertEquals("${slot.name} option ids must be unique", slot.options.size, slot.options.map { it.id }.toSet().size)
            assertTrue("${slot.name} label must not be blank", slot.label.isNotBlank())
            assertTrue("${slot.name} hint must not be blank", slot.hint.isNotBlank())
            slot.options.forEach { assertTrue("${slot.name}/${it.id} needs a label", it.label.isNotBlank()) }
        }
    }

    @Test
    fun `the catalog covers the main pill, call, messaging and system icons`() {
        val labels = IconSlot.entries.map { it.name }.toSet()
        listOf(
            "Charging", "Flashlight", "Volume", "Timer", "Recording", "Transfer", "Navigation",
            "Barcode", "Notes", "Search", "IdleWeather", "Message", "Call", "Tailscale", "LockPulse",
            "Wifi", "Bluetooth", "Headphones", "Airplane", "Dnd", "Location", "LowBattery",
            "Usb", "Hotspot", "Nfc", "PowerSave", "Silent", "Vibrate", "MobileData",
        ).forEach { assertTrue("missing slot $it", it in labels) }
        assertTrue("at least 25 customizable slots expected", IconSlot.entries.size >= 25)
    }

    @Test
    fun `tick glyphs shapes and colours expose labels and colour values`() {
        assertTrue(TickGlyph.entries.size >= 6)
        assertTrue(TickShape.entries.size >= 4)
        assertTrue(TickShape.Circle in TickShape.entries && TickShape.Square in TickShape.entries)
        TickGlyph.entries.forEach { assertTrue(it.label.isNotBlank()) }
        TickShape.entries.forEach { assertTrue(it.label.isNotBlank()) }
        assertNull(IconColorOption.Auto.argb)
        assertTrue(IconColorOption.entries.size >= 12)
        IconColorOption.entries.forEach { option ->
            assertTrue(option.label.isNotBlank())
            if (option != IconColorOption.Auto) {
                assertNotNull("${option.name} must define an ARGB colour", option.argb)
                assertEquals("${option.name} must be fully opaque", 0xFFL, (option.argb!! ushr 24) and 0xFFL)
            }
        }
    }

    @Test
    fun `defaults keep the original look`() {
        val defaults = IslandSettings.DEFAULTS
        assertEquals(TickGlyph.Check, defaults.tickGlyph)
        assertEquals(TickShape.Circle, defaults.tickShape)
        assertEquals(IconColorOption.Auto, defaults.tickColor)
        assertTrue(defaults.iconChoices.isEmpty())
        assertTrue(defaults.iconColors.isEmpty())
        assertFalse(defaults.isTickCustomized())
        IconSlot.entries.forEach { slot ->
            assertEquals(slot.defaultOption, defaults.iconOptionId(slot))
            assertEquals(IconColorOption.Auto, defaults.iconColorOption(slot))
            assertFalse(defaults.isSlotCustomized(slot))
        }
    }

    @Test
    fun `slot overrides resolve and unknown ids fall back to the designed default`() {
        val tailscale = IconSlot.entries.first { it.name == "Tailscale" }
        val custom = IslandSettings.DEFAULTS.copy(
            iconChoices = mapOf(tailscale to "shield"),
            iconColors = mapOf(tailscale to IconColorOption.Teal),
        )
        assertEquals("shield", custom.iconOptionId(tailscale))
        assertEquals(IconColorOption.Teal, custom.iconColorOption(tailscale))
        assertTrue(custom.isSlotCustomized(tailscale))
        assertFalse(custom.isSlotCustomized(IconSlot.entries.first { it.name == "Wifi" }))

        // Stale/unknown persisted ids fall back instead of crashing.
        val stale = IslandSettings.DEFAULTS.copy(iconChoices = mapOf(tailscale to "does_not_exist"))
        assertEquals(tailscale.defaultOption, stale.iconOptionId(tailscale))
        assertFalse(stale.isSlotCustomized(tailscale))
        assertEquals(tailscale.defaultOption, tailscale.option("does_not_exist").id)
    }

    @Test
    fun `resetSlot clears only that slot and resetIconCustomization keeps unrelated settings`() {
        val charging = IconSlot.entries.first { it.name == "Charging" }
        val volume = IconSlot.entries.first { it.name == "Volume" }
        val custom = IslandSettings.DEFAULTS.copy(
            accentPalette = AccentPalette.Violet,
            idlePillEnabled = false,
            tickGlyph = TickGlyph.Heart,
            tickShape = TickShape.Diamond,
            tickColor = IconColorOption.Pink,
            iconChoices = mapOf(charging to "station", volume to "equalizer"),
            iconColors = mapOf(charging to IconColorOption.Amber, volume to IconColorOption.Teal),
        )
        val oneReset = custom.resetSlot(charging)
        assertEquals(charging.defaultOption, oneReset.iconOptionId(charging))
        assertEquals(IconColorOption.Auto, oneReset.iconColorOption(charging))
        assertTrue(oneReset.isSlotCustomized(volume))
        assertEquals(TickGlyph.Heart, oneReset.tickGlyph)

        val allReset = oneReset.resetIconCustomization()
        assertFalse(allReset.isTickCustomized())
        IconSlot.entries.forEach { assertFalse(allReset.isSlotCustomized(it)) }
        // Unrelated preferences survive an icon reset.
        assertEquals(AccentPalette.Violet, allReset.accentPalette)
        assertFalse(allReset.idlePillEnabled)
    }

    @Test
    fun `home inline slots cover every real pill row and other slots stay reachable`() {
        listOf(
            "Charging", "LowBattery", "Flashlight", "Volume", "Navigation", "IdleWeather",
            "Message", "Call", "Tailscale", "LockPulse", "Wifi", "Headphones", "Bluetooth",
            "Airplane", "Dnd", "Location", "Usb", "Hotspot", "Nfc", "PowerSave", "Silent",
            "Vibrate", "MobileData",
        ).forEach { assertTrue("$it should be editable from a Home row", IconSlot.valueOf(it) in HOME_EDITABLE_SLOTS) }
        assertTrue("other slots must be disjoint from Home slots", OTHER_ICON_SLOTS.none { it in HOME_EDITABLE_SLOTS })
        assertEquals(
            "Home + other slots must cover the whole catalog",
            IconSlot.entries.toSet(),
            HOME_EDITABLE_SLOTS + OTHER_ICON_SLOTS.toSet(),
        )
        // Demo/Lab-only slots (no Home switch) remain accessible through «Otros iconos».
        listOf("Timer", "Recording", "Transfer", "Barcode", "Notes", "Search").forEach {
            assertTrue("$it should be listed under Otros iconos", IconSlot.valueOf(it) in OTHER_ICON_SLOTS)
        }
        assertFalse(IconEditTarget().isValid)
        assertTrue(IconEditTarget(slot = IconSlot.Charging).isValid)
        assertTrue(IconEditTarget(tickSlot = com.floatingisland.core.model.TickSlot.Charging).isValid)
    }

    @Test
    fun `inline editor reset clears only the target slot and keeps its tick style`() {
        val slot = IconSlot.Flashlight
        val tickSlot = com.floatingisland.core.model.TickSlot.Charging
        val custom = IslandSettings.DEFAULTS.copy(
            iconChoices = mapOf(slot to "sun", IconSlot.Volume to "equalizer"),
            iconColors = mapOf(slot to IconColorOption.Amber),
            tickStyles = mapOf(tickSlot to TickStyle(TickGlyph.Star, TickShape.Diamond, IconColorOption.Teal)),
        )
        val after = custom.resetSlot(slot)
        assertEquals(slot.defaultOption, after.iconOptionId(slot))
        assertEquals(IconColorOption.Auto, after.iconColorOption(slot))
        assertTrue(after.isSlotCustomized(IconSlot.Volume))
        assertEquals(TickGlyph.Star, after.tickStyleFor(tickSlot).glyph)
    }

    @Test
    fun `tick styles are independent per pill and fall back to the default tick`() {
        val wa = com.floatingisland.core.model.TickSlot.WhatsAppMessages
        val tg = com.floatingisland.core.model.TickSlot.TelegramMessages
        val charging = com.floatingisland.core.model.TickSlot.Charging
        val custom = IslandSettings.DEFAULTS
            .withTickStyle(wa, TickStyle(TickGlyph.Sparkle, TickShape.Diamond, IconColorOption.Sky))
            .withTickStyle(tg, TickStyle(TickGlyph.Heart, TickShape.Circle, IconColorOption.Pink))
        assertEquals(TickGlyph.Sparkle, custom.tickStyleFor(wa).glyph)
        assertEquals(TickShape.Diamond, custom.tickStyleFor(wa).shape)
        assertEquals(IconColorOption.Sky, custom.tickStyleFor(wa).color)
        assertEquals(TickGlyph.Heart, custom.tickStyleFor(tg).glyph)
        assertEquals(IconColorOption.Pink, custom.tickStyleFor(tg).color)
        assertTrue(custom.isTickCustomized(wa))
        assertFalse(custom.isTickCustomized(charging))
        assertEquals(TickStyle(), custom.tickStyleFor(charging))
        // Resetting one pill's tick leaves the others untouched.
        val afterReset = custom.resetTick(wa)
        assertEquals(TickStyle(), afterReset.tickStyleFor(wa))
        assertEquals(TickGlyph.Heart, afterReset.tickStyleFor(tg).glyph)
        // Setting a fully default style clears the override instead of storing it.
        assertTrue(custom.withTickStyle(tg, TickStyle()).tickStyles.containsKey(tg).not())
        // Alerts map to their own tick owner (brand distinguishes WhatsApp/Telegram messages and calls).
        assertEquals(wa, tickSlotFor(com.floatingisland.core.model.IslandAlert("Lucía", com.floatingisland.core.model.AlertIcon.Message, 0xFF25D366, brand = com.floatingisland.core.model.ChatBrand.WhatsApp)))
        assertEquals(tg, tickSlotFor(com.floatingisland.core.model.IslandAlert("Diego", com.floatingisland.core.model.AlertIcon.Message, 0xFF2AABEE, brand = com.floatingisland.core.model.ChatBrand.Telegram)))
        assertEquals(charging, tickSlotFor(com.floatingisland.core.model.IslandAlert("Charger", com.floatingisland.core.model.AlertIcon.Bolt, 0xFFFFC26B)))
        assertEquals(com.floatingisland.core.model.TickSlot.WhatsAppCalls, tickSlotFor(com.floatingisland.core.model.IslandAlert("Llamada", com.floatingisland.core.model.AlertIcon.Phone, 0xFF25D366, brand = com.floatingisland.core.model.ChatBrand.WhatsApp)))
        assertEquals(com.floatingisland.core.model.TickSlot.Calls, tickSlotFor(com.floatingisland.core.model.IslandAlert("Llamada", com.floatingisland.core.model.AlertIcon.Phone, 0xFF66E09A)))
        // resetIconCustomization clears per-pill ticks too.
        assertTrue(custom.resetIconCustomization().tickStyles.isEmpty())
    }

    @Test
    fun `tick customization flag follows glyph shape and colour`() {
        val base = IslandSettings.DEFAULTS
        assertTrue(base.copy(tickGlyph = TickGlyph.Star).isTickCustomized())
        assertTrue(base.copy(tickShape = TickShape.RoundedSquare).isTickCustomized())
        assertTrue(base.copy(tickColor = IconColorOption.Green).isTickCustomized())
        assertFalse(base.isTickCustomized())
    }

    @Test
    fun `low battery tick defaults to alert and can be customized to exclamation`() {
        val low = TickSlot.LowBattery
        assertTrue(TickGlyph.Alert in TickGlyph.entries && TickGlyph.Exclamation in TickGlyph.entries)
        assertEquals(TickGlyph.Alert, IslandSettings.DEFAULTS.tickStyleFor(low).glyph)
        assertFalse(IslandSettings.DEFAULTS.isTickCustomized(low))
        // Selecting the new right-hand alert glyphs overrides only the low-battery tick.
        val exclamation = IslandSettings.DEFAULTS.withTickStyle(low, TickStyle(glyph = TickGlyph.Exclamation))
        assertEquals(TickGlyph.Exclamation, exclamation.tickStyleFor(low).glyph)
        assertTrue(exclamation.isTickCustomized(low))
        assertFalse(exclamation.isTickCustomized(TickSlot.FullCharge))
        val tinted = exclamation.withTickStyle(low, exclamation.tickStyleFor(low).copy(color = IconColorOption.Red))
        assertEquals(TickGlyph.Exclamation, tinted.tickStyleFor(low).glyph)
        assertEquals(IconColorOption.Red, tinted.tickStyleFor(low).color)
        // Reset returns to the designed alert default; selecting that default also clears the override.
        val reset = tinted.resetTick(low)
        assertEquals(TickGlyph.Alert, reset.tickStyleFor(low).glyph)
        assertFalse(reset.isTickCustomized(low))
        assertTrue(
            exclamation.withTickStyle(low, TickStyle(glyph = TickGlyph.Alert)).tickStyles.containsKey(low).not()
        )
        // A legacy global tick still applies until the slot gets its own override.
        val legacy = IslandSettings.DEFAULTS.copy(tickGlyph = TickGlyph.Heart)
        assertEquals(TickGlyph.Heart, legacy.tickStyleFor(low).glyph)
        assertEquals(
            TickGlyph.Exclamation,
            legacy.withTickStyle(low, TickStyle(glyph = TickGlyph.Exclamation)).tickStyleFor(low).glyph,
        )
    }
}
