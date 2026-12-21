package com.lafamilia.app

import com.lafamilia.app.domain.Presence
import com.lafamilia.app.domain.PresenceRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Issue #60: when someone counts as online, away, offline or typing. */
class PresenceRulesTest {

    private val now = 1_000_000_000L
    private val minute = 60_000L

    @Test
    fun recentHeartbeat_isOnline() {
        assertEquals(Presence.ONLINE, PresenceRules.presence("online", now - 30_000, now))
    }

    @Test
    fun onlineButHeartbeatStopped_becomesAway() {
        // The phone lost its connection without saying goodbye.
        assertEquals(Presence.AWAY, PresenceRules.presence("online", now - 5 * minute, now))
    }

    @Test
    fun appInBackground_isAway() {
        assertEquals(Presence.AWAY, PresenceRules.presence("away", now - minute, now))
    }

    @Test
    fun longGone_isOffline() {
        assertEquals(Presence.OFFLINE, PresenceRules.presence("away", now - 30 * minute, now))
        assertEquals(Presence.OFFLINE, PresenceRules.presence("online", now - 30 * minute, now))
    }

    @Test
    fun neverSeen_isOffline() {
        assertEquals(Presence.OFFLINE, PresenceRules.presence(null, null, now))
    }

    @Test
    fun typing_fadesAfterFiveSeconds() {
        assertTrue(PresenceRules.isTyping(now - 2_000, now))
        assertFalse(PresenceRules.isTyping(now - 6_000, now))
        assertFalse(PresenceRules.isTyping(null, now))
    }

    @Test
    fun typing_slightlyFutureClock_stillCounts() {
        assertTrue(PresenceRules.isTyping(now + 500, now))
    }

    @Test
    fun typingWrites_areThrottled() {
        assertTrue(PresenceRules.shouldSendTyping(null, now))
        assertFalse(PresenceRules.shouldSendTyping(now - 1_000, now))
        assertTrue(PresenceRules.shouldSendTyping(now - 3_000, now))
    }
}
