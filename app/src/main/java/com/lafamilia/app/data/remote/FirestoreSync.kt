package com.lafamilia.app.data.remote

import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import com.lafamilia.app.data.local.AppDatabase
import com.lafamilia.app.data.local.ConversationEntity
import com.lafamilia.app.data.local.MemberEntity
import com.lafamilia.app.data.local.MessageEntity
import com.lafamilia.app.data.local.parseStatus
import com.lafamilia.app.domain.GroupEvent
import com.lafamilia.app.domain.GroupEventCodec
import com.lafamilia.app.domain.GroupEventType
import com.lafamilia.app.domain.MessageStatus
import com.lafamilia.app.domain.MessageStatusRules
import com.lafamilia.app.domain.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Firestore -> Room. It listens to the server and copies every change into the local
 * database. The UI never reads Firestore directly; it only reads Room, so the app keeps
 * working offline and shows exactly what was last synced.
 */
class FirestoreSync(
    private val database: AppDatabase,
    private val firestore: FirebaseFirestore,
    private val scope: CoroutineScope,
    private val status: SyncStatus = SyncStatus()
) {

    private var conversationListener: ListenerRegistration? = null
    private val messageListeners = mutableMapOf<String, ListenerRegistration>()
    private var userId: String = ""

    fun start(uid: String) {
        stop()
        userId = uid
        conversationListener = firestore.collection(MessageSender.CONVERSATIONS)
            .whereArrayContains("members", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    status.reportFailure()
                    return@addSnapshotListener
                }
                status.reportSuccess()
                scope.launch { handleConversations(snapshot) }
            }
    }

    /** Retry after an error: listen again for the same user. */
    fun restart() {
        val uid = userId
        if (uid.isNotEmpty()) start(uid)
    }

    fun stop() {
        conversationListener?.remove()
        conversationListener = null
        synchronized(messageListeners) {
            messageListeners.values.forEach { it.remove() }
            messageListeners.clear()
        }
    }

    private suspend fun handleConversations(snapshot: QuerySnapshot) {
        for (change in snapshot.documentChanges) {
            val id = change.document.id
            if (change.type == DocumentChange.Type.REMOVED) {
                stopListeningTo(id)
                database.messageDao().deleteForConversation(id)
                database.memberDao().deleteForConversation(id)
                database.conversationDao().delete(id)
            } else {
                upsertConversation(change.document)
                listenToMessages(id)
            }
        }
    }

    private suspend fun upsertConversation(document: DocumentSnapshot) {
        val dao = database.conversationDao()
        val members = (document.get("members") as? List<*>)?.filterIsInstance<String>().orEmpty()
        val names = document.get("memberNames") as? Map<*, *>
        val isGroup = document.getBoolean(IS_GROUP) == true
        val otherId = members.firstOrNull { it != userId }
        val title = if (isGroup) {
            // A group shows its own name; without one, the members' names.
            document.getString(GROUP_NAME).orEmpty().ifBlank {
                members.filter { it != userId }.mapNotNull { names?.get(it) as? String }.joinToString(", ")
            }.ifBlank { "Group" }
        } else {
            (names?.get(otherId) as? String).orEmpty().ifBlank { "Chat" }
        }
        val existing = dao.get(document.id)
        // Groups made before admins existed have no list: their creator is the admin.
        val admins = (document.get(ADMINS) as? List<*>)?.filterIsInstance<String>()
            ?: listOfNotNull(document.getString(CREATED_BY))
        database.memberDao().replace(
            document.id,
            members.mapIndexed { index, uid ->
                MemberEntity(document.id, uid, (names?.get(uid) as? String).orEmpty(), isAdmin = uid in admins, position = index)
            }
        )
        dao.upsert(
            ConversationEntity(
                id = document.id,
                title = title,
                lastMessageText = document.getString("lastMessageText").orEmpty(),
                lastMessageAt = document.getLong("lastMessageAt") ?: 0L,
                unreadCount = existing?.unreadCount ?: 0,
                pinned = document.hasMember(PINNED_BY, userId),
                muted = document.hasMember(MUTED_BY, userId),
                archived = document.hasMember(ARCHIVED_BY, userId),
                isGroup = isGroup,
                description = document.getString(DESCRIPTION).orEmpty(),
                createdBy = document.getString(CREATED_BY).orEmpty(),
                createdAt = document.getLong(CREATED_AT) ?: 0L,
                onlyAdminsEdit = document.getBoolean(ONLY_ADMINS_EDIT) == true,
                onlyAdminsSend = document.getBoolean(ONLY_ADMINS_SEND) == true,
                lastMessageKind = document.getString(MessageSender.LAST_MESSAGE_KIND) ?: "TEXT"
            )
        )
    }

    /** True when the array field [field] (a list of user ids) contains [uid]. */
    private fun DocumentSnapshot.hasMember(field: String, uid: String): Boolean =
        (get(field) as? List<*>)?.contains(uid) == true

    private fun listenToMessages(conversationId: String) {
        synchronized(messageListeners) {
            if (messageListeners.containsKey(conversationId)) return
            messageListeners[conversationId] = firestore.collection(MessageSender.CONVERSATIONS)
                .document(conversationId)
                .collection(MessageSender.MESSAGES)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    scope.launch { handleMessages(conversationId, snapshot) }
                }
        }
    }

    private fun stopListeningTo(conversationId: String) {
        synchronized(messageListeners) { messageListeners.remove(conversationId)?.remove() }
    }

    private suspend fun handleMessages(conversationId: String, snapshot: QuerySnapshot) {
        val messages = database.messageDao()
        // In a group the ticks depend on every other member, so look them up once per update.
        val isGroup = database.conversationDao().get(conversationId)?.isGroup == true
        val others = if (isGroup) {
            database.memberDao().forConversation(conversationId).map { it.userId }.filter { it != userId }
        } else {
            emptyList()
        }
        fun statusOf(document: DocumentSnapshot) = if (isGroup) groupReceiptStatus(document, others) else receiptStatus(document)
        for (change in snapshot.documentChanges) {
            val document = change.document
            val sender = document.getString("senderId").orEmpty()
            val mine = sender == userId
            if (change.type == DocumentChange.Type.REMOVED) {
                messages.delete(document.id)
                continue
            }
            val existing = messages.get(document.id)
            val event = eventOf(document)
            when {
                existing == null && event != null -> {
                    // A group notice: shown as a line in the chat, never counted as unread.
                    messages.upsert(
                        MessageEntity(
                            id = document.id,
                            conversationId = conversationId,
                            senderId = sender,
                            body = document.getString("body").orEmpty(),
                            status = MessageStatus.SENT.name,
                            createdAt = document.getLong("createdAt") ?: 0L,
                            event = GroupEventCodec.encode(event)
                        )
                    )
                }
                event != null -> Unit
                existing == null -> {
                    val media = document.get(MessageSender.MEDIA) as? Map<*, *>
                    messages.upsert(
                        MessageEntity(
                            id = document.id,
                            conversationId = conversationId,
                            senderId = sender,
                            body = document.getString("body").orEmpty(),
                            status = if (mine) statusOf(document).name else MessageStatus.SENT.name,
                            createdAt = document.getLong("createdAt") ?: 0L,
                            editedAt = document.getLong(MessageSender.EDITED_AT),
                            kind = document.getString(MessageSender.KIND) ?: "TEXT",
                            mediaId = media?.get("id") as? String,
                            mediaDurationMs = (media?.get("durationMs") as? Number)?.toLong() ?: 0L,
                            mediaWidth = (media?.get("width") as? Number)?.toInt() ?: 0,
                            mediaHeight = (media?.get("height") as? Number)?.toInt() ?: 0,
                            waveform = (media?.get("waveform") as? List<*>).orEmpty()
                                .mapNotNull { (it as? Number)?.toInt() }.joinToString(",")
                        )
                    )
                    if (!mine) {
                        database.conversationDao().addUnread(conversationId, 1)
                        if (isGroup) reportDeliveredInGroup(document) else reportDelivered(document)
                    }
                }
                mine -> {
                    // Our own message: the receiver's receipts move it to DELIVERED / READ.
                    if (change.type == DocumentChange.Type.MODIFIED) applyEdit(existing, document)
                    val next = MessageStatusRules.advance(parseStatus(existing.status), statusOf(document))
                    if (next.name != existing.status) messages.setStatus(existing.id, next.name)
                }
                change.type == DocumentChange.Type.MODIFIED -> {
                    // Their message was edited.
                    applyEdit(existing, document)
                }
            }
        }
    }

    /** Copies a changed text and its "edited" time; receipts alone change nothing here. */
    private suspend fun applyEdit(existing: MessageEntity, document: DocumentSnapshot) {
        val body = document.getString("body").orEmpty()
        val editedAt = document.getLong(MessageSender.EDITED_AT)
        if (body != existing.body || editedAt != existing.editedAt) {
            database.messageDao().setEdited(existing.id, body, editedAt ?: existing.editedAt)
        }
    }

    private fun receiptStatus(document: DocumentSnapshot): MessageStatus =
        MessageStatusRules.fromReceipts(
            deliveredAt = document.getLong(MessageSender.DELIVERED_AT),
            readAt = document.getLong(MessageSender.READ_AT)
        )

    /** The `event` map of a group notice, or null for a normal message. */
    private fun eventOf(document: DocumentSnapshot): GroupEvent? {
        val map = document.get(EVENT) as? Map<*, *> ?: return null
        val type = GroupEventType.entries.firstOrNull { it.name == map["type"] } ?: return null
        return GroupEvent(
            type = type,
            actor = map["actor"] as? String ?: "",
            target = map["target"] as? String ?: "",
            value = map["value"] as? String ?: ""
        )
    }

    private fun groupReceiptStatus(document: DocumentSnapshot, others: List<String>): MessageStatus =
        MessageStatusRules.fromGroupReceipts(
            others = others,
            deliveredTo = document.receiptKeys(DELIVERED_TO),
            readBy = document.receiptKeys(READ_BY)
        )

    /** The user ids in a receipt map such as `readBy` ({uid: time}). */
    private fun DocumentSnapshot.receiptKeys(field: String): Set<String> =
        (get(field) as? Map<*, *>)?.keys?.filterIsInstance<String>()?.toSet().orEmpty()

    /** Group version of [reportDelivered]: each member adds only their own entry. */
    private fun reportDeliveredInGroup(document: DocumentSnapshot) {
        if (userId in document.receiptKeys(DELIVERED_TO)) return
        document.reference.update(FieldPath.of(DELIVERED_TO, userId), System.currentTimeMillis())
    }

    /** Tells the sender this phone has the message (once). Firestore queues it while offline. */
    private fun reportDelivered(document: DocumentSnapshot) {
        if (document.getLong(MessageSender.DELIVERED_AT) != null) return
        document.reference.update(MessageSender.DELIVERED_AT, System.currentTimeMillis())
    }

    companion object {
        /** Per-user conversation choices live on the conversation document as lists of user ids. */
        const val PINNED_BY = "pinnedBy"
        const val MUTED_BY = "mutedBy"
        const val ARCHIVED_BY = "archivedBy"

        /** Group chats: a flag and a name on the conversation, per-member receipts on each message. */
        const val IS_GROUP = "isGroup"
        const val GROUP_NAME = "name"
        const val DELIVERED_TO = "deliveredTo"
        const val READ_BY = "readBy"

        /** Group roles, details and settings on the conversation; notices on a message. */
        const val ADMINS = "admins"
        const val DESCRIPTION = "description"
        const val CREATED_BY = "createdBy"
        const val CREATED_AT = "createdAt"
        const val ONLY_ADMINS_EDIT = "onlyAdminsEdit"
        const val ONLY_ADMINS_SEND = "onlyAdminsSend"
        const val EVENT = "event"
    }
}
