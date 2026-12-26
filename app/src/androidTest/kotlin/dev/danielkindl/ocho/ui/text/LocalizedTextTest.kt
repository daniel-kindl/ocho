package dev.danielkindl.ocho.ui.text

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.ui.setup.WorkoutSetupUiState
import dev.danielkindl.ocho.ui.theme.OchoTheme
import org.junit.Rule
import org.junit.Test

/** Pins the English names and summaries of workouts. */
class LocalizedTextTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val classic = WorkoutSetupUiState(
        mode = WorkoutMode.TABATA,
        totalMinutes = 4,
        workSeconds = 20,
        restSeconds = 10,
    )

    @Test
    fun names() = assertTexts(
        "Tabata 20/10" to { classic.nameText() },
        "Tabata 1:20/0:10" to { classic.copy(workMinutes = 1).nameText() },
        "EMOM 1:05" to {
            WorkoutSetupUiState(WorkoutMode.EMOM, intervalMinutes = 1, intervalSeconds = 5).nameText()
        },
        "AMRAP 12:00" to { WorkoutSetupUiState(WorkoutMode.AMRAP, totalMinutes = 12).nameText() },
        "Custom 0:20" to {
            WorkoutSetupUiState(WorkoutMode.CUSTOM, workSeconds = 20, restSeconds = 0).nameText()
        },
    )

    @Test
    fun summaries_and_lengths() = assertTexts(
        "8 × 0:20/0:10 · 4:00" to { classic.summaryText() },
        "20 × 1:00 · 20:00" to { WorkoutSetupUiState(WorkoutMode.EMOM).summaryText() },
        "AMRAP · 12:00" to { WorkoutSetupUiState(WorkoutMode.AMRAP, totalMinutes = 12).summaryText() },
        "3 × 0:45/0:15 · 2:45" to {
            WorkoutSetupUiState(WorkoutMode.CUSTOM, setCount = 3, workSeconds = 45, restSeconds = 15).summaryText()
        },
        "8 rounds · 4:00" to { classic.lengthText() },
        "1 set · 0:45" to { WorkoutSetupUiState(WorkoutMode.CUSTOM, setCount = 1).lengthText() },
    )

    private fun assertTexts(vararg cases: Pair<String, @Composable () -> String>) {
        composeRule.setContent {
            OchoTheme {
                Column { cases.forEach { (_, text) -> Text(text()) } }
            }
        }
        cases.forEach { (expected, _) -> composeRule.onNodeWithText(expected).assertExists() }
    }
}
