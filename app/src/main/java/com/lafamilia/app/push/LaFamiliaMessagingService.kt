package com.lafamilia.app.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.lafamilia.app.AppGraph
import kotlinx.coroutines.runBlocking

/** Receives the pushes the server sends and turns them into notifications. */
class LaFamiliaMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        runBlocking { PushTokens.register(AppGraph.authRepository.userId, token) }
    }

    // Runs on a background thread with about ten seconds to finish, so waiting here is fine.
    override fun onMessageReceived(message: RemoteMessage) {
        val push = PushMessage.from(message.data) ?: return
        runBlocking { Notifier.show(applicationContext, push) }
    }
}
