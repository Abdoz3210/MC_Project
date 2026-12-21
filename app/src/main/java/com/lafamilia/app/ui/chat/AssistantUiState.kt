package com.lafamilia.app.ui.chat

import com.lafamilia.app.agent.PendingAction

/** Everything the assistant sheet shows. */
data class AssistantUiState(
    /** What the user is typing in the sheet. */
    val input: String = "",
    /** True while the agent is thinking (shows a spinner). */
    val isLoading: Boolean = false,
    /** The agent's last answer, or null before the first question. */
    val answer: String? = null,
    /** Tools the agent used for that answer, e.g. ["read_messages"]. */
    val steps: List<String> = emptyList(),
    /** A message the agent wants to send; nothing is sent until the user taps Send. */
    val pending: PendingAction? = null,
    /** True after the user confirmed, to show "Sent". */
    val sent: Boolean = false,
    /** True when the request failed (no internet, AI Logic not enabled, quota). */
    val error: Boolean = false
)
