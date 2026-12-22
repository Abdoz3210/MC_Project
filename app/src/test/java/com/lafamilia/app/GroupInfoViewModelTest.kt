package com.lafamilia.app

import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.data.InMemoryGroupRepository
import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.ui.chat.ChatViewModel
import com.lafamilia.app.ui.group.GroupInfoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The group info screen's logic and the locked composer, on in-memory repositories. */
@OptIn(ExperimentalCoroutinesApi::class)
class GroupInfoViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val me = InMemoryChatRepository.ME
    private val mona = GroupMember("u-mona", "Mona", isAdmin = false)
    private val karim = GroupMember("u-karim", "Karim", isAdmin = false)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun group(iAmAdmin: Boolean = true, onlyAdminsEdit: Boolean = false, onlyAdminsSend: Boolean = false) = GroupInfo(
        id = "g1", name = "Family", description = "", createdBy = me, createdAt = 1L,
        members = listOf(GroupMember(me, "Abdo", iAmAdmin), mona, karim),
        onlyAdminsEdit = onlyAdminsEdit, onlyAdminsSend = onlyAdminsSend
    )

    private fun TestScope.screen(repo: InMemoryGroupRepository): GroupInfoViewModel =
        GroupInfoViewModel("g1", repo, InMemoryChatRepository()).also { advanceUntilIdle() }

    @Test
    fun admin_renamesTheGroup_andBlankNamesAreIgnored() = runTest(dispatcher) {
        val repo = InMemoryGroupRepository(group())
        val vm = screen(repo)

        vm.startRename()
        vm.onNameChange("   ")
        vm.saveName()
        advanceUntilIdle()
        assertEquals("Family", repo.group.value!!.name)

        vm.startRename()
        vm.onNameChange("  Salah family ")
        vm.saveName()
        advanceUntilIdle()
        assertEquals("Salah family", vm.uiState.value.group!!.name)
        assertNull(vm.uiState.value.editingName)
    }

    @Test
    fun member_cannotRename_whenOnlyAdminsMayEdit() = runTest(dispatcher) {
        val vm = screen(InMemoryGroupRepository(group(iAmAdmin = false, onlyAdminsEdit = true)))
        vm.startRename()
        assertNull(vm.uiState.value.editingName)
        assertFalse(vm.uiState.value.canEditInfo)
    }

    @Test
    fun member_cannotOpenAdminActions() = runTest(dispatcher) {
        val vm = screen(InMemoryGroupRepository(group(iAmAdmin = false)))
        vm.openMemberMenu(mona)
        vm.openAddMembers()
        vm.setOnlyAdminsSend(true)
        advanceUntilIdle()
        assertNull(vm.uiState.value.memberMenu)
        assertNull(vm.uiState.value.addMembers)
        assertFalse(vm.uiState.value.group!!.onlyAdminsSend)
    }

    @Test
    fun admin_makesAMemberAdmin_thenRemovesThemAfterConfirming() = runTest(dispatcher) {
        val repo = InMemoryGroupRepository(group())
        val vm = screen(repo)

        vm.openMemberMenu(mona)
        vm.toggleAdmin()
        advanceUntilIdle()
        assertTrue(repo.group.value!!.members.first { it.id == mona.id }.isAdmin)

        vm.openMemberMenu(karim)
        vm.askRemove()
        assertEquals(karim, vm.uiState.value.confirmRemove)
        vm.confirmRemove()
        advanceUntilIdle()
        assertFalse(repo.group.value!!.members.any { it.id == karim.id })
    }

    @Test
    fun admin_cannotOpenOptionsOnThemselves() = runTest(dispatcher) {
        val vm = screen(InMemoryGroupRepository(group()))
        vm.openMemberMenu(vm.uiState.value.group!!.members.first { it.id == me })
        assertNull(vm.uiState.value.memberMenu)
    }

    @Test
    fun addMembers_searchHidesPeopleAlreadyInTheGroup() = runTest(dispatcher) {
        val repo = InMemoryGroupRepository(group())
        val vm = screen(repo)
        vm.openAddMembers()

        vm.onAddQueryChange("Mo")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.addMembers!!.results.isEmpty())

        vm.onAddQueryChange("Sal")
        advanceUntilIdle()
        val salma = vm.uiState.value.addMembers!!.results.single()
        vm.toggleAddPick(salma)
        vm.confirmAdd()
        advanceUntilIdle()
        assertTrue(repo.group.value!!.members.any { it.id == salma.id })
        assertNull(vm.uiState.value.addMembers)
    }

    @Test
    fun lastAdminLeaving_isWarnedWhoTakesOver_andTheScreenCloses() = runTest(dispatcher) {
        val repo = InMemoryGroupRepository(group())
        val vm = screen(repo)

        assertEquals("Mona", vm.uiState.value.nextAdminIfYouLeave)
        vm.askLeave()
        vm.confirmLeave()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.left)
        assertEquals(listOf(mona.id), repo.lastLeftAdmins)
    }

    @Test
    fun failedChange_isReported_notCrashed() = runTest(dispatcher) {
        val repo = InMemoryGroupRepository(group())
        val vm = screen(repo)
        repo.failNext = true
        vm.setOnlyAdminsEdit(true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.failed)
        vm.onFailureShown()
        assertFalse(vm.uiState.value.failed)
    }

    @Test
    fun beingRemoved_closesTheScreen() = runTest(dispatcher) {
        val repo = InMemoryGroupRepository(group())
        val vm = screen(repo)
        repo.group.value = null
        advanceUntilIdle()
        assertTrue(vm.uiState.value.left)
    }

    @Test
    fun announcementGroup_locksTheComposerForMembers() = runTest(dispatcher) {
        val chats = InMemoryChatRepository()
        val groups = InMemoryGroupRepository(group(iAmAdmin = false, onlyAdminsSend = true))
        val chat = ChatViewModel("g1", chats, groups = groups)
        advanceUntilIdle()
        assertFalse(chat.uiState.value.canSend)
        assertTrue(chat.uiState.value.isGroup)
        assertEquals(listOf("Mona", "Karim").sorted(), chat.uiState.value.memberNames.sorted())

        chat.onDraftChange("hello")
        chat.submit()
        advanceUntilIdle()
        assertTrue(chats.observeMessages("g1").first().isEmpty())
    }
}
