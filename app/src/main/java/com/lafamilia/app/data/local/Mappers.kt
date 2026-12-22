package com.lafamilia.app.data.local

import com.lafamilia.app.domain.Conversation
import com.lafamilia.app.domain.GroupEventCodec
import com.lafamilia.app.domain.MediaInfo
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.MessageKind
import com.lafamilia.app.domain.MessageStatus

/** Converts between database rows (entities) and the plain models the UI uses. */

fun ConversationEntity.toDomain() = Conversation(
    id = id,
    title = title,
    lastMessageText = lastMessageText,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    isPinned = pinned,
    isMuted = muted,
    isArchived = archived,
    isGroup = isGroup,
    lastMessageKind = MessageKind.entries.firstOrNull { it.name == lastMessageKind } ?: MessageKind.TEXT
)

fun MessageEntity.toDomain() = Message(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    body = body,
    status = parseStatus(status),
    createdAt = createdAt,
    event = GroupEventCodec.decode(event),
    editedAt = editedAt,
    kind = MessageKind.entries.firstOrNull { it.name == kind } ?: MessageKind.TEXT,
    media = mediaId?.let {
        MediaInfo(
            mediaId = it,
            durationMs = mediaDurationMs,
            width = mediaWidth,
            height = mediaHeight,
            waveform = WaveformCodec.decode(waveform),
            localPath = localPath
        )
    }
)

fun Message.toEntity() = MessageEntity(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    body = body,
    status = status.name,
    createdAt = createdAt,
    event = event?.let(GroupEventCodec::encode),
    editedAt = editedAt,
    kind = kind.name,
    mediaId = media?.mediaId,
    mediaDurationMs = media?.durationMs ?: 0,
    mediaWidth = media?.width ?: 0,
    mediaHeight = media?.height ?: 0,
    waveform = WaveformCodec.encode(media?.waveform.orEmpty()),
    localPath = media?.localPath
)

/** Waveform bars stored as "12,40,77". Anything that is not a number is skipped. */
object WaveformCodec {
    fun encode(bars: List<Int>): String = bars.joinToString(",")
    fun decode(text: String): List<Int> =
        if (text.isBlank()) emptyList() else text.split(',').mapNotNull { it.trim().toIntOrNull()?.coerceIn(0, 100) }
}

/** Unknown text (for example from a future app version) falls back to SENT instead of crashing. */
fun parseStatus(name: String): MessageStatus =
    MessageStatus.entries.firstOrNull { it.name == name } ?: MessageStatus.SENT
