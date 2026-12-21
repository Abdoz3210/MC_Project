package com.lafamilia.app.domain

/** Rules for creating a group chat, kept as plain functions so they are unit tested. */
object GroupRules {
    /** You plus at least two people; with one person it would just be a direct chat. */
    const val MIN_OTHER_MEMBERS = 2
    const val MAX_NAME_LENGTH = 40

    /** Trimmed name with inner spaces collapsed, or null when it is empty. Long names are cut. */
    fun cleanName(raw: String): String? {
        val name = raw.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return null
        return name.take(MAX_NAME_LENGTH)
    }

    /** The Create button is enabled only with a name and enough different people. */
    fun canCreate(name: String, picked: List<User>, currentUserId: String): Boolean =
        cleanName(name) != null && others(picked, currentUserId).size >= MIN_OTHER_MEMBERS

    /** The picked people without duplicates and without yourself. */
    fun others(picked: List<User>, currentUserId: String): List<User> =
        picked.distinctBy { it.id }.filter { it.id != currentUserId }

    /** Adds [user] to the picked list, or removes them if they are already in it. */
    fun toggle(picked: List<User>, user: User): List<User> =
        if (picked.any { it.id == user.id }) picked.filterNot { it.id == user.id } else picked + user
}
