package com.lafamilia.app.ui.profile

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
    val photoFailed: Boolean = false
)
