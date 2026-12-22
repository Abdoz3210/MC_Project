package com.lafamilia.app.ui.chatlist

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lafamilia.app.R
import com.lafamilia.app.domain.FridgeNote
import com.lafamilia.app.ui.theme.LocalStyle
import com.lafamilia.app.ui.theme.NoteInk
import com.lafamilia.app.ui.theme.NotePaper
import com.lafamilia.app.util.IntentHelper
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** "On the fridge today": family board items as paper notes above the chats. Tap opens the board. */
@Composable
fun FridgeStrip(notes: List<FridgeNote>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val missing = stringResource(R.string.board_not_installed)
    val open = {
        if (!IntentHelper.openFamilyBoard(context)) Toast.makeText(context, missing, Toast.LENGTH_SHORT).show()
    }

    Column(modifier = modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)) {
        Text(
            text = stringResource(R.string.fridge_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            notes.forEachIndexed { i, note ->
                val (title, body) = noteText(note)
                PaperNote(
                    title = title,
                    body = body,
                    paperIndex = i,
                    tilt = if (i % 2 == 0) -2f else 1.5f,
                    onClick = open
                )
            }
        }
    }
}

@Composable
internal fun noteText(note: FridgeNote): Pair<String, String> = when (note) {
    is FridgeNote.ToBuy -> {
        val list = note.items.joinToString("، ".takeIf { isArabic() } ?: ", ")
        val more = if (note.more > 0) " " + pluralStringResource(R.plurals.fridge_more, note.more, note.more) else ""
        stringResource(R.string.fridge_to_buy) to list + more
    }
    is FridgeNote.Event -> {
        val day = if (note.isToday) stringResource(R.string.fridge_today)
        else Instant.ofEpochMilli(note.at).atZone(ZoneId.systemDefault()).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        day to note.text
    }
    is FridgeNote.Note -> {
        val by = note.by.ifBlank { stringResource(R.string.fridge_note) }
        by to note.text
    }
}

private fun isArabic() = Locale.getDefault().language == "ar"

@Composable
private fun PaperNote(title: String, body: String, paperIndex: Int, tilt: Float, onClick: () -> Unit) {
    val paper = NotePaper[paperIndex % NotePaper.size]
    val label = "$title: $body"
    Box(
        modifier = Modifier
            .rotate(tilt)
            .width(168.dp)
            .heightIn(min = 96.dp)
            .shadow(3.dp, RoundedCornerShape(4.dp))
            .background(paper, RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp)
    ) {
        // The magnet holding the note.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 0.dp)
                .size(12.dp)
                .shadow(1.dp, CircleShape)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
        Column(modifier = Modifier.padding(top = 10.dp)) {
            Text(title, fontFamily = LocalStyle.current.noteFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp, color = NoteInk, maxLines = 1)
            Text(body, fontFamily = LocalStyle.current.noteFont, fontSize = 16.sp, lineHeight = 22.sp, color = NoteInk, maxLines = 3)
        }
    }
}
