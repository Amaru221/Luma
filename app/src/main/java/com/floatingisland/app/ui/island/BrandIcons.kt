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
 * Brand icon rendered like the real app icon:
 *  - WhatsApp: a solid brand-coloured circle with the white WhatsApp speech-bubble/phone glyph inside
 *    (circular, high contrast, crisp even at 16–24 dp) instead of a thin tinted outline on a soft bubble.
 *  - Telegram: the filled circular Telegram glyph (paper plane cut-out) tinted with the brand blue.
 */
@Composable
internal fun BrandGlyph(
    brand: ChatBrand,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = brandTint(brand),
    contentDescription: String? = null,
) {
    if (brand == ChatBrand.WhatsApp) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_brand_whatsapp),
                contentDescription = contentDescription ?: "WhatsApp",
                tint = Color.White,
                modifier = Modifier.size(size * 0.80f),
            )
        }
    } else {
        Icon(
            painter = painterResource(R.drawable.ic_brand_telegram),
            contentDescription = contentDescription ?: "Telegram",
            tint = tint,
            modifier = modifier.size(size),
        )
    }
}

/**
 * Real WhatsApp / Telegram brand glyphs used by call pills. Phone calls keep their text tag; VoIP
 * origins show their logo so the app is recognised at a glance (e.g. the video-camera bubble on the
 * left wing + WhatsApp / Telegram logo on the right wing).
 */
@Composable
internal fun CallOriginBrandIcon(
    origin: CallOrigin,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    val brand = when (origin) {
        CallOrigin.WhatsApp -> ChatBrand.WhatsApp
        CallOrigin.Telegram -> ChatBrand.Telegram
        CallOrigin.Phone -> return
    }
    BrandGlyph(
        brand = brand,
        modifier = modifier,
        size = size,
        tint = if (brand == ChatBrand.WhatsApp) Color(0xFF3EDC7A) else Color(0xFF3BB4F0),
        contentDescription = origin.label,
    )
}

/**
 * Brand glyph as the default avatar of WhatsApp / Telegram message pills and notification cards.
 * WhatsApp paints its circular app icon; Telegram keeps the soft brand-tinted bubble around its glyph.
 */
@Composable
internal fun BrandAvatarBubble(
    brand: ChatBrand,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    if (brand == ChatBrand.WhatsApp) {
        BrandGlyph(brand = brand, modifier = modifier, size = size)
        return
    }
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
            contentDescription = "Telegram",
            tint = tint,
            modifier = Modifier.size(size * 0.68f),
        )
    }
}

/** Brand glyph inside an alert/status icon bubble with the given tint (WhatsApp = solid circular icon). */
@Composable
internal fun BrandGlyphBubble(
    brand: ChatBrand,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    if (brand == ChatBrand.WhatsApp) {
        BrandGlyph(brand = brand, modifier = modifier, size = size, tint = tint)
        return
    }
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
