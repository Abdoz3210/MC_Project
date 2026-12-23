package com.lafamilia.app.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Short-lived "who is here" information (issue #60): the other person's presence dot and
 * "typing...". Kept apart from ChatRepository because it is never saved in Room; it only makes
 * sense while online.
 */
interface LiveStatus {

    /** Presence of the other member of a one-to-one chat. null while unknown (no dot is drawn). */
    fun observeOtherPresence(conversationId: String): Flow<Presence?>

    /** Who else is typing or recording a voice note in this conversation, newest first. */
    fun observeActivity(conversationId: String): Flow<List<MemberActivity>>

    /** Called on key presses; the implementation decides how often to tell the server. */
    fun onTyping(conversationId: String)

    /** Message sent, text cleared or screen closed. */
    fun stopTyping(conversationId: String)

    /** Holding the mic button (true) or letting go / cancelling (false). */
    fun setRecording(conversationId: String, recording: Boolean)

    /** App came to the front (true) or went to the background (false). */
    fun setInForeground(foreground: Boolean)
}

/** Used before the app is set up and in tests: nobody is ever online or typing. */
object NoLiveStatus : LiveStatus {
    override fun observeOtherPresence(conversationId: String): Flow<Presence?> = flowOf(null)
    override fun observeActivity(conversationId: String): Flow<List<MemberActivity>> = flowOf(emptyList())
    override fun onTyping(conversationId: String) = Unit
    override fun stopTyping(conversationId: String) = Unit
    override fun setRecording(conversationId: String, recording: Boolean) = Unit
    override fun setInForeground(foreground: Boolean) = Unit
}

enum class ActivityKind { TYPING, RECORDING }

/** One other member who is typing or recording right now. [name] comes from the conversation. */
data class MemberActivity(val userId: String, val name: String, val kind: ActivityKind)

/** How the timestamps on the conversation become "Sara is typing", kept pure so it can be tested. */
object ActivityRules {

    /** Recording is refreshed this often while the mic is held, so it never fades out mid-note. */
    const val RECORDING_REFRESH_MS = 3_000L

    /**
     * Everyone except [me] whose last "typing" or "recording" time is recent. Someone who is
     * recording is not also listed as typing. Newest first.
     */
    fun active(
        typing: Map<String, Long>,
        recording: Map<String, Long>,
        names: Map<String, String>,
        me: String,
        now: Long
    ): List<MemberActivity> {
        val fresh = { at: Long -> PresenceRules.isTyping(at, now) }
        val recorders = recording.filter { (id, at) -> id != me && fresh(at) }
        val typers = typing.filter { (id, at) -> id != me && id !in recorders && fresh(at) }
        return (recorders.map { Triple(it.key, it.value, ActivityKind.RECORDING) } +
            typers.map { Triple(it.key, it.value, ActivityKind.TYPING) })
            .sortedByDescending { it.second }
            .map { (id, _, kind) -> MemberActivity(id, names[id].orEmpty(), kind) }
    }

    /**
     * What the header should say: recording wins over typing (it is the rarer, more useful
     * thing to know). [names] are the people doing it, newest first.
     */
    fun summary(activity: List<MemberActivity>): ActivitySummary? {
        if (activity.isEmpty()) return null
        val kind = if (activity.any { it.kind == ActivityKind.RECORDING }) ActivityKind.RECORDING else ActivityKind.TYPING
        val people = activity.filter { it.kind == kind }.map { it.name.ifBlank { "?" } }
        return ActivitySummary(kind, people)
    }
}

data class ActivitySummary(val kind: ActivityKind, val names: List<String>)
