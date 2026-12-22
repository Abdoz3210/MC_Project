package com.lafamilia.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.domain.VoiceRules
import com.lafamilia.app.ui.common.MediaIcons
import com.lafamilia.app.ui.theme.LocalStyle

/**
 * The mic: hold to record, let go to send, slide towards the start side to cancel. It grows
 * while recording. Circle uses its sun yellow, the other styles their main colour.
 * TalkBack users double-tap to start and double-tap again to send.
 */
@Composable
internal fun RecordButton(recording: Boolean, onStart: () -> Unit, onEnd: (cancelled: Boolean) -> Unit) {
    val start by rememberUpdatedState(onStart)
    val end by rememberUpdatedState(onEnd)
    val isRecording by rememberUpdatedState(recording)
    val cancelPx = with(LocalDensity.current) { VoiceRules.CANCEL_DRAG_DP.dp.toPx() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val circle = LocalStyle.current.style == AppStyle.CIRCLE
    val background = if (circle) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primary
    val foreground = if (circle) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimary
    val label = stringResource(if (recording) R.string.voice_release_to_send else R.string.voice_hold_to_record)
    Box(
        modifier = Modifier
            .size(if (recording) 64.dp else 52.dp)
            .then(if (recording) Modifier.border(6.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape) else Modifier)
            .background(background, CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick { if (isRecording) end(false) else start(); true }
            }
            .pointerInput(cancelPx, rtl) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    start()
                    var cancelled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val dx = (change.position.x - down.position.x).let { if (rtl) -it else it }
                        if (dx < -cancelPx) {
                            cancelled = true
                            break
                        }
                        if (!change.pressed) break
                    }
                    end(cancelled)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(MediaIcons.Mic, contentDescription = null, tint = foreground, modifier = Modifier.size(if (recording) 28.dp else 24.dp))
    }
}

/** In place of the text field while recording: red dot, timer, and how to cancel. */
@Composable
internal fun RecordingBar(elapsedMs: Long, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(52.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(26.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RecordingDot()
        Text(VoiceRules.clock(elapsedMs), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.voice_slide_to_cancel),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
    }
}
