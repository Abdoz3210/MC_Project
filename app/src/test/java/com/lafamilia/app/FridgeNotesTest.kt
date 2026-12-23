package com.lafamilia.app

import com.lafamilia.app.domain.BoardEntry
import com.lafamilia.app.domain.BoardEntry.Kind
import com.lafamilia.app.domain.FridgeNote
import com.lafamilia.app.domain.FridgeNotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FridgeNotesTest {

    private val zone = ZoneId.of("Africa/Cairo")
    private val today = LocalDate.of(2026, 12, 22)
    private fun day(d: LocalDate, hour: Int = 0) = d.atStartOfDay(zone).plusHours(hour.toLong()).toInstant().toEpochMilli()
    private val now = day(today, 15)

    private fun item(id: String, kind: Kind, text: String, createdAt: Long = 0, done: Boolean = false, eventAt: Long? = null, by: String = "") =
        BoardEntry(id, kind, text, done, createdAt, by, eventAt)

    @Test
    fun emptyBoard_givesNoNotes() {
        assertTrue(FridgeNotes.pick(emptyList(), now, zone).isEmpty())
    }

    @Test
    fun toBuy_listsOpenItemsOldestFirst_andCountsTheRest() {
        val items = listOf(
            item("1", Kind.SHOPPING, "milk", createdAt = 2),
            item("2", Kind.SHOPPING, "bread", createdAt = 1),
            item("3", Kind.SHOPPING, "eggs", createdAt = 3, done = true),
            item("4", Kind.SHOPPING, "dates", createdAt = 4),
            item("5", Kind.SHOPPING, "tea", createdAt = 5),
            item("6", Kind.SHOPPING, "rice", createdAt = 6)
        )
        assertEquals(listOf(FridgeNote.ToBuy(listOf("bread", "milk", "dates"), more = 2)), FridgeNotes.pick(items, now, zone))
    }

    @Test
    fun event_isTheNextOneFromToday_pastOnesAreSkipped() {
        val items = listOf(
            item("y", Kind.EVENT, "Yesterday's lunch", eventAt = day(today.minusDays(1))),
            item("f", Kind.EVENT, "Grandma's visit", eventAt = day(today.plusDays(3))),
            item("t", Kind.EVENT, "Football", eventAt = day(today))
        )
        assertEquals(listOf(FridgeNote.Event("Football", day(today), isToday = true)), FridgeNotes.pick(items, now, zone))
    }

    @Test
    fun eventsWithoutADay_areSkipped() {
        assertTrue(FridgeNotes.pick(listOf(item("e", Kind.EVENT, "Some day")), now, zone).isEmpty())
    }

    @Test
    fun note_isTheNewest_withItsWriter() {
        val items = listOf(
            item("a", Kind.NOTE, "Old", createdAt = 1, by = "Mona"),
            item("b", Kind.NOTE, "Keys are on the hook", createdAt = 9, by = "Omar")
        )
        assertEquals(listOf(FridgeNote.Note("Keys are on the hook", "Omar")), FridgeNotes.pick(items, now, zone))
    }

    @Test
    fun allThree_comeInFixedOrder() {
        val items = listOf(
            item("n", Kind.NOTE, "Hi", createdAt = 1),
            item("e", Kind.EVENT, "Visit", eventAt = day(today.plusDays(1))),
            item("s", Kind.SHOPPING, "milk")
        )
        val picked = FridgeNotes.pick(items, now, zone)
        assertEquals(3, picked.size)
        assertTrue(picked[0] is FridgeNote.ToBuy)
        assertTrue(picked[1] is FridgeNote.Event && !(picked[1] as FridgeNote.Event).isToday)
        assertTrue(picked[2] is FridgeNote.Note)
    }
}
