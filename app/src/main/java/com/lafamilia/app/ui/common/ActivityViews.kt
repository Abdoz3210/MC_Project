package com.lafamilia.app.ui.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.provider.Settings
import com.lafamilia.app.R
import com.lafamilia.app.domain.ActivityKind
import com.lafamilia.app.domain.ActivitySummary

/** "typing…" in a direct chat; "Sara is typing…", "Sara and Omar are typing…" in a group. */
@Composable
fun activityText(summary: ActivitySummary, isGroup: Boolean): String {
    val recording = summary.kind == ActivityKind.RECORDING
    val names = summary.names
    if (!isGroup || names.isEmpty()) return stringResource(if (recording) R.string.activity_recording else R.string.activity_typing)
    return when (names.size) {
        1 -> stringResource(if (recording) R.string.activity_recording_one else R.string.activity_typing_one, names[0])
        2 -> stringResource(if (recording) R.string.activity_recording_two else R.string.activity_typing_two, names[0], names[1])
        else -> pluralStringResource(
            if (recording) R.plurals.activity_recording_many else R.plurals.activity_typing_many,
            names.size - 1, names[0], names.size - 1
        )
    }
}

/**
 * One line saying who is typing or recording. Recording starts with a pulsing red dot; typing
 * ends with three dots that blink in turn. With "remove animations" on, both stay still.
 */
@Composable
fun ActivityLine(
    summary: ActivitySummary,
    isGroup: Boolean,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val recording = summary.kind == ActivityKind.RECORDING
    val still = animationsOff()
    Row(modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        if (recording) {
            val pulse = if (still) 1f else pulse(1f, 0.3f, 500)
            Box(Modifier.size(8.dp).alpha(pulse).background(MaterialTheme.colorScheme.error, CircleShape))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            activityText(summary, isGroup),
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (!recording && !still) {
            Spacer(Modifier.width(4.dp))
            TypingDots(color)
        }
    }
}

@Composable
private fun TypingDots(color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(3) { i ->
            val a = pulse(0.25f, 1f, 600, delay = i * 200)
            Box(Modifier.size(4.dp).alpha(a).background(color, CircleShape))
        }
    }
}

@Composable
private fun pulse(from: Float, to: Float, millis: Int, delay: Int = 0): Float {
    val transition = rememberInfiniteTransition(label = "activity")
    val value by transition.animateFloat(
        initialValue = from,
        targetValue = to,
        animationSpec = infiniteRepeatable(tween(millis, delayMillis = delay), RepeatMode.Reverse),
        label = "pulse"
    )
    return value
}

/** The phone's "Remove animations" setting (animator scale 0). */
@Composable
private fun animationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}
