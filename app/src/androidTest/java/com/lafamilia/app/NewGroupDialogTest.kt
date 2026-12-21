package com.lafamilia.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lafamilia.app.domain.GroupRules
import com.lafamilia.app.domain.User
import com.lafamilia.app.ui.chatlist.NewChatDialog
import com.lafamilia.app.ui.chatlist.NewChatState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The "New group" mode of the new-chat dialog: Create waits for a name and two people. */
@RunWith(AndroidJUnit4::class)
class NewGroupDialogTest {

    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val people = listOf(User("u-mona", "Mona"), User("u-karim", "Karim"))

    @Test
    fun create_isEnabledOnlyWithANameAndTwoPeople() {
        var created = false
        compose.setContent {
            var state by remember { mutableStateOf(NewChatState(results = people)) }
            NewChatDialog(
                state = state,
                onQueryChange = {},
                onPick = {},
                onDismiss = {},
                onGroupMode = { state = state.copy(groupMode = it, picked = emptyList()) },
                onGroupNameChange = { state = state.copy(groupName = it) },
                onTogglePicked = { state = state.copy(picked = GroupRules.toggle(state.picked, it)) },
                onCreateGroup = { created = true },
                canCreateGroup = GroupRules.canCreate(state.groupName, state.picked, "me")
            )
        }
        val create = context.getString(R.string.group_create)

        compose.onNodeWithText(context.getString(R.string.group_new)).performClick()
        compose.onNodeWithText(context.getString(R.string.group_name)).performTextInput("Family")
        compose.onNodeWithText("Mona").performClick()
        compose.onNodeWithText(create).assertIsNotEnabled()

        compose.onNodeWithText("Karim").performClick()
        compose.onNodeWithText(create).assertIsEnabled().performClick()
        assertTrue(created)
    }
}
