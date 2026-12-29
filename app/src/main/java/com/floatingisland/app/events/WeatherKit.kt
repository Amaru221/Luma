package com.floatingisland.app.events

import com.floatingisland.core.model.IdleItem
import java.util.Locale
import kotlin.math.roundToInt

/**
 * One weather snapshot parsed from a notification posted by the phone's weather app. The values are
 * already normalized (Celsius, km/h, English condition label) so [IdleItem] and the weather card can
 * render them directly.
 */
data class WeatherReading(
    val temperatureC: Int,
    val condition: String,
    val location: String = "",
    val feelsLikeC: Int? = null,
    val highC: Int? = null,
    val lowC: Int? = null,
    val humidityPercent: Int? = null,
    val windKmh: Int? = null,
    val uvIndex: Int? = null,
    val uvLabel: String? = null,
    val sourcePackage: String = "",
    val sourceApp: String = "",
    /** How the location was obtained for network readings: "IP" (approximate) or "GPS" (device). Empty for phone-app notifications. */
    val locationSource: String = "",
    /** Provider day/night flag (Open-Meteo `is_day`), null when unknown. */
    val isDay: Boolean? = null,
)

/** Visual family used by the weather card (palette + glyph) and icon choice. */
enum class WeatherTone { Sunny, PartlyCloudy, Cloudy, Rain, Storm, Snow, Fog }

/**
 * Pure weather logic: recognizes weather-app notifications (the only public way a third-party app can
 * read the phone's weather app on Android) and extracts temperature, condition, location and details.
 * Also maps conditions to a visual tone and provides the time-of-day greeting. No Android imports so
 * every rule is unit-tested on the JVM.
 */
object WeatherKit {

    /** Tag of the in-app weather test notification ([WeatherTest]); accepted as a weather source. */
    const val TEST_TAG = "floating_island_weather_test"

    private val KNOWN_PACKAGES = setOf(
        "com.google.android.apps.weather",
        "com.google.android.googlequicksearchbox",
        "com.sec.android.daemonapp",
        "com.samsung.android.weather",
        "com.miui.weather2",
        "com.miui.weather",
        "com.xiaomi.weather",
        "com.oneplus.weather",
        "com.oplus.weather",
        "com.coloros.weather2",
        "com.huawei.android.totemweather",
        "com.hihonor.android.totemweather",
        "com.vivo.weather",
        "com.bbk.weather",
        "com.nothing.weather",
        "com.transsion.weather",
        "com.motorola.weather",
        "com.lge.weather",
        "com.weather.weather",
        "com.accuweather.android",
        "com.android.shell",
    )

    private val SOURCE_WORDS = listOf(
        "weather", "tiempo", "meteo", "météo", "wetter", "clima", "forecast", "pronóstico", "pronostico",
    )

    private val TEMP_RE = Regex("""(?<![\d-])(-?\d{1,3})\s*°\s*([CF])?""")
    private val PREV_LABEL_RE = Regex(
        """(?i)(?<![\p{L}])(?:high|highs|hi|h|low|lows|lo|l|max|máxima|maxima|máx|mínima|minima|mín|min|feels\s+like|feels|sensación\s+térmica|sensación|st|uv\s+index|índice\s+uv|indice\s+uv|uv)(?![\p{L}])\s*:?\s*$"""
    )
    private val HIGH_RE = Regex("""(?i)(?<![\p{L}])(?:high|hi|h|max|máxima|maxima|máx)(?![\p{L}])\s*:?\s*(-?\d{1,3})\s*°?""")
    private val LOW_RE = Regex("""(?i)(?<![\p{L}])(?:low|lo|l|min|mínima|minima|mín)(?![\p{L}])\s*:?\s*(-?\d{1,3})\s*°?""")
    private val RANGE_RE = Regex("""(-?\d{1,3})\s*°\s*/\s*(-?\d{1,3})\s*°""")
    private val FEELS_RE = Regex(
        """(?i)(?<![\p{L}])(?:feels?\s*like|feels|sensación(?:\s*térmica)?|st)(?![\p{L}])\s*:?\s*(-?\d{1,3})\s*°"""
    )
    private val HUMIDITY_RE = Regex("""(?i)(?<![\p{L}])(?:humidity|humedad|hum)(?![\p{L}])\s*:?\s*(\d{1,3})\s*%""")
    private val WIND_RE = Regex(
        """(?i)(?<![\p{L}])(?:wind\s+speed|wind|viento)(?![\p{L}])\s*:?\s*(\d{1,3}(?:[.,]\d+)?)\s*(km/h|kmh|kph|mph|m/s)(?![\p{L}])"""
    )
    private val WIND_REVERSED_RE = Regex(
        """(?i)(\d{1,3}(?:[.,]\d+)?)\s*(km/h|kmh|kph|mph|m/s)\s*(?:wind|viento)(?![\p{L}])"""
    )
    private val UV_RE = Regex("""(?i)(?<![\p{L}])(?:uv\s+index|índice\s+uv|indice\s+uv|uv|uvi)(?![\p{L}])\s*:?\s*(\d{1,2})""")
    private val IN_PLACE_RE = Regex("""(?i)(?<![\p{L}])(?:in|en)\s+([\p{L}][\p{L} .'’-]{1,27})""")

