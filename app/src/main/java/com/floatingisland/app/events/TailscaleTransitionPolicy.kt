package com.floatingisland.app.events

import com.floatingisland.core.model.TailscaleTransition

/**
 * Pure rules for the Tailscale loading transition shown while the VPN acknowledges a connect /
 * disconnect action sent through Tailscale's automation broadcast.
 *
 *  - Sending an action sets [TailscaleTransition.Connecting] or [TailscaleTransition.Disconnecting]
 *    until the real VPN state reaches the target.
 *  - While the transition is pending, repeated taps are ignored and the real state is kept
 *    ([resolve] returns the same pending transition).
 *  - If Tailscale never answers, the pending transition is cleared after [TIMEOUT_MS] so the widget
 *    returns to the real state instead of spinning forever.
 */
object TailscaleTransitionPolicy {

    /** Maximum time the loading transition waits for Tailscale before reverting to the real state. */
    const val TIMEOUT_MS = 15_000L

    /** Pending transition that corresponds to an action targeting [targetConnected]. */
    fun pendingFor(targetConnected: Boolean): TailscaleTransition =
        if (targetConnected) TailscaleTransition.Connecting else TailscaleTransition.Disconnecting

    /** Target VPN state represented by a pending transition. */
    fun targetConnected(pending: TailscaleTransition): Boolean =
        pending == TailscaleTransition.Connecting

    /**
     * Keeps [pending] while the real [connected] state has not reached its target, and clears it
     * (returns null) as soon as the target is reached. Null pending stays null.
     */
    fun resolve(pending: TailscaleTransition?, connected: Boolean): TailscaleTransition? = when (pending) {
        null -> null
        TailscaleTransition.Connecting -> if (connected) null else pending
        TailscaleTransition.Disconnecting -> if (!connected) null else pending
    }
}
