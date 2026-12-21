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
    @ColumnInfo(defaultValue = "0") val isGroup: Boolean = false
)

/** One row per message. [status] stores a MessageStatus name, e.g. "QUEUED". */
@Entity(tableName = "messages", indices = [Index("conversationId")])
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val body: String,
    val status: String,
    val createdAt: Long
)

/** Who is in a conversation, with the name shown on their messages in a group (database version 3). */
@Entity(tableName = "members", primaryKeys = ["conversationId", "userId"])
data class MemberEntity(
    val conversationId: String,
    val userId: String,
    val name: String
)
