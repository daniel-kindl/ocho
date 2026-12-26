package dev.danielkindl.ocho.ui.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.domain.model.AmrapConfig
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.TabataConfig
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.ui.setup.FakeRecentWorkoutRepository
import dev.danielkindl.ocho.ui.setup.FakeWorkoutPresetRepository
import dev.danielkindl.ocho.ui.theme.OchoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Home: one tap starts the last workout or a preset. */
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var started: SessionRequest? = null
    private var opened: WorkoutPreset? = null
    private var mode: WorkoutMode? = null

    @Test
    fun first_start_offers_the_classic_and_explains_the_modes() {
        val recent = FakeRecentWorkoutRepository()
        show(recent = recent)

        composeRule.onNodeWithText("Try the classic").assertIsDisplayed()
        composeRule.onNodeWithText("8 rounds · 4:00").assertIsDisplayed()
        composeRule.onNodeWithText("Every minute on the minute").assertExists()
        composeRule.onAllNodesWithText("Presets").assertCountEquals(0)

        composeRule.onNodeWithText("Start").performClick()
        composeRule.runOnIdle {
            assertEquals(SessionRequest.Tabata(TabataConfig(20_000L, 10_000L, 240_000L)), started)
            assertEquals(WorkoutMode.TABATA, recent.recent.value.single().mode)
        }
    }

    @Test
    fun the_last_workout_starts_again() {
        show(recent = FakeRecentWorkoutRepository(LONG_BURN))

        composeRule.onNodeWithText("Last workout").assertIsDisplayed()
        composeRule.onNodeWithText("AMRAP 25:00").assertIsDisplayed()
        composeRule.onNodeWithText("Start").performClick()

        composeRule.runOnIdle { assertEquals(SessionRequest.Amrap(AmrapConfig(1_500_000L)), started) }
    }

    @Test
    fun a_preset_starts_from_its_button_and_opens_from_its_row() {
        val preset = LONG_BURN.copy(id = "burn", name = "Long burn")
        val recent = FakeRecentWorkoutRepository()
        show(FakeWorkoutPresetRepository(preset), recent)

        composeRule.onNodeWithText("Long burn", substring = true).performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(preset, opened)
            assertNull("Opening does not start", started)
        }
        composeRule.onNodeWithText("AMRAP · 25:00", substring = true).assertExists()

        composeRule.onNodeWithContentDescription("Start Long burn")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.runOnIdle {
            assertEquals(SessionRequest.Amrap(AmrapConfig(1_500_000L)), started)
            assertEquals("Long burn", recent.recent.value.first().name)
        }
    }

    @Test
    fun a_new_timer_opens_its_mode() {
        show(recent = FakeRecentWorkoutRepository(LONG_BURN))

        composeRule.onNodeWithText("Custom").performScrollTo().performClick()

        composeRule.runOnIdle { assertEquals(WorkoutMode.CUSTOM, mode) }
    }

    private fun show(
        presets: FakeWorkoutPresetRepository = FakeWorkoutPresetRepository(),
        recent: FakeRecentWorkoutRepository,
    ) {
        val viewModel = HomeViewModel(presets, recent)
        composeRule.setContent {
            OchoTheme {
                HomeScreen(
                    onStartSession = { started = it },
                    onOpenPreset = { opened = it },
                    onOpenMode = { mode = it },
                    onOpenSettings = {},
                    viewModel = viewModel,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        val LONG_BURN = WorkoutPreset("AMRAP", "", WorkoutMode.AMRAP, totalMinutes = 25, totalSeconds = 0)
    }
}
