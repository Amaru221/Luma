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
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.PillContentAnimation
import com.floatingisland.app.data.PillContentVariant
import com.floatingisland.app.data.PillIconEffect
import com.floatingisland.app.data.PillIconFill
import com.floatingisland.app.data.PillIconShape
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.ChatBrand

/** Brand-coloured glyph of a chat/social app, brightened so it reads well on black and glass capsules. */
internal fun brandTint(brand: ChatBrand): Color = when (brand) {
    ChatBrand.WhatsApp -> Color(0xFF3EDC7A)
    ChatBrand.Telegram -> Color(0xFF3BB4F0)
    ChatBrand.Signal -> Color(0xFF5B93FF)
    ChatBrand.Discord -> Color(0xFF8B95FF)
    ChatBrand.X -> Color(0xFFE7E9EA)
    ChatBrand.Instagram -> Color(0xFFE1306C)
    ChatBrand.Threads -> Color(0xFFE7E9EA)
    ChatBrand.Facebook -> Color(0xFF3B8BFF)
    ChatBrand.TikTok -> Color(0xFFFE2C55)
    ChatBrand.LinkedIn -> Color(0xFF3B9BFF)
    ChatBrand.Reddit -> Color(0xFFFF6A3D)
    ChatBrand.Pinterest -> Color(0xFFFF3B5C)
    ChatBrand.Bluesky -> Color(0xFF3BA3FF)
    ChatBrand.Mastodon -> Color(0xFF8A8CFF)
}

internal fun brandDrawable(brand: ChatBrand): Int = when (brand) {
    ChatBrand.WhatsApp -> R.drawable.ic_brand_whatsapp
    ChatBrand.Telegram -> R.drawable.ic_brand_telegram
    ChatBrand.Signal -> R.drawable.ic_brand_signal
    ChatBrand.Discord -> R.drawable.ic_brand_discord
    ChatBrand.X -> R.drawable.ic_brand_x
    ChatBrand.Instagram -> R.drawable.ic_brand_instagram
    ChatBrand.Threads -> R.drawable.ic_brand_threads
    ChatBrand.Facebook -> R.drawable.ic_brand_facebook
    ChatBrand.TikTok -> R.drawable.ic_brand_tiktok
    ChatBrand.LinkedIn -> R.drawable.ic_brand_linkedin
    ChatBrand.Reddit -> R.drawable.ic_brand_reddit
    ChatBrand.Pinterest -> R.drawable.ic_brand_pinterest
    ChatBrand.Bluesky -> R.drawable.ic_brand_bluesky
    ChatBrand.Mastodon -> R.drawable.ic_brand_mastodon
}

/** Apps whose own icon is a solid brand-coloured circle with a white glyph. */
internal fun brandUsesSolidCircle(brand: ChatBrand): Boolean = when (brand) {
    ChatBrand.WhatsApp, ChatBrand.Signal, ChatBrand.Discord, ChatBrand.Instagram,
    ChatBrand.Facebook, ChatBrand.TikTok, ChatBrand.LinkedIn, ChatBrand.Reddit,
    ChatBrand.Pinterest, ChatBrand.Bluesky, ChatBrand.Mastodon -> true
    ChatBrand.Telegram, ChatBrand.X, ChatBrand.Threads -> false
}

