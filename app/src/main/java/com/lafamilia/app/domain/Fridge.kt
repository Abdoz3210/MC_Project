package com.lafamilia.app.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.Instant
import java.time.ZoneId

/** One item from the family board (board/{id}, written by the La Familia Board app). */
data class BoardEntry(
    val id: String,
    val kind: Kind,
    val text: String,
    val done: Boolean = false,
    val createdAt: Long = 0,
    val createdByName: String = "",
    /** Day of an event, if one was picked. */
    val eventAt: Long? = null
) {
    enum class Kind { NOTE, SHOPPING, EVENT }
}

/** The family board items shared with the signed-in user, live. */
interface BoardFeed {
    fun observe(): Flow<List<BoardEntry>>
}

/** Used before sign-in and in tests: an empty board. */
object NoBoard : BoardFeed {
    override fun observe(): Flow<List<BoardEntry>> = flowOf(emptyList())
}

/** A note "on the fridge" at the top of the chat list. */
sealed interface FridgeNote {
    /** Shopping items not bought yet. [more] counts the ones that did not fit. */
    data class ToBuy(val items: List<String>, val more: Int) : FridgeNote

    /** The next event from today on. */
    data class Event(val text: String, val at: Long, val isToday: Boolean) : FridgeNote

    /** The newest note, with who wrote it. */
    data class Note(val text: String, val by: String) : FridgeNote
}

/** Picks at most three notes for the fridge: what to buy, the next event and the newest note. */
object FridgeNotes {
    const val MAX_ITEMS = 3

    fun pick(entries: List<BoardEntry>, now: Long, zone: ZoneId = ZoneId.systemDefault()): List<FridgeNote> {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val notes = mutableListOf<FridgeNote>()

        val toBuy = entries.filter { it.kind == BoardEntry.Kind.SHOPPING && !it.done && it.text.isNotBlank() }
            .sortedBy { it.createdAt }
        if (toBuy.isNotEmpty()) {
            notes += FridgeNote.ToBuy(toBuy.take(MAX_ITEMS).map { it.text.trim() }, (toBuy.size - MAX_ITEMS).coerceAtLeast(0))
        }

        entries.filter { it.kind == BoardEntry.Kind.EVENT && it.eventAt != null && it.eventAt >= startOfToday }
            .minByOrNull { it.eventAt!! }
            ?.let { e ->
                val day = Instant.ofEpochMilli(e.eventAt!!).atZone(zone).toLocalDate()
                notes += FridgeNote.Event(e.text.trim(), e.eventAt, isToday = day == today)
            }

        entries.filter { it.kind == BoardEntry.Kind.NOTE && it.text.isNotBlank() }
            .maxByOrNull { it.createdAt }
            ?.let { notes += FridgeNote.Note(it.text.trim(), it.createdByName) }

        return notes
    }
}
