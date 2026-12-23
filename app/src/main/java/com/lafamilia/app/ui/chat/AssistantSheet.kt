package com.lafamilia.app.ui.chat

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R
import com.lafamilia.app.ui.common.BaytOutlinedButton
import com.lafamilia.app.agent.ChatAgent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantSheet(
    /** The chat on screen, or null when it is opened from the chat list (it then works across all chats). */
    conversationId: String?,
    onDismiss: () -> Unit,
    viewModel: AssistantViewModel = viewModel(
        key = "assistant-${conversationId ?: "all"}",
        factory = AssistantViewModel.factory(conversationId)
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summarise = stringResource(R.string.assistant_prompt_summarise)
    val draftReply = stringResource(R.string.assistant_prompt_reply)
    val missed = stringResource(R.string.assistant_prompt_missed)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.assistant_title), style = MaterialTheme.typography.titleLarge)

            // Quick actions
            if (conversationId == null) {
                BaytOutlinedButton(onClick = { viewModel.ask(missed) }, enabled = !state.isLoading, fullWidth = false) {
                    Text(stringResource(R.string.assistant_missed))
                }
            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BaytOutlinedButton(onClick = { viewModel.ask(summarise) }, enabled = !state.isLoading, fullWidth = false) {
                    Text(stringResource(R.string.assistant_summarise))
                }
                BaytOutlinedButton(onClick = { viewModel.ask(draftReply) }, enabled = !state.isLoading, fullWidth = false) {
                    Text(stringResource(R.string.assistant_draft_reply))
                }
            }

            // Free question
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = viewModel::onInputChange,
                    modifier = Modifier.weight(1f).testTag("assistant_input"),
                    placeholder = { Text(stringResource(if (conversationId == null) R.string.assistant_hint_all else R.string.assistant_hint)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    colors = pillFieldColors()
                )
                Spacer(Modifier.width(8.dp))
                SendButton(
                    onClick = { viewModel.ask() },
                    enabled = state.input.isNotBlank() && !state.isLoading,
                    label = stringResource(R.string.assistant_ask)
                )
            }

            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            if (state.error) {
                Text(stringResource(R.string.assistant_error), color = MaterialTheme.colorScheme.error)
            }

            state.answer?.let { answer ->
                Text(answer, style = MaterialTheme.typography.bodyLarge)
            }

            // Which tools the agent used, as one plain line: shows that it acted, not just chatted.
            if (state.steps.isNotEmpty()) {
                val names = state.steps.distinct().map { stringResource(stepLabel(it)) }
                Text(
                    text = stringResource(R.string.assistant_steps, names.joinToString(" · ")),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Draft waiting for confirmation
            state.pending?.let { pending ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.assistant_confirm_title), style = MaterialTheme.typography.labelLarge)
                        Text(pending.description)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = viewModel::confirm) { Text(stringResource(R.string.assistant_send)) }
                            BaytOutlinedButton(onClick = viewModel::discard, fullWidth = false) { Text(stringResource(R.string.assistant_discard)) }
                        }
                    }
                }
            }

            if (state.sent) {
                Text(stringResource(R.string.assistant_sent), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** A readable name for each tool the assistant can use. */
private fun stepLabel(tool: String): Int = when (tool) {
    ChatAgent.LIST_CONVERSATIONS -> R.string.assistant_step_list
    ChatAgent.READ_MESSAGES -> R.string.assistant_step_read
    ChatAgent.SEARCH_USERS -> R.string.assistant_step_search
    ChatAgent.SEND_MESSAGE -> R.string.assistant_step_draft
    else -> R.string.assistant_step_start_chat
}
