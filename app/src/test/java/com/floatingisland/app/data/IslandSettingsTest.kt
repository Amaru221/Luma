package com.floatingisland.app.data

import com.floatingisland.app.events.SystemStatus
import com.floatingisland.core.motion.IslandDimens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandSettingsTest {

    @Test
    fun `defaults keep the original look and behaviour`() {
        val d = IslandSettings.DEFAULTS
        assertTrue(d.dynamicColor)
        assertEquals(AccentPalette.Default, d.accentPalette)
        assertEquals(IdleWidgetStyle.Both, d.idleWidget)
        assertEquals(12f, d.islandTopOffsetDp, 0f)
        assertEquals(1f, d.animationSpeed, 0f)
        assertFalse(d.autoCollapseEnabled)
        assertEquals(7, d.autoCollapseSeconds)
        assertTrue(d.hapticsEnabled)
        assertTrue(d.systemPanelsEnabled)
        assertEquals(OverlayEngine.Auto, d.overlayEngine)
        // R48: only the essential pills/alerts are on by default; the rest are opt-in.
        assertTrue(d.pillChargingEnabled)
        assertFalse(d.alertFullChargeEnabled)
        assertTrue(d.alertLowBatteryEnabled)
        assertTrue(d.pillMediaEnabled)
        assertTrue(d.pillFlashlightEnabled)
        assertFalse(d.pillNotificationsEnabled)
        assertTrue(d.pillVolumeEnabled)
        assertFalse(d.pillWeatherEnabled)
        assertFalse(d.pillBrowserEnabled)
        assertFalse(d.pillNavigationEnabled)
        assertTrue(d.pillCallsEnabled)
        assertTrue(d.whatsappMessagesEnabled)
        assertFalse(d.whatsappCallsEnabled)
        assertTrue(d.telegramMessagesEnabled)
        assertFalse(d.telegramCallsEnabled)
        assertTrue(d.xNotificationsEnabled)
        assertTrue(d.instagramNotificationsEnabled)
        assertTrue(d.threadsNotificationsEnabled)
        assertTrue(d.facebookNotificationsEnabled)
        assertTrue(d.tiktokNotificationsEnabled)
        assertTrue(d.linkedinNotificationsEnabled)
        assertTrue(d.redditNotificationsEnabled)
        assertTrue(d.pinterestNotificationsEnabled)
        assertTrue(d.blueskyNotificationsEnabled)
        assertTrue(d.mastodonNotificationsEnabled)
        assertFalse(d.tailscalePillEnabled)
        // N2: DND respect on by default; cooldown off and the original 6.5 s notification TTL preserved.
        assertTrue(d.respectDndEnabled)
        assertEquals(0, d.notificationCooldownSeconds)
        assertEquals(0L, d.notificationCooldownMs)
        assertEquals(6_500L, d.notificationTtlMs)
        assertEquals(6_500L, d.normalizedNotificationTtlMs)
        assertEquals(300, d.copy(notificationCooldownSeconds = 999).normalizedNotificationCooldownSeconds)
        assertEquals(2_000L, d.copy(notificationTtlMs = 500L).normalizedNotificationTtlMs)
        assertEquals(15_000L, d.copy(notificationTtlMs = 99_000L).normalizedNotificationTtlMs)
        // Essentials on, the rest off for the individual status pulses.
        assertEquals(
            setOf("Wifi", "Headphones", "Bluetooth", "Airplane", "Dnd"),
            SystemStatus.entries.map { it.name }.toSet() - d.disabledStatusPulses,
        )
        // R27: status pulses on by default; the entrance animation defaults to "None" (current behaviour).
        assertTrue(d.statusPulsesEnabled)
        assertEquals(EntranceEffect.None, d.entranceEffect)
        // R44: the original mirror-black capsule is the default; Liquid Glass is opt-in.
        assertEquals(PillStyle.Solid, d.pillStyle)
        // R53: compact pill size is Automático by default (content/hole-aware, goldens unchanged).
        assertNull(d.pillWidthDp)
        assertNull(d.pillHeightDp)
        assertNull(d.normalizedPillWidthDp)
        assertNull(d.normalizedPillHeightDp)
        assertFalse(d.isPillSizeCustomized)
        assertEquals(listOf("Normal", "Liquid Glass"), PillStyle.entries.map { it.label })
        assertTrue(PillStyle.entries.all { it.description.isNotBlank() })
        assertEquals(PillStyle.LiquidGlass, d.copy(pillStyle = PillStyle.LiquidGlass).pillStyle)
        assertEquals(
            listOf("Ninguna", "Chispas", "Radar", "Ondulado", "Halo", "Pixels", "Vice City", "Halftone"),
            EntranceEffect.entries.map { it.label },
        )
    }

    @Test
    fun `movement arrows displace the island from top centre and reset restores it`() {
        val d = IslandSettings.DEFAULTS
        assertEquals(0f, d.islandOffsetXDp, 0f)
        assertEquals(0f, d.islandOffsetYDp, 0f)
        assertTrue(d.isDefaultPosition)
        assertTrue(d.cameraHoleActive)
        val step = IslandSettings.POSITION_STEP_DP
        // Arrows move in 2 dp steps: left/right on X, up/down on Y.
        val moved = d
            .nudgeIslandPosition(-step, 0f)
            .nudgeIslandPosition(-step, 0f)
            .nudgeIslandPosition(0f, step)
        assertEquals(-2f * step, moved.normalizedIslandOffsetXDp, 0f)
        assertEquals(step, moved.normalizedIslandOffsetYDp, 0f)
        assertTrue(!moved.isDefaultPosition)
        // R48: moving the pill keeps the "Rodear el hueco" setting and its calibration active, so the
        // hole follows the capsule to wherever the front camera is on this device.
        assertTrue(moved.cameraHoleActive)
        assertTrue(moved.cameraHoleEnabled)
        assertEquals(d.normalizedCameraHoleWidthDp, moved.normalizedCameraHoleWidthDp, 0f)
        assertEquals(d.normalizedCameraHoleHeightDp, moved.normalizedCameraHoleHeightDp, 0f)
        assertTrue(d.copy(islandOffsetXDp = 4f).cameraHoleActive)
        assertTrue(d.copy(islandOffsetYDp = -4f).cameraHoleActive)
        assertTrue(!moved.copy(cameraHoleEnabled = false).cameraHoleActive)
        // Displacement is clamped to the supported range, never unbounded.
        val farLeft = d.copy(islandOffsetXDp = -9999f)
        assertEquals(IslandSettings.POSITION_OFFSET_X_MIN, farLeft.normalizedIslandOffsetXDp, 0f)
        val farDown = d.copy(islandOffsetYDp = 9999f)
        assertEquals(IslandSettings.POSITION_OFFSET_Y_MAX, farDown.normalizedIslandOffsetYDp, 0f)
        assertEquals(
            IslandSettings.POSITION_OFFSET_Y_MAX,
            d.copy(islandOffsetYDp = 9999f).nudgeIslandPosition(0f, step).normalizedIslandOffsetYDp,
            0f,
        )
        // Reset restores top-centre, zero displacement and the default vertical adjustment.
        val reset = moved.copy(islandTopOffsetDp = 24f).resetIslandPosition()
        assertEquals(0f, reset.islandOffsetXDp, 0f)
        assertEquals(0f, reset.islandOffsetYDp, 0f)
        assertEquals(12f, reset.islandTopOffsetDp, 0f)
        assertTrue(reset.isDefaultPosition)
        assertTrue(reset.cameraHoleActive)
        assertTrue(!d.copy(islandTopOffsetDp = 20f).isDefaultPosition)
    }

    @Test
    fun `auto collapse duration is clamped between 3 and 12 seconds`() {
        assertEquals(3_000L, IslandSettings(autoCollapseSeconds = 1).autoCollapseMs)
        assertEquals(7_000L, IslandSettings(autoCollapseSeconds = 7).autoCollapseMs)
        assertEquals(12_000L, IslandSettings(autoCollapseSeconds = 99).autoCollapseMs)
    }

    @Test
    fun `top offset and animation speed are normalized`() {
        assertEquals(8f, IslandSettings(islandTopOffsetDp = 2f).normalizedTopOffsetDp, 0f)
        assertEquals(20f, IslandSettings(islandTopOffsetDp = 20f).normalizedTopOffsetDp, 0f)
        assertEquals(32f, IslandSettings(islandTopOffsetDp = 90f).normalizedTopOffsetDp, 0f)
        assertEquals(0.2f, IslandSettings(animationSpeed = 0.01f).normalizedSpeed, 0f)
        assertEquals(1.25f, IslandSettings(animationSpeed = 1.25f).normalizedSpeed, 0f)
        assertEquals(2f, IslandSettings(animationSpeed = 9f).normalizedSpeed, 0f)
    }

    @Test
    fun `camera hole defaults, calibration range and clamping`() {
        val d = IslandSettings.DEFAULTS
        assertTrue(d.cameraHoleEnabled)
        assertEquals(22f, d.cameraHoleWidthDp, 0f)
        assertEquals(22f, d.cameraHoleHeightDp, 0f)
        assertEquals(10f, IslandSettings.CAMERA_HOLE_MIN_DP, 0f)
        assertEquals(48f, IslandSettings.CAMERA_HOLE_MAX_WIDTH_DP, 0f)
        assertEquals(30f, IslandSettings.CAMERA_HOLE_MAX_HEIGHT_DP, 0f)
        assertEquals(10f, IslandSettings(cameraHoleWidthDp = 2f).normalizedCameraHoleWidthDp, 0f)
        assertEquals(48f, IslandSettings(cameraHoleWidthDp = 90f).normalizedCameraHoleWidthDp, 0f)
        assertEquals(33.5f, IslandSettings(cameraHoleWidthDp = 33.5f).normalizedCameraHoleWidthDp, 0f)
        assertEquals(10f, IslandSettings(cameraHoleHeightDp = -4f).normalizedCameraHoleHeightDp, 0f)
        assertEquals(30f, IslandSettings(cameraHoleHeightDp = 55f).normalizedCameraHoleHeightDp, 0f)
        // A hole at max height still fits inside the 34 dp capsule with 2 dp of capsule on each side.
        assertTrue(IslandSettings.CAMERA_HOLE_MAX_HEIGHT_DP + 4f <= 34f)
    }

    @Test
    fun `palette and idle style enums cover the expected options`() {
        assertEquals(
            listOf("Predeterminado", "Menta", "Ámbar", "Cielo", "Violeta", "Coral"),
            AccentPalette.entries.map { it.label },
        )
        assertEquals(
            listOf("Reloj + tiempo", "Reloj", "Tiempo"),
            IdleWidgetStyle.entries.map { it.label },
        )
        assertEquals(listOf(0.75f, 1f, 1.25f), IslandSettings.ANIMATION_SPEEDS)
        assertEquals(
            listOf("Auto", "Overlay del sistema", "Accesibilidad"),
            OverlayEngine.entries.map { it.label },
        )
    }

    @Test
    fun `animation speed labels`() {
        assertEquals("Lenta · 0.75×", animationSpeedLabel(0.75f))
        assertEquals("Normal · 1×", animationSpeedLabel(1f))
        assertEquals("Rápida · 1.25×", animationSpeedLabel(1.25f))
    }

    @Test
    fun `status pulses default to the essentials and each one can be toggled`() {
        val d = IslandSettings.DEFAULTS
        assertTrue(d.statusPulsesEnabled)
        assertFalse(d.disabledStatusPulses.isEmpty())
        assertTrue("Wifi" !in d.disabledStatusPulses)
        assertTrue("Location" in d.disabledStatusPulses)
        val custom = d.copy(disabledStatusPulses = setOf("Location", "Wifi"))
        assertTrue("Wifi" in custom.disabledStatusPulses)
        assertTrue("Location" in custom.disabledStatusPulses)
        // Adding and removing a single status behaves like a set (switch toggle).
        val added = custom.copy(disabledStatusPulses = custom.disabledStatusPulses + "Usb")
        assertEquals(setOf("Location", "Wifi", "Usb"), added.disabledStatusPulses)
        val removed = added.copy(disabledStatusPulses = added.disabledStatusPulses - "Wifi")
        assertEquals(setOf("Location", "Usb"), removed.disabledStatusPulses)
        // "Marcar todos" enables every status (empty disabled set).
        val none = d.copy(disabledStatusPulses = SystemStatus.entries.map { it.name }.toSet())
        assertEquals(13, none.disabledStatusPulses.size)
        assertTrue(none.copy(disabledStatusPulses = emptySet()).disabledStatusPulses.isEmpty())
    }

    @Test
    fun `custom pill size is normalized and can be reset to automatic`() {
        val custom = IslandSettings.DEFAULTS.copy(pillWidthDp = 200f, pillHeightDp = 44f)
        assertEquals(200f, custom.normalizedPillWidthDp!!, 0f)
        assertEquals(44f, custom.normalizedPillHeightDp!!, 0f)
        assertTrue(custom.isPillSizeCustomized)
        // Clamps: width below the hole minimum -> minimum; above max -> max; height below 34/hole -> min, above 56 -> 56.
        val tiny = IslandSettings.DEFAULTS.copy(pillWidthDp = 10f, pillHeightDp = 10f)
        assertEquals(100f, tiny.normalizedPillWidthDp!!, 0f)
        assertEquals(34f, tiny.normalizedPillHeightDp!!, 0f)
        val huge = IslandSettings.DEFAULTS.copy(pillWidthDp = 999f, pillHeightDp = 999f)
        assertEquals(IslandDimens.PILL_WIDTH_MAX_DP, huge.normalizedPillWidthDp!!, 0f)
        assertEquals(IslandDimens.PILL_HEIGHT_MAX_DP, huge.normalizedPillHeightDp!!, 0f)
        // Hole disabled uses the widest natural pill as minimum (118 dp) and 34 dp height.
        val noHole = IslandSettings.DEFAULTS.copy(cameraHoleEnabled = false, pillWidthDp = 90f, pillHeightDp = 30f)
        assertEquals(118f, noHole.normalizedPillWidthDp!!, 0f)
        assertEquals(34f, noHole.normalizedPillHeightDp!!, 0f)
        // Tall hole raises the minimum height (38 dp for a 30 dp hole).
        val tallHole = IslandSettings.DEFAULTS.copy(cameraHoleHeightDp = 30f, pillHeightDp = 35f)
        assertEquals(38f, tallHole.normalizedPillHeightDp!!, 0f)
        // Reset returns both to Automático without touching other settings.
        val reset = custom.copy(accentPalette = AccentPalette.Violet).resetPillSize()
        assertNull(reset.pillWidthDp)
        assertNull(reset.pillHeightDp)
        assertFalse(reset.isPillSizeCustomized)
        assertEquals(AccentPalette.Violet, reset.accentPalette)
    }

    @Test
    fun `N16 free pill order defaults to the recommended order and normalizes saved lists`() {
        val d = IslandSettings.DEFAULTS
        assertTrue(d.pillOrder.isEmpty())
        assertTrue(d.normalizedPillOrder.isDefault)
        assertFalse(d.hasCustomPillOrder)
        assertEquals(17, d.normalizedPillOrder.kinds.size)

        val custom = d.copy(pillOrder = listOf("Charging", "Call"))
        assertTrue(custom.hasCustomPillOrder)
        assertEquals("Charging", custom.normalizedPillOrder.kinds[0].name)
        assertEquals("Call", custom.normalizedPillOrder.kinds[1].name)
        assertEquals(17, custom.normalizedPillOrder.kinds.toSet().size)

        // Unknown-only orders fall back to the default; reset (empty) restores default.
        assertTrue(d.copy(pillOrder = listOf("Bogus")).normalizedPillOrder.isDefault)
        assertTrue(custom.copy(pillOrder = emptyList()).normalizedPillOrder.isDefault)
    }

    @Test
    fun `N16 simultaneous idle widgets accept only Clock and Weather`() {
        val d = IslandSettings.DEFAULTS
        assertTrue(d.idleExtraWidgets.isEmpty())
        assertTrue(d.extraIdleStyles.isEmpty())
        assertEquals("Clock", IdleWidgetStyle.Clock.name)
        assertEquals("Weather", IdleWidgetStyle.Weather.name)

        val both = d.copy(idleExtraWidgets = setOf("Clock", "Weather"))
        assertEquals(setOf(IdleWidgetStyle.Clock, IdleWidgetStyle.Weather), both.extraIdleStyles)
        assertEquals(setOf("Clock", "Weather"), both.normalizedExtraIdleWidgets)

        // The main "Reloj + tiempo" style and unknown names are dropped from the extra set.
        val filtered = d.copy(idleExtraWidgets = setOf("Both", "Bogus", "Weather"))
        assertEquals(setOf(IdleWidgetStyle.Weather), filtered.extraIdleStyles)
        assertEquals(setOf("Weather"), filtered.normalizedExtraIdleWidgets)
        assertTrue(d.copy(idleExtraWidgets = setOf("Both")).extraIdleStyles.isEmpty())
    }
}
