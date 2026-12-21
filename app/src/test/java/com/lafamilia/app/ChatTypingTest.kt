package com.lafamilia.app

import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.domain.LiveStatus
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.ui.chat.ChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Issue #60: the chat screen tells the other phone we are typing, and shows their state. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatTypingTest {

    /** Records what the ViewModel asks for; the test controls what the "other person" does. */
    private class FakeLiveStatus : LiveStatus {
        val events = mutableListOf<String>()
        val presence = MutableStateFlow<Presence?>(null)
        val typing = MutableStateFlow(false)
        override fun observeOtherPresence(conversationId: String): Flow<Presence?> = presence
        override fun observeOtherTyping(conversationId: String): Flow<Boolean> = typing
        override fun onTyping(conversationId: String) { events += "typing $conversationId" }
        override fun stopTyping(conversationId: String) { events += "stop $conversationId" }
        override fun setInForeground(foreground: Boolean) = Unit
    }

    private val live = FakeLiveStatus()
    private val repo = InMemoryChatRepository()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun chat() = ChatViewModel("demo-mom", repo, live)

    @Test
    fun typing_isReported_andClearedWhenSent() {
        val viewModel = chat()
        viewModel.onDraftChange("Hel")
        viewModel.onDraftChange("Hello")
        viewModel.submit()
        assertEquals("typing", live.events.first().substringBefore(' '))
        assertEquals("stop", live.events.last().substringBefore(' '))
    }

    @Test
    fun clearingTheText_stopsTyping() {
        val viewModel = chat()
        viewModel.onDraftChange("Hi")
        viewModel.onDraftChange("")
        assertEquals("stop", live.events.last().substringBefore(' '))
    }

    @Test
    fun otherPersonsState_reachesTheScreen() {
        val viewModel = chat()
        live.presence.value = Presence.ONLINE
        live.typing.value = true
        assertEquals(Presence.ONLINE, viewModel.uiState.value.otherPresence)
        assertTrue(viewModel.uiState.value.otherTyping)

        live.typing.value = false
        assertFalse(viewModel.uiState.value.otherTyping)
    }

    @Test
    fun closingTheScreen_stopsTyping() {
        val viewModel = chat()
        viewModel.onDraftChange("Hi")
        viewModel.onScreenClosed()
        assertEquals("stop", live.events.last().substringBefore(' '))
    }
}
