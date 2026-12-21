package com.lafamilia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lafamilia.app.ui.app.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppRoot() }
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
