package com.lafamilia.app

import com.lafamilia.app.domain.ActivityKind
import com.lafamilia.app.domain.ActivityRules
import com.lafamilia.app.domain.ActivitySummary
import com.lafamilia.app.domain.MemberActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Who shows as typing or recording in a chat, and what the header says about it. */
class ActivityRulesTest {

    private val names = mapOf("me" to "Abdo", "sara" to "Sara", "omar" to "Omar", "mama" to "Mama")
    private val now = 100_000L

    @Test
    fun myOwnTypingIsNeverShown() {
        val active = ActivityRules.active(mapOf("me" to now), emptyMap(), names, "me", now)
        assertEquals(emptyList<MemberActivity>(), active)
    }

    @Test
    fun oldTypingFadesOut() {
        val active = ActivityRules.active(mapOf("sara" to now - 60_000), emptyMap(), names, "me", now)
        assertEquals(emptyList<MemberActivity>(), active)
    }

    @Test
    fun severalPeopleAreListedNewestFirst() {
        val active = ActivityRules.active(mapOf("sara" to now - 2_000, "omar" to now - 500), emptyMap(), names, "me", now)
        assertEquals(listOf("Omar", "Sara"), active.map { it.name })
    }

    @Test
    fun someoneRecordingIsNotAlsoTyping() {
        val active = ActivityRules.active(mapOf("omar" to now), mapOf("omar" to now), names, "me", now)
        assertEquals(listOf(MemberActivity("omar", "Omar", ActivityKind.RECORDING)), active)
    }

    @Test
    fun recordingWinsTheHeader() {
        val summary = ActivityRules.summary(
            listOf(
                MemberActivity("sara", "Sara", ActivityKind.TYPING),
                MemberActivity("omar", "Omar", ActivityKind.RECORDING)
            )
        )
        assertEquals(ActivitySummary(ActivityKind.RECORDING, listOf("Omar")), summary)
    }

    @Test
    fun nobodyMeansNoLine() {
        assertNull(ActivityRules.summary(emptyList()))
    }
}
