package com.lafamilia.app.ui.chat

import com.lafamilia.app.domain.MemberActivity
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.Presence

data class ChatUiState(
    val title: String = "",
    val messages: List<Message> = emptyList(),
    val draft: String = "",
    val currentUserId: String = "",
    /** The other person's dot and "typing..." in the top bar (issue #60). */
    val otherPresence: Presence? = null,
    /** Who else is typing or recording right now; in a group it names them. */
    val activity: List<MemberActivity> = emptyList(),
    /** Groups: the other members' names for the top bar, and whether you may write (admins-only mode). */
    val isGroup: Boolean = false,
    val memberNames: List<String> = emptyList(),
    val canSend: Boolean = true,
    /** Message being edited; the composer is then in "edit mode". */
    val editing: Message? = null,
    /** Message the user long-pressed; shows the action menu. */
    val selected: Message? = null,
    val pendingDelete: Message? = null,
    /** Deleted but not yet removed: hidden while the Undo snackbar is showing. */
    val recentlyDeleted: Message? = null,
    /** A photo could not be read; a short message says so. */
    val mediaFailed: Boolean = false
) {
    /** What the list shows: everything except a message waiting to be deleted. */
    val visibleMessages: List<Message>
        get() = recentlyDeleted?.let { gone -> messages.filterNot { it.id == gone.id } } ?: messages
}
