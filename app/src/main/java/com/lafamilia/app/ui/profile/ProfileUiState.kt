package com.lafamilia.app.ui.profile

import com.lafamilia.app.domain.Contact

/** Why adding or verifying an email did not work. */
enum class EmailProblem { INVALID, IN_USE, SIGN_IN_AGAIN, TOO_MANY, FAILED }

data class ProfileUiState(
    val name: String = "",
    val email: String = "",
    val status: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val nameEmpty: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
    /** My profile photo (JPEG), null when I have none. */
    val photo: ByteArray? = null,
    val photoBusy: Boolean = false,
    val photoFailed: Boolean = false,
    /** My email and phone number, and which are verified. */
    val contact: Contact = Contact(),
    /** Where the latest "verify your email" link went, to show the banner. */
    val linkSentTo: String? = null,
    /** The "Add email" box is open. */
    val emailDialog: Boolean = false,
    val emailBusy: Boolean = false,
    val emailProblem: EmailProblem? = null
)
