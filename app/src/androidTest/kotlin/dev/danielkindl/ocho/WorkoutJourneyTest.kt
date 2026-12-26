package dev.danielkindl.ocho

import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The real app, from its launcher activity: set a workout, run it on the real clock and finish it. */
@OptIn(ExperimentalTestApi::class)
class WorkoutJourneyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun openHome() {
        composeRule.waitUntil("the app opens", TIMEOUT_MILLIS) { shows("New timer") || shows("Get started") }
        if (shows("Get started")) composeRule.onNodeWithText("Get started").performScrollTo().performClick()
        waitFor("New timer")
    }

    @Test
    fun customWorkout_runsEachPhaseOnTimeAndEnds() {
        composeRule.onNodeWithText("Custom").performScrollTo().performClick()
        set("Less: Work", "More: Work", until = "Work 0:05")
        set("Less: Rest", "More: Rest", until = "Rest 0:05")
        set("Fewer sets", "More sets", until = "2 sets")

        start()
        waitFor("WORK")
        val start = SystemClock.elapsedRealtime()
        waitFor("set 1/2")
        waitFor("REST")
        assertElapsed(seconds = 5, start)
        waitFor("set 2/2")
        waitFor("COMPLETE")
        assertElapsed(seconds = 15, start)
        composeRule.onNodeWithText("0:15").assertIsDisplayed()

        composeRule.onNodeWithText("Done").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        waitFor("Last workout")
        composeRule.onNodeWithText("Custom 5/5", substring = true).assertIsDisplayed()
    }

    @Test
    fun pausedWorkout_keepsItsTimeAndStopsAfterTheQuestion() {
        composeRule.onNodeWithText("AMRAP").performScrollTo().performClick()
        start()
        waitFor("WORK")
        composeRule.onNodeWithText("Round").performClick()
        waitFor("1 round")

        composeRule.onNodeWithText("Pause").performClick()
        waitFor("Resume")
        val paused = secondsLeft()
        SystemClock.sleep(PAUSE_MILLIS)
        assertEquals("The clock runs during a pause", paused, secondsLeft())

        composeRule.onNodeWithText("Resume").performClick()
        composeRule.waitUntil("the clock runs again", TIMEOUT_MILLIS) { secondsLeft() < paused }
        assertEquals("Seconds left after the pause", (paused - 1).toDouble(), secondsLeft().toDouble(), TOLERANCE_SECONDS)
        composeRule.onNodeWithText("Stop").performClick()
        waitFor("Exit workout?")
        composeRule.onAllNodesWithText("Stop")[1].performClick()
        waitFor("Start")
    }

    /** The first start on a phone asks about notifications before it counts down. */
    private fun start() {
        composeRule.waitUntil("the setup is alone on the screen", TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText("Start").fetchSemanticsNodes().size == 1 && !shows("New timer")
        }
        composeRule.onNodeWithText("Start").performClick()
        composeRule.waitUntil("the countdown", TIMEOUT_MILLIS) { shows("PREPARE") || shows("Not now") }
        if (shows("Not now")) composeRule.onNodeWithText("Not now").performScrollTo().performClick()
        waitFor("PREPARE")
    }

    private fun shows(text: String) = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun waitFor(text: String) = composeRule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MILLIS)

    /** The setup opens with the last values, which can be below the goal: one step up, then down to it. */
    private fun set(less: String, more: String, until: String) {
        composeRule.onNodeWithContentDescription(more).performClick()
        composeRule.waitForIdle()
        val goal = hasText(until) or hasContentDescription(until)
        repeat(MAX_TAPS) {
            if (composeRule.onAllNodes(goal).fetchSemanticsNodes().isNotEmpty()) return
            composeRule.onNodeWithContentDescription(less).performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNode(goal).assertExists()
    }

    /** Reads the time left from the progress line, such as "04:35 left". */
    private fun secondsLeft(): Int {
        val line = composeRule.onNode(hasText(" left", substring = true))
            .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()
        return line.removeSuffix(" left").split(":").fold(0) { total, part -> total * SECONDS_PER_MINUTE + part.toInt() }
    }

    private fun assertElapsed(seconds: Int, start: Long) = assertEquals(
        "Seconds since the first work interval",
        seconds.toDouble(),
        (SystemClock.elapsedRealtime() - start) / MILLIS_PER_SECOND,
        TOLERANCE_SECONDS,
    )

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        const val PAUSE_MILLIS = 4_000L
        const val MILLIS_PER_SECOND = 1_000.0
        const val TOLERANCE_SECONDS = 1.0
        const val MAX_TAPS = 200
        const val SECONDS_PER_MINUTE = 60
    }
}
