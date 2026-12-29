package com.floatingisland.app.events

import android.graphics.Bitmap
import android.util.LruCache

/** Tiny in-memory LRU for real album art. Populated by [MediaSessionSource] before events are emitted. */
object IslandArtworkStore {
    private val cache = object : LruCache<String, Bitmap>(24) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    fun put(id: String, bitmap: Bitmap) {
        cache.put(id, bitmap)
    }

    fun get(id: String?): Bitmap? {
        if (id == null) return null
        return cache.get(id)
    }
}

/**
 * Derives a two-colour palette (accent + secondary) from album art with a very small sample (12x12
 * downscale) so it is cheap enough to run on the polling coroutine. Falls back to deterministic brand
 * colours when there is no bitmap.
 */
object ArtworkPalette {

    private val fallback = listOf(
        0xFFFFB27D to 0xFFB0446B,
        0xFFA9E8C6 to 0xFF3F8F8A,
        0xFFC7B8FF to 0xFF6B5AD1,
        0xFFFFC26B to 0xFFD2624C,
        0xFF8FC7FF to 0xFF5C6BD8,
        0xFFFFB3D1 to 0xFF9E4E9C,
    )

    fun paletteFor(bitmap: Bitmap?, seed: String): Pair<Long, Long> {
        val fallbackPair = fallback[(seed.hashCode() and 0x7fffffff) % fallback.size]
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return fallbackPair
        val small = try {
            Bitmap.createScaledBitmap(bitmap, 12, 12, false)
        } catch (_: Throwable) {
            null
        } ?: return fallbackPair

        var rTop = 0L; var gTop = 0L; var bTop = 0L; var nTop = 0L
        var rBottom = 0L; var gBottom = 0L; var bBottom = 0L; var nBottom = 0L
        val half = small.height / 2
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val c = small.getPixel(x, y)
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                if (y < half) {
                    rTop += r; gTop += g; bTop += b; nTop++
                } else {
                    rBottom += r; gBottom += g; bBottom += b; nBottom++
                }
            }
        }
        if (small !== bitmap) small.recycle()

        val accent = averageColor(rBottom, gBottom, bBottom, nBottom, brighten = 0.18f)
        val secondary = averageColor(rTop, gTop, bTop, nTop, brighten = 0.04f).darken(0.18f)
        return accent to secondary
    }

    private fun averageColor(rSum: Long, gSum: Long, bSum: Long, count: Long, brighten: Float): Long {
        if (count <= 0L) return 0xFF8A8FA8
        var r = (rSum / count).toInt()
        var g = (gSum / count).toInt()
        var b = (bSum / count).toInt()
        // Normalise the brightest channel to ~190 so the tint stays vivid behind white text.
        val max = maxOf(r, g, b).coerceAtLeast(1)
        val scale = 190f / max
        r = (r * scale).toInt().coerceIn(0, 255)
        g = (g * scale).toInt().coerceIn(0, 255)
        b = (b * scale).toInt().coerceIn(0, 255)
        r = (r + (255 - r) * brighten).toInt().coerceIn(0, 255)
        g = (g + (255 - g) * brighten).toInt().coerceIn(0, 255)
        b = (b + (255 - b) * brighten).toInt().coerceIn(0, 255)
        return argb(r, g, b)
    }

    private fun Long.darken(fraction: Float): Long {
        val r = (((this shr 16) and 0xFF) * (1f - fraction)).toInt().coerceIn(0, 255)
        val g = (((this shr 8) and 0xFF) * (1f - fraction)).toInt().coerceIn(0, 255)
        val b = ((this and 0xFF) * (1f - fraction)).toInt().coerceIn(0, 255)
        return argb(r, g, b)
    }

    private fun argb(r: Int, g: Int, b: Int): Long =
        (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()

    private val notificationAccents = listOf(
        0xFF7FD8A4, 0xFFFFC26B, 0xFF8FC7FF, 0xFFC7B8FF, 0xFFFF8E86, 0xFFFFB3D1, 0xFF7FE3F0,
    )

    /** Stable accent colour for an app without loading its icon. */
    fun accentForPackage(packageName: String): Long =
        notificationAccents[(packageName.hashCode() and 0x7fffffff) % notificationAccents.size]
}
