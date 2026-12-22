package com.lafamilia.app.ui.chatlist

import com.lafamilia.app.domain.Conversation
import com.lafamilia.app.domain.FridgeNote
import com.lafamilia.app.domain.User

/** State of the "start a new chat" dialog. null in [ChatListUiState] means the dialog is closed. */
data class NewChatState(
    val query: String = "",
    val results: List<User> = emptyList(),
    val isSearching: Boolean = false,
    val failed: Boolean = false,
    /** "New group" mode: a name and several people instead of one. */
    val groupMode: Boolean = false,
    val groupName: String = "",
    val picked: List<User> = emptyList(),
    val creating: Boolean = false
)

data class ChatListUiState(
    val conversations: List<Conversation> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = true,
    val newChat: NewChatState? = null,
    val pendingDelete: Conversation? = null,
    /** The chat whose long-press menu (pin, mute, archive, remove) is open. */
    val menuFor: Conversation? = null,
    /** true while the "Archived" section is shown instead of the main list. */
    val showArchived: Boolean = false,
    /** One-shot navigation request: set when a chat should open, cleared once it did. */
    val openChatId: String? = null,
    /** Reading the saved chats failed (issue #59): the list shows an error with Retry. */
    val loadFailed: Boolean = false,
    /** Firestore could not refresh the chats; the saved ones still show, with a Retry bar on top. */
    val syncFailed: Boolean = false,
    /** Family board items shown as notes "on the fridge" above the chats. */
    val fridge: List<FridgeNote> = emptyList()
) {
    val visibleConversations: List<Conversation>
        get() = ConversationFilter.arrange(conversations, query, archived = showArchived)

    val archivedCount: Int
        get() = conversations.count { it.isArchived }
}

/** The fridge shows on the main list only, not while searching or in Archived. */
val ChatListUiState.showFridge: Boolean
    get() = fridge.isNotEmpty() && !showArchived && query.isBlank() && !isLoading && !loadFailed
