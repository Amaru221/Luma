package com.floatingisland.app.events

import com.floatingisland.app.data.IslandSettings
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.VolumeItem
import java.util.Locale

/** Notification category used by the home-page pill toggles. */
enum class NotificationCategory { Browser, Navigation, Other }

/**
 * Pure policy deciding which real pills/notifications the overlay is allowed to show according to the
 * home-page feature switches. Keeping it Android-free makes every rule unit-testable.
 */
object PillPolicy {

    private val BROWSER_PACKAGES = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "org.mozilla.focus",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.sec.android.app.sbrowser",
        "com.duckduckgo.mobile.android",
        "com.android.browser",
        "com.kiwibrowser.browser",
        "com.vivaldi.browser",
        "com.ecosia.android",
    )

    private val NAVIGATION_PACKAGES = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "com.mapfactor.navigator",
        "com.sygic.aura",
        "com.navitel",
        "com.here.app.maps",
        "com.tomtom.gplay.navapp",
        "com.google.android.projection.gearhead",
    )

    fun categoryOf(packageName: String): NotificationCategory {
        val pkg = packageName.lowercase(Locale.US)
        if (pkg in NAVIGATION_PACKAGES || pkg.contains("maps") || pkg.contains("waze") ||
            pkg.contains("navigator") || pkg.contains("tomtom") || pkg.contains("sygic") ||
            pkg.contains("navitel") || pkg.contains("gearhead")
        ) {
            return NotificationCategory.Navigation
        }
        if (pkg in BROWSER_PACKAGES || pkg.contains("browser") || pkg.contains("chrome") ||
            pkg.contains("firefox") || pkg.contains("opera") || pkg.contains("brave") ||
            pkg.contains("vivaldi") || pkg.contains("duckduckgo") || pkg.contains("emmx") ||
            pkg.contains("ecosia") || pkg.contains("sbrowser")
        ) {
            return NotificationCategory.Browser
        }
        return NotificationCategory.Other
    }

    /** Chat/social apps have their own switch and never depend on the generic Notifications toggle. */
    fun isChatPackage(packageName: String): Boolean =
        VoipKits.all.any { it.isAppPackage(packageName) } ||
            SocialKits.all.any { it.isAppPackage(packageName) }

    /**
     * True when notifications from [packageName] may be shown with the current feature switches.
     * Each category has its own switch: WhatsApp/Telegram/Signal/Discord messages, browser, navigation
     * and generic notifications ("Notificaciones"); chat apps work even when the generic Notifications
     * switch is off.
     */
    fun notificationAllowed(packageName: String, settings: IslandSettings): Boolean {
        if (WhatsAppKit.isWhatsAppPackage(packageName)) return settings.whatsappMessagesEnabled
        if (TelegramKit.isTelegramPackage(packageName)) return settings.telegramMessagesEnabled
        if (SignalKit.isSignalPackage(packageName)) return settings.signalMessagesEnabled
        if (DiscordKit.isDiscordPackage(packageName)) return settings.discordMessagesEnabled
        if (XKit.isXPackage(packageName)) return settings.xNotificationsEnabled
        if (InstagramKit.isInstagramPackage(packageName)) return settings.instagramNotificationsEnabled
        if (ThreadsKit.isAppPackage(packageName)) return settings.threadsNotificationsEnabled
        if (FacebookKit.isAppPackage(packageName)) return settings.facebookNotificationsEnabled
        if (TikTokKit.isAppPackage(packageName)) return settings.tiktokNotificationsEnabled
        if (LinkedInKit.isAppPackage(packageName)) return settings.linkedinNotificationsEnabled
        if (RedditKit.isAppPackage(packageName)) return settings.redditNotificationsEnabled
        if (PinterestKit.isAppPackage(packageName)) return settings.pinterestNotificationsEnabled
        if (BlueskyKit.isAppPackage(packageName)) return settings.blueskyNotificationsEnabled
        if (MastodonKit.isAppPackage(packageName)) return settings.mastodonNotificationsEnabled
        return when (categoryOf(packageName)) {
            NotificationCategory.Browser -> settings.pillBrowserEnabled
            NotificationCategory.Navigation -> settings.pillNavigationEnabled
            NotificationCategory.Other -> settings.pillNotificationsEnabled
        }
    }

    /**
     * True when [status] may be shown as a compact pulse: the master «Avisos de estado del sistema»
     * switch is on and the user has not unchecked that particular status in the Home checkbox list.
     */
    fun statusPulseEnabled(status: SystemStatus, settings: IslandSettings): Boolean =
        settings.statusPulsesEnabled && status.name !in settings.disabledStatusPulses

    /** True when a live [item] corresponds to a pill type enabled on the home page. */
    fun isItemEnabled(item: IslandItem, settings: IslandSettings): Boolean = when (item) {
        is com.floatingisland.core.model.CallItem -> settings.pillCallsEnabled && when (item.origin) {
            com.floatingisland.core.model.CallOrigin.WhatsApp -> settings.whatsappCallsEnabled
            com.floatingisland.core.model.CallOrigin.Telegram -> settings.telegramCallsEnabled
            com.floatingisland.core.model.CallOrigin.Signal -> settings.signalCallsEnabled
            com.floatingisland.core.model.CallOrigin.Discord -> settings.discordCallsEnabled
            com.floatingisland.core.model.CallOrigin.Phone -> true
        }
        is com.floatingisland.core.model.TailscaleItem -> settings.tailscalePillEnabled
        is ChargingItem -> settings.pillChargingEnabled
        is MusicItem -> settings.pillMediaEnabled
        is FlashlightItem -> settings.pillFlashlightEnabled
        is VolumeItem -> settings.pillVolumeEnabled
        is NotificationItem -> notificationAllowed(item.key.removePrefix("notification:"), settings)
        is com.floatingisland.core.model.IdleItem -> settings.idlePillEnabled
        else -> true
    }
}