internal fun brandLabel(brand: ChatBrand): String = when (brand) {
    ChatBrand.WhatsApp -> "WhatsApp"
    ChatBrand.Telegram -> "Telegram"
    ChatBrand.Signal -> "Signal"
    ChatBrand.Discord -> "Discord"
    ChatBrand.X -> "X"
    ChatBrand.Instagram -> "Instagram"
    ChatBrand.Threads -> "Threads"
    ChatBrand.Facebook -> "Facebook"
    ChatBrand.TikTok -> "TikTok"
    ChatBrand.LinkedIn -> "LinkedIn"
    ChatBrand.Reddit -> "Reddit"
    ChatBrand.Pinterest -> "Pinterest"
    ChatBrand.Bluesky -> "Bluesky"
    ChatBrand.Mastodon -> "Mastodon"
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
    if (brandUsesSolidCircle(brand)) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(brandDrawable(brand)),
                contentDescription = contentDescription ?: brandLabel(brand),
                tint = Color.White,
                modifier = Modifier.size(size * if (brand == ChatBrand.WhatsApp) 0.80f else 0.66f),
            )
        }
    } else {
        Icon(
            painter = painterResource(brandDrawable(brand)),
            contentDescription = contentDescription ?: brandLabel(brand),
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
        CallOrigin.Signal -> ChatBrand.Signal
        CallOrigin.Discord -> ChatBrand.Discord
        CallOrigin.Phone -> return
    }
    BrandGlyph(
        brand = brand,
        modifier = modifier,
        size = size,
        tint = brandTint(brand),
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
    if (brandUsesSolidCircle(brand)) {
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
            contentDescription = brandLabel(brand),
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
    if (brandUsesSolidCircle(brand)) {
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

/**
 * Brand icon of a message pill/alert under the left-side customization. With the default style it
 * draws exactly the app's own icon (WhatsApp solid circle / Telegram soft bubble; unchanged goldens).
 * When the user picks a colour, fill, shape or effect in the panel, the brand glyph is painted inside
 * the same styled chip as the generic icons instead of being replaced by a generic chat glyph.
 */
@Composable
internal fun SlotBrandIcon(
    brand: ChatBrand,
    size: Dp,
    modifier: Modifier = Modifier,
    alert: Boolean = false,
    dimmed: Boolean = false,
) {
    val left = LocalPillLeftStyle.current
    val custom = leftSlotColorOverride(IconSlot.Message)
    val accent = custom ?: brandTint(brand)
    val fill = left?.fill ?: PillIconFill.Toned
    val shape = left?.shape ?: PillIconShape.Circle
    val effect = left?.effect ?: PillIconEffect.None
    val variant = left?.variant ?: PillContentVariant.Original
    val animation = left?.animation ?: PillContentAnimation.Static
    val speed = left?.animationSpeed ?: 1f
    val chipStyle = fill != PillIconFill.Toned || shape != PillIconShape.Circle || effect != PillIconEffect.None
    val decorated = modifier
        .then(if (variant != PillContentVariant.Original) Modifier.pillVariant(variant) else Modifier)
        .then(
            if (animation != PillContentAnimation.Static) Modifier.pillContentAnimation(animation, speed) else Modifier
        )
    if (!chipStyle) {
        // Designed art: WhatsApp/Signal/Discord = solid brand circle + white glyph; Telegram = soft bubble.
        if (brandUsesSolidCircle(brand)) {
            BrandGlyph(brand = brand, modifier = decorated, size = size, tint = accent)
        } else {
            val bubbleAlpha = if (alert) (if (dimmed) 0.14f else 0.26f) else 0.22f
            val fraction = if (alert) 0.62f else 0.68f
            Box(
                modifier = decorated
                    .size(size)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = bubbleAlpha)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(brandDrawable(brand)),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(size * fraction),
                )
            }
        }
        return
    }
    val chipShape = shape.toShape()
    val container = when (fill) {
        PillIconFill.Filled -> accent
        PillIconFill.Toned -> accent.copy(alpha = if (dimmed) 0.14f else 0.24f)
        PillIconFill.Simple -> Color.Transparent
    }
    val glyphTint = when (fill) {
        PillIconFill.Filled -> if (custom != null) Color(0xFF0B0D12) else Color.White
        PillIconFill.Toned, PillIconFill.Simple -> accent
    }
    val chip = Modifier
        .size(size)
        .then(if (variant != PillContentVariant.Original) Modifier.pillVariant(variant) else Modifier)
        .then(
            if (animation != PillContentAnimation.Static) Modifier.pillContentAnimation(animation, speed) else Modifier
        )
        .then(
            if (fill != PillIconFill.Simple) Modifier.pillIconEffectModifier(effect, accent, chipShape) else Modifier
        )
        .clip(chipShape)
        .background(container)
    Box(chip, contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(brandDrawable(brand)),
            contentDescription = null,
            tint = glyphTint,
            modifier = Modifier.size(size * if (brandUsesSolidCircle(brand)) 0.62f else 0.70f),
        )
    }
}