    private val STORM_RE = Regex("""(?i)\b(?:thunderstorms?|thunder|storms?|tormentas?|rayos?|lightning)\b""")
    private val SNOW_RE = Regex("""(?i)\b(?:snow|snowy|snowing|sleet|blizzard|flurries|nieve|nevada|aguanieve)\b""")
    private val RAIN_RE = Regex(
        """(?i)\b(?:rain|rainy|raining|rains|showers?|drizzle|drizzling|chubascos?|lluvia|lluvias|lloviendo|llovizna|precipitation|precipitación)\b"""
    )
    private val FOG_RE = Regex("""(?i)\b(?:fog|foggy|mist|misty|haze|hazy|smog|niebla|bruma|calima)\b""")
    private val PARTLY_RE = Regex(
        """(?i)\b(?:partly|partially|parcial|parcialmente|intervalos|scattered|mostly\s+(?:sunny|clear))\b"""
    )
    private val CLOUD_RE = Regex("""(?i)\b(?:cloud|clouds|cloudy|overcast|nublado|nubes|cubierto)\b""")
    private val SUN_RE = Regex("""(?i)\b(?:clear|sunny|sun|despejado|soleado|sol)\b""")
    private val CONDITION_WORD_RE = Regex(
        """(?i)\b(?:clear|sunny|sun|mostly|partly|cloudy|cloud|clouds|overcast|rain|rainy|showers?|drizzle|storm|thunderstorm|thunder|snow|sleet|fog|mist|haze|windy|despejado|soleado|nublado|nubes|lluvia|llovizna|tormenta|nieve|niebla|bruma|calima|viento|intervalos|parcial|cubierto|weather|forecast|tiempo|pronóstico|pronostico|clima|today|now|updated|feels|like|high|low|humidity|wind|uv)\b"""
    )

    /** True when the notification comes from a weather app (known package, weather-named app or test tag). */
    fun isWeatherSource(packageName: String, appLabel: String = "", tag: String? = null): Boolean {
        if (tag == TEST_TAG) return true
        val pkg = packageName.lowercase(Locale.US)
        if (pkg in KNOWN_PACKAGES) return true
        if (SOURCE_WORDS.any { pkg.contains(it) }) return true
        val label = appLabel.lowercase(Locale.US)
        return label.isNotBlank() && SOURCE_WORDS.any { label.contains(it) }
    }

    /** True when an installed app looks like the phone's weather app (for "open weather app"). */
    fun isWeatherAppName(packageName: String, appLabel: String = ""): Boolean = isWeatherSource(packageName, appLabel, null)

