package com.floatingisland.app.events

import com.floatingisland.app.data.IslandSettings
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.VolumeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PillPolicyTest {

    private val music = MusicItem(
        title = "Song", artist = "Artist", positionMs = 0L, durationMs = 180_000L, isPlaying = true,
        accent = 0xFF000000, accentSecondary = 0xFF000000,
    )

    @Test
    fun `classifies browser and navigation packages`() {
        assertEquals(NotificationCategory.Browser, PillPolicy.categoryOf("com.android.chrome"))
        assertEquals(NotificationCategory.Browser, PillPolicy.categoryOf("org.mozilla.firefox"))
        assertEquals(NotificationCategory.Browser, PillPolicy.categoryOf("com.microsoft.emmx"))
        assertEquals(NotificationCategory.Browser, PillPolicy.categoryOf("com.sec.android.app.sbrowser"))
        assertEquals(NotificationCategory.Browser, PillPolicy.categoryOf("com.example.mybrowser"))
        assertEquals(NotificationCategory.Navigation, PillPolicy.categoryOf("com.google.android.apps.maps"))
        assertEquals(NotificationCategory.Navigation, PillPolicy.categoryOf("com.waze"))
        assertEquals(NotificationCategory.Navigation, PillPolicy.categoryOf("com.example.navigator"))
        assertEquals(NotificationCategory.Other, PillPolicy.categoryOf("com.whatsapp"))
        assertEquals(NotificationCategory.Other, PillPolicy.categoryOf("com.android.shell"))
    }

    @Test
    fun `browser and navigation notification switches gate only their categories`() {
        val off = IslandSettings(pillBrowserEnabled = false, pillNavigationEnabled = false)
        assertFalse(PillPolicy.notificationAllowed("com.android.chrome", off))
        assertFalse(PillPolicy.notificationAllowed("com.google.android.apps.maps", off))
        assertTrue(PillPolicy.notificationAllowed("com.whatsapp", off))

        val browserOnly = IslandSettings(pillBrowserEnabled = false, pillNavigationEnabled = true)
        assertFalse(PillPolicy.notificationAllowed("com.android.chrome", browserOnly))
        assertTrue(PillPolicy.notificationAllowed("com.google.android.apps.maps", browserOnly))

        val defaults = IslandSettings.DEFAULTS
        assertTrue(PillPolicy.notificationAllowed("com.android.chrome", defaults))
        assertTrue(PillPolicy.notificationAllowed("com.google.android.apps.maps", defaults))
    }

    @Test
    fun `item switches gate each real pill type`() {
        val defaults = IslandSettings.DEFAULTS
        assertTrue(PillPolicy.isItemEnabled(ChargingItem(percent = 50, isCharging = true), defaults))
        assertTrue(PillPolicy.isItemEnabled(music, defaults))
        assertTrue(PillPolicy.isItemEnabled(FlashlightItem(isOn = true), defaults))
        assertTrue(PillPolicy.isItemEnabled(VolumeItem(), defaults))
        assertTrue(PillPolicy.isItemEnabled(IdleItem(), defaults))

        assertFalse(PillPolicy.isItemEnabled(ChargingItem(percent = 50, isCharging = true), defaults.copy(pillChargingEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(music, defaults.copy(pillMediaEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(FlashlightItem(isOn = true), defaults.copy(pillFlashlightEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(VolumeItem(), defaults.copy(pillVolumeEnabled = false)))
        assertTrue(
            PillPolicy.isItemEnabled(
                IdleItem(),
                defaults.copy(
                    pillChargingEnabled = false,
                    pillMediaEnabled = false,
                    pillFlashlightEnabled = false,
                    pillVolumeEnabled = false,
                    pillNotificationsEnabled = false,
                )
            )
        )
    }

    @Test
    fun `notification items respect both the global and the category switch`() {
        val chrome = NotificationItem(key = "notification:com.android.chrome", sender = "S", message = "M")
        val maps = NotificationItem(key = "notification:com.google.android.apps.maps", sender = "S", message = "M")
        val chat = NotificationItem(key = "notification:com.whatsapp", sender = "S", message = "M")
        val defaults = IslandSettings.DEFAULTS

        assertTrue(PillPolicy.isItemEnabled(chrome, defaults))
        assertFalse(PillPolicy.isItemEnabled(chrome, defaults.copy(pillBrowserEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(chrome, defaults.copy(pillNotificationsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(maps, defaults.copy(pillNavigationEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(chat, defaults.copy(pillNotificationsEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(chat, defaults.copy(pillBrowserEnabled = false, pillNavigationEnabled = false)))
    }

    @Test
    fun `status pulse master switch and per-status checkboxes gate each status on its own`() {
        val defaults = IslandSettings.DEFAULTS
        // Defaults: every status pulse is enabled (empty unchecked set).
        assertTrue(defaults.disabledStatusPulses.isEmpty())
        for (status in SystemStatus.entries) assertTrue(PillPolicy.statusPulseEnabled(status, defaults))

        // Uncheck GPS and Wi-Fi: only those two are silenced, the rest keep pulsing.
        val custom = defaults.copy(
            disabledStatusPulses = setOf(SystemStatus.Location.name, SystemStatus.Wifi.name),
        )
        assertFalse(PillPolicy.statusPulseEnabled(SystemStatus.Location, custom))
        assertFalse(PillPolicy.statusPulseEnabled(SystemStatus.Wifi, custom))
        assertTrue(PillPolicy.statusPulseEnabled(SystemStatus.Usb, custom))
        assertTrue(PillPolicy.statusPulseEnabled(SystemStatus.Bluetooth, custom))
        assertTrue(PillPolicy.statusPulseEnabled(SystemStatus.Headphones, custom))

        // Master switch off silences everything, even statuses that are not unchecked individually.
        val masterOff = custom.copy(statusPulsesEnabled = false)
        for (status in SystemStatus.entries) assertFalse(PillPolicy.statusPulseEnabled(status, masterOff))

        // "Quitar todos" (every name disabled): none pulses while the master switch stays on.
        val none = defaults.copy(disabledStatusPulses = SystemStatus.entries.map { it.name }.toSet())
        for (status in SystemStatus.entries) assertFalse(PillPolicy.statusPulseEnabled(status, none))

        // Unknown/stale names never break anything; every status has its own non-blank Spanish label.
        val stale = defaults.copy(disabledStatusPulses = setOf("NotAStatus"))
        assertTrue(PillPolicy.statusPulseEnabled(SystemStatus.Usb, stale))
        assertEquals(13, SystemStatus.entries.size)
        assertEquals(13, SystemStatus.entries.map { it.label }.toSet().size)
        assertTrue(SystemStatus.entries.all { it.label.isNotBlank() })
        assertEquals("Ubicación (GPS)", SystemStatus.Location.label)
        assertEquals("Wi‑Fi", SystemStatus.Wifi.label)
        assertEquals("USB", SystemStatus.Usb.label)
    }

    @Test
    fun `whatsapp switches gate only whatsapp messages and calls`() {
        val defaults = IslandSettings.DEFAULTS
        assertFalse(PillPolicy.notificationAllowed("com.whatsapp", defaults.copy(whatsappMessagesEnabled = false)))
        assertFalse(PillPolicy.notificationAllowed("com.whatsapp.w4b", defaults.copy(whatsappMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("com.android.chrome", defaults.copy(whatsappMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("com.whatsapp.w4b", defaults.copy(whatsappMessagesEnabled = true)))

        val waMessage = NotificationItem(key = "notification:com.whatsapp", sender = "S", message = "M")
        assertFalse(PillPolicy.isItemEnabled(waMessage, defaults.copy(whatsappMessagesEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(waMessage, defaults.copy(pillNotificationsEnabled = false)))

        val phoneCall = CallItem(key = "call", state = CallState.Ringing)
        val waCall = CallItem(key = "call:whatsapp", origin = CallOrigin.WhatsApp, state = CallState.Ringing)
        assertTrue(PillPolicy.isItemEnabled(phoneCall, defaults))
        assertTrue(PillPolicy.isItemEnabled(waCall, defaults))
        assertFalse(PillPolicy.isItemEnabled(phoneCall, defaults.copy(pillCallsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(waCall, defaults.copy(pillCallsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(waCall, defaults.copy(whatsappCallsEnabled = false)))
        // Turning WhatsApp messages off must not hide WhatsApp calls (and vice versa).
        assertTrue(PillPolicy.isItemEnabled(waCall, defaults.copy(whatsappMessagesEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(phoneCall, defaults.copy(whatsappCallsEnabled = false)))
    }

    @Test
    fun `telegram switches gate only telegram messages and calls`() {
        val defaults = IslandSettings.DEFAULTS
        // Messages: real Telegram packages (official, X, Plus) follow telegramMessagesEnabled.
        assertFalse(PillPolicy.notificationAllowed("org.telegram.messenger", defaults.copy(telegramMessagesEnabled = false)))
        assertFalse(PillPolicy.notificationAllowed("org.thunderdog.challegram", defaults.copy(telegramMessagesEnabled = false)))
        assertFalse(PillPolicy.notificationAllowed("org.telegram.plus", defaults.copy(telegramMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("org.telegram.messenger", defaults))
        assertTrue(PillPolicy.isItemEnabled(NotificationItem(key = "notification:org.telegram.messenger", sender = "S", message = "M"), defaults))
        assertFalse(PillPolicy.isItemEnabled(NotificationItem(key = "notification:org.telegram.messenger", sender = "S", message = "M"), defaults.copy(telegramMessagesEnabled = false)))
        // The Telegram switch never affects WhatsApp or other apps (and vice versa).
        assertTrue(PillPolicy.notificationAllowed("com.whatsapp", defaults.copy(telegramMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("com.android.chrome", defaults.copy(telegramMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("org.telegram.messenger", defaults.copy(whatsappMessagesEnabled = false)))

        val phoneCall = CallItem(key = "call", state = CallState.Ringing)
        val telegramCall = CallItem(key = "call:telegram", origin = CallOrigin.Telegram, state = CallState.Ringing)
        assertTrue(PillPolicy.isItemEnabled(telegramCall, defaults))
        assertFalse(PillPolicy.isItemEnabled(telegramCall, defaults.copy(pillCallsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(telegramCall, defaults.copy(telegramCallsEnabled = false)))
        // Turning Telegram messages off must not hide Telegram calls (and vice versa).
        assertTrue(PillPolicy.isItemEnabled(telegramCall, defaults.copy(telegramMessagesEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(phoneCall, defaults.copy(telegramCallsEnabled = false)))
    }
}
