package com.lafamilia.app.ui.group

import com.lafamilia.app.ui.common.rememberUserPhoto
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R
import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.ui.chatlist.Avatar
import java.text.DateFormat
import java.util.Date
import com.lafamilia.app.ui.theme.LocalStyle

/**
 * Group info: name, description and who created it; the members with their roles;
 * admin actions (add, remove, make admin); group settings; mute; leave.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInfoScreen(
    conversationId: String,
    onBack: () -> Unit,
    onLeft: () -> Unit,
    viewModel: GroupInfoViewModel = viewModel(
        key = "group-$conversationId",
        factory = GroupInfoViewModel.factory(conversationId)
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failedText = stringResource(R.string.group_action_failed)

    LaunchedEffect(state.left) { if (state.left) onLeft() }
    LaunchedEffect(state.failed) {
        if (state.failed) {
            snackbar.showSnackbar(failedText)
            viewModel.onFailureShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.group_info_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.chat_back))
                    }
                }
            )
        }
    ) { padding ->
        val group = state.group
        if (group == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (state.isLoading) CircularProgressIndicator()
            }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item { Header(group, state, viewModel) }
            item {
                SectionTitle(pluralStringResource(R.plurals.group_members_count, group.members.size, group.members.size))
            }
            item {
                CardSection {
                    if (state.isAdmin) {
                        ActionRow(
                            text = stringResource(R.string.group_add_members),
                            onClick = viewModel::openAddMembers,
                            icon = {
                                Box(
                                    Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        )
                    }
                    state.members.forEach { member ->
                        key(member.id) {
                            MemberRow(
                                member = member,
                                isYou = member.id == state.currentUserId,
                                canManage = state.isAdmin,
                                menuOpen = state.memberMenu?.id == member.id,
                                onClick = { viewModel.openMemberMenu(member) },
                                onToggleAdmin = viewModel::toggleAdmin,
                                onRemove = viewModel::askRemove,
                                onDismissMenu = viewModel::closeMemberMenu
                            )
                        }
                    }
                }
            }
            if (state.isAdmin) {
                item { SectionTitle(stringResource(R.string.group_settings)) }
                item {
                    CardSection {
                        SwitchRow(stringResource(R.string.group_only_admins_edit), group.onlyAdminsEdit, viewModel::setOnlyAdminsEdit)
                        SwitchRow(stringResource(R.string.group_only_admins_send), group.onlyAdminsSend, viewModel::setOnlyAdminsSend)
                    }
                }
            }
            item { Spacer(Modifier.size(12.dp)) }
            item {
                CardSection {
                    SwitchRow(stringResource(R.string.group_mute), group.muted, viewModel::setMuted)
                    ActionRow(
                        text = stringResource(R.string.group_leave),
                        onClick = viewModel::askLeave,
                        danger = true,
                        icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                    )
                }
            }
            item { Spacer(Modifier.size(24.dp)) }
        }
    }

    Dialogs(state, viewModel)
}

@Composable
private fun Header(group: GroupInfo, state: GroupInfoUiState, viewModel: GroupInfoViewModel) {
    val you = stringResource(R.string.group_you)
    val creator = if (group.createdBy == state.currentUserId) you
    else group.members.firstOrNull { it.id == group.createdBy }?.name.orEmpty()
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Avatar(group.name, modifier = Modifier.size(88.dp), isGroup = true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(group.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            if (state.canEditInfo) {
                IconButton(onClick = viewModel::startRename) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.group_edit_name))
                }
            }
        }
        Text(
            pluralStringResource(R.plurals.group_members_count, group.members.size, group.members.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        when {
            group.description.isNotBlank() -> Text(
                text = group.description,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = if (state.canEditInfo) Modifier.clickable(onClick = viewModel::startDescription) else Modifier
            )
            state.canEditInfo -> TextButton(onClick = viewModel::startDescription) {
                Text(stringResource(R.string.group_add_description))
            }
        }
        if (creator.isNotBlank() && group.createdAt > 0) {
            val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(group.createdAt))
            Text(
                stringResource(R.string.group_created_by, creator, date),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** One rounded card on the sand background holding a group of rows, like the Settings screen. */
@Composable
private fun CardSection(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalStyle.current.corner))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 4.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp).semantics { heading() }
    )
}

