package com.lafamilia.app.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Profile photos. The picture is JPEG bytes; null means "no photo, show the initial". */
interface Avatars {
    /** One person's photo; updates when they change it. */
    fun observe(userId: String): Flow<ByteArray?>

    /** The other person's photo in a one-to-one chat (groups have none). */
    fun observeForConversation(conversationId: String): Flow<ByteArray?>

    /** Saves my new photo (already shrunk). */
    suspend fun setMine(jpeg: ByteArray)

    suspend fun removeMine()
}

/** Tests and the time before sign-in: nobody has a photo. */
object NoAvatars : Avatars {
    override fun observe(userId: String): Flow<ByteArray?> = flowOf(null)
    override fun observeForConversation(conversationId: String): Flow<ByteArray?> = flowOf(null)
    override suspend fun setMine(jpeg: ByteArray) = Unit
    override suspend fun removeMine() = Unit
}
