package com.lafamilia.app.ui.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lafamilia.app.AppGraph
import com.lafamilia.app.agent.ChatAgent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Connects the assistant sheet of one chat to the shared [ChatAgent]. */
class AssistantViewModel(
    private val conversationId: String?,
    private val agent: ChatAgent
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value) }
    }

    /** Sends [request] (or what is typed) to the agent. The chat on screen is passed as context. */
    fun ask(request: String = _uiState.value.input) {
        val text = request.trim()
        if (text.isEmpty() || _uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = false, sent = false, answer = null, steps = emptyList(), pending = null) }
        viewModelScope.launch {
            try {
                val result = agent.ask(text, openConversationId = conversationId)
                _uiState.update {
                    it.copy(isLoading = false, input = "", answer = result.text, steps = result.steps, pending = result.pending)
                }
            } catch (e: CancellationException) {
                throw e                      // the sheet was closed: stop quietly
            } catch (e: Exception) {
                // The screen shows a short message; the real reason goes to Logcat for debugging.
                Log.w(TAG, "Assistant request failed", e)
                _uiState.update { it.copy(isLoading = false, error = true) }
            }
        }
    }

    /** The user tapped Send on the draft: only now does the agent act. */
    fun confirm() {
        val action = _uiState.value.pending ?: return
        _uiState.update { it.copy(pending = null, sent = true) }
        viewModelScope.launch { agent.confirm(action) }
    }

    /** The user tapped Discard: drop the draft, send nothing. */
    fun discard() {
        _uiState.update { it.copy(pending = null) }
    }

    companion object {
        private const val TAG = "Assistant"

        fun factory(conversationId: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer { AssistantViewModel(conversationId, AppGraph.chatAgent) }
        }
    }
}
