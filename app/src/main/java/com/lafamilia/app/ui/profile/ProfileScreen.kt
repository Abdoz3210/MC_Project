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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.name.ifBlank { stringResource(R.string.profile_title) },
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1
                )
                Text(
                    text = state.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                onClick = {
                    viewModel.signOut()
                    onSignedOut()
                },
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
