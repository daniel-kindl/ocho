package dev.danielkindl.ocho.ui.onboarding

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.danielkindl.ocho.domain.repository.OnboardingRepository
import dev.danielkindl.ocho.ui.theme.OchoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import org.junit.Rule
import org.junit.Test

/** The introduction is for the first start only. */
class OnboardingGateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val repository = SlowOnboardingRepository()

    @Test
    fun returningUser_doesNotSeeTheIntroductionWhileTheAppLoads() {
        showGate()

        composeRule.onNodeWithText(INTRODUCTION).assertDoesNotExist()

        repository.stored.value = true
        composeRule.onNodeWithText(APP_CONTENT).assertIsDisplayed()
        composeRule.onNodeWithText(INTRODUCTION).assertDoesNotExist()
    }

    @Test
    fun newUser_seesTheIntroduction() {
        showGate()

        repository.stored.value = false

        composeRule.onNodeWithText(INTRODUCTION).assertIsDisplayed()
        composeRule.onNodeWithText(APP_CONTENT).assertDoesNotExist()
    }

    private fun showGate() {
        val viewModel = OnboardingViewModel(repository)
        composeRule.setContent {
            OchoTheme {
                OnboardingGate(viewModel = viewModel) { Text(APP_CONTENT) }
            }
        }
    }

    /** Answers only once the test sets [stored], as a store that is still being read. */
    private class SlowOnboardingRepository : OnboardingRepository {
        val stored = MutableStateFlow<Boolean?>(null)

        override fun isCompleted(): Flow<Boolean> = stored.filterNotNull()

        override suspend fun markCompleted() {
            stored.value = true
        }
    }

    private companion object {
        const val INTRODUCTION = "Your workout, right on time."
        const val APP_CONTENT = "App content"
    }
}
