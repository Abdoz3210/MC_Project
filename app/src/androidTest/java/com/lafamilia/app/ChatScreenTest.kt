package com.lafamilia.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.ui.chat.ChatScreen
import com.lafamilia.app.ui.chat.ChatViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatScreenTest {

    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val repo = InMemoryChatRepository()
    private val id = runBlocking { repo.observeConversations().first().first().id }

    @Test
    fun typingAndSending_showsTheNewBubble() {
        compose.setContent { ChatScreen(conversationId = id, onBack = {}, viewModel = ChatViewModel(id, repo)) }

        compose.onNode(hasSetTextAction()).performTextInput("Hello from the test")
        compose.onNodeWithContentDescription(context.getString(R.string.chat_send)).performClick()

        compose.onNodeWithText("Hello from the test").assertIsDisplayed()
    }

    @Test
    fun assistantButton_isShown() {
        compose.setContent { ChatScreen(conversationId = id, onBack = {}, viewModel = ChatViewModel(id, repo)) }
        compose.onNodeWithContentDescription(context.getString(R.string.assistant_open)).assertIsDisplayed()
    }
}
