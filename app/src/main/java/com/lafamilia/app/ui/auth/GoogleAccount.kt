package com.lafamilia.app.ui.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException

/** What came back from the Google account picker. */
sealed interface GooglePick {
    data class Picked(val idToken: String) : GooglePick
    data object Cancelled : GooglePick
    data object NoAccount : GooglePick
    /** google-services.json has no Google sign-in client yet (see the setup steps in the README). */
    data object NotSetUp : GooglePick
    data object Failed : GooglePick
}

/** Shows Android's own "Choose an account" sheet and returns the Google ID token. */
object GoogleAccount {

    suspend fun pick(activityContext: Context): GooglePick {
        val clientId = webClientId(activityContext) ?: return GooglePick.NotSetUp
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        return try {
            val credential = CredentialManager.create(activityContext).getCredential(activityContext, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GooglePick.Picked(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                GooglePick.Failed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            GooglePick.Cancelled
        } catch (e: NoCredentialException) {
            GooglePick.NoAccount
        } catch (e: GetCredentialException) {
            GooglePick.Failed
        } catch (e: Exception) {
            GooglePick.Failed
        }
    }

    /**
     * The "web client" id the google-services plugin writes into resources once Google sign-in is
     * turned on in Firebase. Looked up by name so the app still builds before that is done.
     */
    private fun webClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id == 0) null else context.getString(id).takeIf { it.isNotBlank() }
    }
}