    /**
     * Parses a weather notification. Returns null when the package is not a weather source or the
     * notification has no temperature reading.
     */
    fun parse(
        packageName: String,
        tag: String?,
        title: String,
        text: String,
        bigText: String = "",
        lines: String = "",
        appLabel: String = "",
        postTimeMs: Long = 0L,
    ): WeatherReading? {
        if (!isWeatherSource(packageName, appLabel, tag)) return null
        val parts = listOf(title, text, bigText, lines).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val blob = parts.joinToString(" · ").replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        val mainMatch = findMainTemperature(blob) ?: return null
        val temperature = normalizeCelsius(mainMatch.first, mainMatch.second)
        val conditionSource = parts.drop(1).joinToString(" ").ifBlank { blob }
        val tone = toneFor(conditionSource)
        val condition = conditionLabel(blob, tone)

        val high = HIGH_RE.find(blob)?.groupValues?.get(1)?.toIntOrNull()
            ?: RANGE_RE.find(blob)?.groupValues?.get(1)?.toIntOrNull()
        val low = LOW_RE.find(blob)?.groupValues?.get(1)?.toIntOrNull()
            ?: RANGE_RE.find(blob)?.groupValues?.get(2)?.toIntOrNull()
        val feelsMatch = FEELS_RE.find(blob)?.groupValues?.get(1)?.toIntOrNull()
        val feels = feelsMatch?.let { convertIfUnit(it, unitOf(blob, FEELS_RE)) }
        val humidity = HUMIDITY_RE.find(blob)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)
        val wind = parseWind(blob)
        val uv = UV_RE.find(blob)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 15)
        val location = extractLocation(parts, blob, appLabel)

        return WeatherReading(
            temperatureC = temperature,
            condition = condition,
            location = location,
            feelsLikeC = feels,
            highC = high?.let { convertIfUnit(it, unitOf(blob, HIGH_RE)) },
            lowC = low?.let { convertIfUnit(it, unitOf(blob, LOW_RE)) },
            humidityPercent = humidity,
            windKmh = wind,
            uvIndex = uv,
            uvLabel = uv?.let(::uvLabel),
            sourcePackage = packageName,
            sourceApp = appLabel.ifBlank { packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() } },
        )
    }

    /** Copies a real weather reading into an Idle snapshot, keeping previous location when absent. */
    fun applyToIdle(item: IdleItem, reading: WeatherReading): IdleItem = item.copy(
        temperatureC = reading.temperatureC,
        // Canonical Spanish label even when the reading was built by hand with a raw condition.
        condition = conditionLabel(reading.condition),
        weatherLocation = reading.location.ifBlank { item.weatherLocation },
        feelsLikeC = reading.feelsLikeC ?: reading.temperatureC,
        highC = reading.highC,
        lowC = reading.lowC,
        humidityPercent = reading.humidityPercent,
        windKmh = reading.windKmh,
        uvIndex = reading.uvIndex,
        uvLabel = reading.uvLabel ?: reading.uvIndex?.let(::uvLabel),
        weatherSource = buildString {
            append(reading.sourceApp.ifBlank { reading.sourcePackage })
            if (reading.locationSource.isNotBlank()) append(" · ").append(reading.locationSource)
        },
        isDay = reading.isDay,
    )

    /**
     * True when the Idle weather card should use its night landscape. Uses the provider's [isDay]
     * flag when available (Open-Meteo knows the real sunrise/sunset at that location); otherwise
     * derives it from the 24 h [timeLabel] shown by the pill: night from 19:00 to 05:59, day otherwise.
     */
    fun isNight(timeLabel: String, isDay: Boolean?): Boolean {
        if (isDay != null) return !isDay
        val parts = timeLabel.trim().split(':')
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return false
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (hour !in 0..23) return false
        val minutes = hour * 60 + minute.coerceIn(0, 59)
        return minutes < 6 * 60 || minutes >= 19 * 60
    }

    /** Maps a raw condition (English or Spanish) to its visual family. */
    fun toneFor(raw: String): WeatherTone {
        val s = raw.lowercase(Locale.US)
        return when {
            STORM_RE.containsMatchIn(s) -> WeatherTone.Storm
            SNOW_RE.containsMatchIn(s) -> WeatherTone.Snow
            RAIN_RE.containsMatchIn(s) -> WeatherTone.Rain
            FOG_RE.containsMatchIn(s) -> WeatherTone.Fog
            PARTLY_RE.containsMatchIn(s) -> WeatherTone.PartlyCloudy
            CLOUD_RE.containsMatchIn(s) -> WeatherTone.Cloudy
            SUN_RE.containsMatchIn(s) -> WeatherTone.Sunny
            else -> WeatherTone.Sunny
        }
    }

    /** Canonical Spanish condition label shown by the weather card, derived from the raw notification text. */
    fun conditionLabel(raw: String, tone: WeatherTone = toneFor(raw)): String {
        val s = raw.lowercase(Locale.US)
        return when (tone) {
            WeatherTone.Storm -> "Tormenta"
            WeatherTone.Snow -> "Nieve"
            WeatherTone.Rain -> if (Regex("""(?i)\b(?:drizzle|drizzling|llovizna)\b""").containsMatchIn(s)) "Llovizna" else "Lluvia"
            WeatherTone.Fog -> "Niebla"
            WeatherTone.PartlyCloudy -> "Parcialmente nublado"
            WeatherTone.Cloudy -> if (Regex("""(?i)\b(?:overcast|cubierto)\b""").containsMatchIn(s)) "Cubierto" else "Nublado"
            WeatherTone.Sunny -> if (Regex("""(?i)\b(?:clear|despejado)\b""").containsMatchIn(s) &&
                !Regex("""(?i)\b(?:sunny|soleado)\b""").containsMatchIn(s)
            ) "Despejado" else if (Regex("""(?i)\b(?:sunny|soleado)\b""").containsMatchIn(s)) "Soleado" else "Despejado"
        }
    }

    fun uvLabel(index: Int): String = when {
        index <= 2 -> "Bajo"
        index <= 5 -> "Moderado"
        index <= 7 -> "Alto"
        index <= 10 -> "Muy alto"
        else -> "Extremo"
    }

    fun greetingForHour(hour24: Int): String = when (hour24.coerceIn(0, 23)) {
        in 5..11 -> "Buenos días"
        in 12..17 -> "Buenas tardes"
        else -> "Buenas noches"
    }

    // ------------------------------------------------------------------------------------------------ parsing helpers

    private fun findMainTemperature(blob: String): Pair<Int, String?>? {
        val matches = TEMP_RE.findAll(blob).toList()
        if (matches.isEmpty()) return null
        for (match in matches) {
            val prefixStart = (match.range.first - 28).coerceAtLeast(0)
            val prefix = blob.substring(prefixStart, match.range.first)
            if (PREV_LABEL_RE.containsMatchIn(prefix)) continue
            return match.groupValues[1].toIntOrNull()?.let { it to match.groupValues[2].uppercase().ifBlank { null } }
        }
        val first = matches.first()
        return first.groupValues[1].toIntOrNull()?.let { it to first.groupValues[2].uppercase().ifBlank { null } }
    }

    private fun normalizeCelsius(value: Int, unit: String?): Int {
        val c = if (unit == "F") ((value - 32) * 5.0 / 9.0).roundToInt() else value
        return c.coerceIn(-90, 60)
    }

    private fun unitOf(blob: String, regex: Regex): String? {
        val match = regex.find(blob) ?: return null
        val after = blob.substring(match.range.last + 1).trimStart()
        return when {
            after.startsWith("F", ignoreCase = true) -> "F"
            after.startsWith("C", ignoreCase = true) -> "C"
            else -> null
        }
    }

    private fun convertIfUnit(value: Int, unit: String?): Int = normalizeCelsius(value, unit)

    private fun parseWind(blob: String): Int? {
        val match = WIND_RE.find(blob) ?: WIND_REVERSED_RE.find(blob) ?: return null
        val amount = match.groupValues[1].replace(',', '.').toFloatOrNull() ?: return null
        val unit = match.groupValues[2].lowercase(Locale.US)
        val kmh = when (unit) {
            "mph" -> amount * 1.60934f
            "m/s" -> amount * 3.6f
            else -> amount
        }
        return kmh.roundToInt().coerceIn(0, 400)
    }

    private fun extractLocation(parts: List<String>, blob: String, appLabel: String): String {
        val labelLower = appLabel.lowercase(Locale.US)
        fun plausible(raw: String): String? {
            val cleaned = raw.trim().trim(',', '.', '·', '|', '•', '-', '–', '—', ':', ';').replace(Regex("\\s+"), " ").trim()
            if (cleaned.length !in 2..28) return null
            if (cleaned.any { it.isDigit() } || cleaned.contains('°') || cleaned.contains('%')) return null
            val lower = cleaned.lowercase(Locale.US)
            if (lower == labelLower && labelLower.isNotEmpty()) return null
            if (CONDITION_WORD_RE.containsMatchIn(lower)) return null
            if (lower.split(' ').any { it in setOf("updated", "update", "now", "today", "hourly", "daily", "current") }) return null
            return cleaned
        }

        val explicit = IN_PLACE_RE.find(blob)?.groupValues?.get(1)?.let { plausible(it) }
        if (explicit != null) return explicit

        parts.firstOrNull()?.let { title ->
            plausible(title)?.let { return it }
        }

        val separators = Regex("""[·|•\n]|\s[-–—]\s|,\s*""")
        for (part in parts) {
            for (segment in part.split(separators)) {
                plausible(segment)?.let { return it }
            }
        }
        return ""
    }
}
