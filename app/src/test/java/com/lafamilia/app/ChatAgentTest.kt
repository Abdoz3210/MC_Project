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
import com.lafamilia.app.data.InMemoryGroupRepository
import com.lafamilia.app.domain.GroupEvent
import com.lafamilia.app.domain.GroupEventType
import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.MessageStatus
import com.lafamilia.app.domain.User
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    // ---- group chats ---------------------------------------------------------------------

    private fun groupWithMessages(): String = runBlocking {
        val id = repo.createGroup("Family", listOf(User("u-mona", "Mona"), User("u-karim", "Karim")))
        repo.addMessage(Message("g1", id, "u-mona", "", MessageStatus.SENT, 1, event = GroupEvent(GroupEventType.ADDED, "Abdo", "Karim")))
        repo.addMessage(Message("g2", id, "u-mona", "Dinner at 8?", MessageStatus.SENT, 2, senderName = "Mona"))
        repo.addMessage(Message("g3", id, "u-karim", "I'll bring dessert", MessageStatus.SENT, 3, senderName = "Karim"))
        repo.addMessage(Message("g4", id, InMemoryChatRepository.ME, "Great", MessageStatus.SENT, 4))
        id
    }

    private fun lockedGroup(id: String, iAmAdmin: Boolean) = InMemoryGroupRepository(
        GroupInfo(
            id, "Family", "", "u-mona", 0L,
            listOf(GroupMember(InMemoryChatRepository.ME, "Abdo", iAmAdmin), GroupMember("u-mona", "Mona", true)),
            onlyAdminsEdit = false, onlyAdminsSend = true
        )
    )

    @Test
    fun groupMessages_showWhoSaidWhat_andMarkNotices() = runBlocking {
        val id = groupWithMessages()
        val llm = ScriptedLlm(
            listOf(LlmTurn.ToolCalls(listOf(ToolCall("read_messages", mapOf("conversation_id" to id)))), LlmTurn.Answer("ok"))
        )
        ChatAgent(repo, llm).ask("summarise")
        assertEquals(
            listOf("[group notice] Abdo added Karim", "Mona: Dinner at 8?", "Karim: I'll bring dessert", "me: Great"),
            llm.toolResults.single().output.lines()
        )
    }

    @Test
    fun directChat_stillSaysThem() = runBlocking {
        val llm = ScriptedLlm(
            listOf(LlmTurn.ToolCalls(listOf(ToolCall("read_messages", mapOf("conversation_id" to "demo-dad")))), LlmTurn.Answer("ok"))
        )
        ChatAgent(repo, llm).ask("summarise")
        assertEquals("them: Call me when you can", llm.toolResults.single().output)
    }

    @Test
    fun conversationList_saysWhichChatsAreGroups() = runBlocking {
        groupWithMessages()
        val llm = ScriptedLlm(listOf(LlmTurn.ToolCalls(listOf(ToolCall("list_conversations", emptyMap()))), LlmTurn.Answer("ok")))
        ChatAgent(repo, llm).ask("list")
        val lines = llm.toolResults.single().output.lines()
        assertTrue(lines.single { "Family" in it }.contains("| group |"))
        assertTrue(lines.single { "id=demo-dad" in it }.contains("| direct |"))
    }

    @Test
    fun lockedGroup_noDraftForMembers() = runBlocking {
        val id = groupWithMessages()
        val llm = ScriptedLlm(
            listOf(
                LlmTurn.ToolCalls(listOf(ToolCall("send_message", mapOf("conversation_id" to id, "text" to "hi")))),
                LlmTurn.Answer("Only admins can write there.")
            )
        )
        val result = ChatAgent(repo, llm, groups = lockedGroup(id, iAmAdmin = false)).ask("say hi")
        assertNull(result.pending)
        assertTrue(llm.toolResults.single().output.startsWith("Error: only admins"))
    }

    @Test
    fun lockedGroup_adminsStillGetADraft() = runBlocking {
        val id = groupWithMessages()
        val llm = ScriptedLlm(
            listOf(
                LlmTurn.ToolCalls(listOf(ToolCall("send_message", mapOf("conversation_id" to id, "text" to "hi")))),
                LlmTurn.Answer("Draft ready")
            )
        )
        val result = ChatAgent(repo, llm, groups = lockedGroup(id, iAmAdmin = true)).ask("say hi")
        assertTrue(result.pending is PendingAction.SendMessage)
    }

    @Test
    fun groupLockedAfterTheDraft_confirmSendsNothing() = runBlocking {
        val id = groupWithMessages()
        val groups = lockedGroup(id, iAmAdmin = false)
        val before = repo.observeMessages(id).first().size
        ChatAgent(repo, ScriptedLlm(emptyList()), groups = groups).confirm(PendingAction.SendMessage(id, "Family", "hi"))
        assertEquals(before, repo.observeMessages(id).first().size)
        assertFalse(repo.observeMessages(id).first().any { it.body == "hi" })
    }
}
