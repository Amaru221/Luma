package com.floatingisland.app.ui.island

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Battery1Bar
import androidx.compose.material.icons.rounded.Battery2Bar
import androidx.compose.material.icons.rounded.Battery3Bar
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth as BluetoothIcon
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BluetoothDrive
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturb
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.EnergySavingsLeaf
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones as HeadphonesIcon
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyOff
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneEnabled
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SavedSearch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search as SearchIcon
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularAlt2Bar
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.UsbOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeMute
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.VpnKeyOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi as WifiIcon
import androidx.compose.material.icons.rounded.Wifi1Bar
import androidx.compose.material.icons.rounded.Wifi2Bar
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WifiTetheringOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.TickGlyph
import com.floatingisland.app.data.iconColorOption
import com.floatingisland.app.data.iconOptionId
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.IslandAlert

/**
 * Maps every [IconSlot] + persisted option id to the Material glyph that is actually drawn. Pure
 * (non-composable) so previews, pickers and the pills all resolve the exact same vector. [off] picks
 * the disconnected/disabled variant of state icons (Wi‑Fi off, Bluetooth off, lock open…).
 */
internal fun slotVectorFor(slot: IconSlot, optionId: String, off: Boolean = false): ImageVector {
    val id = slot.option(optionId).id
    return when (slot) {
        IconSlot.Charging -> when (id) {
            "electric" -> Icons.Rounded.ElectricBolt
            "flash" -> Icons.Rounded.FlashOn
            "battery" -> Icons.Rounded.BatteryChargingFull
            "station" -> Icons.Rounded.EvStation
            else -> Icons.Rounded.Bolt
        }
        IconSlot.LowBattery -> when (id) {
            "battery_1" -> Icons.Rounded.Battery1Bar
            "battery_2" -> Icons.Rounded.Battery2Bar
            "battery_3" -> Icons.Rounded.Battery3Bar
            else -> Icons.Rounded.BatteryAlert
        }
        IconSlot.Flashlight -> when (id) {
            "highlight" -> Icons.Rounded.Highlight
            "lightbulb" -> Icons.Rounded.Lightbulb
            "sun" -> Icons.Rounded.WbSunny
            "flash" -> Icons.Rounded.FlashOn
            else -> Icons.Rounded.FlashlightOn
        }
        IconSlot.Volume -> when (id) {
            "equalizer" -> Icons.Rounded.GraphicEq
            "speaker" -> Icons.Rounded.Speaker
            "headphones" -> Icons.Rounded.HeadphonesIcon
            "campaign" -> Icons.Rounded.Campaign
            else -> Icons.Rounded.VolumeUp
        }
        IconSlot.Timer -> when (id) {
            "hourglass" -> Icons.Rounded.HourglassBottom
            "alarm" -> Icons.Rounded.Alarm
            "schedule" -> Icons.Rounded.Schedule
            "avtimer" -> Icons.Rounded.AvTimer
            else -> Icons.Rounded.Timer
        }
        IconSlot.Recording -> when (id) {
            "record" -> Icons.Rounded.FiberManualRecord
            "mic" -> Icons.Rounded.Mic
            "radio" -> Icons.Rounded.RadioButtonChecked
            "video" -> Icons.Rounded.Videocam
            else -> Icons.Rounded.FiberManualRecord
        }
        IconSlot.Transfer -> when (id) {
            "file_download" -> Icons.Rounded.FileDownload
            "cloud_download" -> Icons.Rounded.CloudDownload
            "arrow_down" -> Icons.Rounded.ArrowDownward
            else -> Icons.Rounded.Download
        }
        IconSlot.Navigation -> when (id) {
            "turn_left" -> Icons.Rounded.TurnLeft
            "straight" -> Icons.Rounded.Straight
            "fork_right" -> Icons.Rounded.ForkRight
            "near_me" -> Icons.Rounded.NearMe
            "navigation" -> Icons.Rounded.Navigation
            else -> Icons.Rounded.TurnRight
        }
        IconSlot.Barcode -> when (id) {
            "qr_code" -> Icons.Rounded.QrCode
            "scanner" -> Icons.Rounded.QrCodeScanner
            "doc_scanner" -> Icons.Rounded.DocumentScanner
            else -> Icons.Rounded.QrCode2
        }
        IconSlot.Notes -> when (id) {
            "list" -> Icons.Rounded.FormatListBulleted
            "notes" -> Icons.Rounded.Notes
            "task" -> Icons.Rounded.TaskAlt
            "sticky" -> Icons.Rounded.StickyNote2
            else -> Icons.Rounded.Checklist
        }
        IconSlot.Search -> when (id) {
            "travel" -> Icons.Rounded.TravelExplore
            "manage" -> Icons.Rounded.ManageSearch
            "saved" -> Icons.Rounded.SavedSearch
            else -> Icons.Rounded.SearchIcon
        }
        IconSlot.IdleWeather -> when (id) {
            "light" -> Icons.Rounded.LightMode
            "cloud" -> Icons.Rounded.Cloud
            "thermostat" -> Icons.Rounded.Thermostat
            "night" -> Icons.Rounded.NightlightRound
            else -> Icons.Rounded.WbSunny
        }
        IconSlot.Message -> when (id) {
            "notifications" -> Icons.Rounded.Notifications
            "sms" -> Icons.Rounded.Sms
            "mail" -> Icons.Rounded.Mail
            "forum" -> Icons.Rounded.Forum
            else -> Icons.Rounded.ChatBubble
        }
        IconSlot.Call -> when (id) {
            "phone_in_talk" -> Icons.Rounded.PhoneInTalk
            "phone_enabled" -> Icons.Rounded.PhoneEnabled
            "ring_volume" -> Icons.Rounded.RingVolume
            "support" -> Icons.Rounded.SupportAgent
            else -> Icons.Rounded.Call
        }
        IconSlot.Tailscale -> when (id) {
            "lock" -> if (off) Icons.Rounded.LockOpen else Icons.Rounded.Lock
            "shield" -> Icons.Rounded.Shield
            "vpn_key" -> if (off) Icons.Rounded.VpnKeyOff else Icons.Rounded.VpnKey
            "key" -> if (off) Icons.Rounded.KeyOff else Icons.Rounded.Key
            else -> if (off) Icons.Rounded.LockOpen else Icons.Rounded.Lock
        }
        IconSlot.LockPulse -> when (id) {
            "lock" -> if (off) Icons.Rounded.LockOpen else Icons.Rounded.Lock
            "shield" -> if (off) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield
            "vpn_key" -> if (off) Icons.Rounded.VpnKeyOff else Icons.Rounded.VpnKey
            "key" -> if (off) Icons.Rounded.KeyOff else Icons.Rounded.Key
            else -> if (off) Icons.Rounded.LockOpen else Icons.Rounded.Lock
        }
        IconSlot.Wifi -> if (off) Icons.Rounded.WifiOff else when (id) {
            "wifi_1" -> Icons.Rounded.Wifi1Bar
            "wifi_2" -> Icons.Rounded.Wifi2Bar
            "tethering" -> Icons.Rounded.WifiTethering
            else -> Icons.Rounded.WifiIcon
        }
        IconSlot.Bluetooth -> if (off) Icons.Rounded.BluetoothDisabled else when (id) {
            "connected" -> Icons.Rounded.BluetoothConnected
            "searching" -> Icons.Rounded.BluetoothSearching
            "audio" -> Icons.Rounded.BluetoothAudio
            "drive" -> Icons.Rounded.BluetoothDrive
            else -> Icons.Rounded.BluetoothIcon
        }
        IconSlot.Headphones -> if (off) Icons.Rounded.HeadsetOff else when (id) {
            "headset" -> Icons.Rounded.Headset
            "hearing" -> Icons.Rounded.Hearing
            "audio" -> Icons.Rounded.Audiotrack
            "speaker" -> Icons.Rounded.Speaker
            else -> Icons.Rounded.HeadphonesIcon
        }
        IconSlot.Airplane -> if (off) Icons.Rounded.AirplanemodeInactive else when (id) {
            "flight" -> Icons.Rounded.Flight
            "takeoff" -> Icons.Rounded.FlightTakeoff
            "landing" -> Icons.Rounded.FlightLand
            else -> Icons.Rounded.AirplanemodeActive
        }
        IconSlot.Dnd -> if (off) Icons.Rounded.DoNotDisturbOff else when (id) {
            "dnd" -> Icons.Rounded.DoNotDisturb
            "night" -> Icons.Rounded.NightlightRound
            "bedtime" -> Icons.Rounded.Bedtime
            "dark" -> Icons.Rounded.DarkMode
            else -> Icons.Rounded.DoNotDisturbOn
        }
        IconSlot.Location -> if (off) Icons.Rounded.LocationOff else when (id) {
            "location" -> Icons.Rounded.LocationOn
            "place" -> Icons.Rounded.Place
            "near_me" -> Icons.Rounded.NearMe
            "explore" -> Icons.Rounded.Explore
            else -> Icons.Rounded.MyLocation
        }
        IconSlot.Usb -> if (off) Icons.Rounded.UsbOff else when (id) {
            "cable" -> Icons.Rounded.Cable
            else -> Icons.Rounded.Usb
        }
        IconSlot.Hotspot -> if (off) Icons.Rounded.WifiTetheringOff else when (id) {
            "router" -> Icons.Rounded.Router
            else -> Icons.Rounded.WifiTethering
        }
        IconSlot.Nfc -> when (id) {
            "contactless" -> Icons.Rounded.Contactless
            else -> Icons.Rounded.Nfc
        }
        IconSlot.PowerSave -> when (id) {
            "leaf" -> Icons.Rounded.EnergySavingsLeaf
            else -> Icons.Rounded.BatterySaver
        }
        IconSlot.Silent -> when (id) {
            "off" -> Icons.Rounded.VolumeOff
            "bell_off" -> Icons.Rounded.NotificationsOff
            else -> Icons.Rounded.VolumeMute
        }
        IconSlot.Vibrate -> when (id) {
            "phone" -> Icons.Rounded.PhoneAndroid
            "ringing" -> Icons.Rounded.NotificationsActive
            else -> Icons.Rounded.Vibration
        }
        IconSlot.MobileData -> if (off) Icons.Rounded.SignalCellularOff else when (id) {
            "full" -> Icons.Rounded.SignalCellular4Bar
            "cell" -> Icons.Rounded.NetworkCell
            "alt2" -> Icons.Rounded.SignalCellularAlt2Bar
            else -> Icons.Rounded.SignalCellularAlt
        }
    }
}

