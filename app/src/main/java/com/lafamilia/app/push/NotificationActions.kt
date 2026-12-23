package com.lafamilia.app.push

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.lafamilia.app.AppGraph
import com.lafamilia.app.ui.chat.ChatRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** "Reply" and "Mark as read" on a message notification, without opening the app. */
class NotificationActions : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val conversationId = intent.getStringExtra(OpenChat.EXTRA_CONVERSATION) ?: return
        val pending = goAsync()
        scope.launch {
            try {
                when (intent.action) {
                    REPLY -> {
                        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(Notifier.KEY_REPLY)?.toString()
                        ChatRules.cleanBody(text.orEmpty())?.let { AppGraph.chatRepository.sendMessage(conversationId, it) }
                        AppGraph.chatRepository.markConversationRead(conversationId)
                    }
                    MARK_READ -> AppGraph.chatRepository.markConversationRead(conversationId)
                }
            } finally {
                Notifier.cancel(context, conversationId)
                pending.finish()
            }
        }
    }

    companion object {
        const val REPLY = "com.lafamilia.app.REPLY"
        const val MARK_READ = "com.lafamilia.app.MARK_READ"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
