package com.termux

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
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
    fun phone412dpScrollsActionBarAndKeepsArrowTargets() {
        renderChrome()
        assertTopBarAndAttach()
        composeRule.onAllNodesWithTag("agent_action_bar_scroll").assertCountEquals(1)
        assertArrowTargets()
        assertPasteReachable()
    }

    @Test
    @Config(sdk = [28], qualifiers = "w360dp-h800dp-xxhdpi")
    fun compact360dpScrollableActionBarMeetsMinimumTouchTargets() {
        renderChrome()
        assertTopBarAndAttach()
        composeRule.onAllNodesWithTag("agent_action_bar_scroll").assertCountEquals(1)
        assertArrowTargets()
        assertPasteReachable()
    }

    private fun assertArrowTargets() {
        listOf("Left arrow", "Right arrow", "Up arrow", "Down arrow").forEach { description ->
            composeRule.onNodeWithContentDescription(description)
                .assertWidthIsAtLeast(44.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }

    private fun assertPasteReachable() {
        composeRule.onNodeWithTag("agent_action_bar_scroll")
            .performScrollToNode(hasContentDescription("Paste from clipboard"))
        composeRule.onNodeWithContentDescription("Paste from clipboard")
            .assertWidthIsAtLeast(44.dp)
            .assertHeightIsAtLeast(48.dp)
    }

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
                        onPickImage = {},
                        onPickFile = {},
                        onPasteImage = {},
                        onSendEscape = {},
                        onSendTab = {},
                        onSendCtrlC = {},
                        onSendUp = {},
                        onSendDown = {},
                        onSendLeft = {},
                        onSendRight = {},
                        onSendSlash = {},
                        onPaste = {}
                    )
                }
            }
        }
    }

    private fun assertTopBarAndAttach() {
        composeRule.onNodeWithContentDescription("Launch new agent session")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Background keep-alive status")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Open key vault")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Attach (image, document, clipboard image)")
            .assertWidthIsAtLeast(44.dp)
            .assertHeightIsAtLeast(48.dp)
    }
}
