package com.floatingisland.app.data

import com.floatingisland.core.machine.PillOrder
import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.motion.IslandDimens

/** Accent palette used when Material You dynamic color is unavailable or disabled. */
enum class AccentPalette(val label: String) {
    Default("Predeterminado"),
    Mint("Menta"),
    Amber("Ámbar"),
    Sky("Cielo"),
    Violet("Violeta"),
    Coral("Coral"),
}

/** Widget style enum lives in `:island-core` so extra IdleItem widgets can carry their own style. */
typealias IdleWidgetStyle = com.floatingisland.core.model.IdleWidgetStyle

/** Which overlay backend the floating island uses. */
enum class OverlayEngine(val label: String) {
    /** Prefer the Accessibility overlay when the service is enabled; otherwise the foreground service. */
    Auto("Auto"),

    /** TYPE_APPLICATION_OVERLAY foreground service (Android "Draw over other apps"). */
    System("Overlay del sistema"),

    /** TYPE_ACCESSIBILITY_OVERLAY: can draw over the status bar, lock screen and immersive apps. */
    Accessibility("Accesibilidad"),
}

/**
 * Entrance flourish played around the capsule when an alert pulse or a card comes on stage.
 * [None] keeps the current behaviour (only the spring morph). Purely draw-phase (Canvas) effects.
 */
enum class EntranceEffect(val label: String) {
    None("Ninguna"),
    Sparks("Chispas"),
    Radar("Radar"),
    Wave("Ondulado"),
    Halo("Halo"),
    Pixels("Pixels"),
    Vice("Vice City"),
    Halftone("Halftone"),
}

/**
 * Visual finish of the floating capsule (compact pill, alerts and card shell).
 *  - [Solid]: the original mirror-black capsule (default, keeps every golden unchanged).
 *  - [LiquidGlass]: translucent frosted glass with coloured caustics, liquid sheen and a luminous rim.
 */
enum class PillStyle(val label: String, val description: String) {
    Solid("Normal", "Cápsula negra clásica, plana y nítida de siempre."),
    LiquidGlass("Liquid Glass", "Cristal líquido translúcido con cáusticas de color, brillo líquido y borde luminoso."),
}

/**
 * Persistent user preferences (DataStore). Defaults reproduce the original look & behaviour exactly:
 * dynamic Material You on Android 12+, top offset 12 dp, normal speed, auto-collapse off, haptics on,
 * system panels enabled.
 */
