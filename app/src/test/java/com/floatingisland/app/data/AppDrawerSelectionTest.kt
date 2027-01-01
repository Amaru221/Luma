package com.floatingisland.app.data

import com.floatingisland.core.model.AppDrawer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDrawerSelectionTest {

    @Test
    fun `normalize trims removes blanks and duplicates and caps at eight`() {
        val many = (1..10).map { "app:pkg$it" }
        assertEquals(
            (1..8).map { "app:pkg$it" },
            AppDrawerSelection.normalize(listOf("  ", " app:pkg1 ", "app:pkg1", "") + many),
        )
        assertEquals(emptyList<String>(), AppDrawerSelection.normalize(listOf("", "  ")))
    }

    @Test
    fun `toggle adds and removes entries and refuses a ninth`() {
        var current = emptyList<String>()
        for (i in 1..8) {
            current = AppDrawerSelection.toggle(current, "app:pkg$i")
        }
        assertEquals(8, current.size)
        assertEquals(current, AppDrawerSelection.toggle(current, "app:pkg9"))
        assertFalse(AppDrawerSelection.canAdd(current, "app:pkg9"))
        assertTrue(AppDrawerSelection.canAdd(current, "app:pkg1"))
        // Removing one frees a slot and preserves the order of the others.
        current = AppDrawerSelection.toggle(current, "app:pkg3")
        assertEquals(7, current.size)
        assertFalse("app:pkg3" in current)
        assertTrue(AppDrawerSelection.canAdd(current, "app:pkg9"))
        current = AppDrawerSelection.toggle(current, "app:pkg9")
        assertEquals("app:pkg9", current.last())
    }

    @Test
    fun `settings defaults and normalization keep the built-in tools`() {
        val defaults = IslandSettings.DEFAULTS
        assertEquals(AppDrawer.DEFAULT_IDS, defaults.appDrawerEntries)
        assertEquals(3, defaults.normalizedAppDrawerEntries.size)
        val custom = defaults.copy(
            appDrawerEntries = listOf("tool:flashlight", "tool:flashlight", "app:com.example") + (1..9).map { "app:p$it" },
        )
        assertEquals(8, custom.normalizedAppDrawerEntries.size)
        assertEquals(listOf("tool:flashlight", "app:com.example"), custom.normalizedAppDrawerEntries.take(2))
    }
}
