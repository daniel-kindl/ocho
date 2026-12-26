package dev.danielkindl.ocho.ui.session

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.then
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.domain.model.AmrapConfig
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.SessionSnapshot
import dev.danielkindl.ocho.domain.model.SessionStatus
import dev.danielkindl.ocho.domain.model.TabataConfig
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.toPlan
import dev.danielkindl.ocho.ui.theme.OchoTheme
import dev.danielkindl.ocho.ui.theme.phaseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Every session control keeps its full touch target, however short the window is. */
class SessionLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun portrait_showsEverything() {
        assertUsable(DpSize(384.dp, 800.dp), fontScale = 1f)
        composeRule.onNodeWithText("next: rest 0:15").assertIsDisplayed()
    }

    @Test
    fun landscape_showsEverything() {
        assertUsable(DpSize(800.dp, 360.dp), fontScale = 1f)
        composeRule.onNodeWithText("next: rest 0:15").assertIsDisplayed()
    }

    @Test
    fun landscape_withLargeText_showsEverything() = assertUsable(DpSize(800.dp, 360.dp), fontScale = 2f)

    @Test
    fun smallPortrait_withLargeText_showsEverything() = assertUsable(DpSize(320.dp, 568.dp), fontScale = 2f)

    /** Split screen: too short to stack with room to spare, too narrow for two columns. */
    @Test
    fun narrowAndShort_keepsTheControlLabelsWhole() {
        showSession(DpSize(320.dp, 400.dp), fontScale = 2f)

        composeRule.onNodeWithText("Pause").assertIsDisplayed().assertHeightIsAtLeast(96.dp)
        composeRule.onNodeWithText("Stop").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        listOf("Pause", "Stop").forEach { label ->
            val layout = layoutOf(label)
            assertEquals("$label wraps", 1, layout.lineCount)
            // Not hasVisualOverflow: it compares the paragraph's available width, not the line's.
            val line = layout.getLineRight(0) - layout.getLineLeft(0)
            assertTrue("$label is $line wide in ${layout.size}", line <= layout.size.width + 1f)
            val height = layout.multiParagraph.height
            assertTrue("$label is $height high in ${layout.size}", height <= layout.size.height + 1f)
        }
    }

    @Test
    fun narrowAndShort_showsEverything() = assertUsable(DpSize(320.dp, 400.dp), fontScale = 1f)

    @Test
    fun amrap_countsWithTheLargeControl() {
        var counted = 0
        composeRule.setContent {
            OchoTheme {
                RunningContent(
                    state = RUNNING.copy(mode = WorkoutMode.AMRAP, totalRounds = 0, countedRounds = 4),
                    plan = SessionRequest.Amrap(AmrapConfig(480_000L)).toPlan(),
                    theme = phaseTheme(Phase.WORK, dark = false),
                    actions = SessionActions({}, {}, {}, onCountRound = { counted++ }),
                )
            }
        }

        composeRule.onNodeWithText("4 rounds").assertIsDisplayed()
        composeRule.onNodeWithText("Round").assertHeightIsAtLeast(96.dp).performClick()
        composeRule.onNodeWithText("Pause").assertIsDisplayed()
        composeRule.onNodeWithText("Stop").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(1, counted) }
    }

    @Test
    fun clock_isLargeAndKeepsItsSizeWhileItCounts() {
        var remaining by mutableLongStateOf(600_000L)
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(384.dp, 800.dp))) {
                OchoTheme {
                    RunningContent(
                        state = RUNNING.copy(remainingInPhaseMillis = remaining),
                        plan = PLAN,
                        theme = phaseTheme(Phase.WORK, dark = false),
                        actions = SessionActions({}, {}, {}, {}),
                    )
                }
            }
        }
        val sizes = listOf(600_000L to "10:00", 599_000L to "9:59", 11_000L to "0:11").map { (millis, text) ->
            remaining = millis
            composeRule.waitForIdle()
            layoutOf(text).layoutInput.style.fontSize.value
        }

        assertTrue("The clock is only ${sizes.first()}sp", sizes.first() > 100f)
        assertEquals("The clock changes size: $sizes", 1, sizes.distinct().size)
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    private fun assertUsable(size: DpSize, fontScale: Float) {
        showSession(size, fontScale)

        composeRule.onNodeWithText("Pause").assertIsDisplayed().assertHeightIsAtLeast(96.dp)
        composeRule.onNodeWithText("Stop").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("0:42").assertIsDisplayed()
        composeRule.onNodeWithText("round 3/8").assertIsDisplayed()
        composeRule.onNodeWithText("02:18").assertIsDisplayed()
        composeRule.onNodeWithText("05:42 left").assertIsDisplayed()
    }

    private fun showSession(size: DpSize, fontScale: Float) {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(size) then
                    DeviceConfigurationOverride.FontScale(fontScale),
            ) {
                WithSystemBars(landscape = size.width > size.height) {
                    OchoTheme {
                        RunningContent(
                            state = RUNNING,
                            plan = PLAN,
                            theme = phaseTheme(Phase.WORK, dark = false),
                            actions = SessionActions({}, {}, {}, {}),
                        )
                    }
                }
            }
        }
    }

    /**
     * Gives [content] the system bars of a window of its own shape.
     *
     * A forced size shrinks the density but keeps the insets of the real window in pixels,
     * so the portrait bars of the phone would take half the height of a landscape window.
     */
    @Composable
    private fun WithSystemBars(landscape: Boolean, content: @Composable () -> Unit) {
        val bars = if (landscape) {
            PaddingValues(top = 24.dp, end = 48.dp)
        } else {
            PaddingValues(top = 24.dp, bottom = 48.dp)
        }
        Box(Modifier.consumeWindowInsets(WindowInsets.safeDrawing).padding(bars)) { content() }
    }

    private companion object {
        val PLAN = SessionRequest.Tabata(TabataConfig(45_000L, 15_000L, 480_000L)).toPlan()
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
