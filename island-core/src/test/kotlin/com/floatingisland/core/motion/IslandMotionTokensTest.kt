package com.floatingisland.core.motion

import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.MusicItem
import com.floatingisland.core.model.NotificationItem
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IslandMotionTokensTest {

    @Test
    fun `overshoot matches analytic damping ratios`() {
        assertEquals(0f, overshootFraction(1f))
        assertTrue(abs(overshootFraction(0.80f) - 0.0152f) < 0.001f)
        assertTrue(abs(overshootFraction(0.72f) - 0.0384f) < 0.001f)
        assertTrue(abs(overshootFraction(0.55f) - 0.1263f) < 0.001f)
        assertTrue(abs(overshootFraction(0.70f) - 0.0462f) < 0.001f)
    }

    @Test
    fun `spring reaches target around the expected time`() {
        // stiffness 380, zeta 0.8: omega_n ~ 19.5 rad/s, envelope exp(-15.6 t)
        val reach99 = springTimeToProgressMs(380f, 0.80f, 0.99f)
        assertTrue(reach99 in 180..350, "reach99=$reach99")
        // Critically damped collapse height: sqrt(300) = 17.3 rad/s
        val settle = springTimeToProgressMs(300f, 1f, 0.99f)
        assertTrue(settle in 320..520, "settle=$settle")
        // Overshooting spring must exceed 1 at some point
        val peak = (0..600 step 5).maxOf { springProgressAt(380f, 0.80f, it.toFloat()) }
        assertTrue(peak > 1.01f && peak < 1.03f, "peak=$peak")
    }

    @Test
    fun `settle time respects epsilon`() {
        val t = springSettleTimeMs(300f, 0.72f, epsilon = 0.005f)
        assertTrue(t in 350..500, "t=$t")
    }

    @Test
    fun `geometry tokens are sane and self consistent`() {
        assertTrue(IslandDimens.expandedWidth(411f) <= 408f)
        assertEquals(395f, IslandDimens.expandedWidth(411f))
        assertEquals(320f, IslandDimens.expandedWidth(336f))
        assertTrue(IslandDimens.expandedWidth(200f) >= IslandDimens.EXPANDED_MIN_WIDTH)
        for (item in listOf(
            MusicItem(title = "t", artist = "a", positionMs = 0, durationMs = 1, isPlaying = true, accent = 0, accentSecondary = 0),
            ChargingItem(percent = 50),
            FlashlightItem(),
            NotificationItem(sender = "Cat", message = "hi"),
            IdleItem(),
        )) {
            assertTrue(IslandDimens.compactWidth(item) >= IslandDimens.COMPACT_MIN_WIDTH)
            assertTrue(IslandDimens.expandedHeight(item) > IslandDimens.COMPACT_HEIGHT)
        }
    }

    @Test
    fun `content windows do not overlap at the extremes`() {
        // At compact (travel = 0) only pill is visible; at expanded (travel = 1) only card is visible
        assertTrue(IslandMotionTokens.PILL_FADE_END < IslandMotionTokens.CARD_FADE_END)
        assertTrue(IslandMotionTokens.PILL_FADE_START < IslandMotionTokens.CARD_FADE_START)
        assertTrue(IslandMotionTokens.CARD_SCALE_FROM < 1f)
        assertTrue(IslandMotionTokens.PILL_SCALE_TO < 1f)
    }
}
