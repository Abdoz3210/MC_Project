package com.lafamilia.app.push

import com.google.firebase.auth.FirebaseAuth
import com.lafamilia.app.BuildConfig
import com.lafamilia.app.util.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * After a message reaches Firestore, asks our small server (notify-server/ on Vercel) to push
 * it to the other members' phones. The server checks the sign-in token itself, so a phone can
 * only announce its own messages. Best effort: if it fails, the message is still delivered;
 * only the push is missing.
 */
object NotifyClient {

    suspend fun messageSent(conversationId: String, messageId: String) {
        val url = BuildConfig.NOTIFY_URL
        if (url.isBlank()) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        runCatching {
            val token = user.getIdToken(false).await().token ?: return
            withContext(Dispatchers.IO) {
                val connection = URL(url).openConnection() as HttpURLConnection
                try {
                    connection.requestMethod = "POST"
                    connection.connectTimeout = TIMEOUT_MS
                    connection.readTimeout = TIMEOUT_MS
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setRequestProperty("Authorization", "Bearer $token")
                    val body = JSONObject().put("conversationId", conversationId).put("messageId", messageId).toString()
                    connection.outputStream.use { it.write(body.toByteArray()) }
                    connection.responseCode                 // waits for the answer; the result is not needed
                } finally {
                    connection.disconnect()
                }
            }
        }
    }

    private const val TIMEOUT_MS = 10_000
}
