package com.lafamilia.app

import com.lafamilia.app.agent.AgentTool
import com.lafamilia.app.agent.AudioTranscriber
import com.lafamilia.app.agent.ChatAiTools
import com.lafamilia.app.agent.LlmClient
import com.lafamilia.app.agent.LlmSession
import com.lafamilia.app.agent.LlmTurn
import com.lafamilia.app.agent.ToneOption
import com.lafamilia.app.agent.ToolResult
import com.lafamilia.app.domain.MediaInfo
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.MessageKind
import com.lafamilia.app.domain.MessageStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAiLlm(private val reply: (systemPrompt: String, userText: String) -> String) : LlmClient {
    var lastSystemPrompt: String = ""
    override fun newSession(systemPrompt: String, tools: List<AgentTool>): LlmSession {
        lastSystemPrompt = systemPrompt
        return object : LlmSession {
            override suspend fun send(userText: String) = LlmTurn.Answer(reply(systemPrompt, userText))
            override suspend fun sendToolResults(results: List<ToolResult>) = LlmTurn.Answer("")
        }
    }
}

class ChatAiToolsTest {

    private fun msg(id: String, body: String, kind: MessageKind = MessageKind.TEXT, at: Long = 1L) = Message(
        id = id,
        conversationId = "c1",
        senderId = "u1",
        senderName = "Mona",
        body = body,
        status = MessageStatus.SENT,
        createdAt = at,
        kind = kind,
        media = if (kind == MessageKind.PHOTO) MediaInfo("media-$id") else null
    )

    @Test
    fun catchMeUp_requestsArabicSummaryForArabicMessages() = runTest {
        val llm = FakeAiLlm { _, _ -> "• العشا الساعة 8\n• ماما جابت الحلو\n• الكل موافق" }
        val tools = ChatAiTools(llm)
        val result = tools.catchMeUp(listOf(msg("m1", "ميعاد العشا الساعة 8")), currentUserId = "me")
        assertTrue(llm.lastSystemPrompt.contains("Arabic"))
        assertTrue(result.contains("العشا"))
    }

    @Test
    fun translate_detectsDirectionArabicToEnglishAndViceVersa() = runTest {
        val llm = FakeAiLlm { sys, _ -> if (sys.contains("English")) "Hello family" else "أهلاً بالعيلة" }
        val tools = ChatAiTools(llm)

        assertEquals("Hello family", tools.translate("أهلاً بالعيلة"))
        assertTrue(llm.lastSystemPrompt.contains("English"))

        assertEquals("أهلاً بالعيلة", tools.translate("Hello family"))
        assertTrue(llm.lastSystemPrompt.contains("Arabic"))
    }

    @Test
    fun rewrite_passesSelectedToneInstruction() = runTest {
        val llm = FakeAiLlm { _, _ -> "Hey love, see you soon!" }
        val tools = ChatAiTools(llm)

        val rewritten = tools.rewrite("See you soon", ToneOption.WARMER)
        assertEquals("Hey love, see you soon!", rewritten)
        assertTrue(llm.lastSystemPrompt.contains("warmer", ignoreCase = true))
    }

    @Test
    fun semanticSearch_parsesValidIdsAndFallsBackToSubstring() = runTest {
        val messages = listOf(
            msg("m1", "Let's try that Italian restaurant near the Nile"),
            msg("m2", "I'll bring dessert")
        )
        val aiTools = ChatAiTools(FakeAiLlm { _, _ -> "m1, unknown_id" })
        assertEquals(setOf("m1"), aiTools.semanticSearch("place to eat", messages, "me"))

        // Fallback when model returns NONE
        val fallbackTools = ChatAiTools(FakeAiLlm { _, _ -> "NONE" })
        assertEquals(setOf("m2"), fallbackTools.semanticSearch("dessert", messages, "me"))
    }

    @Test
    fun transcribeVoice_returnsTranscriberOutput() = runTest {
        val tools = ChatAiTools(
            llm = FakeAiLlm { _, _ -> "" },
            transcriber = AudioTranscriber { _, mime -> "Transcribed ($mime): On my way!" }
        )
        assertEquals("Transcribed (audio/mp4): On my way!", tools.transcribeVoice(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun albumPhotos_returnsOnlyPhotosSortedNewestFirst() {
        val photos = ChatAiTools.albumPhotos(
            listOf(
                msg("m1", "hi", MessageKind.TEXT, at = 10L),
                msg("m2", "older photo", MessageKind.PHOTO, at = 20L),
                msg("m3", "newer photo", MessageKind.PHOTO, at = 50L)
            )
        )
        assertEquals(listOf("m3", "m2"), photos.map { it.id })
        assertFalse(ChatAiTools.looksArabic("Hello"))
        assertTrue(ChatAiTools.looksArabic("مرحبا"))
    }
}
