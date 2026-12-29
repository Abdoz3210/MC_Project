package com.lafamilia.app

import android.content.Intent
import android.os.Bundle
import com.lafamilia.app.push.OpenChat
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lafamilia.app.ui.app.AppRoot

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openFromNotification(intent)
        setContent { AppRoot() }
    }

    // A notification was tapped while the app was already open.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFromNotification(intent)
    }

    private fun openFromNotification(intent: Intent?) {
        intent?.getStringExtra(OpenChat.EXTRA_CONVERSATION)?.let { OpenChat.requested.value = it }
    }

    // Presence (issue #60): "online" while the app is on screen, "away" once it goes to the background.
    override fun onStart() {
        super.onStart()
        AppGraph.liveStatus.setInForeground(true)
    }

    override fun onStop() {
        AppGraph.liveStatus.setInForeground(false)
        super.onStop()
    }
}