data class IslandSettings(
    val dynamicColor: Boolean = true,
    val accentPalette: AccentPalette = AccentPalette.Default,
    val idleWidget: IdleWidgetStyle = IdleWidgetStyle.Both,
    val islandTopOffsetDp: Float = 12f,
    val animationSpeed: Float = 1f,
    val autoCollapseEnabled: Boolean = false,
    val autoCollapseSeconds: Int = 7,
    val hapticsEnabled: Boolean = true,
    val systemPanelsEnabled: Boolean = true,
    val overlayEngine: OverlayEngine = OverlayEngine.Auto,
    /** Wrap compact capsules and cards around the front camera hole with content on both wings. */
    val cameraHoleEnabled: Boolean = true,
    /** Width (dp) of the user-calibrated camera hole; adjustable to fit the physical cutout frame. */
    val cameraHoleWidthDp: Float = CAMERA_HOLE_DEFAULT_DP,
    /** Height (dp) of the user-calibrated camera hole. */
    val cameraHoleHeightDp: Float = CAMERA_HOLE_DEFAULT_DP,
    // Behaviour toggles (home page).
    /** When false the island hides completely while nothing is active and only appears on real events. */
    val idlePillEnabled: Boolean = true,
    /** Lock / unlock pulses (with the sweep effect) when the phone locks and unlocks. */
    val lockPillsEnabled: Boolean = true,
    // Feature toggles (home page): only the essentials are on by default; the rest are opt-in.
    val pillChargingEnabled: Boolean = true,
    val alertFullChargeEnabled: Boolean = false,
    val alertLowBatteryEnabled: Boolean = true,
    val pillMediaEnabled: Boolean = true,
    val pillFlashlightEnabled: Boolean = true,
    val pillNotificationsEnabled: Boolean = false,
    val pillVolumeEnabled: Boolean = true,
    val pillWeatherEnabled: Boolean = false,
    val pillBrowserEnabled: Boolean = false,
    val pillNavigationEnabled: Boolean = false,
    /** Real phone calls: handset glyph + elapsed time; expands into answer / hang up / mute controls. */
    val pillCallsEnabled: Boolean = true,
    /** WhatsApp / WhatsApp Business message notifications (chat pill + inline reply). */
    val whatsappMessagesEnabled: Boolean = true,
    /** WhatsApp voice/video call pill (resolve from the WhatsApp call notification actions). */
    val whatsappCallsEnabled: Boolean = false,
    /** Telegram message notifications (Telegram, Telegram X, Plus Messenger: chat pill + inline reply). */
    val telegramMessagesEnabled: Boolean = true,
    /** Telegram voice/video call pill (resolve from the Telegram call notification actions). */
    val telegramCallsEnabled: Boolean = false,
    /** Signal message notifications (chat pill + inline reply). */
    val signalMessagesEnabled: Boolean = true,
    /** Signal voice/video call pill (resolve from the Signal call notification actions). */
    val signalCallsEnabled: Boolean = false,
    /** Discord direct messages (chat pill + inline reply when Discord exposes it). */
    val discordMessagesEnabled: Boolean = true,
    /** Discord voice/video call pill (resolve from the Discord call notification actions). */
    val discordCallsEnabled: Boolean = false,
    /** N28: X (Twitter) notifications and direct messages (brand pill + direct actions/inline reply). */
    val xNotificationsEnabled: Boolean = true,
    /** N28: Instagram notifications and direct messages (brand pill + direct actions/inline reply). */
    val instagramNotificationsEnabled: Boolean = true,
    val threadsNotificationsEnabled: Boolean = true,
    val facebookNotificationsEnabled: Boolean = true,
    val tiktokNotificationsEnabled: Boolean = true,
    val linkedinNotificationsEnabled: Boolean = true,
    val redditNotificationsEnabled: Boolean = true,
    val pinterestNotificationsEnabled: Boolean = true,
    val blueskyNotificationsEnabled: Boolean = true,
    val mastodonNotificationsEnabled: Boolean = true,
    /** Pinned Tailscale control pill (On/Off): stays available to connect / disconnect Tailscale. */
    val tailscalePillEnabled: Boolean = false,
    /** N2: silence notification pills while the system Do Not Disturb filter is active. */
    val respectDndEnabled: Boolean = true,
    /** N2: minimum seconds between announcements of the same app (0 = disabled). */
    val notificationCooldownSeconds: Int = 0,
    /** N2: how long a notification pill stays on stage before releasing it (ms). */
    val notificationTtlMs: Long = 6_500L,
    /**
     * N16: free pill order (IslandKind names, highest priority first). Empty = the recommended default
     * order (identical to the original fixed priorities).
     */
    val pillOrder: List<String> = emptyList(),
    /**
     * N16: extra simultaneous Idle widgets (IdleWidgetStyle names; Clock and/or Weather) added alongside
     * the main Idle pill/card. Empty = only the main Idle widget (original behaviour).
     */
    val idleExtraWidgets: Set<String> = emptySet(),
    /**
     * Long-press app drawer: ordered ids (`tool:...` / `app:<package>`) of the shortcuts shown when the
     * compact pill is held. Up to [AppDrawer.MAX_ENTRIES] entries; defaults to the built-in tools.
     */
    val appDrawerEntries: List<String> = AppDrawer.DEFAULT_IDS,
    /** Status pulses (icon + tick, no text) when system states change: Wi-Fi, headphones, BT, airplane… */
    val statusPulsesEnabled: Boolean = true,
    /**
     * Names of the system status pulses (see `SystemStatus`) the user has unchecked in Home. Only a
     * handful of essential statuses are enabled by default; the rest are opt-in. Unknown/future names
     * are simply ignored.
     */
    val disabledStatusPulses: Set<String> = DEFAULT_DISABLED_STATUS_PULSES,
    /** Entrance flourish around the capsule when an alert pulse or a card enters the stage. */
    val entranceEffect: EntranceEffect = EntranceEffect.None,
    /** Normal mirror-black capsule or the Liquid Glass finish (user selectable). */
    val pillStyle: PillStyle = PillStyle.Solid,
    /**
     * Optional custom compact pill size in dp; null = Automático (content/hole-aware width and 34 dp /
     * hole-aware height). Values are clamped to safe minimums/maximums so pills never become unreadable.
     */
    val pillWidthDp: Float? = null,
    val pillHeightDp: Float? = null,
    /**
     * Free displacement (dp) from the default top-centre position, driven by the movement arrows under
     * the camera hole sliders (left/right/up/down). 0,0 = default top-centre (and camera hole active).
     */
    val islandOffsetXDp: Float = 0f,
    val islandOffsetYDp: Float = 0f,
    // Icon customization (see IconCustomization.kt). Defaults keep the original look bit for bit.
    /** Glyph drawn inside the right-hand tick chip of every alert pulse. */
    val tickGlyph: TickGlyph = TickGlyph.Check,
    /** Chip (cuadro) behind the right-hand tick. */
    val tickShape: TickShape = TickShape.Circle,
    /** Colour override for the tick; [IconColorOption.Auto] uses the active island palette primary. */
    val tickColor: IconColorOption = IconColorOption.Auto,
    /** Per-slot glyph overrides (slot -> option id). Missing slots use their designed default glyph. */
    val iconChoices: Map<IconSlot, String> = emptyMap(),
    /** Per-slot colour overrides. Missing slots use [IconColorOption.Auto] (designed colour). */
    val iconColors: Map<IconSlot, IconColorOption> = emptyMap(),
    /** Independent right-hand tick overrides per pill/row ([com.floatingisland.core.model.TickSlot]). */
    val tickStyles: Map<com.floatingisland.core.model.TickSlot, TickStyle> = emptyMap(),
    /**
     * Per-pill left/right customization opened from the Home customization panel, keyed by
     * [pillCustomKey] (icon slot + tick owner). Default values reproduce the designed look exactly.
     */
    val pillCustomizations: Map<String, PillCustomization> = emptyMap(),
    /** Per-card/widget look opened from Home → Tarjetas y widgets (defaults keep designed cards). */
    val cardCustomizations: Map<String, CardCustomization> = emptyMap(),
) {
    val autoCollapseMs: Long get() = autoCollapseSeconds.coerceIn(AUTO_COLLAPSE_MIN_SECONDS, AUTO_COLLAPSE_MAX_SECONDS) * 1_000L
    val normalizedTopOffsetDp: Float get() = islandTopOffsetDp.coerceIn(TOP_OFFSET_MIN_DP, TOP_OFFSET_MAX_DP)
    val normalizedSpeed: Float get() = animationSpeed.coerceIn(0.2f, 2f)
    val normalizedCameraHoleWidthDp: Float
        get() = cameraHoleWidthDp.coerceIn(CAMERA_HOLE_MIN_DP, CAMERA_HOLE_MAX_WIDTH_DP)
    val normalizedCameraHoleHeightDp: Float
        get() = cameraHoleHeightDp.coerceIn(CAMERA_HOLE_MIN_DP, CAMERA_HOLE_MAX_HEIGHT_DP)
    val normalizedIslandOffsetXDp: Float
        get() = islandOffsetXDp.coerceIn(POSITION_OFFSET_X_MIN, POSITION_OFFSET_X_MAX)
    val normalizedIslandOffsetYDp: Float
        get() = islandOffsetYDp.coerceIn(POSITION_OFFSET_Y_MIN, POSITION_OFFSET_Y_MAX)
    val normalizedPillWidthDp: Float?
        get() = pillWidthDp?.coerceIn(
            IslandDimens.pillMinWidth(cameraHoleEnabled, normalizedCameraHoleWidthDp),
            IslandDimens.pillMaxWidth(),
        )
    val normalizedPillHeightDp: Float?
        get() {
            val minH = IslandDimens.pillMinHeight(cameraHoleEnabled, normalizedCameraHoleHeightDp)
            return pillHeightDp?.coerceIn(minH, maxOf(minH, IslandDimens.PILL_HEIGHT_MAX_DP))
        }
    val normalizedNotificationCooldownSeconds: Int
        get() = notificationCooldownSeconds.coerceIn(0, 300)
    val notificationCooldownMs: Long
        get() = normalizedNotificationCooldownSeconds * 1_000L
    val normalizedNotificationTtlMs: Long
        get() = notificationTtlMs.coerceIn(2_000L, 15_000L)

    /** App drawer selection normalized to at most 8 distinct non-blank ids, order preserved. */
    val normalizedAppDrawerEntries: List<String>
        get() = AppDrawerSelection.normalize(appDrawerEntries)

    /** N16: effective free pill order (decoded, deduplicated, missing kinds appended). */
    val normalizedPillOrder: PillOrder
        get() = PillOrder.normalized(pillOrder)
    val hasCustomPillOrder: Boolean
        get() = !normalizedPillOrder.isDefault

    /** N16: only Clock/Weather make sense as extra simultaneous Idle widgets. */
    val extraIdleStyles: Set<IdleWidgetStyle>
        get() = idleExtraWidgets.mapNotNull { name ->
            runCatching { IdleWidgetStyle.valueOf(name) }.getOrNull()
        }.filter { it != IdleWidgetStyle.Both }.toSet()
    val normalizedExtraIdleWidgets: Set<String>
        get() = extraIdleStyles.map { it.name }.toSet()

    companion object {
        const val TOP_OFFSET_MIN_DP = 8f
        const val TOP_OFFSET_MAX_DP = 32f
        const val AUTO_COLLAPSE_MIN_SECONDS = 3
        const val AUTO_COLLAPSE_MAX_SECONDS = 12
        const val CAMERA_HOLE_MIN_DP = 10f
        const val CAMERA_HOLE_MAX_WIDTH_DP = 48f
        const val CAMERA_HOLE_MAX_HEIGHT_DP = 30f
        const val CAMERA_HOLE_DEFAULT_DP = 22f
        /** Movement arrows step (dp per tap) and allowed displacement from the top-centre position. */
        const val POSITION_STEP_DP = 2f
        const val POSITION_OFFSET_X_MIN = -160f
        const val POSITION_OFFSET_X_MAX = 160f
        const val POSITION_OFFSET_Y_MIN = -24f
        const val POSITION_OFFSET_Y_MAX = 320f
        val ANIMATION_SPEEDS = listOf(0.75f, 1f, 1.25f)
        /** Status pulses enabled out of the box (the essential ones); the rest are opt-in. */
        val DEFAULT_ENABLED_STATUS_PULSES = setOf("Wifi", "Headphones", "Bluetooth", "Airplane", "Dnd")
        val DEFAULT_DISABLED_STATUS_PULSES: Set<String> = setOf(
            "Location", "Usb", "Hotspot", "Nfc", "PowerSave", "Silent", "Vibrate", "MobileData",
        )
        val DEFAULTS = IslandSettings()
    }
}

