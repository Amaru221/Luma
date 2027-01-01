package com.floatingisland.app.data

import com.floatingisland.core.model.AppDrawer

/**
 * Pure selection rules of the long-press app drawer (up to [AppDrawer.MAX_ENTRIES] entries, selection
 * order preserved, duplicates/blank ids removed). Kept Android-free so it is unit-tested directly.
 */
object AppDrawerSelection {

    fun normalize(entries: List<String>): List<String> =
        entries.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(AppDrawer.MAX_ENTRIES)

    /** True when [id] can be added: already selected, or the drawer still has free slots. */
    fun canAdd(entries: List<String>, id: String): Boolean {
        val current = normalize(entries)
        return id in current || current.size < AppDrawer.MAX_ENTRIES
    }

    /** Toggles [id] in place: removes it if selected, adds it if there is room, otherwise no-op. */
    fun toggle(entries: List<String>, id: String): List<String> {
        val current = normalize(entries)
        return when {
            id in current -> current - id
            current.size >= AppDrawer.MAX_ENTRIES -> current
            else -> current + id
        }
    }
}
