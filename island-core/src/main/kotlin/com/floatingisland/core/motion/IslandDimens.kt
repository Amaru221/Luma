package com.floatingisland.core.motion

import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.AppSearchItem
import com.floatingisland.core.model.BarcodeItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NavigationItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotesItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.QuickControlsItem
import com.floatingisland.core.model.RecordingItem
import com.floatingisland.core.model.StopwatchItem
import com.floatingisland.core.model.TimerItem
import com.floatingisland.core.model.TransferItem
import com.floatingisland.core.model.VolumeItem
import kotlin.math.max
import kotlin.math.min

/**
 * Geometry tokens in dp. Initial values are calibrated against the SmartIsland showcase captured at
 * 360x640 (30 fps) and the Material Capsules store frames; every value is tuned by the visual iteration
 * loop (emulator screen recording -> measured bounding boxes -> token adjustment).
 */
object IslandDimens {
    // Compact pill
    const val COMPACT_HEIGHT = 34f
    const val COMPACT_RADIUS = COMPACT_HEIGHT / 2f
    const val COMPACT_MIN_WIDTH = 64f

    // Expanded card
    const val EXPANDED_MARGIN_H = 8f
    const val EXPANDED_MAX_WIDTH = 408f
    const val EXPANDED_MIN_WIDTH = 260f
    const val EXPANDED_RADIUS = 36f

    // Shared shell tokens
    const val CARD_PADDING = 18f
    const val TOP_MARGIN = 8f
    const val ICON_BUBBLE = 44f
    const val LARGE_ACTION = 46f

    fun expandedWidth(screenWidthDp: Float): Float =
        min(screenWidthDp - EXPANDED_MARGIN_H * 2f, EXPANDED_MAX_WIDTH).coerceAtLeast(EXPANDED_MIN_WIDTH)

    /** Width of the black capsule while collapsed, content aware. */
    fun compactWidth(item: IslandItem): Float = when (item) {
        is CallItem -> 96f + callRingingWingExtra(item)
        // The loading transition adds a longer label ("Conectando…" / "Desconectando…") and a spinner.
        is com.floatingisland.core.model.TailscaleItem -> if (item.transitioning) 116f else 96f
        is MusicItem -> 100f
        is ChargingItem -> 90f
        is FlashlightItem -> 92f
        is NotificationItem -> if (item.pillShowsSenderName) {
            // Name instead of message preview: grow gently with longer senders (up to +35 dp).
            118f + (item.sender.trim().length.coerceIn(1, 12) - 5).coerceAtLeast(0) * 5f
        } else 118f
        is RecordingItem -> 104f
        is TimerItem -> 92f
        is StopwatchItem -> 92f
        is VolumeItem -> 96f
        is QuickControlsItem -> 92f
        is BarcodeItem -> 98f
        is TransferItem -> 104f
        is NotesItem -> 92f
        is NavigationItem -> 100f
        is NoticeItem -> noticeWidth(item.alert.title)
        is AppSearchItem -> 96f
        is AppDrawerItem -> 96f
        is IdleItem -> 90f
    }

    /** Size of the animated tick drawn on the right side of every alert pulse. */
    const val ALERT_TICK_SIZE = 20f

    /** Horizontal space reserved on the right wing for the animated tick (tick + small gap). */
    const val ALERT_TICK_ZONE = 22f

    /**
     * Width of an alert pulse pill. Every alert carries the animated tick on its right side, so the width
     * adds the tick zone; status pulses (no title) only hold the icon + spacer + tick.
     */
    fun alertWidth(title: String): Float =
        if (title.isEmpty()) 104f else (64f + title.length * 6.9f + 14f).coerceIn(136f, 252f)

    /** Width of a flat compact transient notice pill (slightly roomier than the old alert so titles fit). */
    fun noticeWidth(title: String): Float =
        if (title.isEmpty()) 104f else (alertWidth(title) + 18f).coerceAtMost(272f)

    /** Height of the expanded card. */
    fun expandedHeight(item: IslandItem): Float = when (item) {
        is com.floatingisland.core.model.CallItem -> 172f
        // Minimal Tailscale card (R36): 30 dp header + 10 dp gap + 36 dp slimmer actions + 22 dp padding.
        is com.floatingisland.core.model.TailscaleItem -> 100f
        is MusicItem -> 204f
        is ChargingItem -> 176f
        is FlashlightItem -> 148f
        is NotificationItem -> 142f
        is RecordingItem -> 144f
        is TimerItem -> 144f
        is StopwatchItem -> 144f
        is VolumeItem -> 156f
        is QuickControlsItem -> 196f
        is BarcodeItem -> 164f
        is TransferItem -> 148f
        is NotesItem -> 212f
        is NavigationItem -> 152f
        is NoticeItem -> 120f
        is AppSearchItem -> 176f
        is AppDrawerItem -> appDrawerHeight(item.visibleEntries.size)
        is IdleItem -> 232f
    }

