package com.lafamilia.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.AppGraph
import com.lafamilia.app.R
import com.lafamilia.app.data.auth.AuthRepository
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.domain.PhoneRules
import com.lafamilia.app.ui.common.MediaIcons
import com.lafamilia.app.ui.common.PhotoChoice
import com.lafamilia.app.ui.common.PhotoSourceSheet
import com.lafamilia.app.ui.common.rememberDecoded
import com.lafamilia.app.ui.common.rememberPhotoPicker
import com.lafamilia.app.ui.theme.LocalStyle
import com.lafamilia.app.util.ImageShrink
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FinishProfileState(
    val name: String = "",
    val status: String = AuthRepository.DEFAULT_STATUS,
    val photo: ByteArray? = null,
    val saving: Boolean = false,
    val nameMissing: Boolean = false,
    val failed: Boolean = false,
    val done: Boolean = false
)

/** "One last step": a new phone account gives the name (and maybe a photo) others will see. */
class FinishProfileViewModel(
    private val authRepository: AuthRepository = AppGraph.authRepository
) : ViewModel() {
    private val _state = MutableStateFlow(FinishProfileState())
    val state: StateFlow<FinishProfileState> = _state.asStateFlow()

    fun onName(value: String) = _state.update { it.copy(name = value.take(40), nameMissing = false, failed = false) }
    fun onStatus(value: String) = _state.update { it.copy(status = value.take(140)) }
    fun onPhoto(jpeg: ByteArray?) = _state.update { it.copy(photo = jpeg) }

    fun save() {
        val current = _state.value
        if (current.saving) return
        val name = current.name.trim()
        if (name.isEmpty()) return _state.update { it.copy(nameMissing = true) }
        _state.update { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            authRepository.updateProfile(name, current.status.trim().ifEmpty { AuthRepository.DEFAULT_STATUS })
                .onSuccess {
                    current.photo?.let { jpeg -> AppGraph.appScope.launch { runCatching { AppGraph.avatars.setMine(jpeg) } } }
                    _state.update { it.copy(saving = false, done = true) }
                }
                .onFailure { _state.update { it.copy(saving = false, failed = true) } }
        }
    }
}

@Composable
fun FinishProfileScreen(onDone: () -> Unit, viewModel: FinishProfileViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(state.done) { if (state.done) onDone() }

    var choosing by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val picker = rememberPhotoPicker { uri ->
        // Shrunk now and only sent once the profile is saved.
        scope.launch {
            val jpeg = withContext(Dispatchers.Default) {
                ImageShrink.load(context, uri, ImageShrink.AVATAR_SIDE * 2)?.let {
                    ImageShrink.jpeg(ImageShrink.squareCrop(it, ImageShrink.AVATAR_SIDE), ImageShrink.AVATAR_MAX_BYTES)
                }
            }
            viewModel.onPhoto(jpeg)
        }
    }
    val photo = rememberDecoded(state.photo)
    val phone = remember { FirebaseAuth.getInstance().currentUser?.phoneNumber.orEmpty() }

    Scaffold(contentWindowInsets = WindowInsets(0)) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).statusBarsPadding().imePadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(stringResource(R.string.finish_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.finish_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            val addPhoto = stringResource(R.string.finish_add_photo)
            Box(Modifier.padding(top = 8.dp).size(120.dp).clip(CircleShape).clickable(onClickLabel = addPhoto) { choosing = true }) {
                if (photo != null) {
                    Image(photo, contentDescription = stringResource(R.string.profile_photo), contentScale = ContentScale.Crop, modifier = Modifier.size(120.dp).clip(CircleShape))
                } else {
                    Box(
                        Modifier.size(120.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(MediaIcons.Camera, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                val circle = LocalStyle.current.style == AppStyle.CIRCLE
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-6).dp).size(36.dp)
                        .background(if (circle) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primary, CircleShape)
                        .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp),
                        tint = if (circle) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimary)
                }
            }
            Text(addPhoto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AuthTextField(state.name, viewModel::onName, stringResource(R.string.finish_name), enabled = !state.saving)
            AuthTextField(state.status, viewModel::onStatus, stringResource(R.string.profile_status), enabled = !state.saving)
            if (state.nameMissing || state.failed) {
                Text(
                    stringResource(if (state.nameMissing) R.string.finish_name_missing else R.string.finish_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            AuthButton(stringResource(R.string.finish_continue), loading = state.saving, onClick = viewModel::save)
            if (phone.isNotBlank()) {
                Text(
                    stringResource(R.string.finish_signed_in_with, PhoneRules.pretty(phone)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (choosing) {
        PhotoSourceSheet(
            title = stringResource(R.string.profile_photo),
            choices = listOf(
                PhotoChoice(MediaIcons.Camera, stringResource(R.string.photo_take), picker::takePhoto),
                PhotoChoice(MediaIcons.Gallery, stringResource(R.string.photo_choose), picker::chooseFromGallery)
            ) + listOfNotNull(
                state.photo?.let { PhotoChoice(MediaIcons.Trash, stringResource(R.string.photo_remove), { viewModel.onPhoto(null) }, danger = true) }
            ),
            hint = stringResource(R.string.profile_photo_hint),
            onDismiss = { choosing = false }
        )
    }
}
