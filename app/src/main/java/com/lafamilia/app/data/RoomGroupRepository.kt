package com.lafamilia.app.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.lafamilia.app.data.auth.AuthRepository
import com.lafamilia.app.data.local.AppDatabase
import com.lafamilia.app.data.local.MemberEntity
import com.lafamilia.app.data.remote.FirestoreSync
import com.lafamilia.app.data.remote.GroupNotices
import com.lafamilia.app.data.remote.MessageSender
import com.lafamilia.app.domain.GroupEvent
import com.lafamilia.app.domain.GroupEventCodec
import com.lafamilia.app.domain.GroupEventType
import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.domain.GroupPermissions
import com.lafamilia.app.domain.GroupRepository
import com.lafamilia.app.domain.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Group management on top of the same Room + Firestore setup as the chats.
 * Room is updated first so the screen changes at once; each change is written to Firestore
 * together with its notice line ("Abdo added Karim") in one batch, so both arrive or neither.
 * The Firestore rules check on the server that only admins manage the group.
 */
class RoomGroupRepository(
    private val database: AppDatabase,
    private val firestore: FirebaseFirestore,
    private val authRepository: AuthRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : GroupRepository {

    private val conversationDao = database.conversationDao()
    private val memberDao = database.memberDao()
    private val messageDao = database.messageDao()

    private val me: String get() = authRepository.userId

    override fun observeGroup(conversationId: String): Flow<GroupInfo?> =
        combine(conversationDao.observe(conversationId), memberDao.observe(conversationId)) { row, members ->
            if (row == null || !row.isGroup) return@combine null
            GroupInfo(
                id = row.id,
                name = row.title,
                description = row.description,
                createdBy = row.createdBy,
                createdAt = row.createdAt,
                members = members.map { GroupMember(it.userId, it.name, it.isAdmin) },
                onlyAdminsEdit = row.onlyAdminsEdit,
                onlyAdminsSend = row.onlyAdminsSend,
                muted = row.muted
            )
        }

    override suspend fun rename(conversationId: String, name: String) {
        conversationDao.setTitle(conversationId, name)
        write(conversationId, mapOf(FirestoreSync.GROUP_NAME to name), GroupEvent(GroupEventType.RENAMED, myName(conversationId), value = name))
    }

    override suspend fun setDescription(conversationId: String, description: String) {
        conversationDao.setDescription(conversationId, description)
        write(conversationId, mapOf(FirestoreSync.DESCRIPTION to description), GroupEvent(GroupEventType.DESCRIBED, myName(conversationId)))
    }

    override suspend fun addMembers(conversationId: String, users: List<User>) {
        val current = memberDao.forConversation(conversationId).map { it.userId }.toSet()
        val newcomers = users.distinctBy { it.id }.filter { it.id !in current }
        if (newcomers.isEmpty()) return
        var position = memberDao.nextPosition(conversationId)
        memberDao.insertAll(newcomers.map { MemberEntity(conversationId, it.id, it.name, position = position++) })

        val changes = mutableMapOf<String, Any>("members" to FieldValue.arrayUnion(*newcomers.map { it.id }.toTypedArray()))
        newcomers.forEach { changes["memberNames.${it.id}"] = it.name }
        val actor = myName(conversationId)
        write(conversationId, changes, newcomers.map { GroupEvent(GroupEventType.ADDED, actor, target = it.name) })
    }

    override suspend fun removeMember(conversationId: String, member: GroupMember) {
        memberDao.remove(conversationId, member.id)
        write(
            conversationId,
            mapOf(
                "members" to FieldValue.arrayRemove(member.id),
                FirestoreSync.ADMINS to FieldValue.arrayRemove(member.id)
            ),
            GroupEvent(GroupEventType.REMOVED, myName(conversationId), target = member.name)
        )
    }

    override suspend fun setAdmin(conversationId: String, member: GroupMember, admin: Boolean) {
        memberDao.setAdmin(conversationId, member.id, admin)
        val change = if (admin) FieldValue.arrayUnion(member.id) else FieldValue.arrayRemove(member.id)
        val type = if (admin) GroupEventType.MADE_ADMIN else GroupEventType.DISMISSED_ADMIN
        write(conversationId, mapOf(FirestoreSync.ADMINS to change), GroupEvent(type, myName(conversationId), target = member.name))
    }

    override suspend fun setOnlyAdminsEdit(conversationId: String, enabled: Boolean) {
        conversationDao.setOnlyAdminsEdit(conversationId, enabled)
        write(conversationId, mapOf(FirestoreSync.ONLY_ADMINS_EDIT to enabled), setting(conversationId, GroupEventType.LOCKED_EDIT, enabled))
    }

    override suspend fun setOnlyAdminsSend(conversationId: String, enabled: Boolean) {
        conversationDao.setOnlyAdminsSend(conversationId, enabled)
        write(conversationId, mapOf(FirestoreSync.ONLY_ADMINS_SEND to enabled), setting(conversationId, GroupEventType.LOCKED_SEND, enabled))
    }

    override suspend fun leave(conversationId: String) {
        val group = observeGroup(conversationId).first() ?: return
        val changes = mutableMapOf<String, Any>("members" to FieldValue.arrayRemove(me))
        // Only an admin touches the admin list (the rules refuse it from anyone else).
        if (GroupPermissions.isAdmin(group, me)) {
            changes[FirestoreSync.ADMINS] = GroupPermissions.adminsAfterLeaving(group, me)
        }
        // The notice is written while we are still a member; the rules allow nothing after that.
        write(conversationId, changes, GroupEvent(GroupEventType.LEFT, myName(conversationId)))
        messageDao.deleteForConversation(conversationId)
        memberDao.deleteForConversation(conversationId)
        conversationDao.delete(conversationId)
    }

    private suspend fun setting(conversationId: String, type: GroupEventType, enabled: Boolean) =
        GroupEvent(type, myName(conversationId), value = if (enabled) GroupEventCodec.ON else GroupEventCodec.OFF)

    private suspend fun myName(conversationId: String): String =
        memberDao.forConversation(conversationId).firstOrNull { it.userId == me }?.name.orEmpty()
            .ifBlank { authRepository.displayName.ifBlank { "Someone" } }

    private fun write(conversationId: String, changes: Map<String, Any>, event: GroupEvent) =
        write(conversationId, changes, listOf(event))

    /** The change and its notice lines in one batch. Firestore queues it while offline. */
    private fun write(conversationId: String, changes: Map<String, Any>, events: List<GroupEvent>) {
        val conversation = firestore.collection(MessageSender.CONVERSATIONS).document(conversationId)
        val batch = firestore.batch()
        batch.update(conversation, changes)
        var at = clock()
        events.forEach { event ->
            val notice = conversation.collection(MessageSender.MESSAGES).document(UUID.randomUUID().toString())
            batch.set(notice, GroupNotices.document(me, event, at++))
        }
        batch.commit()
    }
}