    // ------------------------------------------------------------------------------------------------
    // Long-press app drawer card: clean headerless grid depending on how many shortcuts are selected.
    // Everything is derived from the entry count so the card grows smoothly and never leaves dead space.
    // ------------------------------------------------------------------------------------------------

    /** Outer padding and grid tokens shared with `AppDrawerCard` (dp). */
    const val APP_DRAWER_TOP = 14f
    const val APP_DRAWER_CELL = 80f
    const val APP_DRAWER_ROW_GAP = 8f
    const val APP_DRAWER_BOTTOM = 14f
    const val APP_DRAWER_EMPTY = 56f
    const val APP_DRAWER_MAX_COLUMNS = 4

    /**
     * Balanced column count for [count] shortcuts:
     * 1-4 -> one full row (1/2/3/4 cols), 5-6 -> 3x2, 7-8 -> 4x2.
     */
    fun appDrawerColumns(count: Int): Int {
        val visible = count.coerceIn(0, AppDrawer.MAX_ENTRIES)
        return when {
            visible <= 0 -> 1
            visible <= 4 -> visible
            visible <= 6 -> 3
            else -> APP_DRAWER_MAX_COLUMNS
        }
    }

    /** Grid height (dp) of the rows needed for [count] entries; empty selection keeps a compact hint. */
    fun appDrawerGridHeight(count: Int): Float {
        val visible = count.coerceIn(0, AppDrawer.MAX_ENTRIES)
        if (visible <= 0) return APP_DRAWER_EMPTY
        val columns = appDrawerColumns(visible)
        val rows = (visible + columns - 1) / columns
        return rows * APP_DRAWER_CELL + (rows - 1) * APP_DRAWER_ROW_GAP
    }

    /** Total expanded card height (dp) for [count] entries. */
    fun appDrawerHeight(count: Int): Float =
        APP_DRAWER_TOP + appDrawerGridHeight(count) + APP_DRAWER_BOTTOM

    // Card stack shown under the expanded active card: every queued item is listed so tapping the pill
    // reveals all active pills below the expanded card.
    const val STACK_MINI_HEIGHT = 46f
    /** Vertical air between the active card and each stacked pill widget (they are separate widgets). */
    const val STACK_GAP = 8f
    const val STACK_TOP_GAP = 8f
    const val STACK_BOTTOM_PAD = 8f
    const val STACK_INSET_H = 8f

    /** Extra height added to the expanded shell for [queueSize] queued items (all of them are shown). */
    fun stackExtraHeight(queueSize: Int): Float {
        if (queueSize <= 0) return 0f
        return STACK_TOP_GAP + queueSize * STACK_MINI_HEIGHT + (queueSize - 1) * STACK_GAP + STACK_BOTTOM_PAD
    }

    // ------------------------------------------------------------------------------------------------
    // Camera hole fit: the capsule wraps the front camera punch-hole with content on both wings and a
    // black "camera crown" above expanded cards. Nothing is ever drawn behind the camera.
    // ------------------------------------------------------------------------------------------------

    /** Calibrated default hole size (dp); the user fine-tunes width/height in Island settings. */
    const val CAMERA_HOLE_DEFAULT = 22f
    const val CAMERA_HOLE_MIN = 10f
    const val CAMERA_HOLE_MAX_WIDTH = 48f
    const val CAMERA_HOLE_MAX_HEIGHT = 30f

    /** Vertical distance from the default capsule top to the hole centre (the capsule is centred on the cutout). */
    const val CAMERA_HOLE_TOP = COMPACT_HEIGHT / 2f

    /** Vertical padding left above and below the hole when a tall hole makes the capsule grow. */
    const val CAMERA_HOLE_VERTICAL_PAD = 4f

    /** Small extra margin kept around the compact capsule inside its tight overlay window. */
    const val CAPSULE_WINDOW_EXTRA = 10f

    /** Distance from the screen side edge to the capsule when positioned left / right. */
    const val EDGE_MARGIN = 8f

    /** Distance from the screen bottom edge to the capsule when positioned at the bottom. */
    const val BOTTOM_MARGIN = 20f

    /** Outer horizontal padding of the hole-aware capsule (hugging the camera hole). */
    const val CAMERA_HOLE_EDGE_PAD = 3f

