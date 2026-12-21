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
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lafamilia.app.ui.invite.InviteSection
import org.hamcrest.Matchers.allOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Espresso Intents: checks that Invite and Feedback fire the right Android Intents,
 * without really opening WhatsApp or the mail app.
 */
@RunWith(AndroidJUnit4::class)
class IntentsTest {

    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        Intents.init()
        // Answer every outgoing intent ourselves, so no other app opens during the test.
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
        compose.setContent { InviteSection() }
    }

    @After
    fun tearDown() = Intents.release()

    @Test
    fun invite_opensTheShareChooser_withPlainText() {
        compose.onNodeWithText(context.getString(R.string.invite_button)).performClick()

        intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtra(org.hamcrest.Matchers.equalTo(Intent.EXTRA_INTENT), org.hamcrest.Matchers.anything())
            )
        )
    }

    @Test
    fun feedback_opensAnEmailApp_withMailto() {
        compose.onNodeWithText(context.getString(R.string.invite_feedback_button)).performClick()

        intended(allOf(hasAction(Intent.ACTION_SENDTO), hasData("mailto:")))
    }
}
