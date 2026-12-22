package com.lafamilia.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lafamilia.app.R
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.ui.theme.LocalStyle

/**
 * "edited" next to the time of a changed message, in the voice of each style:
 * Bayt writes it in italics, Nile keeps it small and plain, Circle puts it on a sun-yellow
 * pill, and Ink sets it in small capitals.
 */
@Composable
internal fun EditedLabel(color: Color) {
    val word = stringResource(R.string.chat_edited)
    val a11y = stringResource(R.string.a11y_edited)
    val small = MaterialTheme.typography.labelSmall
    val modifier = Modifier.semantics { contentDescription = a11y }
    when (LocalStyle.current.style) {
        AppStyle.BAYT -> Text(word, style = small.copy(fontStyle = FontStyle.Italic), color = color.copy(alpha = 0.8f), modifier = modifier)
        AppStyle.NILE -> Text(word, style = small, color = color.copy(alpha = 0.8f), modifier = modifier)
        AppStyle.CIRCLE -> Text(
            word,
            style = small.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = modifier
                .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(50))
                .padding(horizontal = 7.dp)
        )
        AppStyle.INK -> Text(
            word.uppercase(),
            style = small.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
            color = color.copy(alpha = 0.8f),
            modifier = modifier
        )
    }
}
