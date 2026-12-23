package com.lafamilia.app.data.remote

import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.lafamilia.app.data.local.AppDatabase
import com.lafamilia.app.util.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Photos and voice notes, kept in Firestore instead of Firebase Storage (which needs a paid plan):
 * conversations/{chat}/media/{mediaId} holds `data` (the bytes, under 1 MB), `kind` and `senderId`.
 * Each file is also kept on the phone (files/media/{mediaId}.jpg or .m4a), so it is fetched once.
 */
class MediaFiles(
    private val firestore: FirebaseFirestore,
    private val database: AppDatabase,
    val folder: File
) {
    private val locks = ConcurrentHashMap<String, Mutex>()

    fun fileFor(mediaId: String, kind: String): File = File(folder.apply { mkdirs() }, mediaId + extension(kind))

    suspend fun upload(conversationId: String, mediaId: String, bytes: ByteArray, senderId: String, kind: String) {
        document(conversationId, mediaId)
            .set(mapOf(DATA to Blob.fromBytes(bytes), KIND to kind, SENDER to senderId, SIZE to bytes.size))
            .await()
    }

    /** The file on this phone, downloading it the first time. null if it cannot be fetched now. */
    suspend fun load(messageId: String, conversationId: String, mediaId: String, kind: String, knownPath: String?): File? {
        knownPath?.let { File(it) }?.takeIf { it.exists() }?.let { return it }
        return locks.getOrPut(mediaId) { Mutex() }.withLock {
            val file = fileFor(mediaId, kind)
            if (!file.exists()) {
                val bytes = runCatching { document(conversationId, mediaId).get().await().getBlob(DATA)?.toBytes() }.getOrNull()
                    ?: return@withLock null
                file.writeBytes(bytes)
            }
            database.messageDao().setLocalPath(messageId, file.absolutePath)
            file
        }
    }

    private fun document(conversationId: String, mediaId: String) =
        firestore.collection(MessageSender.CONVERSATIONS).document(conversationId).collection(MEDIA).document(mediaId)

    private fun extension(kind: String) = if (kind == "VOICE") ".m4a" else ".jpg"

    companion object {
        const val MEDIA = "media"
        const val DATA = "data"
        const val KIND = "kind"
        const val SENDER = "senderId"
        const val SIZE = "size"
    }
}
