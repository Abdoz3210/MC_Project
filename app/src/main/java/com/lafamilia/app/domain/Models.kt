package com.lafamilia.app.domain

/** Delivery state of a message. QUEUED and FAILED only exist on the sender's phone. */
enum class MessageStatus { QUEUED, SENDING, SENT, DELIVERED, READ, FAILED }

data class User(
    val id: String,
    val name: String,
    val username: String = "",
    val status: String = ""
)

data class Conversation(
    val id: String,
    val title: String,
    val lastMessageText: String,
    val lastMessageAt: Long,
    val unreadCount: Int,
    /** Per-user choices (issue #42): each member pins, mutes or archives a chat for themselves only. */
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isArchived: Boolean = false,
    /** A group has its own name and more than two members; a direct chat is titled with the other person. */
    val isGroup: Boolean = false,
    /** What the last message was: a photo or voice note shows a word instead of its (empty) text. */
    val lastMessageKind: MessageKind = MessageKind.TEXT
)

data class Message(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val body: String,
    val status: MessageStatus,
    val createdAt: Long,
    /** Filled in group chats only, so each bubble can show who wrote it. */
    val senderName: String = "",
    /** Set for group notices ("Abdo added Karim"); null for a normal message. */
    val event: GroupEvent? = null,
    /** When the sender last changed the text; null if never edited. */
    val editedAt: Long? = null,
    /** Text, photo or voice note. */
    val kind: MessageKind = MessageKind.TEXT,
    /** The photo or voice note, for those kinds. */
    val media: MediaInfo? = null
)

enum class MessageKind { TEXT, PHOTO, VOICE }

/**
 * A photo or voice note attached to a message. The bytes live in Firestore under
 * conversations/{id}/media/{mediaId}; [localPath] is the copy saved on this phone once loaded.
 */
data class MediaInfo(
    val mediaId: String,
    val durationMs: Long = 0,
    val width: Int = 0,
    val height: Int = 0,
    /** Voice notes: bar heights 0..100 for the waveform. */
    val waveform: List<Int> = emptyList(),
    val localPath: String? = null
)
