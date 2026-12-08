package com.termux

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.termux.state.AttachKind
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
    fun phone412dpFixedActionBarShowsAllKeysWithoutScroll() {
        renderChrome()
        assertTopBarAndLeadingKeys()
        composeRule.onAllNodesWithTag("agent_action_bar_scroll").assertCountEquals(0)
        actionKeys().forEach { description ->
            composeRule.onNodeWithContentDescription(description)
                .assertWidthIsAtLeast(44.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        composeRule.onAllNodesWithContentDescription("Left arrow").assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription("Right arrow").assertCountEquals(0)
    }

    @Test
    @Config(sdk = [28], qualifiers = "w360dp-h800dp-xxhdpi")
    fun compact360dpScrollableActionBarMeetsMinimumTouchTargets() {
        renderChrome()
        assertTopBarAndLeadingKeys()
        composeRule.onNodeWithTag("agent_action_bar_scroll")
            .performScrollToNode(hasContentDescription("Paste from clipboard"))
        composeRule.onNodeWithContentDescription("Paste from clipboard")
            .assertWidthIsAtLeast(44.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onAllNodesWithContentDescription("Left arrow").assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription("Right arrow").assertCountEquals(0)
    }

    private fun actionKeys(): List<String> = listOf(
        "ESC",
        "TAB",
        "Control",
        "^C",
        "Up arrow",
        "Down arrow",
        "/",
        "Paste from clipboard"
    )

    private fun renderChrome() {
        composeRule.setContent {
            AgentTermTheme {
                Column {
                    TopBar(
                        sessions = emptyList(),
                        activeId = null,
                        metricsText = null,
                        onSelectSession = {},
                        onCloseSession = {},
                        onOpenLauncher = {},
                        onOpenVault = {}
                    )
                    AgentActionBar(
                        hasActiveSession = true,
                        attachMode = AttachKind.Image,
                        onAttachClick = {},
                        onAttachToggleMode = {},
                        onSendEscape = {},
                        onSendTab = {},
                        onSendCtrlC = {},
                        onSendUp = {},
                        onSendDown = {},
                        onSendSlash = {},
                        onPaste = {}
                    )
                }
            }
        }
    }

    private fun assertTopBarAndLeadingKeys() {
        composeRule.onNodeWithContentDescription("Launch new agent session")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Open key vault")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Attach image (long-press for file)")
            .assertWidthIsAtLeast(44.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("ESC")
            .assertWidthIsAtLeast(44.dp)
            .assertHeightIsAtLeast(48.dp)
    }
}
