package com.floatingisland.app.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floatingisland.app.R
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.ChatBrand

/** Brand-coloured glyph of a chat app, brightened so it reads well on the pure-black and glass capsules. */
internal fun brandTint(brand: ChatBrand): Color = when (brand) {
    ChatBrand.WhatsApp -> Color(0xFF3EDC7A)
    ChatBrand.Telegram -> Color(0xFF3BB4F0)
}

internal fun brandDrawable(brand: ChatBrand): Int = when (brand) {
    ChatBrand.WhatsApp -> R.drawable.ic_brand_whatsapp
    ChatBrand.Telegram -> R.drawable.ic_brand_telegram
}

/**
 * Real WhatsApp / Telegram brand glyphs (24×24 vector paths, Simple Icons) used by call pills in place of
 * the old "WA" / "TG" tags. Phone calls keep their text tag; VoIP origins show their logo so the app is
 * recognised at a glance (e.g. the video-camera bubble on the left wing + WhatsApp logo on the right wing).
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

/**
 * Brand glyph inside a tinted circular bubble — the default avatar of WhatsApp / Telegram message pills
 * and notification cards, so the app is identified without reading the label.
 */
@Composable
internal fun BrandAvatarBubble(
    brand: ChatBrand,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val tint = brandTint(brand)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(brandDrawable(brand)),
            contentDescription = when (brand) {
                ChatBrand.WhatsApp -> "WhatsApp"
                ChatBrand.Telegram -> "Telegram"
            },
            tint = tint,
            modifier = Modifier.size(size * 0.68f),
        )
    }
}

/** Brand glyph inside an alert/status icon bubble with the given tint and container colour. */
@Composable
internal fun BrandGlyphBubble(
    brand: ChatBrand,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(brandDrawable(brand)),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}
