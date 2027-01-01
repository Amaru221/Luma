package com.floatingisland.app.ui.settings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.floatingisland.app.data.EntranceEffect
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IconEditTarget
import com.floatingisland.app.data.IconOption
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.MessageContactDisplay
import com.floatingisland.app.data.PillContentAnimation
import com.floatingisland.app.data.PillContentVariant
import com.floatingisland.app.data.PillCustomization
import com.floatingisland.app.data.PillIconEffect
import com.floatingisland.app.data.PillIconFill
import com.floatingisland.app.data.PillIconShape
import com.floatingisland.app.data.PillSide
import com.floatingisland.app.data.PillSideStyle
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.cameraHoleActive
import com.floatingisland.app.data.TickGlyph
import com.floatingisland.app.data.TickShape
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.data.isNoticePill
import com.floatingisland.app.data.isPhase1CompactOnly
import com.floatingisland.app.data.isSlotCustomized
import com.floatingisland.app.data.isTickCustomized
import com.floatingisland.app.data.label
import com.floatingisland.app.data.messageContactDisplayFor
import com.floatingisland.app.data.messageContactKeyForBrand
import com.floatingisland.app.data.pillCustomization
import com.floatingisland.app.data.pillCustomKey
import com.floatingisland.app.data.resetPillCustomization
import com.floatingisland.app.data.resetPillEntrance
import com.floatingisland.app.data.resetSlot
import com.floatingisland.app.data.resetTick
import com.floatingisland.app.data.resolvedEntranceColor
import com.floatingisland.app.data.resolvedEntranceEffect
import com.floatingisland.app.data.tickStyleFor
import com.floatingisland.app.data.withMessageContactDisplay
import com.floatingisland.app.data.withPillEntranceColor
import com.floatingisland.app.data.withPillEntranceEffect
import com.floatingisland.app.data.withPillSide
import com.floatingisland.app.data.withTickStyle
import com.floatingisland.app.i18n.L10n
import com.floatingisland.app.i18n.LocalAppLanguage
import com.floatingisland.app.i18n.Text
import com.floatingisland.app.ui.island.BrandGlyph
import com.floatingisland.app.ui.island.brandTint
import com.floatingisland.app.ui.island.ChargingRing
import com.floatingisland.app.ui.island.ENTRANCE_EFFECT_DURATION_MS
import com.floatingisland.app.ui.island.PREVIEW_CONTACT_PHOTO_ID
import com.floatingisland.app.ui.island.ensurePreviewContactPhoto
import com.floatingisland.app.ui.island.IslandAlertPillContent
import com.floatingisland.app.ui.island.IslandHoleAlertPillContent
import com.floatingisland.app.ui.island.IslandHolePillContent
import com.floatingisland.app.ui.island.IslandPillContent
import com.floatingisland.app.ui.island.PillCustomizationProvider
import com.floatingisland.app.ui.island.drawEntranceEffect
import com.floatingisland.app.ui.island.drawLiquidGlassBase
import com.floatingisland.app.ui.island.drawLiquidGlassOverlay
import com.floatingisland.app.ui.island.effectiveMessageOption
import com.floatingisland.app.ui.island.entranceEffectColors
import com.floatingisland.app.ui.island.entranceEffectDescription
import com.floatingisland.app.ui.island.itemEntranceAccent
import com.floatingisland.app.ui.island.effectiveTickLook
import com.floatingisland.app.ui.island.isMessageBrandOptionId
import com.floatingisland.app.ui.island.messageBrandForTick
import com.floatingisland.app.ui.island.messageBrandOptionId
import com.floatingisland.app.ui.island.slotVectorFor
import com.floatingisland.app.ui.island.tickGlyphVector
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TickSlot
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import com.floatingisland.core.motion.IslandDimens
import kotlinx.coroutines.delay

private enum class PanelTab(val label: String, val icon: ImageVector) {
    Content("Contenido", Icons.Rounded.Tune),
    Icon("Icono", Icons.Rounded.AutoAwesome),
    Color("Color", Icons.Rounded.Palette),
    Style("Estilo", Icons.Rounded.Bolt),
    Entrance("Entrada", Icons.Rounded.Celebration),
}

/** What the hero preview shows for a Home row: its real compact pill and/or its alert pulse. */
internal data class PillPreviewSpec(val item: IslandItem?, val alert: IslandAlert?)

