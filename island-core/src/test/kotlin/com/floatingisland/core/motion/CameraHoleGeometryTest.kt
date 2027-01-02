package com.floatingisland.core.motion

import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure geometry of the camera-hole fit used by the renderer, the overlay and Island settings. */
class CameraHoleGeometryTest {

    private val allItems: List<IslandItem> = listOf(
        MusicItem(
            title = "T", artist = "A", positionMs = 0, durationMs = 60_000, isPlaying = false,
            accent = 0xFF000000, accentSecondary = 0xFF000000,
        ),
        ChargingItem(percent = 50, isCharging = true),
        FlashlightItem(),
        NotificationItem(sender = "S", message = "M"),
        RecordingItem(elapsedMs = 0),
        TimerItem(remainingMs = 0, totalMs = 60_000),
        VolumeItem(),
        QuickControlsItem(),
        BarcodeItem(),
        TransferItem(),
        NotesItem(),
        NavigationItem(),
        AppSearchItem(),
        IdleItem(),
    )

    @Test
    fun `hole ranges and defaults are consistent`() {
        assertEquals(22f, IslandDimens.CAMERA_HOLE_DEFAULT, 0f)
        assertEquals(34f, IslandDimens.COMPACT_HEIGHT, 0f)
        assertEquals(17f, IslandDimens.CAMERA_HOLE_TOP, 0f)
        assertEquals(68f, IslandDimens.CAMERA_HOLE_EXTRA_WIDTH, 0f)
        assertEquals(3f, IslandDimens.CAMERA_HOLE_EDGE_PAD, 0f)
        assertEquals(29f, IslandDimens.CAMERA_HOLE_WING_WIDTH, 0f)
        assertEquals(2f, IslandDimens.CAMERA_HOLE_CLEARANCE, 0f)
        // R45: a taller hole makes the capsule taller so the hole always keeps vertical padding.
        assertEquals(34f, IslandDimens.compactHeightWithHole(10f), 0f)
        assertEquals(34f, IslandDimens.compactHeightWithHole(22f), 0f)
        assertEquals(38f, IslandDimens.compactHeightWithHole(30f), 0f)
        assertEquals(19f, IslandDimens.compactRadiusWithHole(30f), 0f)
        assertEquals(17f, IslandDimens.holeCenterInCapsule(22f), 0f)
        assertEquals(19f, IslandDimens.holeCenterInCapsule(30f), 0f)
        assertTrue(
            IslandDimens.compactHeightWithHole(IslandDimens.CAMERA_HOLE_MAX_HEIGHT) >=
                IslandDimens.CAMERA_HOLE_MAX_HEIGHT + 2f * IslandDimens.CAMERA_HOLE_VERTICAL_PAD,
        )
        // Out-of-range heights clamp before sizing the capsule.
        assertEquals(
            IslandDimens.compactHeightWithHole(30f),
            IslandDimens.compactHeightWithHole(99f),
            0f,
        )
        assertEquals(10f, IslandDimens.clampHoleWidth(2f), 0f)
        assertEquals(48f, IslandDimens.clampHoleWidth(99f), 0f)
        assertEquals(10f, IslandDimens.clampHoleHeight(-5f), 0f)
        assertEquals(30f, IslandDimens.clampHoleHeight(60f), 0f)
    }

