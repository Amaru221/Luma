package com.floatingisland.core.machine

import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem

/** Visual states of the island. Geometry is animated by the motion layer; this is the single source of truth. */
sealed interface IslandState {
    data object Hidden : IslandState

    data class Compact(
        val active: IslandItem,
        val queue: List<IslandItem> = emptyList(),
    ) : IslandState

    data class Expanded(
        val active: IslandItem,
        val queue: List<IslandItem> = emptyList(),
    ) : IslandState

    data class Alert(
        val alert: IslandAlert,
        val previous: IslandItem? = null,
        val queue: List<IslandItem> = emptyList(),
    ) : IslandState

    /**
     * Exit animation in progress. When it settles the coordinator emits [IslandIntent.TransitionFinished].
     *
     * @param active content shown on the exiting card while it collapses / hides
     * @param queue remaining queue once the transition settles
     * @param nextActive content shown by the compact pill while collapsing and after settling
     */
    data class Dismissing(
        val active: IslandItem?,
        val queue: List<IslandItem> = emptyList(),
        val target: DismissTarget = DismissTarget.Hidden,
        val nextActive: IslandItem? = active,
    ) : IslandState
}

enum class DismissTarget { Hidden, Compact }

/** Item that best represents the current stage content (used by the renderer and the coordinator). */
val IslandState.displayItem: IslandItem?
    get() = when (this) {
        is IslandState.Compact -> active
        is IslandState.Expanded -> active
        is IslandState.Alert -> previous
        is IslandState.Dismissing -> nextActive ?: active
        IslandState.Hidden -> null
    }

/** Pending (queued) items of the current state. */
val IslandState.queueItems: List<IslandItem>
    get() = when (this) {
        is IslandState.Compact -> queue
        is IslandState.Expanded -> queue
        is IslandState.Alert -> queue
        is IslandState.Dismissing -> queue
        IslandState.Hidden -> emptyList()
    }

val IslandState.isOnStage: Boolean get() = this !is IslandState.Hidden
