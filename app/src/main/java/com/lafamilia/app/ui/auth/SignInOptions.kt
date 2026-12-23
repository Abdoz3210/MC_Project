package com.lafamilia.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.ui.common.MediaIcons
import com.lafamilia.app.ui.theme.LocalStyle

/**
 * Under the email form: "or", then Continue with Google and Continue with phone number.
 * Each style draws the two buttons its own way, as in the design:
 * Bayt soft cards, Nile a thin outline, Circle thick round pills, Ink sharp square outlines.
 */
@Composable
fun SignInOptions(
    onGoogle: () -> Unit,
    onPhone: (() -> Unit)?,
    googleBusy: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OrDivider()
        AltButton(
            text = stringResource(R.string.auth_google),
            onClick = onGoogle,
            enabled = enabled && !googleBusy,
            busy = googleBusy
        ) { Image(GoogleLogo, contentDescription = null, modifier = Modifier.size(20.dp)) }
        if (onPhone != null) {
            AltButton(text = stringResource(R.string.auth_phone), onClick = onPhone, enabled = enabled) {
                Icon(MediaIcons.Phone, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun OrDivider() {
    val ink = LocalStyle.current.style == AppStyle.INK
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = stringResource(R.string.auth_or).let { if (ink) it.uppercase() else it },
            style = MaterialTheme.typography.labelMedium,
            fontFamily = if (ink) FontFamily.Monospace else null,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun AltButton(text: String, onClick: () -> Unit, enabled: Boolean, busy: Boolean = false, icon: @Composable () -> Unit) {
    val style = LocalStyle.current
    val colors = MaterialTheme.colorScheme
    val (shape: Shape, border: BorderStroke, container) = when (style.style) {
        AppStyle.BAYT -> Triple(RoundedCornerShape(style.corner), BorderStroke(1.dp, colors.outlineVariant), colors.surfaceContainerLowest)
        AppStyle.NILE -> Triple(RoundedCornerShape(style.corner), BorderStroke(1.dp, colors.outlineVariant), colors.surface)
        AppStyle.CIRCLE -> Triple(RoundedCornerShape(percent = 50), BorderStroke(2.dp, colors.onSurface), colors.surfaceContainerLowest)
        AppStyle.INK -> Triple(RoundedCornerShape(0.dp), BorderStroke(1.5.dp, colors.onSurface), colors.surface)
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        border = border,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = container, contentColor = colors.onSurface),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            icon()
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

/** Google's "G" in its own four colours (their sign-in button rules ask for it unchanged). */
private val GoogleLogo: ImageVector by lazy {
    ImageVector.Builder("google", 48.dp, 48.dp, 48f, 48f).apply {
        fun part(color: Long, data: String) = addPath(
            androidx.compose.ui.graphics.vector.PathParser().parsePathString(data).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color(color))
        )
        part(0xFFEA4335, "M24 9.5c3.5 0 6.6 1.2 9 3.5l6.7-6.7C35.6 2.4 30.2 0 24 0 14.6 0 6.6 5.4 2.6 13.3l7.8 6C12.3 13.6 17.6 9.5 24 9.5z")
        part(0xFF4285F4, "M46.5 24.5c0-1.6-.1-3.1-.4-4.5H24v9h12.7c-.6 3-2.3 5.5-4.8 7.2l7.6 5.9c4.4-4.1 7-10.1 7-17.6z")
        part(0xFFFBBC05, "M10.4 28.7c-.5-1.4-.8-3-.8-4.7s.3-3.2.8-4.7l-7.8-6C.9 16.6 0 20.2 0 24s.9 7.4 2.6 10.7l7.8-6z")
        part(0xFF34A853, "M24 48c6.5 0 11.9-2.1 15.9-5.8l-7.6-5.9c-2.1 1.4-4.9 2.3-8.3 2.3-6.4 0-11.7-4.1-13.6-9.8l-7.8 6C6.6 42.6 14.6 48 24 48z")
    }.build()
}
