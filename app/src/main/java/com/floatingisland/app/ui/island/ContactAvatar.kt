package com.floatingisland.app.ui.island

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.floatingisland.app.events.IslandArtworkStore

/**
 * Circular contact photo for message pills/cards. Falls back to the sender-initial avatar when the
 * notification did not include a photo (or it was evicted from the small in-memory cache).
 */
@Composable
internal fun ContactPhotoAvatar(
    photoId: String?,
    fallbackText: String,
    accent: Color,
    size: Dp,
    fontSize: TextUnit = (size.value * 0.44f).sp,
) {
    val bitmap = remember(photoId) { IslandArtworkStore.get(photoId) }
    if (bitmap != null && !bitmap.isRecycled) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.24f)),
        )
    } else {
        AvatarBubble(text = fallbackText, accent = accent, size = size, fontSize = fontSize)
    }
}

/** Stable id of a synthetic contact photo used only by the customization panel preview. */
internal const val PREVIEW_CONTACT_PHOTO_ID = "contact:panel_preview"

/** Generates a small portrait-like photo once for the panel's "Foto" preview (no real user data). */
fun ensurePreviewContactPhoto(): String {
    if (IslandArtworkStore.get(PREVIEW_CONTACT_PHOTO_ID) == null) {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            AndroidColor.rgb(255, 190, 140), AndroidColor.rgb(139, 92, 246), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null
        // Hair, face and shoulders: a simple stylised portrait that reads as a photo thumbnail.
        paint.color = AndroidColor.rgb(54, 34, 88)
        canvas.drawOval(27f, 14f, 69f, 60f, paint)
        paint.color = AndroidColor.rgb(255, 219, 190)
        canvas.drawOval(32f, 22f, 64f, 59f, paint)
        paint.color = AndroidColor.rgb(62, 42, 104)
        canvas.drawRoundRect(12f, 58f, 84f, 112f, 26f, 26f, paint)
        paint.color = AndroidColor.rgb(110, 78, 170)
        canvas.drawRoundRect(24f, 66f, 72f, 112f, 18f, 18f, paint)
        IslandArtworkStore.put(PREVIEW_CONTACT_PHOTO_ID, bitmap)
    }
    return PREVIEW_CONTACT_PHOTO_ID
}
