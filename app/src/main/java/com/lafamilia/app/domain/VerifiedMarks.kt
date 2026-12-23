package com.lafamilia.app.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * The small tick next to a name: true when that person checked their email or phone number.
 * Only this yes/no is shared, never the email or the number itself.
 */
interface VerifiedMarks {
    fun observe(userId: String): Flow<Boolean>

    /** The other person in a one-to-one chat (groups have no tick in the header). */
    fun observeForConversation(conversationId: String): Flow<Boolean>
}

/** Tests and the time before sign-in: no ticks. */
object NoVerifiedMarks : VerifiedMarks {
    override fun observe(userId: String): Flow<Boolean> = flowOf(false)
    override fun observeForConversation(conversationId: String): Flow<Boolean> = flowOf(false)
}

/** What the profile shows about my own email and phone number. */
data class Contact(
    val email: String? = null,
    val emailVerified: Boolean = false,
    val phone: String? = null
) {
    /** A phone number on the account was always checked by SMS code. */
    val phoneVerified: Boolean get() = !phone.isNullOrBlank()
    val anyVerified: Boolean get() = (emailVerified && !email.isNullOrBlank()) || phoneVerified

    companion object {
        /** Fields written to users/{uid}; the security rules check them against the sign-in token. */
        fun flags(contact: Contact): Map<String, Boolean> = mapOf(
            "emailVerified" to (contact.emailVerified && !contact.email.isNullOrBlank()),
            "phoneVerified" to contact.phoneVerified
        )

        /** Others see the tick when either is checked. */
        fun isVerified(emailVerified: Boolean?, phoneVerified: Boolean?): Boolean =
            emailVerified == true || phoneVerified == true
    }
}
