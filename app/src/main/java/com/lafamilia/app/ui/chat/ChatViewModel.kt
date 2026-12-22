package com.lafamilia.app.ui.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lafamilia.app.AppGraph
import com.lafamilia.app.domain.ChatRepository
import com.lafamilia.app.domain.GroupPermissions
import com.lafamilia.app.domain.GroupRepository
import com.lafamilia.app.domain.LiveStatus
import com.lafamilia.app.domain.MediaInfo
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.MessageKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatViewModel(
    private val conversationId: String,
    private val repository: ChatRepository,
    private val liveStatus: LiveStatus = AppGraph.liveStatus,
    private val groups: GroupRepository = AppGraph.groupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState(currentUserId = repository.currentUserId))
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeMessages(conversationId).collect { list ->
                _uiState.update { it.copy(messages = list) }
                // The chat is open, so anything that arrives now is already read.
                repository.markConversationRead(conversationId)
            }
        }
        viewModelScope.launch {
            repository.observeConversationTitle(conversationId).collect { title ->
                _uiState.update { it.copy(title = title) }
            }
        }
        viewModelScope.launch {
            liveStatus.observeOtherPresence(conversationId).collect { presence ->
                _uiState.update { it.copy(otherPresence = presence) }
            }
        }
        viewModelScope.launch {
            groups.observeGroup(conversationId).collect { group ->
                val me = repository.currentUserId
                _uiState.update {
                    it.copy(
                        isGroup = group != null,
                        memberNames = group?.let { g -> GroupPermissions.sortedMembers(g, me).filter { m -> m.id != me }.map { m -> m.name } }.orEmpty(),
                        canSend = GroupPermissions.canSend(group, me)
                    )
                }
            }
        }
        viewModelScope.launch {
            liveStatus.observeActivity(conversationId).collect { activity ->
                _uiState.update { it.copy(activity = activity) }
            }
        }
    }

    fun onDraftChange(value: String) {
        _uiState.update { it.copy(draft = value) }
        if (value.isBlank()) liveStatus.stopTyping(conversationId) else liveStatus.onTyping(conversationId)
    }

    /** The chat screen closed: do not leave "typing..." behind for the other person. */
    fun onScreenClosed() {
        liveStatus.setRecording(conversationId, false)
        liveStatus.stopTyping(conversationId)
    }

    /** Send button: creates a new message, or saves the edit when in edit mode. */
    fun submit() {
        val state = _uiState.value
        if (!state.canSend) return
        val body = ChatRules.cleanBody(state.draft) ?: return
        val target = state.editing
        _uiState.update { it.copy(draft = "", editing = null) }
        liveStatus.stopTyping(conversationId)
        viewModelScope.launch {
            if (target == null) repository.sendMessage(conversationId, body)
            else repository.editMessage(target, body)
        }
    }

    // ---- photos and voice notes --------------------------------------------------------

    /**
     * A photo was taken or picked. [shrink] makes the small JPEG off the main thread and gives
     * its bytes with width and height. Whatever is typed goes with it as the caption.
     */
    fun sendPhoto(shrink: suspend () -> Triple<ByteArray, Int, Int>?) {
        if (!_uiState.value.canSend) return
        val caption = ChatRules.cleanBody(_uiState.value.draft).orEmpty()
        viewModelScope.launch {
            val (bytes, width, height) = runCatching { shrink() }.getOrNull() ?: run {
                _uiState.update { it.copy(mediaFailed = true) }
                return@launch
            }
            _uiState.update { it.copy(draft = "", mediaFailed = false) }
            liveStatus.stopTyping(conversationId)
            repository.sendMedia(conversationId, MessageKind.PHOTO, bytes, MediaInfo("", width = width, height = height), caption)
        }
    }

    fun mediaErrorShown() = _uiState.update { it.copy(mediaFailed = false) }

    /** The mic is held: the others see "recording…". */
    fun recordingStarted() = liveStatus.setRecording(conversationId, true)

    /** Let go: [bytes] is the finished note (null when cancelled or too short). */
    fun recordingEnded(bytes: ByteArray?, durationMs: Long, waveform: List<Int>) {
        liveStatus.setRecording(conversationId, false)
        if (bytes == null || !_uiState.value.canSend) return
        viewModelScope.launch {
            repository.sendMedia(conversationId, MessageKind.VOICE, bytes, MediaInfo("", durationMs = durationMs, waveform = waveform))
        }
    }

    suspend fun loadMedia(message: Message): String? = repository.loadMedia(message)

    // ---- long-press menu ------------------------------------------------------------

    fun select(message: Message) {
        _uiState.update { it.copy(selected = message) }
    }

    fun dismissMenu() {
        _uiState.update { it.copy(selected = null) }
    }

    fun startEdit() {
        val message = _uiState.value.selected ?: return
        _uiState.update { it.copy(editing = message, draft = message.body, selected = null) }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(editing = null, draft = "") }
    }

    fun askDelete() {
        val message = _uiState.value.selected ?: return
        _uiState.update { it.copy(pendingDelete = message, selected = null) }
    }

    fun cancelDelete() {
        _uiState.update { it.copy(pendingDelete = null) }
    }

    /** Delete confirmed: hide the message now, delete it for real when the snackbar closes. */
    fun confirmDelete() {
        val message = _uiState.value.pendingDelete ?: return
        commitDelete()                                   // a previous delete still waiting? finish it first
        _uiState.update { it.copy(pendingDelete = null, recentlyDeleted = message) }
    }

    /** Undo pressed: show the message again; nothing was deleted. */
    fun undoDelete() {
        _uiState.update { it.copy(recentlyDeleted = null) }
    }

    /** Snackbar closed without Undo: now delete it in the repository. */
    fun commitDelete() {
        val message = _uiState.value.recentlyDeleted ?: return
        _uiState.update { it.copy(recentlyDeleted = null) }
        viewModelScope.launch { repository.deleteMessage(message) }
    }

    /** Leaving the screen with a delete still waiting: finish it so it isn't lost. */
    override fun onCleared() {
        _uiState.value.recentlyDeleted?.let { message ->
            // viewModelScope is already cancelled here, so use a short-lived scope of its own.
            CoroutineScope(Dispatchers.IO).launch { repository.deleteMessage(message) }
        }
    }

    fun retry(message: Message) {
        viewModelScope.launch { repository.retryMessage(message) }
    }

    companion object {
        /** A ViewModel with constructor arguments needs a factory; this builds one per conversation. */
        fun factory(conversationId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(conversationId, AppGraph.chatRepository) }
        }
    }
}
