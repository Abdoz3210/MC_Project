package com.lafamilia.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the last Firestore sync worked (issue #59). FirestoreSync reports into it; the chat
 * list reads it to show "Couldn't refresh" with a Retry button. Plain Kotlin, so tests can use it.
 */
class SyncStatus {

    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    private var retryAction: () -> Unit = {}

    fun reportSuccess() {
        _failed.value = false
    }

    fun reportFailure() {
        _failed.value = true
    }

    /** Set once by AppGraph: what "Retry" does (restart the Firestore listeners). */
    fun onRetry(action: () -> Unit) {
        retryAction = action
    }

    fun retry() {
        _failed.value = false
        retryAction()
    }
}
