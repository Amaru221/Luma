package com.floatingisland.app.events

/**
 * Pure planning/validation helpers for inline notification replies (RemoteInput, N1). Android-free on
 * purpose so the decision logic is unit tested in `app/src/test`; the framework glue lives in
 * [AppGraph] and [ReplyTest].
 */
data class ReplySpec(
    /** Result key declared by the notification's RemoteInput. */
    val resultKey: String,
    /** Placeholder hint shown in the reply field. */
    val hint: String? = null,
    /** Optional canned choices offered by the notification. */
    val choices: List<String> = emptyList(),
    /** False when the notification only accepts one of [choices]. */
    val allowFreeFormInput: Boolean = true,
)

/** One raw notification action before planning (label + whether it has an intent / RemoteInput). */
data class ActionCandidate(
    val index: Int,
    val label: String,
    val hasDirectIntent: Boolean,
    val reply: ReplySpec? = null,
)

/** One action shown on the island's notification card. [index] is the original action index (null for Dismiss). */
data class PlannedAction(
    val id: String,
    val label: String,
    val isReply: Boolean,
    val index: Int?,
)

data class ActionPlan(val visible: List<PlannedAction>)

object ReplyKit {
    const val DISMISS_ID = "__dismiss"
    const val REPLY_ID_PREFIX = "reply:"
    const val DIRECT_ID_PREFIX = "action:"
    const val MAX_REPLY_LENGTH = 2000

    fun replyId(index: Int): String = "$REPLY_ID_PREFIX$index"
    fun directId(index: Int): String = "$DIRECT_ID_PREFIX$index"
    fun isReplyId(id: String): Boolean = id.startsWith(REPLY_ID_PREFIX)

    /** Label for a reply action: uses the action's title or falls back to "Reply". */
    fun displayLabel(label: String?): String = label?.trim()?.takeIf { it.isNotEmpty() } ?: "Reply"

    /** Trims the typed reply and caps it at [MAX_REPLY_LENGTH] characters. */
    fun sanitizeReply(text: String): String = text.trim().take(MAX_REPLY_LENGTH)

    /** RemoteInput results map for [spec] and [text], or null when the reply is blank / has no result key. */
    fun buildResults(spec: ReplySpec, text: String): Map<String, CharSequence>? {
        val clean = sanitizeReply(text)
        if (clean.isEmpty() || spec.resultKey.isEmpty()) return null
        return mapOf(spec.resultKey to clean)
    }

    /**
     * Chooses up to [maxVisible] actions for the notification card: the first RemoteInput reply action
     * first (primary), then direct actions in their original order. When nothing usable exists a virtual
     * Dismiss is offered; a reply-only notification also gets a secondary Dismiss so the card stays
     * dismissible.
     */
    fun planActions(candidates: List<ActionCandidate>, maxVisible: Int = 2): ActionPlan {
        val visible = ArrayList<PlannedAction>()
        val reply = candidates.firstOrNull { it.reply != null }
        if (reply != null && maxVisible > 0) {
            visible.add(PlannedAction(replyId(reply.index), displayLabel(reply.label), isReply = true, index = reply.index))
        }
        for (candidate in candidates) {
            if (visible.size >= maxVisible) break
            if (candidate.reply != null) continue
            if (!candidate.hasDirectIntent || candidate.label.isBlank()) continue
            visible.add(PlannedAction(directId(candidate.index), candidate.label.trim(), isReply = false, index = candidate.index))
        }
        if (visible.isEmpty() && maxVisible > 0) {
            visible.add(PlannedAction(DISMISS_ID, "Dismiss", isReply = false, index = null))
        } else if (visible.size == 1 && visible[0].isReply && maxVisible > 1) {
            visible.add(PlannedAction(DISMISS_ID, "Dismiss", isReply = false, index = null))
        }
        return ActionPlan(visible)
    }
}