    @Test
    fun `compact capsule with hole leaves both 29 dp wings and is uniform across items`() {
        for (item in allItems) {
            val extra = IslandDimens.holeWingExtraWidth(item)
            for (hole in listOf(10f, 22f, 30f, 48f)) {
                val width = IslandDimens.compactWidthWithHole(item, hole)
                assertEquals(hole + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH + 2f * extra, width, 0.001f)
                val left = IslandDimens.holeLeftInCapsule(width, hole)
                assertEquals((width - hole) / 2f, left, 0.001f)
                val wing = left - IslandDimens.CAMERA_HOLE_EDGE_PAD - IslandDimens.CAMERA_HOLE_CLEARANCE
                assertEquals(IslandDimens.CAMERA_HOLE_WING_WIDTH + extra, wing, 0.001f)
                assertEquals(width, left + hole + wing + IslandDimens.CAMERA_HOLE_CLEARANCE + IslandDimens.CAMERA_HOLE_EDGE_PAD, 0.001f)
            }
            // Compact capsules stay at 90 dp at the default 22 dp hole unless the content needs extra wing room.
            assertEquals(90f + 2f * extra, IslandDimens.compactWidthWithHole(item, 22f), 0f)
        }
        // Message counter grows both wings so the localized "1 mensaje"/"2 messages" chip never
        // ellipsizes in any supported language; Photo keeps the compact 2 dp wing.
        val plainMessage = com.floatingisland.core.model.NotificationItem(sender = "Marta", message = "Hola")
        val counterExtra = IslandDimens.messageCounterWingExtra(1)
        assertTrue(counterExtra > 2f)
        assertEquals(counterExtra, IslandDimens.holeWingExtraWidth(plainMessage), 0f)
        assertEquals(90f + 2f * counterExtra, IslandDimens.compactWidthWithHole(plainMessage, 22f), 0f)
        assertEquals(2f, IslandDimens.holeWingExtraWidth(plainMessage.copy(pillShowsCounter = false)), 0f)
        assertEquals(
            2f,
            IslandDimens.holeWingExtraWidth(plainMessage.copy(pillShowsCounter = false, pillShowsSenderName = false)),
            0f,
        )
        // More digits need more room; the worst-case word length (Portuguese plural) is reserved.
        assertTrue(IslandDimens.messageCounterChars(2) > IslandDimens.messageCounterChars(1))
        assertTrue(IslandDimens.messageCounterWingExtra(12) > IslandDimens.messageCounterWingExtra(2))
        assertEquals(10, IslandDimens.messageCounterChars(1))
        assertEquals(11, IslandDimens.messageCounterChars(2))
        val named = plainMessage.copy(pillShowsSenderName = true, pillShowsCounter = false)
        val emma = named.copy(sender = "Emma")
        val emmaExtra = IslandDimens.contactNameWingExtra("Emma")
        assertTrue(emmaExtra > 2f)
        assertEquals(22f + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH + 2f * emmaExtra, IslandDimens.compactWidthWithHole(emma, 22f), 0.001f)
        val longName = named.copy(sender = "UnaPersonaConNombreMuyLargo")
        assertEquals(
            IslandDimens.contactNameWingExtra("UnaPersonaC"),
            IslandDimens.contactNameWingExtra(longName.sender),
            0f,
        )
        // The hole always stays centred even when the wings grow for a name.
        val namedWidth = IslandDimens.compactWidthWithHole(longName, 22f)
        assertEquals((namedWidth - 22f) / 2f, IslandDimens.holeLeftInCapsule(namedWidth, 22f), 0.001f)
        // Without the camera hole the notification pill also grows gently for a long contact name.
        assertTrue(
            IslandDimens.compactWidth(named.copy(sender = "Alexander")) >
                IslandDimens.compactWidth(plainMessage.copy(sender = "Alexander"))
        )
        // Out-of-range values are clamped before sizing.
        assertEquals(
            IslandDimens.compactWidthWithHole(IdleItem(), 48f),
            IslandDimens.compactWidthWithHole(IdleItem(), 120f),
            0f,
        )
        // Default hole -> 90 dp capsule (22 + 68).
        assertEquals(90f, IslandDimens.compactWidthWithHole(IdleItem(), 22f), 0f)
    }

