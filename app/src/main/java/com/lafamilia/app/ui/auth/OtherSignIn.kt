package com.lafamilia.app.ui.auth

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R

/** The "or" row with Google and phone, plus the reason when Google did not work. */
@Composable
fun OtherSignIn(
    onSignedIn: () -> Unit,
    onPhone: (() -> Unit)?,
    enabled: Boolean,
    viewModel: OtherSignInViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SignInOptions(
            onGoogle = { viewModel.continueWithGoogle { GoogleAccount.pick(context) } },
            onPhone = onPhone,
            googleBusy = state.googleBusy,
            enabled = enabled
        )
        state.problem?.let { problem ->
            Text(
                text = stringResource(
                    when (problem) {
                        GoogleProblem.NO_ACCOUNT -> R.string.auth_google_no_account
                        GoogleProblem.NOT_SET_UP -> R.string.auth_google_not_set_up
                        GoogleProblem.FAILED -> R.string.auth_google_failed
                        GoogleProblem.NETWORK -> R.string.auth_google_network
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
