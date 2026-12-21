package com.lafamilia.app.ui.board

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lafamilia.app.R
import com.lafamilia.app.util.IntentHelper

/** Settings section that opens the Flutter family board app. */
@Composable
fun FamilyBoardSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val missing = stringResource(R.string.board_not_installed)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.board_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.board_body), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(
            onClick = {
                if (!IntentHelper.openFamilyBoard(context)) {
                    Toast.makeText(context, missing, Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.board_open)) }
    }
}
