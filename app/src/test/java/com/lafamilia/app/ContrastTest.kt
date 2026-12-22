package com.lafamilia.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.lafamilia.app.domain.Presence
import com.lafamilia.app.ui.common.presenceColor
import com.lafamilia.app.ui.theme.*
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
        assertText("onPrimary on primary", Color.White, BaytTerracotta)
        assertText("primary on background", BaytTerracotta, BaytSand)
        assertText("secondary on background", BaytOlive, BaytSand)
        assertText("tertiary on background", BaytSaffronText, BaytSand)
        assertText("text on background", BaytCoffee, BaytSand)
        assertText("muted text on card", BaytCoffeeMuted, BaytCard)
        assertText("muted text on background", BaytCoffeeMuted, BaytSand)
        assertText("bubble text", BaytOnTerracottaContainer, BaytTerracottaContainer)
        assertText("text on saffron", BaytOnSaffron, BaytSaffron)
        assertText("error on background", BaytError, BaytSand)
    }

    @Test
    fun darkTheme_textIsReadable() {
        assertText("onPrimary on primary", BaytNight, BaytClay)
        assertText("primary on background", BaytClay, BaytNight)
        assertText("secondary on background", BaytSage, BaytNight)
        assertText("tertiary on background", BaytSaffronNight, BaytNight)
        assertText("text on card", BaytCream, BaytNightCard)
        assertText("muted text on card", BaytCreamMuted, BaytNightCard)
        assertText("bubble text", BaytOnClayContainer, BaytClayContainer)
        assertText("error on background", BaytErrorNight, BaytNight)
    }

    @Test
    fun fridgeNotes_areReadable() {
        for (paper in NotePaper) assertText("note ink", NoteInk, paper)
    }

    @Test
    fun presenceDots_areVisibleInBothThemes() {
        for (presence in Presence.entries) {
            for (background in listOf(BaytSand, BaytNight)) {
                val r = ratio(presenceColor(presence), background)
                assertTrue("$presence dot: ${"%.2f".format(r)}:1 is below 3:1", r >= 3.0)
            }
        }
    }
}
