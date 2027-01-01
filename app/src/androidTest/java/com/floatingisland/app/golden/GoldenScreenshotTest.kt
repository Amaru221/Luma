package com.floatingisland.app.golden

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.floatingisland.app.data.IconColorOption
import com.floatingisland.app.data.IconSlot
import com.floatingisland.app.data.IdleWidgetStyle
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.MessageContactDisplay
import com.floatingisland.app.data.PillContentVariant
import com.floatingisland.app.data.PillCustomization
import com.floatingisland.app.data.PillIconEffect
import com.floatingisland.app.data.PillIconFill
import com.floatingisland.app.data.PillIconShape
import com.floatingisland.app.data.PillSideStyle
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.TickGlyph
import com.floatingisland.app.data.TickStyle
import com.floatingisland.app.data.TickShape
import com.floatingisland.app.data.pillCustomKey
import com.floatingisland.app.ui.island.ChargingRing
import com.floatingisland.app.ui.island.drawLiquidGlassBase
import com.floatingisland.app.ui.island.drawLiquidGlassOverlay
import com.floatingisland.app.ui.island.IslandAlertPillContent
import com.floatingisland.app.ui.island.IslandCallbacks
import com.floatingisland.app.ui.island.IslandCardContent
import com.floatingisland.app.ui.island.LocalTailscaleLoadingPhase
import com.floatingisland.app.ui.island.IslandHoleAlertPillContent
import com.floatingisland.app.ui.island.IslandHolePillContent
import com.floatingisland.app.ui.island.IslandPillContent
import com.floatingisland.app.ui.island.PillCustomizationProvider
import com.floatingisland.app.ui.island.alertPillCustomKey
import com.floatingisland.app.ui.theme.IslandPalette
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.app.i18n.LocalAppLanguage
import com.floatingisland.app.ui.theme.LocalIslandSettings
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TailscaleTransition
import com.floatingisland.core.model.TickSlot
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.motion.IslandDimens
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs

/**
 * Golden screenshot tests rendered on device with Compose ui-test. Only deterministic (non-infinite-
 * animation) states are included: paused music, flashlight off, paused timer/transfer, static pills and
 * cards. Goldens live in `app/src/androidTest/assets/goldens/NAME.png` (packaged in the test APK) and
 * normal runs compare each capture against them (mean abs diff <= 2.5/255).
 *
 * Re-record (AGP uninstalls the app after `connectedDebugAndroidTest`, so run the instrumentation
 * directly and pull the PNGs before uninstalling):
 *   gradlew :app:assembleDebug :app:assembleDebugAndroidTest
 *   adb install -r app/build/outputs/apk/debug/app-debug.apk
 *   adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
 *   adb shell am instrument -w -e recordGoldens true com.floatingisland.app.test/androidx.test.runner.AndroidJUnitRunner
 *   adb pull /sdcard/Android/data/com.floatingisland.app/files/goldens/. app/src/androidTest/assets/goldens/
 *   gradlew :app:connectedDebugAndroidTest   # rebuilds the test APK with the new assets and verifies
 */
