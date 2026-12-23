package com.lafamilia.app.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lafamilia.app.AppGraph
import com.lafamilia.app.R
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.ui.theme.LocalStyle
import kotlinx.coroutines.flow.flowOf

/** Whether this person has the tick; updates live. */
@Composable
fun rememberVerified(userId: String?): Boolean {
    val verified by remember(userId) {
        if (userId.isNullOrEmpty()) flowOf(false) else AppGraph.verifiedMarks.observe(userId)
    }.collectAsStateWithLifecycle(initialValue = false)
    return verified
}

/** The other person's tick in a one-to-one chat. */
@Composable
fun rememberChatVerified(conversationId: String, isGroup: Boolean): Boolean {
    val verified by remember(conversationId, isGroup) {
        if (isGroup) flowOf(false) else AppGraph.verifiedMarks.observeForConversation(conversationId)
    }.collectAsStateWithLifecycle(initialValue = false)
    return verified
}

/**
 * The small tick next to a name. Round in Bayt (green), Nile (teal) and Circle (sun yellow);
 * a square stamp in Ink.
 */
@Composable
fun VerifiedTick(size: Dp = 16.dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val style = LocalStyle.current.style
    val (background, mark) = when (style) {
        AppStyle.BAYT -> colors.secondary to colors.onSecondary
        AppStyle.CIRCLE -> colors.tertiary to colors.onTertiary
        else -> colors.primary to colors.onPrimary
    }
    val label = stringResource(R.string.verified_tick)
    Box(
        modifier
            .size(size)
            .background(background, if (style == AppStyle.INK) RectangleShape else CircleShape)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = mark, modifier = Modifier.size(size * 0.72f))
    }
}

/** "Verified" / "Not verified" under an email or phone number on the profile. */
@Composable
fun VerifiedBadge(verified: Boolean) {
    val colors = MaterialTheme.colorScheme
    val style = LocalStyle.current.style
    val text = stringResource(if (verified) R.string.verified_yes else R.string.verified_no)
    when (style) {
        AppStyle.INK -> Text(
            text.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            color = if (verified) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier
                .border(BorderStroke(1.dp, if (verified) colors.primary else colors.outline), RectangleShape)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
        AppStyle.NILE -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (verified) Icon(Icons.Filled.Check, null, tint = colors.primary, modifier = Modifier.size(15.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (verified) FontWeight.SemiBold else FontWeight.Normal,
                color = if (verified) colors.primary else colors.onSurfaceVariant
            )
        }
        else -> {
            val (bg, fg) = when {
                !verified -> colors.surfaceVariant to colors.onSurfaceVariant
                style == AppStyle.CIRCLE -> colors.tertiaryContainer to colors.onTertiaryContainer
                else -> colors.secondaryContainer to colors.onSecondaryContainer
            }
            Row(
                Modifier
                    .background(bg, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (verified) Icon(Icons.Filled.Check, null, tint = fg, modifier = Modifier.size(14.dp))
                Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = fg)
            }
        }
    }
}

