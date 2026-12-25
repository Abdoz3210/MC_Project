package com.lafamilia.app.data.settings

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        /** Unknown or missing text gives the default instead of crashing. */
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/** The look of the app: colours, fonts and shapes. Each one has a light and a dark version. */
enum class AppStyle {
    BAYT, NILE, CIRCLE, INK;

    companion object {
        fun fromName(name: String?): AppStyle = entries.firstOrNull { it.name == name } ?: BAYT
    }
}

enum class AppLanguage(val localeTag: String?) {
    SYSTEM(null), ENGLISH("en"), ARABIC("ar");

    companion object {
        fun fromName(name: String?): AppLanguage = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/** Everything the user can change in Settings, as one immutable object. */
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val style: AppStyle = AppStyle.BAYT,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val localEncryptionEnabled: Boolean = true
)
