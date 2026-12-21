package com.lafamilia.app.ui.chat

import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.Presence

data class ChatUiState(
    val title: String = "",
    val messages: List<Message> = emptyList(),
    val draft: String = "",
    val currentUserId: String = "",
    /** The other person's dot and "typing..." in the top bar (issue #60). */
    val otherPresence: Presence? = null,
    val otherTyping: Boolean = false,
    /** Message being edited; the composer is then in "edit mode". */
    val editing: Message? = null,
    /** Message the user long-pressed; shows the action menu. */
    val selected: Message? = null,
    val pendingDelete: Message? = null
)