    /** Usable content width of each wing (left / right of the hole); compact by design. */
    const val CAMERA_HOLE_WING_WIDTH = 29f

    /** Gap between the hole edge and the wing content so text never touches the camera. */
    const val CAMERA_HOLE_CLEARANCE = 2f

    /** Gap between the hole bottom and the card content (top clearance inside an expanded card). */
    const val CAMERA_HOLE_CARD_GAP = 6f

    /** Smallest top padding used by the expanded cards; [cardHoleTopInset] is measured from here. */
    const val CAMERA_HOLE_CARD_BASE_PAD = 13f

    /** Extra width the hole adds to a capsule: both wings + outer pads + clearances = 68 dp. */
    const val CAMERA_HOLE_EXTRA_WIDTH =
        2f * (CAMERA_HOLE_EDGE_PAD + CAMERA_HOLE_WING_WIDTH + CAMERA_HOLE_CLEARANCE)

    /**
     * Extra width added to **each** wing when the idle clock needs a two-digit hour ("10:05", "11:30",
     * "12:45"): five characters at 12.5 sp do not fit in the base 29 dp wing and the clock used to be
     * ellipsized as "10:…". Both wings grow equally (33–34 dp) so the hole stays exactly centred.
     */
    const val CAMERA_HOLE_IDLE_TWO_DIGIT_HOUR_EXTRA = 5f

    /**
     * Compact message-unread counter geometry. The right wing shows a localized chip ("1 mensaje",
     * "2 messages", "2 mensagens"...). The width is sized for the longest supported language
     * (Portuguese "mensagens", 9 letters) so the label never ellipsizes in ES/EN/FR/PT.
     */
    private const val MESSAGE_COUNTER_CHAR_DP = 5.0f
    private const val MESSAGE_COUNTER_CHIP_PAD_DP = 4f
    private const val MESSAGE_COUNTER_WING_GAP_DP = 1f
    private const val MESSAGE_COUNTER_SINGLE_WORD_CHARS = 8 // "mensagem"
    private const val MESSAGE_COUNTER_PLURAL_WORD_CHARS = 9 // "mensagens"

    /** Characters of the localized counter label worst case across ES/EN/FR/PT for [unreadCount]. */
    fun messageCounterChars(unreadCount: Int): Int {
        val count = unreadCount.coerceAtLeast(1)
        val digits = count.toString().length
        val word = if (count == 1) MESSAGE_COUNTER_SINGLE_WORD_CHARS else MESSAGE_COUNTER_PLURAL_WORD_CHARS
        return digits + 1 + word
    }

    /** Extra width per wing (dp) needed by the unread counter chip for [unreadCount]. */
    fun messageCounterWingExtra(unreadCount: Int): Float {
        val textWidth = messageCounterChars(unreadCount) * MESSAGE_COUNTER_CHAR_DP
        val neededWing = textWidth + 2f * MESSAGE_COUNTER_CHIP_PAD_DP + MESSAGE_COUNTER_WING_GAP_DP
        return (neededWing - CAMERA_HOLE_WING_WIDTH).coerceAtLeast(2f)
    }

    /** Per-wing extra width required by [item]: two-digit idle clock, message counter or contact-name pills. */
    fun holeWingExtraWidth(item: IslandItem): Float = when {
        item is IdleItem && item.time.length > 4 -> CAMERA_HOLE_IDLE_TWO_DIGIT_HOUR_EXTRA
        item is NotificationItem && item.pillShowsSenderName -> contactNameWingExtra(item.sender)
        item is NotificationItem && item.pillShowsCounter -> messageCounterWingExtra(item.unreadCount)
        // Contact photo fits inside the base wing.
        item is NotificationItem -> 2f
        // Ringing call pills show the caller name on the right wing; grow symmetrically around the hole.
        item is CallItem && item.state == CallState.Ringing -> contactNameWingExtra(item.ringingLabel)
        else -> 0f
    }

    /** Extra width of a compact ringing call pill so the caller name fits (same rhythm as contact names). */
    fun callRingingWingExtra(item: CallItem): Float =
        if (item.state != CallState.Ringing) 0f
        else ((item.ringingLabel.trim().length.coerceIn(1, 10) - 5).coerceAtLeast(0) * 5f)

    /**
     * Extra width per wing so the contact name fits on the right wing next to the hole (bold 11.5 sp
     * needs ~7.4 dp per glyph; names longer than 10 characters ellipsize instead of pushing the pill
     * off-screen). Both wings grow equally so the camera hole stays centred.
     */
    fun contactNameWingExtra(sender: String): Float {
        val chars = sender.trim().length.coerceIn(1, 10)
        return (chars * 7.4f + 3f - CAMERA_HOLE_WING_WIDTH).coerceAtLeast(0f)
    }

