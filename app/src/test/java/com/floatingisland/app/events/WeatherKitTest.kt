package com.floatingisland.app.events

import com.floatingisland.core.model.IdleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherKitTest {

    @Test
    fun `parses a full weather notification with details`() {
        val reading = WeatherKit.parse(
            packageName = "com.google.android.apps.weather",
            tag = null,
            title = "Madrid",
            text = "24° Partly cloudy · H 27° L 15° · Feels like 25° · Humidity 48% · Wind 11 km/h · UV 5",
            appLabel = "Weather",
            postTimeMs = 1_000L,
        )
        assertNotNull(reading)
        reading!!
        assertEquals(24, reading.temperatureC)
        assertEquals("Parcialmente nublado", reading.condition)
        assertEquals("Madrid", reading.location)
        assertEquals(27, reading.highC)
        assertEquals(15, reading.lowC)
        assertEquals(25, reading.feelsLikeC)
        assertEquals(48, reading.humidityPercent)
        assertEquals(11, reading.windKmh)
        assertEquals(5, reading.uvIndex)
        assertEquals("Moderado", reading.uvLabel)
        assertEquals("Weather", reading.sourceApp)
        assertEquals("com.google.android.apps.weather", reading.sourcePackage)
    }

    @Test
    fun `parses Fahrenheit and mph and converts to metric`() {
        val reading = WeatherKit.parse(
            packageName = "com.accuweather.android",
            tag = null,
            title = "Miami",
            text = "79°F Light rain · High 84°F Low 72°F · Wind 12 mph",
            appLabel = "AccuWeather",
        )
        assertNotNull(reading)
        reading!!
        assertEquals(26, reading.temperatureC)
        assertEquals("Lluvia", reading.condition)
        assertEquals("Miami", reading.location)
        assertEquals(29, reading.highC)
        assertEquals(22, reading.lowC)
        assertEquals(19, reading.windKmh)
    }

    @Test
    fun `parses a Spanish weather app notification`() {
        val reading = WeatherKit.parse(
            packageName = "com.sec.android.daemonapp",
            tag = null,
            title = "Madrid",
            text = "22° Parcialmente nublado · Máx 25° Mín 14° · Sensación térmica 21° · Humedad 60% · Viento 9 km/h · Índice UV 4",
            appLabel = "Tiempo",
        )
        assertNotNull(reading)
        reading!!
        assertEquals(22, reading.temperatureC)
        assertEquals("Parcialmente nublado", reading.condition)
        assertEquals(25, reading.highC)
        assertEquals(14, reading.lowC)
        assertEquals(21, reading.feelsLikeC)
        assertEquals(60, reading.humidityPercent)
        assertEquals(9, reading.windKmh)
        assertEquals(4, reading.uvIndex)
    }

    @Test
    fun `extracts the location from text when the title is generic`() {
        val reading = WeatherKit.parse(
            packageName = "com.nothing.weather",
            tag = null,
            title = "Weather",
            text = "Weather in Valencia · 19° Clear · H 22° L 11°",
            appLabel = "Weather",
        )
        assertNotNull(reading)
        reading!!
        assertEquals("Valencia", reading.location)
        assertEquals("Despejado", reading.condition)
        assertEquals(WeatherTone.Sunny, WeatherKit.toneFor(reading.condition))
        assertEquals(19, reading.temperatureC)
    }

    @Test
    fun `extracts location from a single text segment`() {
        val reading = WeatherKit.parse(
            packageName = "com.android.shell",
            tag = null,
            title = "22° Sunny",
            text = "Lisbon",
            appLabel = "Shell",
        )
        assertNotNull(reading)
        assertEquals("Lisbon", reading!!.location)
        assertEquals("Soleado", reading.condition)
    }

    @Test
    fun `maps conditions to tones and canonical English labels`() {
        assertEquals(WeatherTone.Storm, WeatherKit.toneFor("Tormenta eléctrica"))
        assertEquals("Tormenta", WeatherKit.conditionLabel("Thunderstorms"))
        assertEquals(WeatherTone.Snow, WeatherKit.toneFor("Nieve"))
        assertEquals("Nieve", WeatherKit.conditionLabel("Light snow"))
        assertEquals(WeatherTone.Rain, WeatherKit.toneFor("Llovizna"))
        assertEquals("Llovizna", WeatherKit.conditionLabel("Llovizna"))
        assertEquals("Lluvia", WeatherKit.conditionLabel("Chubascos"))
        assertEquals(WeatherTone.Fog, WeatherKit.toneFor("Niebla"))
        assertEquals("Niebla", WeatherKit.conditionLabel("Haze"))
        assertEquals(WeatherTone.PartlyCloudy, WeatherKit.toneFor("Intervalos nubosos"))
        assertEquals("Parcialmente nublado", WeatherKit.conditionLabel("Parcialmente nublado"))
        assertEquals(WeatherTone.Cloudy, WeatherKit.toneFor("Cubierto"))
        assertEquals("Cubierto", WeatherKit.conditionLabel("Cubierto"))
        assertEquals("Nublado", WeatherKit.conditionLabel("Nublado"))
        assertEquals(WeatherTone.Sunny, WeatherKit.toneFor("Despejado"))
        assertEquals("Despejado", WeatherKit.conditionLabel("Despejado"))
        assertEquals("Soleado", WeatherKit.conditionLabel("Soleado"))
    }

    @Test
    fun `rejects non weather sources and notifications without a temperature`() {
        assertNull(
            WeatherKit.parse(
                packageName = "com.whatsapp",
                tag = null,
                title = "22° Sunny",
                text = "See you tomorrow",
                appLabel = "WhatsApp",
            )
        )
        assertNull(
            WeatherKit.parse(
                packageName = "com.google.android.apps.weather",
                tag = null,
                title = "Weather",
                text = "No temperature yet",
                appLabel = "Weather",
            )
        )
        // The in-app weather test notification is accepted through its tag, even from our own package.
        assertNotNull(
            WeatherKit.parse(
                packageName = "com.floatingisland.app",
                tag = WeatherKit.TEST_TAG,
                title = "Reykjavík",
                text = "2° Snow · H 3° L -2° · Feels like -1°",
                appLabel = "Floating Island",
            )
        )
        // Non-weather notifications from a weather-looking package without a temperature are ignored.
        assertNull(
            WeatherKit.parse(
                packageName = "com.google.android.apps.weather",
                tag = null,
                title = "Weather",
                text = "Tap to open",
                appLabel = "Weather",
            )
        )
    }

    @Test
    fun `applies a reading to Idle keeping the previous location when absent`() {
        val before = IdleItem()
        val reading = WeatherReading(
            temperatureC = 14,
            condition = "Rain",
            location = "",
            highC = 16,
            lowC = 9,
            humidityPercent = 82,
            windKmh = 18,
            uvIndex = 2,
            sourcePackage = "com.google.android.apps.weather",
            sourceApp = "Weather",
        )
        val after = WeatherKit.applyToIdle(before, reading)
        assertEquals(14, after.temperatureC)
        assertEquals("Lluvia", after.condition)
        assertEquals("Newcastle", after.weatherLocation)
        assertEquals(14, after.feelsLikeC)
        assertEquals(16, after.highC)
        assertEquals(9, after.lowC)
        assertEquals(82, after.humidityPercent)
        assertEquals(18, after.windKmh)
        assertEquals(2, after.uvIndex)
        assertEquals("Bajo", after.uvLabel)
        assertEquals("Weather", after.weatherSource)

        val located = WeatherKit.applyToIdle(after, reading.copy(location = "London", feelsLikeC = 12))
        assertEquals("London", located.weatherLocation)
        assertEquals(12, located.feelsLikeC)
    }

    @Test
    fun `uv labels, greetings and source recognition`() {
        assertEquals("Bajo", WeatherKit.uvLabel(0))
        assertEquals("Bajo", WeatherKit.uvLabel(2))
        assertEquals("Moderado", WeatherKit.uvLabel(5))
        assertEquals("Alto", WeatherKit.uvLabel(6))
        assertEquals("Muy alto", WeatherKit.uvLabel(10))
        assertEquals("Extremo", WeatherKit.uvLabel(11))
        assertEquals("Buenos días", WeatherKit.greetingForHour(8))
        assertEquals("Buenas tardes", WeatherKit.greetingForHour(14))
        assertEquals("Buenas noches", WeatherKit.greetingForHour(21))
        assertEquals("Buenas noches", WeatherKit.greetingForHour(2))

        assertTrue(WeatherKit.isWeatherAppName("com.nothing.weather", ""))
        assertTrue(WeatherKit.isWeatherAppName("com.example", "Weather"))
        assertTrue(WeatherKit.isWeatherAppName("com.example", "El Tiempo"))
        assertTrue(WeatherKit.isWeatherSource("com.google.android.apps.weather", "Google", null))
        assertTrue(WeatherKit.isWeatherSource("com.sec.android.daemonapp", "Weather", null))
        assertFalse(WeatherKit.isWeatherAppName("com.google.android.apps.maps", "Maps"))
        assertFalse(WeatherKit.isWeatherSource("com.whatsapp", "WhatsApp", null))
    }
}
