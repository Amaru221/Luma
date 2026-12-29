package com.floatingisland.app.events

import com.floatingisland.core.model.IdleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleDayNightTest {

    @Test
    fun `clock fallback treats 19 00 to 05 59 as night and the rest as day`() {
        assertTrue(WeatherKit.isNight("19:00", null))
        assertTrue(WeatherKit.isNight("19:01", null))
        assertTrue(WeatherKit.isNight("23:59", null))
        assertTrue(WeatherKit.isNight("0:00", null))
        assertTrue(WeatherKit.isNight("5:59", null))
        assertFalse(WeatherKit.isNight("6:00", null))
        assertFalse(WeatherKit.isNight("9:41", null))
        assertFalse(WeatherKit.isNight("12:00", null))
        assertFalse(WeatherKit.isNight("18:59", null))
        // Unparseable labels fall back to the daytime design instead of crashing.
        assertFalse(WeatherKit.isNight("", null))
        assertFalse(WeatherKit.isNight("noon", null))
        assertFalse(WeatherKit.isNight("25:00", null))
    }

    @Test
    fun `provider is_day wins over the local clock when available`() {
        // Open-Meteo knows the location's real sunrise/sunset: night at 17:30 in winter is still night.
        assertTrue(WeatherKit.isNight("17:30", isDay = false))
        // And a summer 21:30 with the sun still up stays daytime.
        assertFalse(WeatherKit.isNight("21:30", isDay = true))
        // Without a provider flag the 24 h clock decides.
        assertTrue(WeatherKit.isNight("21:30", isDay = null))
    }

    @Test
    fun `open-meteo is_day is requested, parsed and copied to the idle weather item`() {
        assertTrue(WeatherOnline.forecastUrl(37.2, -4.1).contains("is_day"))
        val nightJson = """
            {"current":{"temperature_2m":11.2,"relative_humidity_2m":80,"apparent_temperature":10.0,
            "weather_code":0,"wind_speed_10m":5.0,"is_day":0},
            "daily":{"temperature_2m_max":[18.0],"temperature_2m_min":[6.0],"uv_index_max":[0.0]}}
        """.trimIndent()
        val night = WeatherOnline.parseForecast(nightJson, "Loja", WeatherOnline.METHOD_IP)!!
        assertEquals(false, night.isDay)
        assertEquals(false, WeatherKit.applyToIdle(IdleItem(), night).isDay)

        val dayJson = nightJson.replace("\"is_day\":0", "\"is_day\":1")
        assertEquals(true, WeatherOnline.parseForecast(dayJson, "Loja", WeatherOnline.METHOD_GPS)!!.isDay)

        // A weather notification has no is_day: keep it null so the card uses the local clock fallback.
        val withoutFlag = nightJson.replace(",\"is_day\":0", "")
        assertNull(WeatherOnline.parseForecast(withoutFlag, "Loja", WeatherOnline.METHOD_IP)!!.isDay)
        assertNull(WeatherKit.applyToIdle(IdleItem(), WeatherOnline.parseForecast(withoutFlag, "Loja", WeatherOnline.METHOD_IP)!!).isDay)
        assertNull(IdleItem().isDay)
    }
}
