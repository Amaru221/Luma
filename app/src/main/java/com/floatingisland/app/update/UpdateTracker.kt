package com.floatingisland.app.update

/** Pure gate deciding when the post-update "what's new" modal must be shown. */
object UpdateTracker {
    /**
     * True only when the app was already installed before and its version code increased: a clean
     * install (lastSeen <= 0) or the same/older version never shows the modal.
     */
    fun shouldShowWhatsNew(lastSeenVersionCode: Int, currentVersionCode: Int): Boolean =
        lastSeenVersionCode > 0 && currentVersionCode > lastSeenVersionCode

    /**
     * Fallback for users updating from a version that did not store [lastSeenVersionCode] yet (no prefs):
     * Android sets [lastUpdateTime] to the update install time while [firstInstallTime] stays at the
     * original install. A clean install has both timestamps almost equal, so a clear difference means
     * this launch follows an update and the what's-new modal should be shown once.
     */
    fun looksLikeUpdate(
        firstInstallTime: Long,
        lastUpdateTime: Long,
        thresholdMs: Long = 5_000L,
    ): Boolean = firstInstallTime > 0L && lastUpdateTime > 0L && lastUpdateTime - firstInstallTime > thresholdMs
}
