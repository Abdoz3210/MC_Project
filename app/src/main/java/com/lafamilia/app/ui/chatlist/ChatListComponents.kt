package com.lafamilia.app.ui.chatlist

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.material3.Surface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Checkbox
import androidx.compose.material3.InputChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.graphics.Color
import com.lafamilia.app.ui.auth.AuthButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.domain.Conversation
import com.lafamilia.app.domain.User
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.lafamilia.app.ui.common.rememberChatPhoto
import com.lafamilia.app.ui.common.rememberUserPhoto
import com.lafamilia.app.domain.ActivitySummary
import com.lafamilia.app.domain.MessageKind
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.ui.common.ActivityLine
import com.lafamilia.app.ui.common.PresenceDot
import com.lafamilia.app.util.TimeFormat
import com.lafamilia.app.ui.theme.LocalStyle
import com.lafamilia.app.data.settings.AppStyle
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset

/**
 * Round badge with the first letter of a name, and the presence dot in the corner (issue #60).
 * A group gets two people instead of a letter, and no dot.
 */
@Composable
internal fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    presence: Presence? = null,
    isGroup: Boolean = false,
    photo: ImageBitmap? = null
) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "?"
    if (isGroup) {
        GroupAvatar(modifier)
        return
    }
    Box(modifier = modifier.size(48.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (photo != null) {
                Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        if (presence != null) {
            PresenceDot(presence, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun GroupAvatar(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.a11y_group)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        val tint = MaterialTheme.colorScheme.onTertiaryContainer
        Icon(Icons.Filled.Person, contentDescription = null, tint = tint.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp).offset(x = (-7).dp, y = (-3).dp))
        Icon(Icons.Filled.Person, contentDescription = null, tint = tint,
            modifier = Modifier.size(26.dp).offset(x = 6.dp, y = 3.dp))
    }
}

/** Unread counter. A muted chat still shows the count, but in a quiet color. */
@Composable
internal fun UnreadBadge(count: Int, muted: Boolean = false) {
    val description = pluralStringResource(R.plurals.a11y_unread, count, count)
    Box(
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = description }
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clip(CircleShape)
            .background(if (muted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
        )
    }
}

/** Menu actions for one conversation (issue #42). */
internal class ConversationMenuActions(
    val onPin: () -> Unit,
    val onMute: () -> Unit,
    val onArchive: () -> Unit,
    val onRemove: () -> Unit,
    val onDismiss: () -> Unit
)

/** One line of the list. Tap opens the chat, long press opens the menu (pin, mute, archive, remove). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ConversationRow(
    conversation: Conversation,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    menuOpen: Boolean = false,
    menu: ConversationMenuActions? = null,
    presence: Presence? = null,
    activity: ActivitySummary? = null
) {
    val placeholder = stringResource(R.string.chatlist_no_messages)
    val photo = stringResource(R.string.notify_photo)
    val voice = stringResource(R.string.chat_preview_voice)
    val preview = when (conversation.lastMessageKind) {
        MessageKind.PHOTO -> if (conversation.lastMessageText.isBlank()) photo else "$photo · ${conversation.lastMessageText}"
        MessageKind.VOICE -> voice
        MessageKind.TEXT -> conversation.lastMessageText.ifBlank { placeholder }
    }
    val hasUnread = conversation.unreadCount > 0

    // Bayt and Circle show each chat as a soft card; Nile and Ink as flat rows with a hairline between them.
    val style = LocalStyle.current
    val flat = style.style == AppStyle.NILE || style.style == AppStyle.INK
    val shape = Modifier
        .padding(horizontal = 12.dp, vertical = 4.dp)
        .clip(RoundedCornerShape(style.corner))
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
    Box(if (flat) Modifier.drawHairline(MaterialTheme.colorScheme.outlineVariant) else Modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (flat) Modifier.padding(horizontal = 4.dp) else shape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    // TalkBack reads "double-tap and hold to Show options" instead of a silent long-press.
                    onLongClickLabel = stringResource(R.string.a11y_conversation_options)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(
                conversation.title,
                presence = presence,
                isGroup = conversation.isGroup,
                photo = rememberChatPhoto(conversation.id, conversation.isGroup)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (hasUnread && !conversation.isMuted) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (conversation.isPinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = stringResource(R.string.chatlist_pinned),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (conversation.isMuted) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.chatlist_muted),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (activity != null) {
                    ActivityLine(activity, conversation.isGroup, MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = TimeFormat.chatTime(conversation.lastMessageAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasUnread) UnreadBadge(conversation.unreadCount, muted = conversation.isMuted)
            }
        }
        if (menu != null) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = menu.onDismiss) {
                DropdownMenuItem(
                    text = { Text(stringResource(if (conversation.isPinned) R.string.chatlist_unpin else R.string.chatlist_pin)) },
                    onClick = menu.onPin
                )
                DropdownMenuItem(
                    text = { Text(stringResource(if (conversation.isMuted) R.string.chatlist_unmute else R.string.chatlist_mute)) },
                    onClick = menu.onMute
                )
                DropdownMenuItem(
                    text = { Text(stringResource(if (conversation.isArchived) R.string.chatlist_unarchive else R.string.chatlist_archive)) },
                    onClick = menu.onArchive
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.chatlist_delete), color = MaterialTheme.colorScheme.error) },
                    onClick = menu.onRemove
                )
            }
        }
    }
}

/** Entry at the top of the main list that opens the archived chats. Hidden when nothing is archived. */
@Composable
internal fun ArchivedEntry(count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.chatlist_archived),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun EmptyState(hasQuery: Boolean) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (hasQuery) R.string.chatlist_no_results else R.string.chatlist_empty_title),
                style = MaterialTheme.typography.titleMedium
            )
            if (!hasQuery) {
                Text(
                    text = stringResource(R.string.chatlist_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Start a chat: search people and tap one. In "New group" mode the same search picks several
 * people (at least 2) and the group gets a name. Shown as a rounded sheet from the bottom.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun NewChatDialog(
    state: NewChatState,
    onQueryChange: (String) -> Unit,
    onPick: (User) -> Unit,
    onDismiss: () -> Unit,
    onGroupMode: (Boolean) -> Unit = {},
    onGroupNameChange: (String) -> Unit = {},
    onTogglePicked: (User) -> Unit = {},
    onCreateGroup: () -> Unit = {},
    canCreateGroup: Boolean = false
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (state.groupMode) R.string.group_new else R.string.chatlist_new_chat),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                if (state.groupMode) {
                    TextButton(onClick = { onGroupMode(false) }) { Text(stringResource(R.string.group_back_to_chat)) }
                } else {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.chatlist_cancel)) }
                }
            }

            if (state.groupMode) {
                OutlinedTextField(
                    value = state.groupName,
                    onValueChange = onGroupNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.group_name)) },
                    shape = RoundedCornerShape(LocalStyle.current.corner),
                    colors = sheetFieldColors()
                )
                Text(
                    text = if (state.picked.isEmpty()) stringResource(R.string.group_pick_hint)
                    else pluralStringResource(R.plurals.group_picked, state.picked.size, state.picked.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.picked.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.picked.forEach { user ->
                            val remove = stringResource(R.string.a11y_remove_member, user.name)
                            InputChip(
                                selected = true,
                                onClick = { onTogglePicked(user) },
                                label = { Text(user.name) },
                                shape = RoundedCornerShape(50),
                                trailingIcon = {
                                    Icon(Icons.Filled.Close, contentDescription = remove, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            } else {
                // "New group" as a card at the top of the sheet, like a chat row.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(LocalStyle.current.corner))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable { onGroupMode(true) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.group_new),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.chatlist_find_user_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                shape = RoundedCornerShape(LocalStyle.current.corner),
                colors = sheetFieldColors()
            )

            when {
                state.failed -> Text(
                    text = stringResource(R.string.chatlist_search_error),
                    color = MaterialTheme.colorScheme.error
                )
                state.isSearching -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp).align(Alignment.CenterHorizontally),
                    strokeWidth = 2.dp
                )
                state.query.isNotBlank() && state.results.isEmpty() -> Text(
                    text = stringResource(R.string.chatlist_no_users),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                else -> LazyColumn(
                    modifier = Modifier.heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.results, key = { it.id }) { user ->
                        val picked = state.picked.any { it.id == user.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(LocalStyle.current.corner))
                                .background(
                                    if (picked) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .clickable { if (state.groupMode) onTogglePicked(user) else onPick(user) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(user.name, photo = rememberUserPhoto(user.id))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name, style = MaterialTheme.typography.titleMedium)
                                if (user.status.isNotBlank()) {
                                    Text(
                                        text = user.status,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (state.groupMode) {
                                // The whole row is the click target; the box only shows the choice.
                                Checkbox(checked = picked, onCheckedChange = null)
                            }
                        }
                    }
                }
            }

            if (state.groupMode) {
                AuthButton(
                    text = stringResource(R.string.group_create),
                    loading = state.creating,
                    onClick = onCreateGroup,
                    enabled = canCreateGroup
                )
            }
        }
    }
}

/** Rounded fields in the sheet: filled with the card colour, outlined in terracotta while typing. */
@Composable
private fun sheetFieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedBorderColor = Color.Transparent,
    focusedBorderColor = MaterialTheme.colorScheme.primary
)

@Composable
internal fun RemoveChatDialog(
    conversation: Conversation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chatlist_delete_title)) },
        text = { Text("${conversation.title}\n${stringResource(R.string.chatlist_delete_body)}") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.chatlist_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.chatlist_cancel)) }
        }
    )
}

