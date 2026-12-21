package com.lafamilia.app

import com.lafamilia.app.domain.ChatRepository
import com.lafamilia.app.domain.Conversation
import com.lafamilia.app.domain.SyncStatus
import com.lafamilia.app.ui.chatlist.ChatListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/** Issue #59: loading, empty and error states of the chat list, and the Retry button. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatListErrorStateTest {

    private val mona = Conversation(id = "c1", title = "Mona", lastMessageText = "hi", lastMessageAt = 1L, unreadCount = 0)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun readFails_showsErrorInsteadOfSpinner() {
        val repository = mock<ChatRepository> {
            on { observeConversations() } doReturn flow { throw IllegalStateException("database closed") }
        }
        val state = ChatListViewModel(repository, SyncStatus()).uiState.value
        assertTrue(state.loadFailed)
        assertFalse(state.isLoading)
    }

    @Test
    fun retry_readsAgainAndClearsTheError() {
        val repository = mock<ChatRepository>()
        whenever(repository.observeConversations())
            .thenReturn(flow { throw IllegalStateException("first try fails") })
            .thenReturn(flowOf(listOf(mona)))
        val viewModel = ChatListViewModel(repository, SyncStatus())

        viewModel.retry()

        val state = viewModel.uiState.value
        assertFalse(state.loadFailed)
        assertEquals(listOf("Mona"), state.visibleConversations.map { it.title })
    }

    @Test
    fun emptyList_isNotAnError() {
        val repository = mock<ChatRepository> { on { observeConversations() } doReturn flowOf(emptyList()) }
        val state = ChatListViewModel(repository, SyncStatus()).uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.loadFailed)
        assertTrue(state.visibleConversations.isEmpty())
    }

    @Test
    fun syncFailure_showsBar_andRetryRestartsSync() {
        val repository = mock<ChatRepository> { on { observeConversations() } doReturn flowOf(listOf(mona)) }
        val status = SyncStatus()
        var restarted = 0
        status.onRetry { restarted++ }
        val viewModel = ChatListViewModel(repository, status)

        status.reportFailure()
        assertTrue(viewModel.uiState.value.syncFailed)

        viewModel.retry()
        assertEquals(1, restarted)
        assertFalse(viewModel.uiState.value.syncFailed)
        assertEquals(1, viewModel.uiState.value.visibleConversations.size)
    }
}
