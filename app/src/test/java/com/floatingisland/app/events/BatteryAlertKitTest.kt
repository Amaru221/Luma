package com.floatingisland.app.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryAlertKitTest {

    @Test
    fun `full charge alert fires once per charge cycle and re-arms below 100 or on replug`() {
        val tracker = BatteryAlertTracker()
        assertNull(tracker.onBattery(99, plugged = true, fullEnabled = true, lowEnabled = true))
        assertEquals(BatteryAlert.Full, tracker.onBattery(100, true, true, true))
        assertNull(tracker.onBattery(100, true, true, true))
        assertNull(tracker.onBattery(99, true, true, true))
        assertEquals(BatteryAlert.Full, tracker.onBattery(100, true, true, true))
        // Unplugging resets the guard so the next full charge alerts again.
        assertNull(tracker.onBattery(100, false, true, true))
        assertEquals(BatteryAlert.Full, tracker.onBattery(100, true, true, true))
    }

    @Test
    fun `full charge alert respects its toggle`() {
        val tracker = BatteryAlertTracker()
        assertNull(tracker.onBattery(100, plugged = true, fullEnabled = false, lowEnabled = true))
        assertEquals(BatteryAlert.Full, tracker.onBattery(100, true, true, true))
        assertNull(tracker.onBattery(99, true, false, true))
        assertNull(tracker.onBattery(100, true, false, true))
        assertEquals(BatteryAlert.Full, tracker.onBattery(100, true, true, true))
    }

    @Test
    fun `low battery alert fires on crossing 15 percent while unplugged and re-arms above 20`() {
        val tracker = BatteryAlertTracker()
        assertNull(tracker.onBattery(20, plugged = false, fullEnabled = true, lowEnabled = true))
        assertEquals(BatteryAlert.Low, tracker.onBattery(15, false, true, true))
        assertNull(tracker.onBattery(14, false, true, true))
        assertNull(tracker.onBattery(10, false, true, true))
        // Charging re-arms the low alert once the battery is above 20 again.
        assertNull(tracker.onBattery(30, true, true, true))
        assertNull(tracker.onBattery(25, false, true, true))
        assertNull(tracker.onBattery(21, false, true, true))
        assertEquals(BatteryAlert.Low, tracker.onBattery(15, false, true, true))
    }

    @Test
    fun `low battery alert fires when unplugging at a low level and respects its toggle`() {
        val tracker = BatteryAlertTracker()
        assertNull(tracker.onBattery(10, plugged = true, fullEnabled = true, lowEnabled = true))
        assertEquals(BatteryAlert.Low, tracker.onBattery(10, false, true, true))
        assertNull(tracker.onBattery(10, false, true, true))

        val disabled = BatteryAlertTracker()
        assertNull(disabled.onBattery(20, false, true, false))
        assertNull(disabled.onBattery(15, false, true, false))
        assertNull(disabled.onBattery(14, false, true, false))
        // Enabling afterwards on a fresh crossing alerts normally.
        assertNull(disabled.onBattery(25, false, true, true))
        assertEquals(BatteryAlert.Low, disabled.onBattery(15, false, true, true))
    }

    @Test
    fun `reset clears last level and guards`() {
        val tracker = BatteryAlertTracker()
        assertEquals(BatteryAlert.Full, tracker.onBattery(100, true, true, true))
        tracker.reset()
        assertNull(tracker.onBattery(100, false, true, true))
        assertEquals(BatteryAlert.Full, tracker.onBattery(100, true, true, true))
        assertNull(tracker.onBattery(100, true, true, true))
    }
}
