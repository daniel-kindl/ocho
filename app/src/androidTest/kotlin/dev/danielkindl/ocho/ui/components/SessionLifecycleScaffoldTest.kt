package dev.danielkindl.ocho.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.danielkindl.ocho.domain.model.SessionStatus
import dev.danielkindl.ocho.ui.theme.OchoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The back gesture must never leave a session that keeps running without asking. */
class SessionLifecycleScaffoldTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var stopCount = 0

    @Test
    fun back_during_the_count_in_asks_before_stopping() = assertBackAsks(SessionStatus.CountingDown)

    @Test
    fun back_while_running_asks_before_stopping() = assertBackAsks(SessionStatus.Running)

    @Test
    fun back_while_paused_asks_before_stopping() = assertBackAsks(SessionStatus.Paused)

    private fun assertBackAsks(status: SessionStatus) {
        composeRule.setContent {
            OchoTheme {
                SessionLifecycleScaffold(
                    status = status,
                    onSessionFinished = {},
                    onStopSession = { stopCount++ },
                ) {
                    Text("Session")
                }
            }
        }

        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText("Exit workout?").assertIsDisplayed()
        assertEquals("Back alone must not stop the session", 0, stopCount)

        composeRule.onNodeWithText("Stop").performClick()
        composeRule.runOnIdle { assertEquals(1, stopCount) }
    }
}