    @Test
    fun `idle clock with a two-digit hour widens both wings so 10 colon 05 is never ellipsized`() {
        val singleDigit = IdleItem(time = "9:41", batteryPercent = 76)
        val ten = IdleItem(time = "10:05", batteryPercent = 76)
        val eleven = IdleItem(time = "11:59", batteryPercent = 76)
        val twelve = IdleItem(time = "12:00", batteryPercent = 100)
        // Four-character clock keeps the historical 90 dp capsule; five-character clocks add 5 dp per wing.
        assertEquals(0f, IslandDimens.holeWingExtraWidth(singleDigit), 0f)
        assertEquals(5f, IslandDimens.holeWingExtraWidth(ten), 0f)
        assertEquals(5f, IslandDimens.holeWingExtraWidth(eleven), 0f)
        assertEquals(5f, IslandDimens.holeWingExtraWidth(twelve), 0f)
        assertEquals(90f, IslandDimens.compactWidthWithHole(singleDigit, 22f), 0f)
        assertEquals(100f, IslandDimens.compactWidthWithHole(ten, 22f), 0f)
        assertEquals(100f, IslandDimens.compactWidthWithHole(eleven, 22f), 0f)
        assertEquals(100f, IslandDimens.compactWidthWithHole(twelve, 22f), 0f)
        // Both wings grow equally: 34 dp for the clock, and the hole stays exactly centred.
        for (item in listOf(ten, eleven, twelve)) {
            for (hole in listOf(10f, 22f, 40f, 48f)) {
                val width = IslandDimens.compactWidthWithHole(item, hole)
                assertEquals(hole + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH + 10f, width, 0.001f)
                val left = IslandDimens.holeLeftInCapsule(width, hole)
                assertEquals((width - hole) / 2f, left, 0.001f)
                val wing = left - IslandDimens.CAMERA_HOLE_EDGE_PAD - IslandDimens.CAMERA_HOLE_CLEARANCE
                assertEquals(IslandDimens.CAMERA_HOLE_WING_WIDTH + 5f, wing, 0.001f)
                assertTrue(wing >= 34f)
            }
        }
        // Hole width is still clamped, other items and alert pills keep their historical widths.
        assertEquals(
            IslandDimens.compactWidthWithHole(ten, 48f),
            IslandDimens.compactWidthWithHole(ten, 120f),
            0f,
        )
        assertEquals(90f, IslandDimens.compactWidthWithHole(ChargingItem(percent = 76), 22f), 0f)
        assertEquals(22f + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH, IslandDimens.alertWidthWithHole("", 22f), 0f)
    }

    @Test
    fun `alert width around the hole grows with the title and stays symmetric`() {
        val status = IslandDimens.alertWidthWithHole("", 22f)
        val short = IslandDimens.alertWidthWithHole("Unplugged", 22f)
        val long = IslandDimens.alertWidthWithHole("Charging · 100%", 22f)
        assertTrue(long > short)
        assertTrue(short > status)
        // Status pulses (no title) only carry the icon (left wing) and the tick (right wing): compact capsule.
        assertEquals(22f + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH, status, 0f)
        assertTrue(short >= 22f + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH)
        assertTrue(long >= 22f + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH)
        // Symmetric about the hole: width - hole is even and each side has identical padding + wing + gap.
        // A very long alert title is clamped to the available screen width and stays symmetric.
        val hugeTitle = "Error en la subida de un archivo muy larguisimo · Nextcloud"
        val maxWidth = 395f
        val clamped = IslandDimens.alertWidthWithHole(hugeTitle, 22f, maxWidth)
        assertEquals(maxWidth, clamped, 0f)
        assertTrue(clamped <= maxWidth)
        assertTrue(IslandDimens.alertWidthWithHole("Fully charged", 22f, maxWidth) <= maxWidth)
        assertTrue(
            IslandDimens.alertWidthWithHole(hugeTitle, 22f, 90f) >= 22f + IslandDimens.CAMERA_HOLE_EXTRA_WIDTH
        )
        val titleWing = long - 22f
        val wing = (titleWing / 2f) - IslandDimens.CAMERA_HOLE_EDGE_PAD - IslandDimens.CAMERA_HOLE_CLEARANCE
        // The wing fits the title plus the reserved tick zone.
        assertTrue(wing >= 12 * 6.9f + IslandDimens.ALERT_TICK_ZONE)
        val tiny = IslandDimens.alertWidthWithHole("Hi", 22f)
        assertTrue(tiny > status)
        // Minimal full-charge notice: "100%" gets enough wing width for the bold 15 sp label + tick.
        val full = IslandDimens.alertWidthWithHole("100%", 22f)
        val fullWing = ((full - 22f) / 2f) - IslandDimens.CAMERA_HOLE_EDGE_PAD - IslandDimens.CAMERA_HOLE_CLEARANCE
        assertTrue(fullWing - IslandDimens.ALERT_TICK_ZONE - 4f >= 42f)
        assertTrue(full > status)
        // Low-battery notice ("15%") shares the same roomy percentage wing as "100%".
        assertEquals(full, IslandDimens.alertWidthWithHole("15%", 22f), 0f)
        // Non-hole alerts: status pulses hold icon + spacer + tick; text pulses add the tick zone too.
        assertEquals(104f, IslandDimens.alertWidth(""), 0f)
        assertEquals(64f + 17 * 6.9f + 14f, IslandDimens.alertWidth("Charger connected"), 0.001f)
        // Text alerts never go below the minimum that fits icon + short title + tick.
        assertEquals(136f, IslandDimens.alertWidth("Hi"), 0f)
    }

