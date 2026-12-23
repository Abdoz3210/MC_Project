package com.lafamilia.app.ui.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.lafamilia.app.AppGraph
import com.lafamilia.app.data.auth.AuthRepository
import com.lafamilia.app.domain.Country
import com.lafamilia.app.domain.PhoneRules
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class PhoneStep { NUMBER, CODE }

/** Why a step did not work, so the screen can say it plainly. */
enum class PhoneProblem { INVALID_NUMBER, NOT_ALLOWED, TOO_MANY, WRONG_CODE, CODE_EXPIRED, NETWORK, IN_USE, FAILED }

/**
 * Where to go next: straight in, "One last step" for a new account with no name, or back to the
 * profile after adding the number to an account that is already signed in.
 */
enum class PhoneDone { HOME, FINISH_PROFILE, ADDED }

data class PhoneSignInState(
    val step: PhoneStep = PhoneStep.NUMBER,
    val country: Country = PhoneRules.COUNTRIES.first(),
    val number: String = "",
    val fullNumber: String = "",
    val code: String = "",
    val busy: Boolean = false,
    val resendIn: Int = 0,
    val problem: PhoneProblem? = null,
    /** Debug builds only: Firebase's own error code, to tell set-up problems apart. */
    val problemDetail: String? = null,
    val done: PhoneDone? = null
)

/**
 * Sign-in with a phone number: Firebase sends a 6-digit SMS code; on many phones Android reads
 * the SMS itself and signs in without typing. Test numbers set in the Firebase console send no SMS.
 */
class PhoneSignInViewModel(
    private val authRepository: AuthRepository = AppGraph.authRepository,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _state = MutableStateFlow(PhoneSignInState())
    val state: StateFlow<PhoneSignInState> = _state.asStateFlow()

    /** True on "Add phone number" from the profile: the checked number joins my account. */
    var addToAccount: Boolean = false

    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var timer: Job? = null

    fun onCountry(country: Country) = _state.update { it.copy(country = country, problem = null, problemDetail = null) }
    fun onNumber(value: String) = _state.update { it.copy(number = value.filter { c -> c.isDigit() || c == ' ' }.take(16), problem = null, problemDetail = null) }

    fun onCode(value: String) {
        val code = PhoneRules.cleanCode(value)
        _state.update { it.copy(code = code, problem = null, problemDetail = null) }
        if (PhoneRules.isCompleteCode(code)) verify()
    }

    /** "Wrong number?": back to the first step, keeping what was typed. */
    fun editNumber() {
        timer?.cancel()
        _state.update { it.copy(step = PhoneStep.NUMBER, code = "", problem = null, problemDetail = null, busy = false) }
    }

    fun sendCode(activity: Activity, resend: Boolean = false) {
        val current = _state.value
        if (current.busy) return
        val full = PhoneRules.fullNumber(current.country, current.number)
            ?: return _state.update { it.copy(problem = PhoneProblem.INVALID_NUMBER) }
        _state.update { it.copy(busy = true, problem = null, problemDetail = null, fullNumber = full) }
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(full)
            .setTimeout(PhoneRules.RESEND_SECONDS.toLong(), TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resend) resendToken?.let { options.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(options.build())
    }

    fun problemShown() = _state.update { it.copy(problem = null, problemDetail = null) }

    private val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
            verificationId = id
            resendToken = token
            _state.update { it.copy(step = PhoneStep.CODE, busy = false, code = "") }
            startResendTimer()
        }

        // Android read the SMS (or the number was checked without one): sign straight in.
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            credential.smsCode?.let { code -> _state.update { it.copy(code = code) } }
            signIn(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            _state.update { it.copy(busy = false, problem = problemOf(e, sending = true), problemDetail = detailOf(e)) }
        }
    }

    private fun verify() {
        val id = verificationId ?: return
        if (_state.value.busy) return
        signIn(PhoneAuthProvider.getCredential(id, _state.value.code))
    }

    private fun signIn(credential: PhoneAuthCredential) {
        _state.update { it.copy(busy = true, problem = null, problemDetail = null) }
        viewModelScope.launch {
            val result = if (addToAccount) authRepository.linkPhone(credential) else authRepository.signInWithPhone(credential).map { }
            result
                .onSuccess {
                    timer?.cancel()
                    val next = when {
                        addToAccount -> PhoneDone.ADDED
                        authRepository.needsName -> PhoneDone.FINISH_PROFILE
                        else -> PhoneDone.HOME
                    }
                    _state.update { it.copy(busy = false, done = next) }
                }
                .onFailure { e -> _state.update { it.copy(busy = false, code = "", problem = problemOf(e, sending = false), problemDetail = detailOf(e)) } }
        }
    }

    private fun startResendTimer() {
        timer?.cancel()
        timer = viewModelScope.launch {
            for (left in PhoneRules.RESEND_SECONDS downTo 0) {
                _state.update { it.copy(resendIn = left) }
                delay(1_000)
            }
        }
    }

    private fun detailOf(e: Throwable): String? {
        if (!com.lafamilia.app.BuildConfig.DEBUG) return null
        val code = (e as? FirebaseAuthException)?.errorCode
        val bracket = Regex("\\[ ?([A-Z_]+) ?]").find(e.message.orEmpty())?.groupValues?.get(1)
        return listOfNotNull(e.javaClass.simpleName, code, bracket).joinToString(" · ")
    }

    companion object {
        /** Firebase's error, as one of the few things the screen explains. */
        fun problemOf(e: Throwable, sending: Boolean): PhoneProblem {
            val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
            return when {
                e is FirebaseNetworkException -> PhoneProblem.NETWORK
                e is FirebaseTooManyRequestsException || code == "ERROR_TOO_MANY_REQUESTS" || code == "ERROR_QUOTA_EXCEEDED" -> PhoneProblem.TOO_MANY
                code == "ERROR_SESSION_EXPIRED" || code == "ERROR_CODE_EXPIRED" -> PhoneProblem.CODE_EXPIRED
                code == "ERROR_INVALID_VERIFICATION_CODE" -> PhoneProblem.WRONG_CODE
                code == "ERROR_INVALID_PHONE_NUMBER" -> PhoneProblem.INVALID_NUMBER
                e is FirebaseAuthUserCollisionException || code == "ERROR_CREDENTIAL_ALREADY_IN_USE" ||
                    code == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> PhoneProblem.IN_USE
                code == "ERROR_OPERATION_NOT_ALLOWED" || code == "ERROR_BILLING_NOT_ENABLED" ||
                    (e.message.orEmpty().contains("BILLING", ignoreCase = true)) -> PhoneProblem.NOT_ALLOWED
                e is FirebaseAuthInvalidCredentialsException -> if (sending) PhoneProblem.INVALID_NUMBER else PhoneProblem.WRONG_CODE
                else -> PhoneProblem.FAILED
            }
        }
    }
}
