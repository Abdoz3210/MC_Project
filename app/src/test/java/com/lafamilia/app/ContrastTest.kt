package com.lafamilia.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.ui.common.presenceColor
import com.lafamilia.app.ui.theme.FamilyBackgroundDark
import com.lafamilia.app.ui.theme.FamilyBackgroundLight
import com.lafamilia.app.ui.theme.FamilyOnPrimaryContainerDark
import com.lafamilia.app.ui.theme.FamilyOnPrimaryContainerLight
import com.lafamilia.app.ui.theme.FamilyOnPrimaryDark
import com.lafamilia.app.ui.theme.FamilyOnPrimaryLight
import com.lafamilia.app.ui.theme.FamilyPrimaryContainerDark
import com.lafamilia.app.ui.theme.FamilyPrimaryContainerLight
import com.lafamilia.app.ui.theme.FamilyPrimaryDark
import com.lafamilia.app.ui.theme.FamilyPrimaryLight
import com.lafamilia.app.ui.theme.FamilySecondaryDark
import com.lafamilia.app.ui.theme.FamilySecondaryLight
import com.lafamilia.app.ui.theme.FamilyTertiaryDark
import com.lafamilia.app.ui.theme.FamilyTertiaryLight
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Issue #61, readable contrast. WCAG 2.1 asks 4.5:1 for normal text and 3:1 for icons and
 * other shapes people need to see. The brand colours are checked here so a later change
 * cannot make text unreadable without a test failing.
 */
class ContrastTest {

    private fun ratio(a: Color, b: Color): Double {
        val l1 = a.luminance() + 0.05
        val l2 = b.luminance() + 0.05
        return (maxOf(l1, l2) / minOf(l1, l2)).toDouble()
    }

    private fun assertText(name: String, text: Color, background: Color) {
        val r = ratio(text, background)
        assertTrue("$name: ${"%.2f".format(r)}:1 is below 4.5:1", r >= 4.5)
    }

    @Test
    fun lightTheme_textIsReadable() {
        assertText("onPrimary on primary", FamilyOnPrimaryLight, FamilyPrimaryLight)
        assertText("primary on background", FamilyPrimaryLight, FamilyBackgroundLight)
        assertText("secondary on background", FamilySecondaryLight, FamilyBackgroundLight)
        assertText("tertiary on background", FamilyTertiaryLight, FamilyBackgroundLight)
        assertText("bubble text", FamilyOnPrimaryContainerLight, FamilyPrimaryContainerLight)
    }

    @Test
    fun darkTheme_textIsReadable() {
        assertText("onPrimary on primary", FamilyOnPrimaryDark, FamilyPrimaryDark)
        assertText("primary on background", FamilyPrimaryDark, FamilyBackgroundDark)
        assertText("secondary on background", FamilySecondaryDark, FamilyBackgroundDark)
        assertText("tertiary on background", FamilyTertiaryDark, FamilyBackgroundDark)
        assertText("bubble text", FamilyOnPrimaryContainerDark, FamilyPrimaryContainerDark)
    }

    @Test
    fun presenceDots_areVisibleInBothThemes() {
        for (presence in Presence.entries) {
            for (background in listOf(FamilyBackgroundLight, FamilyBackgroundDark)) {
                val r = ratio(presenceColor(presence), background)
                assertTrue("$presence dot: ${"%.2f".format(r)}:1 is below 3:1", r >= 3.0)
            }
        }
    }
}
