package com.lafamilia.app.agent

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.MessageKind

/** Tone presets for the composer's AI rewrite button. */
enum class ToneOption(val instruction: String) {
    WARMER("Rewrite this message in a warmer, friendlier, affectionate family tone."),
    FORMAL("Rewrite this message in a polite, clear, formal tone."),
    SHORTER("Rewrite this message to be much shorter and more concise while keeping the same meaning.")
}

/** Minimal interface for multimodal audio transcription (real Gemini in app, fake in unit tests). */
fun interface AudioTranscriber {
    suspend fun transcribe(audioBytes: ByteArray, mimeType: String): String
}

/** Gemini-backed audio transcriber via Firebase AI Logic (no API key in APK). */
class FirebaseAudioTranscriber(private val modelName: String = "gemini-2.5-flash") : AudioTranscriber {
    override suspend fun transcribe(audioBytes: ByteArray, mimeType: String): String {
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(modelName = modelName)
        val prompt = content {
            inlineData(audioBytes, mimeType)
            text(
                "Transcribe this voice note in its original language (Arabic or English). " +
                    "If it is longer than two sentences, also add a 1-line summary prefixed with 'Summary: '."
            )
        }
        return model.generateContent(prompt).text.orEmpty().trim()
    }
}

/**
 * Helper methods backed by [LlmClient] for chat summaries, translation,
 * draft tone rewriting, semantic message search, and voice transcription.
 */
class ChatAiTools(
    private val llm: LlmClient,
    private val transcriber: AudioTranscriber = FirebaseAudioTranscriber()
) {

    /** Summarizes recent messages into 3 concise bullets in Arabic or English. */
    suspend fun catchMeUp(messages: List<Message>, currentUserId: String, preferArabic: Boolean = false): String {
        val textMessages = messages.filter { it.event == null && it.body.isNotBlank() }.takeLast(60)
        if (textMessages.isEmpty()) return ""
        val transcript = textMessages.joinToString("\n") { msg ->
            val who = when {
                msg.senderId == currentUserId -> "Me"
                msg.senderName.isNotBlank() -> msg.senderName
                else -> "Member"
            }
            "$who: ${msg.body}"
        }
        val lang = if (preferArabic || looksArabic(transcript)) "Arabic" else "English"
        val prompt = "You summarize family chat messages concisely in $lang. " +
            "Return exactly 3 short bullet points capturing the key updates, decisions, or questions."
        val session = llm.newSession(prompt, emptyList())
        return when (val turn = session.send("Summarize these messages:\n$transcript")) {
            is LlmTurn.Answer -> turn.text.trim()
            is LlmTurn.ToolCalls -> ""
        }
    }

    /** Translates Arabic -> English or English -> Arabic, returning only the translated text. */
    suspend fun translate(text: String): String {
        val clean = text.trim()
        if (clean.isEmpty()) return ""
        val targetLang = if (looksArabic(clean)) "English" else "Arabic"
        val systemPrompt = "You are a translator. Translate the user's message into natural $targetLang. " +
            "Return ONLY the translated text with no extra commentary."
        val session = llm.newSession(systemPrompt, emptyList())
        return when (val turn = session.send(clean)) {
            is LlmTurn.Answer -> turn.text.trim()
            is LlmTurn.ToolCalls -> ""
        }
    }

    /** Rewrites a draft message in the requested tone, keeping the original language. */
    suspend fun rewrite(draft: String, tone: ToneOption): String {
        val clean = draft.trim()
        if (clean.isEmpty()) return ""
        val systemPrompt = "${tone.instruction} Keep the exact same language (Arabic or English) as the input. " +
            "Return ONLY the rewritten message."
        val session = llm.newSession(systemPrompt, emptyList())
        return when (val turn = session.send(clean)) {
            is LlmTurn.Answer -> turn.text.trim().ifEmpty { clean }
            is LlmTurn.ToolCalls -> clean
        }
    }

    /**
     * Semantic search over conversation messages: returns matching message IDs ranked by relevance.
     * Falls back to case-insensitive local substring match if the model returns no valid IDs.
     */
    suspend fun semanticSearch(query: String, messages: List<Message>, currentUserId: String): Set<String> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return emptySet()
        val searchable = messages.filter { it.event == null && it.body.isNotBlank() }.takeLast(80)
        if (searchable.isEmpty()) return emptySet()

        val validIds = searchable.map { it.id }.toSet()
        val corpus = searchable.joinToString("\n") { msg ->
            val who = if (msg.senderId == currentUserId) "Me" else msg.senderName.ifBlank { "Member" }
            "[${msg.id}] $who: ${msg.body}"
        }
        val systemPrompt = "You perform semantic search on chat messages. " +
            "Given a user query (in English or Arabic) and a list of messages formatted as [id] sender: text, " +
            "return ONLY the matching message IDs separated by commas (e.g. m1, m4), or NONE if nothing matches."
        val session = llm.newSession(systemPrompt, emptyList())
        val raw = when (val turn = session.send("Query: $cleanQuery\n\nMessages:\n$corpus")) {
            is LlmTurn.Answer -> turn.text
            is LlmTurn.ToolCalls -> ""
        }
        val aiMatches = parseIds(raw, validIds)
        if (aiMatches.isNotEmpty()) return aiMatches
        // Graceful fallback if query is a literal word
        return searchable.filter { it.body.contains(cleanQuery, ignoreCase = true) }.map { it.id }.toSet()
    }

    /** Transcribes a voice note's audio bytes using Gemini multimodal input. */
    suspend fun transcribeVoice(audioBytes: ByteArray, mimeType: String = "audio/mp4"): String {
        if (audioBytes.isEmpty()) return ""
        return transcriber.transcribe(audioBytes, mimeType).trim()
    }

    companion object {
        /** True when the text contains Arabic script characters. */
        fun looksArabic(text: String): Boolean = text.any { ch -> ch in '\u0600'..'\u06FF' }

        /** Extracts valid message IDs from a comma/whitespace-separated LLM response. */
        fun parseIds(raw: String, validIds: Set<String>): Set<String> {
            if (raw.isBlank() || raw.trim().equals("NONE", ignoreCase = true)) return emptySet()
            return raw.split(',', '\n', ' ', '[', ']')
                .map { it.trim() }
                .filter { it in validIds }
                .toSet()
        }

        /** Quick emoji reactions available on every message. */
        val QUICK_REACTIONS = listOf("❤️", "😂", "👍", "😮", "😢", "🙏")

        /** Helper to identify photo messages for the Family Album. */
        fun albumPhotos(messages: List<Message>): List<Message> =
            messages.filter { it.kind == MessageKind.PHOTO && it.event == null }.sortedByDescending { it.createdAt }
    }
}
