package com.lafamilia.app.ui.group

import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.domain.GroupPermissions
import com.lafamilia.app.domain.User

/** The "Add members" dialog. */
data class AddMembersState(
    val query: String = "",
    val results: List<User> = emptyList(),
    val picked: List<User> = emptyList(),
    val isSearching: Boolean = false,
    val failed: Boolean = false
)

data class GroupInfoUiState(
    val group: GroupInfo? = null,
    val isLoading: Boolean = true,
    val currentUserId: String = "",
    /** Text being edited in the rename / description dialogs; null when closed. */
    val editingName: String? = null,
    val editingDescription: String? = null,
    val addMembers: AddMembersState? = null,
    /** The member whose options (admin, remove) are open. */
    val memberMenu: GroupMember? = null,
    val confirmRemove: GroupMember? = null,
    val confirmLeave: Boolean = false,
    /** You left or were removed: the screen closes. */
    val left: Boolean = false,
    /** The last change could not be saved; a message is shown once. */
    val failed: Boolean = false
) {
    val isAdmin: Boolean get() = group?.let { GroupPermissions.isAdmin(it, currentUserId) } == true
    val canEditInfo: Boolean get() = group?.let { GroupPermissions.canEditInfo(it, currentUserId) } == true
    val members: List<GroupMember> get() = group?.let { GroupPermissions.sortedMembers(it, currentUserId) }.orEmpty()

    /** Name of who becomes admin if you leave as the last admin, otherwise null. */
    val nextAdminIfYouLeave: String?
        get() {
            val g = group ?: return null
            if (!isAdmin || g.members.count { it.isAdmin } > 1) return null
            val next = GroupPermissions.adminsAfterLeaving(g, currentUserId).firstOrNull() ?: return null
            return g.members.firstOrNull { it.id == next }?.name
        }
}
