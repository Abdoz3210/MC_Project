package com.lafamilia.app

import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.ui.chat.ChatViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UndoDeleteTest {

    @get:Rule val main = MainDispatcherRule()

    private val repo = InMemoryChatRepository()
    private val id = runBlocking { repo.observeConversations().first().first().id }

    /** Sends one message of our own and returns the ViewModel showing it. */
    private fun viewModelWithMyMessage(): ChatViewModel {
        runBlocking { repo.sendMessage(id, "delete me") }
        return ChatViewModel(id, repo)
    }

    private fun mine(vm: ChatViewModel) = vm.uiState.value.messages.last { it.body == "delete me" }

    private fun stored() = runBlocking { repo.observeMessages(id).first().map { it.body } }

    @Test
    fun confirmDelete_hidesButKeepsTheMessage() {
        val vm = viewModelWithMyMessage()
        vm.select(mine(vm)); vm.askDelete(); vm.confirmDelete()
        assertFalse(vm.uiState.value.visibleMessages.any { it.body == "delete me" })
        assertTrue("delete me" in stored())               // not deleted yet
    }

    @Test
    fun undo_bringsItBack_andNothingIsDeleted() {
        val vm = viewModelWithMyMessage()
        vm.select(mine(vm)); vm.askDelete(); vm.confirmDelete()
        vm.undoDelete()
        assertTrue(vm.uiState.value.visibleMessages.any { it.body == "delete me" })
        assertTrue("delete me" in stored())
    }

    @Test
    fun commit_deletesForReal() {
        val vm = viewModelWithMyMessage()
        vm.select(mine(vm)); vm.askDelete(); vm.confirmDelete()
        vm.commitDelete()
        assertFalse("delete me" in stored())
        assertEquals(null, vm.uiState.value.recentlyDeleted)
    }
}
