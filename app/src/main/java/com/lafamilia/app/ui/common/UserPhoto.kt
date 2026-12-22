package com.lafamilia.app.ui.common

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lafamilia.app.AppGraph
import kotlinx.coroutines.flow.flowOf

/** A person's profile photo, or null while there is none (the avatar then shows the initial). */
@Composable
fun rememberUserPhoto(userId: String?): ImageBitmap? {
    val bytes by remember(userId) { if (userId.isNullOrEmpty()) flowOf(null) else AppGraph.avatars.observe(userId) }
        .collectAsStateWithLifecycle(initialValue = null)
    return rememberDecoded(bytes)
}

/** The other person's photo in a one-to-one chat; groups keep their two-people badge. */
@Composable
fun rememberChatPhoto(conversationId: String, isGroup: Boolean): ImageBitmap? {
    val bytes by remember(conversationId, isGroup) {
        if (isGroup) flowOf(null) else AppGraph.avatars.observeForConversation(conversationId)
    }.collectAsStateWithLifecycle(initialValue = null)
    return rememberDecoded(bytes)
}

@Composable
fun rememberDecoded(bytes: ByteArray?): ImageBitmap? = remember(bytes) {
    bytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() }
}
