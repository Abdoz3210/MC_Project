package com.lafamilia.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Objects: each function is one SQL statement. Room generates the code.
 * Functions returning Flow re-emit automatically whenever the table changes,
 * which is how the UI updates itself without any manual refresh.
 */
@Dao
interface ConversationDao {

    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observe(id: String): Flow<ConversationEntity?>

    @Query("UPDATE conversations SET title = :title WHERE id = :id")
    suspend fun setTitle(id: String, title: String)

    @Query("UPDATE conversations SET description = :description WHERE id = :id")
    suspend fun setDescription(id: String, description: String)

    @Query("UPDATE conversations SET onlyAdminsEdit = :enabled WHERE id = :id")
    suspend fun setOnlyAdminsEdit(id: String, enabled: Boolean)

    @Query("UPDATE conversations SET onlyAdminsSend = :enabled WHERE id = :id")
    suspend fun setOnlyAdminsSend(id: String, enabled: Boolean)

    @Query("SELECT isGroup FROM conversations WHERE id = :id")
    fun observeIsGroup(id: String): Flow<Boolean?>

    @Query("SELECT title FROM conversations WHERE id = :id")
    fun observeTitle(id: String): Flow<String?>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun get(id: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ConversationEntity)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE conversations SET unreadCount = unreadCount + :amount WHERE id = :id")
    suspend fun addUnread(id: String, amount: Int)

    @Query("UPDATE conversations SET lastMessageText = :text, lastMessageAt = :at, lastMessageKind = :kind WHERE id = :id")
    suspend fun updateLast(id: String, text: String, at: Long, kind: String = "TEXT")

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE conversations SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE conversations SET muted = :muted WHERE id = :id")
    suspend fun setMuted(id: String, muted: Boolean)

    @Query("UPDATE conversations SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)
}

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observe(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun get(id: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MessageEntity)

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun setStatus(id: String, status: String)

    /** Marks a message SENT only if it was still waiting, so a faster DELIVERED/READ is not overwritten. */
    @Query("UPDATE messages SET status = 'SENT' WHERE id = :id AND status IN ('QUEUED', 'SENDING')")
    suspend fun markSentIfPending(id: String)

    /** Messages from the other person that this phone has not yet reported as read. */
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND senderId != :me AND status != 'READ' AND event IS NULL")
    suspend fun unreadIncoming(conversationId: String, me: String): List<MessageEntity>

    @Query("UPDATE messages SET body = :body WHERE id = :id")
    suspend fun setBody(id: String, body: String)

    /** Where a downloaded or recorded photo / voice note is kept on this phone. */
    @Query("UPDATE messages SET localPath = :path WHERE id = :id")
    suspend fun setLocalPath(id: String, path: String)

    /** New text plus the time it was changed, so the bubble can say "edited". */
    @Query("UPDATE messages SET body = :body, editedAt = :editedAt WHERE id = :id")
    suspend fun setEdited(id: String, body: String, editedAt: Long?)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteForConversation(conversationId: String)
}

@Dao
interface MemberDao {

    @Query("SELECT * FROM members WHERE conversationId = :conversationId ORDER BY position")
    fun observe(conversationId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE conversationId = :conversationId")
    suspend fun forConversation(conversationId: String): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<MemberEntity>)

    @Query("DELETE FROM members WHERE conversationId = :conversationId AND userId = :userId")
    suspend fun remove(conversationId: String, userId: String)

    @Query("UPDATE members SET isAdmin = :admin WHERE conversationId = :conversationId AND userId = :userId")
    suspend fun setAdmin(conversationId: String, userId: String, admin: Boolean)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM members WHERE conversationId = :conversationId")
    suspend fun nextPosition(conversationId: String): Int

    @Query("DELETE FROM members WHERE conversationId = :conversationId")
    suspend fun deleteForConversation(conversationId: String)

    /** The member list from the server replaces the old one (people can leave a group). */
    @Transaction
    suspend fun replace(conversationId: String, members: List<MemberEntity>) {
        deleteForConversation(conversationId)
        insertAll(members)
    }
}
