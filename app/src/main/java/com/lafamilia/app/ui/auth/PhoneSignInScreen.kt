package com.lafamilia.app.ui.auth

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.domain.PhoneRules
import com.lafamilia.app.ui.common.MediaIcons
import com.lafamilia.app.ui.theme.LocalStyle

/** "Continue with phone number": the number, then the SMS code. */
@Composable
fun PhoneSignInScreen(
    onSignedIn: () -> Unit,
    onNeedsProfile: () -> Unit,
    onBack: () -> Unit,
    addToAccount: Boolean = false,
    onAdded: () -> Unit = {},
    viewModel: PhoneSignInViewModel = viewModel()
) {
    viewModel.addToAccount = addToAccount
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalContext.current as Activity
    LaunchedEffect(state.done) {
        when (state.done) {
            PhoneDone.HOME -> onSignedIn()
            PhoneDone.FINISH_PROFILE -> onNeedsProfile()
            PhoneDone.ADDED -> onAdded()
            null -> Unit
        }
    }
    val back = { if (state.step == PhoneStep.CODE) viewModel.editNumber() else onBack() }
    BackHandler(onBack = back)

    Scaffold(contentWindowInsets = WindowInsets(0)) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
        ) {
          Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            IconButton(onClick = back, modifier = Modifier.padding(4.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.phone_back))
            }
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (state.step) {
                    PhoneStep.NUMBER -> NumberStep(state, viewModel, addToAccount, onSend = { viewModel.sendCode(activity) })
                    PhoneStep.CODE -> CodeStep(state, viewModel, onResend = { viewModel.sendCode(activity, resend = true) })
                }
                state.problem?.let { PhoneProblemText(it) }
                state.problemDetail?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
          }
            // Sits at the bottom, as in the design (above the keyboard while typing).
            HintBox(
                text = stringResource(if (state.step == PhoneStep.NUMBER) R.string.phone_hint_number else R.string.phone_hint_code),
                accent = state.step == PhoneStep.CODE
            )
        }
    }
}

