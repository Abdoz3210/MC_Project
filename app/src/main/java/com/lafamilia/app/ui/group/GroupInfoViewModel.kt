package com.lafamilia.app.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lafamilia.app.AppGraph
import com.lafamilia.app.domain.ChatRepository
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.domain.GroupPermissions
import com.lafamilia.app.domain.GroupRepository
import com.lafamilia.app.domain.GroupRules
import com.lafamilia.app.domain.User
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Group info: details, members, admin actions, settings and leaving. */
class GroupInfoViewModel(
    private val conversationId: String,
    private val groups: GroupRepository,
    private val chats: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupInfoUiState(currentUserId = chats.currentUserId))
    val uiState: StateFlow<GroupInfoUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            groups.observeGroup(conversationId).collect { group ->
                _uiState.update { state ->
                    // The group disappearing after it was shown means we were removed from it.
                    val removed = group == null && state.group != null
                    state.copy(group = group, isLoading = false, left = state.left || removed)
                }
            }
        }
    }

    // ---- name and description --------------------------------------------------------

    fun startRename() {
        val group = _uiState.value.group ?: return
        if (!_uiState.value.canEditInfo) return
        _uiState.update { it.copy(editingName = group.name) }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(editingName = value) }

    fun saveName() {
        val name = GroupRules.cleanName(_uiState.value.editingName.orEmpty()) ?: return
        val unchanged = name == _uiState.value.group?.name
        _uiState.update { it.copy(editingName = null) }
        if (!unchanged) launchChange { groups.rename(conversationId, name) }
    }

    fun startDescription() {
        val group = _uiState.value.group ?: return
        if (!_uiState.value.canEditInfo) return
        _uiState.update { it.copy(editingDescription = group.description) }
    }

    fun onDescriptionChange(value: String) =
        _uiState.update { it.copy(editingDescription = value.take(GroupPermissions.MAX_DESCRIPTION_LENGTH)) }

    fun saveDescription() {
        val text = GroupPermissions.cleanDescription(_uiState.value.editingDescription.orEmpty())
        val unchanged = text == _uiState.value.group?.description
        _uiState.update { it.copy(editingDescription = null) }
        if (!unchanged) launchChange { groups.setDescription(conversationId, text) }
    }

    fun cancelEdit() = _uiState.update { it.copy(editingName = null, editingDescription = null) }

    // ---- add members (admins) ---------------------------------------------------------

    fun openAddMembers() {
        if (!_uiState.value.isAdmin) return
        _uiState.update { it.copy(addMembers = AddMembersState()) }
    }

    fun closeAddMembers() {
        searchJob?.cancel()
        _uiState.update { it.copy(addMembers = null) }
    }

    fun onAddQueryChange(value: String) {
        searchJob?.cancel()
        updateAdd { it.copy(query = value, isSearching = value.isNotBlank(), failed = false, results = if (value.isBlank()) emptyList() else it.results) }
        if (value.isBlank()) return
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            try {
                val inGroup = _uiState.value.group?.members?.map { it.id }.orEmpty().toSet()
                val users = chats.searchUsers(value).filter { it.id !in inGroup }
                updateAdd { it.copy(results = users, isSearching = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateAdd { it.copy(isSearching = false, failed = true) }
            }
        }
    }

    fun toggleAddPick(user: User) = updateAdd { it.copy(picked = GroupRules.toggle(it.picked, user)) }

    fun confirmAdd() {
        val picked = _uiState.value.addMembers?.picked.orEmpty()
        if (picked.isEmpty()) return
        closeAddMembers()
        launchChange { groups.addMembers(conversationId, picked) }
    }

    // ---- one member's options (admins) -------------------------------------------------

    fun openMemberMenu(member: GroupMember) {
        val state = _uiState.value
        if (!state.isAdmin || member.id == state.currentUserId) return
        _uiState.update { it.copy(memberMenu = member) }
    }

    fun closeMemberMenu() = _uiState.update { it.copy(memberMenu = null) }

    fun toggleAdmin() {
        val member = _uiState.value.memberMenu ?: return
        _uiState.update { it.copy(memberMenu = null) }
        launchChange { groups.setAdmin(conversationId, member, !member.isAdmin) }
    }

    fun askRemove() {
        val member = _uiState.value.memberMenu ?: return
        _uiState.update { it.copy(memberMenu = null, confirmRemove = member) }
    }

    fun cancelRemove() = _uiState.update { it.copy(confirmRemove = null) }

    fun confirmRemove() {
        val member = _uiState.value.confirmRemove ?: return
        _uiState.update { it.copy(confirmRemove = null) }
        launchChange { groups.removeMember(conversationId, member) }
    }

    // ---- settings ---------------------------------------------------------------------

    fun setOnlyAdminsEdit(enabled: Boolean) {
        if (!_uiState.value.isAdmin) return
        launchChange { groups.setOnlyAdminsEdit(conversationId, enabled) }
    }

    fun setOnlyAdminsSend(enabled: Boolean) {
        if (!_uiState.value.isAdmin) return
        launchChange { groups.setOnlyAdminsSend(conversationId, enabled) }
    }

    fun setMuted(muted: Boolean) = launchChange { chats.setMuted(conversationId, muted) }

    // ---- leave -------------------------------------------------------------------------

    fun askLeave() = _uiState.update { it.copy(confirmLeave = true) }

    fun cancelLeave() = _uiState.update { it.copy(confirmLeave = false) }

    fun confirmLeave() {
        _uiState.update { it.copy(confirmLeave = false) }
        viewModelScope.launch {
            try {
                groups.leave(conversationId)
                _uiState.update { it.copy(left = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(failed = true) }
            }
        }
    }

    fun onFailureShown() = _uiState.update { it.copy(failed = false) }

    private fun updateAdd(change: (AddMembersState) -> AddMembersState) =
        _uiState.update { it.copy(addMembers = it.addMembers?.let(change)) }

    /** Runs a change; if it throws, the screen says so instead of crashing. */
    private fun launchChange(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(failed = true) }
            }
        }
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 300L

        fun factory(conversationId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { GroupInfoViewModel(conversationId, AppGraph.groupRepository, AppGraph.chatRepository) }
        }
    }
}
