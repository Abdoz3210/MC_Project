package com.lafamilia.app

import com.lafamilia.app.data.local.ConversationEntity
import com.lafamilia.app.data.local.toDomain
import com.lafamilia.app.domain.GroupRules
import com.lafamilia.app.domain.MessageStatus
import com.lafamilia.app.domain.MessageStatusRules
import com.lafamilia.app.domain.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Group chats: creating a group and the group version of the ticks. */
class GroupRulesTest {

    private val mona = User(id = "u-mona", name = "Mona")
    private val karim = User(id = "u-karim", name = "Karim")
    private val me = User(id = "me", name = "Me")

    @Test
    fun name_isTrimmedAndCollapsed_blankIsRejected() {
        assertEquals("Family trip", GroupRules.cleanName("  Family    trip "))
        assertNull(GroupRules.cleanName("   "))
        assertEquals(GroupRules.MAX_NAME_LENGTH, GroupRules.cleanName("x".repeat(80))!!.length)
    }

    @Test
    fun create_needsANameAndTwoOtherPeople() {
        assertFalse(GroupRules.canCreate("Family", listOf(mona), "me"))
        assertFalse(GroupRules.canCreate(" ", listOf(mona, karim), "me"))
        assertTrue(GroupRules.canCreate("Family", listOf(mona, karim), "me"))
    }

    @Test
    fun yourselfAndDuplicates_doNotCount() {
        assertFalse(GroupRules.canCreate("Family", listOf(mona, mona, me), "me"))
        assertEquals(listOf(mona, karim), GroupRules.others(listOf(mona, me, karim, mona), "me"))
    }

    @Test
    fun toggle_addsThenRemoves() {
        val once = GroupRules.toggle(emptyList(), mona)
        assertEquals(listOf(mona), once)
        assertEquals(emptyList<User>(), GroupRules.toggle(once, mona))
    }

    @Test
    fun groupTicks_deliveredOnlyWhenEveryoneHasIt() {
        val others = listOf("u-mona", "u-karim")
        assertEquals(MessageStatus.SENT, MessageStatusRules.fromGroupReceipts(others, setOf("u-mona"), emptySet()))
        assertEquals(MessageStatus.DELIVERED, MessageStatusRules.fromGroupReceipts(others, setOf("u-mona", "u-karim"), emptySet()))
    }

    @Test
    fun groupTicks_readOnlyWhenEveryoneReadIt() {
        val others = listOf("u-mona", "u-karim")
        val everyone = setOf("u-mona", "u-karim")
        assertEquals(MessageStatus.DELIVERED, MessageStatusRules.fromGroupReceipts(others, everyone, setOf("u-mona")))
        assertEquals(MessageStatus.READ, MessageStatusRules.fromGroupReceipts(others, everyone, everyone))
    }

    @Test
    fun groupTicks_readCountsAsDelivered() {
        // Opening the chat straight away can write readBy before deliveredTo.
        val others = listOf("u-mona", "u-karim")
        assertEquals(
            MessageStatus.DELIVERED,
            MessageStatusRules.fromGroupReceipts(others, setOf("u-mona"), setOf("u-karim"))
        )
    }

    @Test
    fun groupFlag_isKeptWhenReadFromRoom() {
        val row = ConversationEntity("g1", "Family", "", 0L, 0, isGroup = true)
        assertTrue(row.toDomain().isGroup)
        assertFalse(ConversationEntity("c1", "Mona", "", 0L, 0).toDomain().isGroup)
    }
}
