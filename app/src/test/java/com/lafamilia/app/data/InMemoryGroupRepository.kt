package com.lafamilia.app.data

import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.domain.GroupPermissions
import com.lafamilia.app.domain.GroupRepository
import com.lafamilia.app.domain.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Groups kept in memory, for tests and previews. Starts with one group given by the test. */
class InMemoryGroupRepository(start: GroupInfo?, private val me: String = InMemoryChatRepository.ME) : GroupRepository {

    val group = MutableStateFlow(start)

    /** Set to make the next change throw, like a failed network write. */
    var failNext = false

    override fun observeGroup(conversationId: String): Flow<GroupInfo?> = group

    override suspend fun rename(conversationId: String, name: String) = change { it.copy(name = name) }

    override suspend fun setDescription(conversationId: String, description: String) =
        change { it.copy(description = description) }

    override suspend fun addMembers(conversationId: String, users: List<User>) = change { g ->
        g.copy(members = g.members + users.filter { u -> g.members.none { it.id == u.id } }.map { GroupMember(it.id, it.name, false) })
    }

    override suspend fun removeMember(conversationId: String, member: GroupMember) =
        change { g -> g.copy(members = g.members.filter { it.id != member.id }) }

    override suspend fun setAdmin(conversationId: String, member: GroupMember, admin: Boolean) = change { g ->
        g.copy(members = g.members.map { if (it.id == member.id) it.copy(isAdmin = admin) else it })
    }

    override suspend fun setOnlyAdminsEdit(conversationId: String, enabled: Boolean) = change { it.copy(onlyAdminsEdit = enabled) }

    override suspend fun setOnlyAdminsSend(conversationId: String, enabled: Boolean) = change { it.copy(onlyAdminsSend = enabled) }

    override suspend fun leave(conversationId: String) {
        check(!failNext.also { failNext = false }) { "offline" }
        val g = group.value ?: return
        val admins = GroupPermissions.adminsAfterLeaving(g, me)
        lastLeftAdmins = admins
        group.value = null
    }

    /** Who was admin after the last leave() call. */
    var lastLeftAdmins: List<String> = emptyList()

    private fun change(edit: (GroupInfo) -> GroupInfo) {
        check(!failNext.also { failNext = false }) { "offline" }
        group.update { it?.let(edit) }
    }
}