/** Vector of the right-hand tick glyph (used by the animated tick and the picker previews). */
internal fun tickGlyphVector(glyph: TickGlyph): ImageVector = when (glyph) {
    TickGlyph.Check -> Icons.Rounded.Check
    TickGlyph.Alert -> Icons.Rounded.ReportProblem
    TickGlyph.Exclamation -> Icons.Rounded.PriorityHigh
    TickGlyph.Cross -> Icons.Rounded.Close
    TickGlyph.Sparkle -> Icons.Rounded.AutoAwesome
    TickGlyph.Star -> Icons.Rounded.Star
    TickGlyph.Heart -> Icons.Rounded.Favorite
    TickGlyph.Bolt -> Icons.Rounded.Bolt
    TickGlyph.Bell -> Icons.Rounded.Notifications
    TickGlyph.DoubleCheck -> Icons.Rounded.DoneAll
    TickGlyph.ThumbUp -> Icons.Rounded.ThumbUp
}

/** Slot that styles a given alert pulse glyph, or null for generic glyphs (info, plain check…). */
internal fun alertSlot(icon: AlertIcon): IconSlot? = when (icon) {
    AlertIcon.Bolt -> IconSlot.Charging
    AlertIcon.BatteryLow -> IconSlot.LowBattery
    AlertIcon.Volume -> IconSlot.Volume
    AlertIcon.Timer -> IconSlot.Timer
    AlertIcon.Message -> IconSlot.Message
    AlertIcon.Phone -> IconSlot.Call
    AlertIcon.Lock, AlertIcon.Unlock -> IconSlot.LockPulse
    AlertIcon.Wifi, AlertIcon.WifiOff -> IconSlot.Wifi
    AlertIcon.Headphones, AlertIcon.HeadphonesOff -> IconSlot.Headphones
    AlertIcon.Bluetooth, AlertIcon.BluetoothOff -> IconSlot.Bluetooth
    AlertIcon.Airplane, AlertIcon.AirplaneOff -> IconSlot.Airplane
    AlertIcon.Dnd, AlertIcon.DndOff -> IconSlot.Dnd
    AlertIcon.Location, AlertIcon.LocationOff -> IconSlot.Location
    AlertIcon.Usb, AlertIcon.UsbOff -> IconSlot.Usb
    AlertIcon.Hotspot, AlertIcon.HotspotOff -> IconSlot.Hotspot
    AlertIcon.Nfc, AlertIcon.NfcOff -> IconSlot.Nfc
    AlertIcon.PowerSave, AlertIcon.PowerSaveOff -> IconSlot.PowerSave
    AlertIcon.Silent -> IconSlot.Silent
    AlertIcon.Vibrate -> IconSlot.Vibrate
    AlertIcon.MobileData, AlertIcon.MobileDataOff -> IconSlot.MobileData
    AlertIcon.Check, AlertIcon.Info, AlertIcon.BatteryFull -> null
}

