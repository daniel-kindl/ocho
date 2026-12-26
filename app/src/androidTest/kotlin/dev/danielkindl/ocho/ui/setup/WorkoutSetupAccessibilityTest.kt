package dev.danielkindl.ocho.ui.setup

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.TabataConfig
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.ui.WithSystemBars
import dev.danielkindl.ocho.ui.theme.OchoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The setup screen: its plates, its controls and what it does with a preset. */
class WorkoutSetupAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val presets = FakeWorkoutPresetRepository(MINE)
    private val recent = FakeRecentWorkoutRepository()
    private var request: SessionRequest? = null
    private var left = false

    @Test
    fun emom_mode_exposes_its_controls() {
        show(WorkoutMode.EMOM)
        described("Every 1:00").assertIsDisplayed()
        composeRule.onNodeWithText("20 rounds").assertIsDisplayed()
        composeRule.onNodeWithText("20:00 total").assertIsDisplayed()
    }

    @Test
    fun tabata_mode_exposes_its_controls() {
        show(WorkoutMode.TABATA)
        described("Work 0:45").assertIsDisplayed()
        described("Rest 0:15").assertIsDisplayed()
        composeRule.onNodeWithText("20 rounds").assertIsDisplayed()
    }

    @Test
    fun custom_mode_counts_sets() {
        show(WorkoutMode.CUSTOM)
        described("Work 0:20").assertIsDisplayed()
        described("Rest 0:10").assertIsDisplayed()
        described("More sets").performClick()
        composeRule.onNodeWithText("9 sets").assertIsDisplayed()
    }

    @Test
    fun amrap_mode_has_no_rounds() {
        show(WorkoutMode.AMRAP)
        described("Work 1:00").assertIsDisplayed()
        described("More rounds").assertDoesNotExist()
    }

    @Test
    fun buttons_set_the_workout_that_starts() {
        show(WorkoutMode.TABATA)

        described("Less: Work").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        described("More: Rest").performClick()
        described("Fewer rounds").performClick()
        composeRule.onNodeWithText("Start").assertIsEnabled().performClick()

        composeRule.runOnIdle {
            assertEquals(SessionRequest.Tabata(TabataConfig(40_000L, 20_000L, 19 * 60_000L)), request)
            assertEquals(listOf(WorkoutMode.TABATA to 40), recent.recent.value.map { it.mode to it.workSeconds })
        }
    }

    @Test
    fun drag_up_on_the_number_makes_it_longer() {
        show(WorkoutMode.TABATA)

        described("Work 0:45").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -12.dp.toPx())) }
            up()
        }

        composeRule.onNodeWithText("0:45").assertDoesNotExist()
        described("Less: Work").assertExists()
        composeRule.onNodeWithText("Start").performClick()
        composeRule.runOnIdle {
            val work = (request as SessionRequest.Tabata).config.workMillis
            assertTrue("Work is $work", work in 80_000L..95_000L)
        }
    }

    @Test
    fun tap_on_the_number_asks_for_the_exact_time() {
        show(WorkoutMode.TABATA)

        described("Work 0:45").performClick()
        described("Work seconds").performTouchInput {
            swipe(center, Offset(center.x, center.y - 88.dp.toPx()), durationMillis = 1_000)
        }
        composeRule.onNodeWithText("Set").performClick()

        composeRule.onNodeWithText("Set").assertDoesNotExist()
        composeRule.onNodeWithText("0:45").assertDoesNotExist()
        composeRule.onNodeWithText("20 rounds").assertExists()
    }

    @Test
    fun invalid_configuration_disables_start() {
        presets.presets.value = listOf(MINE.copy(totalMinutes = 0))
        show(WorkoutMode.TABATA, preset = MINE.id)

        composeRule.onNodeWithText("Start").assertIsNotEnabled()
    }

    @Test
    fun opens_with_the_last_workout_of_its_mode() {
        recent.recent.value = listOf(
            WorkoutPreset("AMRAP", "", WorkoutMode.AMRAP, totalMinutes = 12, totalSeconds = 0),
            MINE.copy(id = "TABATA"),
        )
        show(WorkoutMode.TABATA)

        described("Work 0:20").assertExists()
        composeRule.onNodeWithText("Tabata").assertExists()
        described("Delete Mine").assertDoesNotExist()
    }

    @Test
    fun a_preset_keeps_its_name_only_while_it_is_unchanged() {
        show(WorkoutMode.TABATA, preset = MINE.id)

        composeRule.onNodeWithText("Mine").assertExists()
        composeRule.onNodeWithText("Start").performClick()
        composeRule.runOnIdle { assertEquals("Mine", recent.recent.value.first().name) }

        described("More rounds").performClick()
        composeRule.onNodeWithText("Start").performClick()
        composeRule.runOnIdle { assertEquals("", recent.recent.value.first().name) }
    }

    @Test
    fun saving_under_the_same_name_changes_the_preset() {
        show(WorkoutMode.TABATA, preset = MINE.id)

        described("More rounds").performClick()
        described("Save preset").performClick()
        composeRule.onNodeWithText("Save").performClick()

        composeRule.runOnIdle {
            assertEquals(listOf(MINE.id to 30), presets.presets.value.map { it.id to it.totalSeconds })
        }
    }

    @Test
    fun a_new_timer_is_saved_beside_the_presets() {
        show(WorkoutMode.TABATA)

        described("Save preset").performClick()
        composeRule.onNodeWithText("Save").performClick()

        composeRule.runOnIdle {
            assertEquals(listOf("Mine", "Tabata 45/15"), presets.presets.value.map { it.name })
        }
    }

    @Test
    fun an_open_preset_can_be_deleted() {
        show(WorkoutMode.TABATA, preset = MINE.id)

        described("Delete Mine").performClick()
        composeRule.onNodeWithText("Delete").performClick()

        composeRule.runOnIdle {
            assertTrue(presets.presets.value.isEmpty())
            assertTrue("The screen closes", left)
        }
    }

    @Test
    fun a_built_in_preset_cannot_be_deleted() {
        presets.presets.value = listOf(MINE.copy(builtIn = true))
        show(WorkoutMode.TABATA, preset = MINE.id)

        described("Delete Mine").assertDoesNotExist()
    }

    @Test
    fun landscape_keeps_every_control_in_reach() = assertReachable(DpSize(800.dp, 360.dp), fontScale = 1f)

    @Test
    fun largeText_keeps_every_control_in_reach() = assertReachable(DpSize(320.dp, 568.dp), fontScale = 2f)

    private fun assertReachable(size: DpSize, fontScale: Float) {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(size) then
                    DeviceConfigurationOverride.FontScale(fontScale),
            ) {
                WithSystemBars(landscape = size.width > size.height) {
                    OchoTheme {
                        SetupContent(
                            state = WorkoutSetupUiState.initial(WorkoutMode.TABATA),
                            actions = SetupActions({ _, _ -> }, { _, _ -> }, {}, {}),
                            modifier = Modifier.padding(top = TOP_BAR_HEIGHT),
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText("Start").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("20 rounds").assertIsDisplayed()
        listOf("Less: Work", "Work 0:45", "More: Work", "Less: Rest", "Rest 0:15", "More: Rest").forEach {
            described(it).performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
    }

    private fun show(mode: WorkoutMode, preset: String? = null) {
        val viewModel = WorkoutSetupViewModel(
            presets,
            recent,
            SavedStateHandle(mapOf("mode" to mode.name, "preset" to preset)),
        )
        composeRule.setContent {
            OchoTheme {
                WorkoutSetupScreen(
                    onStartSession = { request = it },
                    onNavigateUp = { left = true },
                    viewModel = viewModel,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun described(text: String) = composeRule.onNodeWithContentDescription(text)

    private companion object {
        val TOP_BAR_HEIGHT = 64.dp
        val MINE = WorkoutPreset(
            id = "mine",
            name = "Mine",
            mode = WorkoutMode.TABATA,
            totalMinutes = 4,
            totalSeconds = 0,
            workSeconds = 20,
            restSeconds = 10,
        )
    }
}
