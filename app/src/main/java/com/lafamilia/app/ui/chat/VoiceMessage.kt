package com.lafamilia.app.ui.chat

import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.domain.Message
import com.lafamilia.app.domain.VoiceRules
import com.lafamilia.app.ui.common.MediaIcons
import com.lafamilia.app.ui.theme.LocalStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Only one voice note plays at a time: starting another stops the first. */
private object VoicePlayer {
    var current: MediaPlayer? = null
    var owner: String? = null
    var onStop: (() -> Unit)? = null

    fun play(id: String, path: String, onDone: () -> Unit): MediaPlayer? {
        stop()
        return runCatching {
            MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener { stop() }
                start()
            }
        }.getOrNull()?.also {
            current = it
            owner = id
            onStop = onDone
        }
    }

    fun stop() {
        current?.let { runCatching { it.stop() }; it.release() }
        current = null
        owner = null
        onStop?.invoke()
        onStop = null
    }
}

/**
 * A voice note: a round play / pause button, the waveform (played part solid, the rest faded)
 * and the length. Each style draws its bars its own way, as in the design.
 */
@Composable
internal fun VoiceContent(message: Message, load: suspend (Message) -> String?, mine: Boolean) {
    val media = message.media ?: return
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(playing) {
        while (playing) {
            val player = VoicePlayer.current
            if (player == null || VoicePlayer.owner != message.id) {
                playing = false
                progress = 0f
                break
            }
            // Some phones never call the "finished" listener, so also stop once it is no longer playing.
            if (!runCatching { player.isPlaying }.getOrDefault(false)) {
                VoicePlayer.stop()
                break
            }
            progress = runCatching { player.currentPosition.toFloat() / player.duration.coerceAtLeast(1) }.getOrDefault(0f)
            delay(80)
        }
    }
    DisposableEffect(message.id) { onDispose { if (VoicePlayer.owner == message.id) VoicePlayer.stop() } }

    val play = stringResource(R.string.voice_play)
    val pause = stringResource(R.string.voice_pause)
    val content = LocalContentColor.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledIconButton(
            onClick = {
                if (playing) {
                    VoicePlayer.stop()
                } else scope.launch {
                    loading = true
                    val path = load(message)
                    loading = false
                    if (path != null && VoicePlayer.play(message.id, path) { playing = false; progress = 0f } != null) playing = true
                }
            },
            modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Icon(if (playing) MediaIcons.Pause else MediaIcons.Play, contentDescription = if (playing) pause else play, modifier = Modifier.size(20.dp))
        }
        Column {
            val described = stringResource(R.string.voice_note_a11y, VoiceRules.clock(media.durationMs))
            Waveform(
                bars = media.waveform.ifEmpty { List(VoiceRules.BARS) { 30 } },
                progress = progress,
                color = content,
                modifier = Modifier.width(150.dp).height(28.dp).semantics { contentDescription = described }
            )
            Text(
                VoiceRules.clock(if (playing) (media.durationMs * progress).toLong() else media.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.8f)
            )
        }
    }
}

/** Bars in the style's shape: rounded (Bayt), fine (Nile), thick and round (Circle), square (Ink). */
@Composable
internal fun Waveform(bars: List<Int>, progress: Float, color: Color, modifier: Modifier = Modifier) {
    val (widthRatio, round) = when (LocalStyle.current.style) {
        AppStyle.BAYT -> 0.5f to true
        AppStyle.NILE -> 0.4f to true
        AppStyle.CIRCLE -> 0.65f to true
        AppStyle.INK -> 0.35f to false
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        val step = size.width / bars.size
        val barWidth = step * widthRatio
        bars.forEachIndexed { i, value ->
            val h = (size.height * value / 100f).coerceAtLeast(2f)
            val index = if (rtl) bars.size - 1 - i else i
            val x = index * step + (step - barWidth) / 2
            val played = (i + 0.5f) / bars.size <= progress
            drawRoundRect(
                color = color.copy(alpha = if (played) 1f else 0.4f),
                topLeft = Offset(x, (size.height - h) / 2),
                size = Size(barWidth, h),
                cornerRadius = if (round) CornerRadius(barWidth / 2) else CornerRadius.Zero
            )
        }
    }
}

/** The red dot that pulses while recording. */
@Composable
internal fun RecordingDot() {
    Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.error, CircleShape))
}