private fun previewAlertForTick(tick: TickSlot): IslandAlert = when (tick) {
    TickSlot.Charging -> IslandAlert("Cargando · 82%", AlertIcon.Bolt, 0xFF5BE38F, tickSlot = tick)
    TickSlot.FullCharge -> IslandAlert("Carga completa", AlertIcon.Check, 0xFFA9E8C6, tickSlot = tick)
    TickSlot.LowBattery -> IslandAlert("Batería baja · 15%", AlertIcon.BatteryLow, 0xFFFF8E86, tickSlot = tick)
    TickSlot.WhatsAppMessages -> IslandAlert("Nuevo mensaje", AlertIcon.Message, 0xFF25D366, brand = ChatBrand.WhatsApp, tickSlot = tick)
    TickSlot.TelegramMessages -> IslandAlert("Nuevo mensaje", AlertIcon.Message, 0xFF2AABEE, brand = ChatBrand.Telegram, tickSlot = tick)
    TickSlot.SignalMessages -> IslandAlert("Nuevo mensaje", AlertIcon.Message, 0xFF3A76F0, brand = ChatBrand.Signal, tickSlot = tick)
    TickSlot.DiscordMessages -> IslandAlert("Nuevo mensaje", AlertIcon.Message, 0xFF5865F2, brand = ChatBrand.Discord, tickSlot = tick)
    TickSlot.XNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFE7E9EA, brand = ChatBrand.X, tickSlot = tick)
    TickSlot.InstagramNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFE1306C, brand = ChatBrand.Instagram, tickSlot = tick)
    TickSlot.ThreadsNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFE7E9EA, brand = ChatBrand.Threads, tickSlot = tick)
    TickSlot.FacebookNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFF1877F2, brand = ChatBrand.Facebook, tickSlot = tick)
    TickSlot.TikTokNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFFE2C55, brand = ChatBrand.TikTok, tickSlot = tick)
    TickSlot.LinkedInNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFF0A66C2, brand = ChatBrand.LinkedIn, tickSlot = tick)
    TickSlot.RedditNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFFF4500, brand = ChatBrand.Reddit, tickSlot = tick)
    TickSlot.PinterestNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFE60023, brand = ChatBrand.Pinterest, tickSlot = tick)
    TickSlot.BlueskyNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFF1185FE, brand = ChatBrand.Bluesky, tickSlot = tick)
    TickSlot.MastodonNotifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFF6364FF, brand = ChatBrand.Mastodon, tickSlot = tick)
    TickSlot.Notifications -> IslandAlert("Nueva notificación", AlertIcon.Message, 0xFF7FD8A4, tickSlot = tick)
    TickSlot.Browser -> IslandAlert("Nueva pestaña", AlertIcon.Info, 0xFF8FC7FF, tickSlot = tick)
    TickSlot.Calls -> IslandAlert("Llamada entrante", AlertIcon.Phone, 0xFF66E09A, tickSlot = tick)
    TickSlot.WhatsAppCalls -> IslandAlert("Llamada entrante", AlertIcon.Phone, 0xFF25D366, brand = ChatBrand.WhatsApp, tickSlot = tick)
    TickSlot.TelegramCalls -> IslandAlert("Llamada entrante", AlertIcon.Phone, 0xFF2AABEE, brand = ChatBrand.Telegram, tickSlot = tick)
    TickSlot.SignalCalls -> IslandAlert("Llamada entrante", AlertIcon.Phone, 0xFF3A76F0, brand = ChatBrand.Signal, tickSlot = tick)
    TickSlot.DiscordCalls -> IslandAlert("Llamada entrante", AlertIcon.Phone, 0xFF5865F2, brand = ChatBrand.Discord, tickSlot = tick)
    TickSlot.Navigation -> IslandAlert("Gira a la derecha", AlertIcon.Info, 0xFF8FC7FF, tickSlot = tick)
    TickSlot.LockPulse -> IslandAlert("", AlertIcon.Lock, 0xFF9AD7FF, status = true, active = true, tickSlot = tick)
    TickSlot.Volume -> IslandAlert("Volumen · 70%", AlertIcon.Volume, 0xFF7FE3F0, tickSlot = tick)
    TickSlot.Timer -> IslandAlert("Temporizador · 05:00", AlertIcon.Timer, 0xFF8FC7FF, tickSlot = tick)
    TickSlot.Wifi -> IslandAlert("", AlertIcon.Wifi, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.Headphones -> IslandAlert("", AlertIcon.Headphones, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.Bluetooth -> IslandAlert("", AlertIcon.Bluetooth, 0xFF8FC7FF, status = true, active = true, tickSlot = tick)
    TickSlot.Airplane -> IslandAlert("", AlertIcon.Airplane, 0xFFC7B8FF, status = true, active = true, tickSlot = tick)
    TickSlot.Dnd -> IslandAlert("", AlertIcon.Dnd, 0xFFFF8E86, status = true, active = true, tickSlot = tick)
    TickSlot.Location -> IslandAlert("", AlertIcon.Location, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.Usb -> IslandAlert("", AlertIcon.Usb, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.Hotspot -> IslandAlert("", AlertIcon.Hotspot, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.Nfc -> IslandAlert("", AlertIcon.Nfc, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.PowerSave -> IslandAlert("", AlertIcon.PowerSave, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.Silent -> IslandAlert("", AlertIcon.Silent, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
    TickSlot.Vibrate -> IslandAlert("", AlertIcon.Vibrate, 0xFFFFE066, status = true, active = true, tickSlot = tick)
    TickSlot.MobileData -> IslandAlert("", AlertIcon.MobileData, 0xFFA9E8C6, status = true, active = true, tickSlot = tick)
}

private fun previewAlertForSlot(slot: IconSlot): IslandAlert? = when (slot) {
    IconSlot.LockPulse -> IslandAlert("", AlertIcon.Lock, 0xFF9AD7FF, status = true, active = true, tickSlot = TickSlot.LockPulse)
    IconSlot.LowBattery -> IslandAlert("Batería baja · 15%", AlertIcon.BatteryLow, 0xFFFF8E86, tickSlot = TickSlot.LowBattery)
    IconSlot.Wifi -> IslandAlert("", AlertIcon.Wifi, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.Wifi)
    IconSlot.Headphones -> IslandAlert("", AlertIcon.Headphones, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.Headphones)
    IconSlot.Bluetooth -> IslandAlert("", AlertIcon.Bluetooth, 0xFF8FC7FF, status = true, active = true, tickSlot = TickSlot.Bluetooth)
    IconSlot.Airplane -> IslandAlert("", AlertIcon.Airplane, 0xFFC7B8FF, status = true, active = true, tickSlot = TickSlot.Airplane)
    IconSlot.Dnd -> IslandAlert("", AlertIcon.Dnd, 0xFFFF8E86, status = true, active = true, tickSlot = TickSlot.Dnd)
    IconSlot.Location -> IslandAlert("", AlertIcon.Location, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.Location)
    IconSlot.Usb -> IslandAlert("", AlertIcon.Usb, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.Usb)
    IconSlot.Hotspot -> IslandAlert("", AlertIcon.Hotspot, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.Hotspot)
    IconSlot.Nfc -> IslandAlert("", AlertIcon.Nfc, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.Nfc)
    IconSlot.PowerSave -> IslandAlert("", AlertIcon.PowerSave, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.PowerSave)
    IconSlot.Silent -> IslandAlert("", AlertIcon.Silent, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.Silent)
    IconSlot.Vibrate -> IslandAlert("", AlertIcon.Vibrate, 0xFFFFE066, status = true, active = true, tickSlot = TickSlot.Vibrate)
    IconSlot.MobileData -> IslandAlert("", AlertIcon.MobileData, 0xFFA9E8C6, status = true, active = true, tickSlot = TickSlot.MobileData)
    else -> null
}

private fun previewItemForTick(tick: TickSlot): IslandItem? = when (tick) {
    TickSlot.Charging -> ChargingItem(percent = 82)
    TickSlot.WhatsAppMessages -> NotificationItem(appLabel = "WhatsApp", sender = "Emma", message = "¿Vienes a cenar?", accent = 0xFF25D366, brand = ChatBrand.WhatsApp, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.TelegramMessages -> NotificationItem(appLabel = "Telegram", sender = "Diego", message = "Te paso la ubicación", accent = 0xFF2AABEE, brand = ChatBrand.Telegram, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.SignalMessages -> NotificationItem(appLabel = "Signal", sender = "Emma", message = "¿Nos vemos esta tarde?", accent = 0xFF3A76F0, brand = ChatBrand.Signal, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.DiscordMessages -> NotificationItem(appLabel = "Discord", sender = "Alex", message = "¿Entras a la llamada?", accent = 0xFF5865F2, brand = ChatBrand.Discord, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.XNotifications -> NotificationItem(appLabel = "X", sender = "Lucía", message = "Te ha mencionado en una publicación", accent = 0xFFE7E9EA, brand = ChatBrand.X, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.InstagramNotifications -> NotificationItem(appLabel = "Instagram", sender = "Marta", message = "Le ha gustado tu publicación", accent = 0xFFE1306C, brand = ChatBrand.Instagram, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.ThreadsNotifications -> NotificationItem(appLabel = "Threads", sender = "Lucía", message = "Ha respondido a tu hilo", accent = 0xFFE7E9EA, brand = ChatBrand.Threads, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.FacebookNotifications -> NotificationItem(appLabel = "Facebook", sender = "Carlos", message = "Le ha gustado tu publicación", accent = 0xFF1877F2, brand = ChatBrand.Facebook, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.TikTokNotifications -> NotificationItem(appLabel = "TikTok", sender = "Sofía", message = "Ha comentado tu vídeo", accent = 0xFFFE2C55, brand = ChatBrand.TikTok, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.LinkedInNotifications -> NotificationItem(appLabel = "LinkedIn", sender = "Elena", message = "Te ha enviado una invitación", accent = 0xFF0A66C2, brand = ChatBrand.LinkedIn, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.RedditNotifications -> NotificationItem(appLabel = "Reddit", sender = "Alex", message = "Ha respondido a tu comentario", accent = 0xFFFF4500, brand = ChatBrand.Reddit, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.PinterestNotifications -> NotificationItem(appLabel = "Pinterest", sender = "Nora", message = "Ha guardado tu idea", accent = 0xFFE60023, brand = ChatBrand.Pinterest, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.BlueskyNotifications -> NotificationItem(appLabel = "Bluesky", sender = "Marta", message = "Te ha mencionado en una publicación", accent = 0xFF1185FE, brand = ChatBrand.Bluesky, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.MastodonNotifications -> NotificationItem(appLabel = "Mastodon", sender = "Diego", message = "Ha respondido a tu publicación", accent = 0xFF6364FF, brand = ChatBrand.Mastodon, avatarPhotoId = PREVIEW_CONTACT_PHOTO_ID)
    TickSlot.Notifications, TickSlot.Browser -> NotificationItem(appLabel = "Noticias", sender = "Marta", message = "Nueva actualización disponible")
    TickSlot.Calls -> CallItem(callerName = "Mamá", state = CallState.Ringing, origin = CallOrigin.Phone)
    TickSlot.WhatsAppCalls -> CallItem(callerName = "Emma", state = CallState.Ringing, origin = CallOrigin.WhatsApp)
    TickSlot.TelegramCalls -> CallItem(callerName = "Diego", state = CallState.Ringing, origin = CallOrigin.Telegram, isVideo = true)
    TickSlot.SignalCalls -> CallItem(callerName = "Emma", state = CallState.Ringing, origin = CallOrigin.Signal, isVideo = true)
    TickSlot.DiscordCalls -> CallItem(callerName = "Alex", state = CallState.Ringing, origin = CallOrigin.Discord)
    TickSlot.Navigation -> NavigationItem()
    else -> null
}

private fun previewItemForSlot(slot: IconSlot): IslandItem? = when (slot) {
    IconSlot.Charging -> ChargingItem(percent = 82)
    IconSlot.Flashlight -> FlashlightItem(isOn = true, brightness = 0.8f)
    IconSlot.Volume -> VolumeItem(level = 0.7f)
    IconSlot.IdleWeather -> IdleItem(time = "10:05", batteryPercent = 82)
    IconSlot.Tailscale -> TailscaleItem(connected = true)
    IconSlot.Message -> NotificationItem(appLabel = "Mensajes", sender = "Lucía", message = "¿Vienes a cenar?")
    IconSlot.Call -> CallItem(callerName = "Mamá", state = CallState.Active, durationMs = 75_000L, origin = CallOrigin.Phone)
    IconSlot.Timer -> TimerItem(remainingMs = 5 * 60_000L, totalMs = 10 * 60_000L)
    IconSlot.Recording -> RecordingItem(elapsedMs = 75_000L)
    IconSlot.Transfer -> TransferItem()
    IconSlot.Barcode -> BarcodeItem()
    IconSlot.Notes -> NotesItem()
    IconSlot.Navigation -> NavigationItem()
    IconSlot.Search -> AppSearchItem()
    else -> null
}

/** Builds the live preview for [target]: its compact pill (when it has one) and its sample alert. */
internal fun previewSpecFor(target: IconEditTarget): PillPreviewSpec {
    val tick = target.tickSlot
    val slot = target.slot
    val alert = tick?.let(::previewAlertForTick) ?: slot?.let(::previewAlertForSlot)
    val item = tick?.let(::previewItemForTick) ?: slot?.let(::previewItemForSlot)
    // Phase 2: battery alerts, lock/unlock and system status pulses are compact NoticeItem pills now,
    // so their preview is a real compact pill (with the entrance flourish) instead of a sample alert.
    if (alert != null && (tick.isNoticePill() || (tick == null && item == null))) {
        return PillPreviewSpec(item = NoticeItem(alert = alert), alert = null)
    }
    return PillPreviewSpec(
        item = item ?: if (alert == null) IdleItem(time = "10:05", batteryPercent = 82) else null,
        alert = alert ?: tick?.let(::previewAlertForTick),
    )
}

/** Exact capsule geometry used by the real overlay for this pill/alert, reused by the live preview. */
internal data class PreviewPillGeometry(val widthDp: Float, val heightDp: Float, val radiusDp: Float)

internal fun previewPillGeometry(
    settings: IslandSettings,
    item: IslandItem?,
    alert: IslandAlert?,
    screenWidthDp: Float,
): PreviewPillGeometry? {
    val holeEnabled = settings.cameraHoleActive
    val holeWidthDp = settings.normalizedCameraHoleWidthDp
    val holeHeightDp = settings.normalizedCameraHoleHeightDp
    val maxAlertWidthDp = (screenWidthDp - 16f).coerceAtLeast(90f)
    val widthDp = when {
        alert != null -> if (holeEnabled) {
            IslandDimens.alertWidthWithHole(alert.title, holeWidthDp, maxAlertWidthDp)
        } else {
            minOf(IslandDimens.alertWidth(alert.title), maxAlertWidthDp)
        }
        item != null -> IslandDimens.pillWidthFor(
            item = item,
            holeEnabled = holeEnabled,
            holeWidthDp = holeWidthDp,
            customWidthDp = settings.normalizedPillWidthDp,
            screenWidthDp = screenWidthDp,
        )
        else -> return null
    }
    val heightDp = IslandDimens.pillHeightFor(
        holeEnabled = holeEnabled,
        holeHeightDp = holeHeightDp,
        customHeightDp = settings.normalizedPillHeightDp,
    )
    return PreviewPillGeometry(widthDp, heightDp, IslandDimens.pillRadiusFor(heightDp))
}

/** The new per-pill customization panel opened from every Home icon bubble. */
@Composable
fun PillCustomizationPanel(
    target: IconEditTarget,
    settings: IslandSettings,
    onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!target.isValid) return
    val key = pillCustomKey(target.slot, target.tickSlot)
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.94f).dp
    var side by remember(key) { mutableStateOf(if (target.slot == null && target.tickSlot != null) PillSide.Right else PillSide.Left) }
    var tab by remember(key) { mutableStateOf(PanelTab.Content) }
    var replay by remember(key) { mutableIntStateOf(0) }
    var eventActive by remember(key) { mutableStateOf(false) }

    LaunchedEffect(replay) {
        if (replay > 0) {
            eventActive = true
            delay(1_900L)
            eventActive = false
        }
    }

    val customization = settings.pillCustomization(key)
    val sideStyle = customization.side(side)
    val spec = remember(key) { previewSpecFor(target) }
    val title = target.slot?.label ?: "Tic derecho"
    val subtitle = when {
        target.slot != null && target.tickSlot != null -> "Personaliza ambos lados de esta píldora."
        target.slot != null -> "Personaliza esta píldora: contenido, icono, color, estilo y entrada."
        target.tickSlot != null -> "Tic derecho solo para ${target.tickSlot.label}."
        else -> ""
    }
    val canResetAll = (target.slot != null && settings.isSlotCustomized(target.slot)) ||
        (target.tickSlot != null && settings.isTickCustomized(target.tickSlot)) || !customization.isDefault
    val canResetSide = !sideStyle.isDefault ||
        (side == PillSide.Left && target.slot != null && settings.isSlotCustomized(target.slot)) ||
        (side == PillSide.Right && target.tickSlot != null && settings.isTickCustomized(target.tickSlot))

    fun updateSide(transform: (PillSideStyle) -> PillSideStyle) {
        onUpdate { current ->
            current.withPillSide(key, side, transform(current.pillCustomization(key).side(side)))
        }
    }

    fun selectContactDisplay(display: MessageContactDisplay) {
        onUpdate { current -> current.withMessageContactDisplay(key, display) }
    }

    fun selectEntranceEffect(effect: EntranceEffect?) {
        onUpdate { current -> current.withPillEntranceEffect(key, effect) }
    }

    fun selectEntranceColor(color: IconColorOption) {
        onUpdate { current -> current.withPillEntranceColor(key, color) }
    }

    fun resetEntrance() {
        onUpdate { current -> current.resetPillEntrance(key) }
    }

    fun selectLeftGlyph(slot: IconSlot, optionId: String) {
        onUpdate { current ->
            // Selecting WhatsApp/Telegram's own icon clears the legacy generic override so the Home row
            // and the pill both return to the brand art; generic choices keep the legacy sync.
            val choices = if (isMessageBrandOptionId(optionId)) {
                current.iconChoices - slot
            } else {
                current.iconChoices + (slot to optionId)
            }
            current.copy(iconChoices = choices)
                .withPillSide(key, PillSide.Left) { it.copy(glyph = optionId) }
        }
    }

    fun selectLeftColor(slot: IconSlot, color: IconColorOption) {
        onUpdate { current ->
            current.copy(
                iconColors = if (color == IconColorOption.Auto) current.iconColors - slot else current.iconColors + (slot to color),
            ).withPillSide(key, PillSide.Left) { it.copy(color = color) }
        }
    }

    fun selectRightTickGlyph(tick: TickSlot, glyph: TickGlyph) {
        onUpdate { current ->
            current.withTickStyle(tick, current.tickStyleFor(tick).copy(glyph = glyph))
                .withPillSide(key, PillSide.Right) { it.copy(glyph = glyph.name) }
        }
    }

    fun selectRightTickColor(tick: TickSlot, color: IconColorOption) {
        onUpdate { current ->
            current.withTickStyle(tick, current.tickStyleFor(tick).copy(color = color))
                .withPillSide(key, PillSide.Right) { it.copy(color = color) }
        }
    }

    fun selectRightTickShape(tick: TickSlot, shape: PillIconShape) {
        onUpdate { current ->
            val tickShape = when (shape) {
                PillIconShape.Circle -> TickShape.Circle
                PillIconShape.RoundedSquare, PillIconShape.Soft -> TickShape.RoundedSquare
                PillIconShape.Square -> TickShape.Square
                PillIconShape.Diamond -> TickShape.Diamond
            }
            current.withTickStyle(tick, current.tickStyleFor(tick).copy(shape = tickShape))
                .withPillSide(key, PillSide.Right) { it.copy(shape = shape) }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .height(maxHeight),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // ---------------------------------------------------------------- header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar editor de icono",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            onUpdate { current ->
                                var next = current.resetPillCustomization(key)
                                target.slot?.let { next = next.resetSlot(it) }
                                target.tickSlot?.let { next = next.resetTick(it) }
                                next
                            }
                        },
                        enabled = canResetAll,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Restablecer",
                            tint = if (canResetAll) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        )
                    }
                }

                // ---------------------------------------------------------------- hero preview
                PillHeroPreview(
                    target = target,
                    settings = settings,
                    key = key,
                    customization = customization,
                    spec = spec,
                    side = side,
                    onSideChange = { picked ->
                        if (picked == PillSide.Left && target.slot == null) return@PillHeroPreview
                        side = picked
                    },
                    eventActive = eventActive,
                    replay = replay,
                    canResetSide = canResetSide,
                    onResetSide = {
                        onUpdate { current ->
                            var next = current.withPillSide(key, side, PillSideStyle())
                            if (side == PillSide.Left) target.slot?.let { next = next.resetSlot(it) }
                            if (side == PillSide.Right) target.tickSlot?.let { next = next.resetTick(it) }
                            next
                        }
                    },
                    modifier = Modifier.padding(horizontal = 14.dp).padding(top = 8.dp),
                )

                // ---------------------------------------------------------------- tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(top = 10.dp, bottom = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PanelTab.entries.forEach { item ->
                        PanelTabButton(
                            tab = item,
                            selected = tab == item,
                            onClick = { tab = item },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // ---------------------------------------------------------------- scrollable tab body
                Crossfade(
                    targetState = tab,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "pillCustomizationTab",
                ) { currentTab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (currentTab) {
                            PanelTab.Content -> PanelContentTab(
                                target = target,
                                side = side,
                                style = sideStyle,
                                contactDisplay = customization.contactDisplay,
                                showContactDisplay = target.slot == IconSlot.Message && messageBrandForTick(target.tickSlot) != null,
                                onSelectContactDisplay = { display -> selectContactDisplay(display) },
                                onUpdate = { transform -> updateSide(transform) },
                            )
                            PanelTab.Icon -> PanelIconTab(
                                target = target,
                                settings = settings,
                                side = side,
                                style = sideStyle,
                                onSelectLeftGlyph = { slot, id -> selectLeftGlyph(slot, id) },
                                onSelectTickGlyph = { tick, glyph -> selectRightTickGlyph(tick, glyph) },
                            )
                            PanelTab.Color -> PanelColorTab(
                                target = target,
                                settings = settings,
                                side = side,
                                style = sideStyle,
                                onSelectLeftColor = { slot, color -> selectLeftColor(slot, color) },
                                onSelectTickColor = { tick, color -> selectRightTickColor(tick, color) },
                                onSelectPlainColor = { color -> updateSide { it.copy(color = color) } },
                            )
                            PanelTab.Style -> PanelStyleTab(
                                target = target,
                                settings = settings,
                                side = side,
                                style = sideStyle,
                                onUpdate = { transform -> updateSide(transform) },
                                onSelectTickShape = { tick, shape -> selectRightTickShape(tick, shape) },
                            )
                            PanelTab.Entrance -> PanelEntranceTab(
                                globalEffect = settings.entranceEffect,
                                customization = customization,
                                onSelectEffect = { effect -> selectEntranceEffect(effect) },
                                onSelectColor = { color -> selectEntranceColor(color) },
                                onReset = { resetEntrance() },
                            )
                        }
                    }
                }

                // ---------------------------------------------------------------- footer
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 4.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { replay += 1 },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Mostrar evento", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.62f).height(46.dp),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Listo", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelTabButton(
    tab: PanelTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else Color.Transparent,
        label = "panelTabBg",
    )
    val content by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "panelTabFg",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(tab.icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        Text(
            text = tab.label,
            color = content,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------------------------------ hero

@Composable
private fun PillHeroPreview(
    target: IconEditTarget,
    settings: IslandSettings,
    key: String,
    customization: PillCustomization,
    spec: PillPreviewSpec,
    side: PillSide,
    onSideChange: (PillSide) -> Unit,
    eventActive: Boolean,
    replay: Int,
    canResetSide: Boolean,
    onResetSide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIslandPalette.current
    val pop = remember { Animatable(1f) }
    LaunchedEffect(replay) {
        if (replay > 0) {
            pop.snapTo(0.86f)
            pop.animateTo(1.04f, tween(150))
            pop.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 540f))
        }
    }
    val item = spec.item
    val alert = spec.alert
    // Per-pill entrance override (or the global Home choice) is shown around the sample alert / card
    // preview, right where the real overlay plays it when that pill enters the stage.
    val entranceEffect = settings.resolvedEntranceEffect(key)
    val entranceColor = settings.resolvedEntranceColor(key)
    val hasEntrance = entranceEffect != EntranceEffect.None
    // Phase 1 rows (messages, calls, charging) announce themselves with the compact pill; their old
    // secondary sample alert is no longer shown and the entrance plays on the compact preview instead.
    val showSampleAlert = alert != null && !target.isPhase1CompactOnly()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.primary.copy(alpha = 0.15f),
                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(24.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Vista previa en vivo",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier.size(6.dp).clip(CircleShape).background(IslandColors.Mint),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (side == PillSide.Left) "Editando lado izquierdo" else "Editando lado derecho",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(8.dp))

        if (item != null) {
            // Compact pill: the same content, hole, geometry, finish and charging ring as the real overlay,
            // shown at its true size between the left/right selectors.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SideSelectorButton(
                    side = PillSide.Left,
                    selected = side == PillSide.Left,
                    enabled = target.slot != null,
                    onClick = { onSideChange(PillSide.Left) },
                )
                LightPreviewPanel(
                    modifier = Modifier.weight(1f).height(96.dp),
                    spotlight = !showSampleAlert && hasEntrance,
                ) {
                    key(replay, side) {
                        RealPillPreview(
                            key = key,
                            customization = customization,
                            settings = settings,
                            item = item,
                            alert = null,
                            pop = pop.value,
                            entranceEffect = entranceEffect,
                            entranceColor = entranceColor,
                            replay = replay,
                            playEntrance = !showSampleAlert,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp),
                        )
                    }
                }
                SideSelectorButton(
                    side = PillSide.Right,
                    selected = side == PillSide.Right,
                    enabled = true,
                    onClick = { onSideChange(PillSide.Right) },
                )
            }
        } else {
            // Alert-only rows (full charge, low battery, lock, status pulses): true-size alert in the full
            // width panel; selectors sit right below it so the whole capsule and its wings stay visible.
            LightPreviewPanel(
                modifier = Modifier.fillMaxWidth().height(100.dp),
                highlighted = eventActive,
                spotlight = hasEntrance,
            ) {
                key(replay, side) {
                    RealPillPreview(
                        key = key,
                        customization = customization,
                        settings = settings,
                        item = null,
                        alert = alert ?: previewAlertForTick(TickSlot.FullCharge),
                        pop = pop.value,
                        entranceEffect = entranceEffect,
                        entranceColor = entranceColor,
                        replay = replay,
                        playEntrance = true,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                SideSelectorButton(
                    side = PillSide.Left,
                    selected = side == PillSide.Left,
                    enabled = target.slot != null,
                    onClick = { onSideChange(PillSide.Left) },
                )
                Spacer(Modifier.width(10.dp))
                SideSelectorButton(
                    side = PillSide.Right,
                    selected = side == PillSide.Right,
                    enabled = true,
                    onClick = { onSideChange(PillSide.Right) },
                )
            }
        }

        if (item != null && showSampleAlert && alert != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Aviso de ejemplo",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            LightPreviewPanel(
                modifier = Modifier.fillMaxWidth().height(96.dp),
                highlighted = eventActive,
                spotlight = hasEntrance,
            ) {
                key(replay, side) {
                    RealPillPreview(
                        key = key,
                        customization = customization,
                        settings = settings,
                        item = null,
                        alert = alert,
                        pop = pop.value,
                        entranceEffect = entranceEffect,
                        entranceColor = entranceColor,
                        replay = replay,
                        playEntrance = true,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 2.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Toca un lado para editar solo esa mitad.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(
                onClick = onResetSide,
                enabled = canResetSide,
                modifier = Modifier.height(28.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text("Restablecer lado", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** Light wallpaper-like backdrop so the black capsule (and the hole cutout) contrast clearly in the preview. */
@Composable
private fun LightPreviewPanel(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    /** Mini dark stage so the chosen entrance flourish pops while it plays around the capsule. */
    spotlight: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val border by animateColorAsState(
        targetValue = when {
            highlighted -> MaterialTheme.colorScheme.primary
            spotlight -> Color.White.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.55f)
        },
        label = "previewPanelBorder",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    if (spotlight) {
                        listOf(Color(0xFF2A3A70), Color(0xFF121A3A), Color(0xFF080B18))
                    } else {
                        listOf(Color(0xFFF2F6FD), Color(0xFFC4D3EA))
                    }
                )
            )
            .border(if (highlighted) 2.dp else 1.dp, border, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Renders exactly what the real overlay draws for this pill or alert: the same [IslandDimens] width/height,
 * hole-aware split wings ([IslandHolePillContent] / [IslandHoleAlertPillContent]), flat or Liquid Glass
 * finish, the green charging ring and a dark cutout where the physical camera sits. It is only scaled
 * down when the true capsule is wider than the preview panel (custom wide pills, long alert titles).
 */
@Composable
private fun RealPillPreview(
    key: String,
    customization: PillCustomization,
    settings: IslandSettings,
    item: IslandItem?,
    alert: IslandAlert?,
    pop: Float,
    entranceEffect: EntranceEffect,
    entranceColor: IconColorOption,
    replay: Int,
    playEntrance: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIslandPalette.current
    if (item is NotificationItem && item.avatarPhotoId == PREVIEW_CONTACT_PHOTO_ID) {
        remember { ensurePreviewContactPhoto() }
    }
    val previewAccent = alert?.let { Color(it.accent) } ?: itemEntranceAccent(item, palette.primary)
    // Same duration and draw-phase flourish as the real overlay, replayed when the effect/tint changes
    // and when "Mostrar evento" (replay) fires. Only the sample alert (or item-only pills) plays it.
    val entranceProgress = remember { Animatable(1f) }
    LaunchedEffect(replay, entranceEffect, entranceColor, playEntrance) {
        if (!playEntrance || entranceEffect == EntranceEffect.None) {
            entranceProgress.snapTo(1f)
            return@LaunchedEffect
        }
        entranceProgress.snapTo(0f)
        entranceProgress.animateTo(1f, tween(ENTRANCE_EFFECT_DURATION_MS, easing = LinearEasing))
    }
    // Grow the capsule to fit the sender's name exactly like the real overlay does for this pill.
    val shownItem = if (item is NotificationItem) {
        val display = settings.messageContactDisplayFor(messageContactKeyForBrand(item.brand))
        item.copy(
            pillShowsSenderName = display == MessageContactDisplay.Name,
            pillShowsCounter = display == MessageContactDisplay.Count,
        )
    } else item
    val holeEnabled = settings.cameraHoleActive
    val holeWidthDp = settings.normalizedCameraHoleWidthDp
    val holeHeightDp = settings.normalizedCameraHoleHeightDp
    val geometry = previewPillGeometry(
        settings = settings,
        item = shownItem,
        alert = alert,
        screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat(),
    ) ?: return
    val widthDp = geometry.widthDp
    val heightDp = geometry.heightDp
    val radiusDp = geometry.radiusDp
    val glass = settings.pillStyle == PillStyle.LiquidGlass
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val available = maxWidth.value
        val fit = if (available > 0f && widthDp > available) (available / widthDp).coerceAtLeast(0.5f) else 1f
        Canvas(Modifier.matchParentSize()) {
            val t = entranceProgress.value
            if (!playEntrance || entranceEffect == EntranceEffect.None || t <= 0f || t >= 1f) return@Canvas
            val scale = fit * pop
            val w = widthDp.dp.toPx() * scale
            val h = heightDp.dp.toPx() * scale
            val left = (size.width - w) / 2f
            val top = (size.height - h) / 2f
            val rect = Rect(left, top, left + w, top + h)
            val colors = entranceEffectColors(
                effect = entranceEffect,
                accent = previewAccent,
                primary = palette.primary,
                secondary = palette.secondary,
                tertiary = palette.tertiary,
                colorChoice = entranceColor,
            )
            drawEntranceEffect(
                effect = entranceEffect,
                t = t,
                rect = rect,
                radius = radiusDp.dp.toPx() * scale,
                accent = colors.accent,
                primary = colors.primary,
                secondary = colors.secondary,
                tertiary = colors.tertiary,
            )
        }
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = fit * pop
                    scaleY = fit * pop
                }
                .width(widthDp.dp)
                .height(heightDp.dp)
                .clip(RoundedCornerShape(radiusDp.dp)),
        ) {
            Canvas(Modifier.matchParentSize()) {
                val rect = Rect(0f, 0f, size.width, size.height)
                if (glass) {
                    drawLiquidGlassBase(rect, radiusDp.dp.toPx(), palette)
                    drawLiquidGlassOverlay(rect, radiusDp.dp.toPx(), 0f, palette)
                } else {
                    drawRect(Color.Black)
                }
            }
            PillCustomizationProvider(key = key, customization = customization) {
                if (alert != null) {
                    if (holeEnabled) {
                        IslandHoleAlertPillContent(alert = alert, holeWidthDp = holeWidthDp)
                    } else {
                        IslandAlertPillContent(alert = alert)
                    }
                } else if (shownItem != null) {
                    if (holeEnabled) {
                        IslandHolePillContent(item = shownItem, holeWidthDp = holeWidthDp)
                    } else {
                        IslandPillContent(item = shownItem)
                    }
                }
            }
            val charging = item as? ChargingItem
            if (charging != null && charging.isCharging) {
                ChargingRing(
                    progress = (charging.percent / 100f).coerceIn(0f, 1f),
                    radiusTravel = { 0f },
                    compactRadiusDp = radiusDp,
                    modifier = Modifier.matchParentSize(),
                )
            }
            if (holeEnabled) {
                // Simulated physical camera cutout: the real capsule leaves this centre gap empty.
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(holeWidthDp.dp, holeHeightDp.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF05070B)),
                )
            }
        }
    }
}

@Composable
private fun SideSelectorButton(
    side: PillSide,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        label = "sideButtonBg",
    )
    val foreground by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onPrimary
            enabled -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
        },
        label = "sideButtonFg",
    )
    val label = if (side == PillSide.Left) "Izq." else "Der."
    val arrow = if (side == PillSide.Left) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight
    Column(
        modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = if (side == PillSide.Left) "Lado izquierdo" else "Lado derecho"
                this.selected = selected
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(arrow, contentDescription = null, tint = foreground, modifier = Modifier.size(18.dp))
        Text(text = label, color = foreground, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ------------------------------------------------------------------------------------------------ tabs

@Composable
private fun PanelContentTab(
    target: IconEditTarget,
    side: PillSide,
    style: PillSideStyle,
    contactDisplay: MessageContactDisplay,
    showContactDisplay: Boolean,
    onSelectContactDisplay: (MessageContactDisplay) -> Unit,
    onUpdate: ((PillSideStyle) -> PillSideStyle) -> Unit,
) {
    val sideHint = when {
        side == PillSide.Left -> "Lado izquierdo · icono y color principal"
        target.tickSlot != null -> "Lado derecho · valor y tic del aviso"
        else -> "Lado derecho · valor de la píldora"
    }
    PanelInfoCard(
        icon = if (side == PillSide.Left) Icons.Rounded.AutoAwesome else Icons.Rounded.GraphicEq,
        title = if (side == PillSide.Left) "Lado izquierdo" else "Lado derecho",
        body = sideHint,
    )
    if (showContactDisplay) {
        SectionLabel("Contacto en la píldora")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MessageContactDisplay.entries.forEach { display ->
                val description = when (display) {
                    MessageContactDisplay.Count -> com.floatingisland.app.data.MessageCounter.sourceLabel(1)
                    MessageContactDisplay.Name -> "Nombre real"
                    MessageContactDisplay.Photo -> "Foto o inicial"
                }
                ChoiceTile(
                    title = display.label,
                    subtitle = description,
                    selected = contactDisplay == display,
                    onClick = { onSelectContactDisplay(display) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            text = "Sustituye el contador del lado derecho por el nombre o la foto de quien te escribe (si la notificación incluye foto; si no, muestra su inicial).",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
        )
    }
    SectionLabel("Variante de contenido")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        PillContentVariant.entries.forEach { variant ->
            val description = when (variant) {
                PillContentVariant.Original -> "Diseño base"
                PillContentVariant.Compact -> "Más discreto"
                PillContentVariant.Bold -> "Más visible"
            }
            ChoiceTile(
                title = variant.label,
                subtitle = description,
                selected = style.variant == variant,
                onClick = { onUpdate { it.copy(variant = variant) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
    SectionLabel("Animación")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        PillContentAnimation.entries.forEach { animation ->
            val (icon, description) = when (animation) {
                PillContentAnimation.Static -> Icons.Rounded.Pause to "Sin movimiento"
                PillContentAnimation.Pulse -> Icons.Rounded.GraphicEq to "Late suavemente"
                PillContentAnimation.Shimmer -> Icons.Rounded.AutoAwesome to "Barrido de luz"
            }
            ChoiceTile(
                title = animation.label,
                subtitle = description,
                icon = icon,
                selected = style.animation == animation,
                onClick = { onUpdate { it.copy(animation = animation) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
    SectionLabel("Velocidad de animación")
    val speeds = listOf(0.5f, 0.75f, 1f, 1.5f, 2f)
    val enabled = style.animation != PillContentAnimation.Static
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        speeds.forEach { speed ->
            val active = kotlin.math.abs(style.animationSpeed - speed) < 0.01f
            val label = when {
                speed == 0.5f -> "0,5×"
                speed == 0.75f -> "0,75×"
                speed == 1f -> "1×"
                speed == 1.5f -> "1,5×"
                else -> "2×"
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (active && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
                    )
                    .border(
                        width = if (active && enabled) 1.5.dp else 1.dp,
                        color = if (active && enabled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(enabled = enabled, role = Role.RadioButton) {
                        onUpdate { it.copy(animationSpeed = speed) }
                    }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = when {
                        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
                        active -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontSize = 11.5.sp,
                    fontWeight = if (active && enabled) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
    if (!enabled) {
        Text(
            text = "Elige Pulso o Brillo para activar la velocidad.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun PanelIconTab(
    target: IconEditTarget,
    settings: IslandSettings,
    side: PillSide,
    style: PillSideStyle,
    onSelectLeftGlyph: (IconSlot, String) -> Unit,
    onSelectTickGlyph: (TickSlot, TickGlyph) -> Unit,
) {
    val slot = target.slot
    val tick = target.tickSlot
    when {
        side == PillSide.Left && slot != null -> {
            // WhatsApp / Telegram message rows include their own app icon as the default choice, ahead
            // of the generic Message glyphs.
            val messageBrand = if (slot == IconSlot.Message) messageBrandForTick(target.tickSlot) else null
            val brandOption = messageBrand?.let { messageBrandOptionId(it) }
            val selected = if (messageBrand != null) {
                effectiveMessageOption(messageBrand)
            } else {
                style.glyph?.takeIf { id -> slot.options.any { it.id == id } } ?: settings.iconOptionId(slot)
            }
            val options = buildList {
                if (messageBrand != null && brandOption != null) {
                    add(
                        IconOption(
                            id = brandOption,
                            label = when (messageBrand) {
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
                            },
                        )
                    )
                }
                addAll(slot.options)
            }
            IdleWeatherHint(target = target, settings = settings, side = side)
            PanelInfoCard(
                icon = slotVectorFor(slot, if (isMessageBrandOptionId(selected)) IconSlot.Message.defaultOption else selected),
                title = slot.label,
                body = "Elige el dibujo del lado izquierdo. También se actualiza en Inicio.",
                brand = if (isMessageBrandOptionId(selected)) messageBrand else null,
            )
            SectionLabel("Icono")
            ChoiceCarousel {
                options.forEach { option ->
                    val isBrandOption = isMessageBrandOptionId(option.id) && messageBrand != null
                    FilterChip(
                        selected = selected == option.id,
                        onClick = { onSelectLeftGlyph(slot, option.id) },
                        label = { Text(option.label, fontSize = 12.sp) },
                        leadingIcon = {
                            if (isBrandOption && messageBrand != null) {
                                BrandGlyph(brand = messageBrand, size = 16.dp, contentDescription = null)
                            } else {
                                Icon(
                                    imageVector = slotVectorFor(slot, option.id),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        },
                    )
                }
            }
        }
        side == PillSide.Right && tick != null && tick.isPhase1CompactOnly() -> {
            PanelInfoCard(
                icon = Icons.Rounded.Info,
                title = "Sin tic en la píldora compacta",
                body = "Esta píldora muestra a la derecha el valor, el nombre o la foto; el tic ya no se usa en esta fila.",
            )
        }
        side == PillSide.Right && tick != null -> {
            val baseGlyph = settings.tickStyleFor(tick).glyph
            val selected = style.glyph?.let { name -> TickGlyph.entries.firstOrNull { it.name == name } } ?: baseGlyph
            PanelInfoCard(
                icon = tickGlyphVector(selected),
                title = "Tic del aviso",
                body = "Elige el dibujo del tic derecho para ${tick.label}.",
            )
            SectionLabel("Icono del tic")
            ChoiceCarousel {
                TickGlyph.entries.forEach { glyph ->
                    FilterChip(
                        selected = selected == glyph,
                        onClick = { onSelectTickGlyph(tick, glyph) },
                        label = { Text(glyph.label, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(tickGlyphVector(glyph), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                    )
                }
            }
        }
        side == PillSide.Right -> {
            PanelInfoCard(
                icon = Icons.Rounded.Tune,
                title = "Sin tic en el lado derecho",
                body = "Este lado solo muestra un valor; elige color, variante y animación.",
            )
        }
        else -> {
            PanelInfoCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "Sin icono en el lado izquierdo",
                body = "Este aviso no tiene icono propio; personaliza su tic en el lado derecho.",
            )
        }
    }
}

@Composable
private fun PanelColorTab(
    target: IconEditTarget,
    settings: IslandSettings,
    side: PillSide,
    style: PillSideStyle,
    onSelectLeftColor: (IconSlot, IconColorOption) -> Unit,
    onSelectTickColor: (TickSlot, IconColorOption) -> Unit,
    onSelectPlainColor: (IconColorOption) -> Unit,
) {
    val palette = LocalIslandPalette.current
    if (side == PillSide.Right && target.tickSlot.isPhase1CompactOnly()) {
        PanelInfoCard(
            icon = Icons.Rounded.Palette,
            title = "Sin color de tic en esta píldora",
            body = "El lado derecho muestra el valor, el nombre o la foto; el color del tic ya no se aplica aquí.",
        )
        return
    }
    val selected = style.color
    val previewColor = selected.argb?.let { Color(it) } ?: when {
        side == PillSide.Left && target.slot != null -> previewColor(target.slot, IconColorOption.Auto)
        else -> palette.primary
    }
    val autoText = when {
        side == PillSide.Left && target.slot != null -> "Automático usa el color de diseño de la píldora."
        side == PillSide.Right && target.tickSlot != null -> "Automático usa el color del tema para el tic."
        else -> "Automático usa el color de diseño del valor."
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(previewColor.copy(alpha = 0.22f))
                .border(1.5.dp, previewColor.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(previewColor))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (selected == IconColorOption.Auto) "Color automático" else "Color ${selected.label}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = autoText,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    SectionLabel("Color")
    ColorSwatchCarousel(
        selected = selected,
        onSelect = { option ->
            when {
                side == PillSide.Left && target.slot != null -> onSelectLeftColor(target.slot, option)
                side == PillSide.Right && target.tickSlot != null -> onSelectTickColor(target.tickSlot, option)
                else -> onSelectPlainColor(option)
            }
        },
    )
    Text(
        text = "El color se aplica al icono o al tic del lado seleccionado; el otro lado conserva el suyo.",
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
    )
}

@Composable
private fun PanelStyleTab(
    target: IconEditTarget,
    settings: IslandSettings,
    side: PillSide,
    style: PillSideStyle,
    onUpdate: ((PillSideStyle) -> PillSideStyle) -> Unit,
    onSelectTickShape: (TickSlot, PillIconShape) -> Unit,
) {
    val tick = target.tickSlot
    val tickHasChip = tick != null && !tick.isPhase1CompactOnly()
    val hasChip = side == PillSide.Left || tickHasChip
    if (!hasChip) {
        val phase1Tick = side == PillSide.Right && tick != null
        PanelInfoCard(
            icon = Icons.Rounded.Bolt,
            title = if (phase1Tick) "Sin tic en la píldora compacta" else "Estilo del icono",
            body = if (phase1Tick) {
                "Esta píldora muestra a la derecha el valor, el nombre o la foto; el relleno, la forma y el efecto del tic no se aplican."
            } else {
                "El relleno, la forma y el efecto se aplican al icono izquierdo y al tic del aviso. Este lado solo muestra un valor."
            },
        )
        return
    }
    IdleWeatherHint(target = target, settings = settings, side = side)
    val palette = LocalIslandPalette.current
    val slot = target.slot
    val messageBrand = if (side == PillSide.Left && slot == IconSlot.Message) messageBrandForTick(tick) else null
    val brandSelected = messageBrand != null && effectiveMessageOption(messageBrand) == messageBrandOptionId(messageBrand)
    val brandSample = if (brandSelected) messageBrand else null
    val accent = style.color.argb?.let { Color(it) } ?: when {
        brandSample != null -> brandTint(brandSample)
        side == PillSide.Left && slot != null -> previewColor(slot, IconColorOption.Auto)
        else -> palette.primary
    }
    val glyphVector: ImageVector = if (side == PillSide.Right && tick != null) {
        val base = settings.tickStyleFor(tick).glyph
        val selected = style.glyph?.let { name -> TickGlyph.entries.firstOrNull { it.name == name } } ?: base
        tickGlyphVector(selected)
    } else if (slot != null) {
        slotVectorFor(slot, style.glyph ?: settings.iconOptionId(slot))
    } else {
        Icons.Rounded.Check
    }
    val styleLabel = if (side == PillSide.Right) "tic" else "icono"

    SectionLabel("Relleno del $styleLabel")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        PillIconFill.entries.forEach { fill ->
            val description = when (fill) {
                PillIconFill.Toned -> "Fondo suave"
                PillIconFill.Filled -> "Fondo sólido"
                PillIconFill.Simple -> "Solo el dibujo"
            }
            val active = style.fill == fill
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
                    )
                    .border(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable(role = Role.RadioButton) { onUpdate { it.copy(fill = fill) } }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                IconFillSample(fill = fill, accent = accent, icon = glyphVector, brand = brandSample)
                Text(
                    text = fill.label,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                )
            }
        }
    }

    SectionLabel("Forma")
    ChoiceCarousel(spacing = 8.dp) {
        PillIconShape.entries.forEach { shape ->
            val active = style.shape == shape
            val description = when (shape) {
                PillIconShape.Circle -> "Círculo"
                PillIconShape.RoundedSquare -> "Cuadrado redondeado"
                PillIconShape.Square -> "Cuadrado"
                PillIconShape.Diamond -> "Rombo"
                PillIconShape.Soft -> "Suave"
            }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
                    )
                    .border(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable(role = Role.RadioButton) {
                        onUpdate { it.copy(shape = shape) }
                        if (side == PillSide.Right && tick != null) onSelectTickShape(tick, shape)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ShapeSample(shape = shape, color = accent, size = 22.dp)
                Text(
                    text = description,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontSize = 10.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }

    SectionLabel("Efecto")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        PillIconEffect.entries.forEach { effect ->
            val label = when (effect) {
                PillIconEffect.None -> "Ninguno"
                PillIconEffect.Glow -> "Resplandor"
                PillIconEffect.Halo -> "Halo"
                PillIconEffect.Shadow -> "Sombra"
            }
            val description = when (effect) {
                PillIconEffect.None -> "Limpio"
                PillIconEffect.Glow -> "Luz de color"
                PillIconEffect.Halo -> "Aro suave"
                PillIconEffect.Shadow -> "Profundidad"
            }
            val active = style.effect == effect
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
                    )
                    .border(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable(role = Role.RadioButton) { onUpdate { it.copy(effect = effect) } }
                    .padding(vertical = 10.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EffectSample(effect = effect, accent = accent, icon = glyphVector, brand = brandSample)
                Text(
                    text = label,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PanelEntranceTab(
    globalEffect: EntranceEffect,
    customization: PillCustomization,
    onSelectEffect: (EntranceEffect?) -> Unit,
    onSelectColor: (IconColorOption) -> Unit,
    onReset: () -> Unit,
) {
    val selectedEffect = customization.entranceEffect
    val resolved = selectedEffect ?: globalEffect
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    fun tr(text: String): String = L10n.translate(context, language, text)
    PanelInfoCard(
        icon = Icons.Rounded.Celebration,
        title = "Animación de entrada",
        body = "Elige el efecto que rodea a esta píldora al entrar un aviso o abrir su tarjeta. Se guarda solo para esta píldora.",
    )
    SectionLabel("Efecto")
    ChoiceCarousel {
        FilterChip(
            selected = selectedEffect == null,
            onClick = { onSelectEffect(null) },
            label = { Text("Global", fontSize = 12.sp) },
        )
        EntranceEffect.entries.forEach { effect ->
            FilterChip(
                selected = selectedEffect == effect,
                onClick = { onSelectEffect(effect) },
                label = { Text(effect.label, fontSize = 12.sp) },
            )
        }
    }
    Text(
        text = if (selectedEffect == null) {
            tr("Global usa «{0}»: {1}")
                .replace("{0}", tr(globalEffect.label))
                .replace("{1}", tr(entranceEffectDescription(globalEffect)))
        } else {
            tr(entranceEffectDescription(resolved))
        },
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
    )
    when {
        resolved == EntranceEffect.Vice -> PanelInfoCard(
            icon = Icons.Rounded.Palette,
            title = "Colores fijos de Vice City",
            body = "Vice City conserva su paleta rosa, cian y naranja; no admite otro color.",
        )
        resolved == EntranceEffect.None -> Text(
            text = "Elige un efecto distinto de Ninguna para poder elegir el color de la animación.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
        )
        else -> {
            SectionLabel("Color de la animación")
            ColorSwatchCarousel(
                selected = customization.entranceColor,
                onSelect = onSelectColor,
            )
            Text(
                text = if (customization.entranceColor == IconColorOption.Auto) {
                    tr("Automático usa el color del aviso o del tema para toda la animación.")
                } else {
                    tr("Color {0}: tiñe toda la animación de entrada; los brillos blancos se mantienen.")
                        .replace("{0}", tr(customization.entranceColor.label))
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
        }
    }
    if (selectedEffect != null || customization.entranceColor != IconColorOption.Auto) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = onReset,
                modifier = Modifier.height(30.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text("Restablecer entrada", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** Shared Auto + 15-colour swatch carousel used by the Color and Entrada tabs. */
@Composable
private fun ColorSwatchCarousel(
    selected: IconColorOption,
    onSelect: (IconColorOption) -> Unit,
) {
    val palette = LocalIslandPalette.current
    ChoiceCarousel(spacing = 8.dp) {
        IconColorOption.entries.forEach { option ->
            val active = option == selected
            val fill: Brush = if (option == IconColorOption.Auto) {
                Brush.sweepGradient(listOf(palette.primary, IslandColors.Sky, IslandColors.Violet, palette.primary))
            } else {
                SolidColor(Color(option.argb ?: 0xFFFFFFFF))
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .border(
                        width = if (active) 2.5.dp else 1.dp,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.22f),
                        shape = CircleShape,
                    )
                    .semantics {
                        contentDescription = if (option == IconColorOption.Auto) "Automático" else "Color ${option.label}"
                        this.selected = active
                    }
                    .clickable(role = Role.RadioButton) { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    option == IconColorOption.Auto -> Text(
                        text = "A",
                        color = Color(0xFF0B0D12),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                    )
                    active -> Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF0B0D12),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ pieces

/** Explains when the resting pill has no weather glyph to paint with the IdleWeather customization. */
@Composable
private fun IdleWeatherHint(target: IconEditTarget, settings: IslandSettings, side: PillSide) {
    if (side != PillSide.Left || target.slot != IconSlot.IdleWeather) return
    if (settings.pillWeatherEnabled && settings.idleWidget != IdleWidgetStyle.Clock) return
    PanelInfoCard(
        icon = Icons.Rounded.Info,
        title = "Icono del tiempo en reposo",
        body = "Se muestra cuando el widget en reposo usa Tiempo o Reloj + tiempo con una lectura real del tiempo.",
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun PanelInfoCard(icon: ImageVector, title: String, body: String, brand: ChatBrand? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            if (brand != null) {
                BrandGlyph(brand = brand, size = 20.dp, contentDescription = null)
            } else {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChoiceTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = title,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Text(
            text = subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 9.5.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun IconFillSample(fill: PillIconFill, accent: Color, icon: ImageVector, brand: ChatBrand? = null) {
    val container: Color
    val tint: Color
    when (fill) {
        PillIconFill.Toned -> {
            container = accent.copy(alpha = 0.24f)
            tint = accent
        }
        PillIconFill.Filled -> {
            container = accent
            tint = Color(0xFF0B0D12)
        }
        PillIconFill.Simple -> {
            container = Color.Transparent
            tint = accent
        }
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        if (brand != null) {
            BrandGlyph(brand = brand, size = 18.dp, tint = if (fill == PillIconFill.Filled) Color.White else accent, contentDescription = null)
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ShapeSample(shape: PillIconShape, color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val paint = color
        when (shape) {
            PillIconShape.Circle -> drawCircle(paint)
            PillIconShape.RoundedSquare -> drawRoundRect(
                color = paint,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.08f, h * 0.08f),
                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.84f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.26f, h * 0.26f),
            )
            PillIconShape.Square -> drawRoundRect(
                color = paint,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.10f, h * 0.10f),
                size = androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.80f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f, h * 0.10f),
            )
            PillIconShape.Diamond -> {
                val path = Path().apply {
                    moveTo(w / 2f, h * 0.04f)
                    lineTo(w * 0.96f, h / 2f)
                    lineTo(w / 2f, h * 0.96f)
                    lineTo(w * 0.04f, h / 2f)
                    close()
                }
                drawPath(path, paint)
            }
            PillIconShape.Soft -> drawRoundRect(
                color = paint,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.08f, h * 0.08f),
                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.84f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.38f, h * 0.24f),
            )
        }
    }
}

@Composable
private fun EffectSample(effect: PillIconEffect, accent: Color, icon: ImageVector, brand: ChatBrand? = null) {
    val palette = LocalIslandPalette.current
    Box(
        modifier = Modifier.size(34.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (effect) {
            PillIconEffect.Glow -> Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.65f), accent.copy(alpha = 0.0f)),
                        )
                    ),
            )
            PillIconEffect.Halo -> Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, accent.copy(alpha = 0.65f), CircleShape),
            )
            PillIconEffect.Shadow -> Box(
                Modifier
                    .size(22.dp)
                    .graphicsLayer { translationY = 4.dp.toPx() }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
            )
            PillIconEffect.None -> Unit
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (effect == PillIconEffect.None) palette.primary.copy(alpha = 0.0f) else accent.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            if (brand != null) {
                BrandGlyph(brand = brand, size = 13.dp, tint = accent, contentDescription = null)
            } else {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            }
        }
    }
}
