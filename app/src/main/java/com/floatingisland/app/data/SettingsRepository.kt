package com.floatingisland.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.floatingisland.core.model.TickSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private val Context.islandSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "island_settings")

/**
 * DataStore-backed settings repository. Exposes a synchronous [settings] StateFlow that is updated
 * optimistically (UI feels instant) and persisted asynchronously; on start it re-reads the file so values
 * survive process death.
 */
class SettingsRepository(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private object Keys {
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val accentPalette = stringPreferencesKey("accent_palette")
        val idleWidget = stringPreferencesKey("idle_widget")
        val topOffset = floatPreferencesKey("top_offset_dp")
        val animationSpeed = floatPreferencesKey("animation_speed")
        val autoCollapseEnabled = booleanPreferencesKey("auto_collapse_enabled")
        val autoCollapseSeconds = intPreferencesKey("auto_collapse_seconds")
        val hapticsEnabled = booleanPreferencesKey("haptics_enabled")
        val systemPanelsEnabled = booleanPreferencesKey("system_panels_enabled")
        val overlayEngine = stringPreferencesKey("overlay_engine")
        val cameraHoleEnabled = booleanPreferencesKey("camera_hole_enabled")
        val cameraHoleWidth = floatPreferencesKey("camera_hole_width_dp")
        val cameraHoleHeight = floatPreferencesKey("camera_hole_height_dp")
        val pillCharging = booleanPreferencesKey("pill_charging_enabled")
        val alertFullCharge = booleanPreferencesKey("alert_full_charge_enabled")
        val alertLowBattery = booleanPreferencesKey("alert_low_battery_enabled")
        val pillMedia = booleanPreferencesKey("pill_media_enabled")
        val pillFlashlight = booleanPreferencesKey("pill_flashlight_enabled")
        val pillNotifications = booleanPreferencesKey("pill_notifications_enabled")
        val pillVolume = booleanPreferencesKey("pill_volume_enabled")
        val pillWeather = booleanPreferencesKey("pill_weather_enabled")
        val pillBrowser = booleanPreferencesKey("pill_browser_enabled")
        val pillNavigation = booleanPreferencesKey("pill_navigation_enabled")
        val pillCalls = booleanPreferencesKey("pill_calls_enabled")
        val whatsappMessages = booleanPreferencesKey("whatsapp_messages_enabled")
        val whatsappCalls = booleanPreferencesKey("whatsapp_calls_enabled")
        val telegramMessages = booleanPreferencesKey("telegram_messages_enabled")
        val telegramCalls = booleanPreferencesKey("telegram_calls_enabled")
        val signalMessages = booleanPreferencesKey("signal_messages_enabled")
        val signalCalls = booleanPreferencesKey("signal_calls_enabled")
        val discordMessages = booleanPreferencesKey("discord_messages_enabled")
        val discordCalls = booleanPreferencesKey("discord_calls_enabled")
        val xNotifications = booleanPreferencesKey("x_notifications_enabled")
        val instagramNotifications = booleanPreferencesKey("instagram_notifications_enabled")
        val threadsNotifications = booleanPreferencesKey("threads_notifications_enabled")
        val facebookNotifications = booleanPreferencesKey("facebook_notifications_enabled")
        val tiktokNotifications = booleanPreferencesKey("tiktok_notifications_enabled")
        val linkedinNotifications = booleanPreferencesKey("linkedin_notifications_enabled")
        val redditNotifications = booleanPreferencesKey("reddit_notifications_enabled")
        val pinterestNotifications = booleanPreferencesKey("pinterest_notifications_enabled")
        val blueskyNotifications = booleanPreferencesKey("bluesky_notifications_enabled")
        val mastodonNotifications = booleanPreferencesKey("mastodon_notifications_enabled")
        val idlePill = booleanPreferencesKey("idle_pill_enabled")
        val lockPills = booleanPreferencesKey("lock_pills_enabled")
        val pillTailscale = booleanPreferencesKey("pill_tailscale_enabled")
        val respectDnd = booleanPreferencesKey("respect_dnd_enabled")
        val notificationCooldown = intPreferencesKey("notification_cooldown_seconds")
        val notificationTtl = longPreferencesKey("notification_ttl_ms")
        val pillOrder = stringPreferencesKey("pill_order")
        val idleExtraWidgets = stringSetPreferencesKey("idle_extra_widgets")
        val appDrawerEntries = stringPreferencesKey("app_drawer_entries")
        val statusPulses = booleanPreferencesKey("status_pulses_enabled")
        val disabledStatusPulses = stringSetPreferencesKey("disabled_status_pulses")
        val entranceEffect = stringPreferencesKey("entrance_effect")
        val pillStyle = stringPreferencesKey("pill_style")
        val pillWidth = floatPreferencesKey("pill_width_dp")
        val pillHeight = floatPreferencesKey("pill_height_dp")
        val islandOffsetX = floatPreferencesKey("island_offset_x_dp")
        val islandOffsetY = floatPreferencesKey("island_offset_y_dp")
        val tickGlyph = stringPreferencesKey("tick_glyph")
        val tickShape = stringPreferencesKey("tick_shape")
        val tickColor = stringPreferencesKey("tick_color")
        // False on installs from before the per-slot LowBattery default: the old code persisted a
        // Check/Circle/Auto value for every slot, which must not mask the new Alert default.
        val tickDefaultsV2 = booleanPreferencesKey("tick_defaults_v2")
        val pillCustomizations = stringPreferencesKey("pill_customizations")
        val cardCustomizations = stringPreferencesKey("card_customizations")
        fun iconChoice(slot: IconSlot) = stringPreferencesKey("icon_choice_${slot.name}")
        fun iconColor(slot: IconSlot) = stringPreferencesKey("icon_color_${slot.name}")
        fun tickGlyph(slot: com.floatingisland.core.model.TickSlot) = stringPreferencesKey("tick_glyph_${slot.name}")
        fun tickShape(slot: com.floatingisland.core.model.TickSlot) = stringPreferencesKey("tick_shape_${slot.name}")
        fun tickColor(slot: com.floatingisland.core.model.TickSlot) = stringPreferencesKey("tick_color_${slot.name}")
    }

    private val _settings = MutableStateFlow(IslandSettings.DEFAULTS)
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    init {
        scope.launch {
            context.islandSettingsDataStore.data
                .catch { emit(emptyPreferences()) }
                .collect { prefs ->
                    val tickDefaultsV2 = prefs[Keys.tickDefaultsV2] == true
                    _settings.value = IslandSettings(
                        dynamicColor = prefs[Keys.dynamicColor] ?: IslandSettings.DEFAULTS.dynamicColor,
                        accentPalette = prefs[Keys.accentPalette].toEnum(AccentPalette.Default),
                        idleWidget = prefs[Keys.idleWidget].toEnum(IdleWidgetStyle.Both),
                        islandTopOffsetDp = prefs[Keys.topOffset] ?: IslandSettings.DEFAULTS.islandTopOffsetDp,
                        animationSpeed = prefs[Keys.animationSpeed] ?: IslandSettings.DEFAULTS.animationSpeed,
                        autoCollapseEnabled = prefs[Keys.autoCollapseEnabled] ?: IslandSettings.DEFAULTS.autoCollapseEnabled,
                        autoCollapseSeconds = prefs[Keys.autoCollapseSeconds] ?: IslandSettings.DEFAULTS.autoCollapseSeconds,
                        hapticsEnabled = prefs[Keys.hapticsEnabled] ?: IslandSettings.DEFAULTS.hapticsEnabled,
                        systemPanelsEnabled = prefs[Keys.systemPanelsEnabled] ?: IslandSettings.DEFAULTS.systemPanelsEnabled,
                        overlayEngine = prefs[Keys.overlayEngine].toEnum(OverlayEngine.Auto),
                        cameraHoleEnabled = prefs[Keys.cameraHoleEnabled] ?: IslandSettings.DEFAULTS.cameraHoleEnabled,
                        cameraHoleWidthDp = prefs[Keys.cameraHoleWidth] ?: IslandSettings.DEFAULTS.cameraHoleWidthDp,
                        cameraHoleHeightDp = prefs[Keys.cameraHoleHeight] ?: IslandSettings.DEFAULTS.cameraHoleHeightDp,
                        pillChargingEnabled = prefs[Keys.pillCharging] ?: IslandSettings.DEFAULTS.pillChargingEnabled,
                        alertFullChargeEnabled = prefs[Keys.alertFullCharge] ?: IslandSettings.DEFAULTS.alertFullChargeEnabled,
                        alertLowBatteryEnabled = prefs[Keys.alertLowBattery] ?: IslandSettings.DEFAULTS.alertLowBatteryEnabled,
                        pillMediaEnabled = prefs[Keys.pillMedia] ?: IslandSettings.DEFAULTS.pillMediaEnabled,
                        pillFlashlightEnabled = prefs[Keys.pillFlashlight] ?: IslandSettings.DEFAULTS.pillFlashlightEnabled,
                        pillNotificationsEnabled = prefs[Keys.pillNotifications] ?: IslandSettings.DEFAULTS.pillNotificationsEnabled,
                        pillVolumeEnabled = prefs[Keys.pillVolume] ?: IslandSettings.DEFAULTS.pillVolumeEnabled,
                        pillWeatherEnabled = prefs[Keys.pillWeather] ?: IslandSettings.DEFAULTS.pillWeatherEnabled,
                        pillBrowserEnabled = prefs[Keys.pillBrowser] ?: IslandSettings.DEFAULTS.pillBrowserEnabled,
                        pillNavigationEnabled = prefs[Keys.pillNavigation] ?: IslandSettings.DEFAULTS.pillNavigationEnabled,
                        pillCallsEnabled = prefs[Keys.pillCalls] ?: IslandSettings.DEFAULTS.pillCallsEnabled,
                        whatsappMessagesEnabled = prefs[Keys.whatsappMessages] ?: IslandSettings.DEFAULTS.whatsappMessagesEnabled,
                        whatsappCallsEnabled = prefs[Keys.whatsappCalls] ?: IslandSettings.DEFAULTS.whatsappCallsEnabled,
                        telegramMessagesEnabled = prefs[Keys.telegramMessages] ?: IslandSettings.DEFAULTS.telegramMessagesEnabled,
                        telegramCallsEnabled = prefs[Keys.telegramCalls] ?: IslandSettings.DEFAULTS.telegramCallsEnabled,
                        signalMessagesEnabled = prefs[Keys.signalMessages] ?: IslandSettings.DEFAULTS.signalMessagesEnabled,
                        signalCallsEnabled = prefs[Keys.signalCalls] ?: IslandSettings.DEFAULTS.signalCallsEnabled,
                        discordMessagesEnabled = prefs[Keys.discordMessages] ?: IslandSettings.DEFAULTS.discordMessagesEnabled,
                        discordCallsEnabled = prefs[Keys.discordCalls] ?: IslandSettings.DEFAULTS.discordCallsEnabled,
                        xNotificationsEnabled = prefs[Keys.xNotifications] ?: IslandSettings.DEFAULTS.xNotificationsEnabled,
                        instagramNotificationsEnabled = prefs[Keys.instagramNotifications] ?: IslandSettings.DEFAULTS.instagramNotificationsEnabled,
                        threadsNotificationsEnabled = prefs[Keys.threadsNotifications] ?: IslandSettings.DEFAULTS.threadsNotificationsEnabled,
                        facebookNotificationsEnabled = prefs[Keys.facebookNotifications] ?: IslandSettings.DEFAULTS.facebookNotificationsEnabled,
                        tiktokNotificationsEnabled = prefs[Keys.tiktokNotifications] ?: IslandSettings.DEFAULTS.tiktokNotificationsEnabled,
                        linkedinNotificationsEnabled = prefs[Keys.linkedinNotifications] ?: IslandSettings.DEFAULTS.linkedinNotificationsEnabled,
                        redditNotificationsEnabled = prefs[Keys.redditNotifications] ?: IslandSettings.DEFAULTS.redditNotificationsEnabled,
                        pinterestNotificationsEnabled = prefs[Keys.pinterestNotifications] ?: IslandSettings.DEFAULTS.pinterestNotificationsEnabled,
                        blueskyNotificationsEnabled = prefs[Keys.blueskyNotifications] ?: IslandSettings.DEFAULTS.blueskyNotificationsEnabled,
                        mastodonNotificationsEnabled = prefs[Keys.mastodonNotifications] ?: IslandSettings.DEFAULTS.mastodonNotificationsEnabled,
                        idlePillEnabled = prefs[Keys.idlePill] ?: IslandSettings.DEFAULTS.idlePillEnabled,
                        lockPillsEnabled = prefs[Keys.lockPills] ?: IslandSettings.DEFAULTS.lockPillsEnabled,
                        tailscalePillEnabled = prefs[Keys.pillTailscale] ?: IslandSettings.DEFAULTS.tailscalePillEnabled,
                        respectDndEnabled = prefs[Keys.respectDnd] ?: IslandSettings.DEFAULTS.respectDndEnabled,
                        notificationCooldownSeconds = prefs[Keys.notificationCooldown] ?: IslandSettings.DEFAULTS.notificationCooldownSeconds,
                        notificationTtlMs = prefs[Keys.notificationTtl] ?: IslandSettings.DEFAULTS.notificationTtlMs,
                        pillOrder = prefs[Keys.pillOrder].orEmpty().split(',').filter { it.isNotBlank() },
                        idleExtraWidgets = prefs[Keys.idleExtraWidgets] ?: IslandSettings.DEFAULTS.idleExtraWidgets,
                        appDrawerEntries = prefs[Keys.appDrawerEntries]
                            ?.split(',')
                            ?.let { AppDrawerSelection.normalize(it) }
                            ?: IslandSettings.DEFAULTS.appDrawerEntries,
                        statusPulsesEnabled = prefs[Keys.statusPulses] ?: IslandSettings.DEFAULTS.statusPulsesEnabled,
                        disabledStatusPulses = prefs[Keys.disabledStatusPulses] ?: IslandSettings.DEFAULTS.disabledStatusPulses,
                        entranceEffect = prefs[Keys.entranceEffect].toEnum(EntranceEffect.None),
                        pillStyle = prefs[Keys.pillStyle].toEnum(PillStyle.Solid),
                        pillWidthDp = prefs[Keys.pillWidth]?.takeIf { it > 0f },
                        pillHeightDp = prefs[Keys.pillHeight]?.takeIf { it > 0f },
                        islandOffsetXDp = prefs[Keys.islandOffsetX] ?: 0f,
                        islandOffsetYDp = prefs[Keys.islandOffsetY] ?: 0f,
                        tickGlyph = prefs[Keys.tickGlyph].toEnum(TickGlyph.Check),
                        tickShape = prefs[Keys.tickShape].toEnum(TickShape.Circle),
                        tickColor = prefs[Keys.tickColor].toEnum(IconColorOption.Auto),
                        iconChoices = IconSlot.entries.mapNotNull { slot ->
                            val id = prefs[Keys.iconChoice(slot)] ?: return@mapNotNull null
                            // Ignore unknown/stale ids: the slot then falls back to its designed default.
                            if (slot.options.none { it.id == id }) null else slot to id
                        }.toMap(),
                        iconColors = IconSlot.entries.mapNotNull { slot ->
                            val color = prefs[Keys.iconColor(slot)].toEnumOrNull<IconColorOption>() ?: return@mapNotNull null
                            if (color == IconColorOption.Auto) null else slot to color
                        }.toMap(),
                        tickStyles = TickSlot.entries.mapNotNull { slot ->
                            val glyph = prefs[Keys.tickGlyph(slot)].toEnumOrNull<TickGlyph>()
                            val shape = prefs[Keys.tickShape(slot)].toEnumOrNull<TickShape>()
                            val color = prefs[Keys.tickColor(slot)].toEnumOrNull<IconColorOption>()
                            if (glyph == null && shape == null && color == null) return@mapNotNull null
                            val defaultStyle = slot.defaultTickStyle()
                            val style = TickStyle(
                                glyph = glyph ?: defaultStyle.glyph,
                                shape = shape ?: TickShape.Circle,
                                color = color ?: IconColorOption.Auto,
                            )
                            val legacyLowBatteryCheck = !tickDefaultsV2 && slot == TickSlot.LowBattery && style == TickStyle()
                            if (style == defaultStyle || legacyLowBatteryCheck) null else slot to style
                        }.toMap(),
                        pillCustomizations = decodePillCustomizations(prefs[Keys.pillCustomizations].orEmpty()),
                        cardCustomizations = decodeCardCustomizations(prefs[Keys.cardCustomizations].orEmpty()),
                    )
                }
        }
    }

    /** Applies [transform] immediately and persists the result. */
    fun update(transform: (IslandSettings) -> IslandSettings) {
        val next = transform(_settings.value).let {
            it.copy(
                islandTopOffsetDp = it.normalizedTopOffsetDp,
                animationSpeed = it.animationSpeed.coerceIn(0.2f, 2f),
                autoCollapseSeconds = it.autoCollapseSeconds.coerceIn(
                    IslandSettings.AUTO_COLLAPSE_MIN_SECONDS,
                    IslandSettings.AUTO_COLLAPSE_MAX_SECONDS,
                ),
                cameraHoleWidthDp = it.normalizedCameraHoleWidthDp,
                cameraHoleHeightDp = it.normalizedCameraHoleHeightDp,
                islandOffsetXDp = it.normalizedIslandOffsetXDp,
                islandOffsetYDp = it.normalizedIslandOffsetYDp,
                pillWidthDp = it.normalizedPillWidthDp,
                pillHeightDp = it.normalizedPillHeightDp,
                notificationCooldownSeconds = it.normalizedNotificationCooldownSeconds,
                notificationTtlMs = it.normalizedNotificationTtlMs,
                pillOrder = it.normalizedPillOrder.kinds.map { kind -> kind.name },
                idleExtraWidgets = it.normalizedExtraIdleWidgets,
                appDrawerEntries = it.normalizedAppDrawerEntries,
            )
        }
        _settings.value = next
        scope.launch {
            runCatching {
                context.islandSettingsDataStore.edit { prefs ->
                    prefs[Keys.dynamicColor] = next.dynamicColor
                    prefs[Keys.accentPalette] = next.accentPalette.name
                    prefs[Keys.idleWidget] = next.idleWidget.name
                    prefs[Keys.topOffset] = next.islandTopOffsetDp
                    prefs[Keys.animationSpeed] = next.animationSpeed
                    prefs[Keys.autoCollapseEnabled] = next.autoCollapseEnabled
                    prefs[Keys.autoCollapseSeconds] = next.autoCollapseSeconds
                    prefs[Keys.hapticsEnabled] = next.hapticsEnabled
                    prefs[Keys.systemPanelsEnabled] = next.systemPanelsEnabled
                    prefs[Keys.overlayEngine] = next.overlayEngine.name
                    prefs[Keys.cameraHoleEnabled] = next.cameraHoleEnabled
                    prefs[Keys.cameraHoleWidth] = next.cameraHoleWidthDp
                    prefs[Keys.cameraHoleHeight] = next.cameraHoleHeightDp
                    prefs[Keys.pillCharging] = next.pillChargingEnabled
                    prefs[Keys.alertFullCharge] = next.alertFullChargeEnabled
                    prefs[Keys.alertLowBattery] = next.alertLowBatteryEnabled
                    prefs[Keys.pillMedia] = next.pillMediaEnabled
                    prefs[Keys.pillFlashlight] = next.pillFlashlightEnabled
                    prefs[Keys.pillNotifications] = next.pillNotificationsEnabled
                    prefs[Keys.pillVolume] = next.pillVolumeEnabled
                    prefs[Keys.pillWeather] = next.pillWeatherEnabled
                    prefs[Keys.pillBrowser] = next.pillBrowserEnabled
                    prefs[Keys.pillNavigation] = next.pillNavigationEnabled
                    prefs[Keys.pillCalls] = next.pillCallsEnabled
                    prefs[Keys.whatsappMessages] = next.whatsappMessagesEnabled
                    prefs[Keys.whatsappCalls] = next.whatsappCallsEnabled
                    prefs[Keys.telegramMessages] = next.telegramMessagesEnabled
                    prefs[Keys.telegramCalls] = next.telegramCallsEnabled
                    prefs[Keys.signalMessages] = next.signalMessagesEnabled
                    prefs[Keys.signalCalls] = next.signalCallsEnabled
                    prefs[Keys.discordMessages] = next.discordMessagesEnabled
                    prefs[Keys.discordCalls] = next.discordCallsEnabled
                    prefs[Keys.xNotifications] = next.xNotificationsEnabled
                    prefs[Keys.instagramNotifications] = next.instagramNotificationsEnabled
                    prefs[Keys.threadsNotifications] = next.threadsNotificationsEnabled
                    prefs[Keys.facebookNotifications] = next.facebookNotificationsEnabled
                    prefs[Keys.tiktokNotifications] = next.tiktokNotificationsEnabled
                    prefs[Keys.linkedinNotifications] = next.linkedinNotificationsEnabled
                    prefs[Keys.redditNotifications] = next.redditNotificationsEnabled
                    prefs[Keys.pinterestNotifications] = next.pinterestNotificationsEnabled
                    prefs[Keys.blueskyNotifications] = next.blueskyNotificationsEnabled
                    prefs[Keys.mastodonNotifications] = next.mastodonNotificationsEnabled
                    prefs[Keys.idlePill] = next.idlePillEnabled
                    prefs[Keys.lockPills] = next.lockPillsEnabled
                    prefs[Keys.pillTailscale] = next.tailscalePillEnabled
                    prefs[Keys.respectDnd] = next.respectDndEnabled
                    prefs[Keys.notificationCooldown] = next.notificationCooldownSeconds
                    prefs[Keys.notificationTtl] = next.notificationTtlMs
                    prefs[Keys.pillOrder] = next.pillOrder.joinToString(",")
                    prefs[Keys.idleExtraWidgets] = next.idleExtraWidgets
                    prefs[Keys.appDrawerEntries] = next.appDrawerEntries.joinToString(",")
                    prefs[Keys.statusPulses] = next.statusPulsesEnabled
                    prefs[Keys.disabledStatusPulses] = next.disabledStatusPulses
                    prefs[Keys.entranceEffect] = next.entranceEffect.name
                    prefs[Keys.pillStyle] = next.pillStyle.name
                    prefs[Keys.pillWidth] = next.normalizedPillWidthDp ?: -1f
                    prefs[Keys.pillHeight] = next.normalizedPillHeightDp ?: -1f
                    prefs[Keys.islandOffsetX] = next.normalizedIslandOffsetXDp
                    prefs[Keys.islandOffsetY] = next.normalizedIslandOffsetYDp
                    prefs[Keys.tickGlyph] = next.tickGlyph.name
                    prefs[Keys.tickShape] = next.tickShape.name
                    prefs[Keys.tickColor] = next.tickColor.name
                    prefs[Keys.tickDefaultsV2] = true
                    prefs[Keys.pillCustomizations] = encodePillCustomizations(next.pillCustomizations)
                    prefs[Keys.cardCustomizations] = encodeCardCustomizations(next.cardCustomizations)
                    IconSlot.entries.forEach { slot ->
                        prefs[Keys.iconChoice(slot)] = next.iconOptionId(slot)
                        prefs[Keys.iconColor(slot)] = next.iconColorOption(slot).name
                    }
                    com.floatingisland.core.model.TickSlot.entries.forEach { slot ->
                        val style = next.tickStyleFor(slot)
                        prefs[Keys.tickGlyph(slot)] = style.glyph.name
                        prefs[Keys.tickShape(slot)] = style.shape.name
                        prefs[Keys.tickColor(slot)] = style.color.name
                    }
                }
            }
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(fallback: T): T =
        toEnumOrNull<T>() ?: fallback

    private inline fun <reified T : Enum<T>> String?.toEnumOrNull(): T? =
        if (this == null) null else runCatching { enumValueOf<T>(this) }.getOrNull()
}
