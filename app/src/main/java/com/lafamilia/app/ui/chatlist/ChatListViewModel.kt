package com.lafamilia.app.ui.chatlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lafamilia.app.AppGraph
import com.lafamilia.app.domain.ChatRepository
import com.lafamilia.app.domain.SyncStatus
import com.lafamilia.app.domain.Conversation
import com.lafamilia.app.domain.GroupRules
import com.lafamilia.app.domain.BoardFeed
import com.lafamilia.app.domain.FridgeNotes
import com.lafamilia.app.domain.LiveStatus
import com.lafamilia.app.domain.MemberActivity
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.domain.User
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatListViewModel(
    private val repository: ChatRepository = AppGraph.chatRepository,
    private val syncStatus: SyncStatus = AppGraph.syncStatus,
    private val liveStatus: LiveStatus = AppGraph.liveStatus,
    private val board: BoardFeed = AppGraph.boardFeed,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState: StateFlow<ChatListUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var conversationsJob: Job? = null

    init {
        loadConversations()
        viewModelScope.launch {
            syncStatus.failed.collect { failed -> _uiState.update { it.copy(syncFailed = failed) } }
        }
        viewModelScope.launch {
            board.observe()
                .catch { emit(emptyList()) }
                .collect { entries -> _uiState.update { it.copy(fridge = FridgeNotes.pick(entries, clock())) } }
        }
    }

    /** Reads the saved chats. If that fails, the screen shows an error with Retry instead of spinning forever. */
    private fun loadConversations() {
        conversationsJob?.cancel()
        conversationsJob = viewModelScope.launch {
            repository.observeConversations()
                .catch { _uiState.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { list ->
                    _uiState.update { it.copy(conversations = list, isLoading = false, loadFailed = false) }
                }
        }
    }

    /** The Retry button: read the chats again and ask Firestore to sync again. */
    fun retry() {
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        loadConversations()
        syncStatus.retry()
    }

    /** The other member's presence dot for one row of the list (issue #60). */
    fun presenceOf(conversationId: String): Flow<Presence?> = liveStatus.observeOtherPresence(conversationId)

    /** "Sara is typing…" in place of the last message, while it lasts. */
    fun activityOf(conversationId: String): Flow<List<MemberActivity>> = liveStatus.observeActivity(conversationId)

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    // ---- new chat dialog -------------------------------------------------------------

    fun openNewChat() {
        _uiState.update { it.copy(newChat = NewChatState()) }
    }

    fun closeNewChat() {
        searchJob?.cancel()
        _uiState.update { it.copy(newChat = null) }
    }

    /** Waits for a short pause in typing before asking the server, so we do not search on every key. */
    fun onUserQueryChange(value: String) {
        searchJob?.cancel()
        if (value.isBlank()) {
            updateNewChat { it.copy(query = value, results = emptyList(), isSearching = false, failed = false) }
            return
        }
        updateNewChat { it.copy(query = value, isSearching = true, failed = false) }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            try {
                val users = repository.searchUsers(value)
                updateNewChat { it.copy(results = users, isSearching = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateNewChat { it.copy(isSearching = false, failed = true) }
            }
        }
    }

    fun startChatWith(user: User) {
        viewModelScope.launch {
            try {
                val conversationId = repository.startDirectChat(user)
                _uiState.update { it.copy(newChat = null, openChatId = conversationId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateNewChat { it.copy(failed = true) }
            }
        }
    }

    // ---- new group (same dialog, "New group" mode) -----------------------------------

    fun setGroupMode(enabled: Boolean) {
        updateNewChat { it.copy(groupMode = enabled, picked = emptyList(), groupName = "", failed = false) }
    }

    fun onGroupNameChange(value: String) {
        updateNewChat { it.copy(groupName = value) }
    }

    /** Tapping a person in group mode adds them, tapping again removes them. */
    fun togglePicked(user: User) {
        updateNewChat { it.copy(picked = GroupRules.toggle(it.picked, user)) }
    }

    fun canCreateGroup(dialog: NewChatState): Boolean =
        GroupRules.canCreate(dialog.groupName, dialog.picked, repository.currentUserId)

    fun createGroup() {
        val dialog = _uiState.value.newChat ?: return
        if (dialog.creating || !GroupRules.canCreate(dialog.groupName, dialog.picked, repository.currentUserId)) return
        val name = GroupRules.cleanName(dialog.groupName) ?: return
        val people = GroupRules.others(dialog.picked, repository.currentUserId)
        updateNewChat { it.copy(creating = true, failed = false) }
        viewModelScope.launch {
            try {
                val conversationId = repository.createGroup(name, people)
                _uiState.update { it.copy(newChat = null, openChatId = conversationId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateNewChat { it.copy(creating = false, failed = true) }
            }
        }
    }

    fun onChatOpened() {
        _uiState.update { it.copy(openChatId = null) }
    }

    // ---- long-press menu: pin, mute, archive (issue #42) ------------------------------

    fun openMenu(conversation: Conversation) {
        _uiState.update { it.copy(menuFor = conversation) }
    }

    fun closeMenu() {
        _uiState.update { it.copy(menuFor = null) }
    }

    fun togglePin() = withMenuTarget { repository.setPinned(it.id, !it.isPinned) }

    fun toggleMute() = withMenuTarget { repository.setMuted(it.id, !it.isMuted) }

    fun toggleArchive() = withMenuTarget { repository.setArchived(it.id, !it.isArchived) }

    /** "Remove" in the menu opens the existing confirmation dialog. */
    fun removeFromMenu() {
        val target = _uiState.value.menuFor ?: return
        _uiState.update { it.copy(menuFor = null, pendingDelete = target) }
    }

    fun showArchived(show: Boolean) {
        _uiState.update { it.copy(showArchived = show, query = "") }
    }

    private fun withMenuTarget(action: suspend (Conversation) -> Unit) {
        val target = _uiState.value.menuFor ?: return
        _uiState.update { it.copy(menuFor = null) }
        viewModelScope.launch { action(target) }
    }

    // ---- remove a conversation -------------------------------------------------------

    fun askDelete(conversation: Conversation) {
        _uiState.update { it.copy(pendingDelete = conversation) }
    }

    fun cancelDelete() {
        _uiState.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.pendingDelete ?: return
        _uiState.update { it.copy(pendingDelete = null) }
        viewModelScope.launch { repository.leaveConversation(target.id) }
    }

    private fun updateNewChat(change: (NewChatState) -> NewChatState) {
        _uiState.update { state -> state.copy(newChat = state.newChat?.let(change)) }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
