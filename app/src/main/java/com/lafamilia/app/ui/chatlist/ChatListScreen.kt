package com.lafamilia.app.ui.chatlist

import com.lafamilia.app.domain.ActivityRules
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lafamilia.app.util.isOnlineFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R
import com.lafamilia.app.ui.theme.LocalStyle
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.ui.chat.AssistantSheet
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onOpenChat: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ChatListViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val online by remember(context) { context.isOnlineFlow() }.collectAsStateWithLifecycle(initialValue = true)

    // The ViewModel asks to open a chat (after "new chat"); we navigate once, then clear the request.
    LaunchedEffect(state.openChatId) {
        state.openChatId?.let { conversationId ->
            onOpenChat(conversationId)
            viewModel.onChatOpened()
        }
    }

    // Each style has its own top of the list: Bayt the fridge notes, Nile a digest card,
    // Circle the family's faces, Ink nothing but the chats (and an "Ask" bar at the bottom).
    val style = LocalStyle.current.style
    val mainList = !state.showArchived && state.query.isBlank() && !state.isLoading && !state.loadFailed
    var askOpen by rememberSaveable { mutableStateOf(false) }

    // In the Archived section, the system back button returns to the main list.
    BackHandler(enabled = state.showArchived) { viewModel.showArchived(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.showArchived) R.string.chatlist_archived else R.string.app_name))
                },
                navigationIcon = {
                    if (state.showArchived) {
                        IconButton(onClick = { viewModel.showArchived(false) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.chatlist_back))
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenProfile) {
                        Icon(Icons.Default.Person, contentDescription = stringResource(R.string.chatlist_profile))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.chatlist_settings))
                    }
                }
            )
        },
        bottomBar = {
            if (style == AppStyle.INK && !state.showArchived) AskBar(onClick = { askOpen = true })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openNewChat,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.chatlist_new_chat))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OfflineBanner(visible = !online)
            // Offline already has its own banner; this one is for real sync errors.
            SyncErrorBar(visible = online && state.syncFailed && !state.loadFailed, onRetry = viewModel::retry)
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.chatlist_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.chatlist_search_hint)) },
                singleLine = true,
                // Bayt: a soft rounded field like the chat cards, outlined only while typing.
                shape = RoundedCornerShape(LocalStyle.current.corner),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )

            val visible = state.visibleConversations
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.loadFailed -> ErrorState(onRetry = viewModel::retry)
                visible.isEmpty() && (state.showArchived || state.archivedCount == 0) ->
                    EmptyState(hasQuery = state.query.isNotBlank())
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    when (style) {
                        AppStyle.BAYT -> if (state.showFridge) {
                            item(key = "fridge") { FridgeStrip(state.fridge) }
                        }
                        AppStyle.NILE -> if (mainList) {
                            item(key = "digest") { DigestCard(state.fridge, state.conversations) }
                        }
                        AppStyle.CIRCLE -> {
                            val people = state.conversations.filter { !it.isGroup && !it.isArchived }
                            if (mainList && people.isNotEmpty()) {
                                item(key = "family") { FamilyStrip(people, viewModel::presenceOf, onOpenChat) }
                            }
                        }
                        AppStyle.INK -> Unit
                    }
                    if (!state.showArchived && state.archivedCount > 0) {
                        item(key = "archived-entry") {
                            ArchivedEntry(count = state.archivedCount, onClick = { viewModel.showArchived(true) })
                            HorizontalDivider()
                        }
                    }
                    items(visible, key = { it.id }) { conversation ->
                        val presence by remember(conversation.id) { viewModel.presenceOf(conversation.id) }
                            .collectAsStateWithLifecycle(initialValue = null)
                        val activity by remember(conversation.id) { viewModel.activityOf(conversation.id) }
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        ConversationRow(
                            conversation = conversation,
                            presence = presence,
                            activity = ActivityRules.summary(activity),
                            onClick = { onOpenChat(conversation.id) },
                            onLongClick = { viewModel.openMenu(conversation) },
                            menuOpen = state.menuFor?.id == conversation.id,
                            menu = ConversationMenuActions(
                                onPin = viewModel::togglePin,
                                onMute = viewModel::toggleMute,
                                onArchive = viewModel::toggleArchive,
                                onRemove = viewModel::removeFromMenu,
                                onDismiss = viewModel::closeMenu
                            )
                        )
                    }
                }
            }
        }
    }

    state.newChat?.let { newChat ->
        NewChatDialog(
            state = newChat,
            onQueryChange = viewModel::onUserQueryChange,
            onPick = viewModel::startChatWith,
            onDismiss = viewModel::closeNewChat,
            onGroupMode = viewModel::setGroupMode,
            onGroupNameChange = viewModel::onGroupNameChange,
            onTogglePicked = viewModel::togglePicked,
            onCreateGroup = viewModel::createGroup,
            canCreateGroup = viewModel.canCreateGroup(newChat)
        )
    }

    if (askOpen) AssistantSheet(conversationId = null, onDismiss = { askOpen = false })

    state.pendingDelete?.let { conversation ->
        RemoveChatDialog(
            conversation = conversation,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::cancelDelete
        )
    }
}
