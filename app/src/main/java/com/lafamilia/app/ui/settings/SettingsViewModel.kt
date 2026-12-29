package com.lafamilia.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lafamilia.app.data.settings.AppLanguage
import com.lafamilia.app.data.settings.AppSettings
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.data.settings.SettingsRepository
import com.lafamilia.app.data.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** AndroidViewModel gives us the Application, which DataStore needs to find its file. */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository.from(application)

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { repository.setTheme(mode) }
    }

    fun setStyle(style: AppStyle) {
        viewModelScope.launch { repository.setStyle(style) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifications(enabled) }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { repository.setBiometricLock(enabled) }
    }

    fun setLocalEncryption(enabled: Boolean) {
        viewModelScope.launch { repository.setLocalEncryption(enabled) }
    }

    fun reset() {
        viewModelScope.launch { repository.reset() }
    }
}