/** True for the "off / disconnected" half of a status pulse pair. */
internal fun alertIconOff(icon: AlertIcon): Boolean = when (icon) {
    AlertIcon.WifiOff, AlertIcon.HeadphonesOff, AlertIcon.BluetoothOff, AlertIcon.AirplaneOff,
    AlertIcon.DndOff, AlertIcon.LocationOff, AlertIcon.UsbOff, AlertIcon.HotspotOff,
    AlertIcon.NfcOff, AlertIcon.PowerSaveOff, AlertIcon.MobileDataOff, AlertIcon.Unlock,
    -> true
    else -> false
}

/**
 * Tick glyph shown for [alert]: off/disconnected status pulses swap the default check for an X so the
 * right side mirrors the crossed-out glyph on the left. Any explicit glyph choice (or a custom shape /
 * colour that keeps the default check) still applies, so the tick stays customizable as before.
 */
internal fun alertTickGlyph(alert: IslandAlert, look: EffectiveTickLook): TickGlyph =
    if (alert.status && !alert.active && look.glyph == TickGlyph.Check) TickGlyph.Cross else look.glyph

/** Colour override for [slot], or null when the slot keeps its designed colour. */
@Composable
internal fun slotColorOverride(slot: IconSlot): Color? =
    LocalIslandSettings.current.iconColorOption(slot).argb?.let { Color(it) }

