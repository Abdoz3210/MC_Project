package com.lafamilia.app.agent

import com.lafamilia.app.domain.ChatRepository
import com.lafamilia.app.domain.GroupEventCodec
import com.lafamilia.app.domain.GroupPermissions
import com.lafamilia.app.domain.GroupRepository
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.NoGroups
import kotlinx.coroutines.flow.first

/** An action the agent wants to take that changes data. Nothing happens until [ChatAgent.confirm]. */
sealed interface PendingAction {
    val description: String

    data class SendMessage(val conversationId: String, val conversationTitle: String, val text: String) : PendingAction {
        override val description get() = "Send to $conversationTitle: \"$text\""
    }

    data class StartChat(val userId: String, val userName: String) : PendingAction {
        override val description get() = "Start a chat with $userName"
    }
}

data class AgentResult(
    /** What the assistant says to the user. */
    val text: String,
    /** Set when the agent wants to send or change something; show a Confirm button for it. */
    val pending: PendingAction? = null,
    /** The tools it ran, in order (handy for the UI and for debugging). */
    val steps: List<String> = emptyList()
)

/**
 * The agent: a loop where the model decides which tool to call, the app runs it against
 * [ChatRepository], and the result goes back to the model until it gives a final answer.
 *
 * Read-only tools run straight away. Tools that send or change data are never run by the
 * model: they become a [PendingAction] that the user must confirm.
 */