    @Test
    fun `status pulse alerts have no title and are identified by icon and state`() {
        val locked = IslandAlert("", AlertIcon.Lock, 0xFF9AD7FF, 1_600L, status = true, active = true)
        val unlocked = IslandAlert("", AlertIcon.Unlock, 0xFFA9E8C6, 1_600L, status = true, active = true)
        val wifiOff = IslandAlert("", AlertIcon.WifiOff, 0xFF8E97A8, 1_500L, status = true, active = false)
        assertEquals("status:Lock:true", locked.contentKey)
        assertEquals("status:Unlock:true", unlocked.contentKey)
        assertTrue(locked.contentKey != wifiOff.contentKey)
        // Text alerts keep their title-based identity.
        assertEquals("text:Reply sent:Check", IslandAlert("Reply sent", AlertIcon.Check, 0xFFA9E8C6).contentKey)
        // Defaults preserve the original text pulse behaviour.
        val plain = IslandAlert("Hi", AlertIcon.Info, 0xFF9AD7FF)
        assertTrue(!plain.status && plain.active)
        // A non-zero serial makes a repeated pulse a distinct alert (new contentKey), while the default
        // serial 0 keeps the historical identity: waking still locked re-emits "Locked" as a fresh pulse.
        val lockedAgain = locked.copy(serial = 7L)
        assertEquals("status:Lock:true:7", lockedAgain.contentKey)
        assertTrue(lockedAgain != locked)
        assertTrue(lockedAgain.contentKey != locked.contentKey)
        assertEquals(locked, IslandAlert("", AlertIcon.Lock, 0xFF9AD7FF, 1_600L, status = true, active = true))
    }

    @Test
    fun `full-bleed card top inset keeps content below the hole at every calibrated height`() {
        for (hole in listOf(10f, 22f, 30f)) {
            val inset = IslandDimens.cardHoleTopInset(hole)
            val holeBottom = IslandDimens.holeCenterInCapsule(hole) + hole / 2f
            val contentTop = IslandDimens.CAMERA_HOLE_CARD_BASE_PAD + inset
            assertEquals(holeBottom + IslandDimens.CAMERA_HOLE_CARD_GAP, contentTop, 0.001f)
            assertTrue(contentTop > holeBottom)
        }
        // Default 22 dp hole: 17 + 11 + 6 − 13 = 21 dp inset (content starts at 34 dp from the shell top).
        assertEquals(21f, IslandDimens.cardHoleTopInset(22f), 0f)
        // 30 dp hole → 38 dp capsule, hole centre 19: 19 + 15 + 6 − 13 = 27 dp inset.
        assertEquals(27f, IslandDimens.cardHoleTopInset(30f), 0f)
        // Out-of-range heights clamp.
        assertEquals(IslandDimens.cardHoleTopInset(30f), IslandDimens.cardHoleTopInset(99f), 0f)
        // The card fills the whole shell from the top: expanded height = base card height + inset.
        for (item in allItems) {
            assertEquals(
                IslandDimens.expandedHeight(item) + IslandDimens.cardHoleTopInset(22f),
                IslandDimens.expandedHeightWithHole(item, 22f),
                0.001f,
            )
        }
    }