/** Shown at the top of the list while there is no internet. Messages still queue and send later. */
@Composable
fun OfflineBanner(visible: Boolean) {
    AnimatedVisibility(visible = visible) {
        Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.chatlist_offline),
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }   // TalkBack announces it when it appears
            )
        }
    }
}

/** Saved chats could not be read (issue #59): message and a Retry button instead of an empty list. */
@Composable
internal fun ErrorState(onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(R.string.chatlist_error_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.chatlist_error_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onRetry) { Text(stringResource(R.string.chatlist_retry)) }
        }
    }
}

/** Firestore sync failed but the saved chats are still shown: a thin bar with Retry. */
@Composable
fun SyncErrorBar(visible: Boolean, onRetry: () -> Unit) {
    AnimatedVisibility(visible = visible) {
        Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.chatlist_sync_failed),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.chatlist_retry)) }
            }
        }
    }
}

/** A thin line under a flat row, inset to start where the chat name starts. */
private fun Modifier.drawHairline(color: Color): Modifier = drawBehind {
    val inset = 80.dp.toPx()
    val y = size.height - 0.5.dp.toPx()
    val (from, to) = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) 0f to size.width - inset
    else inset to size.width
    drawLine(color, Offset(from, y), Offset(to, y), strokeWidth = 1.dp.toPx())
}
