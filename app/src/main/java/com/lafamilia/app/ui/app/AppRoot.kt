package com.lafamilia.app.ui.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import com.lafamilia.app.util.AppIcon
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lafamilia.app.data.settings.SettingsRepository
import com.lafamilia.app.data.settings.ThemeMode
import com.lafamilia.app.navigation.AppNavHost
import com.lafamilia.app.security.BiometricLockGate
import com.lafamilia.app.ui.theme.LaFamiliaTheme
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/**
 * The root of the UI. It reads the saved settings from DataStore and applies
 * the chosen language and theme to the whole app, so a change in Settings shows instantly.
 */
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val repository = remember { SettingsRepository.from(context) }
    // null until the saved settings are read (a few milliseconds), so reopening the app shows the
    // saved style straight away instead of flashing Bayt first.
    val saved by repository.settings.collectAsStateWithLifecycle(initialValue = null)

    // The home-screen icon follows the saved style (also fixes it if it was changed elsewhere).
    LaunchedEffect(repository) {
        repository.settings.map { it.style }.distinctUntilChanged().collect { AppIcon.apply(context, it) }
    }

    val settings = saved ?: return

    // Android 13+: ask once to show message notifications, while they are switched on in Settings.
    if (settings.notificationsEnabled && Build.VERSION.SDK_INT >= 33) {
        var asked by rememberSaveable { mutableStateOf(false) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        LaunchedEffect(asked) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!asked && !granted) {
                asked = true
                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val darkTheme = when (settings.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LocaleWrapper(language = settings.language) {
        LaFamiliaTheme(darkTheme = darkTheme, style = settings.style) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                BiometricLockGate(enabled = settings.biometricLockEnabled) {
                    AppNavHost()
                }
            }
        }
    }
}
