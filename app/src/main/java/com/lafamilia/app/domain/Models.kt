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
    val isGroup: Boolean = false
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
    val event: GroupEvent? = null
)
