package com.floatingisland.app.ui.island

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floatingisland.app.R
import com.floatingisland.core.model.CallOrigin

/**
 * Real WhatsApp / Telegram brand glyphs (24×24 vector paths, Simple Icons) used by the call pills in
 * place of the old "WA" / "TG" tags. Phone calls keep their text tag; VoIP origins show their logo so
 * the app is recognised at a glance (e.g. the video-camera bubble on the left wing + WhatsApp logo on
 * the right wing).
 */
@Composable
internal fun CallOriginBrandIcon(
    origin: CallOrigin,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    val res = when (origin) {
        CallOrigin.WhatsApp -> R.drawable.ic_brand_whatsapp
        CallOrigin.Telegram -> R.drawable.ic_brand_telegram
        CallOrigin.Phone -> return
    }
    // Brand colours slightly brightened so they read well on the pure-black capsule.
    val tint = when (origin) {
        CallOrigin.WhatsApp -> Color(0xFF3EDC7A)
        CallOrigin.Telegram -> Color(0xFF3BB4F0)
        CallOrigin.Phone -> Color.Unspecified
    }
    Icon(
        painter = painterResource(res),
        contentDescription = origin.label,
        tint = tint,
        modifier = modifier.size(size),
    )
}