    /** Clamps the hole width to the supported calibration range. */
    fun clampHoleWidth(holeWidthDp: Float): Float = holeWidthDp.coerceIn(CAMERA_HOLE_MIN, CAMERA_HOLE_MAX_WIDTH)

    /** Clamps the hole height to the supported calibration range. */
    fun clampHoleHeight(holeHeightDp: Float): Float = holeHeightDp.coerceIn(CAMERA_HOLE_MIN, CAMERA_HOLE_MAX_HEIGHT)

    /**
     * Height of the compact capsule wrapping the hole: the default 34 dp capsule until the hole is taller
     * than 26 dp ([CAMERA_HOLE_VERTICAL_PAD] above and below), then it grows with the hole so the camera
     * never touches the capsule edges (30 dp hole → 38 dp capsule, radius 19 dp).
     */
    fun compactHeightWithHole(holeHeightDp: Float): Float =
        max(COMPACT_HEIGHT, clampHoleHeight(holeHeightDp) + 2f * CAMERA_HOLE_VERTICAL_PAD)

    /** Corner radius of the hole-aware compact capsule: always half its height (full capsule). */
    fun compactRadiusWithHole(holeHeightDp: Float): Float = compactHeightWithHole(holeHeightDp) / 2f

    /** Vertical distance from the hole-aware capsule top to the hole centre (capsule centred on the cutout). */
    fun holeCenterInCapsule(holeHeightDp: Float): Float = compactHeightWithHole(holeHeightDp) / 2f

    // ------------------------------------------------------------------------------------------------
    // Custom compact pill size (R53): Auto by default; the user can pick a uniform width/height inside
    // safe bounds so every pill remains readable (minimums cover the widest/tallest content and the hole).
    // ------------------------------------------------------------------------------------------------

    /** Absolute minimum width for a custom compact pill (widened further by the hole / widest content). */
    const val PILL_WIDTH_MIN_DP = 80f

    /** Largest width the user can pick for the compact pill (also clamped to the screen width minus margins). */
    const val PILL_WIDTH_MAX_DP = 340f

    /** Largest height the user can pick for the compact capsule. */
    const val PILL_HEIGHT_MAX_DP = 56f

    /**
     * Global minimum width for a custom pill: with the camera hole, the widest hole capsule (two-digit idle
     * clock needs 10 dp extra); without it, the widest natural compact pill (notification = 118 dp) so every
     * pill type shares the chosen width without clipping its text.
     */
    fun pillMinWidth(holeEnabled: Boolean, holeWidthDp: Float): Float =
        if (holeEnabled) {
            max(PILL_WIDTH_MIN_DP, compactWidthWithHole(IdleItem(time = "10:05"), holeWidthDp))
        } else {
            max(PILL_WIDTH_MIN_DP, 118f)
        }

    /** Maximum width for a custom pill on a display of [screenWidthDp] (never wider than the screen minus 8 dp/side). */
    fun pillMaxWidth(screenWidthDp: Float = Float.MAX_VALUE): Float =
        if (screenWidthDp == Float.MAX_VALUE) PILL_WIDTH_MAX_DP
        else max(PILL_WIDTH_MIN_DP, min(PILL_WIDTH_MAX_DP, screenWidthDp - 16f))

    /**
     * Width of a compact pill. Auto ([customWidthDp] == null) keeps the existing content/hole-aware width;
     * a custom width is clamped between [pillMinWidth] (and the item's own natural width, so text never
     * clips) and [pillMaxWidth], giving all compact pills the same chosen size.
     */
    fun pillWidthFor(
        item: IslandItem,
        holeEnabled: Boolean,
        holeWidthDp: Float,
        customWidthDp: Float?,
        screenWidthDp: Float = Float.MAX_VALUE,
    ): Float {
        val auto = if (holeEnabled) compactWidthWithHole(item, holeWidthDp) else compactWidth(item)
        if (customWidthDp == null) return auto
        val minWidth = max(pillMinWidth(holeEnabled, holeWidthDp), auto)
        val maxWidth = max(minWidth, pillMaxWidth(screenWidthDp))
        return customWidthDp.coerceIn(minWidth, maxWidth)
    }

    /** Minimum height of a compact pill: the default 34 dp / hole-aware height. */
    fun pillMinHeight(holeEnabled: Boolean, holeHeightDp: Float): Float =
        if (holeEnabled) compactHeightWithHole(holeHeightDp) else COMPACT_HEIGHT

