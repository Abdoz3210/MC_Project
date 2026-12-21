package com.lafamilia.app

import com.lafamilia.app.agent.AgentTool
import com.lafamilia.app.agent.ChatAgent
import com.lafamilia.app.agent.LlmClient
import com.lafamilia.app.agent.LlmSession
import com.lafamilia.app.agent.LlmTurn
import com.lafamilia.app.agent.ToolCall
import com.lafamilia.app.agent.ToolResult
import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.ui.chat.AssistantViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** A model that always proposes the same reply, so the tests don't need the internet. */
private class DraftingLlm(private val text: String, private val fail: Boolean = false) : LlmClient {
    override fun newSession(systemPrompt: String, tools: List<AgentTool>) = object : LlmSession {
        private var calledTool = false
        override suspend fun send(userText: String): LlmTurn {
            if (fail) error("no network")
            return LlmTurn.ToolCalls(listOf(ToolCall("send_message", mapOf("conversation_id" to CONVERSATION, "text" to text))))
        }
        override suspend fun sendToolResults(results: List<ToolResult>): LlmTurn {
            calledTool = true
            return LlmTurn.Answer("Here is a draft.")
        }
    }
}

private lateinit var CONVERSATION: String

class AssistantViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val repo = InMemoryChatRepository()

    init {
        CONVERSATION = runBlocking { repo.observeConversations().first().first().id }
    }

    private fun viewModel(llm: LlmClient) = AssistantViewModel(CONVERSATION, ChatAgent(repo, llm))

    private fun messageCount() = runBlocking { repo.observeMessages(CONVERSATION).first().size }

    @Test
    fun ask_showsAnswerAndDraft_withoutSending() {
        val before = messageCount()
        val vm = viewModel(DraftingLlm("On my way"))
        vm.ask("Draft a reply")
        val state = vm.uiState.value
        assertEquals("Here is a draft.", state.answer)
        assertNotNull(state.pending)
        assertFalse(state.isLoading)
        assertEquals(before, messageCount())              // nothing sent yet
    }

    @Test
    fun confirm_sendsTheDraft() {
        val before = messageCount()
        val vm = viewModel(DraftingLlm("On my way"))
        vm.ask("Draft a reply")
        vm.confirm()
        assertEquals(before + 1, messageCount())
        assertTrue(vm.uiState.value.sent)
        assertNull(vm.uiState.value.pending)
    }

    @Test
    fun discard_sendsNothing() {
        val before = messageCount()
        val vm = viewModel(DraftingLlm("On my way"))
        vm.ask("Draft a reply")
        vm.discard()
        assertNull(vm.uiState.value.pending)
        assertEquals(before, messageCount())
    }

    @Test
    fun failure_showsError() {
        val vm = viewModel(DraftingLlm("x", fail = true))
        vm.ask("Summarise")
        assertTrue(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun blankQuestion_isIgnored() {
        val vm = viewModel(DraftingLlm("x"))
        vm.ask("   ")
        assertNull(vm.uiState.value.answer)
        assertFalse(vm.uiState.value.isLoading)
    }
}