class ChatAgent(
    private val repository: ChatRepository,
    private val llm: LlmClient,
    private val maxSteps: Int = 6,
    /** Used to know who may write in a group ("only admins can send messages"). */
    private val groups: GroupRepository = NoGroups
) {

    /** Runs one user request. [openConversationId] is the chat on screen, if any. */
    suspend fun ask(request: String, openConversationId: String? = null): AgentResult {
        val session = llm.newSession(systemPrompt(openConversationId), TOOLS)
        val steps = mutableListOf<String>()
        var pending: PendingAction? = null
        var turn = session.send(request)

        repeat(maxSteps) {
            when (val current = turn) {
                is LlmTurn.Answer -> return AgentResult(current.text, pending, steps)
                is LlmTurn.ToolCalls -> {
                    val results = current.calls.map { call ->
                        steps += call.name
                        val (output, action) = run(call)
                        if (action != null) pending = action
                        ToolResult(call.name, output)
                    }
                    turn = session.sendToolResults(results)
                }
            }
        }
        val last = turn
        return if (last is LlmTurn.Answer) AgentResult(last.text, pending, steps)
        else AgentResult("Sorry, I couldn't finish that request. Try asking in a simpler way.", pending, steps)
    }

    /** Runs an action the user confirmed. */
    suspend fun confirm(action: PendingAction) {
        when (action) {
            is PendingAction.SendMessage -> {
                // The group may have been locked while the draft was on screen.
                if (!canSend(action.conversationId)) return
                repository.sendMessage(action.conversationId, action.text)
            }
            is PendingAction.StartChat -> {
                val user = repository.searchUsers(action.userName).firstOrNull { it.id == action.userId } ?: return
                repository.startDirectChat(user)
            }
        }
    }

    /** Runs one tool. Returns the text for the model and, for write tools, the pending action. */
    private suspend fun run(call: ToolCall): Pair<String, PendingAction?> {
        val args = call.args
        return when (call.name) {
            LIST_CONVERSATIONS -> {
                val list = repository.observeConversations().first().filterNot { it.isArchived }
                if (list.isEmpty()) "No conversations." to null
                else list.joinToString("\n") {
                    val kind = if (it.isGroup) "group" else "direct"
                    "id=${it.id} | ${it.title} | $kind | unread=${it.unreadCount} | last: ${it.lastMessageText}"
                } to null
            }

            READ_MESSAGES -> {
                val id = args["conversation_id"].orEmpty()
                val limit = args["limit"]?.toIntOrNull()?.coerceIn(1, 50) ?: 20
                val me = repository.currentUserId
                val messages = repository.observeMessages(id).first().takeLast(limit)
                if (messages.isEmpty()) "No messages in conversation $id." to null
                else messages.joinToString("\n") { line(it, me) } to null
            }

            SEARCH_USERS -> {
                val users = repository.searchUsers(args["query"].orEmpty())
                if (users.isEmpty()) "No users found." to null
                else users.joinToString("\n") { "id=${it.id} | ${it.name} (@${it.username})" } to null
            }

            SEND_MESSAGE -> {
                val id = args["conversation_id"].orEmpty()
                val text = args["text"].orEmpty().trim()
                if (id.isEmpty() || text.isEmpty()) return "Error: conversation_id and text are required." to null
                if (!canSend(id)) {
                    return "Error: only admins can send messages in this group and the user is not an admin. " +
                        "Do not draft a message; tell the user." to null
                }
                val title = repository.observeConversationTitle(id).first().ifEmpty { id }
                "Waiting for the user to confirm sending the message." to PendingAction.SendMessage(id, title, text)
            }

            START_CHAT -> {
                val userId = args["user_id"].orEmpty()
                val name = args["user_name"].orEmpty()
                if (userId.isEmpty() || name.isEmpty()) return "Error: user_id and user_name are required." to null
                "Waiting for the user to confirm starting the chat." to PendingAction.StartChat(userId, name)
            }

            else -> "Error: unknown tool ${call.name}." to null
        }
    }

    /**
     * One message as the model sees it. In a group the sender's name is used, so a summary can
     * say who said what; notices ("Abdo added Mona") are marked so they are not read as chat.
     */
    private fun line(message: Message, me: String): String {
        message.event?.let { return "[group notice] " + GroupEventCodec.englishText(it) }
        val who = when {
            message.senderId == me -> "me"
            message.senderName.isNotBlank() -> message.senderName
            else -> "them"
        }
        return "$who: ${message.body}"
    }

    private suspend fun canSend(conversationId: String): Boolean =
        GroupPermissions.canSend(groups.observeGroup(conversationId).first(), repository.currentUserId)

    private fun systemPrompt(openConversationId: String?) = buildString {
        append("You are the assistant inside La Familia, a chat app. Help the user with their own chats. ")
        append("Use the tools to look things up; never invent conversations, people or messages. ")
        append("To summarise a chat, read its messages first. ")
        append("To draft a reply, read the chat, then call send_message with your draft: the user will see it and decide whether to send it. ")
        append("In group chats each message shows the sender's name; lines marked [group notice] are changes to the group, not messages. ")
        append("Keep answers short. Reply in the language the user writes in (English or Arabic).")
        if (openConversationId != null) append(" The chat open on screen has conversation_id=$openConversationId.")
    }

    companion object {
        const val LIST_CONVERSATIONS = "list_conversations"
        const val READ_MESSAGES = "read_messages"
        const val SEARCH_USERS = "search_users"
        const val SEND_MESSAGE = "send_message"
        const val START_CHAT = "start_chat"

        val TOOLS = listOf(
            AgentTool(LIST_CONVERSATIONS, "Lists the user's conversations with id, title, unread count and last message."),
            AgentTool(
                READ_MESSAGES, "Reads the latest messages of one conversation, oldest first.",
                mapOf("conversation_id" to "Id of the conversation", "limit" to "How many messages, 1 to 50 (default 20)")
            ),
            AgentTool(SEARCH_USERS, "Finds people by the start of their name.", mapOf("query" to "Start of the name")),
            AgentTool(
                SEND_MESSAGE, "Proposes a message to send. The user confirms before it is sent.",
                mapOf("conversation_id" to "Id of the conversation", "text" to "The message text"),
                needsConfirmation = true
            ),
            AgentTool(
                START_CHAT, "Proposes starting a one-to-one chat. The user confirms first.",
                mapOf("user_id" to "Id from search_users", "user_name" to "The person's name"),
                needsConfirmation = true
            )
        )
    }
}
