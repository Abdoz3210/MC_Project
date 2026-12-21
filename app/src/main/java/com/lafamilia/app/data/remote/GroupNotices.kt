package com.lafamilia.app.data.remote

import com.lafamilia.app.domain.GroupEvent
import com.lafamilia.app.domain.GroupEventCodec

/** A group notice as a Firestore message document: an English body plus the event itself. */
object GroupNotices {
    fun document(senderId: String, event: GroupEvent, at: Long): Map<String, Any> = mapOf(
        "senderId" to senderId,
        "body" to GroupEventCodec.englishText(event),
        "createdAt" to at,
        FirestoreSync.EVENT to mapOf(
            "type" to event.type.name,
            "actor" to event.actor,
            "target" to event.target,
            "value" to event.value
        )
    )
}
