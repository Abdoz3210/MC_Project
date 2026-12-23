package com.lafamilia.app.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lafamilia.app.ui.theme.LocalStyle

/** One choice in [PhotoSourceSheet]. */
data class PhotoChoice(val icon: ImageVector, val label: String, val onClick: () -> Unit, val danger: Boolean = false)

/** "Take a photo / Choose from gallery / Remove photo", on the card colour with the style's corners. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSourceSheet(title: String, choices: List<PhotoChoice>, hint: String?, onDismiss: () -> Unit) {
    val corner = LocalStyle.current.corner
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = corner + 6.dp, topEnd = corner + 6.dp)
    ) {
        Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 24.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            )
            choices.forEach { choice ->
                val color = if (choice.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(corner / 2))
                        .clickable(role = Role.Button) {
                            onDismiss()
                            choice.onClick()
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(choice.icon, contentDescription = null, tint = color)
                    Text(choice.label, style = MaterialTheme.typography.bodyLarge, color = color)
                }
            }
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

