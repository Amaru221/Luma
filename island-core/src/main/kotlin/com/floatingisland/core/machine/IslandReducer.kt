package com.floatingisland.core.machine

import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.priority

/**
 * Pure, deterministic island state machine. No Android, no coroutines, no clocks: every transition is a
 * function of the previous state and one intent, which makes the whole behaviour unit-testable.
 *
 * Queue semantics: [IslandState.Compact.queue] and friends hold pending items sorted by priority (stable
 * for ties). Idle is never queued: it is the fallback content when nothing else is left.
 */
object IslandReducer {

    private const val FALLBACK_IDLE_KEY = "idle"

    private fun isFallbackIdle(item: IslandItem?): Boolean =
        item is IdleItem && item.key == FALLBACK_IDLE_KEY

    fun reduce(
        state: IslandState,
        intent: IslandIntent,
        order: PillOrder = PillOrder.Default,
    ): IslandState = when (intent) {
        is IslandIntent.Show -> show(state, intent.item, order)
        is IslandIntent.Update -> update(state, intent.item)
        is IslandIntent.Focus -> focus(state, intent.item)
        is IslandIntent.FocusKeeping -> focusKeeping(state, intent.item, order)
        is IslandIntent.Pulse -> pulse(state, intent.alert)
        is IslandIntent.Remove -> remove(state, intent.key)
        is IslandIntent.Restore -> restore(state, intent.activeKey, intent.queueKeys, order)
        is IslandIntent.PromoteQueued -> promoteQueued(state, intent.index)
        IslandIntent.Tap -> tap(state)
        IslandIntent.Collapse -> collapse(state)
        IslandIntent.SwipeUpDismiss -> swipeUpDismiss(state)
        IslandIntent.DismissActive -> dismissActive(state)
        is IslandIntent.Cycle -> cycle(state, intent.direction, intent.includeIdle, intent.idleItem)
        IslandIntent.LongPress -> state
        IslandIntent.Hide -> hide(state)
        is IslandIntent.Timeout -> timeout(state, intent.kind)
        IslandIntent.TransitionFinished -> transitionFinished(state)
    }

    // ---------------------------------------------------------------- Show / Update / Focus

    private fun show(state: IslandState, item: IslandItem, order: PillOrder): IslandState {
        // N16: the fallback Idle pill (key "idle") keeps its special role; additional simultaneous Idle
        // widgets (key "idle:clock" / "idle:weather") behave like regular lowest-priority widgets.
        val fallbackIdle = isFallbackIdle(item)
        val itemRank = order.rankOf(item)
        return when (state) {
            IslandState.Hidden -> IslandState.Compact(item)

            is IslandState.Compact -> {
                val activeRank = order.rankOf(state.active)
                if (fallbackIdle) {
                    if (state.active is IdleItem) IslandState.Compact(item, state.queue) else state
                } else if (state.active.key == item.key) {
                    IslandState.Compact(item, state.queue)
                } else if (itemRank <= activeRank) {
                    // Equal priority: newest wins (a newer notification replaces the old one). If the item
                    // was already waiting in the queue it is promoted, so its old queued snapshot is removed
                    // (otherwise the same pill would appear twice: active + queued).
                    val base = state.queue.filterNot { it.key == item.key }
                    val queued = if (isFallbackIdle(state.active)) base
                    else enqueue(base, state.active, item.key, order)
                    IslandState.Compact(item, queued)
                } else {
                    IslandState.Compact(state.active, enqueue(state.queue, item, state.active.key, order))
                }
            }

            is IslandState.Expanded -> {
                val activeRank = order.rankOf(state.active)
                if (fallbackIdle) {
                    if (state.active is IdleItem) IslandState.Expanded(item, state.queue) else state
                } else if (state.active.key == item.key) {
                    IslandState.Expanded(item, state.queue)
                } else if (activeRank == 0 && itemRank > 0) {
                    // An active top-priority item is never replaced by a lower priority live activity.
                    IslandState.Expanded(state.active, enqueue(state.queue, item, state.active.key, order))
                } else if (itemRank == 0 && activeRank > 0) {
                    // The top-priority item preempts even an expanded card; the old card waits in the
                    // queue and the promoted item's old queued snapshot (if any) is removed.
                    val base = state.queue.filterNot { it.key == item.key }
                    val queued = if (isFallbackIdle(state.active)) base
                    else enqueue(base, state.active, item.key, order)
                    IslandState.Expanded(item, queued)
                } else {
                    IslandState.Expanded(state.active, enqueue(state.queue, item, state.active.key, order))
                }
            }

            is IslandState.Alert -> {
                if (fallbackIdle) state
                else IslandState.Alert(state.alert, state.previous, enqueue(state.queue, item, state.previous?.key, order))
            }

            is IslandState.Dismissing -> {
                // A new event during an exit animation reverses it: the island comes back as a compact pill.
                if (fallbackIdle && state.active !is IdleItem) state
                else IslandState.Compact(item, state.queue.filterNot { it.key == item.key })
            }
        }
    }

