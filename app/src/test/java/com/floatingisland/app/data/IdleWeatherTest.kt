package com.floatingisland.app.data

import com.floatingisland.core.model.IdleItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleWeatherTest {
    private val defaults = IslandSettings.DEFAULTS

    @Test
    fun `idle without a real weather reading never exposes demo weather`() {
        assertFalse(IdleItem().hasWeatherFor(defaults))
        assertFalse(IdleItem(weatherSource = "Weather").hasWeatherFor(defaults))
    }

    @Test
    fun `idle shows weather only when the switch is on and a reading exists`() {
        val reading = IdleItem(temperatureC = 17, condition = "Nublado", weatherLocation = "Loja", weatherSource = "Weather")
        assertTrue(reading.hasWeatherFor(defaults.copy(pillWeatherEnabled = true)))
        assertFalse(reading.hasWeatherFor(defaults.copy(pillWeatherEnabled = false)))
        // The Demo screen marks its sample data as "Demo" so the Lab keeps showcasing the weather card.
        val demo = IdleItem(weatherSource = "Demo")
        assertTrue(demo.hasWeatherFor(defaults))
    }
}
