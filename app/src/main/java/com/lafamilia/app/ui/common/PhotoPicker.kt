package com.lafamilia.app.ui.common

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

/** Opens the phone's own camera or photo picker. Neither needs a permission from the user. */
class PhotoPicker internal constructor(private val camera: () -> Unit, private val gallery: () -> Unit) {
    fun takePhoto() = camera()
    fun chooseFromGallery() = gallery()
}

@Composable
fun rememberPhotoPicker(onPicked: (Uri) -> Unit): PhotoPicker {
    val context = LocalContext.current
    // Kept across rotation: the camera app may run while our screen is rebuilt.
    var pending by rememberSaveableUri()
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pending
        if (ok && uri != null) onPicked(uri)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPicked(uri)
    }
    return remember(camera, gallery) {
        PhotoPicker(
            camera = {
                val uri = newCameraFile(context)
                pending = uri
                camera.launch(uri)
            },
            gallery = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )
    }
}

@Composable
private fun rememberSaveableUri() = rememberSaveable(saver = androidx.compose.runtime.saveable.Saver<androidx.compose.runtime.MutableState<Uri?>, String>(
    save = { it.value?.toString() ?: "" },
    restore = { androidx.compose.runtime.mutableStateOf(if (it.isEmpty()) null else Uri.parse(it)) }
)) { androidx.compose.runtime.mutableStateOf<Uri?>(null) }

/** A fresh file in the cache for the camera app to write into, shared through our FileProvider. */
private fun newCameraFile(context: Context): Uri {
    val folder = File(context.cacheDir, "camera").apply { mkdirs() }
    folder.listFiles()?.forEach { it.delete() }            // only the last shot is ever needed
    val file = File(folder, "shot_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}