    private fun update(state: IslandState, item: IslandItem): IslandState = when (state) {
        IslandState.Hidden -> state
        is IslandState.Compact ->
            if (state.active.key == item.key) state.copy(active = item)
            else state.copy(queue = replaceInQueue(state.queue, item))
        is IslandState.Expanded ->
            if (state.active.key == item.key) state.copy(active = item)
            else state.copy(queue = replaceInQueue(state.queue, item))
        is IslandState.Alert -> state.copy(
            previous = if (state.previous?.key == item.key) item else state.previous,
            queue = replaceInQueue(state.queue, item),
        )
        is IslandState.Dismissing -> state.copy(
            active = if (state.active?.key == item.key) item else state.active,
            nextActive = if (state.nextActive?.key == item.key) item else state.nextActive,
            queue = replaceInQueue(state.queue, item),
        )
    }

    private fun focus(state: IslandState, item: IslandItem): IslandState {
        val remaining = state.queueItems.filterNot { it.key == item.key }
        return when (state) {
            IslandState.Hidden -> IslandState.Compact(item)
            is IslandState.Compact -> IslandState.Compact(item, remaining)
            is IslandState.Expanded -> IslandState.Expanded(item, remaining)
            is IslandState.Alert -> IslandState.Compact(item, remaining)
            is IslandState.Dismissing -> IslandState.Compact(item, remaining)
        }
    }

    /**
     * Like [focus] but the item that was on stage is kept in the queue (sorted by priority) instead of
     * being dropped, so every live pill stays reachable by swiping or in the expanded stack.
     */
    private fun focusKeeping(state: IslandState, item: IslandItem, order: PillOrder): IslandState {
        val previous = when (state) {
            IslandState.Hidden -> null
            is IslandState.Compact -> state.active
            is IslandState.Expanded -> state.active
            is IslandState.Alert -> state.previous
            is IslandState.Dismissing -> state.nextActive ?: state.active
        }
        val remaining = state.queueItems.filterNot { it.key == item.key }
        val queue = if (previous != null && previous.key != item.key && !isFallbackIdle(previous)) {
            if (previous is AppDrawerItem) {
                // A tool/widget opened from the app drawer keeps the drawer at the front of the queue so
                // turning the tool off or closing its card returns straight to the drawer.
                listOf(previous) + remaining
            } else {
                enqueue(remaining, previous, item.key, order)
            }
        } else {
            remaining
        }
        return if (state is IslandState.Expanded) IslandState.Expanded(item, queue)
        else IslandState.Compact(item, queue)
    }

    private fun pulse(state: IslandState, alert: IslandAlert): IslandState = when (state) {
        IslandState.Hidden -> IslandState.Alert(alert, previous = null)
        is IslandState.Compact -> IslandState.Alert(alert, previous = state.active, queue = state.queue)
        is IslandState.Expanded -> IslandState.Alert(alert, previous = state.active, queue = state.queue)
        is IslandState.Alert -> IslandState.Alert(alert, state.previous, state.queue)
        is IslandState.Dismissing -> IslandState.Alert(alert, previous = state.nextActive ?: state.active, queue = state.queue)
    }