/** Resolved glyph for [slot] with the current settings (custom option + off/on variant). */
@Composable
internal fun slotVector(slot: IconSlot, off: Boolean = false): ImageVector =
    slotVectorFor(slot, LocalIslandSettings.current.iconOptionId(slot), off)

/** Bare icon (no chip) whose glyph and colour follow the user's customization for [slot]. */
@Composable
internal fun SlotIcon(
    slot: IconSlot,
    defaultTint: Color,
    modifier: Modifier = Modifier,
    off: Boolean = false,
    tintOverride: Color? = null,
    /** Size of the chip when the left side selects a fill/shape/effect (bare glyph otherwise). */
    bubbleSize: Dp = 22.dp,
    iconSize: Dp = 13.dp,
    /** Solid accent used by Filled/Simple when the designed treatment is a bare translucent glyph. */
    defaultAccent: Color? = null,
) {
    val leftStyle = LocalPillLeftStyle.current
    val look = effectiveSlotLook(
        slot = slot,
        defaultTint = defaultTint,
        defaultContainer = (defaultAccent ?: defaultTint).copy(alpha = 0.24f),
        defaultGradient = null,
        off = off,
        allowColorOverride = tintOverride == null,
        defaultAccent = defaultAccent,
    )
    // Designed pills such as Charging or Idle weather draw a bare glyph by default (goldens unchanged).
    // As soon as the panel chooses Filled/Simple or a non-circle shape/effect, paint the same chip as the
    // rest of the pills so those controls visibly work on them too.
    if (tintOverride == null && leftStyleHasChip()) {
        IconBubble(
            icon = slotVectorFor(slot, look.optionId, off),
            tint = look.tint,
            container = look.container,
            size = bubbleSize,
            iconSize = iconSize,
            gradient = look.gradient,
            fillOverride = look.fill,
            shapeOverride = look.shape,
            effectOverride = look.effect,
            animationOverride = look.animation,
            animationSpeedOverride = look.animationSpeed,
            variantOverride = look.variant,
        )
        return
    }
    Icon(
        imageVector = slotVectorFor(slot, look.optionId, off),
        contentDescription = null,
        tint = if (tintOverride != null) tintOverride else look.tint,
        modifier = modifier
            .then(if (leftStyle != null) Modifier.pillVariant(leftStyle.variant) else Modifier)
            .then(
                if (leftStyle != null && leftStyle.animation != com.floatingisland.app.data.PillContentAnimation.Static) {
                    Modifier.pillContentAnimation(leftStyle.animation, leftStyle.animationSpeed)
                } else Modifier
            ),
    )
}

