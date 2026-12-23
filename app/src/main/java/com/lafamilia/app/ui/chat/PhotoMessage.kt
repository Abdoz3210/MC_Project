package com.lafamilia.app.ui.chat

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lafamilia.app.R
import com.lafamilia.app.domain.Message
import com.lafamilia.app.ui.theme.LocalStyle
import com.lafamilia.app.util.ImageShrink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A photo inside a bubble, in its own shape (kept between tall and wide), with the style's
 * corners. While it downloads, a soft box with a spinner holds its place. Tap opens it full screen.
 */
@Composable
internal fun PhotoContent(message: Message, load: suspend (Message) -> String?, onOpen: (String) -> Unit) {
    val media = message.media ?: return
    val path by produceState(media.localPath, message.id, media.localPath) { value = load(message) }
    val bitmap by produceState<ImageBitmap?>(null, path) { value = path?.let { decode(it, 900) } }
    val ratio = if (media.width > 0 && media.height > 0) (media.width.toFloat() / media.height).coerceIn(0.6f, 1.8f) else 4f / 3f
    val open = stringResource(R.string.photo_open)
    Box(
        modifier = Modifier
            .width(240.dp)
            .aspectRatio(ratio)
            .clip(RoundedCornerShape((LocalStyle.current.corner - 6.dp).coerceAtLeast(4.dp)))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = path != null, onClickLabel = open) { path?.let(onOpen) },
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(image, contentDescription = stringResource(R.string.notify_photo), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        }
    }
}

/** The photo on black, full screen. Pinch to zoom, drag to look around, the cross to close. */
@Composable
internal fun PhotoViewer(path: String, onClose: () -> Unit) {
    val bitmap by produceState<ImageBitmap?>(null, path) { value = decode(path, ImageShrink.PHOTO_SIDE) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale == 1f) Offset.Zero else offset + pan
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            bitmap?.let {
                Image(
                    it,
                    contentDescription = stringResource(R.string.notify_photo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                )
            } ?: CircularProgressIndicator(color = Color.White)
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.chat_cancel))
            }
        }
    }
}

private suspend fun decode(path: String, maxSide: Int): ImageBitmap? = withContext(Dispatchers.IO) {
    val file = File(path)
    if (!file.exists()) return@withContext null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val options = BitmapFactory.Options().apply { inSampleSize = ImageShrink.sampleSize(bounds.outWidth, bounds.outHeight, maxSide) }
    BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}
