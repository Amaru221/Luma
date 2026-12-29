package com.floatingisland.core.machine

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

    fun reduce(state: IslandState, intent: IslandIntent): IslandState = when (intent) {
        is IslandIntent.Show -> show(state, intent.item)
        is IslandIntent.Update -> update(state, intent.item)
        is IslandIntent.Focus -> focus(state, intent.item)
        is IslandIntent.FocusKeeping -> focusKeeping(state, intent.item)
        is IslandIntent.Pulse -> pulse(state, intent.alert)
        is IslandIntent.Remove -> remove(state, intent.key)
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

    private fun show(state: IslandState, item: IslandItem): IslandState {
        val isIdle = item is IdleItem
        return when (state) {
            IslandState.Hidden -> IslandState.Compact(item)

            is IslandState.Compact -> {
                if (isIdle) {
                    if (state.active is IdleItem) IslandState.Compact(item, state.queue) else state
                } else if (state.active.key == item.key) {
                    IslandState.Compact(item, state.queue)
                } else if (item.priority() <= state.active.priority()) {
                    // Equal priority: newest wins (a newer notification replaces the old one). If the item
                    // was already waiting in the queue it is promoted, so its old queued snapshot is removed
                    // (otherwise the same pill would appear twice: active + queued).
                    val base = state.queue.filterNot { it.key == item.key }
                    val queued = if (state.active is IdleItem) base else enqueue(base, state.active, item.key)
                    IslandState.Compact(item, queued)
                } else {
                    IslandState.Compact(state.active, enqueue(state.queue, item, state.active.key))
                }
            }

            is IslandState.Expanded -> {
                if (isIdle) {
                    if (state.active is IdleItem) IslandState.Expanded(item, state.queue) else state
                } else if (state.active.key == item.key) {
                    IslandState.Expanded(item, state.queue)
                } else if (state.active.priority() == 0 && item.priority() > 0) {
                    // An active call is never replaced by a lower priority live activity.
                    IslandState.Expanded(state.active, enqueue(state.queue, item, state.active.key))
                } else if (item.priority() == 0 && state.active.priority() > 0) {
                    // Incoming call preempts even an expanded card; the old card waits in the queue and
                    // the promoted item's old queued snapshot (if any) is removed.
                    val base = state.queue.filterNot { it.key == item.key }
                    val queued = if (state.active is IdleItem) base else enqueue(base, state.active, item.key)
                    IslandState.Expanded(item, queued)
                } else {
                    IslandState.Expanded(state.active, enqueue(state.queue, item, state.active.key))
                }
            }

            is IslandState.Alert -> {
                if (isIdle) state
                else IslandState.Alert(state.alert, state.previous, enqueue(state.queue, item, state.previous?.key))
            }

            is IslandState.Dismissing -> {
                // A new event during an exit animation reverses it: the island comes back as a compact pill.
                if (isIdle && state.active !is IdleItem) state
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
    private fun focusKeeping(state: IslandState, item: IslandItem): IslandState {
        val previous = when (state) {
            IslandState.Hidden -> null
            is IslandState.Compact -> state.active
            is IslandState.Expanded -> state.active
            is IslandState.Alert -> state.previous
            is IslandState.Dismissing -> state.nextActive ?: state.active
        }
        val remaining = state.queueItems.filterNot { it.key == item.key }
        val queue = if (previous != null && previous.key != item.key && previous !is IdleItem) {
            enqueue(remaining, previous, item.key)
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
            state.queue.isNotEmpty() -> IslandState.Compact(state.queue.first(), state.queue.drop(1))
            state.active is IdleItem -> IslandState.Dismissing(state.active, emptyList(), DismissTarget.Hidden, null)
            else -> IslandState.Compact(IdleItem(), emptyList())
        }
        is IslandState.Expanded -> when {
            state.active.key != key -> state.copy(queue = state.queue.filterNot { it.key == key })
            state.queue.isNotEmpty() -> IslandState.Expanded(state.queue.first(), state.queue.drop(1))
            state.active is IdleItem -> IslandState.Dismissing(state.active, emptyList(), DismissTarget.Compact, IdleItem())
            else -> IslandState.Dismissing(state.active, emptyList(), DismissTarget.Compact, IdleItem())
        }
        is IslandState.Alert -> state.copy(
            previous = if (state.previous?.key == key) null else state.previous,
            queue = state.queue.filterNot { it.key == key },
        )
        is IslandState.Dismissing -> state.copy(queue = state.queue.filterNot { it.key == key })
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
        val newQueue = if (state.active is IdleItem) rest else listOf(state.active) + rest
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
        is IslandState.Expanded -> IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, state.active)
        is IslandState.Alert -> compactAfterAlert(state.previous, state.queue)
        else -> state
    }

    private fun swipeUpDismiss(state: IslandState): IslandState = when (state) {
        is IslandState.Expanded -> IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, state.active)
        is IslandState.Alert -> compactAfterAlert(state.previous, state.queue)
        else -> state
    }

    private fun dismissActive(state: IslandState): IslandState = when (state) {
        is IslandState.Expanded -> {
            if (state.active is IdleItem) {
                IslandState.Dismissing(state.active, emptyList(), DismissTarget.Hidden, null)
            } else {
                val next = state.queue.firstOrNull() ?: IdleItem()
                val rest = if (state.queue.isNotEmpty()) state.queue.drop(1) else emptyList()
                IslandState.Dismissing(state.active, rest, DismissTarget.Compact, next)
            }
        }
        is IslandState.Compact -> when {
            state.active is IdleItem -> IslandState.Dismissing(state.active, state.queue, DismissTarget.Hidden, null)
            state.queue.isNotEmpty() -> IslandState.Compact(state.queue.first(), state.queue.drop(1))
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
        // R56: while the resting pill is enabled, Idle joins the lateral rotation even when it is not
        // queued (e.g. Tailscale connected / charging active), so the clock is always reachable by swiping.
        val all = if (includeIdle && base.none { it is IdleItem }) base + (idleItem ?: IdleItem()) else base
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
            if (state is IslandState.Expanded) IslandState.Dismissing(state.active, state.queue, DismissTarget.Compact, state.active)
            else state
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
        if (previous != null) return IslandState.Compact(previous, queue)
        if (queue.isNotEmpty()) return IslandState.Compact(queue.first(), queue.drop(1))
        return IslandState.Compact(IdleItem())
    }

    /** Enqueue [item] sorted by priority (stable). Replaces a previous snapshot with the same key. */
    private fun enqueue(queue: List<IslandItem>, item: IslandItem, activeKey: String?): List<IslandItem> {
        if (item is IdleItem || item.key == activeKey) return queue
        val without = queue.filterNot { it.key == item.key }
        return (without + item).sortedBy { it.priority() }
    }

    private fun replaceInQueue(queue: List<IslandItem>, item: IslandItem): List<IslandItem> =
        if (queue.none { it.key == item.key }) queue
        else queue.map { if (it.key == item.key) item else it }.sortedBy { it.priority() }
}


