package com.lafamilia.app.domain

/** What the dot next to a person shows (issue #60). */
enum class Presence { ONLINE, AWAY, OFFLINE }

/**
 * The time rules behind "online", "away", "offline" and "typing...". Pure functions, so they are
 * unit-tested without Firestore. The phone writes a timestamp; every reader decides from its age.
 */
object PresenceRules {

    /** While the app is open it writes lastSeen this often. */
    const val HEARTBEAT_MS = 60_000L

    /** Online if the app said "online" and its last heartbeat is this recent (allows one missed beat). */
    const val ONLINE_WINDOW_MS = 2 * 60_000L

    /** After the app goes to the background (or stops beating) the person is "away" for this long. */
    const val AWAY_WINDOW_MS = 10 * 60_000L

    /** "typing..." shows for this long after the last key press. */
    const val TYPING_WINDOW_MS = 5_000L

    /** We write "I'm typing" at most this often, not on every key. */
    const val TYPING_THROTTLE_MS = 3_000L

    const val STATE_ONLINE = "online"
    const val STATE_AWAY = "away"

    fun presence(state: String?, lastSeen: Long?, now: Long): Presence {
        if (lastSeen == null || state == null) return Presence.OFFLINE
        val age = now - lastSeen
        return when {
            state == STATE_ONLINE && age <= ONLINE_WINDOW_MS -> Presence.ONLINE
            age <= AWAY_WINDOW_MS -> Presence.AWAY
            else -> Presence.OFFLINE
        }
    }

    /** A small clock difference between phones can make [typingAt] slightly in the future; that still counts. */
    fun isTyping(typingAt: Long?, now: Long): Boolean =
        typingAt != null && typingAt > 0 && now - typingAt <= TYPING_WINDOW_MS

    fun shouldSendTyping(lastSentAt: Long?, now: Long): Boolean =
        lastSentAt == null || now - lastSentAt >= TYPING_THROTTLE_MS
}
