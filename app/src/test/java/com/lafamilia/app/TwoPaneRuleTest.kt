package com.lafamilia.app

import androidx.compose.ui.unit.dp
import com.lafamilia.app.ui.app.isTwoPane
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TwoPaneRuleTest {
    @Test fun phonePortrait_isOnePane() = assertFalse(isTwoPane(411.dp))
    @Test fun justBelowBreakpoint_isOnePane() = assertFalse(isTwoPane(599.dp))
    @Test fun atBreakpoint_isTwoPanes() = assertTrue(isTwoPane(600.dp))
    @Test fun phoneLandscape_isTwoPanes() = assertTrue(isTwoPane(891.dp))
    @Test fun tablet_isTwoPanes() = assertTrue(isTwoPane(1280.dp))
}
