package com.lafamilia.app

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasCategories
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.espresso.intent.matcher.IntentMatchers.toPackage
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lafamilia.app.ui.board.FamilyBoardSection
import com.lafamilia.app.util.FamilyBoard
import com.lafamilia.app.util.IntentHelper
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.hasItem
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * La Familia → Flutter board: both intents are explicit and carry what the board needs.
 * Espresso Intents answers them, so the test passes even without the board app installed.
 */
@RunWith(AndroidJUnit4::class)
class FamilyBoardIntentsTest {

    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        Intents.init()
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @After
    fun tearDown() = Intents.release()

    @Test
    fun addToBoard_sendsTheTextAndChat_toTheBoardAppOnly() {
        compose.setContent { }
        val started = IntentHelper.addToFamilyBoard(context, "Buy milk and bread", "c1")

        assertTrue(started)
        intended(
            allOf(
                hasAction(Intent.ACTION_SEND),
                hasType("text/plain"),
                toPackage(FamilyBoard.PACKAGE),
                hasExtra(Intent.EXTRA_TEXT, "Buy milk and bread"),
                hasExtra(FamilyBoard.EXTRA_CONVERSATION_ID, "c1")
            )
        )
    }

    @Test
    fun settingsButton_opensTheBoardApp() {
        compose.setContent { FamilyBoardSection() }
        compose.onNodeWithText(context.getString(R.string.board_open)).performClick()

        intended(
            allOf(
                hasAction(Intent.ACTION_MAIN),
                hasCategories(hasItem(Intent.CATEGORY_LAUNCHER)),
                toPackage(FamilyBoard.PACKAGE)
            )
        )
    }
}
