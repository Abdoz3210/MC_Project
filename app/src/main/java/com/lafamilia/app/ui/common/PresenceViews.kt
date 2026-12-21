package com.lafamilia.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.domain.Presence

/** Green = online, amber = away, grey = offline. The ring keeps it visible on any avatar colour. */
@Composable
fun PresenceDot(presence: Presence, modifier: Modifier = Modifier) {
    val label = stringResource(presenceLabel(presence))
    Box(
        modifier = modifier
            .size(14.dp)
            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            .background(presenceColor(presence), CircleShape)
            .semantics { contentDescription = label }
    )
}

fun presenceLabel(presence: Presence): Int = when (presence) {
    Presence.ONLINE -> R.string.presence_online
    Presence.AWAY -> R.string.presence_away
    Presence.OFFLINE -> R.string.presence_offline
}

fun presenceColor(presence: Presence): Color = when (presence) {
    Presence.ONLINE -> Color(0xFF2E7D32)
    Presence.AWAY -> Color(0xFFF9A825)
    Presence.OFFLINE -> Color(0xFF9E9E9E)
}
