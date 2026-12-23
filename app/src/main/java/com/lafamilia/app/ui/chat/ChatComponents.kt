package com.lafamilia.app.ui.chat

import com.lafamilia.app.ui.chatlist.Avatar
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.ImageBitmap
import com.lafamilia.app.domain.ActivitySummary
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.ui.common.ActivityLine
import com.lafamilia.app.ui.common.PresenceDot
import com.lafamilia.app.ui.common.presenceLabel
import com.lafamilia.app.R
import com.lafamilia.app.domain.GroupEvent
import com.lafamilia.app.domain.GroupEventCodec
import com.lafamilia.app.domain.GroupEventType
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.MessageKind
import com.lafamilia.app.domain.MessageStatus
import com.lafamilia.app.util.TimeFormat

@Composable
private fun statusText(status: MessageStatus): String = stringResource(
    when (status) {
        MessageStatus.QUEUED -> R.string.chat_status_queued
        MessageStatus.SENDING -> R.string.chat_status_sending
        MessageStatus.SENT -> R.string.chat_status_sent
        MessageStatus.DELIVERED -> R.string.chat_status_delivered
        MessageStatus.READ -> R.string.chat_status_read
        MessageStatus.FAILED -> R.string.chat_status_failed
    }
)

/**
 * Ticks next to your own messages (issue #45): one tick = on the server, two ticks = reached
 * the other phone, two ticks in the accent colour = read. The word is kept next to the ticks,
 * so the meaning does not depend on colour alone.
 */
internal fun statusTicks(status: MessageStatus): String = when (status) {
    MessageStatus.QUEUED, MessageStatus.SENDING -> "\u25F7"   // ◷ clock: waiting
    MessageStatus.SENT -> "\u2713"                            // ✓
    MessageStatus.DELIVERED, MessageStatus.READ -> "\u2713\u2713" // ✓✓
    MessageStatus.FAILED -> "!"
}

/** One chat bubble. Mine sit on the end side (right in English, left in Arabic). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MessageBubble(
    message: Message,
    mine: Boolean,
    onLongClick: () -> Unit,
    onRetry: () -> Unit,
    loadMedia: suspend (Message) -> String? = { it.media?.localPath },
    onOpenPhoto: (String) -> Unit = {}
) {
    message.event?.let { event ->
        GroupNotice(event)
        return
    }
    // Mine: soft terracotta. Theirs: the warm card colour, like the chat cards on the home screen.
    val container = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val content = if (mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val failed = message.status == MessageStatus.FAILED

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = container,
            contentColor = content,
            // A small corner on the sender's side, like a speech bubble's tail (start/end, so Arabic mirrors).
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (mine) 18.dp else 4.dp,
                bottomEnd = if (mine) 4.dp else 18.dp
            ),
            modifier = Modifier
                .widthIn(max = 300.dp)
                .combinedClickable(
                    onClick = { if (failed) onRetry() },
                    onClickLabel = if (failed) stringResource(R.string.a11y_retry) else null,
                    onLongClick = onLongClick,
                    onLongClickLabel = stringResource(R.string.a11y_message_options)
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                // Groups only: who wrote it (the repository leaves the name empty in direct chats).
                if (!mine && message.senderName.isNotBlank()) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                when (message.kind) {
                    MessageKind.PHOTO -> PhotoContent(message, loadMedia, onOpenPhoto)
                    MessageKind.VOICE -> VoiceContent(message, loadMedia, mine)
                    MessageKind.TEXT -> Unit
                }
                if (message.body.isNotBlank() || message.kind == MessageKind.TEXT) {
                    Text(
                        text = message.body,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = if (message.kind == MessageKind.PHOTO) Modifier.padding(top = 6.dp).widthIn(max = 240.dp) else Modifier
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.editedAt != null) EditedLabel(color = content)
                    Text(
                        text = TimeFormat.chatTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (mine) {
                        val read = message.status == MessageStatus.READ
                        Text(
                            text = statusTicks(message.status),
                            // The phone's own font for the ticks: some style fonts (IBM Plex in Ink) draw "✓" like "√".
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Default),
                            // "✓✓" would be read as "check mark check mark"; the status text says it in words.
                            modifier = Modifier.clearAndSetSemantics { },
                            color = when {
                                failed -> MaterialTheme.colorScheme.error
                                read -> MaterialTheme.colorScheme.primary
                                else -> content
                            }
                        )
                        Text(
                            text = if (failed) "${statusText(message.status)} - ${stringResource(R.string.chat_tap_retry)}"
                            else statusText(message.status),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (failed) MaterialTheme.colorScheme.error else content
                        )
                    }
                }
            }
        }
    }
}

/** Menu shown after a long press on one of your own messages. */
@Composable
internal fun MessageActionsDialog(
    canModify: Boolean,
    onAddToBoard: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_message_actions)) },
        text = {
            Column {
                // Any message can go to the family board; only your own can be edited or deleted.
                TextButton(onClick = onAddToBoard) { Text(stringResource(R.string.board_add_message)) }
                if (canModify) {
                    TextButton(onClick = onEdit) { Text(stringResource(R.string.chat_edit)) }
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.chat_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.chat_cancel)) } }
    )
}

