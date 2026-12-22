package com.lafamilia.app

import com.lafamilia.app.data.local.ConversationEntity
import com.lafamilia.app.data.local.MessageEntity
import com.lafamilia.app.data.local.parseStatus
import com.lafamilia.app.data.local.toDomain
import com.lafamilia.app.data.local.toEntity
import com.lafamilia.app.data.local.WaveformCodec
import com.lafamilia.app.domain.MediaInfo
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.MessageKind
import com.lafamilia.app.domain.MessageStatus
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Test

class MappersTest {

    @Test
    fun messageSurvivesRoundTrip() {
        val message = Message("m1", "c1", "u1", "hello", MessageStatus.QUEUED, 42L)
        assertEquals(message, message.toEntity().toDomain())
    }

    @Test
    fun editedMessageKeepsItsEditTime() {
        val message = Message("m1", "c1", "u1", "hello again", MessageStatus.SENT, 42L, editedAt = 99L)
        assertEquals(99L, message.toEntity().toDomain().editedAt)
    }

    @Test
    fun messageThatWasNeverEditedHasNoEditTime() {
        assertNull(Message("m1", "c1", "u1", "hi", MessageStatus.SENT, 42L).toEntity().toDomain().editedAt)
    }

    @Test
    fun voiceNoteSurvivesRoundTrip() {
        val voice = Message(
            "m2", "c1", "u1", "", MessageStatus.SENT, 50L,
            kind = MessageKind.VOICE,
            media = MediaInfo("v1", durationMs = 24_000, waveform = listOf(10, 60, 100, 5), localPath = "/x/v1.m4a")
        )
        assertEquals(voice, voice.toEntity().toDomain())
    }

    @Test
    fun waveformSkipsBadNumbersAndKeepsBarsInRange() {
        assertEquals(listOf(10, 100, 0), WaveformCodec.decode("10, oops, 250, -3"))
        assertEquals(emptyList<Int>(), WaveformCodec.decode(""))
    }

    @Test
    fun unknownStatusFallsBackToSent() {
        assertEquals(MessageStatus.SENT, parseStatus("SOMETHING_NEW"))
    }

    @Test
    fun everyStatusCanBeParsedBack() {
        MessageStatus.entries.forEach { assertEquals(it, parseStatus(it.name)) }
    }

    @Test
    fun conversationEntityMapsAllFields() {
        val entity = ConversationEntity("c1", "Mom", "hi", 10L, 3)
        val model = entity.toDomain()
        assertEquals("Mom", model.title)
        assertEquals(3, model.unreadCount)
        assertEquals(false, model.isPinned)
    }

    @Test
    fun conversationEntityMapsPinMuteArchive() {
        val model = ConversationEntity("c1", "Mom", "hi", 10L, 0, pinned = true, muted = true, archived = true).toDomain()
        assertEquals(true, model.isPinned)
        assertEquals(true, model.isMuted)
        assertEquals(true, model.isArchived)
    }

    @Test
    fun entityKeepsStatusAsText() {
        val entity: MessageEntity = Message("m", "c", "u", "b", MessageStatus.FAILED, 1L).toEntity()
        assertEquals("FAILED", entity.status)
    }
}
