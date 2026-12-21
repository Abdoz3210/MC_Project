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
        database.memberDao().replace(
            document.id,
            members.map { MemberEntity(document.id, it, (names?.get(it) as? String).orEmpty()) }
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
                isGroup = isGroup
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
            when {
                existing == null -> {
                    messages.upsert(
                        MessageEntity(
                            id = document.id,
                            conversationId = conversationId,
                            senderId = sender,
                            body = document.getString("body").orEmpty(),
                            status = if (mine) statusOf(document).name else MessageStatus.SENT.name,
                            createdAt = document.getLong("createdAt") ?: 0L
                        )
                    )
                    if (!mine) {
                        database.conversationDao().addUnread(conversationId, 1)
                        if (isGroup) reportDeliveredInGroup(document) else reportDelivered(document)
                    }
                }
                mine -> {
                    // Our own message: the receiver's receipts move it to DELIVERED / READ.
                    if (change.type == DocumentChange.Type.MODIFIED) messages.setBody(existing.id, document.getString("body").orEmpty())
                    val next = MessageStatusRules.advance(parseStatus(existing.status), statusOf(document))
                    if (next.name != existing.status) messages.setStatus(existing.id, next.name)
                }
                change.type == DocumentChange.Type.MODIFIED -> {
                    // Their message was edited.
                    messages.setBody(existing.id, document.getString("body").orEmpty())
                }
            }
        }
    }

    private fun receiptStatus(document: DocumentSnapshot): MessageStatus =
        MessageStatusRules.fromReceipts(
            deliveredAt = document.getLong(MessageSender.DELIVERED_AT),
            readAt = document.getLong(MessageSender.READ_AT)
        )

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
    }
}
