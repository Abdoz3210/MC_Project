package com.lafamilia.app.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.agent.ChatAiTools
import com.lafamilia.app.domain.Message
import java.text.DateFormat
import java.util.Date

/**
 * Family Album sheet: collects every photo shared in the conversation, grouped by date,
 * and opens any photo full-screen on tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FamilyAlbumSheet(
    messages: List<Message>,
    loadMedia: suspend (Message) -> String?,
    onOpenPhoto: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val grouped = remember(messages) {
        val formatter = DateFormat.getDateInstance(DateFormat.MEDIUM)
        ChatAiTools.albumPhotos(messages).groupBy { formatter.format(Date(it.createdAt)) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 560.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.album_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            if (grouped.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.album_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    grouped.forEach { (dateLabel, photos) ->
                        item(key = "header-$dateLabel") {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(photos, key = { it.id }) { photoMsg ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PhotoContent(photoMsg, loadMedia, onOpenPhoto)
                                if (photoMsg.body.isNotBlank()) {
                                    Text(
                                        text = photoMsg.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
