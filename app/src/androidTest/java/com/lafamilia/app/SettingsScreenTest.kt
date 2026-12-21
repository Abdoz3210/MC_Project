package com.lafamilia.app

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lafamilia.app.ui.settings.SettingsScreen
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Settings are saved in DataStore, so each test puts the theme back to "Follow system" at the end. */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    @After
    fun restoreTheme() {
        // "Follow system" appears twice (Theme and Language). Theme is the upper section, so [0] is the theme one.
        compose.onAllNodesWithText(text(R.string.settings_theme_system))[0].performClick()
        compose.waitForIdle()
    }

    @Test
    fun choosingDark_selectsDarkOnly() {
        compose.setContent { SettingsScreen(onBack = {}) }

        compose.onNodeWithText(text(R.string.settings_theme_dark)).performClick()
        compose.waitForIdle()

        compose.onNodeWithText(text(R.string.settings_theme_dark)).assertIsSelected()
        compose.onNodeWithText(text(R.string.settings_theme_light)).assertIsNotSelected()
    }

    @Test
    fun choosingLight_selectsLight() {
        compose.setContent { SettingsScreen(onBack = {}) }

        compose.onNodeWithText(text(R.string.settings_theme_light)).performClick()
        compose.waitForIdle()

        compose.onNodeWithText(text(R.string.settings_theme_light)).assertIsSelected()
    }
}
