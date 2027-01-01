package com.floatingisland.app.overlay

import android.content.Context
import com.floatingisland.core.machine.IslandRecoverySnapshot

/** Persisted recovery snapshot plus the wall-clock time it was saved (for the freshness cap). */
data class PersistedRecovery(
    val snapshot: IslandRecoverySnapshot,
    val savedAtMs: Long,
)

/**
 * N3 persistence for the overlay's active pill + queue order across process death / service reconnect.
 * Kept in its own SharedPreferences file so it is independent from user settings and reset operations.
 * Only key/order metadata is stored (no notification body, media metadata or call details), and
 * payloads are always refreshed by the real sources' resync when the new session starts.
 */
object OverlayRecoveryStore {
    private const val PREFS = "luma_recovery"
    private const val KEY_ACTIVE = "active_key"
    private const val KEY_QUEUE = "queue_keys"
    private const val KEY_SAVED_AT = "saved_at_ms"
    private const val SEP = "\u001F"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): PersistedRecovery? {
        val p = prefs(context)
        val active = p.getString(KEY_ACTIVE, null)?.takeIf { it.isNotBlank() } ?: return null
        val savedAt = p.getLong(KEY_SAVED_AT, 0L)
        val queue = p.getString(KEY_QUEUE, "")
            .orEmpty()
            .split(SEP)
            .filter { it.isNotBlank() }
            .distinct()
            .filterNot { it == active }
        return PersistedRecovery(
            snapshot = IslandRecoverySnapshot(activeKey = active, queueKeys = queue),
            savedAtMs = savedAt,
        )
    }

    fun save(
        context: Context,
        snapshot: IslandRecoverySnapshot,
        savedAtMs: Long = System.currentTimeMillis(),
    ) {
        prefs(context).edit()
            .putString(KEY_ACTIVE, snapshot.activeKey)
            .putString(KEY_QUEUE, snapshot.queueKeys.joinToString(SEP))
            .putLong(KEY_SAVED_AT, savedAtMs)
            .apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
