package com.lafamilia.app

import com.lafamilia.app.push.NotifyRules
import com.lafamilia.app.push.PushMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** When a pushed message becomes a notification, and how the push is read. */
class NotifyRulesTest {

    private val push = PushMessage.from(
        mapOf(
            "conversationId" to "c1", "messageId" to "m1", "senderId" to "sara", "senderName" to "Sara",
            "groupName" to "Family", "isGroup" to "true", "kind" to "VOICE", "durationMs" to "24000", "sentAt" to "5"
        )
    )!!

    @Test
    fun aPushIsReadWithAllItsFields() {
        assertEquals("Family", push.groupName)
        assertTrue(push.isGroup)
        assertEquals(24_000L, push.durationMs)
        assertEquals(5L, push.sentAt)
    }

    @Test
    fun aPushWithoutItsChatIsIgnored() {
        assertNull(PushMessage.from(mapOf("messageId" to "m1", "senderId" to "sara")))
    }

    @Test
    fun shownWhenEverythingAllowsIt() {
        assertTrue(NotifyRules.shouldShow(push, "me", notificationsOn = true, muted = false, visibleChat = null))
    }

    @Test
    fun notShownForMyOwnMessage() {
        assertFalse(NotifyRules.shouldShow(push, "sara", notificationsOn = true, muted = false, visibleChat = null))
    }

    @Test
    fun notShownWhenMutedSwitchedOffOrTheChatIsOpen() {
        assertFalse(NotifyRules.shouldShow(push, "me", notificationsOn = false, muted = false, visibleChat = null))
        assertFalse(NotifyRules.shouldShow(push, "me", notificationsOn = true, muted = true, visibleChat = null))
        assertFalse(NotifyRules.shouldShow(push, "me", notificationsOn = true, muted = false, visibleChat = "c1"))
    }

    @Test
    fun voiceLengthReadsLikeAClock() {
        assertEquals("0:24", NotifyRules.duration(24_000))
        assertEquals("2:05", NotifyRules.duration(125_000))
    }
}
