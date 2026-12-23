package com.lafamilia.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lafamilia.app.AppGraph
import com.lafamilia.app.data.auth.AuthRepository
import com.lafamilia.app.domain.AuthValidator
import com.lafamilia.app.domain.Avatars
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.lafamilia.app.push.PushTokens
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepository: AuthRepository = AppGraph.authRepository,
    private val avatars: Avatars = AppGraph.avatars
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        _uiState.update { it.copy(contact = authRepository.contact) }
        viewModelScope.launch {
            val profile = authRepository.loadProfile()
            _uiState.update {
                it.copy(name = profile.name, email = profile.email, status = profile.status, isLoading = false)
            }
        }
        viewModelScope.launch {
            val me = authRepository.userId
            if (me.isNotEmpty()) avatars.observe(me).collect { bytes ->
                // While a new photo is being saved, keep showing it rather than the old one.
                if (!_uiState.value.photoBusy) _uiState.update { it.copy(photo = bytes) }
            }
        }
    }

    /**
     * A picture was taken or picked. [shrink] turns it into a small JPEG off the main thread;
     * null means it could not be read.
     */
    fun usePhoto(shrink: suspend () -> ByteArray?) {
        if (_uiState.value.photoBusy) return
        _uiState.update { it.copy(photoBusy = true, photoFailed = false) }
        viewModelScope.launch {
            val jpeg = runCatching { shrink() }.getOrNull()
            if (jpeg == null) {
                _uiState.update { it.copy(photoBusy = false, photoFailed = true) }
                return@launch
            }
            runCatching { avatars.setMine(jpeg) }
                .onSuccess { _uiState.update { it.copy(photo = jpeg, photoBusy = false) } }
                .onFailure { _uiState.update { it.copy(photoBusy = false, photoFailed = true) } }
        }
    }

    fun removePhoto() {
        _uiState.update { it.copy(photo = null, photoFailed = false) }
        viewModelScope.launch { runCatching { avatars.removeMine() } }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameEmpty = false, saved = false, saveFailed = false) }
    }

    fun onStatusChange(value: String) {
        _uiState.update { it.copy(status = value, saved = false, saveFailed = false) }
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving) return
        if (current.name.isBlank()) {
            _uiState.update { it.copy(nameEmpty = true) }
            return
        }

        _uiState.update { it.copy(isSaving = true, saved = false, saveFailed = false) }
        viewModelScope.launch {
            authRepository.updateProfile(current.name.trim(), current.status.trim())
                .onSuccess { _uiState.update { it.copy(isSaving = false, saved = true) } }
                .onFailure { _uiState.update { it.copy(isSaving = false, saveFailed = true) } }
        }
    }

    /** Checks again whether the email link was opened (called whenever the screen comes back). */
    fun refreshContact() {
        viewModelScope.launch {
            val contact = authRepository.refreshContact()
            _uiState.update {
                it.copy(
                    contact = contact,
                    // The link worked: the banner has done its job.
                    linkSentTo = it.linkSentTo?.takeUnless { sent -> contact.emailVerified && sent.equals(contact.email, ignoreCase = true) }
                )
            }
        }
    }

    fun resendLink() {
        val email = _uiState.value.contact.email ?: return
        if (_uiState.value.emailBusy) return
        _uiState.update { it.copy(emailBusy = true, emailProblem = null) }
        viewModelScope.launch {
            authRepository.sendEmailLink()
                .onSuccess { _uiState.update { it.copy(emailBusy = false, linkSentTo = email) } }
                .onFailure { e -> _uiState.update { it.copy(emailBusy = false, emailProblem = emailProblemOf(e)) } }
        }
    }

    fun openEmailDialog() = _uiState.update { it.copy(emailDialog = true, emailProblem = null) }
    fun closeEmailDialog() = _uiState.update { it.copy(emailDialog = false, emailProblem = null) }

    /** Emails a link to [email]; it becomes the account's email once the link is opened. */
    fun addEmail(email: String) {
        if (_uiState.value.emailBusy) return
        if (!AuthValidator.isValidEmail(email)) {
            _uiState.update { it.copy(emailProblem = EmailProblem.INVALID) }
            return
        }
        _uiState.update { it.copy(emailBusy = true, emailProblem = null) }
        viewModelScope.launch {
            authRepository.addEmail(email)
                .onSuccess { _uiState.update { it.copy(emailBusy = false, emailDialog = false, linkSentTo = email.trim()) } }
                .onFailure { e -> _uiState.update { it.copy(emailBusy = false, emailProblem = emailProblemOf(e)) } }
        }
    }

    private fun emailProblemOf(e: Throwable): EmailProblem {
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
        return when {
            code == "ERROR_INVALID_EMAIL" -> EmailProblem.INVALID
            code == "ERROR_EMAIL_ALREADY_IN_USE" -> EmailProblem.IN_USE
            code == "ERROR_REQUIRES_RECENT_LOGIN" -> EmailProblem.SIGN_IN_AGAIN
            e is FirebaseTooManyRequestsException || code == "ERROR_TOO_MANY_REQUESTS" -> EmailProblem.TOO_MANY
            else -> EmailProblem.FAILED
        }
    }

    /** Stops pushes to this phone for this account first (that needs the sign-in), then signs out. */
    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            withTimeoutOrNull(3_000) { PushTokens.unregister(authRepository.userId) }
            authRepository.signOut()
            onDone()
        }
    }
}
