package com.lafamilia.app.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.lafamilia.app.domain.BoardEntry
import com.lafamilia.app.domain.BoardFeed
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Reads board/{id}, the collection the La Familia Board app writes. Read only: items are
 * added and ticked off in the board app. The security rules only return items the user is
 * a member of, so the query asks for exactly those.
 */
class FirestoreBoardFeed(
    private val firestore: FirebaseFirestore,
    private val currentUserId: () -> String
) : BoardFeed {

    override fun observe(): Flow<List<BoardEntry>> = callbackFlow {
        val uid = currentUserId()
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val registration = firestore.collection(BOARD)
            .whereArrayContains(MEMBERS, uid)
            .addSnapshotListener { snapshot, error ->
                // A failed read just leaves the fridge empty; the chats are what matters here.
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(snapshot.documents.mapNotNull(::toEntry))
            }
        awaitClose { registration.remove() }
    }

    private fun toEntry(doc: DocumentSnapshot): BoardEntry? {
        val kind = when (doc.getString("kind")) {
            "shopping" -> BoardEntry.Kind.SHOPPING
            "event" -> BoardEntry.Kind.EVENT
            "note" -> BoardEntry.Kind.NOTE
            else -> return null
        }
        return BoardEntry(
            id = doc.id,
            kind = kind,
            text = doc.getString("text").orEmpty(),
            done = doc.getBoolean("done") ?: false,
            createdAt = doc.getLong("createdAt") ?: 0,
            createdByName = doc.getString("createdByName").orEmpty(),
            eventAt = doc.getLong("eventAt")
        )
    }

    private companion object {
        const val BOARD = "board"
        const val MEMBERS = "members"
    }
}
