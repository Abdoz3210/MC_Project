package com.lafamilia.app.ui.chat

import com.lafamilia.app.data.local.MessageExtras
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
    /** Message being replied to (Swipe-to-Reply). */
    val replyingTo: Message? = null,
    /** Message the user long-pressed; shows the action menu. */
    val selected: Message? = null,
    val pendingDelete: Message? = null,
    /** Deleted but not yet removed: hidden while the Undo snackbar is showing. */
    val recentlyDeleted: Message? = null,
    /** A photo could not be read; a short message says so. */
    val mediaFailed: Boolean = false,
    /** Persisted reactions and reply references keyed by messageId. */
    val extras: Map<String, MessageExtras> = emptyMap(),
    /** AI Catch Me Up state. */
    val catchUpSummary: String? = null,
    val catchUpLoading: Boolean = false,
    val catchUpDismissed: Boolean = false,
    /** AI inline translations keyed by messageId. */
    val translations: Map<String, String> = emptyMap(),
    val translatingIds: Set<String> = emptySet(),
    /** AI Tone Rewrite loading flag. */
    val isRewriting: Boolean = false,
    /** AI Semantic Smart Search state. */
    val searchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchResultIds: Set<String>? = null,
    val isSearchingAi: Boolean = false,
    /** AI Voice Note transcriptions keyed by messageId. */
    val transcriptions: Map<String, String> = emptyMap(),
    val transcribingIds: Set<String> = emptySet(),
    /** Family Album bottom sheet visibility. */
    val albumOpen: Boolean = false
) {
    /** What the list shows: everything except a message waiting to be deleted (filtered if Smart Search active). */
    val visibleMessages: List<Message>
        get() {
            val base = recentlyDeleted?.let { gone -> messages.filterNot { it.id == gone.id } } ?: messages
            val filter = searchResultIds
            return if (searchOpen && filter != null) base.filter { it.id in filter } else base
        }

    /** Show the Catch Me Up banner when a conversation has at least 5 text messages and hasn't been dismissed. */
    val showCatchUpBanner: Boolean
        get() = !catchUpDismissed && catchUpSummary == null &&
            messages.count { it.event == null && it.body.isNotBlank() } >= 5
}
