package com.lafamilia.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lafamilia.app.data.InMemoryChatRepository
import com.lafamilia.app.data.InMemoryGroupRepository
import com.lafamilia.app.domain.GroupInfo
import com.lafamilia.app.domain.GroupMember
import com.lafamilia.app.ui.group.GroupInfoScreen
import com.lafamilia.app.ui.group.GroupInfoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Group info: roles are visible, admins get the member options, members do not. */
@RunWith(AndroidJUnit4::class)
class GroupInfoScreenTest {

    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val me = InMemoryChatRepository.ME

    private fun group(iAmAdmin: Boolean) = GroupInfo(
        id = "g1", name = "Family", description = "Weekend plans", createdBy = me, createdAt = 1_700_000_000_000L,
        members = listOf(GroupMember(me, "Abdo", iAmAdmin), GroupMember("u-mona", "Mona", false)),
        onlyAdminsEdit = false, onlyAdminsSend = false
    )

    private fun show(repo: InMemoryGroupRepository) {
        val viewModel = GroupInfoViewModel("g1", repo, InMemoryChatRepository())
        compose.setContent {
            GroupInfoScreen(conversationId = "g1", onBack = {}, onLeft = {}, viewModel = viewModel)
        }
    }

    @Test
    fun showsTheGroupAndWhoIsAdmin() {
        show(InMemoryGroupRepository(group(iAmAdmin = true)))
        compose.onNodeWithText("Family").assertIsDisplayed()
        compose.onNodeWithText("Weekend plans").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.group_you)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.group_admin)).assertIsDisplayed()
    }

    @Test
    fun admin_makesMonaAdminFromHerRow() {
        val repo = InMemoryGroupRepository(group(iAmAdmin = true))
        show(repo)
        compose.onNodeWithText("Mona").performClick()
        compose.onNodeWithText(context.getString(R.string.group_make_admin)).performClick()
        compose.waitForIdle()
        assertTrue(repo.group.value!!.members.first { it.id == "u-mona" }.isAdmin)
        assertEquals(2, compose.onAllNodesWithText(context.getString(R.string.group_admin)).fetchSemanticsNodes().size)
    }

    @Test
    fun member_seesNoAdminControls() {
        show(InMemoryGroupRepository(group(iAmAdmin = false)))
        compose.onNodeWithText("Mona").performClick()
        assertEquals(0, compose.onAllNodesWithText(context.getString(R.string.group_make_admin)).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText(context.getString(R.string.group_add_members)).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText(context.getString(R.string.group_settings)).fetchSemanticsNodes().size)
    }
}
