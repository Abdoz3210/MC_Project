package com.lafamilia.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.ui.chatlist.ChatListScreen
import com.lafamilia.app.ui.chatlist.ChatListViewModel
import com.lafamilia.app.ui.chatlist.OfflineBanner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatListScreenTest {

    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val repo = InMemoryChatRepository()
    private val first = runBlocking { repo.observeConversations().first().first() }

    private fun showList(onOpenChat: (String) -> Unit = {}) {
        compose.setContent {
            ChatListScreen(
                onOpenChat = onOpenChat,
                onOpenProfile = {},
                onOpenSettings = {},
                viewModel = ChatListViewModel(repo)
            )
        }
    }

    @Test
    fun showsTheConversations() {
        showList()
        compose.onNodeWithText(first.title).assertIsDisplayed()
    }

    @Test
    fun searchWithNoMatch_showsTheNoResultsText() {
        showList()
        compose.onNode(hasSetTextAction()).performTextInput("zzzz")
        compose.onNodeWithText(context.getString(R.string.chatlist_no_results)).assertIsDisplayed()
    }

    @Test
    fun tappingAConversation_opensIt() {
        var opened: String? = null
        showList(onOpenChat = { opened = it })
        compose.onNodeWithText(first.title).performClick()
        assertEquals(first.id, opened)
    }

    @Test
    fun offlineBanner_showsTheMessage() {
        compose.setContent { OfflineBanner(visible = true) }
        compose.onNodeWithText(context.getString(R.string.chatlist_offline)).assertIsDisplayed()
    }
}
