package com.lafamilia.app.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** One person in a group. */
data class GroupMember(val id: String, val name: String, val isAdmin: Boolean)

/** Everything the group info screen shows. */
data class GroupInfo(
    val id: String,
    val name: String,
    val description: String,
    val createdBy: String,
    val createdAt: Long,
    val members: List<GroupMember>,
    /** When true only admins can rename the group or change its description. */
    val onlyAdminsEdit: Boolean,
    /** When true only admins can write in the group (announcements). */
    val onlyAdminsSend: Boolean,
    val muted: Boolean = false
)

/** What happened in a group; shown as a small notice line in the chat. */
enum class GroupEventType { CREATED, ADDED, REMOVED, LEFT, RENAMED, DESCRIBED, MADE_ADMIN, DISMISSED_ADMIN, LOCKED_EDIT, LOCKED_SEND }

/**
 * A notice such as "Abdo added Karim". Names are kept as they were at that moment, so the line
 * still reads correctly after someone leaves. [value] holds the new name, or "on" / "off".
 */
data class GroupEvent(
    val type: GroupEventType,
    val actor: String,
    val target: String = "",
    val value: String = ""
)

/**
 * Group management. Kept apart from ChatRepository so screens that do not deal with groups,
 * and their tests, are not affected.
 */
interface GroupRepository {
    /** The group, live; null for a direct chat or an unknown id. */
    fun observeGroup(conversationId: String): Flow<GroupInfo?>

    suspend fun rename(conversationId: String, name: String)
    suspend fun setDescription(conversationId: String, description: String)
    suspend fun addMembers(conversationId: String, users: List<User>)
    suspend fun removeMember(conversationId: String, member: GroupMember)
    suspend fun setAdmin(conversationId: String, member: GroupMember, admin: Boolean)
    suspend fun setOnlyAdminsEdit(conversationId: String, enabled: Boolean)
    suspend fun setOnlyAdminsSend(conversationId: String, enabled: Boolean)

    /** Leaves the group; if you were the last admin, the next member becomes admin. */
    suspend fun leave(conversationId: String)
}

/** Before the app is set up and in tests that do not need groups. */
object NoGroups : GroupRepository {
    override fun observeGroup(conversationId: String): Flow<GroupInfo?> = flowOf(null)
    override suspend fun rename(conversationId: String, name: String) = Unit
    override suspend fun setDescription(conversationId: String, description: String) = Unit
    override suspend fun addMembers(conversationId: String, users: List<User>) = Unit
    override suspend fun removeMember(conversationId: String, member: GroupMember) = Unit
    override suspend fun setAdmin(conversationId: String, member: GroupMember, admin: Boolean) = Unit
    override suspend fun setOnlyAdminsEdit(conversationId: String, enabled: Boolean) = Unit
    override suspend fun setOnlyAdminsSend(conversationId: String, enabled: Boolean) = Unit
    override suspend fun leave(conversationId: String) = Unit
}
