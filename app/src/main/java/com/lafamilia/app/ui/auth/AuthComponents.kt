package com.lafamilia.app.ui.auth

import com.lafamilia.app.ui.theme.NotePaper
import android.app.Activity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import com.lafamilia.app.ui.theme.SystemBarIcons
import com.lafamilia.app.ui.common.BaytLogo
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.Dp
import com.lafamilia.app.ui.theme.NoteInk
import com.lafamilia.app.ui.theme.LocalStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.domain.AuthError
import com.lafamilia.app.domain.PasswordStrength

/** One text field used by both the login and the register screen. */
@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isPassword: Boolean = false,
    enabled: Boolean = true
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val hidden = isPassword && !passwordVisible

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
        // Bayt: soft rounded fields filled with the card colour, outlined only while typing.
        shape = RoundedCornerShape(LocalStyle.current.corner),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary
        ),
        trailingIcon = if (isPassword) {
            {
                TextButton(onClick = { passwordVisible = !passwordVisible }) {
                    Text(stringResource(if (passwordVisible) R.string.auth_hide else R.string.auth_show))
                }
            }
        } else null
    )
}

/** The main button of the login and register screens: tall and rounded, with a spinner while waiting. */
@Composable
fun AuthButton(text: String, loading: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(LocalStyle.current.corner),
        modifier = modifier.fillMaxWidth().height(56.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/**
 * Top of the login and register screens: a terracotta block (like the front door) with the logo,
 * a title and a short line. An optional welcome note hangs over its lower edge.
 */
@Composable
fun AuthHero(title: String, subtitle: String, modifier: Modifier = Modifier, logoSize: Dp = 88.dp, note: String? = null) {
    HeaderStatusBarIcons(MaterialTheme.colorScheme.onPrimary)
    Box(modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (note != null) 26.dp else 0.dp)
                .background(
                    MaterialTheme.colorScheme.primary,
                    RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)
                )
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = if (note != null) 48.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BaytLogo(size = logoSize, ring = MaterialTheme.colorScheme.onPrimary)
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            )
        }
        if (note != null) {
            WelcomeNote(note, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** Status bar icons in the same colour family as the header's text: white over a deep header, dark over a bright one. */
@Composable
private fun HeaderStatusBarIcons(onHeader: Color) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val darkIcons = onHeader.luminance() < 0.5f
    DisposableEffect(view, darkIcons) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        // Login and register both use this; moving between them overlaps, so the screens showing it are counted.
        SystemBarIcons.headerScreens++
        SystemBarIcons.headerWantsDarkIcons = darkIcons
        SystemBarIcons.apply(window)
        onDispose {
            SystemBarIcons.headerScreens--
            SystemBarIcons.apply(window)
        }
    }
}

/** A paper note pinned to the fridge, with a magnet: the small welcome on the login screen. */
@Composable
fun WelcomeNote(text: String, modifier: Modifier = Modifier) {
    Box(modifier.rotate(-2f)) {
        Text(
            text = text,
            fontFamily = LocalStyle.current.noteFont,
            fontSize = 19.sp,
            color = NoteInk,
            modifier = Modifier
                .shadow(3.dp, RoundedCornerShape(4.dp))
                .background(NotePaper[0], RoundedCornerShape(4.dp))
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 8.dp)
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-5).dp)
                .size(12.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
    }
}

/** Maps a validation problem to its translated message. */
@Composable
fun AuthError.message(): String = stringResource(
    when (this) {
        AuthError.EMPTY_FIELDS -> R.string.auth_err_empty
        AuthError.NAME_REQUIRED -> R.string.auth_err_name
        AuthError.INVALID_EMAIL -> R.string.auth_err_email
        AuthError.PASSWORD_TOO_SHORT -> R.string.auth_err_password_short
        AuthError.PASSWORDS_DO_NOT_MATCH -> R.string.auth_err_mismatch
    }
)

/** Shows our validation message, or Firebase's message, or nothing. */
@Composable
fun AuthErrorText(validationError: AuthError?, serverError: String?, modifier: Modifier = Modifier) {
    val generic = stringResource(R.string.auth_err_generic)
    val message = validationError?.message() ?: serverError?.let { it.ifBlank { generic } }
    if (message != null) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier.fillMaxWidth()
        )
    }
}

/** A small bar + label that tells the user how strong the typed password is. */
@Composable
fun PasswordStrengthBar(strength: PasswordStrength, modifier: Modifier = Modifier) {
    val color = when (strength) {
        PasswordStrength.WEAK -> MaterialTheme.colorScheme.error
        PasswordStrength.MEDIUM -> MaterialTheme.colorScheme.tertiary
        PasswordStrength.STRONG -> MaterialTheme.colorScheme.primary
    }
    val fraction = when (strength) {
        PasswordStrength.WEAK -> 0.33f
        PasswordStrength.MEDIUM -> 0.66f
        PasswordStrength.STRONG -> 1f
    }
    val label = stringResource(
        when (strength) {
            PasswordStrength.WEAK -> R.string.auth_strength_weak
            PasswordStrength.MEDIUM -> R.string.auth_strength_medium
            PasswordStrength.STRONG -> R.string.auth_strength_strong
        }
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { fraction },
                color = color,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = label,
                color = color,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        Text(
            text = stringResource(R.string.auth_password_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
