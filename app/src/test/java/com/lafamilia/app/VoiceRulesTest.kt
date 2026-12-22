package com.lafamilia.app

import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.domain.MediaInfo
import com.lafamilia.app.domain.MessageKind
import com.lafamilia.app.domain.VoiceRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Voice note sums, and that photos and voice notes reach the chat like any message. */
class VoiceRulesTest {

    @Test
    fun waveformHasTheRightNumberOfBarsAndTheLoudestIsFull() {
        val bars = VoiceRules.waveform(listOf(0, 100, 2000, 400, 8000, 300, 50, 10), bars = 4)
        assertEquals(4, bars.size)
        assertEquals(100, bars.max())
        assertTrue(bars.all { it in 6..100 })
    }

    @Test
    fun silenceStillShowsSmallBars() {
        assertEquals(List(5) { 6 }, VoiceRules.waveform(listOf(0, 0, 0), bars = 5))
        assertEquals(List(5) { 6 }, VoiceRules.waveform(emptyList(), bars = 5))
    }

    @Test
    fun aQuietRoomKeepsShortBars() {
        val bars = VoiceRules.waveform(listOf(300, 500, 400, 600), bars = 4)
        assertTrue(bars.all { it <= 10 })
    }

    @Test
    fun fewerSamplesThanBarsDoesNotCrash() {
        assertEquals(40, VoiceRules.waveform(listOf(10, 500)).size)
    }

    @Test
    fun timerReadsLikeAClock() {
        assertEquals("0:07", VoiceRules.clock(7_400))
        assertEquals("2:00", VoiceRules.clock(VoiceRules.MAX_MS))
    }

    @Test
    fun aPhotoShowsInTheChatAndAsTheLastMessage() = runTest {
        val repo = InMemoryChatRepository()
        val chat = repo.observeConversations().first().first().id
        repo.sendMedia(chat, MessageKind.PHOTO, ByteArray(10), MediaInfo("", width = 4, height = 3), caption = "Look")
        val last = repo.observeMessages(chat).first().last()
        assertEquals(MessageKind.PHOTO, last.kind)
        assertEquals("Look", last.body)
        assertEquals(MessageKind.PHOTO, repo.observeConversations().first().first { it.id == chat }.lastMessageKind)
    }
}
