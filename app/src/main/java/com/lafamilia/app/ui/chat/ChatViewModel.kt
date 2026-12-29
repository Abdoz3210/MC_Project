package com.lafamilia.app.ui.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lafamilia.app.AppGraph
import com.lafamilia.app.agent.ChatAiTools
import com.lafamilia.app.agent.ToneOption
import com.lafamilia.app.data.local.MessageExtrasStore
import com.lafamilia.app.data.local.ReplyReference
import com.lafamilia.app.domain.ChatRepository
import java.io.File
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
    private val groups: GroupRepository = AppGraph.groupRepository,
    private val aiTools: ChatAiTools? = null,
    private val extrasStore: MessageExtrasStore = AppGraph.messageExtras
) : ViewModel() {

    private fun ai(): ChatAiTools = aiTools ?: AppGraph.chatAiTools

    private val _uiState = MutableStateFlow(ChatUiState(currentUserId = repository.currentUserId))
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val stopExtrasSync: (() -> Unit)? = extrasStore.observeRemote(conversationId)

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
        viewModelScope.launch {
            extrasStore.all.collect { allExtras ->
                _uiState.update { it.copy(extras = allExtras) }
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
        val replyTarget = state.replyingTo
        val knownIds = state.messages.map { it.id }.toSet()
        _uiState.update { it.copy(draft = "", editing = null, replyingTo = null) }
        liveStatus.stopTyping(conversationId)
        viewModelScope.launch {
            if (target == null) {
                repository.sendMessage(conversationId, body)
                if (replyTarget != null) {
                    val newest = _uiState.value.messages.lastOrNull { it.id !in knownIds }
                    if (newest != null) {
                        val sender = replyTarget.senderName.ifBlank {
                            if (replyTarget.senderId == state.currentUserId) "You" else state.title.ifBlank { "Member" }
                        }
                        val snippet = replyTarget.body.ifBlank { replyTarget.kind.name }.take(80)
                        extrasStore.setReply(
                            messageId = newest.id,
                            replyTo = ReplyReference(replyTarget.id, sender, snippet),
                            conversationId = conversationId
                        )
                    }
                }
            } else {
                repository.editMessage(target, body)
            }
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
        stopExtrasSync?.invoke()
        _uiState.value.recentlyDeleted?.let { message ->
            // viewModelScope is already cancelled here, so use a short-lived scope of its own.
            CoroutineScope(Dispatchers.IO).launch { repository.deleteMessage(message) }
        }
    }

    fun retry(message: Message) {
        viewModelScope.launch { repository.retryMessage(message) }
    }

    // ---- Swipe-to-Reply & Emoji Reactions -------------------------------------------

    fun startReply(message: Message) {
        _uiState.update { it.copy(replyingTo = message, selected = null) }
    }

    fun cancelReply() {
        _uiState.update { it.copy(replyingTo = null) }
    }

    fun toggleReaction(messageId: String, emoji: String) {
        val userId = _uiState.value.currentUserId.ifBlank { "me" }
        extrasStore.toggleReaction(messageId, userId, emoji, conversationId = conversationId)
        _uiState.update { it.copy(selected = null) }
    }

    // ---- Family Album ---------------------------------------------------------------

    fun openAlbum() = _uiState.update { it.copy(albumOpen = true) }
    fun closeAlbum() = _uiState.update { it.copy(albumOpen = false) }

    // ---- chat helpers (summary, translate, rewrite, search, voice) ------------------

    fun catchMeUp() {
        val state = _uiState.value
        if (state.catchUpLoading) return
        _uiState.update { it.copy(catchUpLoading = true) }
        viewModelScope.launch {
            val summary = runCatching {
                ai().catchMeUp(state.messages, state.currentUserId)
            }.getOrElse { "Could not summarize right now. Check your connection." }
            _uiState.update { it.copy(catchUpLoading = false, catchUpSummary = summary.ifBlank { null }) }
        }
    }

    fun dismissCatchUp() {
        _uiState.update { it.copy(catchUpSummary = null, catchUpDismissed = true) }
    }

    fun translateMessage(message: Message) {
        if (message.body.isBlank()) return
        _uiState.update { it.copy(selected = null, translatingIds = it.translatingIds + message.id) }
        viewModelScope.launch {
            val translated = runCatching { ai().translate(message.body) }
                .getOrElse { "Translation unavailable offline." }
            _uiState.update {
                it.copy(
                    translatingIds = it.translatingIds - message.id,
                    translations = if (translated.isNotBlank()) it.translations + (message.id to translated) else it.translations
                )
            }
        }
    }

    fun dismissTranslation(messageId: String) {
        _uiState.update { it.copy(translations = it.translations - messageId) }
    }

    fun rewriteDraft(tone: ToneOption) {
        val draft = _uiState.value.draft
        if (draft.isBlank() || _uiState.value.isRewriting) return
        _uiState.update { it.copy(isRewriting = true) }
        viewModelScope.launch {
            val rewritten = runCatching { ai().rewrite(draft, tone) }.getOrDefault(draft)
            _uiState.update { it.copy(isRewriting = false, draft = rewritten) }
        }
    }

    fun toggleSearch() {
        _uiState.update {
            if (it.searchOpen) it.copy(searchOpen = false, searchQuery = "", searchResultIds = null, isSearchingAi = false)
            else it.copy(searchOpen = true)
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchResultIds = if (query.isBlank()) null else it.searchResultIds) }
    }

    fun runSmartSearch() {
        val state = _uiState.value
        val q = state.searchQuery.trim()
        if (q.isEmpty() || state.isSearchingAi) return
        _uiState.update { it.copy(isSearchingAi = true) }
        viewModelScope.launch {
            val ids = runCatching { ai().semanticSearch(q, state.messages, state.currentUserId) }
                .getOrElse {
                    state.messages.filter { it.body.contains(q, ignoreCase = true) }.map { it.id }.toSet()
                }
            _uiState.update { it.copy(isSearchingAi = false, searchResultIds = ids) }
        }
    }

    fun transcribeVoice(message: Message) {
        if (message.kind != MessageKind.VOICE || message.id in _uiState.value.transcribingIds) return
        _uiState.update { it.copy(transcribingIds = it.transcribingIds + message.id) }
        viewModelScope.launch {
            val text = runCatching {
                val path = loadMedia(message) ?: message.media?.localPath
                val bytes = path?.let { File(it).takeIf(File::exists)?.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) ai().transcribeVoice(bytes)
                else "Audio file not downloaded yet."
            }.getOrElse { "Could not transcribe right now." }
            _uiState.update {
                it.copy(
                    transcribingIds = it.transcribingIds - message.id,
                    transcriptions = it.transcriptions + (message.id to text)
                )
            }
        }
    }

    companion object {
        /** A ViewModel with constructor arguments needs a factory; this builds one per conversation. */
        fun factory(conversationId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(conversationId, AppGraph.chatRepository) }
        }
    }
}
