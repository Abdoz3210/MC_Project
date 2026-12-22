package com.lafamilia.app.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.ui.chat.ChatScreen
import com.lafamilia.app.ui.chatlist.ChatListScreen

/** Material's breakpoint between "compact" (phones) and "medium" (small tablets, phones in landscape). */
val TWO_PANE_MIN_WIDTH: Dp = 600.dp

/** The layout rule on its own, so it can be unit-tested. */
fun isTwoPane(width: Dp): Boolean = width >= TWO_PANE_MIN_WIDTH

/**
 * The chat list route. On a phone it is just the list, and a chat opens full screen.
 * On a wide screen the list stays on the start side and the open chat shows next to it.
 */
@Composable
fun AdaptiveChatList(
    onOpenChatFullScreen: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGroupInfo: (String) -> Unit = {}
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (!isTwoPane(maxWidth)) {
            ChatListScreen(
                onOpenChat = onOpenChatFullScreen,
                onOpenProfile = onOpenProfile,
                onOpenSettings = onOpenSettings
            )
            return@BoxWithConstraints
        }

        // rememberSaveable: the open chat survives rotation and process death.
        var openId by rememberSaveable { mutableStateOf<String?>(null) }
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(0.4f).fillMaxHeight()) {
                ChatListScreen(
                    onOpenChat = { openId = it },
                    onOpenProfile = onOpenProfile,
                    onOpenSettings = onOpenSettings
                )
            }
            VerticalDivider()
            Box(Modifier.weight(0.6f).fillMaxHeight()) {
                val id = openId
                if (id == null) {
                    Text(
                        text = stringResource(R.string.layout_pick_a_chat),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                } else {
                    ChatScreen(conversationId = id, onBack = { openId = null }, onOpenGroupInfo = onOpenGroupInfo)
                }
            }
        }
    }
}
