package dev.danielkindl.ocho.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.danielkindl.ocho.domain.model.AmrapConfig
import dev.danielkindl.ocho.domain.model.SessionRequest
import org.junit.Rule
import org.junit.Test

/** Opening the app finds the running workout, and opens its screen only once. */
class OpenRunningSessionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var navController: NavHostController

    @Test
    fun runningWorkout_opensItsScreen() {
        composeRule.setContent { TestGraph(running = WORKOUT) }

        composeRule.onNodeWithText(SESSION).assertIsDisplayed()
    }

    @Test
    fun noWorkout_staysHome() {
        composeRule.setContent { TestGraph(running = null) }

        composeRule.onNodeWithText(HOME).assertIsDisplayed()
    }

    @Test
    fun rotatingDuringAWorkout_leavesOneSessionScreenToClose() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { TestGraph(running = WORKOUT) }
        composeRule.onNodeWithText(SESSION).assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText(SESSION).assertIsDisplayed()
        composeRule.runOnUiThread { navController.popBackStack() }

        composeRule.onNodeWithText(HOME).assertIsDisplayed()
    }

    @Composable
    private fun TestGraph(running: SessionRequest?) {
        val controller = rememberNavController()
        LaunchedEffect(controller) { navController = controller }
        OpenRunningSession(controller) { running }
        NavHost(controller, startDestination = "home") {
            composable("home") { Text(HOME) }
            composable(ROUTE_SESSION) { Text(SESSION) }
        }
    }

    private companion object {
        const val HOME = "Home screen"
        const val SESSION = "Session screen"
        val WORKOUT = SessionRequest.Amrap(AmrapConfig(totalDurationMillis = 60_000L))
    }
}