@Composable
internal fun DeleteMessageDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_delete_title)) },
        text = { Text(stringResource(R.string.chat_delete_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.chat_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.chat_cancel)) } }
    )
}

/** A centered line such as "Abdo added Karim", in the reader's language. */
@Composable
internal fun GroupNotice(event: GroupEvent) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
            Text(
                text = noticeText(event),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun noticeText(event: GroupEvent): String {
    val on = event.value == GroupEventCodec.ON
    return when (event.type) {
        GroupEventType.CREATED -> stringResource(R.string.event_created, event.actor, event.value)
        GroupEventType.ADDED -> stringResource(R.string.event_added, event.actor, event.target)
        GroupEventType.REMOVED -> stringResource(R.string.event_removed, event.actor, event.target)
        GroupEventType.LEFT -> stringResource(R.string.event_left, event.actor)
        GroupEventType.RENAMED -> stringResource(R.string.event_renamed, event.actor, event.value)
        GroupEventType.DESCRIBED -> stringResource(R.string.event_described, event.actor)
        GroupEventType.MADE_ADMIN -> stringResource(R.string.event_made_admin, event.actor, event.target)
        GroupEventType.DISMISSED_ADMIN -> stringResource(R.string.event_dismissed_admin, event.actor, event.target)
        GroupEventType.LOCKED_EDIT -> stringResource(if (on) R.string.event_lock_edit_on else R.string.event_lock_edit_off, event.actor)
        GroupEventType.LOCKED_SEND -> stringResource(if (on) R.string.event_lock_send_on else R.string.event_lock_send_off, event.actor)
    }
}

/**
 * Top bar title: the name, and under it "typing..." or the presence (issue #60).
 * In a group the second line lists the members instead.
 */
@Composable
internal fun ChatTitle(
    title: String,
    presence: Presence?,
    activity: ActivitySummary?,
    members: String? = null,
    isGroup: Boolean = false,
    photo: ImageBitmap? = null,
    verified: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
    // Same avatar as in the chat list. The presence dot is shown next to the status text instead.
    Avatar(title, Modifier.size(40.dp), isGroup = isGroup, photo = photo)
    Spacer(Modifier.width(12.dp))
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (verified) {
                Spacer(Modifier.width(6.dp))
                com.lafamilia.app.ui.common.VerifiedTick(15.dp)
            }
        }
        if (activity != null) {
            ActivityLine(activity, isGroup, MaterialTheme.typography.labelMedium)
            return@Column
        }
        val subtitle = when {
            presence != null -> stringResource(presenceLabel(presence))
            !members.isNullOrBlank() -> members
            else -> null
        }
        if (subtitle != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (presence != null) {
                    PresenceDot(presence)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
    }
}
