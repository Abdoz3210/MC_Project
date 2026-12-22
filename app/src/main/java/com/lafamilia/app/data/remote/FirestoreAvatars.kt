package com.lafamilia.app.data.remote

import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.lafamilia.app.data.local.AppDatabase
import com.lafamilia.app.domain.Avatars
import com.lafamilia.app.util.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Profile photos on Firestore, without Firebase Storage:
 *  - avatars/{uid}: `data` (JPEG bytes, about 20 KB) and `updatedAt`.
 *  - users/{uid}: `avatarAt`, the time of the latest photo (0 = none), so readers only
 *    download the picture again when it really changed.
 * Each photo is kept in the app's files as avatars/{uid}_{avatarAt}.jpg.
 */
class FirestoreAvatars(
    private val firestore: FirebaseFirestore,
    private val database: AppDatabase,
    private val folder: File,
    private val currentUserId: () -> String,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis
) : Avatars {

    private val shared = ConcurrentHashMap<String, Flow<ByteArray?>>()

    override fun observe(userId: String): Flow<ByteArray?> = shared.getOrPut(userId) {
        versionOf(userId)
            .distinctUntilChanged()
            .map { version -> if (version <= 0L) null else load(userId, version) }
            .shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeForConversation(conversationId: String): Flow<ByteArray?> =
        flow {
            val conversation = database.conversationDao().get(conversationId)
            val other = if (conversation?.isGroup == true) null
            else database.memberDao().forConversation(conversationId).firstOrNull { it.userId != currentUserId() }?.userId
            emit(other)
        }.flatMapLatest { other -> if (other == null) flowOf(null) else observe(other) }

    override suspend fun setMine(jpeg: ByteArray) {
        val uid = currentUserId().ifEmpty { return }
        val version = clock()
        save(uid, version, jpeg)
        // Not awaited: offline, Firestore keeps both writes and sends them when back online.
        firestore.collection(AVATARS).document(uid).set(mapOf(DATA to Blob.fromBytes(jpeg), UPDATED_AT to version))
        firestore.collection(USERS).document(uid).set(mapOf(AVATAR_AT to version), SetOptions.merge())
    }

    override suspend fun removeMine() {
        val uid = currentUserId().ifEmpty { return }
        firestore.collection(USERS).document(uid).set(mapOf(AVATAR_AT to 0L), SetOptions.merge())
        firestore.collection(AVATARS).document(uid).delete()
        files(uid).forEach { it.delete() }
    }

    /** The photo's version from users/{uid}; 0 while unknown or when there is none. */
    private fun versionOf(userId: String): Flow<Long> = callbackFlow {
        val registration = firestore.collection(USERS).document(userId).addSnapshotListener { snapshot, _ ->
            trySend(snapshot?.getLong(AVATAR_AT) ?: 0L)
        }
        awaitClose { registration.remove() }
    }

    /** From the phone if we already have this version, otherwise from Firestore (and keep it). */
    private suspend fun load(userId: String, version: Long): ByteArray? {
        val file = fileFor(userId, version)
        if (file.exists()) return file.readBytes()
        return runCatching {
            val doc = firestore.collection(AVATARS).document(userId).get().await()
            doc.getBlob(DATA)?.toBytes()?.also { save(userId, version, it) }
        }.getOrNull()
    }

    private fun save(userId: String, version: Long, bytes: ByteArray) {
        folder.mkdirs()
        files(userId).forEach { it.delete() }            // only the newest photo is kept
        fileFor(userId, version).writeBytes(bytes)
    }

    private fun fileFor(userId: String, version: Long) = File(folder, "${userId}_$version.jpg")
    private fun files(userId: String) = folder.listFiles { f -> f.name.startsWith("${userId}_") }.orEmpty().toList()

    companion object {
        const val AVATARS = "avatars"
        const val USERS = "users"
        const val DATA = "data"
        const val UPDATED_AT = "updatedAt"
        const val AVATAR_AT = "avatarAt"
    }
}
