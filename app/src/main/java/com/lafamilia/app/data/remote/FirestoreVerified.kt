package com.lafamilia.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.lafamilia.app.data.local.AppDatabase
import com.lafamilia.app.domain.Contact
import com.lafamilia.app.domain.VerifiedMarks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.shareIn
import java.util.concurrent.ConcurrentHashMap

/** Reads `emailVerified` / `phoneVerified` from users/{uid}; one listener per person, shared. */
class FirestoreVerified(
    private val firestore: FirebaseFirestore,
    private val database: AppDatabase,
    private val currentUserId: () -> String,
    private val scope: CoroutineScope
) : VerifiedMarks {

    private val shared = ConcurrentHashMap<String, Flow<Boolean>>()

    override fun observe(userId: String): Flow<Boolean> = shared.getOrPut(userId) {
        callbackFlow {
            val registration = firestore.collection(USERS).document(userId).addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    trySend(Contact.isVerified(snapshot.getBoolean("emailVerified"), snapshot.getBoolean("phoneVerified")))
                }
            }
            awaitClose { registration.remove() }
        }
            .distinctUntilChanged()
            .shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeForConversation(conversationId: String): Flow<Boolean> =
        flow {
            val conversation = database.conversationDao().get(conversationId)
            val other = if (conversation?.isGroup == true) null
            else database.memberDao().forConversation(conversationId).firstOrNull { it.userId != currentUserId() }?.userId
            emit(other)
        }.flatMapLatest { other -> if (other == null) flowOf(false) else observe(other) }

    private companion object {
        const val USERS = "users"
    }
}
