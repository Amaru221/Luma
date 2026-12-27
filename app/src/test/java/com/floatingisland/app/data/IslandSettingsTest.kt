package com.floatingisland.app.data

import com.floatingisland.app.events.SystemStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        // Home-page pill and alert switches default to enabled so existing behaviour is preserved.
        assertTrue(d.pillChargingEnabled)
        assertTrue(d.alertFullChargeEnabled)
        assertTrue(d.alertLowBatteryEnabled)
        assertTrue(d.pillMediaEnabled)
        assertTrue(d.pillFlashlightEnabled)
        assertTrue(d.pillNotificationsEnabled)
        assertTrue(d.pillVolumeEnabled)
        assertTrue(d.pillWeatherEnabled)
        assertTrue(d.pillBrowserEnabled)
        assertTrue(d.pillNavigationEnabled)
        assertTrue(d.pillCallsEnabled)
        assertTrue(d.whatsappMessagesEnabled)
        assertTrue(d.whatsappCallsEnabled)
        assertTrue(d.telegramMessagesEnabled)
        assertTrue(d.telegramCallsEnabled)
        // R27: status pulses on by default; the entrance animation defaults to "None" (current behaviour).
        assertTrue(d.statusPulsesEnabled)
        assertEquals(EntranceEffect.None, d.entranceEffect)
        // R44: the original mirror-black capsule is the default; Liquid Glass is opt-in.
        assertEquals(PillStyle.Solid, d.pillStyle)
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
        // Any displacement means the physical cutout is no longer wrapped: classic capsule.
        assertTrue(!moved.cameraHoleActive)
        assertTrue(!d.copy(islandOffsetXDp = 4f).cameraHoleActive)
        assertTrue(!d.copy(islandOffsetYDp = -4f).cameraHoleActive)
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
    fun `status pulses are all enabled by default and each one can be unchecked`() {
        val d = IslandSettings.DEFAULTS
        assertTrue(d.statusPulsesEnabled)
        assertTrue(d.disabledStatusPulses.isEmpty())
        val custom = d.copy(disabledStatusPulses = setOf("Location", "Wifi"))
        assertFalse("Location" in d.disabledStatusPulses)
        assertEquals(setOf("Location", "Wifi"), custom.disabledStatusPulses)
        // Adding and removing a single status behaves like a set (checkbox toggle).
        val added = custom.copy(disabledStatusPulses = custom.disabledStatusPulses + "Usb")
        assertEquals(setOf("Location", "Wifi", "Usb"), added.disabledStatusPulses)
        val removed = added.copy(disabledStatusPulses = added.disabledStatusPulses - "Wifi")
        assertEquals(setOf("Location", "Usb"), removed.disabledStatusPulses)
        // Unchecking everything then re-enabling all restores the default.
        val none = d.copy(disabledStatusPulses = SystemStatus.entries.map { it.name }.toSet())
        assertEquals(13, none.disabledStatusPulses.size)
        assertEquals(d, none.copy(disabledStatusPulses = emptySet()))
    }
}
