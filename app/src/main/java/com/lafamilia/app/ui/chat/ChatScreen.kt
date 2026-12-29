package com.lafamilia.app.ui.chat

import com.lafamilia.app.domain.ActivityRules
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.FilledTonalIconButton
import androidx.core.content.ContextCompat
import com.lafamilia.app.domain.VoiceRules
import com.lafamilia.app.ui.common.MediaIcons
import com.lafamilia.app.ui.common.PhotoChoice
import com.lafamilia.app.ui.common.PhotoSourceSheet
import com.lafamilia.app.ui.common.rememberPhotoPicker
import com.lafamilia.app.util.ImageShrink
import com.lafamilia.app.util.VoiceRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.lafamilia.app.push.Notifier
import com.lafamilia.app.push.OpenChat
import androidx.compose.ui.platform.LocalContext
import com.lafamilia.app.ui.common.rememberChatPhoto
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.Face
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.lafamilia.app.agent.ToneOption
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R
import com.lafamilia.app.util.IntentHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: String,
    onBack: () -> Unit,
    onOpenGroupInfo: (String) -> Unit = {},
    viewModel: ChatViewModel = viewModel(
        key = "chat-$conversationId",
        factory = ChatViewModel.factory(conversationId)
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val boardMissing = stringResource(R.string.board_not_installed)
    val listState = rememberLazyListState()
    var showAssistant by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedText = stringResource(R.string.chat_deleted)
    val undoText = stringResource(R.string.chat_undo)

    // A message was deleted: offer Undo. Delete for real only if the snackbar closes without it.
    LaunchedEffect(state.recentlyDeleted) {
        if (state.recentlyDeleted == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(deletedText, actionLabel = undoText, duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete() else viewModel.commitDelete()
    }

    // Scroll to the newest message whenever the list grows.
    LaunchedEffect(state.visibleMessages.size) {
        if (state.visibleMessages.isNotEmpty()) listState.animateScrollToItem(state.visibleMessages.lastIndex)
    }

    // Leaving the chat clears our "typing..." on the other phone.
    DisposableEffect(viewModel) { onDispose { viewModel.onScreenClosed() } }
    // ---- photos and voice notes
    var choosingPhoto by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberPhotoPicker { uri ->
        viewModel.sendPhoto {
            withContext(Dispatchers.Default) {
                ImageShrink.load(context, uri, ImageShrink.PHOTO_SIDE)?.let { Triple(ImageShrink.jpeg(it, ImageShrink.PHOTO_MAX_BYTES), it.width, it.height) }
            }
        }
    }
    val recorder = remember { VoiceRecorder(context.applicationContext) }
    var recordingMs by remember { mutableStateOf<Long?>(null) }
    val micDenied = stringResource(R.string.voice_need_mic)
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, micDenied, Toast.LENGTH_LONG).show()
    }
    LaunchedEffect(recordingMs != null) {
        while (recordingMs != null) {
            recorder.sample()
            recordingMs = recorder.elapsedMs
            if (recorder.elapsedMs >= VoiceRules.MAX_MS) {
                // Long enough: send what we have.
                val done = recorder.stop()
                recordingMs = null
                viewModel.recordingEnded(done?.file?.readBytes(), done?.durationMs ?: 0, done?.waveform.orEmpty())
                done?.file?.delete()
            }
            delay(100)
        }
    }
    DisposableEffect(recorder) { onDispose { recorder.cancel() } }
    val onRecordStart = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            askMic.launch(Manifest.permission.RECORD_AUDIO)
        } else if (recordingMs == null && recorder.start()) {
            recordingMs = 0L
            viewModel.recordingStarted()
        }
    }
    val onRecordEnd = { cancelled: Boolean ->
        if (recordingMs != null) {
            recordingMs = null
            if (cancelled) {
                recorder.cancel()
                viewModel.recordingEnded(null, 0, emptyList())
            } else {
                val done = recorder.stop()
                viewModel.recordingEnded(done?.file?.readBytes(), done?.durationMs ?: 0, done?.waveform.orEmpty())
                done?.file?.delete()
            }
        }
    }
    val mediaFailed = stringResource(R.string.photo_failed)
    LaunchedEffect(state.mediaFailed) {
        if (state.mediaFailed) {
            Toast.makeText(context, mediaFailed, Toast.LENGTH_SHORT).show()
            viewModel.mediaErrorShown()
        }
    }

    // While this chat is open its messages need no notification, and old ones can go.
    val appContext = LocalContext.current.applicationContext
    DisposableEffect(conversationId) {
        OpenChat.visible = conversationId
        Notifier.cancel(appContext, conversationId)
        onDispose { if (OpenChat.visible == conversationId) OpenChat.visible = null }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    val you = stringResource(R.string.group_you)
                    val openInfo = stringResource(R.string.group_open_info)
                    // In a group, tapping the name opens the group info screen.
                    Box(
                        if (state.isGroup) Modifier.clickable(onClickLabel = openInfo) { onOpenGroupInfo(conversationId) }
                        else Modifier
                    ) {
                        ChatTitle(
                            title = state.title.ifBlank { stringResource(R.string.app_name) },
                            presence = state.otherPresence,
                            activity = ActivityRules.summary(state.activity),
                            photo = rememberChatPhoto(conversationId, state.isGroup),
                            verified = com.lafamilia.app.ui.common.rememberChatVerified(conversationId, state.isGroup),
                            members = if (state.isGroup) (state.memberNames + you).joinToString(", ") else null,
                            isGroup = state.isGroup
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.chat_back))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleSearch) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.ai_smart_search))
                    }
                    IconButton(onClick = viewModel::openAlbum) {
                        Icon(MediaIcons.Gallery, contentDescription = stringResource(R.string.album_open))
                    }
                    if (state.isGroup) {
                        IconButton(onClick = { onOpenGroupInfo(conversationId) }) {
                            Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.group_open_info))
                        }
                    }
                    IconButton(onClick = { showAssistant = true }) {
                        Icon(Icons.Filled.Face, contentDescription = stringResource(R.string.assistant_open))
                    }
                },
                // Bayt: the header sits on the warm card colour, like the chat cards.
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            )
        },
        bottomBar = {
            if (!state.canSend) {
                LockedComposer()
            } else {
                Composer(
                    draft = state.draft,
                    isEditing = state.editing != null,
                    replyingToLabel = state.replyingTo?.let { reply ->
                        val sender = reply.senderName.ifBlank {
                            if (reply.senderId == state.currentUserId) stringResource(R.string.group_you) else state.title
                        }
                        stringResource(R.string.chat_replying_to, sender) to reply.body.ifBlank { reply.kind.name }
                    },
                    isRewriting = state.isRewriting,
                    onDraftChange = viewModel::onDraftChange,
                    onSend = viewModel::submit,
                    onCancelEdit = viewModel::cancelEdit,
                    onCancelReply = viewModel::cancelReply,
                    onRewriteTone = viewModel::rewriteDraft,
                    onAttach = { choosingPhoto = true },
                    onCamera = photoPicker::takePhoto,
                    recordingMs = recordingMs,
                    onRecordStart = onRecordStart,
                    onRecordEnd = onRecordEnd
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Collapsible AI Semantic Smart Search bar
            if (state.searchOpen) {
                Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.ai_smart_search_hint)) },
                            shape = RoundedCornerShape(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        TextButton(onClick = viewModel::runSmartSearch, enabled = !state.isSearchingAi && state.searchQuery.isNotBlank()) {
                            Text(stringResource(R.string.ai_smart_search))
                        }
                        IconButton(onClick = viewModel::toggleSearch) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chat_cancel))
                        }
                    }
                }
                if (state.isSearchingAi) LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            // AI Catch Me Up banner / 3-bullet summary card
            if (state.showCatchUpBanner) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = !state.catchUpLoading) { viewModel.catchMeUp() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.catchUpLoading) stringResource(R.string.ai_catch_up_loading)
                            else "✨ ${stringResource(R.string.ai_catch_up_banner)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        IconButton(onClick = viewModel::dismissCatchUp, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chat_cancel))
                        }
                    }
                }
            } else if (state.catchUpSummary != null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.ai_catch_up_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            IconButton(onClick = viewModel::dismissCatchUp, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chat_cancel))
                            }
                        }
                        Text(
                            text = state.catchUpSummary.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            if (state.visibleMessages.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (state.searchOpen && state.searchResultIds != null) stringResource(R.string.ai_smart_search_empty)
                        else stringResource(R.string.chat_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)
                ) {
                    items(state.visibleMessages, key = { it.id }) { message ->
                        val mine = ChatRules.isMine(message, state.currentUserId)
                        val msgExtras = state.extras[message.id]
                        val reactionCounts = remember(msgExtras?.reactions) {
                            msgExtras?.reactions.orEmpty().values.groupingBy { it }.eachCount().entries
                                .sortedByDescending { it.value }.map { it.key to it.value }
                        }
                        MessageBubble(
                            message = message,
                            mine = mine,
                            onLongClick = { viewModel.select(message) },
                            onRetry = { if (ChatRules.canRetry(message, state.currentUserId)) viewModel.retry(message) },
                            loadMedia = viewModel::loadMedia,
                            onOpenPhoto = { viewing = it },
                            onReply = { viewModel.startReply(message) },
                            replyTo = msgExtras?.replyTo,
                            reactions = reactionCounts,
                            onToggleReaction = { emoji -> viewModel.toggleReaction(message.id, emoji) },
                            translation = state.translations[message.id],
                            isTranslating = message.id in state.translatingIds,
                            onDismissTranslation = { viewModel.dismissTranslation(message.id) },
                            transcription = state.transcriptions[message.id],
                            isTranscribing = message.id in state.transcribingIds,
                            onTranscribeVoice = { viewModel.transcribeVoice(message) }
                        )
                    }
                }
            }
        }
    }

    state.selected?.let { selected ->
        MessageActionsDialog(
            canModify = ChatRules.canModify(selected, state.currentUserId),
            canTranslate = selected.body.isNotBlank(),
            onReact = { emoji -> viewModel.toggleReaction(selected.id, emoji) },
            onReply = { viewModel.startReply(selected) },
            onTranslate = { viewModel.translateMessage(selected) },
            onAddToBoard = {
                viewModel.dismissMenu()
                if (!IntentHelper.addToFamilyBoard(context, selected.body, conversationId)) {
                    Toast.makeText(context, boardMissing, Toast.LENGTH_SHORT).show()
                }
            },
            onEdit = viewModel::startEdit,
            onDelete = viewModel::askDelete,
            onDismiss = viewModel::dismissMenu
        )
    }
    if (state.albumOpen) {
        FamilyAlbumSheet(
            messages = state.messages,
            loadMedia = viewModel::loadMedia,
            onOpenPhoto = { path ->
                viewModel.closeAlbum()
                viewing = path
            },
            onDismiss = viewModel::closeAlbum
        )
    }
    if (state.pendingDelete != null) {
        DeleteMessageDialog(onConfirm = viewModel::confirmDelete, onDismiss = viewModel::cancelDelete)
    }
    if (choosingPhoto) {
        PhotoSourceSheet(
            title = stringResource(R.string.photo_send),
            choices = listOf(
                PhotoChoice(MediaIcons.Camera, stringResource(R.string.photo_take), photoPicker::takePhoto),
                PhotoChoice(MediaIcons.Gallery, stringResource(R.string.photo_choose), photoPicker::chooseFromGallery)
            ),
            hint = stringResource(R.string.photo_send_hint),
            onDismiss = { choosingPhoto = false }
        )
    }
    viewing?.let { PhotoViewer(it) { viewing = null } }
    if (showAssistant) {
        AssistantSheet(conversationId = conversationId, onDismiss = { showAssistant = false })
    }
}

