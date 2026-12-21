package com.lafamilia.app

import com.lafamilia.app.data.auth.AuthRepository
import com.lafamilia.app.domain.AuthError
import com.lafamilia.app.ui.auth.LoginViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** LoginViewModel with a Mockito mock instead of Firebase Authentication. */
class LoginViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val auth = mock<AuthRepository>()
    private val viewModel = LoginViewModel(auth)

    private fun type(email: String, password: String) {
        viewModel.onEmailChange(email)
        viewModel.onPasswordChange(password)
    }

    @Test
    fun emptyFields_showError_andNeverCallFirebase() {
        viewModel.login()
        assertEquals(AuthError.EMPTY_FIELDS, viewModel.uiState.value.validationError)
        verifyNoInteractions(auth)
    }

    @Test
    fun badEmail_showsError_andNeverCallsFirebase() {
        type("not-an-email", "secret1")
        viewModel.login()
        assertEquals(AuthError.INVALID_EMAIL, viewModel.uiState.value.validationError)
        verifyNoInteractions(auth)
    }

    @Test
    fun validInput_callsLoginWithTrimmedEmail_andLogsIn() = runTest {
        whenever(auth.login(any(), any())).thenReturn(Result.success(Unit))
        type("  mona@example.com ", "secret1")

        viewModel.login()

        verify(auth).login("mona@example.com", "secret1")
        assertTrue(viewModel.uiState.value.isLoggedIn)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun firebaseError_isShown() = runTest {
        whenever(auth.login(any(), any())).thenReturn(Result.failure(Exception("Wrong password")))
        type("mona@example.com", "secret1")

        viewModel.login()

        assertEquals("Wrong password", viewModel.uiState.value.serverError)
        assertFalse(viewModel.uiState.value.isLoggedIn)
    }

    @Test
    fun typingAgain_clearsTheError() {
        viewModel.login()                       // EMPTY_FIELDS
        viewModel.onEmailChange("m")
        assertNull(viewModel.uiState.value.validationError)
    }
}
