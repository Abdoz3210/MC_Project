package com.lafamilia.app.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.lafamilia.app.domain.LiveStatus
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.domain.PresenceRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Presence and typing on Firestore (issue #60).
 *
 *  - users/{uid}: `presence` ("online" / "away") and `lastSeen` (ms). Written when the app comes
 *    to the front or goes to the background, plus a heartbeat every minute while it is open.
 *  - conversations/{id}: map `typing` of uid -> ms of the last key press; removed when done.
 *
 * Readers turn the timestamps into a state with PresenceRules, re-checking every few seconds so
 * an old "typing" or "online" fades out even if the other phone lost its connection.
 */
class FirestoreLiveStatus(
    private val firestore: FirebaseFirestore,
    private val currentUserId: () -> String,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis
) : LiveStatus {

    private var heartbeat: Job? = null
    private val lastTypingSent = mutableMapOf<String, Long>()

    override fun setInForeground(foreground: Boolean) {
        heartbeat?.cancel()
        if (foreground) {
            heartbeat = scope.launch {
                while (isActive) {
                    writePresence(PresenceRules.STATE_ONLINE)
                    delay(PresenceRules.HEARTBEAT_MS)
                }
            }
        } else {
            writePresence(PresenceRules.STATE_AWAY)
        }
    }

    private fun writePresence(state: String) {
        val uid = currentUserId()
        if (uid.isEmpty()) return
        firestore.collection(USERS).document(uid)
            .set(mapOf(PRESENCE to state, LAST_SEEN to clock()), SetOptions.merge())
    }

    override fun onTyping(conversationId: String) {
        val uid = currentUserId()
        if (uid.isEmpty()) return
        val now = clock()
        synchronized(lastTypingSent) {
            if (!PresenceRules.shouldSendTyping(lastTypingSent[conversationId], now)) return
            lastTypingSent[conversationId] = now
        }
        conversation(conversationId).update(FieldPath.of(TYPING, uid), now)
    }

    override fun stopTyping(conversationId: String) {
        val uid = currentUserId()
        val wasTyping = synchronized(lastTypingSent) { lastTypingSent.remove(conversationId) != null }
        if (uid.isEmpty() || !wasTyping) return
        conversation(conversationId).update(FieldPath.of(TYPING, uid), FieldValue.delete())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeOtherPresence(conversationId: String): Flow<Presence?> =
        documentFlow(conversation(conversationId).path)
            .map { otherMember(it) }
            .distinctUntilChanged()
            .flatMapLatest { otherId ->
                if (otherId == null) flowOf(null)
                else combine(documentFlow("$USERS/$otherId"), ticker(PRESENCE_RECHECK_MS)) { user, _ ->
                    PresenceRules.presence(user?.getString(PRESENCE), user?.getLong(LAST_SEEN), clock())
                }
            }
            .distinctUntilChanged()

    override fun observeOtherTyping(conversationId: String): Flow<Boolean> =
        combine(documentFlow(conversation(conversationId).path), ticker(TYPING_RECHECK_MS)) { doc, _ ->
            val me = currentUserId()
            val typing = doc?.get(TYPING) as? Map<*, *>
            val latest = typing?.filterKeys { it != me }?.values?.mapNotNull { (it as? Number)?.toLong() }?.maxOrNull()
            PresenceRules.isTyping(latest, clock())
        }.distinctUntilChanged()

    /** The other person of a one-to-one chat. Groups have no single dot, so null. */
    private fun otherMember(doc: DocumentSnapshot?): String? {
        if (doc?.getBoolean(FirestoreSync.IS_GROUP) == true) return null
        val me = currentUserId()
        return (doc?.get("members") as? List<*>)?.filterIsInstance<String>()?.firstOrNull { it != me }
    }

    private fun conversation(id: String) = firestore.collection(MessageSender.CONVERSATIONS).document(id)

    /** One Firestore document as a Flow; errors (e.g. offline, no permission) just mean "unknown". */
    private fun documentFlow(path: String): Flow<DocumentSnapshot?> = callbackFlow {
        val registration = firestore.document(path).addSnapshotListener { snapshot, error ->
            trySend(if (error != null) null else snapshot)
        }
        awaitClose { registration.remove() }
    }

    private fun ticker(periodMs: Long): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(periodMs)
        }
    }

    private companion object {
        const val USERS = "users"
        const val PRESENCE = "presence"
        const val LAST_SEEN = "lastSeen"
        const val TYPING = "typing"
        const val TYPING_RECHECK_MS = 1_000L
        const val PRESENCE_RECHECK_MS = 30_000L
    }
}
