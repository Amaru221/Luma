package com.floatingisland.app.events

import com.floatingisland.core.model.IdleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherOnlineTest {

    private val forecastJson = """
        {
          "latitude": 37.23,
          "longitude": -5.98,
          "timezone": "Europe/Madrid",
          "current": {
            "time": "2026-12-29T18:00",
            "temperature_2m": 14.4,
            "relative_humidity_2m": 68.2,
            "apparent_temperature": 13.1,
            "weather_code": 2,
            "wind_speed_10m": 8.6
          },
          "daily": {
            "weather_code": [2],
            "temperature_2m_max": [16.6, 18.0],
            "temperature_2m_min": [4.2, 5.0],
            "uv_index_max": [3.4]
          }
        }
    """.trimIndent()

    @Test
    fun `forecast URL targets Open-Meteo with current, daily, metric and timezone parameters`() {
        val url = WeatherOnline.forecastUrl(37.23456, -5.98123)
        assertTrue(url.startsWith(WeatherOnline.FORECAST_URL + "?"))
        assertTrue(url.contains("latitude=37.2346"))
        assertTrue(url.contains("longitude=-5.9812"))
        assertTrue(url.contains("temperature_2m"))
        assertTrue(url.contains("apparent_temperature"))
        assertTrue(url.contains("weather_code"))
        assertTrue(url.contains("wind_speed_10m"))
        assertTrue(url.contains("temperature_2m_max"))
        assertTrue(url.contains("temperature_2m_min"))
        assertTrue(url.contains("uv_index_max"))
        assertTrue(url.contains("wind_speed_unit=kmh"))
        assertTrue(url.contains("temperature_unit=celsius"))
        assertTrue(url.contains("timezone=auto"))
        assertFalse(url.contains("api_key"))
    }

    @Test
    fun `WMO weather codes map to canonical condition labels understood by the weather card`() {
        assertEquals("Despejado", WeatherOnline.wmoCondition(0))
        assertEquals("Parcialmente nublado", WeatherOnline.wmoCondition(1))
        assertEquals("Parcialmente nublado", WeatherOnline.wmoCondition(2))
        assertEquals("Nublado", WeatherOnline.wmoCondition(3))
        assertEquals("Niebla", WeatherOnline.wmoCondition(45))
        assertEquals("Llovizna", WeatherOnline.wmoCondition(53))
        assertEquals("Lluvia", WeatherOnline.wmoCondition(61))
        assertEquals("Lluvia", WeatherOnline.wmoCondition(82))
        assertEquals("Nieve", WeatherOnline.wmoCondition(75))
        assertEquals("Tormenta", WeatherOnline.wmoCondition(95))
        assertEquals("Despejado", WeatherOnline.wmoCondition(999))
    }

    @Test
    fun `Open-Meteo forecast response becomes a complete normalized reading`() {
        val reading = WeatherOnline.parseForecast(forecastJson, "Loja", WeatherOnline.METHOD_IP)
        assertNotNull(reading)
        reading!!
        assertEquals(14, reading.temperatureC)
        assertEquals("Parcialmente nublado", reading.condition)
        assertEquals("Loja", reading.location)
        assertEquals(13, reading.feelsLikeC)
        assertEquals(17, reading.highC)
        assertEquals(4, reading.lowC)
        assertEquals(68, reading.humidityPercent)
        assertEquals(9, reading.windKmh)
        assertEquals(3, reading.uvIndex)
        assertEquals("Moderado", reading.uvLabel)
        assertEquals(WeatherOnline.APP_NAME, reading.sourceApp)
        assertEquals(WeatherOnline.SOURCE_PACKAGE, reading.sourcePackage)
        assertEquals(WeatherOnline.METHOD_IP, reading.locationSource)
        assertTrue(WeatherOnline.APP_NAME in listOf("Open-Meteo"))
    }

    @Test
    fun `incomplete or broken forecast payloads are rejected`() {
        assertNull(WeatherOnline.parseForecast("", "Loja", "IP"))
        assertNull(WeatherOnline.parseForecast("not json", "Loja", "IP"))
        assertNull(WeatherOnline.parseForecast("{}", "Loja", "IP"))
        assertNull(WeatherOnline.parseForecast("""{"current":{}}""", "Loja", "IP"))
        assertNull(WeatherOnline.parseForecast("""{"daily":{"temperature_2m_max":[20]}}""", "Loja", "IP"))
    }

    @Test
    fun `IP lookup payloads from the supported free endpoints resolve a coarse place`() {
        val who = WeatherOnline.parseIpLocation(
            """{"ip":"1.2.3.4","success":true,"city":"Loja","region":"Andalusia","country":"Spain","latitude":37.1689,"longitude":-4.1513}"""
        )
        assertNotNull(who)
        assertEquals(37.1689, who!!.latitude, 0.0001)
        assertEquals(-4.1513, who.longitude, 0.0001)
        assertEquals("Loja", who.place)
        assertEquals("IP", who.method)

        val ipapi = WeatherOnline.parseIpLocation(
            """{"ip":"1.2.3.4","city":"Granada","region":"Andalusia","country_name":"Spain","latitude":37.1773,"longitude":-3.5986}"""
        )
        assertEquals("Granada", ipapi!!.place)
        assertEquals("IP", ipapi.method)

        val ipinfo = WeatherOnline.parseIpLocation(
            """{"ip":"1.2.3.4","city":"Seville","region":"Andalusia","country":"ES","loc":"37.3828,-5.9732"}"""
        )
        assertEquals("Seville", ipinfo!!.place)
        assertEquals(37.3828, ipinfo.latitude, 0.0001)
        assertEquals(-5.9732, ipinfo.longitude, 0.0001)

        assertNull(WeatherOnline.parseIpLocation("""{"success":false,"message":"invalid"}"""))
        assertNull(WeatherOnline.parseIpLocation("""{"error":true,"reason":"rate limit"}"""))
        assertNull(WeatherOnline.parseIpLocation("""{"success":true,"city":"Nowhere"}"""))
        assertNull(WeatherOnline.parseIpLocation("""{"latitude":200.0,"longitude":10.0}"""))
        assertNull(WeatherOnline.parseIpLocation("nope"))
    }

    @Test
    fun `the reading source label makes IP or GPS visible on the weather card`() {
        val base = WeatherOnline.parseForecast(forecastJson, "Loja", WeatherOnline.METHOD_IP)!!
        val idleIp = WeatherKit.applyToIdle(IdleItem(), base)
        assertEquals("Open-Meteo · IP", idleIp.weatherSource)
        assertEquals("Loja", idleIp.weatherLocation)
        assertEquals("Parcialmente nublado", idleIp.condition)

        val gps = WeatherOnline.parseForecast(forecastJson, "Granada", WeatherOnline.METHOD_GPS)!!
        val idleGps = WeatherKit.applyToIdle(IdleItem(), gps)
        assertEquals("Open-Meteo · GPS", idleGps.weatherSource)

        val notification = base.copy(sourcePackage = "com.nothing.weather", sourceApp = "Weather", locationSource = "")
        assertEquals("Weather", WeatherKit.applyToIdle(IdleItem(), notification).weatherSource)
    }
}
