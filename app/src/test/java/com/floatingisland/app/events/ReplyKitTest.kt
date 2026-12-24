package com.floatingisland.app.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure decision logic of the inline RemoteInput reply (N1). */
class ReplyKitTest {

    @Test
    fun `reply ids are namespaced and recognised`() {
        assertEquals("reply:0", ReplyKit.replyId(0))
        assertEquals("reply:3", ReplyKit.replyId(3))
        assertEquals("action:2", ReplyKit.directId(2))
        assertTrue(ReplyKit.isReplyId("reply:0"))
        assertFalse(ReplyKit.isReplyId("action:0"))
        assertFalse(ReplyKit.isReplyId(ReplyKit.DISMISS_ID))
        assertEquals("__dismiss", ReplyKit.DISMISS_ID)
    }

    @Test
    fun `reply label falls back to Reply when the action title is missing`() {
        assertEquals("Reply", ReplyKit.displayLabel(null))
        assertEquals("Reply", ReplyKit.displayLabel("   "))
        assertEquals("Responder", ReplyKit.displayLabel("  Responder "))
    }

    @Test
    fun `reply text is trimmed and capped at the maximum length`() {
        assertEquals("Hello there", ReplyKit.sanitizeReply("  Hello there \n"))
        assertEquals("", ReplyKit.sanitizeReply("   "))
        val long = "x".repeat(ReplyKit.MAX_REPLY_LENGTH + 250)
        assertEquals(ReplyKit.MAX_REPLY_LENGTH, ReplyKit.sanitizeReply(long).length)
    }

    @Test
    fun `results map carries the reply under the RemoteInput result key`() {
        val spec = ReplySpec(resultKey = "reply_text", hint = "Message")
        val results = ReplyKit.buildResults(spec, "  On my way  ")
        assertEquals(mapOf("reply_text" to "On my way"), results)
        assertNull(ReplyKit.buildResults(spec, "   "))
        assertNull(ReplyKit.buildResults(ReplySpec(resultKey = ""), "hello"))
    }

    @Test
    fun `planner puts the RemoteInput reply first followed by direct actions`() {
        val candidates = listOf(
            ActionCandidate(index = 0, label = "Open", hasDirectIntent = true),
            ActionCandidate(index = 1, label = "Reply", hasDirectIntent = true, reply = ReplySpec("reply_text")),
            ActionCandidate(index = 2, label = "Mark as read", hasDirectIntent = true),
            ActionCandidate(index = 3, label = "Mute", hasDirectIntent = true),
        )
        val plan = ReplyKit.planActions(candidates)
        assertEquals(
            listOf(
                PlannedAction("reply:1", "Reply", isReply = true, index = 1),
                PlannedAction("action:0", "Open", isReply = false, index = 0),
            ),
            plan.visible,
        )
    }

    @Test
    fun `planner keeps direct actions in order and ignores unusable ones`() {
        val candidates = listOf(
            ActionCandidate(index = 0, label = "No intent", hasDirectIntent = false),
            ActionCandidate(index = 1, label = "  ", hasDirectIntent = true),
            ActionCandidate(index = 2, label = "Mark as read", hasDirectIntent = true),
            ActionCandidate(index = 3, label = "Archive", hasDirectIntent = true),
            ActionCandidate(index = 4, label = "More", hasDirectIntent = true),
        )
        val plan = ReplyKit.planActions(candidates)
        assertEquals(listOf("action:2", "action:3"), plan.visible.map { it.id })
        assertTrue(plan.visible.none { it.isReply })
    }

    @Test
    fun `planner falls back to Dismiss and keeps reply-only notifications dismissible`() {
        assertEquals(
            listOf(PlannedAction("__dismiss", "Dismiss", isReply = false, index = null)),
            ReplyKit.planActions(emptyList()).visible,
        )
        assertEquals(
            listOf(PlannedAction("__dismiss", "Dismiss", isReply = false, index = null)),
            ReplyKit.planActions(listOf(ActionCandidate(0, "Open", hasDirectIntent = false))).visible,
        )
        val replyOnly = ReplyKit.planActions(
            listOf(ActionCandidate(index = 0, label = "Reply", hasDirectIntent = true, reply = ReplySpec("k")))
        )
        assertEquals(listOf("reply:0", "__dismiss"), replyOnly.visible.map { it.id })
        assertTrue(replyOnly.visible[0].isReply)
        // A reply action with a blank title still gets the default "Reply" label.
        val untitled = ReplyKit.planActions(
            listOf(ActionCandidate(index = 2, label = " ", hasDirectIntent = true, reply = ReplySpec("k")))
        )
        assertEquals("Reply", untitled.visible[0].label)
    }
}
