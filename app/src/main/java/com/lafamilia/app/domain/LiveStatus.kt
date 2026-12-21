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

    /** true while the other member is typing in this conversation. */
    fun observeOtherTyping(conversationId: String): Flow<Boolean>

    /** Called on key presses; the implementation decides how often to tell the server. */
    fun onTyping(conversationId: String)

    /** Message sent, text cleared or screen closed. */
    fun stopTyping(conversationId: String)

    /** App came to the front (true) or went to the background (false). */
    fun setInForeground(foreground: Boolean)
}

/** Used before the app is set up and in tests: nobody is ever online or typing. */
object NoLiveStatus : LiveStatus {
    override fun observeOtherPresence(conversationId: String): Flow<Presence?> = flowOf(null)
    override fun observeOtherTyping(conversationId: String): Flow<Boolean> = flowOf(false)
    override fun onTyping(conversationId: String) = Unit
    override fun stopTyping(conversationId: String) = Unit
    override fun setInForeground(foreground: Boolean) = Unit
}
