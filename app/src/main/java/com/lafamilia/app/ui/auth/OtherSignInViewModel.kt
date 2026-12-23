package com.lafamilia.app.ui.auth

import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lafamilia.app.AppGraph
import com.lafamilia.app.data.auth.AuthRepository
import com.lafamilia.app.util.ImageShrink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL

/** Why "Continue with Google" did not work, in words the screen can show. */
enum class GoogleProblem { NO_ACCOUNT, NOT_SET_UP, FAILED, NETWORK }

data class OtherSignInState(
    val googleBusy: Boolean = false,
    val problem: GoogleProblem? = null,
    val signedIn: Boolean = false
)

/** "Continue with Google", shared by the log-in and create-account screens. */
class OtherSignInViewModel(
    private val authRepository: AuthRepository = AppGraph.authRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OtherSignInState())
    val state: StateFlow<OtherSignInState> = _state.asStateFlow()

    /** [pick] shows the account picker; it needs the screen's activity, so the screen passes it in. */
    fun continueWithGoogle(pick: suspend () -> GooglePick) {
        if (_state.value.googleBusy) return
        _state.update { it.copy(googleBusy = true, problem = null) }
        viewModelScope.launch {
            val problem = when (val picked = pick()) {
                GooglePick.Cancelled -> null
                GooglePick.NoAccount -> GoogleProblem.NO_ACCOUNT
                GooglePick.NotSetUp -> GoogleProblem.NOT_SET_UP
                GooglePick.Failed -> GoogleProblem.FAILED
                is GooglePick.Picked -> {
                    val result = authRepository.signInWithGoogle(picked.idToken)
                    result.getOrNull()?.let { signedIn ->
                        // A new account starts with the photo Google has, if any.
                        if (signedIn.isNew) signedIn.photoUrl?.let { AppGraph.appScope.launch { importPhoto(it) } }
                        _state.update { it.copy(googleBusy = false, signedIn = true) }
                        return@launch
                    }
                    GoogleProblem.NETWORK
                }
            }
            _state.update { it.copy(googleBusy = false, problem = problem) }
        }
    }

    fun problemShown() = _state.update { it.copy(problem = null) }

    private suspend fun importPhoto(url: String) {
        val bytes = withTimeoutOrNull(PHOTO_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                runCatching {
                    // Google serves its photos at any size: ask for one just big enough.
                    val sized = url.replace(Regex("=s\\d+(-c)?$"), "=s${ImageShrink.AVATAR_SIDE}-c")
                    val connection = URL(sized).openConnection() as HttpURLConnection
                    try {
                        connection.connectTimeout = 5_000
                        connection.readTimeout = 5_000
                        connection.inputStream.use { it.readBytes() }
                    } finally {
                        connection.disconnect()
                    }
                }.getOrNull()
            }
        } ?: return
        val jpeg = withContext(Dispatchers.Default) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let {
                ImageShrink.jpeg(ImageShrink.squareCrop(it, ImageShrink.AVATAR_SIDE), ImageShrink.AVATAR_MAX_BYTES)
            }
        } ?: return
        runCatching { AppGraph.avatars.setMine(jpeg) }
    }

    companion object {
        private const val PHOTO_TIMEOUT_MS = 10_000L
    }
}