    /**
     * Height of a compact pill. Auto ([customHeightDp] == null) keeps the existing 34 dp / hole-aware height;
     * a custom height is clamped between [pillMinHeight] and [PILL_HEIGHT_MAX_DP] so content never clips.
     */
    fun pillHeightFor(holeEnabled: Boolean, holeHeightDp: Float, customHeightDp: Float?): Float {
        val minHeight = pillMinHeight(holeEnabled, holeHeightDp)
        if (customHeightDp == null) return minHeight
        return customHeightDp.coerceIn(minHeight, max(minHeight, PILL_HEIGHT_MAX_DP))
    }

    /** Corner radius of the compact capsule: always half its height (perfect stadium/circle ends). */
    fun pillRadiusFor(heightDp: Float): Float = heightDp / 2f

    /**
     * Width of the compact capsule wrapping the hole: wings + clearance + hole + clearance + wings.
     * Every item gets the same compact capsule (hole + 68 dp = 90 dp with a 22 dp hole), except the idle
     * clock with a two-digit hour, which adds [CAMERA_HOLE_IDLE_TWO_DIGIT_HOUR_EXTRA] dp per wing (+10 dp)
     * so "10:05", "11:30" and "12:45" are shown in full instead of ellipsized.
     */
    fun compactWidthWithHole(item: IslandItem, holeWidthDp: Float): Float =
        if (item is NoticeItem) {
            alertWidthWithHole(item.alert.title, holeWidthDp, PILL_WIDTH_MAX_DP)
        } else {
            clampHoleWidth(holeWidthDp) + CAMERA_HOLE_EXTRA_WIDTH + 2f * holeWingExtraWidth(item)
        }

    /**
     * Width of an alert pulse pill around the hole. Both wings are symmetric about the hole: the icon sits
     * on the left wing and the title + animated tick on the right wing. Status pulses (empty title) only
     * need the icon on the left wing and the tick on the right wing, so they are the compact capsule width.
     */
    fun alertWidthWithHole(title: String, holeWidthDp: Float, maxWidthDp: Float = Float.MAX_VALUE): Float {
        val hole = clampHoleWidth(holeWidthDp)
        // Percentage titles (the minimal "100%" / "15%" battery notices) are drawn at 15 sp bold:
        // reserve ~10.5 dp per glyph and a 52 dp minimum so they never ellipsize inside the right wing,
        // even at large system font scales (~1.3x). Other titles keep the existing 6.9 dp/char estimate
        // so their capsule widths stay unchanged.
        val titleW = if (title.endsWith("%")) max(title.length * 10.5f + 10f, 52f) else title.length * 6.9f + 10f
        val wing = if (title.isEmpty()) {
            CAMERA_HOLE_WING_WIDTH
        } else {
            max(CAMERA_HOLE_WING_WIDTH, titleW + ALERT_TICK_ZONE)
        }
        val raw = hole + 2f * (CAMERA_HOLE_EDGE_PAD + wing + CAMERA_HOLE_CLEARANCE)
        val minWidth = hole + CAMERA_HOLE_EXTRA_WIDTH
        // Never wider than the screen (minus side margins): long alert titles are ellipsized inside the wings
        // instead of pushing the pill off both edges of the display.
        return min(raw, maxWidthDp).coerceAtLeast(minWidth)
    }

    /** X offset (dp from the capsule left edge) where the centred hole starts. */
    fun holeLeftInCapsule(capsuleWidthDp: Float, holeWidthDp: Float): Float =
        ((capsuleWidthDp - clampHoleWidth(holeWidthDp)) / 2f).coerceAtLeast(0f)

    /**
     * Extra top padding injected into the content of an expanded card so text/icons never sit behind the
     * camera hole. The card itself fills the whole shell from the top (no black strip): its background
     * reaches the shell top and only its content is pushed down by this inset. 21 dp at the default
     * 22 dp hole (hole bottom 28 dp + 6 dp gap − 13 dp base card padding).
     */
    fun cardHoleTopInset(
        holeHeightDp: Float,
        pillHeightDp: Float = compactHeightWithHole(holeHeightDp),
    ): Float =
        (pillHeightDp / 2f + clampHoleHeight(holeHeightDp) / 2f +
            CAMERA_HOLE_CARD_GAP - CAMERA_HOLE_CARD_BASE_PAD)
            .coerceAtLeast(0f)

    /** Total expanded shell height when the camera hole is respected: full-bleed card + content inset. */
    fun expandedHeightWithHole(item: IslandItem, holeHeightDp: Float): Float =
        expandedHeight(item) + cardHoleTopInset(holeHeightDp)
}