@Composable
private fun ActionRow(text: String, onClick: () -> Unit, icon: @Composable () -> Unit, danger: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun MemberRow(
    member: GroupMember,
    isYou: Boolean,
    canManage: Boolean,
    menuOpen: Boolean,
    onClick: () -> Unit,
    onToggleAdmin: () -> Unit,
    onRemove: () -> Unit,
    onDismissMenu: () -> Unit
) {
    val clickable = canManage && !isYou
    val options = stringResource(R.string.group_member_options)
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (clickable) Modifier.clickable(onClickLabel = options, onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(member.name, photo = rememberUserPhoto(member.id))
            Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isYou) stringResource(R.string.group_you) else member.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (com.lafamilia.app.ui.common.rememberVerified(member.id)) {
                    Spacer(Modifier.width(6.dp))
                    com.lafamilia.app.ui.common.VerifiedTick(15.dp)
                }
            }
            if (member.isAdmin) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        stringResource(R.string.group_admin),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = onDismissMenu) {
            DropdownMenuItem(
                text = { Text(stringResource(if (member.isAdmin) R.string.group_dismiss_admin else R.string.group_make_admin)) },
                onClick = onToggleAdmin
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.group_remove_member), color = MaterialTheme.colorScheme.error) },
                onClick = onRemove
            )
        }
    }
}

@Composable
private fun Dialogs(state: GroupInfoUiState, viewModel: GroupInfoViewModel) {
    val group = state.group ?: return
    state.editingName?.let { text ->
        TextDialog(
            title = stringResource(R.string.group_edit_name),
            value = text,
            onChange = viewModel::onNameChange,
            onSave = viewModel::saveName,
            onDismiss = viewModel::cancelEdit,
            singleLine = true,
            canSave = text.isNotBlank()
        )
    }
    state.editingDescription?.let { text ->
        TextDialog(
            title = stringResource(R.string.group_edit_description),
            value = text,
            onChange = viewModel::onDescriptionChange,
            onSave = viewModel::saveDescription,
            onDismiss = viewModel::cancelEdit,
            singleLine = false,
            canSave = true
        )
    }
    state.addMembers?.let { add ->
        AddMembersDialog(add, viewModel)
    }
    state.confirmRemove?.let { member ->
        AlertDialog(
            onDismissRequest = viewModel::cancelRemove,
            title = { Text(stringResource(R.string.group_remove_title, member.name)) },
            text = { Text(stringResource(R.string.group_remove_body)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRemove) {
                    Text(stringResource(R.string.group_remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelRemove) { Text(stringResource(R.string.group_cancel)) } }
        )
    }
    if (state.confirmLeave) {
        AlertDialog(
            onDismissRequest = viewModel::cancelLeave,
            title = { Text(stringResource(R.string.group_leave_title, group.name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.group_leave_body))
                    state.nextAdminIfYouLeave?.let { Text(stringResource(R.string.group_leave_next_admin, it)) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmLeave) {
                    Text(stringResource(R.string.group_leave_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelLeave) { Text(stringResource(R.string.group_cancel)) } }
        )
    }
}

@Composable
private fun TextDialog(
    title: String,
    value: String,
    onChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    singleLine: Boolean,
    canSave: Boolean
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                minLines = if (singleLine) 1 else 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = { Button(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.group_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.group_cancel)) } }
    )
}

@Composable
private fun AddMembersDialog(add: AddMembersState, viewModel: GroupInfoViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::closeAddMembers,
        title = { Text(stringResource(R.string.group_add_members)) },
        text = {
            Column {
                OutlinedTextField(
                    value = add.query,
                    onValueChange = viewModel::onAddQueryChange,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.group_search_people)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.size(12.dp))
                when {
                    add.failed -> Text(stringResource(R.string.chatlist_search_error), color = MaterialTheme.colorScheme.error)
                    add.isSearching -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    add.query.isNotBlank() && add.results.isEmpty() -> Text(stringResource(R.string.chatlist_no_users))
                    else -> LazyColumn(Modifier.heightIn(max = 280.dp)) {
                        items(add.results, key = { it.id }) { user ->
                            val picked = add.picked.any { it.id == user.id }
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleAddPick(user) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Avatar(user.name, photo = rememberUserPhoto(user.id))
                                Spacer(Modifier.width(12.dp))
                                Text(user.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Checkbox(checked = picked, onCheckedChange = null)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = viewModel::confirmAdd, enabled = add.picked.isNotEmpty()) { Text(stringResource(R.string.group_add)) }
        },
        dismissButton = { TextButton(onClick = viewModel::closeAddMembers) { Text(stringResource(R.string.group_cancel)) } }
    )
}
