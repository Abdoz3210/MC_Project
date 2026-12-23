package com.lafamilia.app.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.lafamilia.app.data.settings.AppStyle

/**
 * The home-screen icon follows the chosen style. The manifest has one launcher alias per style
 * (LauncherBayt, LauncherNile, ...); this turns the chosen one on and the others off.
 * Android may take a few seconds to show the new icon on the home screen.
 */
object AppIcon {

    /** Alias class name for each style, as declared in AndroidManifest.xml. */
    internal fun aliasOf(style: AppStyle): String = "com.lafamilia.app.Launcher" + when (style) {
        AppStyle.BAYT -> "Bayt"
        AppStyle.NILE -> "Nile"
        AppStyle.CIRCLE -> "Circle"
        AppStyle.INK -> "Ink"
    }

    /** Shows the icon of [style]. Does nothing when it is already the one shown. */
    fun apply(context: Context, style: AppStyle) {
        val pm = context.packageManager
        // The new icon is turned on before the old one goes off, so the app never has no launcher entry.
        (listOf(style) + AppStyle.entries.filter { it != style }).forEach { s ->
            val component = ComponentName(context.packageName, aliasOf(s))
            val wanted = if (s == style) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            val now = pm.getComponentEnabledSetting(component)
            // DEFAULT means "as in the manifest": only Bayt is enabled there.
            val enabledNow = now == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (now == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && s == AppStyle.BAYT)
            if (enabledNow != (s == style)) {
                // DONT_KILL_APP: switching the icon must not close the app the user is using.
                pm.setComponentEnabledSetting(component, wanted, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
