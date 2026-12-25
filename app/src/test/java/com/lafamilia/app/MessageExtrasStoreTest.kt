package com.lafamilia.app

import com.lafamilia.app.data.local.MessageExtrasStore
import com.lafamilia.app.data.local.ReplyReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageExtrasStoreTest {

    @Test
    fun toggleReaction_addsChangesAndRemoves() {
        val store = MessageExtrasStore()
        store.toggleReaction("m1", "u1", "❤️")
        store.toggleReaction("m1", "u2", "❤️")
        assertEquals(listOf("❤️" to 2), store.reactionCounts("m1"))

        // Changing reaction replaces the user's previous emoji
        store.toggleReaction("m1", "u2", "😂")
        assertEquals(mapOf("❤️" to 1, "😂" to 1), store.reactionCounts("m1").toMap())

        // Tapping the same emoji again removes it
        store.toggleReaction("m1", "u1", "❤️")
        assertEquals(listOf("😂" to 1), store.reactionCounts("m1"))
    }

    @Test
    fun setReply_storesQuotedReference() {
        val store = MessageExtrasStore()
        val ref = ReplyReference(messageId = "m1", senderName = "Mona", snippet = "Dinner at 8?")
        store.setReply("m2", ref)
        assertEquals(ref, store.all.value["m2"]?.replyTo)
        assertTrue(store.reactionCounts("m2").isEmpty())
    }
}