/**
 * Chip bubble whose glyph and colours follow the user's customization for [slot]. Without an override
 * it draws exactly the designed defaults passed by the caller (including the gradient when there is one);
 * with a colour override the glyph takes the chosen colour over a soft tinted chip.
 */
@Composable
internal fun SlotIconBubble(
    slot: IconSlot,
    defaultTint: Color,
    defaultContainer: Color,
    defaultGradient: Brush? = null,
    size: Dp = 22.dp,
    iconSize: Dp = 13.dp,
    off: Boolean = false,
    /** Forces a specific glyph (muted VolumeOff, completed Check, call video glyph…) if not null. */
    vector: ImageVector? = null,
    /** When false the colour override is ignored (e.g. brand-locked glyphs). */
    allowColorOverride: Boolean = true,
    /** Solid accent used by Filled/Simple when the designed chip is translucent or gradient-based. */
    defaultAccent: Color? = null,
) {
    val look = effectiveSlotLook(
        slot = slot,
        defaultTint = defaultTint,
        defaultContainer = defaultContainer,
        defaultGradient = defaultGradient,
        off = off,
        allowColorOverride = allowColorOverride,
        defaultAccent = defaultAccent,
    )
    val glyph = vector ?: slotVectorFor(slot, look.optionId, off)
    IconBubble(
        icon = glyph,
        tint = look.tint,
        container = look.container,
        size = size,
        iconSize = iconSize,
        gradient = look.gradient,
        fillOverride = look.fill,
        shapeOverride = look.shape,
        effectOverride = look.effect,
        animationOverride = look.animation,
        animationSpeedOverride = look.animationSpeed,
        variantOverride = look.variant,
    )
}

/** Hex string used by tests/debug labels. */
internal fun IconColorOption.hex(): String? = argb?.let { String.format("#%06X", it and 0xFFFFFF) }
