package com.lafamilia.app.push

/**
 * What the server sends with each push (all strings, as FCM data must be). Anything missing
 * or unknown makes [from] return null, so a bad push is ignored rather than shown wrong.
 */
data class PushMessage(
    val conversationId: String,
    val messageId: String,
    val senderId: String,
    val senderName: String,
    /** The group's name; empty in a one-to-one chat. */
    val groupName: String,
    val isGroup: Boolean,
    /** TEXT, PHOTO or VOICE. */
    val kind: String,
    val body: String,
    val durationMs: Long,
    val sentAt: Long
) {
    companion object {
        fun from(data: Map<String, String>): PushMessage? {
            val conversationId = data["conversationId"].orEmpty()
            val messageId = data["messageId"].orEmpty()
            val senderId = data["senderId"].orEmpty()
            if (conversationId.isEmpty() || messageId.isEmpty() || senderId.isEmpty()) return null
            return PushMessage(
                conversationId = conversationId,
                messageId = messageId,
                senderId = senderId,
                senderName = data["senderName"].orEmpty(),
                groupName = data["groupName"].orEmpty(),
                isGroup = data["isGroup"] == "true",
                kind = data["kind"].orEmpty().ifEmpty { "TEXT" },
                body = data["body"].orEmpty(),
                durationMs = data["durationMs"]?.toLongOrNull() ?: 0L,
                sentAt = data["sentAt"]?.toLongOrNull() ?: System.currentTimeMillis()
            )
        }
    }
}

/** Should this phone show the push? Pure, so the rules can be tested without Android. */
object NotifyRules {
    fun shouldShow(
        push: PushMessage,
        me: String,
        notificationsOn: Boolean,
        muted: Boolean,
        visibleChat: String?
    ): Boolean = notificationsOn && me.isNotEmpty() && push.senderId != me && !muted && visibleChat != push.conversationId

    /** "0:24" for a voice note's length. */
    fun duration(ms: Long): String {
        val seconds = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }
}
