package com.lafamilia.app.ui.profile

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import com.lafamilia.app.ui.auth.AuthButton
import com.lafamilia.app.ui.common.baytFieldColorsOnCard
import com.lafamilia.app.ui.common.BaytCard
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.lafamilia.app.ui.common.MediaIcons
import com.lafamilia.app.ui.common.PhotoChoice
import com.lafamilia.app.ui.common.PhotoSourceSheet
import com.lafamilia.app.ui.common.rememberDecoded
import com.lafamilia.app.ui.common.rememberPhotoPicker
import com.lafamilia.app.util.ImageShrink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.lafamilia.app.ui.theme.LocalStyle
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.domain.Contact
import com.lafamilia.app.domain.PhoneRules
import com.lafamilia.app.ui.common.VerifiedBadge
import com.lafamilia.app.ui.common.VerifiedTick

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    onAddPhone: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Coming back from the mail app or from "Add phone number": look again.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        viewModel.refreshContact()
        onPauseOrDispose { }
    }
    if (state.emailDialog) {
        EmailDialog(
            current = state.contact.email,
            busy = state.emailBusy,
            problem = state.emailProblem,
            onSend = viewModel::addEmail,
            onDismiss = viewModel::closeEmailDialog
        )
    }
    val context = LocalContext.current
    var choosing by remember { mutableStateOf(false) }
    val picker = rememberPhotoPicker { uri ->
        viewModel.usePhoto {
            withContext(Dispatchers.Default) {
                ImageShrink.load(context, uri, ImageShrink.AVATAR_SIDE * 2)?.let {
                    ImageShrink.jpeg(ImageShrink.squareCrop(it, ImageShrink.AVATAR_SIDE), ImageShrink.AVATAR_MAX_BYTES)
                }
            }
        }
    }
    if (choosing) {
        PhotoSourceSheet(
            title = stringResource(R.string.profile_photo),
            choices = listOfNotNull(
                PhotoChoice(MediaIcons.Camera, stringResource(R.string.photo_take), picker::takePhoto),
                PhotoChoice(MediaIcons.Gallery, stringResource(R.string.photo_choose), picker::chooseFromGallery),
                if (state.photo != null) PhotoChoice(MediaIcons.Trash, stringResource(R.string.photo_remove), viewModel::removePhoto, danger = true) else null
            ),
            hint = stringResource(R.string.profile_photo_hint),
            onDismiss = { choosing = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.profile_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(
                name = state.name,
                photo = rememberDecoded(state.photo),
                busy = state.photoBusy,
                onChange = { choosing = true }
            )
            if (state.photoFailed) {
                Text(
                    stringResource(R.string.profile_photo_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.name.ifBlank { stringResource(R.string.profile_title) },
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (state.contact.anyVerified) {
                    Spacer(Modifier.width(8.dp))
                    VerifiedTick(22.dp)
                }
            }

            state.linkSentTo?.let { LinkSentBanner(it) }

            ContactCard(
                contact = state.contact,
                linkSent = state.linkSentTo != null && state.linkSentTo.equals(state.contact.email, ignoreCase = true),
                busy = state.emailBusy,
                onVerifyEmail = viewModel::resendLink,
                onAddEmail = viewModel::openEmailDialog,
                onAddPhone = onAddPhone
            )
            if (state.emailProblem != null && !state.emailDialog) EmailProblemText(state.emailProblem!!)

            BaytCard {

            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_name)) },
                singleLine = true,
                isError = state.nameEmpty,
                supportingText = if (state.nameEmpty) {
                    { Text(stringResource(R.string.auth_err_name)) }
                } else null,
                shape = RoundedCornerShape(16.dp),
                colors = baytFieldColorsOnCard()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.status,
                onValueChange = viewModel::onStatusChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_status)) },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = baytFieldColorsOnCard()
            )
            }

            AuthButton(
                text = stringResource(R.string.profile_save),
                loading = state.isSaving,
                enabled = !state.isLoading,
                onClick = viewModel::save
            )

            if (state.saved) {
                Text(
                    text = stringResource(R.string.profile_saved),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (state.saveFailed) {
                Text(
                    text = stringResource(R.string.profile_save_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            OutlinedButton(
                onClick = { viewModel.signOut(onSignedOut) },
                shape = RoundedCornerShape(LocalStyle.current.corner),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(stringResource(R.string.profile_sign_out), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * My photo (or my initial) in a ring of the style's main colour, like a framed photo on the
 * wall, with a round camera button on its corner to change it.
 */
@Composable
private fun Avatar(name: String, photo: ImageBitmap?, busy: Boolean, onChange: () -> Unit) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "?"
    val change = stringResource(R.string.profile_change_photo)
    Box(Modifier.size(140.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .padding(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClickLabel = change, onClick = onChange),
            contentAlignment = Alignment.Center
        ) {
            if (photo != null) {
                Image(photo, contentDescription = stringResource(R.string.profile_photo), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            if (busy) CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        FilledIconButton(
            onClick = onChange,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(48.dp)
                .border(3.dp, MaterialTheme.colorScheme.background, CircleShape),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(MediaIcons.Camera, contentDescription = change, modifier = Modifier.size(22.dp))
        }
    }
}


/** "Contact & verification": my email and phone number, whether each is verified, and what to do next. */
@Composable
private fun ContactCard(
    contact: Contact,
    linkSent: Boolean,
    busy: Boolean,
    onVerifyEmail: () -> Unit,
    onAddEmail: () -> Unit,
    onAddPhone: () -> Unit
) {
    val style = LocalStyle.current
    val colors = MaterialTheme.colorScheme
    val ink = style.style == AppStyle.INK
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.contact_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        val shape = if (ink) RectangleShape else RoundedCornerShape(style.corner)
        val card = when (style.style) {
            AppStyle.NILE -> Modifier.border(1.dp, colors.outlineVariant, shape)
            AppStyle.INK -> Modifier.border(BorderStroke(1.dp, colors.onSurface), shape)
            else -> Modifier.clip(shape).background(colors.surfaceContainerLow)
        }
        Column(Modifier.fillMaxWidth().then(card)) {
            val email = contact.email
            ContactRow(
                icon = MediaIcons.Mail,
                label = stringResource(R.string.contact_email),
                value = email,
                verified = if (email == null) null else contact.emailVerified,
                action = when {
                    email == null -> stringResource(R.string.contact_add_email)
                    contact.emailVerified -> stringResource(R.string.contact_change)
                    linkSent -> stringResource(R.string.contact_resend)
                    else -> stringResource(R.string.contact_verify)
                },
                enabled = !busy,
                onAction = if (email != null && !contact.emailVerified) onVerifyEmail else onAddEmail
            )
            HorizontalDivider(color = colors.outlineVariant)
            ContactRow(
                icon = MediaIcons.Phone,
                label = stringResource(R.string.contact_phone),
                value = contact.phone?.let(PhoneRules::pretty),
                verified = if (contact.phone == null) null else true,
                action = stringResource(if (contact.phone == null) R.string.contact_add_phone else R.string.contact_change),
                enabled = true,
                onAction = onAddPhone
            )
        }
        Text(
            stringResource(R.string.contact_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun ContactRow(
    icon: ImageVector,
    label: String,
    value: String?,
    verified: Boolean?,
    action: String,
    enabled: Boolean,
    onAction: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val ink = LocalStyle.current.style == AppStyle.INK
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Box(
            Modifier
                .size(36.dp)
                .clip(if (ink) RectangleShape else CircleShape)
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(
                value ?: stringResource(R.string.contact_not_added),
                style = MaterialTheme.typography.bodyLarge,
                color = if (value == null) colors.onSurfaceVariant else colors.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (verified != null) VerifiedBadge(verified)
                TextButton(
                    onClick = onAction,
                    enabled = enabled,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(
                        if (ink) action.uppercase() else action,
                        fontFamily = if (ink) FontFamily.Monospace else null,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** "We sent a link to …. Open it to verify your email, then come back." */
@Composable
private fun LinkSentBanner(email: String) {
    val colors = MaterialTheme.colorScheme
    val ink = LocalStyle.current.style == AppStyle.INK
    Row(
        Modifier
            .fillMaxWidth()
            .clip(if (ink) RectangleShape else RoundedCornerShape(14.dp))
            .background(colors.tertiaryContainer)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(MediaIcons.Mail, contentDescription = null, tint = colors.onTertiaryContainer, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.contact_link_sent, email),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onTertiaryContainer
        )
    }
}

@Composable
private fun EmailProblemText(problem: EmailProblem) {
    Text(
        stringResource(
            when (problem) {
                EmailProblem.INVALID -> R.string.auth_err_email
                EmailProblem.IN_USE -> R.string.contact_err_in_use
                EmailProblem.SIGN_IN_AGAIN -> R.string.contact_err_sign_in_again
                EmailProblem.TOO_MANY -> R.string.phone_err_too_many
                EmailProblem.FAILED -> R.string.contact_err_failed
            }
        ),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium
    )
}

/** Add (or change) my email: Firebase sends a link there, and the email is mine once it is opened. */
@Composable
private fun EmailDialog(
    current: String?,
    busy: Boolean,
    problem: EmailProblem?,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (current == null) R.string.contact_add_email else R.string.contact_change_email)) },
        text = {
            Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.contact_email_dialog_hint), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim() },
                    label = { Text(stringResource(R.string.contact_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = problem != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (problem != null) EmailProblemText(problem)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSend(email) }, enabled = !busy && email.isNotBlank()) {
                Text(stringResource(R.string.contact_send_link))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.contact_cancel)) } }
    )
}