/** Shown instead of the text field when only admins can write in this group. */
@Composable
private fun LockedComposer() {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Text(
            text = stringResource(R.string.group_locked_composer),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)
        )
    }
}

@Composable
private fun Composer(
    draft: String,
    isEditing: Boolean,
    replyingToLabel: Pair<String, String>? = null,
    isRewriting: Boolean = false,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancelEdit: () -> Unit,
    onCancelReply: () -> Unit = {},
    onRewriteTone: (ToneOption) -> Unit = {},
    onAttach: () -> Unit = {},
    onCamera: () -> Unit = {},
    recordingMs: Long? = null,
    onRecordStart: () -> Unit = {},
    onRecordEnd: (cancelled: Boolean) -> Unit = {}
) {
    var toneMenuOpen by remember { mutableStateOf(false) }
    Surface(tonalElevation = 3.dp) {
        // Clear of the gesture bar; while the keyboard is up the screen's imePadding already covers it.
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            if (isRewriting) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (isEditing) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.chat_editing),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onCancelEdit) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chat_cancel))
                    }
                }
            } else if (replyingToLabel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = replyingToLabel.first,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = replyingToLabel.second,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = onCancelReply) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chat_cancel))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (recordingMs != null) {
                    RecordingBar(recordingMs, Modifier.weight(1f))
                } else {
                    if (!isEditing) {
                        FilledTonalIconButton(onClick = onAttach, modifier = Modifier.size(44.dp)) {
                            Icon(MediaIcons.Attach, contentDescription = stringResource(R.string.photo_send))
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(stringResource(R.string.chat_hint)) },
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        shape = RoundedCornerShape(24.dp),
                        colors = pillFieldColors(),
                        trailingIcon = {
                            if (draft.isNotBlank()) {
                                Box {
                                    IconButton(onClick = { toneMenuOpen = true }, enabled = !isRewriting) {
                                        Icon(Icons.Filled.Star, contentDescription = stringResource(R.string.ai_rewrite))
                                    }
                                    DropdownMenu(expanded = toneMenuOpen, onDismissRequest = { toneMenuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.ai_rewrite_warmer)) },
                                            onClick = { toneMenuOpen = false; onRewriteTone(ToneOption.WARMER) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.ai_rewrite_formal)) },
                                            onClick = { toneMenuOpen = false; onRewriteTone(ToneOption.FORMAL) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.ai_rewrite_shorter)) },
                                            onClick = { toneMenuOpen = false; onRewriteTone(ToneOption.SHORTER) }
                                        )
                                    }
                                }
                            } else if (!isEditing) {
                                IconButton(onClick = onCamera) {
                                    Icon(MediaIcons.Camera, contentDescription = stringResource(R.string.photo_take))
                                }
                            }
                        }
                    )
                }
                Spacer(Modifier.width(8.dp))
                // Nothing typed: the mic (hold to record). Something typed or editing: send.
                if (draft.isBlank() && !isEditing) {
                    RecordButton(recording = recordingMs != null, onStart = onRecordStart, onEnd = onRecordEnd)
                } else {
                    SendButton(onClick = onSend, enabled = draft.isNotBlank(), label = stringResource(R.string.chat_send))
                }
            }
        }
    }
}

/** Bayt message field: a pill on the sand background, outlined only while typing. */
@Composable
internal fun pillFieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedBorderColor = MaterialTheme.colorScheme.primary
)

/** Round terracotta send button. Greyed out while there is nothing to send. */
@Composable
internal fun SendButton(onClick: () -> Unit, enabled: Boolean, label: String) {
    FilledIconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp)) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = label)
    }
}
