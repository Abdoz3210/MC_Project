package com.lafamilia.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One row per conversation in the local database. */
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val lastMessageText: String,
    val lastMessageAt: Long,
    val unreadCount: Int,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
    @ColumnInfo(defaultValue = "0") val muted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isGroup: Boolean = false,
    // Group details (database version 4).
    @ColumnInfo(defaultValue = "") val description: String = "",
    @ColumnInfo(defaultValue = "") val createdBy: String = "",
    @ColumnInfo(defaultValue = "0") val createdAt: Long = 0L,
    @ColumnInfo(defaultValue = "0") val onlyAdminsEdit: Boolean = false,
    @ColumnInfo(defaultValue = "0") val onlyAdminsSend: Boolean = false
)

/** One row per message. [status] stores a MessageStatus name, e.g. "QUEUED". */
@Entity(tableName = "messages", indices = [Index("conversationId")])
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val body: String,
    val status: String,
    val createdAt: Long,
    /** A group notice, stored with GroupEventCodec; null for a normal message (version 4). */
    val event: String? = null
)

/** Who is in a conversation, with the name shown on their messages in a group (database version 3). */
@Entity(tableName = "members", primaryKeys = ["conversationId", "userId"])
data class MemberEntity(
    val conversationId: String,
    val userId: String,
    val name: String,
    @ColumnInfo(defaultValue = "0") val isAdmin: Boolean = false,
    /** Order in the server's member list, so "who joined first" is kept. */
    @ColumnInfo(defaultValue = "0") val position: Int = 0
)