    private fun remove(state: IslandState, key: String): IslandState = when (state) {
        IslandState.Hidden -> state
        is IslandState.Compact -> when {
            state.active.key != key -> state.copy(queue = state.queue.filterNot { it.key == key })
            state.queue.isNotEmpty() -> {
                val (next, rest) = promoteFromQueue(state.queue)
                IslandState.Compact(next, rest)
            }
            isFallbackIdle(state.active) -> IslandState.Dismissing(state.active, emptyList(), DismissTarget.Hidden, null)
            else -> IslandState.Compact(IdleItem(), emptyList())
        }
        is IslandState.Expanded -> when {
            state.active.key != key -> state.copy(queue = state.queue.filterNot { it.key == key })
            else -> {
                val drawer = state.queue.firstDrawer()
                if (drawer != null) {
                    returnToDrawer(drawer, state.queue)
                } else if (state.queue.any { it !is IdleItem }) {
                    val (next, rest) = promoteFromQueue(state.queue)
                    IslandState.Expanded(next, rest)
                } else {
                    IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, IdleItem())
                }
            }
        }
        is IslandState.Alert -> state.copy(
            previous = if (state.previous?.key == key) null else state.previous,
            queue = state.queue.filterNot { it.key == key },
        )
        is IslandState.Dismissing -> state.copy(queue = state.queue.filterNot { it.key == key })
    }

    // ---------------------------------------------------------------- Recovery (N3)

    /**
     * Reorders the already-resynced [state] using a persisted [IslandIntent.Restore]: the saved active
     * pill wins if it is still present, then the rest follow the saved queue order, and any pill that
     * arrived after the snapshot keeps its current relative order at the end. Missing saved keys are
     * ignored, duplicates are impossible (items are keyed) and non-restorable pills (transient notice /
     * volume) stay where they are if the state was not restorable. Hidden and Idle-only states are no-ops.
     */
    private fun restore(
        state: IslandState,
        activeKey: String?,
        queueKeys: List<String>,
        order: PillOrder,
    ): IslandState {
        if (state is IslandState.Hidden) return state
        val primary: IslandItem? = when (state) {
            IslandState.Hidden -> null
            is IslandState.Compact -> state.active
            is IslandState.Expanded -> state.active
            is IslandState.Alert -> state.previous
            is IslandState.Dismissing -> state.nextActive ?: state.active
        }
        val present = ArrayList<IslandItem>()
        fun add(item: IslandItem?) {
            if (item == null || isFallbackIdle(item)) return
            if (present.none { it.key == item.key }) present.add(item)
        }
        add(primary)
        when (state) {
            is IslandState.Compact -> state.queue.forEach(::add)
            is IslandState.Expanded -> state.queue.forEach(::add)
            is IslandState.Alert -> state.queue.forEach(::add)
            is IslandState.Dismissing -> {
                state.queue.forEach(::add)
                add(state.active)
            }
            IslandState.Hidden -> Unit
        }
        if (present.isEmpty()) return state

        val savedOrder = (listOfNotNull(activeKey) + queueKeys).filter { it.isNotBlank() }
        val savedActive = activeKey?.let { key -> present.firstOrNull { it.key == key } }
        val currentActive = primary?.takeIf { !isFallbackIdle(it) && present.any { p -> p.key == it.key } }
        // N16: when resync brought back the primary resting Idle, a custom free order that ranks Idle
        // above the saved real pill keeps the resting pill in front (the saved pill stays queued). With
        // the default order the restored selection still wins, preserving the N3 behaviour.
        val idlePrimary: IslandItem? = primary?.takeIf { isFallbackIdle(it) }
        val idleKeepsFront = idlePrimary != null &&
            (savedActive == null || order.rankOf(idlePrimary) < order.rankOf(savedActive))
        val chosenActive: IslandItem = when {
            idleKeepsFront -> idlePrimary!!
            savedActive != null -> savedActive
            currentActive != null -> currentActive
            else -> savedOrder.firstNotNullOfOrNull { key -> present.firstOrNull { it.key == key } }
                ?: present.first()
        }
        val orderIndex = savedOrder.withIndex().associate { (index, key) -> key to index }
        val queue = present
            .filterNot { it.key == chosenActive.key }
            .sortedBy { item -> orderIndex[item.key] ?: Int.MAX_VALUE }
        return if (state is IslandState.Expanded) {
            IslandState.Expanded(chosenActive, queue)
        } else {
            IslandState.Compact(chosenActive, queue)
        }
    }

    // ---------------------------------------------------------------- Stack

    /**
     * Promotes the queued item at [index] to active while expanding. The previously active item moves to the
     * front of the queue so the stack keeps a natural "most recent behind the front" order. Out-of-range
     * indices and non-expanded states are ignored.
     */
    private fun promoteQueued(state: IslandState, index: Int): IslandState {
        if (state !is IslandState.Expanded) return state
        if (index !in state.queue.indices) return state
        val chosen = state.queue[index]
        val rest = state.queue.filterIndexed { i, _ -> i != index }
        val newQueue = if (isFallbackIdle(state.active)) rest else listOf(state.active) + rest
        return IslandState.Expanded(active = chosen, queue = newQueue)
    }

    // ---------------------------------------------------------------- Gestures

    private fun tap(state: IslandState): IslandState = when (state) {
        IslandState.Hidden -> state
        is IslandState.Compact -> IslandState.Expanded(state.active, state.queue)
        is IslandState.Expanded -> IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, state.active)
        is IslandState.Alert -> compactAfterAlert(state.previous, state.queue)
        is IslandState.Dismissing -> when (state.target) {
            DismissTarget.Compact -> state.nextActive?.let { IslandState.Expanded(it, state.queue) } ?: state
            DismissTarget.Hidden -> state
        }
    }

    private fun collapse(state: IslandState): IslandState = when (state) {
        // The app drawer is an overlay panel, never a compact pill: closing its card returns to the
        // previous pill/queue (or Idle) instead of leaving a drawer pill behind.
        is IslandState.Expanded -> when {
            state.active is AppDrawerItem -> dismissActive(state)
            else -> {
                val drawer = state.queue.firstDrawer()
                if (drawer != null) returnToDrawer(drawer, state.queue, keepActive = state.active)
                else IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, state.active)
            }
        }
        is IslandState.Alert -> compactAfterAlert(state.previous, state.queue)
        else -> state
    }

    private fun swipeUpDismiss(state: IslandState): IslandState = when (state) {
        is IslandState.Expanded -> when {
            state.active is AppDrawerItem -> dismissActive(state)
            else -> {
                val drawer = state.queue.firstDrawer()
                if (drawer != null) returnToDrawer(drawer, state.queue, keepActive = state.active)
                else IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, state.active)
            }
        }
        is IslandState.Alert -> compactAfterAlert(state.previous, state.queue)
        else -> state
    }

    private fun dismissActive(state: IslandState): IslandState = when (state) {
        is IslandState.Expanded -> {
            if (isFallbackIdle(state.active)) {
                IslandState.Dismissing(state.active, emptyList(), DismissTarget.Hidden, null)
            } else {
                val drawer = state.queue.firstDrawer()
                if (drawer != null) {
                    returnToDrawer(drawer, state.queue)
                } else {
                    val (next, rest) = promoteFromQueue(state.queue)
                    IslandState.Dismissing(state.active, rest, DismissTarget.Compact, next)
                }
            }
        }
        is IslandState.Compact -> when {
            isFallbackIdle(state.active) -> IslandState.Dismissing(state.active, state.queue, DismissTarget.Hidden, null)
            state.queue.isNotEmpty() -> {
                val (next, rest) = promoteFromQueue(state.queue)
                IslandState.Compact(next, rest)
            }
            else -> IslandState.Compact(IdleItem(), emptyList())
        }
        is IslandState.Alert -> compactAfterAlert(state.previous, state.queue)
        else -> state
    }

    private fun cycle(
        state: IslandState,
        direction: SwipeDirection,
        includeIdle: Boolean = false,
        idleItem: IdleItem? = null,
    ): IslandState {
        if (state !is IslandState.Compact) return state
        val base = listOf(state.active) + state.queue
        // R56: while the resting pill is enabled, the primary Idle joins the lateral rotation even when
        // it is not queued. With simultaneous Idle widgets (N16) it is added only if the primary Idle
        // key itself is missing, so extra Idle widgets do not hide the main resting widget from rotation.
        val primaryIdle = idleItem ?: IdleItem()
        val all = if (includeIdle && base.none { it is IdleItem && it.key == primaryIdle.key }) base + primaryIdle else base
        if (all.size < 2) return state
        return when (direction) {
            SwipeDirection.Next -> IslandState.Compact(all[1], all.drop(2) + all[0])
            SwipeDirection.Previous -> IslandState.Compact(all.last(), all.dropLast(1))
        }
    }

    private fun hide(state: IslandState): IslandState = when (state) {
        IslandState.Hidden -> state
        is IslandState.Compact -> IslandState.Dismissing(state.active, state.queue, DismissTarget.Hidden, null)
        is IslandState.Expanded -> IslandState.Dismissing(state.active, state.queue, DismissTarget.Hidden, null)
        is IslandState.Alert -> IslandState.Dismissing(state.previous, state.queue, DismissTarget.Hidden, null)
        is IslandState.Dismissing -> when (state.target) {
            DismissTarget.Hidden -> state
            DismissTarget.Compact -> state.copy(target = DismissTarget.Hidden, nextActive = null)
        }
    }

    // ---------------------------------------------------------------- Timers

    private fun timeout(state: IslandState, kind: TimeoutKind): IslandState = when (kind) {
        TimeoutKind.AlertHold -> if (state is IslandState.Alert) compactAfterAlert(state.previous, state.queue) else state
        TimeoutKind.AutoCollapse ->
            if (state is IslandState.Expanded) {
                when {
                    state.active is AppDrawerItem -> dismissActive(state)
                    else -> {
                        val drawer = state.queue.firstDrawer()
                        if (drawer != null) returnToDrawer(drawer, state.queue, keepActive = state.active)
                        else IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, state.active)
                    }
                }
            } else state
    }

    private fun transitionFinished(state: IslandState): IslandState {
        if (state !is IslandState.Dismissing) return state
        return when (state.target) {
            DismissTarget.Hidden -> IslandState.Hidden
            DismissTarget.Compact -> IslandState.Compact(
                active = state.nextActive ?: state.active ?: IdleItem(),
                queue = state.queue,
            )
        }
    }

    // ---------------------------------------------------------------- Helpers

    private fun compactAfterAlert(previous: IslandItem?, queue: List<IslandItem>): IslandState {
        if (previous is AppDrawerItem) return IslandState.Expanded(previous, queue)
        if (previous != null) return IslandState.Compact(previous, queue)
        val (next, rest) = promoteFromQueue(queue)
        return IslandState.Compact(next, rest)
    }

    private fun List<IslandItem>.firstDrawer(): AppDrawerItem? =
        firstOrNull { it is AppDrawerItem } as? AppDrawerItem

    /**
     * Returns to the app drawer as the active expanded card after closing/removing a tool/widget that
     * was opened from it. [keepActive] re-queues the closed card first when the tool is still alive
     * (back / outside tap); without it the card is gone (tool switched off or explicitly dismissed).
     */
    private fun returnToDrawer(
        drawer: AppDrawerItem,
        queue: List<IslandItem>,
        keepActive: IslandItem? = null,
    ): IslandState {
        val rest = queue.filterNot { it is AppDrawerItem || (keepActive != null && it.key == keepActive.key) }
        val nextQueue = if (keepActive != null && !isFallbackIdle(keepActive)) {
            listOf(keepActive) + rest
        } else {
            rest
        }
        return IslandState.Expanded(drawer, nextQueue)
    }

    /**
     * N16: picks the next active item from [queue]. Extra simultaneous Idle widgets never take the front
     * from the primary fallback Idle: when only Idle widgets are queued, the main resting Idle is promoted
     * and the extra widgets stay queued behind it.
     */
    private fun promoteFromQueue(queue: List<IslandItem>): Pair<IslandItem, List<IslandItem>> {
        val first = queue.firstOrNull() ?: return IdleItem() to emptyList()
        if (first is IdleItem && !isFallbackIdle(first)) return IdleItem() to queue
        return first to queue.drop(1)
    }

    /** Enqueue [item] sorted by the active [order] (stable). Replaces a previous snapshot with the same key. */
    private fun enqueue(
        queue: List<IslandItem>,
        item: IslandItem,
        activeKey: String?,
        order: PillOrder,
    ): List<IslandItem> {
        if (isFallbackIdle(item) || item.key == activeKey) return queue
        val without = queue.filterNot { it.key == item.key }
        return (without + item).sortedBy { order.rankOf(it) }
    }

    /** Payload refresh keeps the current queue position (user swipe/restore order must not be re-sorted). */
    private fun replaceInQueue(queue: List<IslandItem>, item: IslandItem): List<IslandItem> =
        if (queue.none { it.key == item.key }) queue
        else queue.map { if (it.key == item.key) item else it }
}


