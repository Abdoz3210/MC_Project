package com.lafamilia.app

import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.util.AppIcon
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The icon switcher and the manifest must name the same launcher aliases, or the icon silently never changes. */
class AppIconTest {

    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test
    fun everyStyleHasALauncherAliasInTheManifest() {
        AppStyle.entries.forEach { style ->
            val alias = AppIcon.aliasOf(style).removePrefix("com.lafamilia.app")
            assertTrue("missing $alias", manifest.contains("android:name=\"$alias\""))
        }
    }

    @Test
    fun onlyBaytIsEnabledOnAFreshInstall() {
        val enabled = Regex("""android:name="(\.Launcher\w+)"\s+android:enabled="true"""").findAll(manifest).map { it.groupValues[1] }.toList()
        assertEquals(listOf(".LauncherBayt"), enabled)
    }
}
