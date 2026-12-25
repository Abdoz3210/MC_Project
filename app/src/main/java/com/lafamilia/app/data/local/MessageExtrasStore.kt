package com.lafamilia.app.data.local

import android.content.SharedPreferences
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
 * Lightweight persisted store for message reactions and reply quotes.
 * Kept separate from Firestore/Room schema so existing team sync and tests remain 100% intact.
 */
class MessageExtrasStore(private val prefs: SharedPreferences? = null) {

    private val json = Json { ignoreUnknownKeys = true }
    private val _all = MutableStateFlow<Map<String, MessageExtras>>(loadInitial())
    val all: StateFlow<Map<String, MessageExtras>> = _all.asStateFlow()

    /** Toggles [emoji] for [userId] on [messageId]. Tapping the same emoji removes it. */
    fun toggleReaction(messageId: String, userId: String, emoji: String) {
        _all.update { current ->
            val existing = current[messageId] ?: MessageExtras()
            val updatedReactions = existing.reactions.toMutableMap()
            if (updatedReactions[userId] == emoji) updatedReactions.remove(userId)
            else updatedReactions[userId] = emoji
            current + (messageId to existing.copy(reactions = updatedReactions))
        }
        persist()
    }

    /** Associates a sent [messageId] with the [replyTo] message it replied to. */
    fun setReply(messageId: String, replyTo: ReplyReference) {
        _all.update { current ->
            val existing = current[messageId] ?: MessageExtras()
            current + (messageId to existing.copy(replyTo = replyTo))
        }
        persist()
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