@Composable
private fun NumberStep(state: PhoneSignInState, viewModel: PhoneSignInViewModel, addToAccount: Boolean, onSend: () -> Unit) {
    StepTitle(stringResource(if (addToAccount) R.string.phone_add_title else R.string.phone_title))
    Text(stringResource(if (addToAccount) R.string.phone_add_subtitle else R.string.phone_subtitle), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        CountryPicker(state, viewModel)
        AuthTextField(
            value = state.number,
            onValueChange = viewModel::onNumber,
            label = stringResource(R.string.phone_number),
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
            enabled = !state.busy,
            modifier = Modifier.weight(1f)
        )
    }
    AuthButton(stringResource(R.string.phone_send), loading = state.busy, onClick = onSend, enabled = state.number.isNotBlank())
    Text(stringResource(R.string.phone_privacy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CountryPicker(state: PhoneSignInState, viewModel: PhoneSignInViewModel) {
    var open by remember { mutableStateOf(false) }
    val style = LocalStyle.current
    val shape = when (style.style) {
        AppStyle.CIRCLE -> CircleShape
        AppStyle.INK -> RoundedCornerShape(0.dp)
        else -> RoundedCornerShape(style.corner)
    }
    val label = stringResource(R.string.phone_country, state.country.dialCode)
    Box {
        Row(
            Modifier
                .height(56.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
                .clickable(enabled = !state.busy, onClickLabel = label) { open = true }
                .semantics { contentDescription = label }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(state.country.flag, fontSize = 18.sp)
            // Numbers read left to right in Arabic too.
            Text(state.country.dialCode, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            PhoneRules.COUNTRIES.forEach { country ->
                DropdownMenuItem(
                    text = { Text("${country.flag}  ${java.util.Locale("", country.iso).displayCountry}  ${country.dialCode}") },
                    onClick = { viewModel.onCountry(country); open = false }
                )
            }
        }
    }
}

@Composable
private fun CodeStep(state: PhoneSignInState, viewModel: PhoneSignInViewModel, onResend: () -> Unit) {
    StepTitle(stringResource(R.string.phone_code_title))
    Column {
        Text(
            stringResource(R.string.phone_code_sent, PhoneRules.pretty(state.fullNumber)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = viewModel::editNumber, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text(stringResource(R.string.phone_wrong_number), fontWeight = FontWeight.SemiBold)
        }
    }
    CodeBoxes(code = state.code, onCode = viewModel::onCode, enabled = !state.busy)
    if (state.resendIn > 0) {
        Text(
            stringResource(R.string.phone_resend_in, PhoneRules.countdown(state.resendIn)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        TextButton(onClick = onResend, enabled = !state.busy, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text(stringResource(R.string.phone_resend))
        }
    }
    AuthButton(
        stringResource(R.string.phone_verify),
        loading = state.busy,
        onClick = { viewModel.onCode(state.code) },
        enabled = PhoneRules.isCompleteCode(state.code)
    )
}

/**
 * Six boxes over one hidden field (so paste and the keyboard's SMS suggestion work).
 * Bayt rounded cards, Nile underlines, Circle round and filled, Ink square outlines in mono.
 */
@Composable
private fun CodeBoxes(code: String, onCode: (String) -> Unit, enabled: Boolean) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val style = LocalStyle.current.style
    val colors = MaterialTheme.colorScheme
    val described = stringResource(R.string.phone_code_a11y, code.length, PhoneRules.CODE_LENGTH)
    BasicTextField(
        value = code,
        onValueChange = onCode,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        modifier = Modifier.focusRequester(focus).semantics { contentDescription = described },
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(PhoneRules.CODE_LENGTH) { i ->
                    val digit = code.getOrNull(i)?.toString().orEmpty()
                    val current = i == code.length
                    val line = if (current) colors.primary else if (digit.isNotEmpty() && style != AppStyle.BAYT) colors.onSurface else colors.outlineVariant
                    val box = when (style) {
                        AppStyle.BAYT -> Modifier.size(46.dp, 56.dp)
                            .background(colors.surfaceContainerLow, RoundedCornerShape(14.dp))
                            .border(if (current) 2.dp else 1.dp, line, RoundedCornerShape(14.dp))
                        AppStyle.NILE -> Modifier.size(40.dp, 54.dp)
                        AppStyle.CIRCLE -> Modifier.size(48.dp)
                            .background(if (digit.isNotEmpty()) colors.primaryContainer else colors.surfaceContainerLow, CircleShape)
                            .border(2.dp, if (current) colors.primary else if (digit.isNotEmpty()) colors.primaryContainer else colors.outlineVariant, CircleShape)
                        AppStyle.INK -> Modifier.size(44.dp, 54.dp).border(if (current) 2.dp else 1.dp, line)
                    }
                    Box(box, contentAlignment = Alignment.Center) {
                        Text(
                            digit,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (style == AppStyle.INK) FontFamily.Monospace else null,
                            color = if (style == AppStyle.CIRCLE && digit.isNotEmpty()) colors.onPrimaryContainer else colors.onSurface
                        )
                        if (style == AppStyle.NILE) {
                            Box(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                    .height(if (current) 3.dp else 2.dp)
                                    .background(if (current || digit.isNotEmpty()) colors.primary else colors.outlineVariant)
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun StepTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun HintBox(text: String, accent: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .padding(24.dp)
            .fillMaxWidth()
            .background(if (accent) colors.secondaryContainer else colors.surfaceContainerHigh, RoundedCornerShape(minOf(LocalStyle.current.corner.value, 14f).dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(MediaIcons.Message, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (accent) colors.secondary else colors.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodySmall, color = if (accent) colors.onSecondaryContainer else colors.onSurfaceVariant)
    }
}

@Composable
private fun PhoneProblemText(problem: PhoneProblem) {
    Text(
        stringResource(
            when (problem) {
                PhoneProblem.INVALID_NUMBER -> R.string.phone_err_number
                PhoneProblem.NOT_ALLOWED -> R.string.phone_err_not_allowed
                PhoneProblem.TOO_MANY -> R.string.phone_err_too_many
                PhoneProblem.WRONG_CODE -> R.string.phone_err_code
                PhoneProblem.CODE_EXPIRED -> R.string.phone_err_expired
                PhoneProblem.NETWORK -> R.string.auth_google_network
                PhoneProblem.IN_USE -> R.string.phone_err_in_use
                PhoneProblem.FAILED -> R.string.phone_err_failed
            }
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error
    )
}
