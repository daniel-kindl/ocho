package dev.danielkindl.ocho.ui.session

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.domain.model.SessionSnapshot
import dev.danielkindl.ocho.domain.model.SessionStatus
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.ui.theme.OchoTheme
import dev.danielkindl.ocho.ui.theme.phaseTheme
import org.junit.Rule
import org.junit.Test

/** Every session control keeps its full touch target, however short the window is. */
class SessionLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun portrait_showsEverything() = assertUsable(DpSize(384.dp, 800.dp), fontScale = 1f)

    @Test
    fun landscape_showsEverything() = assertUsable(DpSize(800.dp, 360.dp), fontScale = 1f)

    @Test
    fun landscape_withLargeText_showsEverything() = assertUsable(DpSize(800.dp, 360.dp), fontScale = 2f)

    @Test
    fun smallPortrait_withLargeText_showsEverything() = assertUsable(DpSize(320.dp, 568.dp), fontScale = 2f)

    private fun assertUsable(size: DpSize, fontScale: Float) {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(size) then
                    DeviceConfigurationOverride.FontScale(fontScale),
            ) {
                OchoTheme {
                    RunningContent(state = RUNNING, theme = phaseTheme(Phase.WORK, dark = false), onPauseResume = {}, onStop = {})
                }
            }
        }

        composeRule.onNodeWithText("Pause").assertIsDisplayed().assertHeightIsAtLeast(96.dp)
        composeRule.onNodeWithText("Stop").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("0:42").assertIsDisplayed()
        composeRule.onNodeWithText("round 3/8").assertIsDisplayed()
        composeRule.onNodeWithText("02:18").assertIsDisplayed()
    }

    private companion object {
        val RUNNING = SessionSnapshot(
            mode = WorkoutMode.TABATA,
            status = SessionStatus.Running,
            phase = Phase.WORK,
            remainingInPhaseMillis = 42_000L,
            elapsedMillis = 138_000L,
            totalDurationMillis = 480_000L,
            currentRound = 3,
            totalRounds = 8,
        )
    }
}
