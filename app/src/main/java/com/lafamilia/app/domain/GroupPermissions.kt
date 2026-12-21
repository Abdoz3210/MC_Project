package com.lafamilia.app.domain

/** Who may do what in a group. Plain functions; the Firestore rules enforce the same on the server. */
object GroupPermissions {
    const val MAX_DESCRIPTION_LENGTH = 200

    fun isAdmin(group: GroupInfo, userId: String): Boolean =
        group.members.any { it.id == userId && it.isAdmin }

    /** Name and description: admins, or everyone unless "only admins can edit" is on. */
    fun canEditInfo(group: GroupInfo, userId: String): Boolean =
        isAdmin(group, userId) || !group.onlyAdminsEdit

    /** Members, admins and the two settings are always admin-only. */
    fun canManage(group: GroupInfo, userId: String): Boolean = isAdmin(group, userId)

    /** A direct chat (null) is always open; a locked group only for admins. */
    fun canSend(group: GroupInfo?, userId: String): Boolean =
        group == null || !group.onlyAdminsSend || isAdmin(group, userId)

    /**
     * Admins after [leaverId] leaves. A group is never left without an admin:
     * if the last one leaves, the member who joined first after them takes over.
     */
    fun adminsAfterLeaving(group: GroupInfo, leaverId: String): List<String> {
        val remaining = group.members.filter { it.id != leaverId }
        val admins = remaining.filter { it.isAdmin }.map { it.id }
        return admins.ifEmpty { listOfNotNull(remaining.firstOrNull()?.id) }
    }

    /** You first, then admins, then everyone else, each part by name. */
    fun sortedMembers(group: GroupInfo, userId: String): List<GroupMember> =
        group.members.sortedWith(
            compareBy<GroupMember>({ it.id != userId }, { !it.isAdmin }, { it.name.lowercase() })
        )

    /** Trimmed description, cut to the maximum length (empty is allowed: it removes it). */
    fun cleanDescription(raw: String): String = raw.trim().take(MAX_DESCRIPTION_LENGTH)
}

/**
 * Stores a [GroupEvent] in one text column (Room) and reads it back. The separator is a control
 * character that cannot be typed, so names with any letters or symbols are safe.
 */
object GroupEventCodec {
    private const val SEP = '\u001F'

    fun encode(event: GroupEvent): String =
        listOf(event.type.name, event.actor, event.target, event.value).joinToString(SEP.toString()) {
            it.replace(SEP, ' ')
        }

    /** null for a normal message, or for text this app version does not understand. */
    fun decode(text: String?): GroupEvent? {
        if (text.isNullOrEmpty()) return null
        val parts = text.split(SEP)
        val type = GroupEventType.entries.firstOrNull { it.name == parts[0] } ?: return null
        return GroupEvent(type, parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" }, parts.getOrElse(3) { "" })
    }

    /**
     * English line saved as the message body, for the Flutter app and older versions.
     * La Familia itself shows the notice from string resources, in the reader's language.
     */
    fun englishText(event: GroupEvent): String = when (event.type) {
        GroupEventType.CREATED -> "${event.actor} created the group \"${event.value}\""
        GroupEventType.ADDED -> "${event.actor} added ${event.target}"
        GroupEventType.REMOVED -> "${event.actor} removed ${event.target}"
        GroupEventType.LEFT -> "${event.actor} left"
        GroupEventType.RENAMED -> "${event.actor} changed the group name to \"${event.value}\""
        GroupEventType.DESCRIBED -> "${event.actor} changed the group description"
        GroupEventType.MADE_ADMIN -> "${event.actor} made ${event.target} an admin"
        GroupEventType.DISMISSED_ADMIN -> "${event.actor} removed ${event.target} as admin"
        GroupEventType.LOCKED_EDIT ->
            if (event.value == ON) "${event.actor} allowed only admins to edit group info"
            else "${event.actor} allowed all members to edit group info"
        GroupEventType.LOCKED_SEND ->
            if (event.value == ON) "${event.actor} allowed only admins to send messages"
            else "${event.actor} allowed all members to send messages"
    }

    const val ON = "on"
    const val OFF = "off"
}
