package com.lafamilia.app.ui.chatlist

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.ContentScale
import com.lafamilia.app.ui.common.rememberChatPhoto
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lafamilia.app.R
import com.lafamilia.app.domain.Conversation
import com.lafamilia.app.domain.FridgeNote
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.ui.theme.LocalStyle
import com.lafamilia.app.util.IntentHelper
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

/**
 * Nile: one calm card instead of the fridge notes. It reads the board items as plain lines and
 * sums up what is waiting in the chats. "Evening digest" from 5 pm, "Today at home" before.
 */
@Composable
fun DigestCard(fridge: List<FridgeNote>, conversations: List<Conversation>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val missing = stringResource(R.string.board_not_installed)
    val evening = remember { LocalTime.now().hour >= 17 }
    val colors = MaterialTheme.colorScheme

    val unreadChats = conversations.filter { it.unreadCount > 0 && !it.isMuted && !it.isArchived }
    val unread = unreadChats.sumOf { it.unreadCount }
    val muted = conversations.count { it.isMuted && !it.isArchived }

    val open = Modifier.clickable(enabled = fridge.isNotEmpty(), role = Role.Button) {
        if (!IntentHelper.openFamilyBoard(context)) Toast.makeText(context, missing, Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(LocalStyle.current.corner))
            .background(colors.surfaceContainerHigh)
            .then(open)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Home, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(if (evening) R.string.digest_evening else R.string.digest_day),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier.semantics { heading() }
            )
        }
        fridge.forEach { note ->
            val (title, body) = noteText(note)
            Text("$title: $body", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
        }
        val chats = pluralStringResource(R.plurals.digest_chats, unreadChats.size, unreadChats.size)
        val summary = buildList {
            add(
                if (unread == 0) stringResource(R.string.digest_caught_up)
                else pluralStringResource(R.plurals.digest_unread, unread, unread, chats)
            )
            if (muted > 0) add(pluralStringResource(R.plurals.digest_muted, muted, muted))
        }.joinToString(" · ")
        Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

/**
 * Circle: the family's faces in a row above the chats, with a ring for who is online.
 * Tap a face to open that chat.
 */
@Composable
fun FamilyStrip(
    people: List<Conversation>,
    presenceOf: (String) -> Flow<Presence?>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val faces = listOf(
        colors.primaryContainer to colors.onPrimaryContainer,
        colors.secondaryContainer to colors.onSecondaryContainer,
        colors.tertiaryContainer to colors.onTertiaryContainer
    )
    val title = stringResource(R.string.family_strip)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = title }
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        people.forEachIndexed { i, person ->
            val presence by remember(person.id) { presenceOf(person.id) }.collectAsStateWithLifecycle(initialValue = null)
            val (bg, fg) = faces[i % faces.size]
            val online = presence == Presence.ONLINE
            Column(
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) { onOpen(person.id) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .border(3.dp, if (online) colors.tertiary else Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    val photo = rememberChatPhoto(person.id, isGroup = false)
                    if (photo != null) {
                        Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Text(
                            text = person.title.trim().firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.titleMedium,
                            color = fg
                        )
                    }
                }
                Text(
                    text = person.title,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Ink: a dark bar at the bottom of the chats that opens the assistant for all of them. */
@Composable
fun AskBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.inverseSurface)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Face, contentDescription = null, tint = colors.inverseOnSurface, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.ask_bar),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.inverseOnSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.ask_bar_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inverseOnSurface.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

