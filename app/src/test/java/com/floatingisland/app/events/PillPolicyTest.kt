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

    /** Every optional pill/notification switch on (defaults only keep the essentials). */
    private val allOn = IslandSettings(
        pillNotificationsEnabled = true,
        pillBrowserEnabled = true,
        pillNavigationEnabled = true,
        whatsappMessagesEnabled = true,
        whatsappCallsEnabled = true,
        telegramMessagesEnabled = true,
        telegramCallsEnabled = true,
        tailscalePillEnabled = true,
    )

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
        assertTrue(PillPolicy.notificationAllowed("com.whatsapp", off.copy(whatsappMessagesEnabled = true)))

        val browserOnly = allOn.copy(pillBrowserEnabled = false, pillNavigationEnabled = true)
        assertFalse(PillPolicy.notificationAllowed("com.android.chrome", browserOnly))
        assertTrue(PillPolicy.notificationAllowed("com.google.android.apps.maps", browserOnly))

        // R48 defaults: both notification categories are opt-in (off by default).
        val defaults = IslandSettings.DEFAULTS
        assertFalse(PillPolicy.notificationAllowed("com.android.chrome", defaults))
        assertFalse(PillPolicy.notificationAllowed("com.google.android.apps.maps", defaults))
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
        val defaults = allOn

        assertTrue(PillPolicy.isItemEnabled(chrome, defaults))
        assertFalse(PillPolicy.isItemEnabled(chrome, defaults.copy(pillBrowserEnabled = false)))
        // Each category has its own switch: generic Notifications never gates browser, navigation or chat.
        assertTrue(PillPolicy.isItemEnabled(chrome, defaults.copy(pillNotificationsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(maps, defaults.copy(pillNavigationEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(maps, defaults.copy(pillNotificationsEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(chat, defaults.copy(pillNotificationsEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(chat, defaults.copy(pillBrowserEnabled = false, pillNavigationEnabled = false)))
        // Generic ("Other") notifications depend on the Notificaciones switch.
        val generic = NotificationItem(key = "notification:com.android.shell", sender = "S", message = "M")
        assertTrue(PillPolicy.isItemEnabled(generic, defaults))
        assertFalse(PillPolicy.isItemEnabled(generic, defaults.copy(pillNotificationsEnabled = false)))
    }

    @Test
    fun `status pulse master switch and per-status checkboxes gate each status on its own`() {
        val defaults = IslandSettings.DEFAULTS
        // R48 defaults: only the essentials pulse; the rest are opt-in.
        for (status in listOf(SystemStatus.Wifi, SystemStatus.Headphones, SystemStatus.Bluetooth, SystemStatus.Airplane, SystemStatus.Dnd)) {
            assertTrue("${status.name} should pulse by default", PillPolicy.statusPulseEnabled(status, defaults))
        }
        for (status in listOf(SystemStatus.Location, SystemStatus.Usb, SystemStatus.MobileData)) {
            assertFalse("${status.name} should be opt-in", PillPolicy.statusPulseEnabled(status, defaults))
        }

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
        val allEnabled = defaults.copy(disabledStatusPulses = emptySet())
        val stale = defaults.copy(disabledStatusPulses = setOf("NotAStatus"))
        assertTrue(PillPolicy.statusPulseEnabled(SystemStatus.Usb, stale))
        for (status in SystemStatus.entries) assertTrue(PillPolicy.statusPulseEnabled(status, allEnabled))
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
        assertTrue(PillPolicy.notificationAllowed("com.android.chrome", allOn.copy(whatsappMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("com.whatsapp.w4b", allOn.copy(whatsappMessagesEnabled = true)))

        val waMessage = NotificationItem(key = "notification:com.whatsapp", sender = "S", message = "M")
        assertFalse(PillPolicy.isItemEnabled(waMessage, defaults.copy(whatsappMessagesEnabled = false)))
        // WhatsApp messages work even with the generic Notificaciones switch off.
        assertTrue(PillPolicy.isItemEnabled(waMessage, defaults.copy(pillNotificationsEnabled = false)))

        val phoneCall = CallItem(key = "call", state = CallState.Ringing)
        val waCall = CallItem(key = "call:whatsapp", origin = CallOrigin.WhatsApp, state = CallState.Ringing)
        assertTrue(PillPolicy.isItemEnabled(phoneCall, allOn))
        assertTrue(PillPolicy.isItemEnabled(waCall, allOn))
        assertFalse(PillPolicy.isItemEnabled(phoneCall, allOn.copy(pillCallsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(waCall, allOn.copy(pillCallsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(waCall, allOn.copy(whatsappCallsEnabled = false)))
        // Turning WhatsApp messages off must not hide WhatsApp calls (and vice versa).
        assertTrue(PillPolicy.isItemEnabled(waCall, allOn.copy(whatsappMessagesEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(phoneCall, allOn.copy(whatsappCallsEnabled = false)))
        // R48: WhatsApp calls are opt-in by default, WhatsApp messages are on.
        assertFalse(PillPolicy.isItemEnabled(waCall, defaults))
        assertTrue(PillPolicy.isItemEnabled(NotificationItem(key = "notification:com.whatsapp", sender = "S", message = "M"), defaults))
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
        assertTrue(PillPolicy.notificationAllowed("com.whatsapp", allOn.copy(telegramMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("com.android.chrome", allOn.copy(telegramMessagesEnabled = false)))
        assertTrue(PillPolicy.notificationAllowed("org.telegram.messenger", allOn.copy(whatsappMessagesEnabled = false)))

        val phoneCall = CallItem(key = "call", state = CallState.Ringing)
        val telegramCall = CallItem(key = "call:telegram", origin = CallOrigin.Telegram, state = CallState.Ringing)
        assertTrue(PillPolicy.isItemEnabled(telegramCall, allOn))
        assertFalse(PillPolicy.isItemEnabled(telegramCall, allOn.copy(pillCallsEnabled = false)))
        assertFalse(PillPolicy.isItemEnabled(telegramCall, allOn.copy(telegramCallsEnabled = false)))
        // Turning Telegram messages off must not hide Telegram calls (and vice versa).
        assertTrue(PillPolicy.isItemEnabled(telegramCall, allOn.copy(telegramMessagesEnabled = false)))
        assertTrue(PillPolicy.isItemEnabled(phoneCall, allOn.copy(telegramCallsEnabled = false)))
        // R48: Telegram calls are opt-in by default, Telegram messages are on.
        assertFalse(PillPolicy.isItemEnabled(telegramCall, defaults))
        // R56: the resting Idle pill is gated by its own switch too, so it is pruned from queues when off.
        assertTrue(PillPolicy.isItemEnabled(IdleItem(), defaults))
        assertFalse(PillPolicy.isItemEnabled(IdleItem(), defaults.copy(idlePillEnabled = false)))
    }
}
