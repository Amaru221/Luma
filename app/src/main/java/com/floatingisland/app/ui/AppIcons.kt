package com.floatingisland.app.ui

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Small in-memory cache of installed app icons (shared by the Home picker and the overlay app drawer
 * card). Icons load off the main thread and are cached as 96 px bitmaps to stay crisp at tile size.
 */
object AppIconCache {
    private const val ICON_PX = 96
    private val cache = LruCache<String, ImageBitmap>(64)
    private val missing = HashSet<String>()

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun load(context: Context, packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        if (synchronized(missing) { packageName in missing }) return null
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(packageName)
                    .toBitmap(width = ICON_PX, height = ICON_PX)
                    .asImageBitmap()
            }.getOrNull()
        }
        if (bitmap != null) {
            cache.put(packageName, bitmap)
        } else {
            synchronized(missing) { missing.add(packageName) }
        }
        return bitmap
    }
}

/** Remembered app icon for [packageName], or null while loading / when the app has no icon. */
@Composable
fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    val state = produceState<ImageBitmap?>(initialValue = AppIconCache.get(packageName), packageName) {
        value = AppIconCache.load(context, packageName)
    }
    return state.value
}

/** Installed app icon with a tonal fallback while it loads or when the package is no longer present. */
@Composable
fun AppIconImage(packageName: String, modifier: Modifier = Modifier) {
    val bitmap = if (packageName.isNotEmpty()) rememberAppIcon(packageName) else null
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
