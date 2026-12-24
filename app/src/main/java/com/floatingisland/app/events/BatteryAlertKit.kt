package com.floatingisland.app.events

/** Battery alerts emitted by [BatteryAlertTracker]. */
enum class BatteryAlert { Full, Low }

/**
 * Pure edge detector for battery notifications: fires [BatteryAlert.Full] once when a charging battery
 * reaches 100 % (re-armed only after it drops below 100 % or is unplugged) and [BatteryAlert.Low] once
 * when an unplugged battery crosses at or below 15 % (re-armed once it rises above 20 % or is plugged).
 * Each alert can be disabled independently by the home-page switches.
 */
class BatteryAlertTracker {
    private var lastPercent: Int? = null
    private var lastPlugged: Boolean? = null
    private var fullSent = false
    private var lowSent = false

    fun onBattery(percent: Int, plugged: Boolean, fullEnabled: Boolean, lowEnabled: Boolean): BatteryAlert? {
        val pct = percent.coerceIn(0, 100)
        val previous = lastPercent
        val wasPlugged = lastPlugged == true
        lastPercent = pct
        lastPlugged = plugged
        if (plugged) {
            lowSent = false
            if (pct < 100) fullSent = false
            if (fullEnabled && pct >= 100 && !fullSent) {
                fullSent = true
                return BatteryAlert.Full
            }
        } else {
            fullSent = false
            if (pct > 20) lowSent = false
            if (lowEnabled && pct <= 15 && !lowSent && (previous == null || previous > 15 || wasPlugged)) {
                lowSent = true
                return BatteryAlert.Low
            }
        }
        return null
    }

    fun reset() {
        lastPercent = null
        lastPlugged = null
        fullSent = false
        lowSent = false
    }
}
