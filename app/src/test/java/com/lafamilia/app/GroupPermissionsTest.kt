package com.lafamilia.app

import com.lafamilia.app.domain.GroupEvent
import com.lafamilia.app.domain.GroupEventCodec
import com.lafamilia.app.domain.GroupEventType
import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.domain.GroupPermissions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Group roles and the notice-line format, as plain functions. */
class GroupPermissionsTest {

    private fun group(
        vararg members: GroupMember,
        onlyAdminsEdit: Boolean = false,
        onlyAdminsSend: Boolean = false
    ) = GroupInfo("g", "Family", "", "abdo", 0L, members.toList(), onlyAdminsEdit, onlyAdminsSend)

    private val abdo = GroupMember("abdo", "Abdo", isAdmin = true)
    private val mona = GroupMember("mona", "Mona", isAdmin = false)
    private val karim = GroupMember("karim", "Karim", isAdmin = false)

    @Test
    fun onlyAdminsManage_butEveryoneEditsInfoUnlessLocked() {
        val open = group(abdo, mona)
        assertTrue(GroupPermissions.canManage(open, "abdo"))
        assertFalse(GroupPermissions.canManage(open, "mona"))
        assertTrue(GroupPermissions.canEditInfo(open, "mona"))

        val locked = group(abdo, mona, onlyAdminsEdit = true)
        assertFalse(GroupPermissions.canEditInfo(locked, "mona"))
        assertTrue(GroupPermissions.canEditInfo(locked, "abdo"))
    }

    @Test
    fun announcementGroup_letsOnlyAdminsSend_andDirectChatsAreAlwaysOpen() {
        val locked = group(abdo, mona, onlyAdminsSend = true)
        assertTrue(GroupPermissions.canSend(locked, "abdo"))
        assertFalse(GroupPermissions.canSend(locked, "mona"))
        assertTrue(GroupPermissions.canSend(null, "mona"))
    }

    @Test
    fun lastAdminLeaving_handsAdminToTheNextMember() {
        assertEquals(listOf("mona"), GroupPermissions.adminsAfterLeaving(group(abdo, mona, karim), "abdo"))
    }

    @Test
    fun adminLeaving_whenAnotherAdminStays_changesNothingElse() {
        val g = group(abdo, mona.copy(isAdmin = true), karim)
        assertEquals(listOf("mona"), GroupPermissions.adminsAfterLeaving(g, "abdo"))
        assertEquals(listOf("abdo", "mona"), GroupPermissions.adminsAfterLeaving(g, "karim"))
    }

    @Test
    fun lastPersonLeaving_leavesNoAdmins() {
        assertEquals(emptyList<String>(), GroupPermissions.adminsAfterLeaving(group(abdo), "abdo"))
    }

    @Test
    fun memberList_showsYouFirst_thenAdmins_thenByName() {
        val g = group(karim, mona, abdo, GroupMember("salma", "Salma", isAdmin = true))
        assertEquals(listOf("mona", "abdo", "salma", "karim"), GroupPermissions.sortedMembers(g, "mona").map { it.id })
    }

    @Test
    fun description_isTrimmedAndCut() {
        assertEquals("Hi", GroupPermissions.cleanDescription("  Hi  "))
        assertEquals(GroupPermissions.MAX_DESCRIPTION_LENGTH, GroupPermissions.cleanDescription("x".repeat(500)).length)
    }

    @Test
    fun notice_survivesTheRoundTrip_evenWithOddNames() {
        val event = GroupEvent(GroupEventType.ADDED, actor = "Abdo \u001F Salah", target = "منى")
        val back = GroupEventCodec.decode(GroupEventCodec.encode(event))!!
        assertEquals(GroupEventType.ADDED, back.type)
        assertEquals("Abdo   Salah", back.actor)
        assertEquals("منى", back.target)
    }

    @Test
    fun normalOrUnknownText_isNotANotice() {
        assertNull(GroupEventCodec.decode(null))
        assertNull(GroupEventCodec.decode(""))
        assertNull(GroupEventCodec.decode("PINNED\u001FAbdo"))
    }

    @Test
    fun englishText_isWhatOtherAppsShow() {
        assertEquals("Abdo made Mona an admin", GroupEventCodec.englishText(GroupEvent(GroupEventType.MADE_ADMIN, "Abdo", "Mona")))
        assertEquals(
            "Abdo allowed only admins to send messages",
            GroupEventCodec.englishText(GroupEvent(GroupEventType.LOCKED_SEND, "Abdo", value = GroupEventCodec.ON))
        )
    }
}
