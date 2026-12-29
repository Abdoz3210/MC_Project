package com.lafamilia.app.ui.settings

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.lafamilia.app.ui.common.BaytCard
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lafamilia.app.R
import com.lafamilia.app.ui.common.BaytOutlinedButton
import com.lafamilia.app.data.settings.AppLanguage
import com.lafamilia.app.data.settings.ThemeMode
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.ui.theme.stylePreview
import com.lafamilia.app.ui.board.FamilyBoardSection
import com.lafamilia.app.ui.invite.InviteSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTitle(stringResource(R.string.settings_style))
            BaytCard {
                AppStyle.entries.forEach { style ->
                    StyleRow(
                        style = style,
                        selected = settings.style == style,
                        onSelect = { viewModel.setStyle(style) }
                    )
                }
            }

            SectionTitle(stringResource(R.string.settings_theme))
            BaytCard {
                ThemeMode.entries.forEach { mode ->
                    OptionRow(
                        label = stringResource(themeLabel(mode)),
                        selected = settings.theme == mode,
                        onSelect = { viewModel.setTheme(mode) }
                    )
                }
            }

            SectionTitle(stringResource(R.string.settings_language))
            BaytCard {
                AppLanguage.entries.forEach { language ->
                    OptionRow(
                        label = stringResource(languageLabel(language)),
                        selected = settings.language == language,
                        onSelect = { viewModel.setLanguage(language) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            BaytCard {
                // The whole row is the switch: a bigger target, and TalkBack reads label and state together.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = settings.notificationsEnabled,
                            onValueChange = viewModel::setNotifications,
                            role = Role.Switch
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.settings_notifications), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = settings.notificationsEnabled, onCheckedChange = null)
                }
            }

            Spacer(Modifier.height(8.dp))
            SectionTitle(stringResource(R.string.settings_security))
            BaytCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = settings.biometricLockEnabled,
                                onValueChange = viewModel::setBiometricLock,
                                role = Role.Switch
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.settings_biometric_lock), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(R.string.settings_biometric_lock_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = settings.biometricLockEnabled, onCheckedChange = null)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = settings.localEncryptionEnabled,
                                onValueChange = viewModel::setLocalEncryption,
                                role = Role.Switch
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.settings_local_encryption), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(R.string.settings_local_encryption_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = settings.localEncryptionEnabled, onCheckedChange = null)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            BaytCard { FamilyBoardSection() }

            Spacer(Modifier.height(8.dp))
            BaytCard { InviteSection() }

            Spacer(Modifier.height(8.dp))
            BaytOutlinedButton(onClick = { confirmReset = true }) {
                Text(stringResource(R.string.settings_reset))
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.settings_reset_title)) },
            text = { Text(stringResource(R.string.settings_reset_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.reset()
                    confirmReset = false
                }) { Text(stringResource(R.string.settings_reset_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.settings_cancel)) }
            }
        )
    }
}

/** One style choice: its name in its own heading font, a line about it, and its three main colours. */
@Composable
private fun StyleRow(style: AppStyle, selected: Boolean, onSelect: () -> Unit) {
    val (colors, type) = stylePreview(style, dark = MaterialTheme.colorScheme.background.luminance() < 0.5f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(styleName(style)),
                style = type.titleLarge.copy(fontSize = 20.sp, lineHeight = 28.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                stringResource(styleLine(style)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        // Decorative: the name already says which style it is.
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            listOf(colors.background, colors.primary, colors.secondary, colors.tertiaryContainer).forEach { swatch ->
                Box(
                    Modifier
                        .size(22.dp)
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .background(swatch, CircleShape)
                )
            }
        }
    }
}

private fun styleName(style: AppStyle): Int = when (style) {
    AppStyle.BAYT -> R.string.style_bayt
    AppStyle.NILE -> R.string.style_nile
    AppStyle.CIRCLE -> R.string.style_circle
    AppStyle.INK -> R.string.style_ink
}

private fun styleLine(style: AppStyle): Int = when (style) {
    AppStyle.BAYT -> R.string.style_bayt_line
    AppStyle.NILE -> R.string.style_nile_line
    AppStyle.CIRCLE -> R.string.style_circle_line
    AppStyle.INK -> R.string.style_ink_line
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

private fun languageLabel(language: AppLanguage): Int = when (language) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.ENGLISH -> R.string.settings_language_english
    AppLanguage.ARABIC -> R.string.settings_language_arabic
}

@Composable
private fun SectionTitle(text: String) {
    // heading(): TalkBack users can jump between sections.
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp).semantics { heading() }
    )
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp))
    }
}
