package com.lafamilia.app

import com.lafamilia.app.agent.AgentTool
import com.lafamilia.app.agent.ChatAgent
import com.lafamilia.app.agent.LlmClient
import com.lafamilia.app.agent.LlmSession
import com.lafamilia.app.agent.LlmTurn
import com.lafamilia.app.agent.PendingAction
import com.lafamilia.app.agent.ToolCall
import com.lafamilia.app.agent.ToolResult
import com.lafamilia.app.data.InMemoryChatRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A fake model that plays back a fixed list of turns and records what the agent sent it. */
private class ScriptedLlm(private val turns: List<LlmTurn>) : LlmClient {
    val toolResults = mutableListOf<ToolResult>()
    var tools: List<AgentTool> = emptyList()

    override fun newSession(systemPrompt: String, tools: List<AgentTool>): LlmSession {
        this.tools = tools
        val queue = ArrayDeque(turns)
        return object : LlmSession {
            override suspend fun send(userText: String) = queue.removeFirst()
            override suspend fun sendToolResults(results: List<ToolResult>): LlmTurn {
                toolResults += results
                return queue.removeFirstOrNull() ?: LlmTurn.ToolCalls(listOf(ToolCall("list_conversations", emptyMap())))
            }
        }
    }
}

class ChatAgentTest {

    private val repo = InMemoryChatRepository()

    private fun firstConversationId() = runBlocking { repo.observeConversations().first().first().id }

    @Test
    fun answerWithoutTools_returnsText() = runBlocking {
        val agent = ChatAgent(repo, ScriptedLlm(listOf(LlmTurn.Answer("Hi!"))))
        val result = agent.ask("hello")
        assertEquals("Hi!", result.text)
        assertNull(result.pending)
        assertTrue(result.steps.isEmpty())
    }

    @Test
    fun readTool_runsAndSendsResultBack() = runBlocking {
        val id = firstConversationId()
        val llm = ScriptedLlm(
            listOf(
                LlmTurn.ToolCalls(listOf(ToolCall("read_messages", mapOf("conversation_id" to id)))),
                LlmTurn.Answer("Summary")
            )
        )
        val result = ChatAgent(repo, llm).ask("summarise", openConversationId = id)
        assertEquals("Summary", result.text)
        assertEquals(listOf("read_messages"), result.steps)
        assertTrue(llm.toolResults.single().output.isNotBlank())
    }

    @Test
    fun sendMessage_isNotSentUntilConfirmed() = runBlocking {
        val id = firstConversationId()
        val before = repo.observeMessages(id).first().size
        val llm = ScriptedLlm(
            listOf(
                LlmTurn.ToolCalls(listOf(ToolCall("send_message", mapOf("conversation_id" to id, "text" to "On my way")))),
                LlmTurn.Answer("Here is a draft.")
            )
        )
        val agent = ChatAgent(repo, llm)
        val result = agent.ask("reply that I'm coming", openConversationId = id)

        val pending = result.pending as PendingAction.SendMessage
        assertEquals("On my way", pending.text)
        assertEquals(before, repo.observeMessages(id).first().size)   // nothing sent yet

        agent.confirm(pending)
        val after = repo.observeMessages(id).first()
        assertEquals(before + 1, after.size)
        assertEquals("On my way", after.last().body)
    }

    @Test
    fun startChat_isConfirmedThenCreated() = runBlocking {
        val user = repo.searchUsers("Salma").single()
        val llm = ScriptedLlm(
            listOf(
                LlmTurn.ToolCalls(listOf(ToolCall("start_chat", mapOf("user_id" to user.id, "user_name" to user.name)))),
                LlmTurn.Answer("Shall I start it?")
            )
        )
        val agent = ChatAgent(repo, llm)
        val pending = agent.ask("start a chat with Salma").pending as PendingAction.StartChat
        agent.confirm(pending)
        assertTrue(repo.observeConversations().first().any { it.title == "Salma" })
    }

    @Test
    fun unknownTool_returnsErrorToModel() = runBlocking {
        val llm = ScriptedLlm(listOf(LlmTurn.ToolCalls(listOf(ToolCall("delete_everything", emptyMap()))), LlmTurn.Answer("ok")))
        ChatAgent(repo, llm).ask("x")
        assertTrue(llm.toolResults.single().output.startsWith("Error"))
    }

    @Test
    fun modelThatNeverAnswers_stopsAfterMaxSteps() = runBlocking {
        val llm = ScriptedLlm(listOf(LlmTurn.ToolCalls(listOf(ToolCall("list_conversations", emptyMap())))))
        val result = ChatAgent(repo, llm, maxSteps = 3).ask("loop")
        assertEquals(3, result.steps.size)
        assertTrue(result.text.startsWith("Sorry"))
    }

    @Test
    fun writeToolsAreMarkedForConfirmation() {
        val needConfirm = ChatAgent.TOOLS.filter { it.needsConfirmation }.map { it.name }.toSet()
        assertEquals(setOf("send_message", "start_chat"), needConfirm)
    }
}
