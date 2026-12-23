package com.lafamilia.app.push

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.lafamilia.app.util.await

/**
 * This phone's push address (an FCM token), kept on users/{uid}.fcmTokens so the server knows
 * where to send. A person can have several phones; a token is removed on sign-out.
 */
object PushTokens {
    private const val USERS = "users"
    const val FIELD = "fcmTokens"

    suspend fun register(userId: String, token: String? = null) {
        if (userId.isEmpty()) return
        runCatching {
            val current = token ?: FirebaseMessaging.getInstance().token.await()
            FirebaseFirestore.getInstance().collection(USERS).document(userId)
                .set(mapOf(FIELD to FieldValue.arrayUnion(current)), SetOptions.merge())
        }
    }

    /** Before signing out, so the next person on this phone does not get the old account's messages. */
    suspend fun unregister(userId: String) {
        if (userId.isEmpty()) return
        runCatching {
            val current = FirebaseMessaging.getInstance().token.await()
            FirebaseFirestore.getInstance().collection(USERS).document(userId)
                .update(FIELD, FieldValue.arrayRemove(current))
            FirebaseMessaging.getInstance().deleteToken()
        }
    }
}
