package com.lafamilia.app

import com.lafamilia.app.domain.ChatRepository
import com.lafamilia.app.domain.Conversation
import com.lafamilia.app.domain.User
import com.lafamilia.app.ui.chatlist.ChatListViewModel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/** ChatListViewModel with a Mockito mock of ChatRepository: we check what the screen asks for. */
class ChatListViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val mona = Conversation(id = "c1", title = "Mona", lastMessageText = "hi", lastMessageAt = 2L, unreadCount = 2)
    private val karim = Conversation(id = "c2", title = "Karim", lastMessageText = "ok", lastMessageAt = 1L, unreadCount = 0)

    private val repository = mock<ChatRepository> {
        on { observeConversations() } doReturn flowOf(listOf(mona, karim))
    }

    @Test
    fun loadsConversationsFromTheRepository() {
        val viewModel = ChatListViewModel(repository)
        assertEquals(listOf("Mona", "Karim"), viewModel.uiState.value.visibleConversations.map { it.title })
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun search_filtersTheList() {
        val viewModel = ChatListViewModel(repository)
        viewModel.onQueryChange("Kar")
        assertEquals(listOf("Karim"), viewModel.uiState.value.visibleConversations.map { it.title })
    }

    @Test
    fun pinFromMenu_callsSetPinned() = runTest {
        val viewModel = ChatListViewModel(repository)
        viewModel.openMenu(mona)
        viewModel.togglePin()
        verify(repository).setPinned("c1", true)
    }

    @Test
    fun removeConversation_callsLeaveConversation() = runTest {
        val viewModel = ChatListViewModel(repository)
        viewModel.askDelete(karim)
        viewModel.confirmDelete()
        verify(repository).leaveConversation("c2")
    }

    @Test
    fun startChat_opensTheNewConversation() = runTest {
        val salma = User(id = "u-salma", name = "Salma")
        whenever(repository.startDirectChat(salma)).thenReturn("c3")
        val viewModel = ChatListViewModel(repository)

        viewModel.openNewChat()
        viewModel.startChatWith(salma)

        assertEquals("c3", viewModel.uiState.value.openChatId)
    }

    @Test
    fun startChat_failure_showsError() = runTest {
        whenever(repository.startDirectChat(any())).thenThrow(RuntimeException("offline"))
        val viewModel = ChatListViewModel(repository)

        viewModel.openNewChat()
        viewModel.startChatWith(User(id = "u-x", name = "X"))

        assertTrue(viewModel.uiState.value.newChat!!.failed)
    }
}
