package com.lafamilia.app

import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.domain.SyncStatus
import com.lafamilia.app.domain.User
import com.lafamilia.app.ui.chatlist.ChatListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The "New group" mode of the new-chat dialog, on the in-memory repository. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatListGroupTest {

    private val mona = User(id = "u-mona", name = "Mona")
    private val karim = User(id = "u-karim", name = "Karim")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun groupDialog(): ChatListViewModel = ChatListViewModel(InMemoryChatRepository(), SyncStatus()).apply {
        openNewChat()
        setGroupMode(true)
    }

    @Test
    fun createButton_waitsForANameAndTwoPeople() {
        val vm = groupDialog()
        vm.togglePicked(mona)
        vm.onGroupNameChange("Family")
        assertFalse(vm.canCreateGroup(vm.uiState.value.newChat!!))

        vm.togglePicked(karim)
        assertTrue(vm.canCreateGroup(vm.uiState.value.newChat!!))
    }

    @Test
    fun tappingAPickedPersonAgain_removesThem() {
        val vm = groupDialog()
        vm.togglePicked(mona)
        vm.togglePicked(karim)
        vm.togglePicked(mona)
        assertEquals(listOf(karim), vm.uiState.value.newChat!!.picked)
    }

    @Test
    fun createGroup_opensTheNewGroupAndListsIt() {
        val vm = groupDialog()
        vm.onGroupNameChange("  Family  ")
        vm.togglePicked(mona)
        vm.togglePicked(karim)
        vm.createGroup()

        val state = vm.uiState.value
        assertNull(state.newChat)
        val opened = requireNotNull(state.openChatId)
        val group = state.conversations.first { it.id == opened }
        assertTrue(group.isGroup)
        assertEquals("Family", group.title)
    }

    @Test
    fun createGroup_withOnePerson_doesNothing() {
        val vm = groupDialog()
        vm.onGroupNameChange("Family")
        vm.togglePicked(mona)
        vm.createGroup()
        assertNotNull(vm.uiState.value.newChat)
        assertNull(vm.uiState.value.openChatId)
    }

    @Test
    fun leavingGroupMode_clearsThePicks() {
        val vm = groupDialog()
        vm.togglePicked(mona)
        vm.setGroupMode(false)
        val dialog = vm.uiState.value.newChat!!
        assertFalse(dialog.groupMode)
        assertTrue(dialog.picked.isEmpty())
    }
}