@RunWith(AndroidJUnit4::class)
class GoldenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val record: Boolean
        get() = InstrumentationRegistry.getArguments().getString("recordGoldens") == "true"

    private val targetContext get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val testContext get() = InstrumentationRegistry.getInstrumentation().context

    private data class GoldenCase(
        val name: String,
        val widthDp: Float,
        val heightDp: Float,
        val roundedDp: Float,
        val settings: IslandSettings = IslandSettings(dynamicColor = false, autoCollapseEnabled = false),
        val background: Color = Color(0xFF050609),
        val content: @Composable () -> Unit,
    )

    private val musicPaused = MusicItem(
        title = "Midnight Drive",
        artist = "Lumen",
        album = "Neon Nights",
        positionMs = 84_000L,
        durationMs = 236_000L,
        isPlaying = false,
        accent = 0xFFFFB27D,
        accentSecondary = 0xFFB0446B,
    )
    private val charging = ChargingItem(percent = 76, isCharging = true, watts = 24.0f, volts = 4.12f, tempC = 31.5f, minutesToFull = 45)
    private val notification = NotificationItem(
        appLabel = "Messages",
        sender = "Cat",
        message = "Hello, where is my food?",
        timeLabel = "ahora",
        accent = 0xFF7FD8A4,
        avatarText = "C",
        unreadCount = 1,
    )
    private val defaultSettings = IslandSettings(dynamicColor = false, autoCollapseEnabled = false)

    /** Per-pill customization panel look: left filled diamond + right filled tick, static for determinism. */
    private val panelCustomSettings = defaultSettings.copy(
        pillCustomizations = mapOf(
            pillCustomKey(IconSlot.Charging, TickSlot.Charging) to PillCustomization(
                left = PillSideStyle(
                    glyph = "station",
                    color = IconColorOption.Amber,
                    fill = PillIconFill.Filled,
                    shape = PillIconShape.Diamond,
                    effect = PillIconEffect.Shadow,
                    variant = PillContentVariant.Bold,
                ),
                right = PillSideStyle(
                    glyph = TickGlyph.Star.name,
                    color = IconColorOption.Pink,
                    fill = PillIconFill.Filled,
                    shape = PillIconShape.RoundedSquare,
                    effect = PillIconEffect.Halo,
                    variant = PillContentVariant.Bold,
                ),
            ),
        ),
    )
    private val idle = IdleItem()
    private val idleWeather = IdleItem(
        temperatureC = 16,
        condition = "Nublado",
        weatherLocation = "Loja",
        weatherSource = "Weather",
    )
    private val idleWeatherSettings = defaultSettings.copy(
        pillWeatherEnabled = true,
        idleWidget = IdleWidgetStyle.Weather,
    )
    private val idleWeatherNight = IdleItem(
        time = "22:30",
        date = "Mar, 29 dic",
        temperatureC = 13,
        condition = "Despejado",
        weatherLocation = "Loja",
        greeting = "Buenas noches",
        feelsLikeC = 12,
        highC = 18,
        lowC = 6,
        humidityPercent = 68,
        windKmh = 9,
        uvIndex = 0,
        uvLabel = "Bajo",
        weatherSource = "Open-Meteo · GPS",
        isDay = false,
    )
    private val whatsappNotification = NotificationItem(
        appLabel = "WhatsApp",
        sender = "Lucía",
        message = "¿Quedamos a las 8?",
        accent = 0xFF25D366,
        avatarText = "L",
        brand = ChatBrand.WhatsApp,
    )
    private val telegramNotification = NotificationItem(
        appLabel = "Telegram",
        sender = "Diego",
        message = "Mira esto",
        accent = 0xFF2AABEE,
        avatarText = "D",
        brand = ChatBrand.Telegram,
    )
    private val whatsappAlert = IslandAlert(
        title = "Lucía",
        icon = AlertIcon.Message,
        accent = 0xFF25D366,
        holdMs = 1_900L,
        brand = ChatBrand.WhatsApp,
    )
    private val telegramAlert = IslandAlert(
        title = "Diego",
        icon = AlertIcon.Message,
        accent = 0xFF2AABEE,
        holdMs = 1_900L,
        brand = ChatBrand.Telegram,
    )
    private val signalNotification = NotificationItem(
        appLabel = "Signal",
        sender = "Emma",
        message = "¿Nos vemos esta tarde?",
        accent = 0xFF3A76F0,
        avatarText = "E",
        brand = ChatBrand.Signal,
    )
    private val discordNotification = NotificationItem(
        appLabel = "Discord",
        sender = "Alex",
        message = "¿Entras a la llamada?",
        accent = 0xFF5865F2,
        avatarText = "A",
        brand = ChatBrand.Discord,
    )
    private val signalAlert = IslandAlert(
        title = "Emma",
        icon = AlertIcon.Message,
        accent = 0xFF3A76F0,
        holdMs = 1_900L,
        brand = ChatBrand.Signal,
    )
    private val discordAlert = IslandAlert(
        title = "Alex",
        icon = AlertIcon.Message,
        accent = 0xFF5865F2,
        holdMs = 1_900L,
        brand = ChatBrand.Discord,
    )
    private val whatsappNameSettings = defaultSettings.copy(
        pillCustomizations = mapOf(
            pillCustomKey(IconSlot.Message, TickSlot.WhatsAppMessages) to PillCustomization(
                contactDisplay = MessageContactDisplay.Name,
            ),
        ),
    )
    private val whatsappBrandStyleSettings = defaultSettings.copy(
        pillCustomizations = mapOf(
            pillCustomKey(IconSlot.Message, TickSlot.WhatsAppMessages) to PillCustomization(
                left = PillSideStyle(
                    glyph = "brand_whatsapp",
                    fill = PillIconFill.Filled,
                    shape = PillIconShape.Diamond,
                    variant = PillContentVariant.Bold,
                ),
                contactDisplay = MessageContactDisplay.Name,
            ),
        ),
    )

    /** Liquid Glass capsule over a colourful backdrop so translucency, caustics and rim light are visible. */
    private fun glassPill(name: String, item: IslandItem, alert: IslandAlert? = null): GoldenCase {
        val widthDp = if (alert != null) {
            IslandDimens.alertWidthWithHole(alert.title, 22f)
        } else {
            IslandDimens.compactWidthWithHole(item, 22f)
        }
        return GoldenCase(
            name = name,
            widthDp = widthDp,
            heightDp = IslandDimens.COMPACT_HEIGHT,
            roundedDp = IslandDimens.COMPACT_RADIUS,
            settings = defaultSettings.copy(pillStyle = PillStyle.LiquidGlass),
            background = Color(0xFF050609),
            content = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val rect = Rect(0f, 0f, size.width, size.height)
                            val radius = IslandDimens.COMPACT_RADIUS.dp.toPx()
                            val accent = alert?.let { Color(it.accent) }
                            drawRect(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF3C5BD6), Color(0xFFB85AA8), Color(0xFFE38A5C)),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height),
                                )
                            )
                            drawLiquidGlassBase(rect, radius, IslandPalette.Default, accent)
                            drawLiquidGlassOverlay(rect, radius, 0f, IslandPalette.Default, accent)
                        }
                ) {
                    if (alert != null) {
                        IslandHoleAlertPillContent(alert = alert, holeWidthDp = 22f)
                    } else {
                        IslandHolePillContent(item = item, holeWidthDp = 22f)
                    }
                }
            },
        )
    }

    private fun card(name: String, item: IslandItem, settings: IslandSettings = IslandSettings(dynamicColor = false, autoCollapseEnabled = false)) =
        GoldenCase(
            name = name,
            widthDp = IslandDimens.expandedWidth(360f),
            heightDp = IslandDimens.expandedHeight(item),
            roundedDp = IslandDimens.EXPANDED_RADIUS,
            settings = settings,
            content = { IslandCardContent(item = item, callbacks = IslandCallbacks()) },
        )

    private fun pill(name: String, item: IslandItem, settings: IslandSettings = defaultSettings) =
        GoldenCase(
            name = name,
            widthDp = IslandDimens.compactWidth(item),
            heightDp = IslandDimens.COMPACT_HEIGHT,
            roundedDp = IslandDimens.COMPACT_RADIUS,
            settings = settings,
            background = Color.Black,
            content = {
                PillCustomizationProvider(key = item.pillCustomKey()) {
                    IslandPillContent(item = item)
                }
            },
        )

    /**
     * Camera-hole capsules (P6): compact wings around the calibrated hole on a flat dark-black pill.
     * R45: a taller hole grows the capsule (30 dp hole → 38 dp tall, radius 19 dp).
     */
    private fun holePill(
        name: String,
        item: IslandItem,
        holeDp: Float = 22f,
        settings: IslandSettings = defaultSettings,
        holeHeightDp: Float = 22f,
    ) = GoldenCase(
        name = name,
        widthDp = IslandDimens.pillWidthFor(item, true, holeDp, settings.pillWidthDp, 360f),
        heightDp = IslandDimens.pillHeightFor(true, holeHeightDp, settings.pillHeightDp),
        roundedDp = IslandDimens.pillRadiusFor(IslandDimens.pillHeightFor(true, holeHeightDp, settings.pillHeightDp)),
        settings = settings,
        background = Color.Black,
        content = {
            PillCustomizationProvider(key = item.pillCustomKey()) {
                IslandHolePillContent(item = item, holeWidthDp = holeDp)
            }
        },
    )

    /** Charging contour (P6.1): green ring growing around a hole capsule; static phase for determinism. */
    private fun ringPill(
        name: String,
        item: IslandItem,
        progress: Float,
        phase: Float,
        holeDp: Float = 22f,
    ) = GoldenCase(
        name = name,
        widthDp = IslandDimens.compactWidthWithHole(item, holeDp),
        heightDp = IslandDimens.COMPACT_HEIGHT,
        roundedDp = IslandDimens.COMPACT_RADIUS,
        background = Color.Black,
        content = {
            Box(Modifier.fillMaxSize()) {
                IslandHolePillContent(item = item, holeWidthDp = holeDp)
                ChargingRing(
                    progress = progress,
                    phaseOverride = phase,
                    modifier = Modifier.matchParentSize(),
                )
            }
        },
    )

    /** Hole-capsule alert pulse (Locked / Unlocked): padlock ends in its closed / open end state. */
    private fun holeAlert(name: String, alert: IslandAlert, holeDp: Float = 22f, settings: IslandSettings = defaultSettings) = GoldenCase(
        name = name,
        widthDp = IslandDimens.alertWidthWithHole(alert.title, holeDp),
        heightDp = IslandDimens.COMPACT_HEIGHT,
        roundedDp = IslandDimens.COMPACT_RADIUS,
        settings = settings,
        background = Color.Black,
        content = {
            PillCustomizationProvider(key = alertPillCustomKey(alert)) {
                IslandHoleAlertPillContent(alert = alert, holeWidthDp = holeDp)
            }
        },
    )

    /** Plain alert pulse (no hole): padlock ends in its closed / open end state. */
    private fun alertPill(name: String, alert: IslandAlert, settings: IslandSettings = defaultSettings) = GoldenCase(
        name = name,
        widthDp = IslandDimens.alertWidth(alert.title),
        heightDp = IslandDimens.COMPACT_HEIGHT,
        roundedDp = IslandDimens.COMPACT_RADIUS,
        settings = settings,
        background = Color.Black,
        content = {
            PillCustomizationProvider(key = alertPillCustomKey(alert)) {
                IslandAlertPillContent(alert = alert)
            }
        },
    )

    // Status pulses: no text — icon glyph on the left, animated tick on the right.
    private val lockedAlert = IslandAlert(title = "", icon = AlertIcon.Lock, accent = 0xFF9AD7FF, holdMs = 1_600L, status = true, active = true)
    private val unlockedAlert = IslandAlert(title = "", icon = AlertIcon.Unlock, accent = 0xFFA9E8C6, holdMs = 1_600L, status = true, active = true)

    private fun statusAlert(icon: AlertIcon, accent: Long, active: Boolean = true): IslandAlert =
        IslandAlert(title = "", icon = icon, accent = if (active) accent else 0xFF8E97A8, holdMs = 1_500L, status = true, active = active)

    private val chargerAlert = IslandAlert(title = "Charger connected", icon = AlertIcon.Bolt, accent = 0xFFFFC26B, holdMs = 2_200L)

    /**
     * Full-bleed expanded card with the camera-hole content inset (22 dp hole -> 21 dp inset): the card
     * background fills the whole shell from the top (no black strip), only its content clears the hole.
     */
    private fun insetCard(name: String, item: IslandItem, insetDp: Float = 21f) = GoldenCase(
        name = name,
        widthDp = IslandDimens.expandedWidth(360f),
        heightDp = IslandDimens.expandedHeight(item) + insetDp,
        roundedDp = IslandDimens.EXPANDED_RADIUS,
        content = {
            IslandCardContent(item = item, callbacks = IslandCallbacks(), topInsetDp = insetDp)
        },
    )

    private fun cases(): List<GoldenCase> = listOf(
        pill("pill_music_paused", musicPaused),
        pill("pill_charging", charging),
        pill("pill_notification", notification),
        pill("pill_idle", idle),
        card("card_music_paused", musicPaused),
        card("card_flashlight_off", FlashlightItem(brightness = 0.8f, isOn = false)),
        card("card_notification", notification),
        card("card_timer", TimerItem(remainingMs = 272_000L, totalMs = 300_000L, isRunning = false)),
        card("card_controls", QuickControlsItem(activeToggles = setOf("wifi", "bluetooth", "flashlight"))),
        card("card_transfer_paused", TransferItem(progress = 0.68f, speedLabel = "3.3 MB/s", etaLabel = "53 s left", paused = true)),
        card("card_barcode", BarcodeItem()),
        card("card_notes", NotesItem()),
        card("card_navigation", NavigationItem(progress = 0.70f)),
        card(
            "card_idle_weather",
            idleWeather,
            IslandSettings(dynamicColor = false, autoCollapseEnabled = false, idleWidget = IdleWidgetStyle.Weather, pillWeatherEnabled = true),
        ),
        // Night weather card: nocturnal landscape + crescent moon instead of the daytime sun/mountains.
        card("card_idle_weather_night", idleWeatherNight, idleWeatherSettings),
        // E5: no real weather data (Weather switch off / no reading) -> honest clock-only card, neutral look.
        card("card_idle_no_weather", idle),
        pill("pill_idle_weather", idleWeather, idleWeatherSettings),
        holePill("hole_pill_idle_weather_style", idleWeather, settings = idleWeatherSettings),
        holePill("hole_pill_music", musicPaused),
        holePill("hole_pill_charging", charging),
        holePill("hole_pill_notification", notification),
        holePill("hole_pill_idle", IdleItem(time = "9:41", batteryPercent = 76)),
        // Idle clock with a two-digit hour ("10:05", "11:59", "12:00"): the capsule grows 5 dp per wing so
        // the five-character time is shown in full (it used to be ellipsized as "10:…").
        holePill("hole_pill_idle_1005", IdleItem(time = "10:05", batteryPercent = 76)),
        holePill("hole_pill_idle_1159", IdleItem(time = "11:59", batteryPercent = 76)),
        holePill("hole_pill_idle_1200", IdleItem(time = "12:00", batteryPercent = 100)),
        pill("pill_idle_1005", IdleItem(time = "10:05", batteryPercent = 76)),
        holePill("hole_pill_controls", QuickControlsItem(activeToggles = setOf("wifi", "bluetooth", "flashlight"))),
        holePill(
            "hole_pill_transfer_paused",
            TransferItem(progress = 0.68f, speedLabel = "3.3 MB/s", etaLabel = "53 s left", paused = true),
        ),
        ringPill("hole_pill_charging_ring_76", charging, progress = 0.76f, phase = 0.30f),
        ringPill(
            "hole_pill_charging_ring_100",
            ChargingItem(percent = 100, isCharging = true, watts = 24.0f, volts = 4.12f, tempC = 31.5f, minutesToFull = 0),
            progress = 1f,
            phase = 0.55f,
        ),
        insetCard("card_music_hole_inset", musicPaused),
        insetCard("card_charging_hole_inset", charging),
        // Animated padlock coverage: Tailscale / VPN (clicked closed = connected) and lockscreen pulses.
        card("card_tailscale_connected", TailscaleItem(connected = true)),
        card("card_tailscale_disconnected", TailscaleItem(connected = false)),
        // Loading transition while Tailscale connects / disconnects (ring static phase in goldens).
        pill("pill_tailscale_connecting", TailscaleItem(pending = TailscaleTransition.Connecting)),
        pill("pill_tailscale_disconnecting", TailscaleItem(connected = true, pending = TailscaleTransition.Disconnecting)),
        card("card_tailscale_connecting", TailscaleItem(pending = TailscaleTransition.Connecting)),
        card("card_tailscale_disconnecting", TailscaleItem(connected = true, pending = TailscaleTransition.Disconnecting)),
        holePill("hole_pill_tailscale_connecting", TailscaleItem(pending = TailscaleTransition.Connecting)),
        holePill("hole_pill_tailscale_disconnecting", TailscaleItem(connected = true, pending = TailscaleTransition.Disconnecting)),
        // R36: minimal Tailscale card with the camera-hole content inset (fits the shorter 100 dp shell).
        insetCard("card_tailscale_hole_inset", TailscaleItem(connected = true)),
        holePill("hole_pill_tailscale_connected", TailscaleItem(connected = true)),
        holePill("hole_pill_tailscale_disconnected", TailscaleItem(connected = false)),
        // Phase 1 (no secondary alert): ringing call pills show the caller name / number on the right
        // wing (or on the flat pill) while the left bubble keeps the app's colour identity.
        holePill(
            "hole_pill_call_whatsapp_ringing",
            CallItem(callerName = "Marta", origin = CallOrigin.WhatsApp, state = CallState.Ringing, isVideo = true),
        ),
        holePill(
            "hole_pill_call_telegram_ringing",
            CallItem(callerName = "Javier", origin = CallOrigin.Telegram, state = CallState.Ringing, isVideo = false),
        ),
        holePill(
            "hole_pill_call_phone_ringing",
            CallItem(callerName = "", phoneNumber = "555999", origin = CallOrigin.Phone, state = CallState.Ringing),
        ),
        pill(
            "pill_call_whatsapp_ringing",
            CallItem(callerName = "Marta", origin = CallOrigin.WhatsApp, state = CallState.Ringing, isVideo = true),
        ),
        holeAlert("hole_alert_locked", lockedAlert),
        holeAlert("hole_alert_unlocked", unlockedAlert),
        alertPill("alert_locked", lockedAlert),
        alertPill("alert_unlocked", unlockedAlert),
        // System status pulses (icon + animated tick, no text): on/connected and off/disconnected.
        holeAlert("hole_alert_wifi_on", statusAlert(AlertIcon.Wifi, 0xFF7FE3F0)),
        holeAlert("hole_alert_wifi_off", statusAlert(AlertIcon.WifiOff, 0xFF8E97A8, active = false)),
        holeAlert("hole_alert_headphones_on", statusAlert(AlertIcon.Headphones, 0xFFC7B8FF)),
        holeAlert("hole_alert_headphones_off", statusAlert(AlertIcon.HeadphonesOff, 0xFF8E97A8, active = false)),
        holeAlert("hole_alert_bluetooth_on", statusAlert(AlertIcon.Bluetooth, 0xFF8FC7FF)),
        holeAlert("hole_alert_bluetooth_off", statusAlert(AlertIcon.BluetoothOff, 0xFF8E97A8, active = false)),
        holeAlert("hole_alert_airplane_on", statusAlert(AlertIcon.Airplane, 0xFFFFC26B)),
        holeAlert("hole_alert_airplane_off", statusAlert(AlertIcon.AirplaneOff, 0xFF8E97A8, active = false)),
        holeAlert("hole_alert_dnd_on", statusAlert(AlertIcon.Dnd, 0xFFFFB3D1)),
        holeAlert("hole_alert_dnd_off", statusAlert(AlertIcon.DndOff, 0xFF8E97A8, active = false)),
        holeAlert("hole_alert_location_on", statusAlert(AlertIcon.Location, 0xFFA9E8C6)),
        holeAlert("hole_alert_location_off", statusAlert(AlertIcon.LocationOff, 0xFF8E97A8, active = false)),
        holeAlert("hole_alert_usb_on", statusAlert(AlertIcon.Usb, 0xFF7FE3F0)),
        holeAlert("hole_alert_usb_off", statusAlert(AlertIcon.UsbOff, 0xFF8E97A8, active = false)),
        // Extra statuses ("los que falten"): hotspot, NFC, battery saver, silent, vibrate, mobile data.
        holeAlert("hole_alert_hotspot_on", statusAlert(AlertIcon.Hotspot, 0xFFFFC26B)),
        holeAlert("hole_alert_nfc_on", statusAlert(AlertIcon.Nfc, 0xFFC7B8FF)),
        holeAlert("hole_alert_powersave_on", statusAlert(AlertIcon.PowerSave, 0xFFA9E8C6)),
        holeAlert("hole_alert_silent_on", statusAlert(AlertIcon.Silent, 0xFFC7B8FF)),
        holeAlert("hole_alert_vibrate_on", statusAlert(AlertIcon.Vibrate, 0xFF7FE3F0)),
        holeAlert("hole_alert_mobiledata_on", statusAlert(AlertIcon.MobileData, 0xFF8FC7FF)),
        // Text alerts now also carry the animated tick on their right side.
        holeAlert("hole_alert_text_charger", chargerAlert),
        alertPill("alert_text_charger", chargerAlert),
        // Phase 2: battery, lock and system status alerts as compact NoticeItem main pills.
        holePill(
            "hole_notice_full_charge",
            NoticeItem(alert = IslandAlert("Carga completa", AlertIcon.Check, 0xFFA9E8C6, 2_800L, tickSlot = TickSlot.FullCharge)),
        ),
        holePill(
            "hole_notice_low_battery",
            NoticeItem(alert = IslandAlert("Batería baja · 15%", AlertIcon.BatteryLow, 0xFFFF7A72, 2_600L, tickSlot = TickSlot.LowBattery)),
        ),
        holePill(
            "hole_notice_wifi_on",
            NoticeItem(alert = IslandAlert("", AlertIcon.Wifi, 0xFF7FE3F0, status = true, active = true)),
        ),
        pill(
            "notice_unplugged",
            NoticeItem(alert = IslandAlert("Desenchufado", AlertIcon.Info, 0xFF9AD7FF, 1_900L)),
        ),
        alertPill("alert_status_wifi_on", statusAlert(AlertIcon.Wifi, 0xFF7FE3F0)),
        // R35 icon customization: custom tick glyph / chip shape / colour and per-slot glyph + colour overrides.
        alertPill(
            "alert_tick_heart_square_pink",
            chargerAlert,
            defaultSettings.copy(tickGlyph = TickGlyph.Heart, tickShape = TickShape.Square, tickColor = IconColorOption.Pink),
        ),
        holeAlert(
            "hole_alert_tick_sparkle_diamond_sky",
            statusAlert(AlertIcon.Location, 0xFFA9E8C6),
            settings = defaultSettings.copy(tickGlyph = TickGlyph.Sparkle, tickShape = TickShape.Diamond, tickColor = IconColorOption.Sky),
        ),
        holePill(
            "hole_pill_charging_custom_amber",
            charging,
            settings = defaultSettings.copy(
                iconChoices = mapOf(IconSlot.Charging to "electric"),
                iconColors = mapOf(IconSlot.Charging to IconColorOption.Amber),
            ),
        ),
        // Per-pill customization panel: both sides reach the real pill and alert tick.
        holePill("hole_pill_charging_custom_panel", charging, settings = panelCustomSettings),
        pill("pill_charging_custom_panel", charging, settings = panelCustomSettings),
        holeAlert("hole_alert_charging_custom_panel", chargerAlert, settings = panelCustomSettings),
        alertPill("alert_charging_custom_panel", chargerAlert, settings = panelCustomSettings),
        holePill(
            "hole_pill_flashlight_custom_lightbulb",
            FlashlightItem(brightness = 0.8f, isOn = true),
            settings = defaultSettings.copy(
                iconChoices = mapOf(IconSlot.Flashlight to "lightbulb"),
                iconColors = mapOf(IconSlot.Flashlight to IconColorOption.Amber),
            ),
        ),
        pill(
            "pill_timer_custom_teal",
            TimerItem(remainingMs = 272_000L, totalMs = 300_000L, isRunning = true),
            defaultSettings.copy(
                iconChoices = mapOf(IconSlot.Timer to "hourglass"),
                iconColors = mapOf(IconSlot.Timer to IconColorOption.Teal),
            ),
        ),
        holePill(
            "hole_pill_tailscale_custom_shield",
            TailscaleItem(connected = true),
            settings = defaultSettings.copy(
                iconChoices = mapOf(IconSlot.Tailscale to "shield"),
                iconColors = mapOf(IconSlot.Tailscale to IconColorOption.Violet),
            ),
        ),
        card(
            "card_controls_custom_icons",
            QuickControlsItem(activeToggles = setOf("wifi", "bluetooth", "flashlight")),
            defaultSettings.copy(
                iconChoices = mapOf(
                    IconSlot.Wifi to "wifi_2", IconSlot.Bluetooth to "connected", IconSlot.Flashlight to "lightbulb",
                    IconSlot.Dnd to "night", IconSlot.Airplane to "flight",
                ),
                iconColors = mapOf(
                    IconSlot.Wifi to IconColorOption.Lime, IconSlot.Bluetooth to IconColorOption.Pink,
                    IconSlot.Flashlight to IconColorOption.Teal, IconSlot.Dnd to IconColorOption.Sky,
                    IconSlot.Airplane to IconColorOption.Amber,
                ),
            ),
        ),
        // R44: WhatsApp / Telegram brand logo by default on message pills, hole capsules and pulses.
        pill("pill_notification_whatsapp", whatsappNotification),
        holePill("hole_pill_notification_whatsapp", whatsappNotification),
        holePill("hole_pill_notification_telegram", telegramNotification),
        holeAlert("hole_alert_message_whatsapp", whatsappAlert),
        // Signal / Discord brand icons and per-pill contact-name display (WhatsApp "Emma" example).
        holePill("hole_pill_notification_signal", signalNotification),
        holePill("hole_pill_notification_discord", discordNotification),
        holePill(
            "hole_pill_notification_whatsapp_name",
            whatsappNotification.copy(sender = "Emma", pillShowsSenderName = true),
            settings = whatsappNameSettings,
        ),
        holePill(
            "hole_pill_notification_whatsapp_brand_diamond",
            whatsappNotification.copy(sender = "Emma", pillShowsSenderName = true),
            settings = whatsappBrandStyleSettings,
        ),
        holeAlert("hole_alert_message_signal", signalAlert),
        holeAlert("hole_alert_message_discord", discordAlert),
        // R46: independent tick per pill — WhatsApp and Telegram message pulses keep different ticks.
        holeAlert(
            "hole_alert_whatsapp_custom_tick",
            whatsappAlert,
            settings = defaultSettings.copy(
                tickStyles = mapOf(
                    TickSlot.WhatsAppMessages to TickStyle(TickGlyph.Sparkle, TickShape.Diamond, IconColorOption.Sky),
                ),
            ),
        ),
        holeAlert(
            "hole_alert_telegram_custom_tick",
            telegramAlert,
            settings = defaultSettings.copy(
                tickStyles = mapOf(
                    TickSlot.TelegramMessages to TickStyle(TickGlyph.Heart, TickShape.RoundedSquare, IconColorOption.Pink),
                ),
            ),
        ),
        // R44: Liquid Glass capsule finish (opt-in alternative to the mirror-black pill).
        glassPill("glass_pill_idle", IdleItem(time = "9:41", batteryPercent = 76)),
        glassPill("glass_pill_music", musicPaused),
        glassPill("glass_alert_message_whatsapp", IdleItem(), whatsappAlert),
        // R45: a 30 dp hole makes the compact capsule taller (38 dp) for the idle and music pills.
        holePill("hole_pill_idle_tall_hole_30dp", IdleItem(time = "9:41", batteryPercent = 76), holeHeightDp = 30f),
        holePill("hole_pill_music_tall_hole_30dp", musicPaused, holeHeightDp = 30f),
        // R53: custom compact pill size (R53) — readable minimum and maximum size.
        holePill(
            "hole_pill_idle_custom_min",
            IdleItem(time = "9:41", batteryPercent = 76),
            settings = defaultSettings.copy(
                pillWidthDp = IslandDimens.pillMinWidth(true, 22f),
                pillHeightDp = IslandDimens.pillMinHeight(true, 22f),
            ),
        ),
        holePill(
            "hole_pill_music_custom_max",
            musicPaused,
            settings = defaultSettings.copy(
                pillWidthDp = IslandDimens.PILL_WIDTH_MAX_DP,
                pillHeightDp = IslandDimens.PILL_HEIGHT_MAX_DP,
            ),
        ),
        // R49: Liquid Glass applied to expanded cards (translucent card artwork + glass rim over backdrop).
        // TEMP disabled glass cards
    )

    @Composable
    private fun GoldenFrame(case: GoldenCase) {
        CompositionLocalProvider(
            LocalDensity provides Density(3f),
            LocalIslandSettings provides case.settings,
            LocalIslandPalette provides IslandPalette.Default,
            LocalAppLanguage provides "es",
            LocalTailscaleLoadingPhase provides 0.25f,
        ) {
            MaterialTheme(colorScheme = darkColorScheme()) {
                key(case.name) {
                    Box(
                        modifier = Modifier
                            .size(case.widthDp.dp, case.heightDp.dp)
                            .clip(RoundedCornerShape(case.roundedDp.dp))
                            .background(case.background)
                            .testTag("golden"),
                    ) {
                        case.content()
                    }
                }
            }
        }
    }

    @Test
    fun goldenScreenshots() {
        val allCases = cases()
        val current = mutableStateOf(allCases.first())
        composeRule.setContent { GoldenFrame(current.value) }

        val goldensDir = File(targetContext.getExternalFilesDir(null), "goldens").apply { mkdirs() }
        val failures = mutableListOf<String>()
        val report = StringBuilder()

        for (case in allCases) {
            composeRule.runOnUiThread { current.value = case }
            composeRule.waitForIdle()
            val bitmap = composeRule.onNodeWithTag("golden").captureToImage().asAndroidBitmap()
            val goldenFile = File(goldensDir, "${case.name}.png")

            if (record) {
                goldenFile.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
                assertTrue("Golden written: ${goldenFile.absolutePath}", goldenFile.exists() && goldenFile.length() > 0L)
                report.appendLine("RECORDED ${case.name} (${bitmap.width}x${bitmap.height}) -> ${goldenFile.absolutePath}")
            } else {
                val golden: Bitmap? = runCatching {
                    testContext.assets.open("goldens/${case.name}.png").use { stream -> BitmapFactory.decodeStream(stream) }
                }.getOrNull()
                if (golden == null) {
                    failures += "${case.name}: missing golden asset (record goldens first)"
                    continue
                }
                if (golden.width != bitmap.width || golden.height != bitmap.height) {
                    failures += "${case.name}: size ${bitmap.width}x${bitmap.height} != golden ${golden.width}x${golden.height}"
                    continue
                }
                val diff = meanAbsDiff(bitmap, golden)
                report.appendLine("VERIFY ${case.name} ${bitmap.width}x${bitmap.height} meanAbsDiff=${"%.3f".format(diff)}")
                if (diff > MAX_MEAN_ABS_DIFF) {
                    failures += "${case.name}: meanAbsDiff ${"%.3f".format(diff)} > $MAX_MEAN_ABS_DIFF"
                }
            }
        }

        println(report)
        assertTrue(failures.joinToString(separator = "\n"), failures.isEmpty())
    }

    private fun meanAbsDiff(a: Bitmap, b: Bitmap): Double {
        val w = a.width
        val h = a.height
        val pa = IntArray(w * h)
        val pb = IntArray(w * h)
        a.getPixels(pa, 0, w, 0, 0, w, h)
        b.getPixels(pb, 0, w, 0, 0, w, h)
        var sum = 0L
        for (i in pa.indices) {
            val x = pa[i]
            val y = pb[i]
            sum += abs(((x shr 16) and 0xFF) - ((y shr 16) and 0xFF)) +
                abs(((x shr 8) and 0xFF) - ((y shr 8) and 0xFF)) +
                abs((x and 0xFF) - (y and 0xFF))
        }
        return sum.toDouble() / (w * h * 3.0)
    }

    companion object {
        private const val MAX_MEAN_ABS_DIFF = 2.5
    }
}