/**
 * True when the capsule wraps the camera hole. It stays active (and moves with the capsule via the
 * movement arrows) wherever the front camera sits on the device; only the "Rodear el hueco" switch
 * disables it.
 */
val IslandSettings.cameraHoleActive: Boolean
    get() = cameraHoleEnabled

/** True when the user hasn't moved the island away from its default top-centre position. */
val IslandSettings.isDefaultPosition: Boolean
    get() = normalizedIslandOffsetXDp == 0f &&
        normalizedIslandOffsetYDp == 0f &&
        islandTopOffsetDp == IslandSettings.DEFAULTS.islandTopOffsetDp

/** Moves the island by [dxDp] / [dyDp] (movement arrows), clamped to the allowed displacement. */
fun IslandSettings.nudgeIslandPosition(dxDp: Float, dyDp: Float): IslandSettings = copy(
    islandOffsetXDp = (normalizedIslandOffsetXDp + dxDp)
        .coerceIn(IslandSettings.POSITION_OFFSET_X_MIN, IslandSettings.POSITION_OFFSET_X_MAX),
    islandOffsetYDp = (normalizedIslandOffsetYDp + dyDp)
        .coerceIn(IslandSettings.POSITION_OFFSET_Y_MIN, IslandSettings.POSITION_OFFSET_Y_MAX),
)

/** Restores the island to top-centre with the default vertical offset and zero displacement. */
fun IslandSettings.resetIslandPosition(): IslandSettings = copy(
    islandOffsetXDp = 0f,
    islandOffsetYDp = 0f,
    islandTopOffsetDp = IslandSettings.DEFAULTS.islandTopOffsetDp,
)

fun animationSpeedLabel(speed: Float): String = when {
    speed < 0.9f -> "Lenta · ${speed}×"
    speed > 1.1f -> "Rápida · ${speed}×"
    else -> "Normal · 1×"
}

/** True when a custom compact pill width or height is active. */
val IslandSettings.isPillSizeCustomized: Boolean
    get() = pillWidthDp != null || pillHeightDp != null

/** Restores the compact pill to Automático (content/hole-aware size). */
fun IslandSettings.resetPillSize(): IslandSettings = copy(pillWidthDp = null, pillHeightDp = null)
