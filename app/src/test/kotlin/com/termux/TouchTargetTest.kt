package com.termux

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.termux.ui.actionbar.AgentActionBar
import com.termux.ui.theme.AgentTermTheme
import com.termux.ui.topbar.TopBar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class TouchTargetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(sdk = [28], qualifiers = "w412dp-h915dp-xxhdpi")
    fun phone412dpFitsFixedActionBarAndMeetsTargets() {
        renderChrome()
        assertTopBarAndActionBar()
        composeRule.onAllNodesWithTag("agent_action_bar_scroll").assertCountEquals(0)
    }

    @Test
    @Config(sdk = [28], qualifiers = "w360dp-h800dp-xxhdpi")
    fun compact360dpFitsFixedActionBarAndMeetsTargets() {
        renderChrome()
        assertTopBarAndActionBar()
        composeRule.onAllNodesWithTag("agent_action_bar_scroll").assertCountEquals(0)
    }

    private fun renderChrome() {
        composeRule.setContent {
            AgentTermTheme {
                Column {
                    TopBar(
                        sessions = emptyList(),
                        activeId = null,
                        onSelectSession = {},
                        onCloseSession = {},
                        onOpenLauncher = {},
                        onOpenSwitcher = {},
                        onOpenSettings = {}
                    )
                    AgentActionBar(
                        hasActiveSession = true,
                        onPickImage = {},
                        onPickFile = {},
                        onPasteImage = {},
                        onSendEscape = {},
                        onSendTab = {},
                        onSendCtrlC = {},
                        onSendSlash = {},
                        onSendEnter = {},
                        onToggleTray = {}
                    )
                }
            }
        }
    }

    private fun assertTopBarAndActionBar() {
        listOf(
            "Launch new agent session",
            "Open session switcher",
            "Open settings"
        ).forEach { desc ->
            composeRule.onNodeWithContentDescription(desc)
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        listOf(
            "Attach (image, document, clipboard image)",
            "Enter",
            "More keys and snippets"
        ).forEach { desc ->
            composeRule.onNodeWithContentDescription(desc)
                .assertWidthIsAtLeast(44.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }
}