    @Test
    fun `stack shows every queued item below the active card`() {
        val step = IslandDimens.STACK_MINI_HEIGHT + IslandDimens.STACK_GAP
        val first = IslandDimens.stackExtraHeight(1)
        for (queued in 2..8) {
            assertEquals(first + (queued - 1) * step, IslandDimens.stackExtraHeight(queued), 0.001f)
        }
        assertEquals(0f, IslandDimens.stackExtraHeight(0), 0f)
    }

    @Test
    fun `custom compact pill size is clamped to readable minimums and maximums`() {
        val idle = IdleItem(time = "9:41", batteryPercent = 76)
        // Auto (null) keeps the historical content/hole-aware width and height.
        assertEquals(IslandDimens.compactWidthWithHole(idle, 22f), IslandDimens.pillWidthFor(idle, true, 22f, null), 0f)
        assertEquals(34f, IslandDimens.pillHeightFor(true, 22f, null), 0f)
        assertEquals(90f, IslandDimens.compactWidth(idle), 0f)
        assertEquals(90f, IslandDimens.pillWidthFor(idle, false, 22f, null), 0f)
        // Global minimum covers the widest hole pill (two-digit idle clock = hole + 78) and the widest
        // natural non-hole pill (notification = 118), so a custom width never clips content.
        assertEquals(100f, IslandDimens.pillMinWidth(true, 22f), 0f)
        assertEquals(126f, IslandDimens.pillMinWidth(true, 48f), 0f)
        assertEquals(118f, IslandDimens.pillMinWidth(false, 22f), 0f)
        assertTrue(IslandDimens.pillMinWidth(true, 10f) >= IslandDimens.PILL_WIDTH_MIN_DP)
        // Values below the minimum clamp up, above the maximum clamp down.
        assertEquals(100f, IslandDimens.pillWidthFor(idle, true, 22f, 10f), 0f)
        assertEquals(IslandDimens.PILL_WIDTH_MAX_DP, IslandDimens.pillWidthFor(idle, true, 22f, 999f), 0f)
        assertEquals(220f, IslandDimens.pillWidthFor(idle, true, 22f, 220f), 0f)
        // Every compact pill shares the same custom width (uniform look, no clipped notification/clock).
        for (item in allItems) {
            assertEquals(220f, IslandDimens.pillWidthFor(item, true, 22f, 220f), 0f)
        }
        assertEquals(118f, IslandDimens.pillWidthFor(idle, false, 22f, 40f), 0f)
        assertEquals(200f, IslandDimens.pillWidthFor(idle, false, 22f, 200f), 0f)
        // Custom width never exceeds the available screen width (screen - 16 dp) nor its hard maximum.
        assertTrue(IslandDimens.pillWidthFor(idle, true, 22f, 340f, 300f) <= 284f)
        assertEquals(284f, IslandDimens.pillWidthFor(idle, true, 22f, 340f, 300f), 0f)
        assertTrue(IslandDimens.pillMaxWidth() == IslandDimens.PILL_WIDTH_MAX_DP)

        // Height: Auto is 34 dp / hole-aware; custom clamps to [pillMinHeight, 56].
        assertEquals(34f, IslandDimens.pillHeightFor(false, 10f, 10f), 0f)
        assertEquals(IslandDimens.PILL_HEIGHT_MAX_DP, IslandDimens.pillHeightFor(false, 10f, 999f), 0f)
        assertEquals(48f, IslandDimens.pillHeightFor(true, 22f, 48f), 0f)
        // A tall hole raises the minimum height even with a smaller custom height.
        assertEquals(38f, IslandDimens.pillMinHeight(true, 30f), 0f)
        assertEquals(38f, IslandDimens.pillHeightFor(true, 30f, 20f), 0f)
        assertEquals(56f, IslandDimens.pillHeightFor(true, 30f, 70f), 0f)
        // Capsule radius is always half the height.
        assertEquals(17f, IslandDimens.pillRadiusFor(34f), 0f)
        assertEquals(28f, IslandDimens.pillRadiusFor(56f), 0f)
        // Expanded card content inset follows the custom pill height (hole stays centred on the cutout).
        assertEquals(24f, IslandDimens.cardHoleTopInset(22f, 40f), 0f)
        assertEquals(28f, IslandDimens.cardHoleTopInset(22f, 48f), 0f)
    }
}
