package com.lafamilia.app.data.local

import android.content.SharedPreferences
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Quoted message metadata shown inside a reply bubble. */
@Serializable
data class ReplyReference(
    val messageId: String,
    val senderName: String,
    val snippet: String
)

/** Per-message extras: emoji reactions (userId -> emoji) and optional reply quote. */
@Serializable
data class MessageExtras(
    val reactions: Map<String, String> = emptyMap(),
    val replyTo: ReplyReference? = null
)

/**
 * Offline-first store for message reactions and reply quotes.
 * Persists locally in SharedPreferences and syncs live via Firestore when attached.
 */
class MessageExtrasStore(
    private val prefs: SharedPreferences? = null,
    private val firestore: FirebaseFirestore? = null
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val _all = MutableStateFlow<Map<String, MessageExtras>>(loadInitial())
    val all: StateFlow<Map<String, MessageExtras>> = _all.asStateFlow()

    /** Subscribes to live reaction & reply updates for [conversationId]. */
    fun observeRemote(conversationId: String): (() -> Unit)? {
        val db = firestore ?: return null
        val reg: ListenerRegistration = db.collection("conversations")
            .document(conversationId)
            .collection("extras")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                val incoming = mutableMapOf<String, MessageExtras>()
                for (doc in snapshot.documents) {
                    val rawReactions = (doc.get("reactions") as? Map<*, *>)
                        ?.mapNotNull { (k, v) ->
                            val key = k as? String
                            val value = v as? String
                            if (key != null && value != null) key to value else null
                        }?.toMap().orEmpty()
                    val replyId = doc.getString("replyMessageId")
                    val reply = if (!replyId.isNullOrBlank()) {
                        ReplyReference(
                            messageId = replyId,
                            senderName = doc.getString("replySenderName").orEmpty(),
                            snippet = doc.getString("replySnippet").orEmpty()
                        )
                    } else null
                    incoming[doc.id] = MessageExtras(reactions = rawReactions, replyTo = reply)
                }
                if (incoming.isNotEmpty()) {
                    _all.update { current -> current + incoming }
                    persist()
                }
            }
        return { reg.remove() }
    }

    /** Toggles [emoji] for [userId] on [messageId]. Tapping the same emoji removes it. */
    fun toggleReaction(messageId: String, userId: String, emoji: String, conversationId: String? = null) {
        var updatedMap: Map<String, String> = emptyMap()
        _all.update { current ->
            val existing = current[messageId] ?: MessageExtras()
            val updatedReactions = existing.reactions.toMutableMap()
            if (updatedReactions[userId] == emoji) updatedReactions.remove(userId)
            else updatedReactions[userId] = emoji
            updatedMap = updatedReactions.toMap()
            current + (messageId to existing.copy(reactions = updatedMap))
        }
        persist()
        if (!conversationId.isNullOrBlank()) {
            firestore?.collection("conversations")
                ?.document(conversationId)
                ?.collection("extras")
                ?.document(messageId)
                ?.set(mapOf("reactions" to updatedMap), SetOptions.merge())
        }
    }

    /** Associates a sent [messageId] with the [replyTo] message it replied to. */
    fun setReply(messageId: String, replyTo: ReplyReference, conversationId: String? = null) {
        _all.update { current ->
            val existing = current[messageId] ?: MessageExtras()
            current + (messageId to existing.copy(replyTo = replyTo))
        }
        persist()
        if (!conversationId.isNullOrBlank()) {
            firestore?.collection("conversations")
                ?.document(conversationId)
                ?.collection("extras")
                ?.document(messageId)
                ?.set(
                    mapOf(
                        "replyMessageId" to replyTo.messageId,
                        "replySenderName" to replyTo.senderName,
                        "replySnippet" to replyTo.snippet
                    ),
                    SetOptions.merge()
                )
        }
    }

    /** Returns grouped reaction counts (emoji -> count) for displaying pills under a bubble. */
    fun reactionCounts(messageId: String): List<Pair<String, Int>> {
        val reactions = _all.value[messageId]?.reactions.orEmpty()
        return reactions.values.groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    private fun loadInitial(): Map<String, MessageExtras> {
        val raw = prefs?.getString(KEY_EXTRAS, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, MessageExtras>>(raw) }.getOrDefault(emptyMap())
    }

    private fun persist() {
        prefs?.edit()?.putString(KEY_EXTRAS, json.encodeToString(_all.value))?.apply()
    }

    companion object {
        private const val KEY_EXTRAS = "message_extras_v1"
    }
}
